package com.lumkon.manage.audit.impl;

import com.lumkon.common.audit.IAuditEventService;
import com.lumkon.common.bean.audit.entity.AuditEvent;
import com.lumkon.common.bean.audit.query.AuditEventQuery;
import com.lumkon.common.bean.audit.result.AuditActionResult;
import com.lumkon.common.bean.audit.result.AuditEventResult;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.sys.query.UserQuery;
import com.lumkon.common.bean.sys.result.UserResult;
import com.lumkon.common.enums.AuditActionEnum;
import com.lumkon.common.enums.AuditCategoryEnum;
import com.lumkon.common.enums.AuditResultEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.OperateTypeEnum;
import com.lumkon.common.utils.BeanUtil;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.dao.audit.AuditEventDao;
import com.lumkon.dao.sys.UserDao;
import com.lumkon.manage.BaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计事件服务实现
 */
@Service
public class AuditEventServiceImpl extends BaseService<AuditEventQuery, AuditEventResult> implements IAuditEventService {

    /**
     * 查询时间范围最大天数
     */
    private static final int MAX_QUERY_DAYS = 31;

    /**
     * 单页最大条数
     */
    private static final int MAX_PAGE_SIZE = 100;

    /**
     * 事件留存天数
     */
    private static final int RETENTION_DAYS = 180;

    /**
     * 过期清理单批条数
     */
    private static final int CLEAN_BATCH_SIZE = 1000;
    @Autowired
    private AuditEventDao auditEventDao;
    @Autowired
    private UserDao userDao;

    /**
     * 幂等保存审计事件
     * @param event 审计事件
     * @return 保存结果
     */
    @Override
    public ResultData<Void> createEvent(AuditEvent event) {
        ResultData<Void> result = new ResultData<>();
        if (event == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        if (event.getTenantId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        String eventId = event.getEventId();
        String action = event.getAction();
        if (StringUtil.isBlank(eventId) || StringUtil.isBlank(action)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        try {
            int count = auditEventDao.insertDB(event);
            if (count < 1) {
                result.setErrorCode(ErrorCodeEnum.INSERT_DATA_FAIL);
                return result;
            }
        } catch (DuplicateKeyException exception) {
            result.setCode(ResultData.OK);
            return result;
        }
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 分页查询审计事件
     * @param category 事件分类
     * @param query 查询参数
     * @return 事件分页
     */
    @Override
    public ResultData<PageResult<AuditEventResult>> pageEventList(AuditCategoryEnum category, AuditEventQuery query) {
        ResultData<PageResult<AuditEventResult>> result = new ResultData<>();
        if (category == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        if (query == null) {
            query = new AuditEventQuery();
        }
        if (!this.validQuery(query)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        // 非系统管理员会话租户缺失直接拒绝，防止空租户绕过过滤条件泄露全租户数据
        if (!SessionHolder.isSysAdmin()) {
            Long tenantId = SessionHolder.getCurrentTenantId();
            if (tenantId == null) {
                result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
                return result;
            }
        }
        String categoryName = category.name();
        query.setCategory(categoryName);
        PageResult<AuditEventResult> pageResult = super.pageList(query);
        result.setData(pageResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询审计事件详情
     * @param category 事件分类
     * @param eventId 事件标识
     * @return 事件详情
     */
    @Override
    public ResultData<AuditEventResult> queryEventDetail(AuditCategoryEnum category, String eventId) {
        ResultData<AuditEventResult> result = new ResultData<>();
        if (category == null || StringUtil.isBlank(eventId)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Long tenantId = SessionHolder.getCurrentTenantId();
        if (tenantId == null) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        AuditEvent event = auditEventDao.queryByEventId(eventId, tenantId);
        if (event == null) {
            result.setErrorCode(ErrorCodeEnum.AUDIT_EVENT_NOT_EXIST);
            return result;
        }
        String eventCategory = event.getCategory();
        String expectedCategory = category.name();
        if (!expectedCategory.equals(eventCategory)) {
            result.setErrorCode(ErrorCodeEnum.AUDIT_EVENT_NOT_EXIST);
            return result;
        }
        AuditEventResult eventResult = this.convertDetail(event);
        result.setData(eventResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询动作目录
     * @param category 事件分类
     * @return 动作目录
     */
    @Override
    public ResultData<List<AuditActionResult>> queryActionList(AuditCategoryEnum category) {
        ResultData<List<AuditActionResult>> result = new ResultData<>();
        if (category == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        List<AuditActionResult> actionList = new ArrayList<>();
        for (AuditActionEnum value : AuditActionEnum.values()) {
            AuditCategoryEnum actionCategory = value.getCategory();
            if (actionCategory != category) {
                continue;
            }
            AuditActionResult actionResult = new AuditActionResult();
            String action = value.getAction();
            String actionName = value.getDesc();
            actionResult.setAction(action);
            actionResult.setActionName(actionName);
            actionList.add(actionResult);
        }
        if (category == AuditCategoryEnum.OPERATE) {
            this.addOperateActions(actionList);
        }
        result.setData(actionList);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 清理到期审计事件
     * @return 清理数量
     */
    @Override
    public ResultData<Integer> cleanExpiredEvents() {
        ResultData<Integer> result = new ResultData<>();
        Instant expireTime = Instant.now().minus(RETENTION_DAYS, ChronoUnit.DAYS);
        int count = auditEventDao.deleteExpired(expireTime, CLEAN_BATCH_SIZE);
        result.setData(count);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询事件数量
     * @param query 查询参数
     * @return 事件数量
     */
    @Override
    protected int queryCount(AuditEventQuery query) {
        return auditEventDao.queryEventCount(query);
    }

    /**
     * 查询事件列表
     * @param query 查询参数
     * @return 事件列表
     */
    @Override
    protected List<AuditEventResult> queryList(AuditEventQuery query) {
        return auditEventDao.queryEventList(query);
    }

    /**
     * 补充事件名称
     * @param list 事件列表
     */
    @Override
    protected void supplyList(List<AuditEventResult> list) {
        if (CollectionUtil.isEmpty(list)) {
            return;
        }
        for (AuditEventResult eventResult : list) {
            String category = eventResult.getCategory();
            String categoryName = this.getCategoryName(category);
            eventResult.setCategoryName(categoryName);
            String action = eventResult.getAction();
            String actionName = this.getActionName(action);
            eventResult.setActionName(actionName);
            String eventResultValue = eventResult.getResult();
            String resultName = this.getResultName(eventResultValue);
            eventResult.setResultName(resultName);
        }
        this.supplyActorNames(list);
    }

    /**
     * 校验查询时间范围与分页参数
     * @param query 查询参数
     * @return 是否合法
     */
    private boolean validQuery(AuditEventQuery query) {
        Instant startTime = query.getStartTime();
        Instant endTime = query.getEndTime();
        if (startTime == null || endTime == null) {
            return false;
        }
        if (!endTime.isAfter(startTime)) {
            return false;
        }
        Instant maxEndTime = startTime.plus(MAX_QUERY_DAYS, ChronoUnit.DAYS);
        if (endTime.isAfter(maxEndTime)) {
            return false;
        }
        Integer pageNo = query.getPageNo();
        if (pageNo == null || pageNo < 1) {
            return false;
        }
        Integer pageSize = query.getPageSize();
        if (pageSize == null || pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            return false;
        }
        return true;
    }

    /**
     * 追加业务操作动作目录，跳过未知与详情类型
     * @param actionList 动作目录列表
     */
    private void addOperateActions(List<AuditActionResult> actionList) {
        for (OperateTypeEnum value : OperateTypeEnum.values()) {
            String operateName = value.name();
            if (value == OperateTypeEnum.UNKNOWN || operateName.contains("_DETAIL")) {
                continue;
            }
            AuditActionResult actionResult = new AuditActionResult();
            String actionName = value.getDesc();
            actionResult.setAction(operateName);
            actionResult.setActionName(actionName);
            actionList.add(actionResult);
        }
    }

    /**
     * 转换事件详情并解析差异JSON
     * @param event 审计事件
     * @return 详情结果
     */
    private AuditEventResult convertDetail(AuditEvent event) {
        AuditEventResult result = new AuditEventResult();
        BeanUtil.copyProperties(event, result);
        String category = event.getCategory();
        String categoryName = this.getCategoryName(category);
        result.setCategoryName(categoryName);
        String action = event.getAction();
        String actionName = this.getActionName(action);
        result.setActionName(actionName);
        String eventResult = event.getResult();
        String resultName = this.getResultName(eventResult);
        result.setResultName(resultName);
        String beforeValue = event.getBeforeValue();
        Map<String, Object> beforeMap = this.parseJsonMap(beforeValue);
        result.setBeforeValue(beforeMap);
        String afterValue = event.getAfterValue();
        Map<String, Object> afterMap = this.parseJsonMap(afterValue);
        result.setAfterValue(afterMap);
        this.supplyActorName(result);
        return result;
    }

    /**
     * 查询分类名称，未匹配时返回原编码
     * @param category 分类编码
     * @return 分类名称
     */
    private String getCategoryName(String category) {
        for (AuditCategoryEnum value : AuditCategoryEnum.values()) {
            String categoryName = value.name();
            if (categoryName.equals(category)) {
                return value.getDesc();
            }
        }
        return category;
    }

    /**
     * 查询动作名称，未匹配时返回原编码
     * @param action 动作编码
     * @return 动作名称
     */
    private String getActionName(String action) {
        String systemActionName = AuditActionEnum.getDesc(action);
        if (StringUtil.isNotBlank(systemActionName)) {
            return systemActionName;
        }
        for (OperateTypeEnum value : OperateTypeEnum.values()) {
            String operateName = value.name();
            if (operateName.equals(action)) {
                return value.getDesc();
            }
        }
        return action;
    }

    /**
     * 查询结果名称，未匹配时返回原编码
     * @param eventResult 结果编码
     * @return 结果名称
     */
    private String getResultName(String eventResult) {
        for (AuditResultEnum value : AuditResultEnum.values()) {
            String resultName = value.name();
            if (resultName.equals(eventResult)) {
                return value.getDesc();
            }
        }
        return eventResult;
    }

    /**
     * 解析差异JSON，空白或非法JSON返回null
     * @param value JSON字符串
     * @return 差异键值对
     */
    private Map<String, Object> parseJsonMap(String value) {
        if (StringUtil.isBlank(value)) {
            return null;
        }
        if (!JsonUtil.isValidJson(value)) {
            return null;
        }
        return JsonUtil.toMap(value);
    }

    /**
     * 按操作人id批量实时补齐操作人名称
     * @param list 事件列表
     */
    private void supplyActorNames(List<AuditEventResult> list) {
        List<Long> actorIds = new ArrayList<>();
        for (AuditEventResult eventResult : list) {
            Long actorId = eventResult.getActorId();
            if (actorId != null && !actorIds.contains(actorId)) {
                actorIds.add(actorId);
            }
        }
        if (actorIds.isEmpty()) {
            return;
        }
        UserQuery userQuery = new UserQuery();
        userQuery.setIds(actorIds);
        userQuery.setPage(false);
        List<UserResult> users = userDao.queryUserList(userQuery);
        if (CollectionUtil.isEmpty(users)) {
            return;
        }
        Map<Long, String> userNameMap = new HashMap<>();
        for (UserResult user : users) {
            Long userId = user.getId();
            String userName = user.getName();
            userNameMap.put(userId, userName);
        }
        for (AuditEventResult eventResult : list) {
            Long actorId = eventResult.getActorId();
            String actorName = userNameMap.get(actorId);
            eventResult.setActorName(actorName);
        }
    }

    /**
     * 按操作人id实时补齐单个事件操作人名称
     * @param eventResult 事件详情
     */
    private void supplyActorName(AuditEventResult eventResult) {
        Long actorId = eventResult.getActorId();
        if (actorId == null) {
            return;
        }
        UserQuery userQuery = new UserQuery();
        userQuery.setId(actorId);
        UserResult user = userDao.queryUser(userQuery);
        if (user == null) {
            return;
        }
        String userName = user.getName();
        eventResult.setActorName(userName);
    }
}
