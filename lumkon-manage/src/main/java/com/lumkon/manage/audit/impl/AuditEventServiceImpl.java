package com.lumkon.manage.audit.impl;

import com.lumkon.manage.audit.IAuditEventService;
import com.lumkon.common.bean.audit.entity.AuditEvent;
import com.lumkon.common.bean.audit.query.AuditEventQuery;
import com.lumkon.common.bean.audit.result.AuditActionResult;
import com.lumkon.common.bean.audit.result.AuditEventResult;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.sys.query.UserQuery;
import com.lumkon.common.bean.sys.result.UserResult;
import com.lumkon.common.enums.AuditCategoryEnum;
import com.lumkon.common.enums.AuditResultEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.LoginPlatformEnum;
import com.lumkon.common.enums.AuditEventEnum;
import com.lumkon.common.enums.ObjectTypeEnum;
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
        this.applyCategoryFilter(category, query);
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
        String eventCategory = this.resolveCategory(event.getAction());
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
        for (AuditEventEnum value : AuditEventEnum.values()) {
            String operateName = value.name();
            if (value == AuditEventEnum.UNKNOWN || operateName.contains("_DETAIL")) {
                continue;
            }
            AuditCategoryEnum actionCategory = value.getCategory();
            if (actionCategory != category) {
                continue;
            }
            AuditActionResult actionResult = new AuditActionResult();
            actionResult.setAction(operateName);
            String actionName = value.getDesc();
            actionResult.setActionName(actionName);
            actionList.add(actionResult);
        }
        result.setData(actionList);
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
            String category = this.resolveCategory(eventResult.getAction());
            String categoryName = this.getCategoryName(category);
            eventResult.setCategoryName(categoryName);
            String action = eventResult.getAction();
            String actionName = this.getActionName(action);
            eventResult.setActionName(actionName);
            Integer eventResultValue = eventResult.getResult();
            String resultName = this.getResultName(eventResultValue);
            eventResult.setResultName(resultName);
            Integer objectType = eventResult.getObjectType();
            String objectTypeName = this.getObjectTypeName(objectType);
            eventResult.setObjectTypeName(objectTypeName);
            Integer loginPlatform = eventResult.getLoginPlatform();
            String loginPlatformName = this.getLoginPlatformName(loginPlatform);
            eventResult.setLoginPlatformName(loginPlatformName);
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
     * 转换事件详情并解析差异JSON
     * @param event 审计事件
     * @return 详情结果
     */
    private AuditEventResult convertDetail(AuditEvent event) {
        AuditEventResult result = new AuditEventResult();
        BeanUtil.copyProperties(event, result);
        String category = this.resolveCategory(event.getAction());
        String categoryName = this.getCategoryName(category);
        result.setCategoryName(categoryName);
        String action = event.getAction();
        String actionName = this.getActionName(action);
        result.setActionName(actionName);
        Integer eventResult = event.getResult();
        String resultName = this.getResultName(eventResult);
        result.setResultName(resultName);
        Integer objectType = event.getObjectType();
        String objectTypeName = this.getObjectTypeName(objectType);
        result.setObjectTypeName(objectTypeName);
        Integer loginPlatform = event.getLoginPlatform();
        String loginPlatformName = this.getLoginPlatformName(loginPlatform);
        result.setLoginPlatformName(loginPlatformName);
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
        for (AuditEventEnum value : AuditEventEnum.values()) {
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
    private String getResultName(Integer eventResult) {
        if (eventResult == null) {
            return null;
        }
        AuditResultEnum resultEnum = AuditResultEnum.indexOf(eventResult);
        if (resultEnum == null) {
            return String.valueOf(eventResult);
        }
        return resultEnum.getDesc();
    }

    /**
     * 查询操作对象类型名称，未匹配时按未知类型展示
     * @param objectType 对象类型编码
     * @return 对象类型名称
     */
    private String getObjectTypeName(Integer objectType) {
        if (objectType == null) {
            return null;
        }
        ObjectTypeEnum objectTypeEnum = ObjectTypeEnum.indexOf(objectType);
        return objectTypeEnum.getDesc();
    }

    /**
     * 查询使用平台名称，空值返回空，未知编码按未知终端展示
     * @param loginPlatform 平台编码
     * @return 平台名称
     */
    private String getLoginPlatformName(Integer loginPlatform) {
        if (loginPlatform == null) {
            return null;
        }
        LoginPlatformEnum platformEnum = LoginPlatformEnum.indexOf(loginPlatform);
        return platformEnum.getDesc();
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

    /**
     * 审计分类派生为动作集合过滤，认证页签命中认证动作，操作页签排除认证动作
     * @param category 审计分类
     * @param query 查询参数
     */
    private void applyCategoryFilter(AuditCategoryEnum category, AuditEventQuery query) {
        List<String> authActions = new ArrayList<>();
        for (AuditEventEnum value : AuditEventEnum.values()) {
            AuditCategoryEnum actionCategory = value.getCategory();
            if (actionCategory == AuditCategoryEnum.AUTH) {
                authActions.add(value.name());
            }
        }
        if (category == AuditCategoryEnum.AUTH) {
            query.setActionIn(authActions);
            return;
        }
        query.setActionNotIn(authActions);
    }

    /**
     * 按动作编码派生审计分类，未识别动作归操作审计
     * @param action 动作编码
     * @return 审计分类编码
     */
    private String resolveCategory(String action) {
        for (AuditEventEnum value : AuditEventEnum.values()) {
            String operateName = value.name();
            if (operateName.equals(action)) {
                AuditCategoryEnum category = value.getCategory();
                return category.name();
            }
        }
        return AuditCategoryEnum.OPERATE.name();
    }

}
