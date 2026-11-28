package com.lumkon.test.llm;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.llm.query.ModelUsageQuery;
import com.lumkon.common.bean.llm.result.ModelCostStatResult;
import com.lumkon.common.bean.llm.result.ModelCostSummaryResult;
import com.lumkon.common.bean.llm.result.ModelCostTrendResult;
import com.lumkon.common.bean.sys.query.TenantQuery;
import com.lumkon.common.bean.sys.result.TenantResult;
import com.lumkon.common.enums.AccountTypeEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.dao.llm.ModelUsageDao;
import com.lumkon.dao.sys.TenantDao;
import com.lumkon.llm.service.impl.ModelUsageServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-20 15:00:00
 * 模型成本查询的租户口径与维度名称补全测试
 */
public class ModelCostQueryTest {
    private ModelUsageServiceImpl modelUsageService;
    private ModelUsageDao modelUsageDao;
    private TenantDao tenantDao;

    @BeforeEach
    void setUp() {
        modelUsageService = new ModelUsageServiceImpl();
        modelUsageDao = mock(ModelUsageDao.class);
        tenantDao = mock(TenantDao.class);
        ReflectionTestUtils.setField(modelUsageService, "modelUsageDao", modelUsageDao);
        ReflectionTestUtils.setField(modelUsageService, "tenantDao", tenantDao);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 验证普通账号三个成本查询均强制按当前会话租户收口
     */
    @Test
    void shouldScopeTenantForCommonAccount() {
        SessionHolder.setAccountType(AccountTypeEnum.COMMON.getValue());
        SessionHolder.setCurrentTenantId(103L);
        ModelUsageQuery summaryQuery = new ModelUsageQuery();
        ResultData<ModelCostSummaryResult> summaryResult = modelUsageService.queryCostSummary(summaryQuery);
        assertEquals(ResultData.OK, summaryResult.getCode());
        assertEquals(103L, summaryQuery.getTenantId());
        ModelUsageQuery trendQuery = new ModelUsageQuery();
        ResultData<List<ModelCostTrendResult>> trendResult = modelUsageService.queryCostTrend(trendQuery);
        assertEquals(ResultData.OK, trendResult.getCode());
        assertEquals(103L, trendQuery.getTenantId());
        ModelUsageQuery statsQuery = new ModelUsageQuery();
        ResultData<List<ModelCostStatResult>> statsResult = modelUsageService.queryCostStats(statsQuery);
        assertEquals(ResultData.OK, statsResult.getCode());
        assertEquals(103L, statsQuery.getTenantId());
    }

    /**
     * 验证站点管理员保留传入租户条件，跨租户账单口径不被改写
     */
    @Test
    void shouldKeepTenantForSysAdmin() {
        SessionHolder.setAccountType(AccountTypeEnum.SITE_ADMIN.getValue());
        ModelUsageQuery query = new ModelUsageQuery();
        query.setTenantId(8L);
        ResultData<ModelCostSummaryResult> result = modelUsageService.queryCostSummary(query);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(8L, query.getTenantId());
    }

    /**
     * 验证维度分组为空时默认按模型统计
     */
    @Test
    void shouldDefaultGroupByModel() {
        SessionHolder.setAccountType(AccountTypeEnum.SITE_ADMIN.getValue());
        ModelUsageQuery query = new ModelUsageQuery();
        ResultData<List<ModelCostStatResult>> result = modelUsageService.queryCostStats(query);
        assertEquals(ResultData.OK, result.getCode());
        ArgumentCaptor<ModelUsageQuery> queryCaptor = ArgumentCaptor.forClass(ModelUsageQuery.class);
        verify(modelUsageDao).queryCostStats(queryCaptor.capture());
        ModelUsageQuery actualQuery = queryCaptor.getValue();
        assertEquals("model", actualQuery.getGroupBy());
    }

    /**
     * 验证非法维度分组返回无效参数且不触达DAO
     */
    @Test
    void shouldRejectInvalidGroupBy() {
        SessionHolder.setAccountType(AccountTypeEnum.SITE_ADMIN.getValue());
        ModelUsageQuery query = new ModelUsageQuery();
        query.setGroupBy("user");
        ResultData<List<ModelCostStatResult>> result = modelUsageService.queryCostStats(query);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), result.getCode());
        verify(modelUsageDao, never()).queryCostStats(any());
    }

    /**
     * 验证租户维度补全租户名称，系统租户0展示为系统
     */
    @Test
    void shouldSupplyTenantNames() {
        SessionHolder.setAccountType(AccountTypeEnum.SITE_ADMIN.getValue());
        ModelCostStatResult tenantRow = new ModelCostStatResult();
        tenantRow.setDimensionId("103");
        ModelCostStatResult systemRow = new ModelCostStatResult();
        systemRow.setDimensionId("0");
        List<ModelCostStatResult> statList = List.of(tenantRow, systemRow);
        when(modelUsageDao.queryCostStats(any(ModelUsageQuery.class))).thenReturn(statList);
        TenantResult tenantResult = new TenantResult();
        tenantResult.setId(103L);
        tenantResult.setName("演示租户");
        List<TenantResult> tenantList = List.of(tenantResult);
        when(tenantDao.queryTenantList(any(TenantQuery.class))).thenReturn(tenantList);
        ModelUsageQuery query = new ModelUsageQuery();
        query.setGroupBy("tenant");
        ResultData<List<ModelCostStatResult>> result = modelUsageService.queryCostStats(query);
        assertEquals(ResultData.OK, result.getCode());
        List<ModelCostStatResult> data = result.getData();
        assertEquals("演示租户", data.get(0).getDimensionName());
        assertEquals("系统", data.get(1).getDimensionName());
    }

    /**
     * 验证场景维度按场景枚举补全名称
     */
    @Test
    void shouldSupplySceneNames() {
        SessionHolder.setAccountType(AccountTypeEnum.SITE_ADMIN.getValue());
        ModelCostStatResult sceneRow = new ModelCostStatResult();
        sceneRow.setDimensionId("AGENT_CHAT");
        List<ModelCostStatResult> statList = List.of(sceneRow);
        when(modelUsageDao.queryCostStats(any(ModelUsageQuery.class))).thenReturn(statList);
        ModelUsageQuery query = new ModelUsageQuery();
        query.setGroupBy("scene");
        ResultData<List<ModelCostStatResult>> result = modelUsageService.queryCostStats(query);
        assertEquals(ResultData.OK, result.getCode());
        List<ModelCostStatResult> data = result.getData();
        assertEquals("智能体对话", data.get(0).getDimensionName());
        verify(tenantDao, never()).queryTenantList(any());
    }

    /**
     * 验证模型维度名称由SQL带出，不再查询租户表
     */
    @Test
    void shouldKeepModelNameFromSql() {
        SessionHolder.setAccountType(AccountTypeEnum.SITE_ADMIN.getValue());
        ModelCostStatResult modelRow = new ModelCostStatResult();
        modelRow.setDimensionId("1");
        modelRow.setDimensionName("gpt-test");
        List<ModelCostStatResult> statList = List.of(modelRow);
        when(modelUsageDao.queryCostStats(any(ModelUsageQuery.class))).thenReturn(statList);
        ModelUsageQuery query = new ModelUsageQuery();
        query.setGroupBy("model");
        ResultData<List<ModelCostStatResult>> result = modelUsageService.queryCostStats(query);
        assertEquals(ResultData.OK, result.getCode());
        List<ModelCostStatResult> data = result.getData();
        assertEquals("gpt-test", data.get(0).getDimensionName());
        verify(tenantDao, never()).queryTenantList(any());
    }

    /**
     * 验证空查询参数兜底为空条件，三个查询均不抛异常
     */
    @Test
    void shouldHandleNullQuery() {
        SessionHolder.setAccountType(AccountTypeEnum.SITE_ADMIN.getValue());
        ResultData<ModelCostSummaryResult> summaryResult = modelUsageService.queryCostSummary(null);
        assertEquals(ResultData.OK, summaryResult.getCode());
        assertNull(summaryResult.getData());
        ResultData<List<ModelCostTrendResult>> trendResult = modelUsageService.queryCostTrend(null);
        assertEquals(ResultData.OK, trendResult.getCode());
        ResultData<List<ModelCostStatResult>> statsResult = modelUsageService.queryCostStats(null);
        assertEquals(ResultData.OK, statsResult.getCode());
    }
}
