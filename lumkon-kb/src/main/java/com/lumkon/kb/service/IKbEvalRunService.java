package com.lumkon.kb.service;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.kb.query.KbEvalRunQuery;
import com.lumkon.common.bean.kb.result.KbEvalRunResult;
import com.lumkon.common.bean.kb.vo.KbEvalRunVO;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 15:30:00
 * 检索评测运行服务接口
 */
public interface IKbEvalRunService {

    /**
     * 发起检索评估
     * @param runVO 运行参数
     * @return 运行id
     */
    ResultData<Long> runEval(KbEvalRunVO runVO);

    /**
     * 分页查询评测运行
     * @param query 查询条件
     * @return 分页结果
     */
    ResultData<PageResult<KbEvalRunResult>> pageEvalRunList(KbEvalRunQuery query);

    /**
     * 查询评测运行详情
     * @param query 查询条件
     * @return 详情
     */
    ResultData<KbEvalRunResult> queryEvalRunDetail(KbEvalRunQuery query);
}