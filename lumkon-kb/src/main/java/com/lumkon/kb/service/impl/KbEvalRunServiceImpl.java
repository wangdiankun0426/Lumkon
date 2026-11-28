package com.lumkon.kb.service.impl;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.dms.query.DocumentQuery;
import com.lumkon.common.bean.dms.result.DocumentResult;
import com.lumkon.common.bean.kb.entity.KbEvalRun;
import com.lumkon.common.bean.kb.query.KbEvalItemQuery;
import com.lumkon.common.bean.kb.query.KbEvalRunItemQuery;
import com.lumkon.common.bean.kb.query.KbEvalRunQuery;
import com.lumkon.common.bean.kb.query.KbEvalSetQuery;
import com.lumkon.common.bean.kb.result.KbEvalItemResult;
import com.lumkon.common.bean.kb.result.KbEvalRunItemResult;
import com.lumkon.common.bean.kb.result.KbEvalRunResult;
import com.lumkon.common.bean.kb.result.KbEvalSetResult;
import com.lumkon.common.bean.kb.vo.KbEvalRunVO;
import com.lumkon.common.bean.kb.query.KnowledgeQuery;
import com.lumkon.common.bean.kb.result.KnowledgeResult;
import com.lumkon.common.bean.llm.query.ModelQuery;
import com.lumkon.common.bean.llm.result.ModelResult;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.EvalRunStatusEnum;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.config.aspectj.annotation.DataScope;
import com.lumkon.dao.dms.DocumentDao;
import com.lumkon.dao.kb.KbEvalItemDao;
import com.lumkon.dao.kb.KbEvalRunDao;
import com.lumkon.dao.kb.KbEvalRunItemDao;
import com.lumkon.dao.kb.KbEvalSetDao;
import com.lumkon.dao.kb.KnowledgeDao;
import com.lumkon.dao.llm.ModelDao;
import com.lumkon.kb.eval.KbEvalRunner;
import com.lumkon.kb.service.IKbEvalRunService;
import com.lumkon.manage.BaseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 15:30:00
 * 检索评测运行服务实现
 */
@Service
public class KbEvalRunServiceImpl extends BaseService<KbEvalRunQuery, KbEvalRunResult> implements IKbEvalRunService {
    private final static Logger logger = LoggerFactory.getLogger(KbEvalRunServiceImpl.class);
    @Autowired
    private KbEvalRunDao kbEvalRunDao;
    @Autowired
    private KbEvalRunItemDao kbEvalRunItemDao;
    @Autowired
    private KbEvalSetDao kbEvalSetDao;
    @Autowired
    private KbEvalItemDao kbEvalItemDao;
    @Autowired
    private KnowledgeDao knowledgeDao;
    @Autowired
    private ModelDao modelDao;
    @Autowired
    private DocumentDao documentDao;
    @Autowired
    private KbEvalRunner kbEvalRunner;

    /**
     * 发起检索评估，快照知识库配置后异步执行
     * @param runVO 运行参数
     * @return 运行id
     */
    @Override
    public ResultData<Long> runEval(KbEvalRunVO runVO) {
        ResultData<Long> result = new ResultData<>();
        if (runVO == null || runVO.getSetId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        KbEvalSetQuery setQuery = new KbEvalSetQuery();
        setQuery.setId(runVO.getSetId());
        super.scopeTenant(setQuery);
        KbEvalSetResult evalSetResult = kbEvalSetDao.queryEvalSet(setQuery);
        if (evalSetResult == null) {
            result.setErrorCode(ErrorCodeEnum.EVAL_SET_NOT_EXIST);
            return result;
        }
        if (evalSetResult.getKbId() == null) {
            result.setErrorCode(ErrorCodeEnum.EVAL_SET_KB_NOT_BOUND);
            return result;
        }
        KbEvalItemQuery itemQuery = new KbEvalItemQuery();
        itemQuery.setSetId(runVO.getSetId());
        itemQuery.setPage(false);
        List<KbEvalItemResult> items = kbEvalItemDao.queryEvalItemList(itemQuery);
        if (CollectionUtil.isEmpty(items)) {
            result.setErrorCode(ErrorCodeEnum.EVAL_ITEM_INVALID);
            return result;
        }
        for (KbEvalItemResult item : items) {
            if (StringUtil.isBlank(item.getExpectDocIds())) {
                result.setErrorCode(ErrorCodeEnum.EVAL_ITEM_INVALID);
                return result;
            }
        }
        KbEvalRunQuery runningQuery = new KbEvalRunQuery();
        runningQuery.setSetId(runVO.getSetId());
        runningQuery.setStatus(EvalRunStatusEnum.RUNNING.getValue());
        super.scopeTenant(runningQuery);
        int runningCount = kbEvalRunDao.queryEvalRunCount(runningQuery);
        if (runningCount > 0) {
            result.setErrorCode(ErrorCodeEnum.EVAL_RUN_RUNNING);
            return result;
        }
        Long kbId = evalSetResult.getKbId();
        KnowledgeQuery knowledgeQuery = new KnowledgeQuery();
        knowledgeQuery.setId(kbId);
        super.scopeTenant(knowledgeQuery);
        KnowledgeResult knowledge = knowledgeDao.queryKnowledge(knowledgeQuery);
        if (knowledge == null) {
            result.setErrorCode(ErrorCodeEnum.KNOWLEDGE_NOT_EXIST);
            return result;
        }
        KbEvalRun evalRun = new KbEvalRun();
        evalRun.setSetId(runVO.getSetId());
        evalRun.setKbId(kbId);
        evalRun.setStatus(EvalRunStatusEnum.RUNNING.getValue());
        evalRun.setTotalCount(items.size());
        evalRun.setHitCount(0);
        evalRun.setTopK(knowledge.getRetrieveTopK());
        evalRun.setVectorModelId(knowledge.getVectorModelId());
        evalRun.setRerankModelId(knowledge.getRerankModelId());
        evalRun.setMinSimilarity(knowledge.getMinSimilarity());
        // 非站点管理员强制归属当前租户
        if (!SessionHolder.isSysAdmin()) {
            Long tenantId = SessionHolder.getCurrentTenantId();
            evalRun.setTenantId(tenantId);
        }
        int count = kbEvalRunDao.insertDB(evalRun);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.INSERT_DATA_FAIL);
            return result;
        }
        Long runId = evalRun.getId();
        List<Long> kbIds = new ArrayList<>();
        kbIds.add(kbId);
        kbEvalRunner.execute(runId, items, kbIds, knowledge);
        logger.info("evalRun started, runId={}, setId={}, kbId={}, total={}", runId, runVO.getSetId(), kbId, items.size());
        result.setData(runId);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 分页查询评测运行
     * @param query 查询条件
     * @return 分页结果
     */
    @Override
    @DataScope
    public ResultData<PageResult<KbEvalRunResult>> pageEvalRunList(KbEvalRunQuery query) {
        ResultData<PageResult<KbEvalRunResult>> result = new ResultData<>();
        if (query == null || query.getSetId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        PageResult<KbEvalRunResult> pageResult = super.pageList(query);
        result.setData(pageResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询评测运行详情，附带题目明细与文档名称
     * @param query 查询条件
     * @return 详情
     */
    @Override
    public ResultData<KbEvalRunResult> queryEvalRunDetail(KbEvalRunQuery query) {
        ResultData<KbEvalRunResult> result = new ResultData<>();
        if (query == null || query.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        super.scopeTenant(query);
        KbEvalRunResult runResult = kbEvalRunDao.queryEvalRun(query);
        if (runResult == null) {
            result.setErrorCode(ErrorCodeEnum.EVAL_RUN_NOT_EXIST);
            return result;
        }
        EvalRunStatusEnum statusEnum = EvalRunStatusEnum.indexOf(runResult.getStatus());
        runResult.setStatusName(statusEnum.getDesc());
        KbEvalRunItemQuery itemQuery = new KbEvalRunItemQuery();
        itemQuery.setRunId(query.getId());
        itemQuery.setPage(false);
        List<KbEvalRunItemResult> items = kbEvalRunItemDao.queryEvalRunItemList(itemQuery);
        this.supplyRunItemDocNames(items);
        runResult.setItems(items);
        List<Long> modelIds = new ArrayList<>();
        if (runResult.getVectorModelId() != null) {
            modelIds.add(runResult.getVectorModelId());
        }
        if (runResult.getRerankModelId() != null) {
            modelIds.add(runResult.getRerankModelId());
        }
        Map<Long, String> modelNameMap = this.queryModelNameMap(modelIds);
        String vectorModelName = modelNameMap.get(runResult.getVectorModelId());
        runResult.setVectorModelName(vectorModelName);
        String rerankModelName = modelNameMap.get(runResult.getRerankModelId());
        runResult.setRerankModelName(rerankModelName);
        super.supplyCreatedByName(runResult);
        result.setData(runResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 补充列表数据
     * @param list 列表
     */
    @Override
    protected void supplyList(List<KbEvalRunResult> list) {
        if (CollectionUtil.isEmpty(list)) {
            return;
        }
        super.supplyCreatedByName(list);
        Set<Long> modelIdSet = new HashSet<>();
        for (KbEvalRunResult run : list) {
            EvalRunStatusEnum statusEnum = EvalRunStatusEnum.indexOf(run.getStatus());
            run.setStatusName(statusEnum.getDesc());
            if (run.getVectorModelId() != null) {
                modelIdSet.add(run.getVectorModelId());
            }
            if (run.getRerankModelId() != null) {
                modelIdSet.add(run.getRerankModelId());
            }
        }
        List<Long> modelIds = new ArrayList<>(modelIdSet);
        Map<Long, String> modelNameMap = this.queryModelNameMap(modelIds);
        for (KbEvalRunResult run : list) {
            String vectorModelName = modelNameMap.get(run.getVectorModelId());
            run.setVectorModelName(vectorModelName);
            String rerankModelName = modelNameMap.get(run.getRerankModelId());
            run.setRerankModelName(rerankModelName);
        }
    }

    /**
     * 查询数量
     * @param query 查询参数
     * @return 数量
     */
    @Override
    protected int queryCount(KbEvalRunQuery query) {
        return kbEvalRunDao.queryEvalRunCount(query);
    }

    /**
     * 查询列表
     * @param query 查询参数
     * @return 列表
     */
    @Override
    protected List<KbEvalRunResult> queryList(KbEvalRunQuery query) {
        return kbEvalRunDao.queryEvalRunList(query);
    }

    /**
     * 批量查询模型名称映射
     * @param modelIds 模型id列表
     * @return 模型名称映射
     */
    private Map<Long, String> queryModelNameMap(List<Long> modelIds) {
        Map<Long, String> modelNameMap = new HashMap<>();
        if (CollectionUtil.isEmpty(modelIds)) {
            return modelNameMap;
        }
        ModelQuery modelQuery = new ModelQuery();
        modelQuery.setIds(modelIds);
        modelQuery.setPage(false);
        List<ModelResult> modelList = modelDao.queryModelList(modelQuery);
        for (ModelResult model : modelList) {
            modelNameMap.put(model.getId(), model.getName());
        }
        return modelNameMap;
    }

    /**
     * 补充明细的期望与召回文档名称
     * @param items 明细列表
     */
    private void supplyRunItemDocNames(List<KbEvalRunItemResult> items) {
        if (CollectionUtil.isEmpty(items)) {
            return;
        }
        Set<Long> allDocIds = new HashSet<>();
        for (KbEvalRunItemResult item : items) {
            List<Long> expectIds = this.parseDocIdList(item.getExpectDocIds());
            allDocIds.addAll(expectIds);
            List<Long> retrievedIds = this.parseDocIdList(item.getRetrievedDocIds());
            allDocIds.addAll(retrievedIds);
        }
        Map<Long, String> docNameMap = new HashMap<>();
        if (!allDocIds.isEmpty()) {
            DocumentQuery documentQuery = new DocumentQuery();
            List<Long> docIds = new ArrayList<>(allDocIds);
            documentQuery.setIds(docIds);
            documentQuery.setPage(false);
            List<DocumentResult> documentList = documentDao.queryDocumentList(documentQuery);
            for (DocumentResult document : documentList) {
                docNameMap.put(document.getId(), document.getName());
            }
        }
        for (KbEvalRunItemResult item : items) {
            List<String> expectDocNames = this.buildDocNames(item.getExpectDocIds(), docNameMap);
            item.setExpectDocNames(expectDocNames);
            List<String> retrievedDocNames = this.buildDocNames(item.getRetrievedDocIds(), docNameMap);
            item.setRetrievedDocNames(retrievedDocNames);
        }
    }

    /**
     * 按id串构造文档名称列表，缺名回退id
     * @param docIds 文档id串
     * @param docNameMap 文档名称映射
     * @return 文档名称列表
     */
    private List<String> buildDocNames(String docIds, Map<Long, String> docNameMap) {
        List<String> names = new ArrayList<>();
        List<Long> idList = this.parseDocIdList(docIds);
        for (Long id : idList) {
            String name = docNameMap.get(id);
            if (StringUtil.isBlank(name)) {
                String idText = String.valueOf(id);
                names.add(idText);
            } else {
                names.add(name);
            }
        }
        return names;
    }

    /**
     * 解析逗号分隔的文档id串，保留顺序
     * @param docIds 文档id串
     * @return 文档id列表
     */
    private List<Long> parseDocIdList(String docIds) {
        List<Long> idList = new ArrayList<>();
        if (StringUtil.isBlank(docIds)) {
            return idList;
        }
        String[] parts = docIds.split(",");
        for (String part : parts) {
            String trimmed = part.trim();
            if (StringUtil.isBlank(trimmed)) {
                continue;
            }
            Long id = Long.parseLong(trimmed);
            idList.add(id);
        }
        return idList;
    }
}