package com.spark.llm.service;

import com.spark.common.bean.base.PageResult;
import com.spark.common.bean.base.ResultData;
import com.spark.common.bean.llm.query.LlmTraceQuery;
import com.spark.common.bean.llm.result.LlmTraceResult;
import com.spark.common.bean.llm.result.LlmTraceSpanResult;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-19 16:00:00
 * LLM调用链路查询服务
 */
public interface ILlmTraceService {

    /**
     * 分页查询链路聚合列表
     * @param query 查询条件
     * @return 分页结果
     */
    ResultData<PageResult<LlmTraceResult>> pageTraceList(LlmTraceQuery query);

    /**
     * 查询单条链路的全部span明细
     * @param query 查询条件
     * @return span明细列表
     */
    ResultData<List<LlmTraceSpanResult>> queryTraceSpanList(LlmTraceQuery query);
}
