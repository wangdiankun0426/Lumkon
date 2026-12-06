package com.lumkon.test.dms;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.dms.dto.LocalOfficeTicket;
import com.lumkon.common.bean.dms.query.DocumentQuery;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.dao.dms.DocumentDao;
import com.lumkon.dms.parse.FileUtil;
import com.lumkon.dms.service.IDocumentService;
import com.lumkon.dms.service.IDocumentVersionService;
import com.lumkon.dms.service.ILocalOfficeSessionService;
import com.lumkon.dms.service.impl.LocalOfficeServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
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
 * @since 2026-12-05 23:30:00
 * 本地 Office 文档服务测试，覆盖准备、上传与释放的入参守卫与格式限制
 */
public class LocalOfficeServiceTest {
    private final static Long USER_ID = 301L;
    private final static Long TENANT_ID = 104L;
    private final static Long DEPT_ID = 88L;
    private final static Long DOC_ID = 910000000001L;
    private final static String DOC_NAME = "年度报告.docx";
    private final static String DOC_EXT = "docx";
    private final static Long DOC_SIZE = 1024L;
    private LocalOfficeServiceImpl localOfficeService;
    private DocumentDao documentDao;
    private IDocumentService documentService;
    private IDocumentVersionService documentVersionService;
    private ILocalOfficeSessionService localOfficeSessionService;
    private FileUtil fileUtil;
    private Path uploadDir;

    @BeforeEach
    void setUp() throws IOException {
        localOfficeService = new LocalOfficeServiceImpl();
        documentDao = mock(DocumentDao.class);
        documentService = mock(IDocumentService.class);
        documentVersionService = mock(IDocumentVersionService.class);
        localOfficeSessionService = mock(ILocalOfficeSessionService.class);
        fileUtil = mock(FileUtil.class);
        ReflectionTestUtils.setField(localOfficeService, "documentDao", documentDao);
        ReflectionTestUtils.setField(localOfficeService, "documentService", documentService);
        ReflectionTestUtils.setField(localOfficeService, "documentVersionService", documentVersionService);
        ReflectionTestUtils.setField(localOfficeService, "localOfficeSessionService", localOfficeSessionService);
        ReflectionTestUtils.setField(localOfficeService, "fileUtil", fileUtil);
        ReflectionTestUtils.setField(localOfficeService, "docsPath", "/tmp/lumkon/docs");
        // 上传会真实落盘，目标目录必须存在，否则 transferTo 在业务断言之前就失败
        uploadDir = Files.createTempDirectory("lumkon-local-edit-");
        this.initSession();
    }

    @AfterEach
    void tearDown() throws IOException {
        SessionHolder.clearLocalSession();
        this.deleteQuietly(uploadDir);
    }

    /**
     * 缺少文档id时直接返回无效参数，不触达数据访问层
     */
    @Test
    void shouldRejectPrepareWithoutDocId() {
        ResultData<LocalOfficeTicket> result = localOfficeService.prepare(null);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), result.getCode());
        verifyNoInteractions(documentDao);
    }

    /**
     * 文档不存在或不属于当前租户时返回文档不存在
     */
    @Test
    void shouldRejectPrepareWhenDocumentMissing() {
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(null);
        ResultData<LocalOfficeTicket> result = localOfficeService.prepare(DOC_ID);
        assertEquals(ErrorCodeEnum.DOCUMENT_NOT_EXIST.getValue(), result.getCode());
        verify(localOfficeSessionService, never()).issueTicket(anyLong(), any(), anyString(), anyString(), anyLong());
    }

    /**
     * 非 Office 文档（pdf 等）不允许本地编辑，且不签发凭证
     */
    @Test
    void shouldRejectPrepareForUnsupportedFormat() {
        DocumentResult document = this.buildDocument();
        document.setExt("pdf");
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(document);
        ResultData<LocalOfficeTicket> result = localOfficeService.prepare(DOC_ID);
        assertEquals(ErrorCodeEnum.LOCAL_OFFICE_FORMAT_NOT_ALLOW.getValue(), result.getCode());
        verify(localOfficeSessionService, never()).issueTicket(anyLong(), any(), anyString(), anyString(), anyLong());
    }

    /**
     * 凭证签发失败（缓存不可用）时返回签发失败
     */
    @Test
    void shouldRejectPrepareWhenTicketIssueFailed() {
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(this.buildDocument());
        when(localOfficeSessionService.issueTicket(anyLong(), any(), anyString(), anyString(), anyLong())).thenReturn(null);
        ResultData<LocalOfficeTicket> result = localOfficeService.prepare(DOC_ID);
        assertEquals(ErrorCodeEnum.LOCAL_OFFICE_TICKET_ISSUE_FAIL.getValue(), result.getCode());
    }

    /**
     * 准备成功时返回编辑凭证并把文档id回填到审计对象id
     */
    @Test
    void shouldReturnTicketWhenPrepareSucceeded() {
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(this.buildDocument());
        LocalOfficeTicket ticket = new LocalOfficeTicket();
        ticket.setToken("token-1");
        ticket.setDocId(DOC_ID);
        when(localOfficeSessionService.issueTicket(anyLong(), any(), anyString(), anyString(), anyLong())).thenReturn(ticket);
        ResultData<LocalOfficeTicket> result = localOfficeService.prepare(DOC_ID);
        assertEquals(ResultData.OK, result.getCode());
        assertNotNull(result.getData());
        assertEquals("token-1", result.getData().getToken());
        assertEquals(DOC_ID, result.getObjId());
    }

    /**
     * 上传空文件时优先返回上传文件为空，不校验凭证
     */
    @Test
    void shouldRejectUploadWithoutFile() {
        MockMultipartFile file = new MockMultipartFile("file", "a.docx", null, new byte[0]);
        ResultData<Integer> result = localOfficeService.upload("token-1", file, null, null);
        assertEquals(ErrorCodeEnum.UPLOAD_FILE_NOT_EXIST.getValue(), result.getCode());
        verifyNoInteractions(localOfficeSessionService);
    }

    /**
     * 凭证失效时返回凭证过期，提示插件重新打开文档
     */
    @Test
    void shouldRejectUploadWhenTicketInvalid() {
        MockMultipartFile file = new MockMultipartFile("file", DOC_NAME, null, new byte[16]);
        when(localOfficeSessionService.resolveTicket("token-1")).thenReturn(null);
        ResultData<Integer> result = localOfficeService.upload("token-1", file, null, null);
        assertEquals(ErrorCodeEnum.LOCAL_OFFICE_TICKET_INVALID.getValue(), result.getCode());
        verify(documentVersionService, never()).uploadVersion(anyLong(), anyString(), anyString(), anyLong(), anyString(), anyBoolean());
    }

    /**
     * 超过 200MB 的文件在落盘前被拒绝
     */
    @Test
    void shouldRejectUploadWhenExceedLimit() {
        byte[] content = new byte[8];
        MockMultipartFile file = new MockMultipartFile("file", DOC_NAME, null, content) {
            @Override
            public long getSize() {
                return 201L * 1024 * 1024;
            }
        };
        ResultData<Integer> result = localOfficeService.upload("token-1", file, null, null);
        assertEquals(ErrorCodeEnum.LOCAL_OFFICE_UPLOAD_EXCEED_LIMIT.getValue(), result.getCode());
        verifyNoInteractions(localOfficeSessionService);
    }

    /**
     * 版本服务校验失败时原样透传错误码，不覆盖为成功
     */
    @Test
    void shouldPropagateVersionError() {
        MockMultipartFile file = new MockMultipartFile("file", DOC_NAME, null, new byte[16]);
        when(localOfficeSessionService.resolveTicket("token-1")).thenReturn(this.buildTicket());
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(this.buildDocument());
        when(fileUtil.generateFilePath(anyString(), anyString())).thenReturn(this.buildTargetPath());
        ResultData<Void> versionResult = new ResultData<>();
        versionResult.setErrorCode(ErrorCodeEnum.DOCUMENT_VERSION_EXT_NOT_MATCH);
        when(documentVersionService.uploadVersion(eq(DOC_ID), anyString(), anyString(), anyLong(), anyString(), anyBoolean()))
                .thenReturn(versionResult);
        ResultData<Integer> result = localOfficeService.upload("token-1", file, null, null);
        assertEquals(ErrorCodeEnum.DOCUMENT_VERSION_EXT_NOT_MATCH.getValue(), result.getCode());
        verify(localOfficeSessionService, never()).refreshVersion(anyString(), any());
    }

    /**
     * 客户端持有的版本落后于库里的当前版本时拒绝保存，避免覆盖他人的改动
     */
    @Test
    void shouldRejectUploadOnVersionConflict() {
        MockMultipartFile file = new MockMultipartFile("file", DOC_NAME, null, new byte[16]);
        when(localOfficeSessionService.resolveTicket("token-1")).thenReturn(this.buildTicket());
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(this.buildDocument());
        ResultData<Integer> result = localOfficeService.upload("token-1", file, null, 2);
        assertEquals(ErrorCodeEnum.LOCAL_OFFICE_VERSION_CONFLICT.getValue(), result.getCode());
        verify(localOfficeSessionService, never()).refreshVersion(anyString(), any());
        verify(documentVersionService, never()).uploadVersion(anyLong(), anyString(), anyString(), anyLong(), anyString(), anyBoolean());
    }

    /**
     * 请求里带的文档名优先于 multipart 文件名，保存成功后把凭证基线推进到新版本
     */
    @Test
    void shouldUseRequestNameAndRefreshTicketVersion() {
        MockMultipartFile file = new MockMultipartFile("file", "upload.docx", null, new byte[16]);
        when(localOfficeSessionService.resolveTicket("token-1")).thenReturn(this.buildTicket());
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(this.buildDocument());
        when(fileUtil.generateFilePath(anyString(), anyString())).thenReturn(this.buildTargetPath());
        ResultData<Void> versionResult = new ResultData<>();
        versionResult.setCode(ResultData.OK);
        when(documentVersionService.uploadVersion(eq(DOC_ID), anyString(), anyString(), anyLong(), anyString(), anyBoolean()))
                .thenReturn(versionResult);
        ResultData<Integer> result = localOfficeService.upload("token-1", file, DOC_NAME, 3);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(Integer.valueOf(4), result.getData());
        verify(documentVersionService).uploadVersion(eq(DOC_ID), eq(DOC_NAME), eq(DOC_EXT), eq(16L),
                eq(this.buildTargetPath()), eq(true));
        verify(localOfficeSessionService).refreshVersion("token-1", 4);
    }

    /**
     * 请求名与上传文件名都为空时返回无效参数
     */
    @Test
    void shouldRejectUploadWithoutName() {
        MockMultipartFile file = new MockMultipartFile("file", null, null, new byte[16]);
        when(localOfficeSessionService.resolveTicket("token-1")).thenReturn(this.buildTicket());
        ResultData<Integer> result = localOfficeService.upload("token-1", file, "  ", null);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), result.getCode());
        verifyNoInteractions(documentVersionService);
    }

    /**
     * 上传成功后返回文档的最新版本号，并把文档id回填到审计对象id
     */
    @Test
    void shouldReturnVersionAfterUpload() {
        MockMultipartFile file = new MockMultipartFile("file", DOC_NAME, null, new byte[16]);
        when(localOfficeSessionService.resolveTicket("token-1")).thenReturn(this.buildTicket());
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(this.buildDocument());
        when(fileUtil.generateFilePath(anyString(), anyString())).thenReturn(this.buildTargetPath());
        ResultData<Void> versionResult = new ResultData<>();
        versionResult.setCode(ResultData.OK);
        when(documentVersionService.uploadVersion(eq(DOC_ID), anyString(), anyString(), anyLong(), anyString(), anyBoolean()))
                .thenReturn(versionResult);
        ResultData<Integer> result = localOfficeService.upload("token-1", file, null, 3);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(Integer.valueOf(4), result.getData());
        assertEquals(DOC_ID, result.getObjId());
        verify(documentVersionService).uploadVersion(eq(DOC_ID), eq(DOC_NAME), eq(DOC_EXT), eq(16L),
                eq(this.buildTargetPath()), eq(true));
    }

    /**
     * 释放凭证时缺少令牌返回无效参数，避免空令牌清理任意凭证
     */
    @Test
    void shouldRejectReleaseWithoutToken() {
        ResultData<Void> result = localOfficeService.release(" ");
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), result.getCode());
        verifyNoInteractions(localOfficeSessionService);
    }

    /**
     * 初始化普通用户会话，供租户收口使用
     */
    private void initSession() {
        Session session = new Session();
        session.setUserId(USER_ID);
        session.setTenantId(TENANT_ID);
        session.setDeptId(DEPT_ID);
        session.setAccountType(1);
        SessionHolder.initLocalSession(session);
    }

    /**
     * 构造文档结果
     * @return 文档结果
     */
    private DocumentResult buildDocument() {
        DocumentResult document = new DocumentResult();
        document.setId(DOC_ID);
        document.setName(DOC_NAME);
        document.setExt(DOC_EXT);
        document.setSize(DOC_SIZE);
        document.setVersionNo(3);
        document.setPath("/tmp/lumkon/docs/2026/report.docx");
        return document;
    }

    /**
     * 构造编辑凭证
     * @return 编辑凭证
     */
    private LocalOfficeTicket buildTicket() {
        LocalOfficeTicket ticket = new LocalOfficeTicket();
        ticket.setToken("token-1");
        ticket.setDocId(DOC_ID);
        return ticket;
    }

    /**
     * 构造上传落盘路径，父目录必须真实存在
     * @return 落盘路径
     */
    private String buildTargetPath() {
        return new File(uploadDir.toFile(), DOC_NAME).getAbsolutePath();
    }

    /**
     * 递归清理临时上传目录，失败不影响用例结论
     * @param dir 临时目录
     */
    private void deleteQuietly(Path dir) {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(dir)) {
            paths.sorted(Comparator.reverseOrder()).forEach(this::deleteFileQuietly);
        } catch (IOException e) {
            // 临时目录清理失败不影响用例结论
        }
    }

    /**
     * 删除单个文件，失败不抛出
     * @param path 路径
     */
    private void deleteFileQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            // 临时目录清理失败不影响用例结论
        }
    }
}
