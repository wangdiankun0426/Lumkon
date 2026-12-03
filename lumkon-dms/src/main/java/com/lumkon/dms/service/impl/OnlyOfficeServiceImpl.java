package com.lumkon.dms.service.impl;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.dms.dto.OnlyOfficeFileInfo;
import com.lumkon.common.bean.dms.query.DocumentQuery;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.bean.dms.result.DocumentVersionResult;
import com.lumkon.common.bean.sys.query.AttachmentQuery;
import com.lumkon.common.bean.sys.result.AttachmentResult;
import com.lumkon.common.constant.ObjectCacheKey;
import com.lumkon.common.enums.AuditEventEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.OfficeFormatEnum;
import com.lumkon.common.utils.MapUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.config.aspectj.annotation.AuditEvent;
import com.lumkon.config.aspectj.annotation.LogPrint;
import com.lumkon.config.redis.RedisService;
import com.lumkon.dao.dms.AttachmentDao;
import com.lumkon.dao.dms.DocumentDao;
import com.lumkon.dms.parse.FileUtil;
import com.lumkon.dms.service.IDocumentVersionService;
import com.lumkon.dms.service.IOnlyOfficeService;
import com.lumkon.dms.service.IOnlyOfficeSessionService;
import com.lumkon.dms.util.OfficeFileFormatUtil;
import com.lumkon.manage.BaseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-09-17 15:00:00
 * OnlyOffice 在线编辑服务实现
 */
@Service
@LogPrint
public class OnlyOfficeServiceImpl extends BaseService<DocumentQuery, DocumentResult> implements IOnlyOfficeService {
    private final static Logger logger = LoggerFactory.getLogger(OnlyOfficeServiceImpl.class);
    /**
     * 编辑凭证有效期：12小时（秒），覆盖长编辑会话，校验通过时滑动续期
     */
    private final static long EDIT_TOKEN_EXPIRE_SECONDS = 12 * 60 * 60L;
    /**
     * 预览凭证有效期：1小时（秒）
     */
    private final static long VIEW_TOKEN_EXPIRE_SECONDS = 60 * 60L;
    /**
     * 回调状态：文档已打开
     */
    private final static int CALLBACK_STATUS_OPENED = 1;
    /**
     * 回调状态：文档已保存
     */
    private final static int CALLBACK_STATUS_SAVED = 2;
    /**
     * 回调状态：保存出错
     */
    private final static int CALLBACK_STATUS_SAVE_ERROR = 3;
    /**
     * 回调状态：文档关闭且无修改
     */
    private final static int CALLBACK_STATUS_CLOSED = 4;
    /**
     * 回调状态：强制保存
     */
    private final static int CALLBACK_STATUS_FORCE_SAVED = 6;
    /**
     * 回调状态：强制保存出错
     */
    private final static int CALLBACK_STATUS_FORCE_SAVE_ERROR = 7;
    /**
     * 回调文件大小上限：200MB
     */
    private final static long MAX_CALLBACK_FILE_SIZE = 200L * 1024 * 1024;
    private final static String SOURCE_DOCUMENT = "document";
    private final static String SOURCE_ATTACHMENT = "attachment";
    private final static String MODE_EDIT = "edit";
    private final static String MODE_VIEW = "view";
    @Autowired
    private DocumentDao documentDao;
    @Autowired
    private AttachmentDao attachmentDao;
    @Autowired
    private IDocumentVersionService documentVersionService;
    @Autowired
    private IOnlyOfficeSessionService onlyOfficeSessionService;
    @Autowired
    private FileUtil fileUtil;
    @Autowired
    private RedisService redisService;
    @Value("${docs.file.path}")
    private String docsPath;
    @Value("${onlyoffice.url}")
    private String serverUrl;
    @Value("${onlyoffice.callback-host}")
    private String callbackHost;

    /**
     * 查询预览编辑器配置
     * @param id 文档或附件id
     * @param versionId 历史版本id
     * @param source 来源类型
     * @return 编辑器配置
     */
    @Override
    public ResultData<Map<String, Object>> queryViewConfig(Long id, Long versionId, String source) {
        ResultData<Map<String, Object>> result = new ResultData<>();
        if (id == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        String normalizedSource = StringUtil.isBlank(source) ? SOURCE_DOCUMENT : source.trim().toLowerCase();
        if (!SOURCE_DOCUMENT.equals(normalizedSource) && !SOURCE_ATTACHMENT.equals(normalizedSource)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        if (SOURCE_ATTACHMENT.equals(normalizedSource)) {
            OnlyOfficeFileInfo fileInfo = this.resolveAttachmentFileInfo(id);
            if (fileInfo == null) {
                result.setErrorCode(ErrorCodeEnum.ATTACHMENT_NOT_EXIST);
                return result;
            }
            return this.buildEditorConfig(fileInfo, MODE_VIEW);
        }
        if (versionId != null) {
            OnlyOfficeFileInfo fileInfo = this.resolveVersionFileInfo(id, versionId);
            if (fileInfo == null) {
                result.setErrorCode(ErrorCodeEnum.DOCUMENT_VERSION_NOT_EXIST);
                return result;
            }
            return this.buildEditorConfig(fileInfo, MODE_VIEW);
        }
        OnlyOfficeFileInfo fileInfo = this.resolveDocumentFileInfo(id);
        if (fileInfo == null) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_NOT_EXIST);
            return result;
        }
        return this.buildEditorConfig(fileInfo, MODE_VIEW);
    }

    /**
     * 查询编辑编辑器配置
     * @param id 文档id
     * @return 编辑器配置
     */
    @Override
    @AuditEvent(eventType = AuditEventEnum.DOCUMENT_ONLINE_EDIT)
    public ResultData<Map<String, Object>> queryEditConfig(Long id) {
        ResultData<Map<String, Object>> result = new ResultData<>();
        if (id == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        OnlyOfficeFileInfo fileInfo = this.resolveDocumentFileInfo(id);
        if (fileInfo == null) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_NOT_EXIST);
            return result;
        }
        String documentKey = onlyOfficeSessionService.resolveEditSessionKey(id);
        fileInfo.setDocumentKey(documentKey);
        ResultData<Map<String, Object>> configResult = this.buildEditorConfig(fileInfo, MODE_EDIT);
        if (configResult.getCode() == ResultData.OK) {
            configResult.setObjId(id);
        }
        return configResult;
    }

    /**
     * 下载编辑文件
     * @param id 文档id
     * @param ext 文件后缀
     * @param token 下载凭证
     * @return 文件信息
     */
    @Override
    public ResultData<Map<String, Object>> downloadFile(Long id, String ext, String token) {
        ResultData<Map<String, Object>> result = new ResultData<>();
        Map<String, String> cacheData = this.parseTokenCache(id, ext, token);
        if (cacheData == null) {
            result.setErrorCode(ErrorCodeEnum.ONLYOFFICE_TOKEN_INVALID);
            return result;
        }
        String path = cacheData.get("path");
        File file = new File(path);
        if (!file.exists()) {
            logger.error("downloadFile file not exist, path={}", path);
            result.setErrorCode(ErrorCodeEnum.FILE_NOT_EXIST);
            return result;
        }
        Map<String, Object> data = new HashMap<>();
        String name = cacheData.get("name");
        data.put("path", path);
        data.put("name", name);
        result.setData(data);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 处理保存回调
     * @param id 文档id
     * @param ext 文件后缀
     * @param token 下载凭证
     * @param body 回调内容
     * @return 回调响应
     */
    @Override
    public Map<String, Object> handleCallback(Long id, String ext, String token, Map<String, Object> body) {
        Map<String, Object> response = new HashMap<>();
        Map<String, String> cacheData = this.parseTokenCache(id, ext, token);
        if (cacheData == null) {
            response.put("error", 1);
            return response;
        }
        String cacheMode = cacheData.get("mode");
        String cacheSource = cacheData.get("source");
        String cacheVersionId = cacheData.get("versionId");
        if (!MODE_EDIT.equals(cacheMode) || !SOURCE_DOCUMENT.equals(cacheSource) || StringUtil.isNotBlank(cacheVersionId)) {
            response.put("error", 1);
            return response;
        }
        if (body == null || body.get("status") == null) {
            response.put("error", 0);
            return response;
        }
        Object statusValue = body.get("status");
        String statusText = String.valueOf(statusValue);
        int status;
        try {
            status = Integer.parseInt(statusText);
        } catch (NumberFormatException e) {
            logger.warn("handleCallback skip, invalid status, docId={}, status={}", id, statusText);
            response.put("error", 0);
            return response;
        }
        Object bodyKeyValue = body.get("key");
        String bodyKey = bodyKeyValue == null ? "" : String.valueOf(bodyKeyValue);
        String cacheDocumentKey = cacheData.get("documentKey");
        if (StringUtil.isNotBlank(cacheDocumentKey) && StringUtil.isNotBlank(bodyKey) && !cacheDocumentKey.equals(bodyKey)) {
            logger.warn("handleCallback skip, document key mismatch, docId={}, bodyKey={}", id, bodyKey);
            response.put("error", 0);
            return response;
        }
        if (status == CALLBACK_STATUS_OPENED) {
            onlyOfficeSessionService.renewEditSession(id);
            response.put("error", 0);
            return response;
        }
        if (status == CALLBACK_STATUS_CLOSED) {
            response.put("error", 0);
            return response;
        }
        if (status == CALLBACK_STATUS_SAVE_ERROR || status == CALLBACK_STATUS_FORCE_SAVE_ERROR) {
            logger.error("handleCallback save error, docId={}, status={}, key={}", id, status, bodyKey);
            response.put("error", 0);
            return response;
        }
        // 保存完毕或强制保存时，拉回编辑后的文件生成新版本
        if (status == CALLBACK_STATUS_SAVED || status == CALLBACK_STATUS_FORCE_SAVED) {
            String fileUrl = (String) body.get("url");
            boolean saved;
            try {
                Long userId = MapUtil.getLongVal(cacheData, "userId");
                Long deptId = MapUtil.getLongVal(cacheData, "deptId");
                Long tenantId = MapUtil.getLongVal(cacheData, "tenantId");
                SessionHolder.setCurrentUserId(userId);
                SessionHolder.setCurrentDeptId(deptId);
                SessionHolder.setCurrentTenantId(tenantId);
                saved = this.saveCallbackFile(id, ext, fileUrl);
            } finally {
                SessionHolder.clearLocalSession();
            }
            if (!saved) {
                logger.error("handleCallback save file fail, docId={}", id);
                response.put("error", 1);
                return response;
            }
            onlyOfficeSessionService.renewEditSession(id);
        }
        response.put("error", 0);
        return response;
    }

    /**
     * 组装编辑器配置
     * @param fileInfo 文件信息
     * @param mode 编辑器模式
     * @return 编辑器配置
     */
    private ResultData<Map<String, Object>> buildEditorConfig(OnlyOfficeFileInfo fileInfo, String mode) {
        ResultData<Map<String, Object>> result = new ResultData<>();
        String fileExt = fileInfo.getExt();
        OfficeFormatEnum format = OfficeFormatEnum.indexOf(fileExt);
        if (format == null) {
            result.setErrorCode(ErrorCodeEnum.ONLYOFFICE_PREVIEW_NOT_SUPPORT);
            return result;
        }
        boolean edit = MODE_EDIT.equals(mode);
        if (edit && !format.isEditable()) {
            result.setErrorCode(ErrorCodeEnum.ONLYOFFICE_EDIT_NOT_SUPPORT);
            return result;
        }
        String filePath = fileInfo.getPath();
        if (StringUtil.isBlank(filePath)) {
            result.setErrorCode(ErrorCodeEnum.FILE_NOT_EXIST);
            return result;
        }
        String ext = format.getExt();
        String token = UUID.randomUUID().toString().replace("-", "");
        Map<String, String> cacheData = this.generateTokenCache(fileInfo, format, mode);
        long expireSeconds = edit ? EDIT_TOKEN_EXPIRE_SECONDS : VIEW_TOKEN_EXPIRE_SECONDS;
        redisService.hSetAll(ObjectCacheKey.ONLYOFFICE_TOKEN + token, cacheData, expireSeconds);
        String downloadUrl = callbackHost + "/dms/onlyoffice/download?id=" + fileInfo.getId() + "&ext=" + ext + "&token=" + token;
        // 文档信息
        Map<String, Object> document = new HashMap<>();
        String documentKey = this.buildDocumentKey(fileInfo);
        String title = fileInfo.getName();
        document.put("fileType", ext);
        document.put("key", documentKey);
        document.put("title", title);
        document.put("url", downloadUrl);
        Map<String, Object> permissions = new HashMap<>();
        permissions.put("edit", edit);
        permissions.put("download", true);
        permissions.put("print", true);
        document.put("permissions", permissions);
        // 编辑器配置
        Long currentUserId = SessionHolder.getCurrentUserId();
        String userIdText = String.valueOf(currentUserId);
        String userName = super.getObjName(currentUserId);
        Map<String, Object> user = new HashMap<>();
        user.put("id", userIdText);
        user.put("name", userName);
        Map<String, Object> editorConfig = new HashMap<>();
        editorConfig.put("mode", mode);
        editorConfig.put("lang", "zh-CN");
        editorConfig.put("user", user);
        if (edit) {
            String callbackUrl = callbackHost + "/dms/onlyoffice/callback?id=" + fileInfo.getId() + "&ext=" + ext + "&token=" + token;
            editorConfig.put("callbackUrl", callbackUrl);
            Map<String, Object> customization = new HashMap<>();
            customization.put("autosave", true);
            customization.put("forcesave", true);
            editorConfig.put("customization", customization);
        }
        // 编辑器完整配置
        String documentType = format.getDocumentType();
        Map<String, Object> config = new HashMap<>();
        config.put("documentType", documentType);
        config.put("document", document);
        config.put("editorConfig", editorConfig);
        config.put("type", "desktop");
        config.put("serverUrl", serverUrl);
        result.setData(config);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询文档文件信息
     * @param id 文档id
     * @return 文件信息，不存在返回null
     */
    private OnlyOfficeFileInfo resolveDocumentFileInfo(Long id) {
        DocumentQuery documentQuery = new DocumentQuery();
        documentQuery.setId(id);
        super.scopeTenant(documentQuery);
        DocumentResult documentResult = documentDao.queryDocument(documentQuery);
        if (documentResult == null) {
            return null;
        }
        Integer deleteFlag = documentResult.getDeleteFlag();
        if (this.isDeleted(deleteFlag)) {
            return null;
        }
        Long documentId = documentResult.getId();
        String documentName = documentResult.getName();
        String documentExt = documentResult.getExt();
        String documentPath = documentResult.getPath();
        Integer documentVersionNo = documentResult.getVersionNo();
        Long documentSize = documentResult.getSize();
        OnlyOfficeFileInfo fileInfo = new OnlyOfficeFileInfo();
        fileInfo.setId(documentId);
        fileInfo.setName(documentName);
        fileInfo.setExt(documentExt);
        fileInfo.setPath(documentPath);
        fileInfo.setVersionNo(documentVersionNo);
        fileInfo.setSize(documentSize);
        fileInfo.setSource(SOURCE_DOCUMENT);
        return fileInfo;
    }

    /**
     * 查询历史版本文件信息
     * @param docId 文档id
     * @param versionId 版本id
     * @return 文件信息，不存在返回null
     */
    private OnlyOfficeFileInfo resolveVersionFileInfo(Long docId, Long versionId) {
        ResultData<DocumentVersionResult> versionResult = documentVersionService.queryVersion(docId, versionId);
        DocumentVersionResult version = versionResult.getData();
        if (versionResult.getCode() != ResultData.OK || version == null) {
            return null;
        }
        String versionName = version.getName();
        String versionExt = version.getExt();
        String versionPath = version.getPath();
        Integer versionNo = version.getVersionNo();
        Long versionSize = version.getSize();
        OnlyOfficeFileInfo fileInfo = new OnlyOfficeFileInfo();
        fileInfo.setId(docId);
        fileInfo.setName(versionName);
        fileInfo.setExt(versionExt);
        fileInfo.setPath(versionPath);
        fileInfo.setVersionNo(versionNo);
        fileInfo.setVersionId(versionId);
        fileInfo.setSize(versionSize);
        fileInfo.setSource(SOURCE_DOCUMENT);
        return fileInfo;
    }

    /**
     * 查询附件文件信息
     * @param id 附件id
     * @return 文件信息，不存在返回null
     */
    private OnlyOfficeFileInfo resolveAttachmentFileInfo(Long id) {
        AttachmentQuery attachmentQuery = new AttachmentQuery();
        attachmentQuery.setId(id);
        super.scopeTenant(attachmentQuery);
        AttachmentResult attachmentResult = attachmentDao.queryAttachment(attachmentQuery);
        if (attachmentResult == null) {
            return null;
        }
        Integer deleteFlag = attachmentResult.getDeleteFlag();
        if (this.isDeleted(deleteFlag)) {
            return null;
        }
        Long attachmentId = attachmentResult.getId();
        String attachmentName = attachmentResult.getName();
        String attachmentExt = attachmentResult.getExt();
        String attachmentPath = attachmentResult.getPath();
        Long attachmentSize = attachmentResult.getSize();
        OnlyOfficeFileInfo fileInfo = new OnlyOfficeFileInfo();
        fileInfo.setId(attachmentId);
        fileInfo.setName(attachmentName);
        fileInfo.setExt(attachmentExt);
        fileInfo.setPath(attachmentPath);
        fileInfo.setSize(attachmentSize);
        fileInfo.setSource(SOURCE_ATTACHMENT);
        return fileInfo;
    }

    /**
     * 构造文档编辑会话key
     * @param fileInfo 文件信息
     * @return 会话key
     */
    private String buildDocumentKey(OnlyOfficeFileInfo fileInfo) {
        String documentKey = fileInfo.getDocumentKey();
        if (StringUtil.isNotBlank(documentKey)) {
            return documentKey;
        }
        String source = fileInfo.getSource();
        if (SOURCE_ATTACHMENT.equals(source)) {
            long size = fileInfo.getSize() == null ? 0 : fileInfo.getSize();
            return "a" + fileInfo.getId() + "_" + size;
        }
        if (fileInfo.getVersionId() != null) {
            return "d" + fileInfo.getId() + "_h" + fileInfo.getVersionId();
        }
        int versionNo = fileInfo.getVersionNo() == null ? 1 : fileInfo.getVersionNo();
        return "d" + fileInfo.getId() + "_v" + versionNo;
    }

    /**
     * 构造凭证缓存内容
     * @param fileInfo 文件信息
     * @param format 文件格式
     * @param mode 编辑器模式
     * @return 缓存map
     */
    private Map<String, String> generateTokenCache(OnlyOfficeFileInfo fileInfo, OfficeFormatEnum format, String mode) {
        Long fileId = fileInfo.getId();
        String name = fileInfo.getName();
        String path = fileInfo.getPath();
        String source = fileInfo.getSource();
        String documentKey = fileInfo.getDocumentKey();
        Long versionId = fileInfo.getVersionId();
        Long size = fileInfo.getSize();
        Long currentUserId = SessionHolder.getCurrentUserId();
        Long currentDeptId = SessionHolder.getCurrentDeptId();
        Long currentTenantId = SessionHolder.getCurrentTenantId();
        String ext = format.getExt();
        Map<String, String> cacheData = new HashMap<>();
        cacheData.put("id", String.valueOf(fileId));
        cacheData.put("ext", ext);
        cacheData.put("name", name);
        cacheData.put("path", path);
        cacheData.put("userId", String.valueOf(currentUserId));
        cacheData.put("deptId", String.valueOf(currentDeptId));
        cacheData.put("tenantId", String.valueOf(currentTenantId));
        cacheData.put("source", source);
        cacheData.put("documentKey", documentKey == null ? "" : documentKey);
        cacheData.put("versionId", versionId == null ? "" : String.valueOf(versionId));
        cacheData.put("mode", mode);
        cacheData.put("size", size == null ? "0" : String.valueOf(size));
        return cacheData;
    }

    /**
     * 校验下载凭证并取出缓存内容
     * @param id 文档id
     * @param ext 文件后缀
     * @param token 下载凭证
     * @return 校验通过返回缓存map，否则返回 null
     */
    private Map<String, String> parseTokenCache(Long id, String ext, String token) {
        if (id == null || StringUtil.isBlank(ext) || StringUtil.isBlank(token)) {
            return null;
        }
        Map<String, String> cacheData = redisService.hGetAll(ObjectCacheKey.ONLYOFFICE_TOKEN + token);
        if (cacheData.isEmpty()) {
            return null;
        }
        String cacheId = cacheData.get("id");
        String cacheExt = cacheData.get("ext");
        if (!String.valueOf(id).equals(cacheId) || !ext.toLowerCase().equals(cacheExt)) {
            return null;
        }
        // 校验通过滑动续期，保证长编辑会话中自动保存/关闭回调不因过期被拒绝
        String cacheMode = cacheData.get("mode");
        long expireSeconds = MODE_EDIT.equals(cacheMode) ? EDIT_TOKEN_EXPIRE_SECONDS : VIEW_TOKEN_EXPIRE_SECONDS;
        redisService.expire(ObjectCacheKey.ONLYOFFICE_TOKEN + token, expireSeconds);
        return cacheData;
    }

    /**
     * 保存回调文件为文档新版本
     * @param id 文档id
     * @param ext 文件后缀
     * @param fileUrl 编辑后文件地址
     * @return 保存成功返回true
     */
    private boolean saveCallbackFile(Long id, String ext, String fileUrl) {
        if (StringUtil.isBlank(fileUrl)) {
            logger.warn("saveCallbackFile skip, fileUrl blank, docId={}", id);
            return false;
        }
        try {
            DocumentQuery documentQuery = new DocumentQuery();
            documentQuery.setId(id);
            super.scopeTenant(documentQuery);
            DocumentResult documentResult = documentDao.queryDocument(documentQuery);
            if (documentResult == null) {
                logger.warn("saveCallbackFile skip, document not exist, docId={}", id);
                return false;
            }
            OfficeFormatEnum format = OfficeFormatEnum.indexOf(ext);
            if (format == null) {
                logger.error("saveCallbackFile error, unsupported ext, docId={}, ext={}", id, ext);
                return false;
            }
            byte[] bytes = this.downloadBytes(fileUrl);
            String targetExt = OfficeFileFormatUtil.resolveCallbackExt(format, bytes);
            if (targetExt == null) {
                logger.error("saveCallbackFile error, file format mismatch, docId={}, ext={}", id, ext);
                return false;
            }
            String fileName = UUID.randomUUID() + "." + targetExt;
            String newPath = fileUtil.generateFilePath(docsPath, fileName);
            if (newPath == null) {
                logger.error("saveCallbackFile error, generate path fail, docId={}", id);
                return false;
            }
            File targetFile = new File(newPath);
            Path targetPath = targetFile.toPath();
            Files.write(targetPath, bytes);
            Long size = (long) bytes.length;
            String documentName = documentResult.getName();
            String sourceExt = format.getExt();
            String newName = this.replaceExt(documentName, sourceExt, targetExt);
            ResultData<Void> versionResult = documentVersionService.uploadVersion(id, newName, targetExt, size, newPath, true);
            if (versionResult.getCode() != ResultData.OK) {
                logger.error("saveCallbackFile error, upload version fail, docId={}, code={}", id, versionResult.getCode());
                return false;
            }
            logger.info("saveCallbackFile success, docId={}, ext={}, size={}", id, targetExt, size);
            return true;
        } catch (Exception e) {
            logger.error("saveCallbackFile error, docId={}", id, e);
            return false;
        }
    }

    /**
     * 替换文件扩展名
     * @param name 文件名称
     * @param oldExt 原扩展名
     * @param newExt 新扩展名
     * @return 替换后的名称
     */
    private String replaceExt(String name, String oldExt, String newExt) {
        if (StringUtil.isBlank(name) || oldExt.equalsIgnoreCase(newExt)) {
            return name;
        }
        String suffix = "." + oldExt;
        String lowerSuffix = suffix.toLowerCase();
        if (name.toLowerCase().endsWith(lowerSuffix)) {
            int nameLength = name.length();
            int suffixLength = suffix.length();
            return name.substring(0, nameLength - suffixLength) + "." + newExt;
        }
        return name;
    }

    /**
     * 判断记录是否已删除
     * @param deleteFlag 删除标记
     * @return 已删除返回true
     */
    private boolean isDeleted(Integer deleteFlag) {
        return deleteFlag != null && deleteFlag == -1;
    }

    /**
     * 下载文件字节
     * @param fileUrl 文件地址
     * @return 文件字节
     */
    private byte[] downloadBytes(String fileUrl) throws Exception {
        URL url = new URL(fileUrl);
        String protocol = url.getProtocol().toLowerCase();
        if (!"http".equals(protocol) && !"https".equals(protocol)) {
            throw new IllegalArgumentException("unsupported protocol");
        }
        URLConnection connection = url.openConnection();
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(60000);
        long contentLength = connection.getContentLengthLong();
        if (contentLength > MAX_CALLBACK_FILE_SIZE) {
            throw new IllegalArgumentException("file too large");
        }
        try (InputStream in = connection.getInputStream()) {
            byte[] bytes = in.readAllBytes();
            if (bytes.length > MAX_CALLBACK_FILE_SIZE) {
                throw new IllegalArgumentException("file too large");
            }
            return bytes;
        }
    }
}