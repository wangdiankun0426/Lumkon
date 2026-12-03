package com.lumkon.dms.service.impl;

import com.lumkon.common.bean.base.BaseException;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.dms.result.ZipImportResult;
import com.lumkon.common.bean.sys.query.AttachmentQuery;
import com.lumkon.common.bean.sys.result.AttachmentResult;
import com.lumkon.common.constant.ObjectCacheKey;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.ObjectTypeEnum;
import com.lumkon.dms.parse.FileUtil;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.config.aspectj.annotation.LogPrint;
import com.lumkon.config.redis.RedisService;
import com.lumkon.dms.service.IAttachmentService;
import com.lumkon.dms.service.IDmsUploadService;
import com.lumkon.dms.service.IDocumentCategoryService;
import com.lumkon.dms.service.IDocumentService;
import com.lumkon.dms.service.IDocumentVersionService;
import com.lumkon.dms.service.IOnlyOfficeSessionService;
import com.lumkon.manage.BaseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-09-17 11:00:00
 * 文档管理通用服务实现
 */
@Service
@LogPrint
public class DmsUploadServiceImpl extends BaseService<AttachmentQuery, AttachmentResult> implements IDmsUploadService {
    private final static Logger logger = LoggerFactory.getLogger(DmsUploadServiceImpl.class);
    private final static long MAX_CHUNK_SIZE = 1L * 1024 * 1024;
    // 元数据过期时间：24小时(秒)
    private final static long META_EXPIRE_SECONDS = 24 * 60 * 60;
    // zip导入支持的文档后缀，与文档解析链路能力对齐
    private final static Set<String> ZIP_SUPPORTED_EXTS = Set.of("pdf", "doc", "docx", "ppt", "pptx", "xls", "xlsx", "txt", "md", "jpg", "jpeg", "png", "yml", "sql");
    private final static int ZIP_MAX_ENTRIES = 2000;
    private final static long ZIP_MAX_ENTRY_BYTES = 500L * 1024 * 1024;
    private final static int ZIP_MAX_DEPTH = 10;
    @Autowired
    private IAttachmentService attachmentService;
    @Autowired
    private IDocumentCategoryService documentCategoryService;
    @Autowired
    private IDocumentService documentService;
    @Autowired
    private IDocumentVersionService documentVersionService;
    @Autowired
    private IOnlyOfficeSessionService onlyOfficeSessionService;
    @Autowired
    private RedisService redisService;
    @Autowired
    private FileUtil fileUtil;
    @Value("${docs.file.path}")
    private String docsPath;

    /**
     * 通用上传文件
     * 携带docId生成文档新版本，归档目标为知识库、知识图谱或个人资料库时直接创建文档，否则保存为附件
     * @param file 文件
     * @param prtId 归档目标父id
     * @param docId 文档id
     * @param categoryId 文档分类id，null或0表示未分类
     * @return 上传结果
     */
    @Override
    public ResultData<AttachmentResult> uploadFile(MultipartFile file, Long prtId, Long docId, Long categoryId) {
        ResultData<AttachmentResult> result = new ResultData<>();
        if (file == null) {
            result.setErrorCode(ErrorCodeEnum.UPLOAD_FILE_NOT_EXIST);
            return result;
        }
        // 无文档与归档目标，保存为附件
        if (docId == null && !this.isDocumentTarget(prtId)) {
            return attachmentService.uploadAttachment(file);
        }
        String filename = file.getOriginalFilename();
        String fileExt = fileUtil.getFileExt(filename);
        String filePath = fileUtil.generateFilePath(docsPath, UUID.randomUUID() + "." + fileExt);
        if (filePath == null) {
            result.setErrorCode(ErrorCodeEnum.FILE_CREATE_FAIL);
            return result;
        }
        // 写入磁盘
        try {
            file.transferTo(new File(filePath));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        // 携带文档id，生成文档新版本
        if (docId != null) {
            return this.uploadVersionResult(docId, filename, fileExt, file.getSize(), filePath);
        }
        return this.createDocumentResult(filename, fileExt, file.getSize(), filePath, prtId, categoryId);
    }

    /**
     * 初始化分片上传会话并记录目标分类
     * @param fileName 文件名称
     * @param fileSize 文件大小
     * @param totalChunks 分片总数
     * @param prtId 归档目标父id
     * @param docId 文档id
     * @param categoryId 文档分类id，null或0表示未分类
     * @return 上传会话id
     */
    @Override
    public ResultData<String> initUpload(String fileName, Long fileSize, Integer totalChunks, Long prtId, Long docId, Long categoryId) {
        ResultData<String> result = new ResultData<>();
        if (StringUtil.isBlank(fileName) || fileSize == null || fileSize < 1 || totalChunks == null || totalChunks < 1) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        String uploadId = UUID.randomUUID().toString().replace("-", "");
        File chunkDir = buildChunkDir(uploadId);
        if (!chunkDir.mkdirs()) {
            logger.error("initUpload error, mkdir fail, chunkDir={}", chunkDir.getPath());
            result.setErrorCode(ErrorCodeEnum.FILE_CREATE_FAIL);
            return result;
        }
        // 将元数据写入 Redis
        Map<String, Object> meta = new HashMap<>();
        meta.put("fileName", fileName);
        meta.put("fileSize", fileSize);
        meta.put("totalChunks", totalChunks);
        if (prtId != null) {
            meta.put("prtId", prtId);
        }
        if (docId != null) {
            meta.put("docId", docId);
        }
        if (categoryId != null && categoryId > 0) {
            meta.put("categoryId", categoryId);
        }
        String metaJson = JsonUtil.toString(meta);
        redisService.setStr(ObjectCacheKey.UPLOAD_CHUNK_META + uploadId, metaJson, META_EXPIRE_SECONDS);
        result.setData(uploadId);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 上传单个分片
     * @param uploadId 上传会话id
     * @param chunkIndex 分片序号
     * @param file 分片文件
     * @return 上传结果
     */
    @Override
    public ResultData<Void> uploadChunk(String uploadId, Integer chunkIndex, MultipartFile file) {
        ResultData<Void> result = new ResultData<>();
        if (StringUtil.isBlank(uploadId) || chunkIndex == null || file == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Map<String, String> meta = this.readUploadMeta(uploadId);
        if (meta == null) {
            result.setErrorCode(ErrorCodeEnum.UPLOAD_SESSION_NOT_EXIST);
            return result;
        }
        int totalChunks = Integer.parseInt(meta.get("totalChunks"));
        if (chunkIndex < 0 || chunkIndex >= totalChunks) {
            result.setErrorCode(ErrorCodeEnum.UPLOAD_CHUNK_INDEX_INVALID);
            return result;
        }
        if (file.getSize() > MAX_CHUNK_SIZE) {
            result.setErrorCode(ErrorCodeEnum.UPLOAD_CHUNK_SIZE_EXCEED);
            return result;
        }
        File chunkDir = buildChunkDir(uploadId);
        File partFile = new File(chunkDir, chunkIndex + ".part");
        // 同序号分片覆盖写
        if (partFile.exists() && !partFile.delete()) {
            logger.error("uploadChunk error, delete old part fail, partPath={}", partFile.getPath());
            result.setErrorCode(ErrorCodeEnum.FILE_CREATE_FAIL);
            return result;
        }
        try {
            file.transferTo(partFile);
        } catch (IOException e) {
            logger.error("uploadChunk error, transfer fail, partPath={}", partFile.getPath(), e);
            result.setErrorCode(ErrorCodeEnum.FILE_CREATE_FAIL);
            return result;
        }
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询已上传的分片序号
     * @param uploadId 上传会话id
     * @return 分片序号列表
     */
    @Override
    public ResultData<List<Integer>> queryUploadChunks(String uploadId) {
        ResultData<List<Integer>> result = new ResultData<>();
        if (StringUtil.isBlank(uploadId)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Map<String, String> meta = this.readUploadMeta(uploadId);
        if (meta == null) {
            result.setErrorCode(ErrorCodeEnum.UPLOAD_SESSION_NOT_EXIST);
            return result;
        }
        File chunkDir = buildChunkDir(uploadId);
        File[] partFiles = chunkDir.listFiles((dir, name) -> name.endsWith(".part"));
        List<Integer> chunkIndexList = new ArrayList<>();
        if (partFiles != null) {
            for (File partFile : partFiles) {
                Integer chunkIndex = parseChunkIndex(partFile.getName());
                if (chunkIndex != null) {
                    chunkIndexList.add(chunkIndex);
                }
            }
        }
        Collections.sort(chunkIndexList);
        result.setData(chunkIndexList);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 合并分片，归档目标为知识库或知识图谱时直接创建文档，否则保存为附件
     * @param uploadId 上传会话id
     * @return 上传结果
     */
    @Override
    public ResultData<AttachmentResult> mergeUpload(String uploadId) {
        ResultData<AttachmentResult> result = new ResultData<>();
        if (StringUtil.isBlank(uploadId)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Map<String, String> meta = this.readUploadMeta(uploadId);
        if (meta == null) {
            result.setErrorCode(ErrorCodeEnum.UPLOAD_SESSION_NOT_EXIST);
            return result;
        }
        int totalChunks = Integer.parseInt(meta.get("totalChunks"));
        String fileName = meta.get("fileName");
        Long fileSize = Long.parseLong(meta.get("fileSize"));
        File chunkDir = buildChunkDir(uploadId);
        for (int i = 0; i < totalChunks; i++) {
            File partFile = new File(chunkDir, i + ".part");
            if (!partFile.exists()) {
                logger.error("mergeUpload error, part not exist, uploadId={}, chunkIndex={}", uploadId, i);
                result.setErrorCode(ErrorCodeEnum.UPLOAD_CHUNK_NOT_COMPLETE);
                return result;
            }
        }
        String fileExt = fileUtil.getFileExt(fileName);
        String filePath = fileUtil.generateFilePath(docsPath, UUID.randomUUID() + "." + fileExt);
        if (filePath == null) {
            result.setErrorCode(ErrorCodeEnum.FILE_CREATE_FAIL);
            return result;
        }
        boolean bo = mergeChunkFiles(chunkDir, totalChunks, filePath);
        if (!bo) {
            result.setErrorCode(ErrorCodeEnum.FILE_CREATE_FAIL);
            return result;
        }
        // 合并成功后删除临时分片目录
        fileUtil.deleteDir(chunkDir);
        // 删除 Redis 中的会话元数据
        redisService.del(ObjectCacheKey.UPLOAD_CHUNK_META + uploadId);
        String docIdText = meta.get("docId");
        Long docId = StringUtil.isBlank(docIdText) ? null : Long.valueOf(docIdText);
        // 携带文档id，生成文档新版本
        if (docId != null) {
            return this.uploadVersionResult(docId, fileName, fileExt, fileSize, filePath);
        }
        String prtIdText = meta.get("prtId");
        Long prtId = StringUtil.isBlank(prtIdText) ? null : Long.valueOf(prtIdText);
        String categoryIdText = meta.get("categoryId");
        Long categoryId = StringUtil.isBlank(categoryIdText) ? null : Long.valueOf(categoryIdText);
        // 文档归档目标，直接创建文档
        if (this.isDocumentTarget(prtId)) {
            return this.createDocumentResult(fileName, fileExt, fileSize, filePath, prtId, categoryId);
        }
        return attachmentService.saveAttachment(fileName, fileExt, fileSize, filePath);
    }

    /**
     * zip整包导入，按文件夹层级自动建分类并创建文档
     * @param file zip压缩包
     * @param prtId 归档目标父id
     * @return 导入结果回报
     */
    @Override
    public ResultData<ZipImportResult> importZip(MultipartFile file, Long prtId) {
        ResultData<ZipImportResult> result = new ResultData<>();
        if (file == null || file.isEmpty() || !this.isDocumentTarget(prtId)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        String tmpPath = fileUtil.generateFilePath(docsPath, UUID.randomUUID() + ".zip");
        if (tmpPath == null) {
            result.setErrorCode(ErrorCodeEnum.FILE_CREATE_FAIL);
            return result;
        }
        File tmpFile = new File(tmpPath);
        try {
            file.transferTo(tmpFile);
            Charset charset = this.detectZipCharset(tmpFile);
            ZipImportResult importResult = this.readZipAndImport(tmpFile, charset, prtId);
            result.setData(importResult);
            result.setCode(ResultData.OK);
            return result;
        } catch (IOException e) {
            logger.error("importZip error, prtId={}, errMsg={}", prtId, e.getMessage(), e);
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_ZIP_FILE_INVALID);
            return result;
        } finally {
            if (tmpFile.exists() && !tmpFile.delete()) {
                logger.error("importZip error, delete tmp fail, tmpPath={}", tmpPath);
            }
        }
    }

    /**
     * 是否文档归档目标
     * @param prtId 归档目标父id
     * @return 知识库、知识图谱、个人资料库或本租户共享库返回 true
     */
    private boolean isDocumentTarget(Long prtId) {
        if (prtId == null) {
            return false;
        }
        ObjectTypeEnum objEnum = super.getObjEnum(prtId);
        if (ObjectTypeEnum.TENANT.equals(objEnum)) {
            // 共享库归属租户，禁止跨租户归档
            return prtId.equals(SessionHolder.getCurrentTenantId());
        }
        return ObjectTypeEnum.KNOWLEDGE.equals(objEnum) || ObjectTypeEnum.KG_GRAPH.equals(objEnum)
                || ObjectTypeEnum.USER.equals(objEnum);
    }

    /**
     * 直接创建文档并组装上传结果
     * @param fileName 文件名称
     * @param fileExt 文件后缀
     * @param fileSize 文件大小
     * @param filePath 存储路径
     * @param prtId 归档目标父id
     * @param categoryId 文档分类id，null或0表示未分类
     * @return 上传结果
     */
    private ResultData<AttachmentResult> createDocumentResult(String fileName, String fileExt, Long fileSize, String filePath, Long prtId, Long categoryId) {
        ResultData<AttachmentResult> result = new ResultData<>();
        ResultData<Long> docResult = documentService.createDocument(fileName, fileExt, fileSize, filePath, prtId, categoryId);
        if (docResult.getCode() != ResultData.OK) {
            result.setCode(docResult.getCode());
            result.setMessage(docResult.getMessage());
            return result;
        }
        AttachmentResult uploadResult = new AttachmentResult();
        uploadResult.setName(fileName);
        uploadResult.setExt(fileExt);
        uploadResult.setSize(fileSize);
        uploadResult.setDocId(docResult.getData());
        result.setData(uploadResult);
        result.setObjId(docResult.getData());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 生成文档新版本并组装上传结果
     * @param docId 文档id
     * @param fileName 文件名称
     * @param fileExt 文件后缀
     * @param fileSize 文件大小
     * @param filePath 存储路径
     * @return 上传结果
     */
    private ResultData<AttachmentResult> uploadVersionResult(Long docId, String fileName, String fileExt, Long fileSize, String filePath) {
        ResultData<AttachmentResult> result = new ResultData<>();
        ResultData<Void> versionResult = documentVersionService.uploadVersion(docId, fileName, fileExt, fileSize, filePath);
        if (versionResult.getCode() != ResultData.OK) {
            result.setCode(versionResult.getCode());
            result.setMessage(versionResult.getMessage());
            return result;
        }
        onlyOfficeSessionService.clearEditSession(docId);
        AttachmentResult uploadResult = new AttachmentResult();
        uploadResult.setName(fileName);
        uploadResult.setExt(fileExt);
        uploadResult.setSize(fileSize);
        uploadResult.setDocId(docId);
        result.setData(uploadResult);
        result.setObjId(docId);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 构造分片临时目录
     * @param uploadId 上传会话id
     * @return 分片临时目录
     */
    private File buildChunkDir(String uploadId) {
        String chunkDirPath = docsPath + File.separator + "chunk" + File.separator + uploadId;
        return new File(chunkDirPath);
    }

    /**
     * 读取上传会话元数据
     * @param uploadId 上传会话id
     * @return 元数据，会话不存在时返回 null
     */
    private Map<String, String> readUploadMeta(String uploadId) {
        if (StringUtil.isBlank(uploadId)) {
            return null;
        }
        String redisKey = ObjectCacheKey.UPLOAD_CHUNK_META + uploadId;
        String metaJson = redisService.getValue(redisKey);
        if (StringUtil.isBlank(metaJson)) {
            return null;
        }
        return JsonUtil.parseMap(metaJson);
    }

    /**
     * 顺序合并分片文件
     * @param chunkDir 分片临时目录
     * @param totalChunks 分片总数
     * @param destPath 合并目标路径
     * @return 是否成功
     */
    private boolean mergeChunkFiles(File chunkDir, int totalChunks, String destPath) {
        byte[] buffer = new byte[8192];
        try (OutputStream outputStream = new BufferedOutputStream(new FileOutputStream(destPath))) {
            for (int i = 0; i < totalChunks; i++) {
                File partFile = new File(chunkDir, i + ".part");
                try (InputStream inputStream = new BufferedInputStream(new FileInputStream(partFile))) {
                    int len = inputStream.read(buffer);
                    while (len != -1) {
                        outputStream.write(buffer, 0, len);
                        len = inputStream.read(buffer);
                    }
                }
            }
            outputStream.flush();
        } catch (IOException e) {
            logger.error("mergeChunkFiles error, destPath={}", destPath, e);
            return false;
        }
        return true;
    }

    /**
     * 解析分片文件名中的序号
     * @param partFileName 分片文件名
     * @return 分片序号，格式非法时返回 null
     */
    private Integer parseChunkIndex(String partFileName) {
        String indexText = partFileName.replace(".part", "");
        try {
            return Integer.valueOf(indexText);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 探测zip文件名编码，JDK按UTF-8严格校验打开失败即判定为GBK压缩产物
     * @param zipFile 临时zip文件
     * @return 文件名解码字符集
     */
    private Charset detectZipCharset(File zipFile) {
        try (ZipFile zip = new ZipFile(zipFile, StandardCharsets.UTF_8)) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.getName().contains("\uFFFD")) {
                    return Charset.forName("GBK");
                }
            }
            return StandardCharsets.UTF_8;
        } catch (IOException e) {
            // JDK按UTF-8严格校验条目名，GBK压缩产物打不开即回落GBK
            return Charset.forName("GBK");
        }
    }

    /**
     * 遍历zip条目，按文件夹层级建分类并逐文件创建文档，单文件失败不中断
     * @param zipFile 临时zip文件
     * @param charset 文件名解码字符集
     * @param prtId 归档目标父id
     * @return 导入结果回报
     * @throws IOException 读取zip失败
     */
    private ZipImportResult readZipAndImport(File zipFile, Charset charset, Long prtId) throws IOException {
        ZipImportResult importResult = new ZipImportResult();
        Map<String, Long> pathCategoryMap = new HashMap<>();
        try (ZipFile zip = new ZipFile(zipFile, charset)) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            int entryCount = 0;
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                entryCount++;
                if (entryCount > ZIP_MAX_ENTRIES) {
                    throw new BaseException(ErrorCodeEnum.DOCUMENT_ZIP_FILE_INVALID);
                }
                if (entry.isDirectory()) {
                    continue;
                }
                String normalized = entry.getName().replace('\\', '/');
                if (this.isIgnorableEntry(normalized)) {
                    continue;
                }
                int slashIndex = normalized.lastIndexOf('/');
                String folderPath = slashIndex <= 0 ? "" : normalized.substring(0, slashIndex);
                String entryName = slashIndex < 0 ? normalized : normalized.substring(slashIndex + 1);
                if (StringUtil.isBlank(entryName)) {
                    continue;
                }
                String ext = fileUtil.getFileExt(entryName);
                String extLower = ext == null ? "" : ext.toLowerCase();
                if (!ZIP_SUPPORTED_EXTS.contains(extLower)) {
                    importResult.getSkippedFiles().add(normalized);
                    continue;
                }
                if (entry.getSize() > ZIP_MAX_ENTRY_BYTES || this.countDepth(folderPath) > ZIP_MAX_DEPTH) {
                    importResult.getFailedFiles().add(normalized);
                    continue;
                }
                try {
                    this.importZipEntry(zip, entry, normalized, entryName, extLower, folderPath, prtId, pathCategoryMap, importResult);
                } catch (RuntimeException e) {
                    logger.error("importZip entry fail, entryName={}, errMsg={}", normalized, e.getMessage(), e);
                    importResult.getFailedFiles().add(normalized);
                }
            }
        }
        return importResult;
    }

    /**
     * 解压单个条目并创建文档，挂到路径解析出的分类
     * @param zip zip文件句柄
     * @param entry 条目
     * @param normalized 归一化相对路径
     * @param entryName 文件名
     * @param extLower 小写后缀
     * @param folderPath 文件夹路径
     * @param prtId 归档目标父id
     * @param pathCategoryMap 路径到分类id缓存
     * @param importResult 导入结果
     */
    private void importZipEntry(ZipFile zip, ZipEntry entry, String normalized, String entryName, String extLower,
                                String folderPath, Long prtId, Map<String, Long> pathCategoryMap, ZipImportResult importResult) throws IOException {
        Long categoryId = this.resolveEntryCategoryId(prtId, folderPath, pathCategoryMap, importResult);
        if (categoryId != null && categoryId < 0L) {
            importResult.getFailedFiles().add(normalized);
            return;
        }
        String filePath = fileUtil.generateFilePath(docsPath, UUID.randomUUID() + "." + extLower);
        if (filePath == null) {
            importResult.getFailedFiles().add(normalized);
            return;
        }
        boolean extracted = this.extractEntry(zip, entry, filePath);
        if (!extracted) {
            importResult.getFailedFiles().add(normalized);
            return;
        }
        long size = new File(filePath).length();
        ResultData<Long> docResult = documentService.createDocument(entryName, extLower, size, filePath, prtId, categoryId);
        if (docResult.getCode() == ResultData.OK) {
            importResult.setCreatedCount(importResult.getCreatedCount() + 1);
        } else {
            importResult.getFailedFiles().add(normalized);
        }
    }

    /**
     * 逐级确保条目所在文件夹链的分类存在，未分类返回null，创建失败返回-1
     * @param prtId 归档目标父id
     * @param folderPath 文件夹路径
     * @param pathCategoryMap 路径到分类id缓存
     * @param importResult 导入结果
     * @return 分类id，未分类null，失败-1
     */
    private Long resolveEntryCategoryId(Long prtId, String folderPath, Map<String, Long> pathCategoryMap, ZipImportResult importResult) {
        if (folderPath.isEmpty()) {
            return null;
        }
        Long cached = pathCategoryMap.get(folderPath);
        if (cached != null) {
            return cached;
        }
        Long parentId = 0L;
        StringBuilder pathBuilder = new StringBuilder();
        String[] segments = folderPath.split("/");
        for (String segment : segments) {
            String seg = segment.trim();
            if (seg.isEmpty()) {
                continue;
            }
            if (pathBuilder.length() > 0) {
                pathBuilder.append('/');
            }
            pathBuilder.append(seg);
            String currentPath = pathBuilder.toString();
            Long mapped = pathCategoryMap.get(currentPath);
            if (mapped != null) {
                parentId = mapped;
                continue;
            }
            boolean existed = documentCategoryService.queryCategoryByName(prtId, parentId, seg) != null;
            Long created = documentCategoryService.ensureCategory(prtId, parentId, seg);
            if (created == null) {
                pathCategoryMap.put(currentPath, -1L);
                return -1L;
            }
            if (!existed) {
                importResult.setCreatedCategoryCount(importResult.getCreatedCategoryCount() + 1);
            }
            pathCategoryMap.put(currentPath, created);
            parentId = created;
        }
        return parentId == 0L ? null : parentId;
    }

    /**
     * 解压条目写入目标路径
     * @param zip zip文件句柄
     * @param entry 条目
     * @param destPath 目标路径
     * @return 是否成功
     */
    private boolean extractEntry(ZipFile zip, ZipEntry entry, String destPath) {
        byte[] buffer = new byte[8192];
        try (InputStream inputStream = new BufferedInputStream(zip.getInputStream(entry));
             OutputStream outputStream = new BufferedOutputStream(new FileOutputStream(destPath))) {
            int len = inputStream.read(buffer);
            while (len != -1) {
                outputStream.write(buffer, 0, len);
                len = inputStream.read(buffer);
            }
            outputStream.flush();
        } catch (IOException e) {
            logger.error("extractEntry error, entryName={}, destPath={}", entry.getName(), destPath, e);
            return false;
        }
        return true;
    }

    /**
     * 判断条目是否为系统与压缩工具产物，静默跳过
     * @param normalizedPath 归一化相对路径
     * @return 是否忽略
     */
    private boolean isIgnorableEntry(String normalizedPath) {
        String[] segments = normalizedPath.split("/");
        for (String segment : segments) {
            if ("__MACOSX".equals(segment) || ".DS_Store".equals(segment) || "Thumbs.db".equals(segment)) {
                return true;
            }
            if (segment.startsWith(".") || segment.startsWith("~$")) {
                return true;
            }
        }
        return false;
    }

    /**
     * 统计文件夹路径层级深度，空路径为0
     * @param folderPath 文件夹路径
     * @return 层级深度
     */
    private int countDepth(String folderPath) {
        if (folderPath.isEmpty()) {
            return 0;
        }
        int depth = 1;
        for (int i = 0; i < folderPath.length(); i++) {
            if (folderPath.charAt(i) == '/') {
                depth++;
            }
        }
        return depth;
    }
}
