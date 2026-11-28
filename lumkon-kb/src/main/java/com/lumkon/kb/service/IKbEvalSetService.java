package com.lumkon.kb.service;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.kb.query.KbEvalSetQuery;
import com.lumkon.common.bean.kb.result.KbEvalSetResult;
import com.lumkon.common.bean.kb.vo.KbEvalSetVO;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 15:30:00
 * 检索评测集服务接口
 */
public interface IKbEvalSetService {

    /**
     * 创建评测集
     * @param evalSetVO 评测集数据
     * @return 创建结果
     */
    ResultData<Void> createEvalSet(KbEvalSetVO evalSetVO);

    /**
     * 修改评测集
     * @param evalSetVO 评测集数据
     * @return 修改结果
     */
    ResultData<Void> updateEvalSet(KbEvalSetVO evalSetVO);

    /**
     * 删除评测集
     * @param evalSetVO 评测集数据
     * @return 删除结果
     */
    ResultData<Void> deleteEvalSet(KbEvalSetVO evalSetVO);

    /**
     * 分页查询评测集
     * @param query 查询条件
     * @return 分页结果
     */
    ResultData<PageResult<KbEvalSetResult>> pageEvalSetList(KbEvalSetQuery query);

    /**
     * 查询评测集详情
     * @param query 查询条件
     * @return 详情
     */
    ResultData<KbEvalSetResult> queryEvalSetDetail(KbEvalSetQuery query);
}