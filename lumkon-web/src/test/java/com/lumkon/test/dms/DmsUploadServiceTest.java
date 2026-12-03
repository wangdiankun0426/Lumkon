package com.lumkon.test.dms;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.bean.sys.result.AttachmentResult;
import com.lumkon.dms.parse.FileUtil;
import com.lumkon.dms.service.IAttachmentService;
import com.lumkon.dms.service.IDocumentService;
import com.lumkon.dms.service.IDocumentVersionService;
import com.lumkon.dms.service.IOnlyOfficeSessionService;
import com.lumkon.dms.service.impl.DmsUploadServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-02 14:00:00
 * 文档上传目标测试，校验个人库与本租户共享库直接创建文档、跨租户与未知目标按附件保存
 */
public class DmsUploadServiceTest {
    private final static Long USER_ID = 201L;
    private final static Long TENANT_ID = 103L;
    private final static Long OTHER_TENANT_ID = 203L;
    private final static Long UNKNOWN_TARGET_ID = 5L;
    private final static String FILE_NAME = "说明.txt";
    private final static String FILE_EXT = "txt";
    private final static Long FILE_SIZE = 10L;
    private final static Long DOC_ID = 900000000009L;
    private DmsUploadServiceImpl dmsService;
    private IAttachmentService attachmentService;
    private IDocumentService documentService;
    private IDocumentVersionService documentVersionService;
    private IOnlyOfficeSessionService onlyOfficeSessionService;

    @BeforeEach
    void setUp() {
        dmsService = new DmsUploadServiceImpl();
        attachmentService = mock(IAttachmentService.class);
        documentService = mock(IDocumentService.class);
        documentVersionService = mock(IDocumentVersionService.class);
        onlyOfficeSessionService = mock(IOnlyOfficeSessionService.class);
        FileUtil fileUtil = mock(FileUtil.class);
        when(fileUtil.getFileExt(FILE_NAME)).thenReturn(FILE_EXT);
        when(fileUtil.generateFilePath(anyString(), anyString())).thenReturn("D:/tmp/upload/1.txt");
        ReflectionTestUtils.setField(dmsService, "attachmentService", attachmentService);
        ReflectionTestUtils.setField(dmsService, "documentService", documentService);
        ReflectionTestUtils.setField(dmsService, "documentVersionService", documentVersionService);
        ReflectionTestUtils.setField(dmsService, "onlyOfficeSessionService", onlyOfficeSessionService);
        ReflectionTestUtils.setField(dmsService, "fileUtil", fileUtil);
        ReflectionTestUtils.setField(dmsService, "docsPath", "D:/tmp/upload");
        ResultData<Long> docResult = new ResultData<>();
        docResult.setCode(ResultData.OK);
        docResult.setData(DOC_ID);
        when(documentService.createDocument(anyString(), anyString(), anyLong(), anyString(), anyLong(), isNull())).thenReturn(docResult);
        ResultData<AttachmentResult> attachmentResult = new ResultData<>();
        attachmentResult.setCode(ResultData.OK);
        when(attachmentService.uploadAttachment(any())).thenReturn(attachmentResult);
        ResultData<Void> versionResult = new ResultData<>();
        versionResult.setCode(ResultData.OK);
        when(documentVersionService.uploadVersion(DOC_ID, FILE_NAME, FILE_EXT, FILE_SIZE, "D:/tmp/upload/1.txt")).thenReturn(versionResult);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 本人资料库上传时直接创建文档，不落附件
     */
    @Test
    void shouldCreateDocumentForCurrentUserLibrary() {
        this.initSession();
        ResultData<AttachmentResult> result = dmsService.uploadFile(this.buildFile(), USER_ID, null, null);
        assertEquals(ResultData.OK, result.getCode());
        verify(documentService).createDocument(eq(FILE_NAME), eq(FILE_EXT), eq(FILE_SIZE), anyString(), eq(USER_ID), isNull());
        verifyNoInteractions(attachmentService);
    }

    /**
     * 本租户共享库上传时直接创建文档，不落附件
     */
    @Test
    void shouldCreateDocumentForCurrentTenantSharedLibrary() {
        this.initSession();
        ResultData<AttachmentResult> result = dmsService.uploadFile(this.buildFile(), TENANT_ID, null, null);
        assertEquals(ResultData.OK, result.getCode());
        verify(documentService).createDocument(eq(FILE_NAME), eq(FILE_EXT), eq(FILE_SIZE), anyString(), eq(TENANT_ID), isNull());
        verifyNoInteractions(attachmentService);
    }

    /**
     * 跨租户共享库目标按附件保存，禁止写入其他租户
     */
    @Test
    void shouldSaveAttachmentForOtherTenantSharedLibrary() {
        this.initSession();
        ResultData<AttachmentResult> result = dmsService.uploadFile(this.buildFile(), OTHER_TENANT_ID, null, null);
        assertEquals(ResultData.OK, result.getCode());
        verify(attachmentService).uploadAttachment(any());
        verify(documentService, never()).createDocument(anyString(), anyString(), anyLong(), anyString(), anyLong(), any());
    }

    /**
     * 未知归属类型持有管理权限时按附件保存
     */
    @Test
    void shouldSaveAttachmentForUnknownTargetWithManagementPermi() {
        this.initSession();
        ResultData<AttachmentResult> result = dmsService.uploadFile(this.buildFile(), UNKNOWN_TARGET_ID, null, null);
        assertEquals(ResultData.OK, result.getCode());
        verify(attachmentService).uploadAttachment(any());
        verify(documentService, never()).createDocument(anyString(), anyString(), anyLong(), anyString(), anyLong(), any());
    }

    /**
     * 手工上传新版本成功后应清理在线编辑会话
     */
    @Test
    void shouldClearEditSessionAfterUploadNewVersion() {
        this.initSession();
        ResultData<AttachmentResult> result = dmsService.uploadFile(this.buildFile(), null, DOC_ID, null);
        assertEquals(ResultData.OK, result.getCode());
        verify(onlyOfficeSessionService).clearEditSession(DOC_ID);
    }

    /**
     * 构建上传文件，transferTo 由 mock 空实现避免落盘
     * @return 上传文件
     */
    private MultipartFile buildFile() {
        MultipartFile file = mock(MultipartFile.class);
        when(file.getOriginalFilename()).thenReturn(FILE_NAME);
        when(file.getSize()).thenReturn(FILE_SIZE);
        return file;
    }

    /**
     * 初始化当前会话
     */
    private void initSession() {
        Session session = new Session();
        session.setUserId(USER_ID);
        session.setTenantId(TENANT_ID);
        SessionHolder.initLocalSession(session);
    }
}