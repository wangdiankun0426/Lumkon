package com.lumkon.test.dms;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.dms.result.DocumentCategoryResult;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.enums.AccountTypeEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.RoleTypeEnum;
import com.lumkon.common.kb.IDocumentEsSync;
import com.lumkon.dao.dms.DocumentDao;
import com.lumkon.dms.service.IDocumentCategoryService;
import com.lumkon.dms.service.impl.DocumentServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doThrow;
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
 * @since 2026-11-30 20:40:00
 * 文档批量移动分类测试
 */
public class DocumentServiceImplMoveTest {
    private static final Long OWNER_KB_ID = 100000000014L;
    private static final Long CATEGORY_ID = 300000000019L;
    private DocumentServiceImpl documentService;
    private DocumentDao documentDao;
    private IDocumentCategoryService documentCategoryService;
    private IDocumentEsSync documentEsSync;

    @BeforeEach
    void setUp() {
        documentService = new DocumentServiceImpl();
        documentDao = mock(DocumentDao.class);
        documentCategoryService = mock(IDocumentCategoryService.class);
        documentEsSync = mock(IDocumentEsSync.class);
        ReflectionTestUtils.setField(documentService, "documentDao", documentDao);
        ReflectionTestUtils.setField(documentService, "documentCategoryService", documentCategoryService);
        ReflectionTestUtils.setField(documentService, "documentEsSync", documentEsSync);
        Session session = new Session();
        session.setTenantId(103L);
        session.setUserId(201L);
        session.setAccountType(AccountTypeEnum.COMMON.getValue());
        session.setRoleType(RoleTypeEnum.ORG_ADMIN.getValue());
        SessionHolder.initLocalSession(session);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 验证移动到未分类：categoryId=0 归一为 null 落库，ES 同步写0
     */
    @Test
    void shouldMoveToUncategorizedWhenCategoryIdZero() {
        DocumentResult doc = this.buildDocument(900000000009L, OWNER_KB_ID);
        when(documentDao.queryDocument(any())).thenReturn(doc);
        when(documentDao.updateCategoryIdByIds(anyList(), any(), any(), any())).thenReturn(1);
        ResultData<Void> result = documentService.batchMoveCategory(List.of(900000000009L), 0L);
        assertEquals(ResultData.OK, result.getCode());
        verify(documentDao).updateCategoryIdByIds(List.of(900000000009L), null, null, 201L);
        verify(documentEsSync).updateCategoryByDocIds(List.of(900000000009L), 0L, "");
    }

    /**
     * 验证跨归属移动被拒绝：文档父级与分类归属不一致时不更新也不刷ES
     */
    @Test
    void shouldRejectMoveWhenOwnerMismatch() {
        DocumentCategoryResult category = new DocumentCategoryResult();
        category.setId(CATEGORY_ID);
        category.setOwnerId(OWNER_KB_ID);
        category.setCode("001");
        when(documentCategoryService.queryCategoryById(CATEGORY_ID)).thenReturn(category);
        DocumentResult doc = this.buildDocument(910000000009L, 800000000014L);
        when(documentDao.queryDocument(any())).thenReturn(doc);
        ResultData<Void> result = documentService.batchMoveCategory(List.of(910000000009L), CATEGORY_ID);
        assertEquals(ErrorCodeEnum.DOCUMENT_CATEGORY_NOT_EXIST.getValue(), result.getCode());
        verify(documentDao, never()).updateCategoryIdByIds(anyList(), any(), any(), any());
        verify(documentEsSync, never()).updateCategoryByDocIds(anyList(), any(), any());
    }

    /**
     * 验证目标分类不存在时直接返回专用错误码
     */
    @Test
    void shouldRejectMoveWhenCategoryMissing() {
        when(documentCategoryService.queryCategoryById(CATEGORY_ID)).thenReturn(null);
        ResultData<Void> result = documentService.batchMoveCategory(List.of(920000000009L), CATEGORY_ID);
        assertEquals(ErrorCodeEnum.DOCUMENT_CATEGORY_NOT_EXIST.getValue(), result.getCode());
    }

    /**
     * 验证ES同步异常被吞掉，移动结果仍按数据库成功返回
     */
    @Test
    void shouldSwallowEsSyncFailureAndReturnOk() {
        DocumentResult doc = this.buildDocument(930000000009L, OWNER_KB_ID);
        when(documentDao.queryDocument(any())).thenReturn(doc);
        when(documentDao.updateCategoryIdByIds(anyList(), any(), any(), any())).thenReturn(1);
        doThrow(new RuntimeException("es down")).when(documentEsSync).updateCategoryByDocIds(anyList(), any(), any());
        DocumentCategoryResult category = new DocumentCategoryResult();
        category.setId(CATEGORY_ID);
        category.setOwnerId(OWNER_KB_ID);
        category.setCode("001");
        when(documentCategoryService.queryCategoryById(CATEGORY_ID)).thenReturn(category);
        ResultData<Void> result = documentService.batchMoveCategory(List.of(930000000009L), CATEGORY_ID);
        assertEquals(ResultData.OK, result.getCode());
        verify(documentDao).updateCategoryIdByIds(List.of(930000000009L), CATEGORY_ID, "001", 201L);
    }

    /**
     * 构造文档结果行
     * @param id 文档id
     * @param prtId 归属对象id
     * @return 文档结果
     */
    private DocumentResult buildDocument(Long id, Long prtId) {
        DocumentResult doc = new DocumentResult();
        doc.setId(id);
        doc.setPrtId(prtId);
        doc.setTenantId(103L);
        doc.setDeleteFlag(1);
        return doc;
    }
}
