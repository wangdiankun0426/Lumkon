package com.lumkon.web.rest.controller.llm;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.llm.query.LlmTraceQuery;
import com.lumkon.common.bean.llm.result.LlmTraceResult;
import com.lumkon.common.bean.llm.result.LlmTraceSpanResult;
import com.lumkon.config.aspectj.annotation.RequiresPermi;
import com.lumkon.llm.service.ILlmTraceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-19 16:00:00
 * LLM调用链路查询接口
 */
@RestController
@RequestMapping("llm/trace")
public class LlmTraceController {

    @Autowired
    private ILlmTraceService llmTraceService;

    /**
     * 分页查询链路聚合列表
     * @param query 查询参数
     * @return 响应结果
     */
    @RequiresPermi("llm:trace:query")
    @GetMapping("pageList")
    public ResultData<PageResult<LlmTraceResult>> pageTraceList(LlmTraceQuery query) {
        return llmTraceService.pageTraceList(query);
    }

    /**
     * 查询单条链路的全部span明细
     * @param query 查询参数
     * @return 响应结果
     */
    @RequiresPermi("llm:trace:query")
    @GetMapping("spanList")
    public ResultData<List<LlmTraceSpanResult>> queryTraceSpanList(LlmTraceQuery query) {
        return llmTraceService.queryTraceSpanList(query);
    }
}
