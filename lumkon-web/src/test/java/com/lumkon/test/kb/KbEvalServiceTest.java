package com.lumkon.test.kb;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.bean.kb.entity.KbEvalItem;
import com.lumkon.common.bean.kb.entity.KbEvalRun;
import com.lumkon.common.bean.kb.entity.KbEvalSet;
import com.lumkon.common.bean.kb.query.KbEvalRunQuery;
import com.lumkon.common.bean.kb.query.KbEvalSetQuery;
import com.lumkon.common.bean.kb.result.KbEvalItemCountResult;
import com.lumkon.common.bean.kb.result.KbEvalItemResult;
import com.lumkon.common.bean.kb.result.KbEvalRunItemResult;
import com.lumkon.common.bean.kb.result.KbEvalRunResult;
import com.lumkon.common.bean.kb.result.KbEvalSetResult;
import com.lumkon.common.bean.kb.vo.KbEvalItemBatchVO;
import com.lumkon.common.bean.kb.vo.KbEvalItemVO;
import com.lumkon.common.bean.kb.vo.KbEvalRunVO;
import com.lumkon.common.bean.kb.vo.KbEvalSetVO;
import com.lumkon.common.bean.kb.result.KnowledgeResult;
import com.lumkon.common.bean.llm.result.ModelResult;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.bean.sys.result.UserResult;
import com.lumkon.common.enums.AccountTypeEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.EvalRunStatusEnum;
import com.lumkon.dao.dms.DocumentDao;
import com.lumkon.dao.kb.KbEvalItemDao;
import com.lumkon.dao.kb.KbEvalRunDao;
import com.lumkon.dao.kb.KbEvalRunItemDao;
import com.lumkon.dao.kb.KbEvalSetDao;
import com.lumkon.dao.kb.KnowledgeDao;
import com.lumkon.dao.llm.ModelDao;
import com.lumkon.dao.sys.UserDao;
import com.lumkon.kb.eval.KbEvalRunner;
import com.lumkon.kb.service.impl.KbEvalItemServiceImpl;
import com.lumkon.kb.service.impl.KbEvalRunServiceImpl;
import com.lumkon.kb.service.impl.KbEvalSetServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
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
 * @since 2026-11-20 16:00:00
 * 检索评测集、题目与运行服务测试
 */
public class KbEvalServiceTest {
    private KbEvalSetServiceImpl setService;
    private KbEvalItemServiceImpl itemService;
    private KbEvalRunServiceImpl runService;
    private KbEvalSetDao kbEvalSetDao;
    private KbEvalItemDao kbEvalItemDao;
    private KbEvalRunDao kbEvalRunDao;
    private KbEvalRunItemDao kbEvalRunItemDao;
    private KnowledgeDao knowledgeDao;
    private ModelDao modelDao;
    private DocumentDao documentDao;
    private UserDao userDao;
    private KbEvalRunner kbEvalRunner;

    @BeforeEach
    void setUp() {
        setService = spy(new KbEvalSetServiceImpl());
        itemService = spy(new KbEvalItemServiceImpl());
        runService = spy(new KbEvalRunServiceImpl());
        kbEvalSetDao = mock(KbEvalSetDao.class);
        kbEvalItemDao = mock(KbEvalItemDao.class);
        kbEvalRunDao = mock(KbEvalRunDao.class);
        kbEvalRunItemDao = mock(KbEvalRunItemDao.class);
        knowledgeDao = mock(KnowledgeDao.class);
        modelDao = mock(ModelDao.class);
        documentDao = mock(DocumentDao.class);
        userDao = mock(UserDao.class);
        kbEvalRunner = mock(KbEvalRunner.class);
        ReflectionTestUtils.setField(setService, "kbEvalSetDao", kbEvalSetDao);
        ReflectionTestUtils.setField(setService, "kbEvalItemDao", kbEvalItemDao);
        ReflectionTestUtils.setField(setService, "knowledgeDao", knowledgeDao);
        ReflectionTestUtils.setField(setService, "userDao", userDao);
        ReflectionTestUtils.setField(itemService, "kbEvalItemDao", kbEvalItemDao);
        ReflectionTestUtils.setField(itemService, "kbEvalSetDao", kbEvalSetDao);
        ReflectionTestUtils.setField(itemService, "userDao", userDao);
        ReflectionTestUtils.setField(runService, "kbEvalRunDao", kbEvalRunDao);
        ReflectionTestUtils.setField(runService, "kbEvalRunItemDao", kbEvalRunItemDao);
        ReflectionTestUtils.setField(runService, "kbEvalSetDao", kbEvalSetDao);
        ReflectionTestUtils.setField(runService, "kbEvalItemDao", kbEvalItemDao);
        ReflectionTestUtils.setField(runService, "knowledgeDao", knowledgeDao);
        ReflectionTestUtils.setField(runService, "modelDao", modelDao);
        ReflectionTestUtils.setField(runService, "documentDao", documentDao);
        ReflectionTestUtils.setField(runService, "kbEvalRunner", kbEvalRunner);
        ReflectionTestUtils.setField(runService, "userDao", userDao);
        Session session = new Session();
        session.setUserId(101L);
        session.setTenantId(0L);
        session.setAccountType(AccountTypeEnum.SITE_ADMIN.getValue());
        SessionHolder.initLocalSession(session);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 验证创建评测集名称为空时返回无效参数，不写数据库
     */
    @Test
    void shouldRejectCreateWithoutName() {
        KbEvalSetVO evalSetVO = new KbEvalSetVO();
        ResultData<Void> result = setService.createEvalSet(evalSetVO);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), result.getCode());
        verify(kbEvalSetDao, never()).insertDB(any(KbEvalSet.class));
    }

    /**
     * 验证站点管理员创建评测集不手工构造id交由数据库自增，不强制覆盖租户
     */
    @Test
    void shouldCreateEvalSetWithAutoId() {
        when(kbEvalSetDao.insertDB(any(KbEvalSet.class))).thenReturn(1);
        KbEvalSetVO evalSetVO = new KbEvalSetVO();
        evalSetVO.setName("回归评测集");
        ResultData<Void> result = setService.createEvalSet(evalSetVO);
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<KbEvalSet> setCaptor = ArgumentCaptor.forClass(KbEvalSet.class);
        verify(kbEvalSetDao).insertDB(setCaptor.capture());
        assertNull(setCaptor.getValue().getId());
        assertEquals("回归评测集", setCaptor.getValue().getName());
        assertNull(setCaptor.getValue().getTenantId());
    }

    /**
     * 验证普通用户创建评测集强制归属当前会话租户
     */
    @Test
    void shouldForceTenantOnCreateForCommonUser() {
        Session session = new Session();
        session.setUserId(201L);
        session.setTenantId(103L);
        session.setAccountType(AccountTypeEnum.COMMON.getValue());
        SessionHolder.initLocalSession(session);
        when(kbEvalSetDao.insertDB(any(KbEvalSet.class))).thenReturn(1);
        KbEvalSetVO evalSetVO = new KbEvalSetVO();
        evalSetVO.setName("租户评测集");
        ResultData<Void> result = setService.createEvalSet(evalSetVO);
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<KbEvalSet> setCaptor = ArgumentCaptor.forClass(KbEvalSet.class);
        verify(kbEvalSetDao).insertDB(setCaptor.capture());
        assertEquals(103L, setCaptor.getValue().getTenantId());
    }

    /**
     * 验证修改不存在的评测集返回评测集不存在，不执行更新
     */
    @Test
    void shouldRejectUpdateWhenSetMissing() {
        when(kbEvalSetDao.queryEvalSet(any())).thenReturn(null);
        KbEvalSetVO evalSetVO = new KbEvalSetVO();
        evalSetVO.setId(1019L);
        evalSetVO.setName("改名");
        ResultData<Void> result = setService.updateEvalSet(evalSetVO);
        assertEquals(ErrorCodeEnum.EVAL_SET_NOT_EXIST.getValue(), result.getCode());
        verify(kbEvalSetDao, never()).updateDBById(any(KbEvalSet.class));
    }

    /**
     * 验证删除评测集级联逻辑删除题目，删除人为当前会话用户
     */
    @Test
    void shouldCascadeDeleteItems() {
        KbEvalSetResult set = buildSetResult(1019L, 5L);
        when(kbEvalSetDao.queryEvalSet(any())).thenReturn(set);
        when(kbEvalSetDao.deleteDBById(any(KbEvalSet.class))).thenReturn(1);
        KbEvalSetVO evalSetVO = new KbEvalSetVO();
        evalSetVO.setId(1019L);
        ResultData<Void> result = setService.deleteEvalSet(evalSetVO);
        assertEquals(ResultData.OK, result.getCode());
        verify(kbEvalItemDao).deleteBySetId(1019L, 101L);
    }

    /**
     * 验证评测集分页补充知识库名称、题目数量与创建人名称
     */
    @Test
    void shouldSupplyKbNameAndItemCountOnPage() {
        KbEvalSetResult set = buildSetResult(1019L, 5L);
        set.setCreatedBy(101L);
        List<KbEvalSetResult> rows = new ArrayList<>();
        rows.add(set);
        when(kbEvalSetDao.queryEvalSetCount(any())).thenReturn(1);
        when(kbEvalSetDao.queryEvalSetList(any())).thenReturn(rows);
        KbEvalItemCountResult countResult = new KbEvalItemCountResult();
        countResult.setSetId(1019L);
        countResult.setItemCount(5);
        List<KbEvalItemCountResult> countList = new ArrayList<>();
        countList.add(countResult);
        when(kbEvalItemDao.queryEvalItemCountList(anyList())).thenReturn(countList);
        KnowledgeResult knowledge = new KnowledgeResult();
        knowledge.setId(5L);
        knowledge.setName("产品文档库");
        List<KnowledgeResult> knowledgeList = new ArrayList<>();
        knowledgeList.add(knowledge);
        when(knowledgeDao.queryKnowledgeList(any())).thenReturn(knowledgeList);
        UserResult user = new UserResult();
        user.setId(101L);
        user.setName("系统管理员");
        List<UserResult> userList = new ArrayList<>();
        userList.add(user);
        when(userDao.queryUserList(any())).thenReturn(userList);
        ResultData<PageResult<KbEvalSetResult>> result = setService.pageEvalSetList(null);
        assertEquals(ResultData.OK, result.getCode());
        KbEvalSetResult row = result.getData().getRows().get(0);
        assertEquals("产品文档库", row.getKbName());
        assertEquals(5, row.getItemCount());
        assertEquals("系统管理员", row.getCreatedByName());
    }

    /**
     * 验证评测集详情附带题目列表并回填题目数量
     */
    @Test
    void shouldReturnItemsOnDetail() {
        KbEvalSetResult set = buildSetResult(1019L, 5L);
        when(kbEvalSetDao.queryEvalSet(any())).thenReturn(set);
        KbEvalItemResult item = buildItemResult("问题一", "9,7");
        List<KbEvalItemResult> items = new ArrayList<>();
        items.add(item);
        when(kbEvalItemDao.queryEvalItemList(any())).thenReturn(items);
        KbEvalSetQuery query = new KbEvalSetQuery();
        query.setId(1019L);
        ResultData<KbEvalSetResult> result = setService.queryEvalSetDetail(query);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(1, result.getData().getItems().size());
        assertEquals(1, result.getData().getItemCount());
    }

    /**
     * 验证保存题目先按评测集逻辑删除旧题目再逐条新增，新题目id交由数据库自增
     */
    @Test
    void shouldReplaceItemsOnSave() {
        KbEvalSetResult set = buildSetResult(1019L, 5L);
        when(kbEvalSetDao.queryEvalSet(any())).thenReturn(set);
        when(kbEvalItemDao.insertDB(any(KbEvalItem.class))).thenReturn(1);
        KbEvalItemVO first = new KbEvalItemVO();
        first.setQuestion("问题一");
        first.setExpectDocIds("9,7");
        KbEvalItemVO second = new KbEvalItemVO();
        second.setQuestion("问题二");
        List<KbEvalItemVO> itemVOList = new ArrayList<>();
        itemVOList.add(first);
        itemVOList.add(second);
        KbEvalItemBatchVO batchVO = new KbEvalItemBatchVO();
        batchVO.setSetId(1019L);
        batchVO.setItems(itemVOList);
        ResultData<Void> result = itemService.saveEvalItems(batchVO);
        assertEquals(ResultData.OK, result.getCode());
        verify(kbEvalItemDao).deleteBySetId(1019L, 101L);
        ArgumentCaptor<KbEvalItem> itemCaptor = ArgumentCaptor.forClass(KbEvalItem.class);
        verify(kbEvalItemDao, times(2)).insertDB(itemCaptor.capture());
        KbEvalItem savedFirst = itemCaptor.getAllValues().get(0);
        assertNull(savedFirst.getId());
        assertEquals(1019L, savedFirst.getSetId());
        assertEquals("问题一", savedFirst.getQuestion());
        assertEquals("9,7", savedFirst.getExpectDocIds());
        KbEvalItem savedSecond = itemCaptor.getAllValues().get(1);
        assertNull(savedSecond.getExpectDocIds());
    }

    /**
     * 验证题目列表为空时允许清空，只执行逻辑删除不新增
     */
    @Test
    void shouldAllowEmptyItemsOnSave() {
        KbEvalSetResult set = buildSetResult(1019L, 5L);
        when(kbEvalSetDao.queryEvalSet(any())).thenReturn(set);
        KbEvalItemBatchVO batchVO = new KbEvalItemBatchVO();
        batchVO.setSetId(1019L);
        ResultData<Void> result = itemService.saveEvalItems(batchVO);
        assertEquals(ResultData.OK, result.getCode());
        verify(kbEvalItemDao).deleteBySetId(1019L, 101L);
        verify(kbEvalItemDao, never()).insertDB(any(KbEvalItem.class));
    }

    /**
     * 验证题目问题为空时返回无效参数，不删除旧题目也不新增
     */
    @Test
    void shouldRejectBlankQuestionOnSave() {
        KbEvalSetResult set = buildSetResult(1019L, 5L);
        when(kbEvalSetDao.queryEvalSet(any())).thenReturn(set);
        KbEvalItemVO itemVO = new KbEvalItemVO();
        itemVO.setQuestion("");
        List<KbEvalItemVO> itemVOList = new ArrayList<>();
        itemVOList.add(itemVO);
        KbEvalItemBatchVO batchVO = new KbEvalItemBatchVO();
        batchVO.setSetId(1019L);
        batchVO.setItems(itemVOList);
        ResultData<Void> result = itemService.saveEvalItems(batchVO);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), result.getCode());
        verify(kbEvalItemDao, never()).deleteBySetId(any(), any());
        verify(kbEvalItemDao, never()).insertDB(any(KbEvalItem.class));
    }

    /**
     * 验证评测集不存在时发起评估返回评测集不存在，不落运行记录
     */
    @Test
    void shouldRejectRunWhenSetMissing() {
        when(kbEvalSetDao.queryEvalSet(any())).thenReturn(null);
        KbEvalRunVO runVO = new KbEvalRunVO();
        runVO.setSetId(1019L);
        ResultData<Long> result = runService.runEval(runVO);
        assertEquals(ErrorCodeEnum.EVAL_SET_NOT_EXIST.getValue(), result.getCode());
        verify(kbEvalRunDao, never()).insertDB(any(KbEvalRun.class));
    }

    /**
     * 验证评测集未绑定知识库时发起评估返回未绑定知识库
     */
    @Test
    void shouldRejectRunWhenKbUnbound() {
        KbEvalSetResult set = buildSetResult(1019L, null);
        when(kbEvalSetDao.queryEvalSet(any())).thenReturn(set);
        KbEvalRunVO runVO = new KbEvalRunVO();
        runVO.setSetId(1019L);
        ResultData<Long> result = runService.runEval(runVO);
        assertEquals(ErrorCodeEnum.EVAL_SET_KB_NOT_BOUND.getValue(), result.getCode());
        verify(kbEvalRunDao, never()).insertDB(any(KbEvalRun.class));
    }

    /**
     * 验证题目为空或存在未绑定期望文档的题目时返回题目不完整
     */
    @Test
    void shouldRejectRunWhenItemsInvalid() {
        KbEvalSetResult set = buildSetResult(1019L, 5L);
        when(kbEvalSetDao.queryEvalSet(any())).thenReturn(set);
        when(kbEvalItemDao.queryEvalItemList(any())).thenReturn(new ArrayList<>());
        KbEvalRunVO runVO = new KbEvalRunVO();
        runVO.setSetId(1019L);
        ResultData<Long> emptyResult = runService.runEval(runVO);
        assertEquals(ErrorCodeEnum.EVAL_ITEM_INVALID.getValue(), emptyResult.getCode());
        KbEvalItemResult item = buildItemResult("问题一", null);
        List<KbEvalItemResult> items = new ArrayList<>();
        items.add(item);
        when(kbEvalItemDao.queryEvalItemList(any())).thenReturn(items);
        ResultData<Long> unboundResult = runService.runEval(runVO);
        assertEquals(ErrorCodeEnum.EVAL_ITEM_INVALID.getValue(), unboundResult.getCode());
        verify(kbEvalRunDao, never()).insertDB(any(KbEvalRun.class));
    }

    /**
     * 验证同评测集存在运行中的评估时拒绝重复发起
     */
    @Test
    void shouldRejectRunWhenRunning() {
        KbEvalSetResult set = buildSetResult(1019L, 5L);
        when(kbEvalSetDao.queryEvalSet(any())).thenReturn(set);
        KbEvalItemResult item = buildItemResult("问题一", "9");
        List<KbEvalItemResult> items = new ArrayList<>();
        items.add(item);
        when(kbEvalItemDao.queryEvalItemList(any())).thenReturn(items);
        when(kbEvalRunDao.queryEvalRunCount(any())).thenReturn(1);
        KbEvalRunVO runVO = new KbEvalRunVO();
        runVO.setSetId(1019L);
        ResultData<Long> result = runService.runEval(runVO);
        assertEquals(ErrorCodeEnum.EVAL_RUN_RUNNING.getValue(), result.getCode());
        verify(kbEvalRunDao, never()).insertDB(any(KbEvalRun.class));
    }

    /**
     * 验证绑定的知识库不存在时返回知识库不存在
     */
    @Test
    void shouldRejectRunWhenKnowledgeMissing() {
        KbEvalSetResult set = buildSetResult(1019L, 5L);
        when(kbEvalSetDao.queryEvalSet(any())).thenReturn(set);
        KbEvalItemResult item = buildItemResult("问题一", "9");
        List<KbEvalItemResult> items = new ArrayList<>();
        items.add(item);
        when(kbEvalItemDao.queryEvalItemList(any())).thenReturn(items);
        when(kbEvalRunDao.queryEvalRunCount(any())).thenReturn(0);
        when(knowledgeDao.queryKnowledge(any())).thenReturn(null);
        KbEvalRunVO runVO = new KbEvalRunVO();
        runVO.setSetId(1019L);
        ResultData<Long> result = runService.runEval(runVO);
        assertEquals(ErrorCodeEnum.KNOWLEDGE_NOT_EXIST.getValue(), result.getCode());
        verify(kbEvalRunDao, never()).insertDB(any(KbEvalRun.class));
    }

    /**
     * 验证发起评估落运行记录时快照知识库配置，状态运行中且异步执行器收到自增主键与题目知识库参数，
     * 插入桩模拟数据库自增回填主键
     */
    @Test
    void shouldSnapshotKnowledgeOnRun() {
        KbEvalSetResult set = buildSetResult(1019L, 5L);
        when(kbEvalSetDao.queryEvalSet(any())).thenReturn(set);
        KbEvalItemResult item = buildItemResult("问题一", "9,7");
        List<KbEvalItemResult> items = new ArrayList<>();
        items.add(item);
        when(kbEvalItemDao.queryEvalItemList(any())).thenReturn(items);
        when(kbEvalRunDao.queryEvalRunCount(any())).thenReturn(0);
        KnowledgeResult knowledge = buildKnowledge();
        when(knowledgeDao.queryKnowledge(any())).thenReturn(knowledge);
        when(kbEvalRunDao.insertDB(any(KbEvalRun.class))).thenAnswer(invocation -> {
            KbEvalRun evalRun = invocation.getArgument(0);
            evalRun.setId(1021L);
            return 1;
        });
        KbEvalRunVO runVO = new KbEvalRunVO();
        runVO.setSetId(1019L);
        ResultData<Long> result = runService.runEval(runVO);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(1021L, result.getData());
        ArgumentCaptor<KbEvalRun> runCaptor = ArgumentCaptor.forClass(KbEvalRun.class);
        verify(kbEvalRunDao).insertDB(runCaptor.capture());
        KbEvalRun savedRun = runCaptor.getValue();
        assertEquals(EvalRunStatusEnum.RUNNING.getValue(), savedRun.getStatus());
        assertEquals(1, savedRun.getTotalCount());
        assertEquals(0, savedRun.getHitCount());
        assertEquals(15, savedRun.getTopK());
        assertEquals(1L, savedRun.getVectorModelId());
        assertEquals(2L, savedRun.getRerankModelId());
        assertEquals(0.40, savedRun.getMinSimilarity());
        assertEquals(5L, savedRun.getKbId());
        List<Long> expectedKbIds = List.of(5L);
        verify(kbEvalRunner).execute(eq(1021L), eq(items), eq(expectedKbIds), eq(knowledge));
    }

    /**
     * 验证运行分页缺少评测集id时返回无效参数
     */
    @Test
    void shouldRejectRunPageWithoutSetId() {
        ResultData<PageResult<KbEvalRunResult>> result = runService.pageEvalRunList(null);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), result.getCode());
    }

    /**
     * 验证运行详情补充状态名、模型名、创建人名与期望召回文档名，缺名文档回退id文本
     */
    @Test
    void shouldSupplyNamesOnRunDetail() {
        KbEvalRunResult run = new KbEvalRunResult();
        run.setId(1021L);
        run.setStatus(EvalRunStatusEnum.SUCCESS.getValue());
        run.setVectorModelId(1L);
        run.setRerankModelId(2L);
        run.setCreatedBy(101L);
        when(kbEvalRunDao.queryEvalRun(any())).thenReturn(run);
        KbEvalRunItemResult first = new KbEvalRunItemResult();
        first.setQuestion("问题一");
        first.setExpectDocIds("9");
        first.setRetrievedDocIds("7,9");
        KbEvalRunItemResult second = new KbEvalRunItemResult();
        second.setQuestion("问题二");
        second.setExpectDocIds("8");
        List<KbEvalRunItemResult> items = new ArrayList<>();
        items.add(first);
        items.add(second);
        when(kbEvalRunItemDao.queryEvalRunItemList(any())).thenReturn(items);
        DocumentResult loginDoc = new DocumentResult();
        loginDoc.setId(9L);
        loginDoc.setName("登录说明");
        DocumentResult kbDoc = new DocumentResult();
        kbDoc.setId(7L);
        kbDoc.setName("知识库指南");
        List<DocumentResult> documentList = new ArrayList<>();
        documentList.add(loginDoc);
        documentList.add(kbDoc);
        when(documentDao.queryDocumentList(any())).thenReturn(documentList);
        ModelResult vectorModel = new ModelResult();
        vectorModel.setId(1L);
        vectorModel.setName("向量模型");
        ModelResult rerankModel = new ModelResult();
        rerankModel.setId(2L);
        rerankModel.setName("排序模型");
        List<ModelResult> modelList = new ArrayList<>();
        modelList.add(vectorModel);
        modelList.add(rerankModel);
        when(modelDao.queryModelList(any())).thenReturn(modelList);
        UserResult user = new UserResult();
        user.setId(101L);
        user.setName("系统管理员");
        when(userDao.queryUser(any())).thenReturn(user);
        KbEvalRunQuery query = new KbEvalRunQuery();
        query.setId(1021L);
        ResultData<KbEvalRunResult> result = runService.queryEvalRunDetail(query);
        assertEquals(ResultData.OK, result.getCode());
        KbEvalRunResult detail = result.getData();
        assertEquals("成功", detail.getStatusName());
        assertEquals("向量模型", detail.getVectorModelName());
        assertEquals("排序模型", detail.getRerankModelName());
        assertEquals("系统管理员", detail.getCreatedByName());
        assertEquals(List.of("登录说明"), detail.getItems().get(0).getExpectDocNames());
        assertEquals(List.of("知识库指南", "登录说明"), detail.getItems().get(0).getRetrievedDocNames());
        assertEquals(List.of("8"), detail.getItems().get(1).getExpectDocNames());
        List<String> emptyNames = new ArrayList<>();
        assertEquals(emptyNames, detail.getItems().get(1).getRetrievedDocNames());
    }

    /**
     * 构造评测集结果
     * @param id 评测集id
     * @param kbId 知识库id
     * @return 评测集结果
     */
    private KbEvalSetResult buildSetResult(Long id, Long kbId) {
        KbEvalSetResult set = new KbEvalSetResult();
        set.setId(id);
        set.setKbId(kbId);
        set.setName("示例评测集");
        return set;
    }

    /**
     * 构造题目结果
     * @param question 问题
     * @param expectDocIds 期望文档id串
     * @return 题目结果
     */
    private KbEvalItemResult buildItemResult(String question, String expectDocIds) {
        KbEvalItemResult item = new KbEvalItemResult();
        item.setQuestion(question);
        item.setExpectDocIds(expectDocIds);
        return item;
    }

    /**
     * 构造知识库配置
     * @return 知识库配置
     */
    private KnowledgeResult buildKnowledge() {
        KnowledgeResult knowledge = new KnowledgeResult();
        knowledge.setId(5L);
        knowledge.setRetrieveTopK(15);
        knowledge.setVectorModelId(1L);
        knowledge.setRerankModelId(2L);
        knowledge.setMinSimilarity(0.40);
        return knowledge;
    }
}