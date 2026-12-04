package com.lumkon.test.dms;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.dms.entity.Document;
import com.lumkon.common.bean.dms.entity.DocumentRecycle;
import com.lumkon.common.bean.dms.query.DocumentRecycleQuery;
import com.lumkon.common.bean.dms.result.DocumentRecycleResult;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.bean.dms.vo.DocumentRecycleVO;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.enums.DeleteFlagEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.ObjectTypeEnum;
import com.lumkon.dao.dms.DocumentDao;
import com.lumkon.dao.dms.DocumentRecycleDao;
import com.lumkon.dms.service.IDocumentIndexService;
import com.lumkon.dms.service.impl.DocumentRecycleServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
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
 * @since 2026-12-04 16:10:00
 * 文档回收站服务测试，校验回收、分页、还原与彻底删除
 */
public class DocumentRecycleServiceImplTest {
    private final static Long USER_ID = 201L;
    private final static Long TENANT_ID = 103L;
    private final static Long DOC_ID = 900000000009L;
    private final static Long RECYCLE_ID = 88L;
    private DocumentRecycleServiceImpl documentRecycleService;
    private DocumentRecycleDao documentRecycleDao;
    private DocumentDao documentDao;
    private IDocumentIndexService documentIndexService;

    @BeforeEach
    void setUp() {
        documentRecycleService = new DocumentRecycleServiceImpl();
        documentRecycleDao = mock(DocumentRecycleDao.class);
        documentDao = mock(DocumentDao.class);
        documentIndexService = mock(IDocumentIndexService.class);
        ReflectionTestUtils.setField(documentRecycleService, "documentRecycleDao", documentRecycleDao);
        ReflectionTestUtils.setField(documentRecycleService, "documentDao", documentDao);
        ReflectionTestUtils.setField(documentRecycleService, "documentIndexService", documentIndexService);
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
     * 个人库文档删除后写入回收站并记录文档信息
     */
    @Test
    void shouldAddPersonalDocumentToRecycle() {
        DocumentResult documentResult = this.buildDocument(ObjectTypeEnum.USER.getValue());
        when(documentRecycleDao.insertDB(any(DocumentRecycle.class))).thenReturn(1);
        ResultData<Void> result = documentRecycleService.addDocumentRecycle(documentResult);
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<DocumentRecycle> captor = ArgumentCaptor.forClass(DocumentRecycle.class);
        verify(documentRecycleDao).insertDB(captor.capture());
        DocumentRecycle saved = captor.getValue();
        assertEquals(DOC_ID, saved.getDocId());
        assertEquals(USER_ID, saved.getUserId());
        assertEquals(TENANT_ID, saved.getTenantId());
    }

    /**
     * 知识库文档删除后不写入回收站
     */
    @Test
    void shouldNotAddKnowledgeDocumentToRecycle() {
        DocumentResult documentResult = this.buildDocument(ObjectTypeEnum.KNOWLEDGE.getValue());
        ResultData<Void> result = documentRecycleService.addDocumentRecycle(documentResult);
        assertEquals(ResultData.OK, result.getCode());
        verify(documentRecycleDao, never()).insertDB(any(DocumentRecycle.class));
    }

    /**
     * 分页查询回收站按当前用户与租户过滤
     */
    @Test
    void shouldPageMyDocumentRecycleList() {
        DocumentRecycleResult row = new DocumentRecycleResult();
        row.setId(RECYCLE_ID);
        List<DocumentRecycleResult> rows = new ArrayList<>();
        rows.add(row);
        when(documentRecycleDao.queryDocumentRecycleCount(any(DocumentRecycleQuery.class))).thenReturn(1);
        when(documentRecycleDao.queryDocumentRecycleList(any(DocumentRecycleQuery.class))).thenReturn(rows);
        DocumentRecycleQuery query = new DocumentRecycleQuery();
        query.setPageNo(1);
        query.setPageSize(10);
        ResultData<PageResult<DocumentRecycleResult>> result = documentRecycleService.pageMyDocumentRecycleList(query);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(1, result.getData().getTotal());
        assertEquals(USER_ID, query.getUserId());
        assertEquals(TENANT_ID, query.getTenantId());
    }

    /**
     * 还原回收站文档时恢复文档标记并失效回收站记录
     */
    @Test
    void shouldRestoreDocument() {
        when(documentRecycleDao.queryDocumentRecycle(any(DocumentRecycleQuery.class))).thenReturn(this.buildRecycle());
        when(documentDao.updateDBById(any(Document.class))).thenReturn(1);
        when(documentRecycleDao.updateDBById(any(DocumentRecycle.class))).thenReturn(1);
        when(documentIndexService.updateDocumentDeleteFlag(anyLong(), any(Integer.class))).thenReturn(this.buildOkResult());
        DocumentRecycleVO vo = new DocumentRecycleVO();
        vo.setId(RECYCLE_ID);
        ResultData<Void> result = documentRecycleService.restoreDocument(vo);
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<Document> documentCaptor = ArgumentCaptor.forClass(Document.class);
        verify(documentDao).updateDBById(documentCaptor.capture());
        assertEquals(DeleteFlagEnum.NORMAL.getValue(), documentCaptor.getValue().getDeleteFlag());
        ArgumentCaptor<DocumentRecycle> recycleCaptor = ArgumentCaptor.forClass(DocumentRecycle.class);
        verify(documentRecycleDao).updateDBById(recycleCaptor.capture());
        assertEquals(DeleteFlagEnum.DELETED.getValue(), recycleCaptor.getValue().getDeleteFlag());
        verify(documentIndexService).updateDocumentDeleteFlag(DOC_ID, DeleteFlagEnum.NORMAL.getValue());
    }

    /**
     * 彻底删除回收站文档只失效回收站记录，不改动文档标记
     */
    @Test
    void shouldPurgeRecycleRecordOnly() {
        when(documentRecycleDao.queryDocumentRecycle(any(DocumentRecycleQuery.class))).thenReturn(this.buildRecycle());
        when(documentRecycleDao.updateDBById(any(DocumentRecycle.class))).thenReturn(1);
        DocumentRecycleVO vo = new DocumentRecycleVO();
        vo.setId(RECYCLE_ID);
        ResultData<Void> result = documentRecycleService.purgeDocument(vo);
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<DocumentRecycle> recycleCaptor = ArgumentCaptor.forClass(DocumentRecycle.class);
        verify(documentRecycleDao).updateDBById(recycleCaptor.capture());
        assertEquals(DeleteFlagEnum.DELETED.getValue(), recycleCaptor.getValue().getDeleteFlag());
        verify(documentDao, never()).updateDBById(any(Document.class));
        verify(documentIndexService, never()).updateDocumentDeleteFlag(anyLong(), any(Integer.class));
    }

    /**
     * 回收站记录不存在时还原返回文档不存在
     */
    @Test
    void shouldRejectRestoreWhenRecycleNotExist() {
        when(documentRecycleDao.queryDocumentRecycle(any(DocumentRecycleQuery.class))).thenReturn(null);
        DocumentRecycleVO vo = new DocumentRecycleVO();
        vo.setId(RECYCLE_ID);
        ResultData<Void> result = documentRecycleService.restoreDocument(vo);
        assertEquals(ErrorCodeEnum.DOCUMENT_RECYCLE_NOT_EXIST.getValue(), result.getCode());
    }

    /**
     * 构造文档结果
     * @param baseType 归属对象类型
     * @return 文档结果
     */
    private DocumentResult buildDocument(Integer baseType) {
        DocumentResult documentResult = new DocumentResult();
        documentResult.setId(DOC_ID);
        documentResult.setName("测试文档");
        documentResult.setExt("docx");
        documentResult.setSize(1024L);
        documentResult.setVersionNo(1);
        documentResult.setBaseId(USER_ID);
        documentResult.setBaseType(baseType);
        documentResult.setTenantId(TENANT_ID);
        documentResult.setOwnerId(USER_ID);
        return documentResult;
    }

    /**
     * 构造回收站记录
     * @return 回收站记录
     */
    private DocumentRecycleResult buildRecycle() {
        DocumentRecycleResult recycle = new DocumentRecycleResult();
        recycle.setId(RECYCLE_ID);
        recycle.setDocId(DOC_ID);
        recycle.setName("测试文档");
        return recycle;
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