package com.lumkon.kb.service.impl;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.kb.entity.Knowledge;
import com.lumkon.common.bean.kb.query.KnowledgeQuery;
import com.lumkon.common.bean.kb.result.KnowledgeResult;
import com.lumkon.common.bean.kb.vo.KnowledgeVO;
import com.lumkon.common.bean.llm.query.ModelQuery;
import com.lumkon.common.bean.llm.result.ModelResult;
import com.lumkon.config.aspectj.annotation.DataScope;
import com.lumkon.config.aspectj.annotation.LogPrint;
import com.lumkon.config.aspectj.annotation.LogOperate;
import com.lumkon.dao.kb.KnowledgeDao;
import com.lumkon.dao.llm.ModelDao;
import com.lumkon.common.enums.ChunkStrategyEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.ObjectTypeEnum;
import com.lumkon.common.enums.OperateTypeEnum;
import com.lumkon.common.enums.StatusEnum;
import com.lumkon.kb.service.IKbService;
import com.lumkon.manage.BaseService;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.StringUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.lumkon.common.utils.BeanUtil;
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
 * @since 2026-07-17 10:00:00
 */
@Service
@LogPrint
public class KbServiceImpl extends BaseService<KnowledgeQuery, KnowledgeResult> implements IKbService {
    private final static Logger logger = LoggerFactory.getLogger(KbServiceImpl.class);
    @Autowired
    private KnowledgeDao knowledgeDao;
    @Autowired
    private ModelDao modelDao;

    /**
     * 创建知识库
     * @param knowledgeVO 知识库数据
     * @return 创建结果
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.KNOWLEDGE_INSERT)
    public ResultData<Void> createKnowledge(KnowledgeVO knowledgeVO) {
        ResultData<Void> result = new ResultData<>();
        if (knowledgeVO == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Knowledge knowledge = new Knowledge();
        BeanUtil.copyProperties(knowledgeVO, knowledge);
        // 非站点管理员强制归属当前租户
        if (!SessionHolder.isSysAdmin()) {
            knowledge.setTenantId(SessionHolder.getCurrentTenantId());
        }
        if (knowledge.getVectorModelId() == null || knowledge.getRerankModelId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        if (knowledge.getParentChunkSize() == null) {
            knowledge.setParentChunkSize(800);
        }
        if (knowledge.getChildChunkSize() == null) {
            knowledge.setChildChunkSize(200);
        }
        if (knowledge.getParentOverlap() == null) {
            knowledge.setParentOverlap(100);
        }
        if (knowledge.getChildOverlap() == null) {
            knowledge.setChildOverlap(20);
        }
        if (StringUtil.isBlank(knowledge.getChunkStrategy())) {
            knowledge.setChunkStrategy(ChunkStrategyEnum.PARAGRAPH.getCode());
        }
        if (knowledge.getEnableQa() == null) {
            knowledge.setEnableQa(StatusEnum.ABNORMAL.getValue());
        }
        if (knowledge.getRetrieveTopK() == null) {
            knowledge.setRetrieveTopK(15);
        }
        if (knowledge.getMinSimilarity() == null) {
            knowledge.setMinSimilarity(0.40);
        }
        if (knowledge.getStatus() == null) {
            knowledge.setStatus(StatusEnum.ABNORMAL.getValue());
        }
        Long id = super.genObjectId(ObjectTypeEnum.KNOWLEDGE);
        knowledge.setId(id);
        int count = knowledgeDao.insertDB(knowledge);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.INSERT_DATA_FAIL);
            return result;
        }
        result.setObjId(knowledge.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 修改知识库
     * @param knowledgeVO 知识库数据
     * @return 修改结果
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.KNOWLEDGE_UPDATE)
    public ResultData<Void> updateKnowledge(KnowledgeVO knowledgeVO) {
        ResultData<Void> result = new ResultData<>();
        if (knowledgeVO == null || knowledgeVO.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        KnowledgeQuery knowledgeQuery = new KnowledgeQuery();
        knowledgeQuery.setId(knowledgeVO.getId());
        super.scopeTenant(knowledgeQuery);
        KnowledgeResult knowledgeResult = knowledgeDao.queryKnowledge(knowledgeQuery);
        if (knowledgeResult == null) {
            result.setErrorCode(ErrorCodeEnum.KNOWLEDGE_NOT_EXIST);
            return result;
        }
        Knowledge knowledge = new Knowledge();
        BeanUtil.copyProperties(knowledgeVO, knowledge);
        if (knowledge.getVectorModelId() == null || knowledge.getRerankModelId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        int count = knowledgeDao.updateDBById(knowledge);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.UPDATE_DATA_FAIL);
            return result;
        }
        result.setObjId(knowledge.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 删除知识库
     * @param knowledgeVO 知识库数据
     * @return 删除结果
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.KNOWLEDGE_DELETE)
    public ResultData<Void> deleteKnowledge(KnowledgeVO knowledgeVO) {
        ResultData<Void> result = new ResultData<>();
        if (knowledgeVO == null || knowledgeVO.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        KnowledgeQuery knowledgeQuery = new KnowledgeQuery();
        knowledgeQuery.setId(knowledgeVO.getId());
        super.scopeTenant(knowledgeQuery);
        KnowledgeResult knowledgeResult = knowledgeDao.queryKnowledge(knowledgeQuery);
        if (knowledgeResult == null) {
            result.setCode(ResultData.OK);
            return result;
        }
        Knowledge knowledge = new Knowledge();
        knowledge.setId(knowledgeVO.getId());
        int count = knowledgeDao.deleteDBById(knowledge);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.DELETE_DATA_FAIL);
            return result;
        }
        result.setObjId(knowledge.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 分页查询知识库
     * @param query 查询条件
     * @return 分页结果
     */
    @Override
    @DataScope
    public ResultData<PageResult<KnowledgeResult>> pageKnowledgeList(KnowledgeQuery query) {
        ResultData<PageResult<KnowledgeResult>> result = new ResultData<>();
        if (query == null) {
            query = new KnowledgeQuery();
        }
        PageResult<KnowledgeResult> list = super.pageList(query);
        result.setData(list);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询知识库详情
     * @param query 查询条件
     * @return 详情
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.KNOWLEDGE_DETAIL)
    public ResultData<KnowledgeResult> queryKnowledgeDetail(KnowledgeQuery query) {
        ResultData<KnowledgeResult> result = new ResultData<>();
        if (query == null || query.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        super.scopeTenant(query);
        KnowledgeResult knowledgeResult = knowledgeDao.queryKnowledge(query);
        if (knowledgeResult == null) {
            result.setErrorCode(ErrorCodeEnum.KNOWLEDGE_NOT_EXIST);
            return result;
        }
        result.setData(knowledgeResult);
        result.setObjId(knowledgeResult.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 补充列表数据
     * @param list 列表
     */
    @Override
    protected void supplyList(List<KnowledgeResult> list) {
        if (CollectionUtil.isEmpty(list)) {
            return;
        }
        super.supplyCreatedByName(list);
        super.supplyUpdatedByName(list);
        list.forEach(knowledgeResult -> {
            knowledgeResult.setStatusName(StatusEnum.indexOf(knowledgeResult.getStatus()).getDesc());
            knowledgeResult.setEnableQaName(StatusEnum.indexOf(knowledgeResult.getEnableQa()).getDesc());
            knowledgeResult.setChunkStrategyName(ChunkStrategyEnum.indexOf(knowledgeResult.getChunkStrategy()).getDesc());
        });
        Set<Long> modelIds = new HashSet<>();
        for (KnowledgeResult kr : list) {
            if (kr.getVectorModelId() != null) {
                modelIds.add(kr.getVectorModelId());
            }
            if (kr.getRerankModelId() != null) {
                modelIds.add(kr.getRerankModelId());
            }
        }
        Map<Long, String> modelNameMap = new HashMap<>();
        if (!modelIds.isEmpty()) {
            ModelQuery modelQuery = new ModelQuery();
            modelQuery.setIds(new ArrayList<>(modelIds));
            List<ModelResult> modelList = modelDao.queryModelList(modelQuery);
            for (ModelResult model : modelList) {
                modelNameMap.put(model.getId(), model.getName());
            }
        }
        list.forEach(kr -> {
            kr.setVectorModelName(modelNameMap.get(kr.getVectorModelId()));
            kr.setRerankModelName(modelNameMap.get(kr.getRerankModelId()));
        });
    }

    /**
     * 查询数量
     * @param query 查询参数
     * @return 数量
     */
    @Override
    protected int queryCount(KnowledgeQuery query) {
        return knowledgeDao.queryKnowledgeCount(query);
    }

    /**
     * 查询列表
     * @param query 查询参数
     * @return 列表
     */
    @Override
    protected List<KnowledgeResult> queryList(KnowledgeQuery query) {
        return knowledgeDao.queryKnowledgeList(query);
    }

    /**
     * 查询最大ID
     * @return 最大ID
     */
    @Override
    protected Long queryMaxId() {
        return knowledgeDao.queryKnowledgeMaxId();
    }
}
