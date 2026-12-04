package com.lumkon.test.dms;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.dms.entity.Document;
import com.lumkon.common.bean.dms.entity.DocumentEvent;
import com.lumkon.common.bean.dms.query.DocumentEventQuery;
import com.lumkon.common.bean.dms.query.DocumentQuery;
import com.lumkon.common.bean.dms.result.DocumentEventResult;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.bean.home.result.DocumentUploadTrendResult;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.enums.DeleteFlagEnum;
import com.lumkon.common.enums.DocumentEventStatusEnum;
import com.lumkon.common.enums.ObjectTypeEnum;
import com.lumkon.dao.dms.DocumentDao;
import com.lumkon.dao.dms.DocumentEventDao;
import com.lumkon.dms.service.IDocumentIndexService;
import com.lumkon.dms.service.IDocumentRecycleService;
import com.lumkon.dms.service.impl.DocumentServiceImpl;
import com.lumkon.common.bean.dms.vo.DocumentVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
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
 * @since 2026-12-02 14:00:00
 * 资料库文档服务测试，校验个人库与共享库的事件重置状态
 */
public class DocumentServiceImplTest {
    private final static Long USER_ID = 201L;
    private final static Long TENANT_ID = 103L;
    private final static Long DOC_ID = 900000000009L;
    private final static Long EVENT_ID = 1L;
    private DocumentServiceImpl documentService;
    private DocumentDao documentDao;
    private DocumentEventDao documentEventDao;
    private IDocumentRecycleService documentRecycleService;
    private IDocumentIndexService documentIndexService;

    @BeforeEach
    void setUp() {
        documentService = new DocumentServiceImpl();
        documentDao = mock(DocumentDao.class);
        documentEventDao = mock(DocumentEventDao.class);
        documentRecycleService = mock(IDocumentRecycleService.class);
        documentIndexService = mock(IDocumentIndexService.class);
        ReflectionTestUtils.setField(documentService, "documentDao", documentDao);
        ReflectionTestUtils.setField(documentService, "documentEventDao", documentEventDao);
        ReflectionTestUtils.setField(documentService, "documentRecycleService", documentRecycleService);
        ReflectionTestUtils.setField(documentService, "documentIndexService", documentIndexService);
        Session session = new Session();
        session.setUserId(USER_ID);
        session.setTenantId(TENANT_ID);
        SessionHolder.initLocalSession(session);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 本人资料库文档详情可正常返回
     */
    @Test
    void shouldAllowPersonalDocumentDetailOfOwner() {
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(this.buildDocument(USER_ID));
        DocumentQuery query = new DocumentQuery();
        query.setId(DOC_ID);
        ResultData<DocumentResult> result = documentService.queryDocumentDetail(query);
        assertEquals(ResultData.OK, result.getCode());
    }

    /**
     * 个人资料库重置事件时保持向量化与图谱未执行
     */
    @Test
    void shouldResetPersonalEventWithoutVectorAndGraph() {
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(this.buildDocument(USER_ID));
        DocumentEventResult eventResult = new DocumentEventResult();
        eventResult.setId(EVENT_ID);
        eventResult.setDocId(DOC_ID);
        when(documentEventDao.queryDocumentEvent(any(DocumentEventQuery.class))).thenReturn(eventResult);
        when(documentEventDao.updateDBById(any(DocumentEvent.class))).thenReturn(1);
        ResultData<Void> result = documentService.batchResetEvent(List.of(DOC_ID));
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<DocumentEvent> captor = ArgumentCaptor.forClass(DocumentEvent.class);
        verify(documentEventDao).updateDBById(captor.capture());
        DocumentEvent saved = captor.getValue();
        assertEquals(DocumentEventStatusEnum.PENDING.getValue(), saved.getContentStatus());
        assertEquals(DocumentEventStatusEnum.PENDING.getValue(), saved.getChunkStatus());
        assertEquals(DocumentEventStatusEnum.NO_EXECUTE.getValue(), saved.getVectorStatus());
        assertEquals(DocumentEventStatusEnum.NO_EXECUTE.getValue(), saved.getGraphStatus());
    }

    /**
     * 共享库重置事件时同样保持向量化与图谱未执行
     */
    @Test
    void shouldResetSharedEventWithoutVectorAndGraph() {
        DocumentResult document = this.buildDocument(TENANT_ID);
        document.setBaseType(ObjectTypeEnum.TENANT.getValue());
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(document);
        DocumentEventResult eventResult = new DocumentEventResult();
        eventResult.setId(EVENT_ID);
        eventResult.setDocId(DOC_ID);
        when(documentEventDao.queryDocumentEvent(any(DocumentEventQuery.class))).thenReturn(eventResult);
        when(documentEventDao.updateDBById(any(DocumentEvent.class))).thenReturn(1);
        ResultData<Void> result = documentService.batchResetEvent(List.of(DOC_ID));
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<DocumentEvent> captor = ArgumentCaptor.forClass(DocumentEvent.class);
        verify(documentEventDao).updateDBById(captor.capture());
        DocumentEvent saved = captor.getValue();
        assertEquals(DocumentEventStatusEnum.NO_EXECUTE.getValue(), saved.getVectorStatus());
        assertEquals(DocumentEventStatusEnum.NO_EXECUTE.getValue(), saved.getGraphStatus());
    }

    /**
     * 统计我的文档数量时按当前用户个人资料库归属查询
     */
    @Test
    void shouldCountMyDocumentsByPersonalLibrary() {
        when(documentDao.queryDocumentCountByBaseId(USER_ID)).thenReturn(6);
        int count = documentService.countMyDocuments();
        assertEquals(6, count);
        verify(documentDao).queryDocumentCountByBaseId(USER_ID);
    }

    /**
     * 无登录会话时我的文档数量返回0且不访问DAO
     */
    @Test
    void shouldReturnZeroWhenCountWithoutSession() {
        SessionHolder.clearLocalSession();
        int count = documentService.countMyDocuments();
        assertEquals(0, count);
        verify(documentDao, never()).queryDocumentCountByBaseId(any());
    }

    /**
     * 按当前用户与时间范围查询上传趋势
     */
    @Test
    void shouldQueryMyUploadTrendByCurrentUser() {
        DocumentUploadTrendResult row = new DocumentUploadTrendResult();
        row.setDt("2026-12-03");
        row.setUploadCount(2);
        when(documentDao.queryUploadTrend(USER_ID, "2026-11-27 00:00:00", "2026-12-03 23:59:59"))
                .thenReturn(List.of(row));
        List<DocumentUploadTrendResult> rows = documentService.queryMyUploadTrend("2026-11-27 00:00:00", "2026-12-03 23:59:59");
        assertEquals(1, rows.size());
        assertEquals("2026-12-03", rows.get(0).getDt());
        assertEquals(2, rows.get(0).getUploadCount());
    }

    /**
     * 无登录会话时上传趋势返回空列表且不访问DAO
     */
    @Test
    void shouldReturnEmptyTrendWithoutSession() {
        SessionHolder.clearLocalSession();
        List<DocumentUploadTrendResult> rows = documentService.queryMyUploadTrend(null, null);
        assertEquals(0, rows.size());
        verify(documentDao, never()).queryUploadTrend(any(), any(), any());
    }

    /**
     * 删除文档后写入回收站并同步索引删除标记
     */
    @Test
    void shouldArchiveRecycleAndSyncIndexWhenDelete() {
        DocumentResult document = this.buildDocument(USER_ID);
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(document);
        when(documentDao.deleteDBById(any(Document.class))).thenReturn(1);
        when(documentRecycleService.addDocumentRecycle(document)).thenReturn(this.buildOkResult());
        when(documentIndexService.updateDocumentDeleteFlag(DOC_ID, DeleteFlagEnum.DELETED.getValue())).thenReturn(this.buildOkResult());
        DocumentVO vo = new DocumentVO();
        vo.setId(DOC_ID);
        ResultData<Void> result = documentService.deleteDocument(vo);
        assertEquals(ResultData.OK, result.getCode());
        verify(documentDao).deleteDBById(any(Document.class));
        verify(documentRecycleService).addDocumentRecycle(document);
        verify(documentIndexService).updateDocumentDeleteFlag(DOC_ID, DeleteFlagEnum.DELETED.getValue());
    }

    /**
     * 分页查询仅保留大小列排序，其余排序字段被过滤
     */
    @Test
    void shouldKeepOnlySizeSort() {
        when(documentDao.queryDocumentCount(any(DocumentQuery.class))).thenReturn(0);
        when(documentDao.queryDocumentList(any(DocumentQuery.class))).thenReturn(List.of());
        DocumentQuery query = new DocumentQuery();
        Map<String, String> sorts = new HashMap<>();
        sorts.put("name", "asc");
        sorts.put("size", "desc");
        query.setSorts(sorts);
        ResultData<PageResult<DocumentResult>> result = documentService.pageDocumentList(query);
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<DocumentQuery> captor = ArgumentCaptor.forClass(DocumentQuery.class);
        verify(documentDao).queryDocumentCount(captor.capture());
        Map<String, String> safeSorts = captor.getValue().getSorts();
        assertEquals(1, safeSorts.size());
        assertEquals("desc", safeSorts.get("size"));
    }

    /**
     * 构建个人资料库文档
     * @param prtId 归属用户id
     * @return 文档记录
     */
    private DocumentResult buildDocument(Long prtId) {
        DocumentResult document = new DocumentResult();
        document.setId(DOC_ID);
        document.setBaseType(ObjectTypeEnum.USER.getValue());
        document.setBaseId(prtId);
        return document;
    }

    /**
     * 构造成功返回结果
     * @return 成功结果
     */
    private ResultData<Void> buildOkResult() {
        ResultData<Void> result = new ResultData<>();
        result.setCode(ResultData.OK);
        return result;
    }
}