package com.lumkon.test.home;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.home.query.DashboardQuery;
import com.lumkon.common.bean.home.result.DashboardOverviewResult;
import com.lumkon.common.bean.home.result.DashboardUsageSummaryResult;
import com.lumkon.common.bean.home.result.DocumentUploadTrendResult;
import com.lumkon.common.bean.home.result.FollowDocumentResult;
import com.lumkon.common.bean.llm.query.AgentQuery;
import com.lumkon.common.bean.llm.query.ModelQuery;
import com.lumkon.common.bean.workflow.query.WfTemplateQuery;
import com.lumkon.dms.service.IDocumentFollowService;
import com.lumkon.dms.service.IDocumentService;
import com.lumkon.home.service.impl.HomeServiceImpl;
import com.lumkon.llm.service.IAgentService;
import com.lumkon.llm.service.IModelService;
import com.lumkon.llm.service.IModelUsageService;
import com.lumkon.workflow.service.IWorkflowService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.sql.Timestamp;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-03 13:40:00
 * 工作台统计服务测试，校验我的文档数量与上传趋势聚合
 */
class HomeServiceImplTest {

    private HomeServiceImpl homeService;
    private IModelUsageService modelUsageService;
    private IModelService modelService;
    private IAgentService agentService;
    private IWorkflowService workflowService;
    private IDocumentService documentService;
    private IDocumentFollowService documentFollowService;

    @BeforeEach
    void setUp() {
        homeService = new HomeServiceImpl();
        modelUsageService = mock(IModelUsageService.class);
        modelService = mock(IModelService.class);
        agentService = mock(IAgentService.class);
        workflowService = mock(IWorkflowService.class);
        documentService = mock(IDocumentService.class);
        documentFollowService = mock(IDocumentFollowService.class);
        ReflectionTestUtils.setField(homeService, "modelUsageService", modelUsageService);
        ReflectionTestUtils.setField(homeService, "modelService", modelService);
        ReflectionTestUtils.setField(homeService, "agentService", agentService);
        ReflectionTestUtils.setField(homeService, "workflowService", workflowService);
        ReflectionTestUtils.setField(homeService, "documentService", documentService);
        ReflectionTestUtils.setField(homeService, "documentFollowService", documentFollowService);
    }

    /**
     * 总览需合并我的文档数量
     */
    @Test
    void shouldContainDocumentCountInOverview() {
        when(modelUsageService.queryMyUsageSummary(null, null)).thenReturn(new DashboardUsageSummaryResult());
        when(modelService.countMyModels(any(ModelQuery.class))).thenReturn(this.buildCountResult(3));
        when(agentService.countMyAgents(any(AgentQuery.class))).thenReturn(this.buildCountResult(2));
        when(workflowService.countMyWorkflows(any(WfTemplateQuery.class))).thenReturn(this.buildCountResult(1));
        when(documentService.countMyDocuments()).thenReturn(6);
        ResultData<DashboardOverviewResult> result = homeService.queryOverview();
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(6, result.getData().getDocumentCount());
    }

    /**
     * 上传趋势按查询天数透传时间范围
     */
    @Test
    void shouldDelegateUploadTrendWithRange() {
        DocumentUploadTrendResult row = new DocumentUploadTrendResult();
        row.setDt("2026-12-03");
        row.setUploadCount(2);
        when(documentService.queryMyUploadTrend(anyString(), anyString())).thenReturn(List.of(row));
        DashboardQuery query = new DashboardQuery();
        query.setRangeDays(7);
        ResultData<List<DocumentUploadTrendResult>> result = homeService.queryDocumentUploadTrend(query);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(1, result.getData().size());
        assertEquals("2026-12-03", result.getData().get(0).getDt());
        verify(documentService).queryMyUploadTrend(anyString(), anyString());
    }

    /**
     * 未指定天数时不限时间范围查询
     */
    @Test
    void shouldQueryUploadTrendWithoutRange() {
        when(documentService.queryMyUploadTrend(null, null)).thenReturn(List.of());
        ResultData<List<DocumentUploadTrendResult>> result = homeService.queryDocumentUploadTrend(null);
        assertEquals(ResultData.OK, result.getCode());
        verify(documentService).queryMyUploadTrend(null, null);
    }

    /**
     * 我关注的文档按固定条数透传查询
     */
    @Test
    void shouldDelegateFollowDocuments() {
        FollowDocumentResult row = new FollowDocumentResult();
        row.setDocId(1L);
        row.setName("测试文档");
        row.setVersionNo(2);
        row.setFollowDt(new Timestamp(System.currentTimeMillis()));
        when(documentFollowService.queryMyFollowDocuments(5)).thenReturn(List.of(row));
        ResultData<List<FollowDocumentResult>> result = homeService.queryFollowDocuments();
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(1, result.getData().size());
        verify(documentFollowService).queryMyFollowDocuments(5);
    }

    /**
     * 构造统计数量返回
     * @param value 数量
     * @return 结果信封
     */
    private ResultData<Integer> buildCountResult(int value) {
        ResultData<Integer> result = new ResultData<>();
        result.setData(value);
        result.setCode(ResultData.OK);
        return result;
    }
}