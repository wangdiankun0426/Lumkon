package com.lumkon.test.dms;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.dms.entity.Document;
import com.lumkon.common.bean.dms.entity.DocumentEvent;
import com.lumkon.common.bean.dms.entity.DocumentVersion;
import com.lumkon.common.bean.dms.query.DocumentEventQuery;
import com.lumkon.common.bean.dms.query.DocumentQuery;
import com.lumkon.common.bean.dms.query.DocumentVersionQuery;
import com.lumkon.common.bean.dms.result.DocumentEventResult;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.bean.dms.result.DocumentVersionResult;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.bean.sys.vo.MessageVO;
import com.lumkon.common.enums.DeleteFlagEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.MessageTypeEnum;
import com.lumkon.common.enums.ObjectTypeEnum;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.config.rabbitmq.MqProducer;
import com.lumkon.dao.dms.DocumentDao;
import com.lumkon.dao.dms.DocumentEventDao;
import com.lumkon.dms.service.IDocumentFollowService;
import com.lumkon.dao.dms.DocumentVersionDao;
import com.lumkon.dms.parse.FileUtil;
import com.lumkon.dms.service.impl.DocumentVersionServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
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
 * 文档版本服务测试，校验格式升级、历史版本查询与升级通知
 */
public class DocumentVersionServiceImplTest {
    private final static Long USER_ID = 201L;
    private final static Long OTHER_USER_ID = 301L;
    private final static Long TENANT_ID = 103L;
    private final static Long DOC_ID = 900000000009L;
    private final static Long VERSION_ID = 2L;
    private DocumentVersionServiceImpl documentVersionService;
    private DocumentVersionDao documentVersionDao;
    private DocumentDao documentDao;
    private DocumentEventDao documentEventDao;
    private IDocumentFollowService documentFollowService;
    private MqProducer mqProducer;
    private FileUtil fileUtil;

    @BeforeEach
    void setUp() {
        documentVersionService = new DocumentVersionServiceImpl();
        documentVersionDao = mock(DocumentVersionDao.class);
        documentDao = mock(DocumentDao.class);
        documentEventDao = mock(DocumentEventDao.class);
        documentFollowService = mock(IDocumentFollowService.class);
        mqProducer = mock(MqProducer.class);
        fileUtil = mock(FileUtil.class);
        ReflectionTestUtils.setField(documentVersionService, "documentVersionDao", documentVersionDao);
        ReflectionTestUtils.setField(documentVersionService, "documentDao", documentDao);
        ReflectionTestUtils.setField(documentVersionService, "documentEventDao", documentEventDao);
        ReflectionTestUtils.setField(documentVersionService, "documentFollowService", documentFollowService);
        ReflectionTestUtils.setField(documentVersionService, "mqProducer", mqProducer);
        ReflectionTestUtils.setField(documentVersionService, "fileUtil", fileUtil);
        ReflectionTestUtils.setField(documentVersionService, "docsPath", "D:/docs");
        Session session = new Session();
        session.setUserId(USER_ID);
        session.setTenantId(TENANT_ID);
        SessionHolder.initLocalSession(session);
        when(documentDao.updateDBById(any(Document.class))).thenReturn(1);
        when(documentVersionDao.insertDB(any(DocumentVersion.class))).thenReturn(1);
        DocumentEventResult eventResult = new DocumentEventResult();
        eventResult.setId(1L);
        when(documentEventDao.queryDocumentEvent(any(DocumentEventQuery.class))).thenReturn(eventResult);
        when(documentEventDao.updateDBById(any(DocumentEvent.class))).thenReturn(1);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 扩展名未变化时无需升级标记即可上传新版本
     */
    @Test
    void shouldUploadVersionWhenExtUnchanged() {
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(this.buildDocument("docx"));
        ResultData<Void> result = documentVersionService.uploadVersion(DOC_ID, "测试.docx", "docx", 1024L, "D:/docs/new.docx");
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<Document> captor = ArgumentCaptor.forClass(Document.class);
        verify(documentDao).updateDBById(captor.capture());
        assertEquals("docx", captor.getValue().getExt());
    }

    /**
     * 未开启升级时旧格式扩展名变化应被拒绝
     */
    @Test
    void shouldRejectLegacyUpgradeWhenNotAllowed() {
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(this.buildDocument("doc"));
        ResultData<Void> result = documentVersionService.uploadVersion(DOC_ID, "测试.doc", "docx", 1024L, "D:/docs/new.docx");
        assertEquals(ErrorCodeEnum.DOCUMENT_VERSION_EXT_NOT_MATCH.getValue().intValue(), result.getCode());
    }

    /**
     * 开启升级时DOC可保存为DOCX并同步更新文档扩展名
     */
    @Test
    void shouldAllowLegacyUpgradeWhenEnabled() {
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(this.buildDocument("doc"));
        ResultData<Void> result = documentVersionService.uploadVersion(DOC_ID, "测试.doc", "docx", 1024L, "D:/docs/new.docx", true);
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<Document> captor = ArgumentCaptor.forClass(Document.class);
        verify(documentDao).updateDBById(captor.capture());
        assertEquals("docx", captor.getValue().getExt());
    }

    /**
     * 开启升级仅放行旧格式升级，跨格式族变化仍应拒绝
     */
    @Test
    void shouldRejectNonLegacyUpgradeWhenEnabled() {
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(this.buildDocument("doc"));
        ResultData<Void> result = documentVersionService.uploadVersion(DOC_ID, "测试.doc", "pdf", 1024L, "D:/docs/new.pdf", true);
        assertEquals(ErrorCodeEnum.DOCUMENT_VERSION_EXT_NOT_MATCH.getValue().intValue(), result.getCode());
    }

    /**
     * 版本归属父文档且未删除时返回版本详情
     */
    @Test
    void shouldQueryVersionWhenOwnershipMatches() {
        when(documentVersionDao.queryDocumentVersion(any(DocumentVersionQuery.class))).thenReturn(this.buildVersion("docx", 1));
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(this.buildDocument("docx"));
        ResultData<DocumentVersionResult> result = documentVersionService.queryVersion(DOC_ID, VERSION_ID);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals("docx", result.getData().getExt());
    }

    /**
     * 已删除版本不允许查询
     */
    @Test
    void shouldRejectDeletedVersion() {
        when(documentVersionDao.queryDocumentVersion(any(DocumentVersionQuery.class))).thenReturn(this.buildVersion("docx", -1));
        ResultData<DocumentVersionResult> result = documentVersionService.queryVersion(DOC_ID, VERSION_ID);
        assertEquals(ErrorCodeEnum.DOCUMENT_VERSION_NOT_EXIST.getValue().intValue(), result.getCode());
    }

    /**
     * 父文档不存在或跨租户不可见时拒绝查询版本
     */
    @Test
    void shouldRejectVersionWhenParentDocumentMissing() {
        when(documentVersionDao.queryDocumentVersion(any(DocumentVersionQuery.class))).thenReturn(this.buildVersion("docx", 1));
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(null);
        ResultData<DocumentVersionResult> result = documentVersionService.queryVersion(DOC_ID, VERSION_ID);
        assertEquals(ErrorCodeEnum.DOCUMENT_NOT_EXIST.getValue().intValue(), result.getCode());
    }

    /**
     * 上传新版本成功后向关注人发送升级通知，上传人本人不接收
     */
    @Test
    void shouldNotifyFollowersAfterUploadVersion() {
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(this.buildDocument("docx"));
        List<Long> followUserIds = new ArrayList<>();
        followUserIds.add(USER_ID);
        followUserIds.add(OTHER_USER_ID);
        when(documentFollowService.queryFollowUserIds(DOC_ID)).thenReturn(followUserIds);
        ResultData<Void> result = documentVersionService.uploadVersion(DOC_ID, "测试.docx", "docx", 1024L, "D:/docs/new.docx");
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(mqProducer).sendSystemMessageMq(captor.capture());
        MessageVO messageVO = JsonUtil.toObject(captor.getValue(), MessageVO.class);
        assertEquals(MessageTypeEnum.DOCUMENT_UPGRADE.getType(), messageVO.getType());
        assertEquals(List.of(OTHER_USER_ID), messageVO.getUserIds());
        assertEquals(DOC_ID, messageVO.getRefId());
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
        documentResult.setTenantId(TENANT_ID);
        documentResult.setDeleteFlag(DeleteFlagEnum.NORMAL.getValue());
        documentResult.setBaseType(ObjectTypeEnum.DOCUMENT.getValue());
        return documentResult;
    }

    /**
     * 构造版本结果
     * @param ext 扩展名
     * @param deleteFlag 删除标记
     * @return 版本结果
     */
    private DocumentVersionResult buildVersion(String ext, Integer deleteFlag) {
        DocumentVersionResult versionResult = new DocumentVersionResult();
        versionResult.setId(VERSION_ID);
        versionResult.setDocId(DOC_ID);
        versionResult.setName("历史." + ext);
        versionResult.setExt(ext);
        versionResult.setPath("D:/docs/history." + ext);
        versionResult.setVersionNo(1);
        versionResult.setSize(2048L);
        versionResult.setDeleteFlag(deleteFlag);
        return versionResult;
    }
}