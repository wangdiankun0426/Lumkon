package com.lumkon.test.dms;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.dms.entity.DocumentFollow;
import com.lumkon.common.bean.dms.query.DocumentFollowQuery;
import com.lumkon.common.bean.dms.query.DocumentQuery;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.bean.dms.vo.DocumentFollowVO;
import com.lumkon.common.bean.home.result.FollowDocumentResult;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.enums.DeleteFlagEnum;
import com.lumkon.dao.dms.DocumentDao;
import com.lumkon.dao.dms.DocumentFollowDao;
import com.lumkon.dms.service.impl.DocumentFollowServiceImpl;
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
 * @since 2026-12-04 11:40:00
 * 文档关注服务测试，校验关注、取消关注与关注列表查询
 */
public class DocumentFollowServiceImplTest {
    private final static Long USER_ID = 201L;
    private final static Long TENANT_ID = 103L;
    private final static Long DOC_ID = 900000000009L;
    private DocumentFollowServiceImpl documentFollowService;
    private DocumentFollowDao documentFollowDao;
    private DocumentDao documentDao;

    @BeforeEach
    void setUp() {
        documentFollowService = new DocumentFollowServiceImpl();
        documentFollowDao = mock(DocumentFollowDao.class);
        documentDao = mock(DocumentDao.class);
        ReflectionTestUtils.setField(documentFollowService, "documentFollowDao", documentFollowDao);
        ReflectionTestUtils.setField(documentFollowService, "documentDao", documentDao);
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
     * 首次关注文档时新增关注记录
     */
    @Test
    void shouldFollowDocument() {
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(this.buildDocument());
        when(documentFollowDao.queryFollow(USER_ID, DOC_ID)).thenReturn(null);
        when(documentFollowDao.insertDB(any(DocumentFollow.class))).thenReturn(1);
        DocumentFollowVO vo = new DocumentFollowVO();
        vo.setDocId(DOC_ID);
        ResultData<Void> result = documentFollowService.followDocument(vo);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(DOC_ID, result.getObjId());
        verify(documentFollowDao).insertDB(any(DocumentFollow.class));
    }

    /**
     * 已取消的关注再次关注时恢复为有效
     */
    @Test
    void shouldRestoreCanceledFollow() {
        when(documentDao.queryDocument(any(DocumentQuery.class))).thenReturn(this.buildDocument());
        DocumentFollow existing = new DocumentFollow();
        existing.setId(1L);
        existing.setDeleteFlag(DeleteFlagEnum.DELETED.getValue());
        when(documentFollowDao.queryFollow(USER_ID, DOC_ID)).thenReturn(existing);
        when(documentFollowDao.updateDBById(any(DocumentFollow.class))).thenReturn(1);
        DocumentFollowVO vo = new DocumentFollowVO();
        vo.setDocId(DOC_ID);
        ResultData<Void> result = documentFollowService.followDocument(vo);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(DOC_ID, result.getObjId());
        ArgumentCaptor<DocumentFollow> captor = ArgumentCaptor.forClass(DocumentFollow.class);
        verify(documentFollowDao).updateDBById(captor.capture());
        assertEquals(DeleteFlagEnum.NORMAL.getValue(), captor.getValue().getDeleteFlag());
    }

    /**
     * 取消关注文档时逻辑删除关注记录
     */
    @Test
    void shouldUnfollowDocument() {
        DocumentFollow existing = new DocumentFollow();
        existing.setId(1L);
        existing.setDeleteFlag(DeleteFlagEnum.NORMAL.getValue());
        when(documentFollowDao.queryFollow(USER_ID, DOC_ID)).thenReturn(existing);
        when(documentFollowDao.deleteDBById(any(DocumentFollow.class))).thenReturn(1);
        DocumentFollowVO vo = new DocumentFollowVO();
        vo.setDocId(DOC_ID);
        ResultData<Void> result = documentFollowService.unfollowDocument(vo);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(DOC_ID, result.getObjId());
        verify(documentFollowDao).deleteDBById(any(DocumentFollow.class));
    }

    /**
     * 按当前用户查询关注的文档列表
     */
    @Test
    void shouldQueryFollowDocumentsForCurrentUser() {
        FollowDocumentResult row = new FollowDocumentResult();
        row.setDocId(DOC_ID);
        List<FollowDocumentResult> rows = new ArrayList<>();
        rows.add(row);
        when(documentFollowDao.queryFollowDocumentList(USER_ID, TENANT_ID, 5)).thenReturn(rows);
        List<FollowDocumentResult> result = documentFollowService.queryMyFollowDocuments(5);
        assertEquals(1, result.size());
        verify(documentFollowDao).queryFollowDocumentList(USER_ID, TENANT_ID, 5);
    }

    /**
     * 我的关注文档分页查询按当前用户返回总数与当前页数据
     */
    @Test
    void shouldPageFollowDocumentList() {
        FollowDocumentResult row = new FollowDocumentResult();
        row.setDocId(DOC_ID);
        List<FollowDocumentResult> rows = new ArrayList<>();
        rows.add(row);
        when(documentFollowDao.queryFollowDocumentCount(any(DocumentFollowQuery.class))).thenReturn(1);
        when(documentFollowDao.queryFollowDocumentPageList(any(DocumentFollowQuery.class))).thenReturn(rows);
        DocumentFollowQuery query = new DocumentFollowQuery();
        query.setPageNo(1);
        query.setPageSize(10);
        ResultData<PageResult<FollowDocumentResult>> result = documentFollowService.pageMyFollowDocumentList(query);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(1, result.getData().getTotal());
        assertEquals(1, result.getData().getRows().size());
        assertEquals(USER_ID, query.getUserId());
        assertEquals(TENANT_ID, query.getTenantId());
    }

    /**
     * 查询关注用户id时文档id为空直接返回空列表
     */
    @Test
    void shouldReturnEmptyFollowUsersWhenDocIdNull() {
        List<Long> userIds = documentFollowService.queryFollowUserIds(null);
        assertEquals(0, userIds.size());
    }

    /**
     * 构造文档结果
     * @return 文档结果
     */
    private DocumentResult buildDocument() {
        DocumentResult documentResult = new DocumentResult();
        documentResult.setId(DOC_ID);
        documentResult.setName("测试文档");
        documentResult.setTenantId(TENANT_ID);
        return documentResult;
    }
}