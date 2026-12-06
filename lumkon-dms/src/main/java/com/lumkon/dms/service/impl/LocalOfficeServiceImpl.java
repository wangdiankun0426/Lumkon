package com.lumkon.dms.service.impl;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.dms.dto.LocalOfficeTicket;
import com.lumkon.common.bean.dms.query.DocumentQuery;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.enums.AuditEventEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.config.aspectj.annotation.AuditEvent;
import com.lumkon.dao.dms.DocumentDao;
import com.lumkon.dms.parse.FileUtil;
import com.lumkon.dms.service.IDocumentService;
import com.lumkon.dms.service.IDocumentVersionService;
import com.lumkon.dms.service.ILocalOfficeService;
import com.lumkon.dms.service.ILocalOfficeSessionService;
import com.lumkon.manage.BaseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Set;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-05 23:30:00
 * 本地 Office 文档服务实现
 */
@Service
public class LocalOfficeServiceImpl extends BaseService<DocumentQuery, DocumentResult> implements ILocalOfficeService {
    private final static Logger logger = LoggerFactory.getLogger(LocalOfficeServiceImpl.class);
    /**
     * 允许本地 Office 编辑的拓展名。
     * 必须与插件端 OfficeFileTypes 的各宿主类型集合保持一致（Word / Excel / PowerPoint 三端并集），
     * 否则会出现「客户端可点、服务端 1618 拒绝」的割裂体验。
     */
    private final static Set<String> EDITABLE_EXTS =
            Set.of("doc", "docx", "xls", "xlsx", "xlsm", "ppt", "pptx", "pptm");
    /**
     * 单次上传上限：200MB
     */
    private final static long MAX_UPLOAD_BYTES = 200L * 1024 * 1024;
    @Autowired
    private DocumentDao documentDao;
    @Autowired
    private IDocumentService documentService;
    @Autowired
    private IDocumentVersionService documentVersionService;
    @Autowired
    private ILocalOfficeSessionService localOfficeSessionService;
    @Autowired
    private FileUtil fileUtil;
    @Value("${docs.file.path}")
    private String docsPath;

    /**
     * 准备本地 Office 编辑，校验文档后签发凭证
     * @param docId 文档id
     * @return 编辑凭证
     */
    @Override
    @AuditEvent(eventType = AuditEventEnum.DOCUMENT_LOCAL_OFFICE_START)
    public ResultData<LocalOfficeTicket> prepare(Long docId) {
        ResultData<LocalOfficeTicket> result = new ResultData<>();
        if (docId == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        DocumentQuery documentQuery = new DocumentQuery();
        documentQuery.setId(docId);
        super.scopeTenant(documentQuery);
        DocumentResult document = documentDao.queryDocument(documentQuery);
        if (document == null) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_NOT_EXIST);
            return result;
        }
        String ext = this.normalizeExt(document.getExt());
        if (!EDITABLE_EXTS.contains(ext)) {
            result.setErrorCode(ErrorCodeEnum.LOCAL_OFFICE_FORMAT_NOT_ALLOW);
            return result;
        }
        LocalOfficeTicket ticket = localOfficeSessionService.issueTicket(document.getId(), document.getVersionNo(),
                document.getName(), ext, document.getSize());
        if (ticket == null) {
            result.setErrorCode(ErrorCodeEnum.LOCAL_OFFICE_TICKET_ISSUE_FAIL);
            return result;
        }
        result.setData(ticket);
        result.setObjId(document.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 按凭证下载文档副本
     * @param token 编辑凭证
     * @return 文档结果
     */
    @Override
    public ResultData<DocumentResult> download(String token) {
        ResultData<DocumentResult> result = new ResultData<>();
        LocalOfficeTicket ticket = localOfficeSessionService.resolveTicket(token);
        if (ticket == null) {
            result.setErrorCode(ErrorCodeEnum.LOCAL_OFFICE_TICKET_INVALID);
            return result;
        }
        DocumentQuery documentQuery = new DocumentQuery();
        documentQuery.setId(ticket.getDocId());
        super.scopeTenant(documentQuery);
        DocumentResult document = documentDao.queryDocument(documentQuery);
        if (document == null) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_NOT_EXIST);
            return result;
        }
        String filePath = fileUtil.getFileNameWithoutExt(document.getPath()) + "." + document.getExt();
        File file = new File(filePath);
        if (!file.exists()) {
            logger.error("local edit download file not exist, docId={}, path={}", ticket.getDocId(), filePath);
            result.setErrorCode(ErrorCodeEnum.FILE_NOT_EXIST);
            return result;
        }
        document.setPath(filePath);
        result.setData(document);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 按凭证上传保存并生成新版本
     * @param token 编辑凭证
     * @param file 上传文件
     * @param name 文档名称，为空时取上传文件名
     * @param versionNo 客户端保存前持有的版本号，为空时取凭证记录的版本
     * @return 新版本号
     */
    @Override
    @AuditEvent(eventType = AuditEventEnum.DOCUMENT_LOCAL_OFFICE_SAVE)
    public ResultData<Integer> upload(String token, MultipartFile file, String name, Integer versionNo) {
        ResultData<Integer> result = new ResultData<>();
        if (file == null || file.isEmpty()) {
            result.setErrorCode(ErrorCodeEnum.UPLOAD_FILE_NOT_EXIST);
            return result;
        }
        if (file.getSize() > MAX_UPLOAD_BYTES) {
            result.setErrorCode(ErrorCodeEnum.LOCAL_OFFICE_UPLOAD_EXCEED_LIMIT);
            return result;
        }
        LocalOfficeTicket ticket = localOfficeSessionService.resolveTicket(token);
        if (ticket == null) {
            result.setErrorCode(ErrorCodeEnum.LOCAL_OFFICE_TICKET_INVALID);
            return result;
        }
        // 名称优先取请求参数：客户端传原始文档名，避免 multipart 文件名在不同编码下被改名
        String fileName = StringUtil.isBlank(name) ? file.getOriginalFilename() : name.trim();
        if (StringUtil.isBlank(fileName)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        String ext = this.resolveExt(fileName);
        if (!EDITABLE_EXTS.contains(ext)) {
            result.setErrorCode(ErrorCodeEnum.LOCAL_OFFICE_FORMAT_NOT_ALLOW);
            return result;
        }
        // 版本基线：客户端从打开文档起一路推进，和库里当前版本不一致说明期间有人先保存过，
        // 直接覆盖会静默吃掉对方的改动，这里明确拒绝并让用户重新打开
        Integer baseVersion = versionNo != null ? versionNo : ticket.getVersionNo();
        DocumentQuery currentQuery = new DocumentQuery();
        currentQuery.setId(ticket.getDocId());
        super.scopeTenant(currentQuery);
        DocumentResult current = documentDao.queryDocument(currentQuery);
        if (current == null) {
            result.setErrorCode(ErrorCodeEnum.DOCUMENT_NOT_EXIST);
            return result;
        }
        if (baseVersion != null && current.getVersionNo() != null && !current.getVersionNo().equals(baseVersion)) {
            result.setErrorCode(ErrorCodeEnum.LOCAL_OFFICE_VERSION_CONFLICT);
            return result;
        }
        String targetPath = fileUtil.generateFilePath(docsPath, fileName);
        if (targetPath == null) {
            result.setErrorCode(ErrorCodeEnum.FILE_CREATE_FAIL);
            return result;
        }
        try {
            file.transferTo(new File(targetPath));
        } catch (IOException e) {
            logger.error("local edit save file error, docId={}, errMsg={}", ticket.getDocId(), e.getMessage(), e);
            result.setErrorCode(ErrorCodeEnum.FILE_CREATE_FAIL);
            return result;
        }
        ResultData<Void> versionResult = documentVersionService.uploadVersion(ticket.getDocId(), fileName,
                ext, file.getSize(), targetPath, true);
        if (versionResult.getCode() != ResultData.OK) {
            result.setCode(versionResult.getCode());
            result.setMessage(versionResult.getMessage());
            return result;
        }
        // 与 DocumentVersionServiceImpl.currentVersionNo 保持一致：版本号缺失按 1 起算，保存后是 2
        Integer newVersionNo = current.getVersionNo() == null ? 2 : current.getVersionNo() + 1;
        // 把凭证的版本基线推进到刚保存的版本，下一次保存才能继续通过冲突校验
        localOfficeSessionService.refreshVersion(token, newVersionNo);
        result.setData(newVersionNo);
        result.setObjId(ticket.getDocId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 释放编辑凭证
     * @param token 编辑凭证
     * @return 释放结果
     */
    @Override
    public ResultData<Void> release(String token) {
        ResultData<Void> result = new ResultData<>();
        if (StringUtil.isBlank(token)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        localOfficeSessionService.release(token);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 分页查询可编辑文档
     * @param query 查询参数
     * @return 文档列表
     */
    @Override
    public ResultData<PageResult<DocumentResult>> pageDocumentList(DocumentQuery query) {
        if (query == null) {
            query = new DocumentQuery();
        }
        return documentService.pageDocumentList(query);
    }

    /**
     * 查询文档数量
     * @param query 查询参数
     * @return 数量
     */
    @Override
    protected int queryCount(DocumentQuery query) {
        return documentDao.queryDocumentCount(query);
    }

    /**
     * 查询文档列表
     * @param query 查询参数
     * @return 文档列表
     */
    @Override
    protected List<DocumentResult> queryList(DocumentQuery query) {
        return documentDao.queryDocumentList(query);
    }

    /**
     * 规范化拓展名
     * @param ext 拓展名
     * @return 小写拓展名
     */
    private String normalizeExt(String ext) {
        return ext == null ? "" : ext.trim().toLowerCase();
    }

    /**
     * 从文件名解析拓展名
     * @param fileName 文件名
     * @return 小写拓展名
     */
    private String resolveExt(String fileName) {
        int index = fileName.lastIndexOf('.');
        if (index < 0 || index == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(index + 1).trim().toLowerCase();
    }
}
