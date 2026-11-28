package com.lumkon.llm.service.impl;

import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.home.result.DashboardHotResult;
import com.lumkon.common.bean.home.result.DashboardUsageSummaryResult;
import com.lumkon.common.bean.llm.query.ModelUsageQuery;
import com.lumkon.common.bean.llm.result.ModelCostStatResult;
import com.lumkon.common.bean.llm.result.ModelCostSummaryResult;
import com.lumkon.common.bean.llm.result.ModelCostTrendResult;
import com.lumkon.common.bean.llm.result.ModelUsageResult;
import com.lumkon.common.bean.llm.result.ModelUsageSummaryResult;
import com.lumkon.common.bean.llm.result.ModelUsageTrendResult;
import com.lumkon.common.bean.sys.query.TenantQuery;
import com.lumkon.common.bean.sys.query.UserQuery;
import com.lumkon.common.bean.sys.result.TenantResult;
import com.lumkon.common.bean.sys.result.UserResult;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.ModelTypeEnum;
import com.lumkon.common.enums.ModelUsageSceneEnum;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.config.aspectj.annotation.LogPrint;
import com.lumkon.dao.llm.ModelUsageDao;
import com.lumkon.dao.sys.TenantDao;
import com.lumkon.dao.sys.UserDao;
import com.lumkon.llm.service.IModelUsageService;
import com.lumkon.manage.BaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026/10/27 10:00:00
 */
@Service
@LogPrint
public class ModelUsageServiceImpl extends BaseService<ModelUsageQuery, ModelUsageResult> implements IModelUsageService {

    /**
     * 系统调用展示名
     */
    private static final String SYSTEM_USER_NAME = "系统";

    /**
     * 成本分组维度编码
     */
    private static final String GROUP_BY_MODEL = "model";
    private static final String GROUP_BY_TENANT = "tenant";
    private static final String GROUP_BY_SCENE = "scene";

    @Autowired
    private ModelUsageDao modelUsageDao;
    @Autowired
    private UserDao userDao;
    @Autowired
    private TenantDao tenantDao;

    /**
     * 分页查询模型用量明细
     * @param query 查询条件
     * @return 分页结果
     */
    @Override
    public ResultData<PageResult<ModelUsageResult>> pageUsageList(ModelUsageQuery query) {
        ResultData<PageResult<ModelUsageResult>> result = new ResultData<>();
        if (query == null) {
            query = new ModelUsageQuery();
        }
        PageResult<ModelUsageResult> pageResult = super.pageList(query);
        result.setData(pageResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 按模型类型汇总用量
     * @param query 查询条件
     * @return 汇总列表
     */
    @Override
    public ResultData<List<ModelUsageSummaryResult>> queryUsageSummary(ModelUsageQuery query) {
        ResultData<List<ModelUsageSummaryResult>> result = new ResultData<>();
        if (query == null) {
            query = new ModelUsageQuery();
        }
        this.applyTenantScope(query);
        List<ModelUsageSummaryResult> list = modelUsageDao.queryUsageSummary(query);
        result.setData(list);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 按日期与类型查询用量趋势
     * @param query 查询条件
     * @return 趋势列表
     */
    @Override
    public ResultData<List<ModelUsageTrendResult>> queryUsageTrend(ModelUsageQuery query) {
        ResultData<List<ModelUsageTrendResult>> result = new ResultData<>();
        if (query == null) {
            query = new ModelUsageQuery();
        }
        this.applyTenantScope(query);
        List<ModelUsageTrendResult> list = modelUsageDao.queryUsageTrend(query);
        result.setData(list);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询我的用量总计
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 用量总计
     */
    @Override
    public DashboardUsageSummaryResult queryMyUsageSummary(String startTime, String endTime) {
        ModelUsageQuery query = this.buildMyQuery(startTime, endTime);
        DashboardUsageSummaryResult summary = modelUsageDao.queryUsageTotal(query);
        if (summary == null) {
            summary = new DashboardUsageSummaryResult();
            summary.setCallCount(0);
            summary.setInputTokens(0L);
            summary.setOutputTokens(0L);
            summary.setTotalTokens(0L);
        }
        return summary;
    }

    /**
     * 查询我的用量趋势
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 趋势列表
     */
    @Override
    public List<ModelUsageTrendResult> queryMyUsageTrend(String startTime, String endTime) {
        ModelUsageQuery query = this.buildMyQuery(startTime, endTime);
        return modelUsageDao.queryUsageTrend(query);
    }

    /**
     * 查询我的热门语言模型
     * @param limit 条数
     * @return 热门模型列表
     */
    @Override
    public List<DashboardHotResult> queryMyHotModels(int limit) {
        if (limit <= 0) {
            return List.of();
        }
        ModelUsageQuery query = new ModelUsageQuery();
        query.setUserId(SessionHolder.getCurrentUserId());
        query.setTenantId(SessionHolder.getCurrentTenantId());
        query.setType(ModelTypeEnum.LANGUAGE.getType());
        query.setPageSize(limit);
        return modelUsageDao.queryHotModels(query);
    }

    /**
     * 查询成本总计
     * @param query 查询条件
     * @return 成本总计
     */
    @Override
    public ResultData<ModelCostSummaryResult> queryCostSummary(ModelUsageQuery query) {
        ResultData<ModelCostSummaryResult> result = new ResultData<>();
        if (query == null) {
            query = new ModelUsageQuery();
        }
        this.applyTenantScope(query);
        ModelCostSummaryResult summary = modelUsageDao.queryCostSummary(query);
        result.setData(summary);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 按日期查询成本趋势
     * @param query 查询条件
     * @return 趋势列表
     */
    @Override
    public ResultData<List<ModelCostTrendResult>> queryCostTrend(ModelUsageQuery query) {
        ResultData<List<ModelCostTrendResult>> result = new ResultData<>();
        if (query == null) {
            query = new ModelUsageQuery();
        }
        this.applyTenantScope(query);
        List<ModelCostTrendResult> list = modelUsageDao.queryCostTrend(query);
        result.setData(list);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 按维度统计成本
     * @param query 查询条件
     * @return 维度统计列表
     */
    @Override
    public ResultData<List<ModelCostStatResult>> queryCostStats(ModelUsageQuery query) {
        ResultData<List<ModelCostStatResult>> result = new ResultData<>();
        if (query == null) {
            query = new ModelUsageQuery();
        }
        String groupBy = query.getGroupBy();
        if (StringUtil.isBlank(groupBy)) {
            groupBy = GROUP_BY_MODEL;
            query.setGroupBy(groupBy);
        }
        if (!GROUP_BY_MODEL.equals(groupBy) && !GROUP_BY_TENANT.equals(groupBy) && !GROUP_BY_SCENE.equals(groupBy)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        this.applyTenantScope(query);
        List<ModelCostStatResult> list = modelUsageDao.queryCostStats(query);
        this.supplyCostStatList(list, groupBy);
        result.setData(list);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 构造我的用量查询，强制当前用户与租户
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 查询参数
     */
    private ModelUsageQuery buildMyQuery(String startTime, String endTime) {
        ModelUsageQuery query = new ModelUsageQuery();
        query.setUserId(SessionHolder.getCurrentUserId());
        query.setTenantId(SessionHolder.getCurrentTenantId());
        query.setStartTime(startTime);
        query.setEndTime(endTime);
        return query;
    }

    /**
     * 补充列表数据
     * @param list 列表
     */
    @Override
    protected void supplyList(List<ModelUsageResult> list) {
        if (CollectionUtil.isEmpty(list)) {
            return;
        }
        List<Long> userIds = list.stream()
                .map(ModelUsageResult::getUserId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, String> userNameMap = Map.of();
        if (CollectionUtil.isNotEmpty(userIds)) {
            UserQuery userQuery = new UserQuery();
            userQuery.setIds(userIds);
            userQuery.setPage(false);
            List<UserResult> userList = userDao.queryUserList(userQuery);
            if (CollectionUtil.isNotEmpty(userList)) {
                userNameMap = userList.stream()
                        .collect(Collectors.toMap(UserResult::getId, UserResult::getName));
            }
        }
        for (ModelUsageResult item : list) {
            item.setTypeName(ModelTypeEnum.indexOf(item.getType()).getDesc());
            item.setSceneName(ModelUsageSceneEnum.indexOf(item.getScene()).getDesc());
            if (Long.valueOf(0L).equals(item.getTenantId())) {
                item.setUserName(SYSTEM_USER_NAME);
            } else {
                item.setUserName(userNameMap.get(item.getUserId()));
            }
        }
    }

    /**
     * 查询数量
     * @param query 查询参数
     * @return 数量
     */
    @Override
    protected int queryCount(ModelUsageQuery query) {
        return modelUsageDao.queryUsageCount(query);
    }

    /**
     * 查询列表
     * @param query 查询参数
     * @return 列表
     */
    @Override
    protected List<ModelUsageResult> queryList(ModelUsageQuery query) {
        return modelUsageDao.queryUsageList(query);
    }

    /**
     * 非系统管理员按当前会话租户收口
     * @param query 查询参数
     */
    private void applyTenantScope(ModelUsageQuery query) {
        if (!SessionHolder.isSysAdmin()) {
            query.setTenantId(SessionHolder.getCurrentTenantId());
        }
    }

    /**
     * 补全成本统计维度名称，模型名由SQL带出
     * @param list 维度统计列表
     * @param groupBy 分组维度
     */
    private void supplyCostStatList(List<ModelCostStatResult> list, String groupBy) {
        if (CollectionUtil.isEmpty(list)) {
            return;
        }
        if (GROUP_BY_SCENE.equals(groupBy)) {
            for (ModelCostStatResult item : list) {
                String sceneName = ModelUsageSceneEnum.indexOf(item.getDimensionId()).getDesc();
                item.setDimensionName(sceneName);
            }
            return;
        }
        if (!GROUP_BY_TENANT.equals(groupBy)) {
            return;
        }
        List<Long> tenantIds = list.stream()
                .map(ModelCostStatResult::getDimensionId)
                .map(Long::valueOf)
                .distinct()
                .collect(Collectors.toList());
        TenantQuery tenantQuery = new TenantQuery();
        tenantQuery.setIds(tenantIds);
        tenantQuery.setPage(false);
        List<TenantResult> tenantList = tenantDao.queryTenantList(tenantQuery);
        Map<Long, String> tenantNameMap = Map.of();
        if (CollectionUtil.isNotEmpty(tenantList)) {
            tenantNameMap = tenantList.stream()
                    .collect(Collectors.toMap(TenantResult::getId, TenantResult::getName));
        }
        for (ModelCostStatResult item : list) {
            Long tenantId = Long.valueOf(item.getDimensionId());
            if (Long.valueOf(0L).equals(tenantId)) {
                item.setDimensionName(SYSTEM_USER_NAME);
            } else {
                item.setDimensionName(tenantNameMap.get(tenantId));
            }
        }
    }
}
