package com.lumkon.web.rest.controller.home;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.home.query.DashboardQuery;
import com.lumkon.common.bean.home.result.DashboardHotResult;
import com.lumkon.common.bean.home.result.DashboardOverviewResult;
import com.lumkon.common.bean.home.result.DocumentUploadTrendResult;
import com.lumkon.common.bean.home.result.FlowCountResult;
import com.lumkon.common.bean.home.result.FollowDocumentResult;
import com.lumkon.common.bean.llm.result.ModelUsageTrendResult;
import com.lumkon.home.service.IHomeService;
import com.lumkon.config.aspectj.annotation.RequiresPermi;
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
 * @since 2026-10-29 19:00:00
 * 工作台统计服务接口
 */
@RestController
@RequestMapping("home")
public class HomeController {

    @Autowired
    private IHomeService homeService;

    /**
     * 工作台总览，模型用量与资产数量合并返回
     * @return 总览数据
     */
    @RequiresPermi("home:dashboard:query")
    @GetMapping("overview")
    public ResultData<DashboardOverviewResult> overview() {
        return homeService.queryOverview();
    }

    /**
     * 我的用量趋势
     * @param query 查询参数
     * @return 趋势列表
     */
    @RequiresPermi("home:dashboard:query")
    @GetMapping("usageTrend")
    public ResultData<List<ModelUsageTrendResult>> usageTrend(DashboardQuery query) {
        return homeService.queryUsageTrend(query);
    }

    /**
     * 我的流程四项数量，待办、已办、申请、抄送
     * @return 流程数量
     */
    @RequiresPermi("home:dashboard:query")
    @GetMapping("flowCount")
    public ResultData<FlowCountResult> flowCount() {
        return homeService.queryFlowCount();
    }

    /**
     * 综合推荐榜
     * @return 推荐榜
     */
    @RequiresPermi("home:dashboard:query")
    @GetMapping("recommend")
    public ResultData<List<DashboardHotResult>> recommend() {
        return homeService.queryRecommend();
    }

    /**
     * 我的文档上传趋势，按天统计
     * @param query 查询参数
     * @return 按天统计列表
     */
    @RequiresPermi("home:dashboard:query")
    @GetMapping("documentUploadTrend")
    public ResultData<List<DocumentUploadTrendResult>> documentUploadTrend(DashboardQuery query) {
        return homeService.queryDocumentUploadTrend(query);
    }

    /**
     * 我关注的文档列表
     * @return 关注文档列表
     */
    @RequiresPermi("home:dashboard:query")
    @GetMapping("followDocuments")
    public ResultData<List<FollowDocumentResult>> followDocuments() {
        return homeService.queryFollowDocuments();
    }
}
