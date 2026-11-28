package com.lumkon.kb.service.impl;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.kb.entity.KbEvalSet;
import com.lumkon.common.bean.kb.query.KbEvalItemQuery;
import com.lumkon.common.bean.kb.query.KbEvalSetQuery;
import com.lumkon.common.bean.kb.result.KbEvalItemCountResult;
import com.lumkon.common.bean.kb.result.KbEvalItemResult;
import com.lumkon.common.bean.kb.result.KbEvalSetResult;
import com.lumkon.common.bean.kb.vo.KbEvalSetVO;
import com.lumkon.common.bean.kb.query.KnowledgeQuery;
import com.lumkon.common.bean.kb.result.KnowledgeResult;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.utils.BeanUtil;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.config.aspectj.annotation.DataScope;
import com.lumkon.dao.kb.KbEvalItemDao;
import com.lumkon.dao.kb.KbEvalSetDao;
import com.lumkon.dao.kb.KnowledgeDao;
import com.lumkon.kb.service.IKbEvalSetService;
import com.lumkon.manage.BaseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 15:30:00
 * 检索评测集服务实现
 */
@Service
public class KbEvalSetServiceImpl extends BaseService<KbEvalSetQuery, KbEvalSetResult> implements IKbEvalSetService {
    private final static Logger logger = LoggerFactory.getLogger(KbEvalSetServiceImpl.class);
    @Autowired
    private KbEvalSetDao kbEvalSetDao;
    @Autowired
    private KbEvalItemDao kbEvalItemDao;
    @Autowired
    private KnowledgeDao knowledgeDao;

    /**
     * 创建评测集
     * @param evalSetVO 评测集数据
     * @return 创建结果
     */
    @Override
    public ResultData<Void> createEvalSet(KbEvalSetVO evalSetVO) {
        ResultData<Void> result = new ResultData<>();
        if (evalSetVO == null || StringUtil.isBlank(evalSetVO.getName())) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        KbEvalSet evalSet = new KbEvalSet();
        BeanUtil.copyProperties(evalSetVO, evalSet);
        // 非站点管理员强制归属当前租户
        if (!SessionHolder.isSysAdmin()) {
            Long tenantId = SessionHolder.getCurrentTenantId();
            evalSet.setTenantId(tenantId);
        }
        int count = kbEvalSetDao.insertDB(evalSet);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.INSERT_DATA_FAIL);
            return result;
        }
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 修改评测集
     * @param evalSetVO 评测集数据
     * @return 修改结果
     */
    @Override
    public ResultData<Void> updateEvalSet(KbEvalSetVO evalSetVO) {
        ResultData<Void> result = new ResultData<>();
        if (evalSetVO == null || evalSetVO.getId() == null || StringUtil.isBlank(evalSetVO.getName())) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        KbEvalSetQuery setQuery = new KbEvalSetQuery();
        setQuery.setId(evalSetVO.getId());
        super.scopeTenant(setQuery);
        KbEvalSetResult evalSetResult = kbEvalSetDao.queryEvalSet(setQuery);
        if (evalSetResult == null) {
            result.setErrorCode(ErrorCodeEnum.EVAL_SET_NOT_EXIST);
            return result;
        }
        KbEvalSet evalSet = new KbEvalSet();
        BeanUtil.copyProperties(evalSetVO, evalSet);
        int count = kbEvalSetDao.updateDBById(evalSet);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.UPDATE_DATA_FAIL);
            return result;
        }
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 删除评测集，级联逻辑删除题目
     * @param evalSetVO 评测集数据
     * @return 删除结果
     */
    @Override
    public ResultData<Void> deleteEvalSet(KbEvalSetVO evalSetVO) {
        ResultData<Void> result = new ResultData<>();
        if (evalSetVO == null || evalSetVO.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        KbEvalSetQuery setQuery = new KbEvalSetQuery();
        setQuery.setId(evalSetVO.getId());
        super.scopeTenant(setQuery);
        KbEvalSetResult evalSetResult = kbEvalSetDao.queryEvalSet(setQuery);
        if (evalSetResult == null) {
            result.setCode(ResultData.OK);
            return result;
        }
        Long userId = SessionHolder.getCurrentUserId();
        kbEvalItemDao.deleteBySetId(evalSetVO.getId(), userId);
        KbEvalSet evalSet = new KbEvalSet();
        evalSet.setId(evalSetVO.getId());
        int count = kbEvalSetDao.deleteDBById(evalSet);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.DELETE_DATA_FAIL);
            return result;
        }
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 分页查询评测集
     * @param query 查询条件
     * @return 分页结果
     */
    @Override
    @DataScope
    public ResultData<PageResult<KbEvalSetResult>> pageEvalSetList(KbEvalSetQuery query) {
        ResultData<PageResult<KbEvalSetResult>> result = new ResultData<>();
        if (query == null) {
            query = new KbEvalSetQuery();
        }
        PageResult<KbEvalSetResult> pageResult = super.pageList(query);
        result.setData(pageResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询评测集详情，附带题目列表
     * @param query 查询条件
     * @return 详情
     */
    @Override
    public ResultData<KbEvalSetResult> queryEvalSetDetail(KbEvalSetQuery query) {
        ResultData<KbEvalSetResult> result = new ResultData<>();
        if (query == null || query.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        super.scopeTenant(query);
        KbEvalSetResult evalSetResult = kbEvalSetDao.queryEvalSet(query);
        if (evalSetResult == null) {
            result.setErrorCode(ErrorCodeEnum.EVAL_SET_NOT_EXIST);
            return result;
        }
        KbEvalItemQuery itemQuery = new KbEvalItemQuery();
        itemQuery.setSetId(query.getId());
        itemQuery.setPage(false);
        List<KbEvalItemResult> items = kbEvalItemDao.queryEvalItemList(itemQuery);
        evalSetResult.setItems(items);
        evalSetResult.setItemCount(items.size());
        super.supplyCreatedByName(evalSetResult);
        result.setData(evalSetResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 补充列表数据
     * @param list 列表
     */
    @Override
    protected void supplyList(List<KbEvalSetResult> list) {
        if (CollectionUtil.isEmpty(list)) {
            return;
        }
        super.supplyCreatedByName(list);
        List<Long> setIds = new ArrayList<>();
        List<Long> kbIds = new ArrayList<>();
        for (KbEvalSetResult set : list) {
            setIds.add(set.getId());
            if (set.getKbId() != null) {
                kbIds.add(set.getKbId());
            }
        }
        Map<Long, Integer> itemCountMap = new HashMap<>();
        List<KbEvalItemCountResult> countList = kbEvalItemDao.queryEvalItemCountList(setIds);
        for (KbEvalItemCountResult countResult : countList) {
            itemCountMap.put(countResult.getSetId(), countResult.getItemCount());
        }
        Map<Long, String> kbNameMap = new HashMap<>();
        if (!kbIds.isEmpty()) {
            KnowledgeQuery knowledgeQuery = new KnowledgeQuery();
            knowledgeQuery.setIds(kbIds);
            knowledgeQuery.setPage(false);
            List<KnowledgeResult> knowledgeList = knowledgeDao.queryKnowledgeList(knowledgeQuery);
            for (KnowledgeResult knowledge : knowledgeList) {
                kbNameMap.put(knowledge.getId(), knowledge.getName());
            }
        }
        for (KbEvalSetResult set : list) {
            Integer itemCount = itemCountMap.get(set.getId());
            set.setItemCount(itemCount == null ? 0 : itemCount);
            String kbName = kbNameMap.get(set.getKbId());
            set.setKbName(kbName);
        }
    }

    /**
     * 查询数量
     * @param query 查询参数
     * @return 数量
     */
    @Override
    protected int queryCount(KbEvalSetQuery query) {
        return kbEvalSetDao.queryEvalSetCount(query);
    }

    /**
     * 查询列表
     * @param query 查询参数
     * @return 列表
     */
    @Override
    protected List<KbEvalSetResult> queryList(KbEvalSetQuery query) {
        return kbEvalSetDao.queryEvalSetList(query);
    }
}