package com.lumkon.test.dms;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.dms.entity.DocumentCategory;
import com.lumkon.common.bean.dms.query.DocumentCategoryQuery;
import com.lumkon.common.bean.dms.result.DocumentCategoryResult;
import com.lumkon.common.bean.dms.result.DocumentCountResult;
import com.lumkon.common.bean.dms.vo.DocumentCategoryVO;
import com.lumkon.common.bean.kb.query.KnowledgeQuery;
import com.lumkon.common.bean.kb.result.KnowledgeResult;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.enums.DeleteFlagEnum;
import com.lumkon.common.enums.AccountTypeEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.ObjectTypeEnum;
import com.lumkon.common.enums.RoleTypeEnum;
import com.lumkon.config.redis.RedisService;
import com.lumkon.dao.dms.DocumentCategoryDao;
import com.lumkon.dao.dms.DocumentDao;
import com.lumkon.dao.kb.KnowledgeDao;
import com.lumkon.dao.kg.KgGraphDao;
import com.lumkon.dms.service.impl.DocumentCategoryServiceImpl;
import com.lumkon.manage.BaseService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-30 20:10:00
 * 文档分类服务测试，覆盖层级码生成、重名拦截、环检测、删除保护与子树展开
 */
public class DocumentCategoryServiceImplTest {
    private static final Long OWNER_KB_ID = 100000000014L;
    private static final Long TENANT_ID = 103L;
    private DocumentCategoryServiceImpl categoryService;
    private DocumentCategoryDao documentCategoryDao;
    private DocumentDao documentDao;
    private KnowledgeDao knowledgeDao;
    private RedisService redisService;

    @BeforeEach
    void setUp() throws Exception {
        categoryService = spy(new DocumentCategoryServiceImpl());
        documentCategoryDao = mock(DocumentCategoryDao.class);
        documentDao = mock(DocumentDao.class);
        knowledgeDao = mock(KnowledgeDao.class);
        redisService = mock(RedisService.class);
        ReflectionTestUtils.setField(categoryService, "documentCategoryDao", documentCategoryDao);
        ReflectionTestUtils.setField(categoryService, "documentDao", documentDao);
        ReflectionTestUtils.setField(categoryService, "knowledgeDao", knowledgeDao);
        ReflectionTestUtils.setField(categoryService, "kgGraphDao", mock(KgGraphDao.class));
        ReflectionTestUtils.setField(categoryService, "redisService", redisService);
        Field parentRedisField = BaseService.class.getDeclaredField("redisService");
        parentRedisField.setAccessible(true);
        parentRedisField.set(categoryService, redisService);
        Session session = new Session();
        session.setTenantId(TENANT_ID);
        session.setUserId(201L);
        session.setAccountType(AccountTypeEnum.COMMON.getValue());
        session.setRoleType(RoleTypeEnum.ORG_ADMIN.getValue());
        SessionHolder.initLocalSession(session);
        KnowledgeResult knowledge = new KnowledgeResult();
        knowledge.setId(OWNER_KB_ID);
        knowledge.setTenantId(TENANT_ID);
        knowledge.setDeleteFlag(DeleteFlagEnum.NORMAL.getValue());
        when(knowledgeDao.queryKnowledge(any(KnowledgeQuery.class))).thenReturn(knowledge);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 验证根级新增成功：id后两位为分类类型值19、层级码为三位001、租户取归属知识库租户
     */
    @Test
    void shouldCreateRootCategoryWithFixedTailId() {
        doReturn(200000000019L).when(categoryService).genObjectId(ObjectTypeEnum.DOCUMENT_CATEGORY);
        when(documentCategoryDao.queryDocumentCategoryList(any(DocumentCategoryQuery.class))).thenReturn(new ArrayList<>());
        when(documentCategoryDao.insertDB(any(DocumentCategory.class))).thenReturn(1);
        when(redisService.incr(any(String.class), anyLong())).thenReturn(1L);
        DocumentCategoryVO vo = new DocumentCategoryVO();
        vo.setBaseId(OWNER_KB_ID);
        vo.setName("01-产品与市场");
        ResultData<Void> result = categoryService.createCategory(vo);
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<DocumentCategory> captor = ArgumentCaptor.forClass(DocumentCategory.class);
        verify(documentCategoryDao).insertDB(captor.capture());
        DocumentCategory saved = captor.getValue();
        assertEquals(19L, saved.getId() % 100);
        assertEquals("001", saved.getCode());
        assertEquals(0L, saved.getPrtId().longValue());
        assertEquals(TENANT_ID, saved.getTenantId());
        assertEquals(14, saved.getBaseType().intValue());
    }

    /**
     * 验证子级新增层级码为父码追加三位分段
     */
    @Test
    void shouldCreateChildCategoryWithParentCodePrefix() {
        DocumentCategoryResult parent = this.buildCategory(500000000019L, 0L, "001", OWNER_KB_ID);
        List<DocumentCategoryResult> parents = new ArrayList<>();
        parents.add(parent);
        when(documentCategoryDao.queryDocumentCategory(any(DocumentCategoryQuery.class))).thenReturn(parent);
        when(documentCategoryDao.queryDocumentCategoryList(any(DocumentCategoryQuery.class))).thenReturn(new ArrayList<>());
        doReturn(200000000019L).when(categoryService).genObjectId(ObjectTypeEnum.DOCUMENT_CATEGORY);
        when(documentCategoryDao.insertDB(any(DocumentCategory.class))).thenReturn(1);
        when(redisService.incr(any(String.class), anyLong())).thenReturn(2L);
        DocumentCategoryVO vo = new DocumentCategoryVO();
        vo.setBaseId(OWNER_KB_ID);
        vo.setPrtId(parent.getId());
        vo.setName("02-竞品");
        ResultData<Void> result = categoryService.createCategory(vo);
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<DocumentCategory> captor = ArgumentCaptor.forClass(DocumentCategory.class);
        verify(documentCategoryDao).insertDB(captor.capture());
        assertEquals("001002", captor.getValue().getCode());
    }

    /**
     * 验证同父级重名被拦截，不产生插入
     */
    @Test
    void shouldRejectDuplicateNameUnderSameParent() {
        DocumentCategoryResult existed = this.buildCategory(600000000019L, 0L, "001", OWNER_KB_ID);
        List<DocumentCategoryResult> rows = new ArrayList<>();
        rows.add(existed);
        when(documentCategoryDao.queryDocumentCategoryList(any(DocumentCategoryQuery.class))).thenReturn(rows);
        DocumentCategoryVO vo = new DocumentCategoryVO();
        vo.setBaseId(OWNER_KB_ID);
        vo.setName("01-产品与市场");
        ResultData<Void> result = categoryService.createCategory(vo);
        assertEquals(ErrorCodeEnum.DOCUMENT_CATEGORY_NAME_EXIST.getValue(), result.getCode());
    }

    /**
     * 验证把父级设为自身子树分类时按码前缀判环拦截
     */
    @Test
    void shouldRejectMoveIntoOwnSubtree() {
        DocumentCategoryResult self = this.buildCategory(700000000019L, 0L, "001", OWNER_KB_ID);
        DocumentCategoryResult child = this.buildCategory(710000000019L, self.getId(), "001001", OWNER_KB_ID);
        when(documentCategoryDao.queryDocumentCategory(any(DocumentCategoryQuery.class))).thenReturn(self, child);
        DocumentCategoryVO vo = new DocumentCategoryVO();
        vo.setId(self.getId());
        vo.setPrtId(child.getId());
        ResultData<Void> result = categoryService.updateCategory(vo);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), result.getCode());
    }

    /**
     * 验证换父级成功：分类表与文档表冗余码按前缀重编，仅数据库操作不触碰ES
     */
    @Test
    void shouldReparentWithDbCodeRewrite() {
        DocumentCategoryResult self = this.buildCategory(850000000019L, 0L, "001", OWNER_KB_ID);
        DocumentCategoryResult parent = this.buildCategory(860000000019L, 0L, "002", OWNER_KB_ID);
        when(documentCategoryDao.queryDocumentCategory(any(DocumentCategoryQuery.class))).thenReturn(self, parent);
        when(documentCategoryDao.queryDocumentCategoryList(any(DocumentCategoryQuery.class))).thenReturn(new ArrayList<>());
        when(redisService.incr(any(String.class), anyLong())).thenReturn(7L);
        when(documentCategoryDao.updateDBById(any(DocumentCategory.class))).thenReturn(1);
        DocumentCategoryVO vo = new DocumentCategoryVO();
        vo.setId(self.getId());
        vo.setPrtId(parent.getId());
        ResultData<Void> result = categoryService.updateCategory(vo);
        assertEquals(ResultData.OK, result.getCode());
        verify(documentCategoryDao).replaceCodePrefix(OWNER_KB_ID, "001", "002007", 201L);
        verify(documentDao).replaceCategoryCodePrefix(OWNER_KB_ID, "001", "002007");
    }

    /**
     * 验证存在子分类时删除被拦截并返回专用错误码
     */
    @Test
    void shouldRejectDeleteWithChild() {
        DocumentCategoryResult self = this.buildCategory(800000000019L, 0L, "001", OWNER_KB_ID);
        when(documentCategoryDao.queryDocumentCategory(any(DocumentCategoryQuery.class))).thenReturn(self);
        when(documentCategoryDao.queryDocumentCategoryCount(any(DocumentCategoryQuery.class))).thenReturn(2);
        DocumentCategoryVO vo = new DocumentCategoryVO();
        vo.setId(self.getId());
        ResultData<Void> result = categoryService.deleteCategory(vo);
        assertEquals(ErrorCodeEnum.DOCUMENT_CATEGORY_HAS_CHILD.getValue(), result.getCode());
    }

    /**
     * 验证分类下存在文档时删除被拦截并返回专用错误码
     */
    @Test
    void shouldRejectDeleteWithDocument() {
        DocumentCategoryResult self = this.buildCategory(810000000019L, 0L, "001", OWNER_KB_ID);
        when(documentCategoryDao.queryDocumentCategory(any(DocumentCategoryQuery.class))).thenReturn(self);
        when(documentCategoryDao.queryDocumentCategoryCount(any(DocumentCategoryQuery.class))).thenReturn(0);
        when(documentDao.queryDocumentCountGroupByCategory(OWNER_KB_ID)).thenReturn(this.buildCountRows(self.getId(), 3));
        DocumentCategoryVO vo = new DocumentCategoryVO();
        vo.setId(self.getId());
        ResultData<Void> result = categoryService.deleteCategory(vo);
        assertEquals(ErrorCodeEnum.DOCUMENT_CATEGORY_HAS_DOCUMENT.getValue(), result.getCode());
    }

    /**
     * 验证按名称精确查询命中与参数守护
     */
    @Test
    void shouldQueryCategoryByNameWithGuard() {
        DocumentCategoryResult row = this.buildCategory(21L, 0L, "001", OWNER_KB_ID);
        List<DocumentCategoryResult> rows = new ArrayList<>();
        rows.add(row);
        when(documentCategoryDao.queryDocumentCategoryList(any(DocumentCategoryQuery.class))).thenReturn(rows);
        DocumentCategoryResult found = categoryService.queryCategoryByName(OWNER_KB_ID, 0L, "01-产品与市场");
        assertEquals(21L, found.getId().longValue());
        DocumentCategoryResult nullParam = categoryService.queryCategoryByName(null, 0L, "abc");
        assertNull(nullParam);
    }

    /**
     * 验证本人资料库可创建分类，归属类型为用户且租户取会话租户
     */
    @Test
    void shouldCreatePersonalCategoryForCurrentUser() {
        Long userId = 201L;
        doReturn(210000000019L).when(categoryService).genObjectId(ObjectTypeEnum.DOCUMENT_CATEGORY);
        when(documentCategoryDao.queryDocumentCategoryList(any(DocumentCategoryQuery.class))).thenReturn(new ArrayList<>());
        when(documentCategoryDao.insertDB(any(DocumentCategory.class))).thenReturn(1);
        when(redisService.incr(any(String.class), anyLong())).thenReturn(1L);
        DocumentCategoryVO vo = new DocumentCategoryVO();
        vo.setBaseId(userId);
        vo.setName("我的资料");
        ResultData<Void> result = categoryService.createCategory(vo);
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<DocumentCategory> captor = ArgumentCaptor.forClass(DocumentCategory.class);
        verify(documentCategoryDao).insertDB(captor.capture());
        DocumentCategory saved = captor.getValue();
        assertEquals(userId, saved.getBaseId());
        assertEquals(ObjectTypeEnum.USER.getValue(), saved.getBaseType());
        assertEquals(TENANT_ID, saved.getTenantId());
    }

    /**
     * 验证共享库可创建分类，归属类型为租户且租户取会话租户
     */
    @Test
    void shouldCreateSharedCategoryForCurrentTenant() {
        doReturn(220000000019L).when(categoryService).genObjectId(ObjectTypeEnum.DOCUMENT_CATEGORY);
        when(documentCategoryDao.queryDocumentCategoryList(any(DocumentCategoryQuery.class))).thenReturn(new ArrayList<>());
        when(documentCategoryDao.insertDB(any(DocumentCategory.class))).thenReturn(1);
        when(redisService.incr(any(String.class), anyLong())).thenReturn(1L);
        DocumentCategoryVO vo = new DocumentCategoryVO();
        vo.setBaseId(TENANT_ID);
        vo.setName("共享资料");
        ResultData<Void> result = categoryService.createCategory(vo);
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<DocumentCategory> captor = ArgumentCaptor.forClass(DocumentCategory.class);
        verify(documentCategoryDao).insertDB(captor.capture());
        DocumentCategory saved = captor.getValue();
        assertEquals(TENANT_ID, saved.getBaseId());
        assertEquals(ObjectTypeEnum.TENANT.getValue(), saved.getBaseType());
        assertEquals(TENANT_ID, saved.getTenantId());
    }

    /**
     * 共享库分类树保留角色数据权限过滤条件
     */
    @Test
    void shouldKeepDataScopeForSharedCategoryTree() {
        when(documentCategoryDao.queryDocumentCategoryList(any(DocumentCategoryQuery.class))).thenReturn(new ArrayList<>());
        DocumentCategoryQuery query = new DocumentCategoryQuery();
        query.setBaseId(TENANT_ID);
        query.setDataScopeSQL("and (created_by = 201)");
        categoryService.queryCategoryTreeList(query);
        ArgumentCaptor<DocumentCategoryQuery> captor = ArgumentCaptor.forClass(DocumentCategoryQuery.class);
        verify(documentCategoryDao).queryDocumentCategoryList(captor.capture());
        assertEquals("and (created_by = 201)", captor.getValue().getDataScopeSQL());
    }

    /**
     * 知识库分类树不追加角色数据权限过滤条件
     */
    @Test
    void shouldClearDataScopeForKnowledgeCategoryTree() {
        when(documentCategoryDao.queryDocumentCategoryList(any(DocumentCategoryQuery.class))).thenReturn(new ArrayList<>());
        DocumentCategoryQuery query = new DocumentCategoryQuery();
        query.setBaseId(OWNER_KB_ID);
        query.setDataScopeSQL("and (created_by = 201)");
        categoryService.queryCategoryTreeList(query);
        ArgumentCaptor<DocumentCategoryQuery> captor = ArgumentCaptor.forClass(DocumentCategoryQuery.class);
        verify(documentCategoryDao).queryDocumentCategoryList(captor.capture());
        assertEquals("", captor.getValue().getDataScopeSQL());
    }

    /**
     * 构造分类查询结果行
     * @param id 分类id
     * @param prtId 父分类id
     * @param code 层级节点码
     * @param baseId 归属对象id
     * @return 分类结果
     */
    private DocumentCategoryResult buildCategory(Long id, Long prtId, String code, Long baseId) {
        DocumentCategoryResult category = new DocumentCategoryResult();
        category.setId(id);
        category.setPrtId(prtId);
        category.setCode(code);
        category.setBaseId(baseId);
        category.setName("cat-" + id);
        category.setTenantId(TENANT_ID);
        category.setDeleteFlag(DeleteFlagEnum.NORMAL.getValue());
        return category;
    }

    /**
     * 构造分类文档计数行
     * @param categoryId 分类id
     * @param count 文档数量
     * @return 计数行列表
     */
    private List<DocumentCountResult> buildCountRows(Long categoryId, int count) {
        DocumentCountResult row = new DocumentCountResult();
        row.setCategoryId(categoryId);
        row.setDocumentCount(count);
        List<DocumentCountResult> rows = new ArrayList<>();
        rows.add(row);
        return rows;
    }
}
