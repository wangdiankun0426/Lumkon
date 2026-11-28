package com.lumkon.kb.service.impl;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.kb.entity.KbEvalItem;
import com.lumkon.common.bean.kb.query.KbEvalItemQuery;
import com.lumkon.common.bean.kb.query.KbEvalSetQuery;
import com.lumkon.common.bean.kb.result.KbEvalItemResult;
import com.lumkon.common.bean.kb.result.KbEvalSetResult;
import com.lumkon.common.bean.kb.vo.KbEvalItemBatchVO;
import com.lumkon.common.bean.kb.vo.KbEvalItemVO;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.dao.kb.KbEvalItemDao;
import com.lumkon.dao.kb.KbEvalSetDao;
import com.lumkon.kb.service.IKbEvalItemService;
import com.lumkon.manage.BaseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 15:30:00
 * 检索评测题目服务实现
 */
@Service
public class KbEvalItemServiceImpl extends BaseService<KbEvalItemQuery, KbEvalItemResult> implements IKbEvalItemService {
    private final static Logger logger = LoggerFactory.getLogger(KbEvalItemServiceImpl.class);
    @Autowired
    private KbEvalItemDao kbEvalItemDao;
    @Autowired
    private KbEvalSetDao kbEvalSetDao;

    /**
     * 全量保存评测题目，先逻辑删除旧题目再逐条新增
     * @param batchVO 题目批量数据
     * @return 保存结果
     */
    @Override
    public ResultData<Void> saveEvalItems(KbEvalItemBatchVO batchVO) {
        ResultData<Void> result = new ResultData<>();
        if (batchVO == null || batchVO.getSetId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        KbEvalSetQuery setQuery = new KbEvalSetQuery();
        setQuery.setId(batchVO.getSetId());
        super.scopeTenant(setQuery);
        KbEvalSetResult evalSetResult = kbEvalSetDao.queryEvalSet(setQuery);
        if (evalSetResult == null) {
            result.setErrorCode(ErrorCodeEnum.EVAL_SET_NOT_EXIST);
            return result;
        }
        List<KbEvalItemVO> items = batchVO.getItems();
        if (items == null) {
            items = new ArrayList<>();
        }
        for (KbEvalItemVO itemVO : items) {
            if (itemVO == null || StringUtil.isBlank(itemVO.getQuestion())) {
                result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
                return result;
            }
        }
        Long userId = SessionHolder.getCurrentUserId();
        kbEvalItemDao.deleteBySetId(batchVO.getSetId(), userId);
        for (KbEvalItemVO itemVO : items) {
            KbEvalItem evalItem = new KbEvalItem();
            evalItem.setSetId(batchVO.getSetId());
            evalItem.setQuestion(itemVO.getQuestion());
            evalItem.setExpectDocIds(itemVO.getExpectDocIds());
            int count = kbEvalItemDao.insertDB(evalItem);
            if (count < 1) {
                result.setErrorCode(ErrorCodeEnum.INSERT_DATA_FAIL);
                return result;
            }
        }
        result.setCode(ResultData.OK);
        return result;
    }
}