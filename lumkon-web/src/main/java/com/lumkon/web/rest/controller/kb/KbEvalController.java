package com.lumkon.web.rest.controller.kb;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.kb.query.KbEvalRunQuery;
import com.lumkon.common.bean.kb.query.KbEvalSetQuery;
import com.lumkon.common.bean.kb.result.KbEvalRunResult;
import com.lumkon.common.bean.kb.result.KbEvalSetResult;
import com.lumkon.common.bean.kb.vo.KbEvalItemBatchVO;
import com.lumkon.common.bean.kb.vo.KbEvalRunVO;
import com.lumkon.common.bean.kb.vo.KbEvalSetVO;
import com.lumkon.config.aspectj.annotation.RequiresPermi;
import com.lumkon.kb.service.IKbEvalItemService;
import com.lumkon.kb.service.IKbEvalRunService;
import com.lumkon.kb.service.IKbEvalSetService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 15:30:00
 * 检索评估控制器
 */
@RestController
@RequestMapping("kb/eval")
public class KbEvalController {
    @Autowired
    private IKbEvalSetService kbEvalSetService;
    @Autowired
    private IKbEvalItemService kbEvalItemService;
    @Autowired
    private IKbEvalRunService kbEvalRunService;

    /**
     * 创建评测集
     * @param evalSetVO 评测集参数
     * @return 响应结果
     */
    @RequiresPermi("kb:eval:create")
    @PostMapping("create")
    public ResultData<Void> createEvalSet(KbEvalSetVO evalSetVO) {
        return kbEvalSetService.createEvalSet(evalSetVO);
    }

    /**
     * 修改评测集
     * @param evalSetVO 评测集参数
     * @return 响应结果
     */
    @RequiresPermi("kb:eval:update")
    @PostMapping("update")
    public ResultData<Void> updateEvalSet(KbEvalSetVO evalSetVO) {
        return kbEvalSetService.updateEvalSet(evalSetVO);
    }

    /**
     * 删除评测集
     * @param evalSetVO 评测集参数
     * @return 响应结果
     */
    @RequiresPermi("kb:eval:delete")
    @PostMapping("delete")
    public ResultData<Void> deleteEvalSet(KbEvalSetVO evalSetVO) {
        return kbEvalSetService.deleteEvalSet(evalSetVO);
    }

    /**
     * 分页查询评测集
     * @param query 查询参数
     * @return 响应结果
     */
    @RequiresPermi("kb:eval:query")
    @GetMapping("pageList")
    public ResultData<PageResult<KbEvalSetResult>> pageEvalSetList(KbEvalSetQuery query) {
        return kbEvalSetService.pageEvalSetList(query);
    }

    /**
     * 查询评测集详情
     * @param query 查询参数
     * @return 响应结果
     */
    @RequiresPermi("kb:eval:query")
    @GetMapping("detail")
    public ResultData<KbEvalSetResult> queryEvalSetDetail(KbEvalSetQuery query) {
        return kbEvalSetService.queryEvalSetDetail(query);
    }

    /**
     * 全量保存评测题目
     * @param batchVO 题目批量参数
     * @return 响应结果
     */
    @RequiresPermi("kb:eval:update")
    @PostMapping("saveItems")
    public ResultData<Void> saveEvalItems(@RequestBody KbEvalItemBatchVO batchVO) {
        return kbEvalItemService.saveEvalItems(batchVO);
    }

    /**
     * 发起检索评估
     * @param runVO 运行参数
     * @return 响应结果
     */
    @RequiresPermi("kb:eval:run")
    @PostMapping("run")
    public ResultData<Long> runEval(KbEvalRunVO runVO) {
        return kbEvalRunService.runEval(runVO);
    }

    /**
     * 分页查询评测运行
     * @param query 查询参数
     * @return 响应结果
     */
    @RequiresPermi("kb:eval:query")
    @GetMapping("run/pageList")
    public ResultData<PageResult<KbEvalRunResult>> pageEvalRunList(KbEvalRunQuery query) {
        return kbEvalRunService.pageEvalRunList(query);
    }

    /**
     * 查询评测运行详情
     * @param query 查询参数
     * @return 响应结果
     */
    @RequiresPermi("kb:eval:query")
    @GetMapping("run/detail")
    public ResultData<KbEvalRunResult> queryEvalRunDetail(KbEvalRunQuery query) {
        return kbEvalRunService.queryEvalRunDetail(query);
    }
}