package com.lumkon.test.kg;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.kg.entity.KgEntity;
import com.lumkon.common.bean.kg.entity.KgGraph;
import com.lumkon.common.bean.kg.entity.KgRelation;
import com.lumkon.common.bean.kg.query.KgEntityQuery;
import com.lumkon.common.bean.kg.query.KgGraphQuery;
import com.lumkon.common.bean.kg.query.KgRelationQuery;
import com.lumkon.common.bean.kg.result.KgEntityResult;
import com.lumkon.common.bean.kg.result.KgGraphResult;
import com.lumkon.common.bean.kg.result.KgRelationResult;
import com.lumkon.common.bean.kg.vo.KgGraphVO;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.enums.AccountTypeEnum;
import com.lumkon.common.enums.DocumentEventStatusEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.ObjectTypeEnum;
import com.lumkon.dao.dms.DocumentEventDao;
import com.lumkon.dao.kg.KgEntityDao;
import com.lumkon.dao.kg.KgGraphDao;
import com.lumkon.dao.kg.KgRelationDao;
import com.lumkon.kg.service.impl.KgGraphServiceImpl;
import com.lumkon.kg.store.KgGraphStore;
import com.lumkon.kg.store.KgVectorStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 10:00:00
 * 图谱Schema校验变更提示与重新抽取测试
 */
public class KgGraphSchemaTest {
    private static final Long GRAPH_ID = 10016L;
    private KgGraphServiceImpl kgGraphService;
    private KgGraphDao kgGraphDao;
    private KgEntityDao kgEntityDao;
    private KgRelationDao kgRelationDao;
    private DocumentEventDao documentEventDao;
    private KgGraphStore kgGraphStore;
    private KgVectorStore kgVectorStore;

    @BeforeEach
    void setUp() {
        kgGraphService = new KgGraphServiceImpl();
        kgGraphDao = mock(KgGraphDao.class);
        kgEntityDao = mock(KgEntityDao.class);
        kgRelationDao = mock(KgRelationDao.class);
        documentEventDao = mock(DocumentEventDao.class);
        kgGraphStore = mock(KgGraphStore.class);
        kgVectorStore = mock(KgVectorStore.class);
        ReflectionTestUtils.setField(kgGraphService, "kgGraphDao", kgGraphDao);
        ReflectionTestUtils.setField(kgGraphService, "kgEntityDao", kgEntityDao);
        ReflectionTestUtils.setField(kgGraphService, "kgRelationDao", kgRelationDao);
        ReflectionTestUtils.setField(kgGraphService, "documentEventDao", documentEventDao);
        ReflectionTestUtils.setField(kgGraphService, "kgGraphStore", kgGraphStore);
        ReflectionTestUtils.setField(kgGraphService, "kgVectorStore", kgVectorStore);
        Session session = new Session();
        session.setUserId(101L);
        session.setAccountType(AccountTypeEnum.SITE_ADMIN.getValue());
        SessionHolder.initLocalSession(session);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 验证Schema变更且图谱已有实体时保存成功并带回重抽建议消息
     */
    @Test
    void shouldWarnWhenSchemaChangedWithEntities() {
        KgGraphResult graphResult = this.buildGraphResult();
        when(kgGraphDao.queryKgGraph(any(KgGraphQuery.class))).thenReturn(graphResult);
        when(kgGraphDao.updateDBById(any(KgGraph.class))).thenReturn(1);
        when(kgEntityDao.queryKgEntityCount(any(KgEntityQuery.class))).thenReturn(3);
        KgGraphVO kgGraphVO = new KgGraphVO();
        kgGraphVO.setId(GRAPH_ID);
        kgGraphVO.setEntityTypes("[{\"name\":\"人物\",\"description\":\"真实或虚构的人\"}]");
        ResultData<Void> result = kgGraphService.updateKgGraph(kgGraphVO);
        assertEquals(ResultData.OK, result.getCode());
        assertNotNull(result.getMessage());
    }

    /**
     * 验证Schema变更但图谱无实体时保存成功且不提示重抽
     */
    @Test
    void shouldNotWarnWhenSchemaChangedWithoutEntities() {
        KgGraphResult graphResult = this.buildGraphResult();
        when(kgGraphDao.queryKgGraph(any(KgGraphQuery.class))).thenReturn(graphResult);
        when(kgGraphDao.updateDBById(any(KgGraph.class))).thenReturn(1);
        when(kgEntityDao.queryKgEntityCount(any(KgEntityQuery.class))).thenReturn(0);
        KgGraphVO kgGraphVO = new KgGraphVO();
        kgGraphVO.setId(GRAPH_ID);
        kgGraphVO.setEntityTypes("[{\"name\":\"人物\",\"description\":\"真实或虚构的人\"}]");
        ResultData<Void> result = kgGraphService.updateKgGraph(kgGraphVO);
        assertEquals(ResultData.OK, result.getCode());
        assertNull(result.getMessage());
    }

    /**
     * 验证Schema未变更时即使有实体也不提示重抽
     */
    @Test
    void shouldNotWarnWhenSchemaUnchanged() {
        KgGraphResult graphResult = this.buildGraphResult();
        when(kgGraphDao.queryKgGraph(any(KgGraphQuery.class))).thenReturn(graphResult);
        when(kgGraphDao.updateDBById(any(KgGraph.class))).thenReturn(1);
        KgGraphVO kgGraphVO = new KgGraphVO();
        kgGraphVO.setId(GRAPH_ID);
        kgGraphVO.setEntityTypes("[{\"name\":\"人物\"}]");
        ResultData<Void> result = kgGraphService.updateKgGraph(kgGraphVO);
        assertEquals(ResultData.OK, result.getCode());
        assertNull(result.getMessage());
    }

    /**
     * 验证非法Schema名称重复时返回参数错误且不执行更新
     */
    @Test
    void shouldRejectInvalidSchemaOnUpdate() {
        KgGraphResult graphResult = this.buildGraphResult();
        when(kgGraphDao.queryKgGraph(any(KgGraphQuery.class))).thenReturn(graphResult);
        KgGraphVO kgGraphVO = new KgGraphVO();
        kgGraphVO.setId(GRAPH_ID);
        kgGraphVO.setEntityTypes("[{\"name\":\"人物\"},{\"name\":\"人物\"}]");
        ResultData<Void> result = kgGraphService.updateKgGraph(kgGraphVO);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), result.getCode());
        verify(kgGraphDao, never()).updateDBById(any(KgGraph.class));
    }

    /**
     * 验证创建时关系端点引用未知实体类型返回参数错误且不入库
     */
    @Test
    void shouldRejectUnknownEndpointOnCreate() {
        KgGraphVO kgGraphVO = new KgGraphVO();
        kgGraphVO.setName("测试图谱");
        kgGraphVO.setEntityTypes("[{\"name\":\"人物\"}]");
        kgGraphVO.setRelationTypes("[{\"name\":\"属于\",\"headType\":\"未知类型\"}]");
        ResultData<Void> result = kgGraphService.createKgGraph(kgGraphVO);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), result.getCode());
        verify(kgGraphDao, never()).insertDB(any(KgGraph.class));
    }

    /**
     * 验证重抽缺少id返回参数错误，图谱不存在返回图谱不存在错误
     */
    @Test
    void shouldGuardRebuildParamAndExistence() {
        ResultData<Void> blankResult = kgGraphService.rebuildKgGraph(new KgGraphVO());
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), blankResult.getCode());
        when(kgGraphDao.queryKgGraph(any(KgGraphQuery.class))).thenReturn(null);
        KgGraphVO kgGraphVO = new KgGraphVO();
        kgGraphVO.setId(GRAPH_ID);
        ResultData<Void> missingResult = kgGraphService.rebuildKgGraph(kgGraphVO);
        assertEquals(ErrorCodeEnum.KG_GRAPH_NOT_EXIST.getValue(), missingResult.getCode());
    }

    /**
     * 验证重抽成功清空全部实体关系与双存储，并按图谱类型重置已完成分块的文档事件
     */
    @Test
    void shouldRebuildClearAllAndResetEvents() {
        KgGraphResult graphResult = this.buildGraphResult();
        when(kgGraphDao.queryKgGraph(any(KgGraphQuery.class))).thenReturn(graphResult);
        List<KgEntityResult> entityList = this.buildEntityResults();
        when(kgEntityDao.queryKgEntityList(any(KgEntityQuery.class))).thenReturn(entityList);
        List<KgRelationResult> relationList = this.buildRelationResults();
        when(kgRelationDao.queryKgRelationList(any(KgRelationQuery.class))).thenReturn(relationList);
        when(documentEventDao.resetGraphStatusByGraphId(any(), any(), any(), any())).thenReturn(2);
        KgGraphVO kgGraphVO = new KgGraphVO();
        kgGraphVO.setId(GRAPH_ID);
        ResultData<Void> result = kgGraphService.rebuildKgGraph(kgGraphVO);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(GRAPH_ID, result.getObjId());
        verify(kgEntityDao, times(2)).deleteDBById(any(KgEntity.class));
        verify(kgRelationDao, times(1)).deleteDBById(any(KgRelation.class));
        verify(kgGraphStore).deleteByGraphId(GRAPH_ID);
        verify(kgVectorStore).deleteByGraphId(GRAPH_ID);
        Integer documentType = ObjectTypeEnum.KG_GRAPH.getValue();
        Integer pendingStatus = DocumentEventStatusEnum.PENDING.getValue();
        Integer successStatus = DocumentEventStatusEnum.SUCCESS.getValue();
        verify(documentEventDao).resetGraphStatusByGraphId(eq(GRAPH_ID), eq(documentType), eq(pendingStatus), eq(successStatus));
    }

    /**
     * 构造存量图谱数据
     * @return 图谱结果
     */
    private KgGraphResult buildGraphResult() {
        KgGraphResult graphResult = new KgGraphResult();
        graphResult.setId(GRAPH_ID);
        graphResult.setName("测试图谱");
        graphResult.setEntityTypes("[{\"name\":\"人物\"}]");
        graphResult.setRelationTypes("[{\"name\":\"属于\"}]");
        return graphResult;
    }

    /**
     * 构造两条存量实体
     * @return 实体列表
     */
    private List<KgEntityResult> buildEntityResults() {
        List<KgEntityResult> list = new ArrayList<>();
        KgEntityResult first = new KgEntityResult();
        first.setId(11L);
        first.setName("张三");
        list.add(first);
        KgEntityResult second = new KgEntityResult();
        second.setId(12L);
        second.setName("张三丰");
        list.add(second);
        return list;
    }

    /**
     * 构造一条存量关系
     * @return 关系列表
     */
    private List<KgRelationResult> buildRelationResults() {
        List<KgRelationResult> list = new ArrayList<>();
        KgRelationResult relation = new KgRelationResult();
        relation.setId(21L);
        list.add(relation);
        return list;
    }
}
