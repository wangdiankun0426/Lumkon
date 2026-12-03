package com.lumkon.test.dms;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.dms.query.DocumentQuery;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.bean.dms.result.DocumentVersionResult;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.bean.sys.query.AttachmentQuery;
import com.lumkon.common.bean.sys.query.UserQuery;
import com.lumkon.common.bean.sys.result.AttachmentResult;
import com.lumkon.common.bean.sys.result.UserResult;
import com.lumkon.common.enums.DeleteFlagEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.config.redis.RedisService;
import com.lumkon.dao.dms.AttachmentDao;
import com.lumkon.dao.dms.DocumentDao;
import com.lumkon.dao.sys.UserDao;
import com.lumkon.dms.parse.FileUtil;
import com.lumkon.dms.service.IDocumentVersionService;
import com.lumkon.dms.service.IOnlyOfficeSessionService;
import com.lumkon.dms.service.impl.OnlyOfficeServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-03 12:00:00
 * OnlyOffice 在线编辑服务测试，校验编辑器配置组装与回调准入
 */
public class OnlyOfficeServiceImplTest {
    private final static Long USER_ID = 201L;
    private final static Long TENANT_ID = 103L;
    private final static Long DOC_ID = 900000000009L;
    private final static Long VERSION_ID = 2L;
    private final static Long ATTACHMENT_ID = 800000000007L;
    private OnlyOfficeServiceImpl onlyOfficeService;
    private DocumentDao documentDao;
    private AttachmentDao attachmentDao;
    private IDocumentVersionService documentVersionService;
    private IOnlyOfficeSessionService onlyOfficeSessionService;
    private FileUtil fileUtil;
    private RedisService redisService;
    private UserDao userDao;

    @BeforeEach
    void setUp() {
        onlyOfficeService = new OnlyOfficeServiceImpl();
        documentDao = mock(DocumentDao.class);
        attachmentDao = mock(AttachmentDao.class);
        documentVersionService = mock(IDocumentVersionService.class);
        onlyOfficeSessionService = mock(IOnlyOfficeSessionService.class);
        fileUtil = mock(FileUtil.class);
        redisService = mock(RedisService.class);
        userDao = mock(UserDao.class);
        ReflectionTestUtils.setField(onlyOfficeService, "documentDao", documentDao);
        ReflectionTestUtils.setField(onlyOfficeService, "attachmentDao", attachmentDao);
        ReflectionTestUtils.setField(onlyOfficeService, "documentVersionService", documentVersionService);
        ReflectionTestUtils.setField(onlyOfficeService, "onlyOfficeSessionService", onlyOfficeSessionService);
        ReflectionTestUtils.setField(onlyOfficeService, "fileUtil", fileUtil);
        ReflectionTestUtils.setField(onlyOfficeService, "redisService", redisService);
        ReflectionTestUtils.setField(onlyOfficeService, "userDao", userDao);
        ReflectionTestUtils.setField(onlyOfficeService, "docsPath", "D:/docs");
        ReflectionTestUtils.setField(onlyOfficeService, "serverUrl", "http://127.0.0.1:9000");
        ReflectionTestUtils.setField(onlyOfficeService, "callbackHost", "http://127.0.0.1:8000");
        Session session = new Session();
        session.setUserId(USER_ID);
        session.setTenantId(TENANT_ID);
        SessionHolder.initLocalSession(session);
        UserResult userResult = new UserResult();
        userResult.setName("测试用户");
        when(userDao.queryUser(any(UserQuery.class))).thenReturn(userResult);
        when(onlyOfficeSessionService.resolveEditSessionKey(DOC_ID)).thenReturn("d" + DOC_ID + "_sabc");
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * DOCX编辑配置应返回word类型、edit模式、保存回调与可编辑权限
     */
    @Test
    void shouldBuildEditConfigForDocx() {
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(this.buildDocument("docx"));
        ResultData<Map<String, Object>> result = onlyOfficeService.queryEditConfig(DOC_ID);
        assertEquals(ResultData.OK, result.getCode());
        Map<String, Object> config = result.getData();
        assertEquals("word", config.get("documentType"));
        Map<?, ?> document = (Map<?, ?>) config.get("document");
        assertEquals("docx", document.get("fileType"));
        assertEquals("d" + DOC_ID + "_sabc", document.get("key"));
        Map<?, ?> permissions = (Map<?, ?>) document.get("permissions");
        assertEquals(true, permissions.get("edit"));
        Map<?, ?> editorConfig = (Map<?, ?>) config.get("editorConfig");
        assertEquals("edit", editorConfig.get("mode"));
        assertNotNull(editorConfig.get("callbackUrl"));
    }

    /**
     * PDF属于社区版可编辑格式，编辑配置应返回pdf类型
     */
    @Test
    void shouldBuildEditConfigForPdf() {
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(this.buildDocument("pdf"));
        ResultData<Map<String, Object>> result = onlyOfficeService.queryEditConfig(DOC_ID);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals("pdf", result.getData().get("documentType"));
    }

    /**
     * 历史版本预览应使用版本记录信息、view模式且不下发保存回调
     */
    @Test
    void shouldBuildViewConfigForHistoryVersion() {
        ResultData<DocumentVersionResult> versionResult = new ResultData<>();
        versionResult.setData(this.buildVersion("docx", 3));
        versionResult.setCode(ResultData.OK);
        when(documentVersionService.queryVersion(DOC_ID, VERSION_ID)).thenReturn(versionResult);
        ResultData<Map<String, Object>> result = onlyOfficeService.queryViewConfig(DOC_ID, VERSION_ID, "document");
        assertEquals(ResultData.OK, result.getCode());
        Map<String, Object> config = result.getData();
        Map<?, ?> document = (Map<?, ?>) config.get("document");
        assertEquals("d" + DOC_ID + "_h" + VERSION_ID, document.get("key"));
        Map<?, ?> permissions = (Map<?, ?>) document.get("permissions");
        assertEquals(false, permissions.get("edit"));
        Map<?, ?> editorConfig = (Map<?, ?>) config.get("editorConfig");
        assertEquals("view", editorConfig.get("mode"));
        assertNull(editorConfig.get("callbackUrl"));
    }

    /**
     * 附件预览应返回pdf类型，并以附件id与大小构造会话key
     */
    @Test
    void shouldBuildViewConfigForPdfAttachment() {
        when(attachmentDao.queryAttachment(any(AttachmentQuery.class))).thenReturn(this.buildAttachment("pdf"));
        ResultData<Map<String, Object>> result = onlyOfficeService.queryViewConfig(ATTACHMENT_ID, null, "attachment");
        assertEquals(ResultData.OK, result.getCode());
        Map<String, Object> config = result.getData();
        assertEquals("pdf", config.get("documentType"));
        Map<?, ?> document = (Map<?, ?>) config.get("document");
        assertEquals("a" + ATTACHMENT_ID + "_4096", document.get("key"));
    }

    /**
     * EPUB仅支持预览，编辑配置应返回不支持在线编辑
     */
    @Test
    void shouldRejectPreviewOnlyFormatForEdit() {
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(this.buildDocument("epub"));
        ResultData<Map<String, Object>> result = onlyOfficeService.queryEditConfig(DOC_ID);
        assertEquals(ErrorCodeEnum.ONLYOFFICE_EDIT_NOT_SUPPORT.getValue().intValue(), result.getCode());
    }

    /**
     * 未知扩展名应返回不支持在线预览
     */
    @Test
    void shouldRejectUnsupportedFormat() {
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(this.buildDocument("exe"));
        ResultData<Map<String, Object>> result = onlyOfficeService.queryEditConfig(DOC_ID);
        assertEquals(ErrorCodeEnum.ONLYOFFICE_PREVIEW_NOT_SUPPORT.getValue().intValue(), result.getCode());
    }

    /**
     * 文档不存在或跨租户查询不到时应返回文档不存在
     */
    @Test
    void shouldRejectMissingDocument() {
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(null);
        ResultData<Map<String, Object>> result = onlyOfficeService.queryEditConfig(DOC_ID);
        assertEquals(ErrorCodeEnum.DOCUMENT_NOT_EXIST.getValue().intValue(), result.getCode());
    }

    /**
     * 预览凭证不得触发保存回调，应返回error=1
     */
    @Test
    void shouldRejectCallbackForViewToken() {
        Map<String, String> cacheData = new HashMap<>();
        cacheData.put("id", String.valueOf(DOC_ID));
        cacheData.put("ext", "docx");
        cacheData.put("mode", "view");
        cacheData.put("source", "document");
        cacheData.put("versionId", "");
        when(redisService.hGetAll(anyString())).thenReturn(cacheData);
        Map<String, Object> body = new HashMap<>();
        body.put("status", 2);
        body.put("url", "http://127.0.0.1/file");
        Map<String, Object> response = onlyOfficeService.handleCallback(DOC_ID, "docx", "token", body);
        assertEquals(1, response.get("error"));
    }

    /**
     * 编辑配置成功时应回填文档id作为审计资源id
     */
    @Test
    void shouldSetObjIdForEditConfig() {
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(this.buildDocument("docx"));
        ResultData<Map<String, Object>> result = onlyOfficeService.queryEditConfig(DOC_ID);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(DOC_ID, result.getObjId());
    }

    /**
     * 旧会话回调key与当前会话不一致时应丢弃，不生成新版本
     */
    @Test
    void shouldRejectStaleCallbackKey() {
        Map<String, String> cacheData = this.buildEditTokenCache("d" + DOC_ID + "_snew");
        when(redisService.hGetAll(anyString())).thenReturn(cacheData);
        Map<String, Object> body = new HashMap<>();
        body.put("status", 2);
        body.put("url", "http://127.0.0.1/file");
        body.put("key", "d" + DOC_ID + "_sold");
        Map<String, Object> response = onlyOfficeService.handleCallback(DOC_ID, "docx", "token", body);
        assertEquals(0, response.get("error"));
        verify(documentVersionService, never()).uploadVersion(anyLong(), anyString(), anyString(), anyLong(), anyString(), anyBoolean());
    }

    /**
     * 保存出错状态只记录日志并确认，不触发重试
     */
    @Test
    void shouldAckSaveErrorStatus() {
        Map<String, String> cacheData = this.buildEditTokenCache("d" + DOC_ID + "_sabc");
        when(redisService.hGetAll(anyString())).thenReturn(cacheData);
        Map<String, Object> body = new HashMap<>();
        body.put("status", 3);
        body.put("key", "d" + DOC_ID + "_sabc");
        Map<String, Object> response = onlyOfficeService.handleCallback(DOC_ID, "docx", "token", body);
        assertEquals(0, response.get("error"));
        verify(documentVersionService, never()).uploadVersion(anyLong(), anyString(), anyString(), anyLong(), anyString(), anyBoolean());
        verify(onlyOfficeSessionService, never()).renewEditSession(DOC_ID);
    }

    /**
     * 文档打开状态应续期编辑会话
     */
    @Test
    void shouldRenewSessionWhenOpened() {
        Map<String, String> cacheData = this.buildEditTokenCache("d" + DOC_ID + "_sabc");
        when(redisService.hGetAll(anyString())).thenReturn(cacheData);
        Map<String, Object> body = new HashMap<>();
        body.put("status", 1);
        body.put("key", "d" + DOC_ID + "_sabc");
        Map<String, Object> response = onlyOfficeService.handleCallback(DOC_ID, "docx", "token", body);
        assertEquals(0, response.get("error"));
        verify(onlyOfficeSessionService).renewEditSession(DOC_ID);
    }

    /**
     * 构造编辑凭证缓存
     * @param documentKey 编辑会话文档key
     * @return 缓存map
     */
    private Map<String, String> buildEditTokenCache(String documentKey) {
        Map<String, String> cacheData = new HashMap<>();
        cacheData.put("id", String.valueOf(DOC_ID));
        cacheData.put("ext", "docx");
        cacheData.put("mode", "edit");
        cacheData.put("source", "document");
        cacheData.put("versionId", "");
        cacheData.put("documentKey", documentKey);
        return cacheData;
    }

    /**
     * 构造文档结果
     * @param ext 扩展名
     * @return 文档结果
     */
    private DocumentResult buildDocument(String ext) {
        DocumentResult documentResult = new DocumentResult();
        documentResult.setId(DOC_ID);
        documentResult.setName("测试." + ext);
        documentResult.setExt(ext);
        documentResult.setPath("D:/docs/test." + ext);
        documentResult.setVersionNo(1);
        documentResult.setSize(1024L);
        documentResult.setDeleteFlag(DeleteFlagEnum.NORMAL.getValue());
        return documentResult;
    }

    /**
     * 构造历史版本结果
     * @param ext 扩展名
     * @param versionNo 版本号
     * @return 版本结果
     */
    private DocumentVersionResult buildVersion(String ext, int versionNo) {
        DocumentVersionResult versionResult = new DocumentVersionResult();
        versionResult.setId(VERSION_ID);
        versionResult.setDocId(DOC_ID);
        versionResult.setName("历史." + ext);
        versionResult.setExt(ext);
        versionResult.setPath("D:/docs/history." + ext);
        versionResult.setVersionNo(versionNo);
        versionResult.setSize(2048L);
        versionResult.setDeleteFlag(DeleteFlagEnum.NORMAL.getValue());
        return versionResult;
    }

    /**
     * 构造附件结果
     * @param ext 扩展名
     * @return 附件结果
     */
    private AttachmentResult buildAttachment(String ext) {
        AttachmentResult attachmentResult = new AttachmentResult();
        attachmentResult.setId(ATTACHMENT_ID);
        attachmentResult.setName("附件." + ext);
        attachmentResult.setExt(ext);
        attachmentResult.setPath("D:/docs/attachment." + ext);
        attachmentResult.setSize(4096L);
        attachmentResult.setDeleteFlag(DeleteFlagEnum.NORMAL.getValue());
        return attachmentResult;
    }
}