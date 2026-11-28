package com.lumkon.manage.sys.impl;

import com.lumkon.common.audit.AuditDiffContext;
import com.lumkon.config.aspectj.annotation.LogPrint;
import com.lumkon.config.aspectj.annotation.LogOperate;
import com.lumkon.common.bean.base.BaseException;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.sys.entity.TenantConfig;
import com.lumkon.common.bean.sys.query.TenantConfigQuery;
import com.lumkon.common.bean.sys.result.PasswordRuleResult;
import com.lumkon.common.bean.sys.result.TenantConfigResult;
import com.lumkon.common.bean.sys.vo.TenantConfigVO;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.OperateTypeEnum;
import com.lumkon.common.enums.TenantConfigEnum;
import com.lumkon.common.utils.BeanUtil;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.dao.sys.TenantConfigDao;
import com.lumkon.manage.BaseService;
import com.lumkon.manage.audit.AuditOperationRecorder;
import com.lumkon.manage.sys.ITenantConfigService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-09-11 10:00:00
 * 租户配置服务
 */
@Service
@LogPrint
public class TenantConfigServiceImpl extends BaseService<TenantConfigQuery, TenantConfigResult> implements ITenantConfigService {
    private final static Logger logger = LoggerFactory.getLogger(TenantConfigServiceImpl.class);
    @Autowired
    private TenantConfigDao tenantConfigDao;
    @Autowired
    private AuditOperationRecorder auditOperationRecorder;
    /**
     * 租户配置map缓存，配置写入时立即失效对应租户
     */
    private final Map<Long, Map<String, String>> configCache = new ConcurrentHashMap<>();

    /**
     * 创建租户配置
     * @param tenantConfigVO 租户配置参数
     * @return 创建结果
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.TENANT_CONFIG_INSERT)
    public ResultData<Void> createTenantConfig(TenantConfigVO tenantConfigVO) {
        ResultData<Void> result = new ResultData<>();
        if (!SessionHolder.isSysAdmin() && !SessionHolder.isOrgAdmin()) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        if (tenantConfigVO == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        // 组织管理员强制归属当前租户
        if (!SessionHolder.isSysAdmin()) {
            tenantConfigVO.setTenantId(SessionHolder.getCurrentTenantId());
        }
        if (tenantConfigVO.getTenantId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        if (StringUtil.isBlank(tenantConfigVO.getName())) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        if (StringUtil.isBlank(tenantConfigVO.getKey())) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        TenantConfigQuery tenantConfigQuery = new TenantConfigQuery();
        tenantConfigQuery.setTenantId(tenantConfigVO.getTenantId());
        tenantConfigQuery.setKey(tenantConfigVO.getKey());
        TenantConfigResult existConfig = tenantConfigDao.queryTenantConfig(tenantConfigQuery);
        if (existConfig != null) {
            result.setErrorCode(ErrorCodeEnum.TENANT_CONFIG_KEY_EXIST);
            return result;
        }
        TenantConfig tenantConfig = new TenantConfig();
        BeanUtil.copyProperties(tenantConfigVO, tenantConfig);
        int count = tenantConfigDao.insertDB(tenantConfig);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.INSERT_DATA_FAIL);
            return result;
        }
        this.invalidateConfigCache(tenantConfig.getTenantId());
        result.setObjId(tenantConfig.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 修改租户配置
     * @param tenantConfigVO 租户配置参数
     * @return 修改结果
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.TENANT_CONFIG_UPDATE)
    @Transactional(transactionManager = "primaryTransactionManager", rollbackFor = Exception.class)
    public ResultData<Void> updateTenantConfig(TenantConfigVO tenantConfigVO) {
        ResultData<Void> result = new ResultData<>();
        if (!SessionHolder.isSysAdmin() && !SessionHolder.isOrgAdmin()) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        if (tenantConfigVO == null || tenantConfigVO.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        if (StringUtil.isBlank(tenantConfigVO.getName())) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        // 组织管理员仅限当前租户配置
        TenantConfigQuery existQuery = new TenantConfigQuery();
        existQuery.setId(tenantConfigVO.getId());
        if (!SessionHolder.isSysAdmin()) {
            existQuery.setTenantId(SessionHolder.getCurrentTenantId());
        }
        TenantConfigResult existConfig = tenantConfigDao.queryTenantConfig(existQuery);
        if (existConfig == null && !SessionHolder.isSysAdmin()) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        Map<String, Object> beforeSnapshot = this.buildConfigSnapshot(existConfig, false);
        AuditDiffContext.captureBefore(beforeSnapshot);
        Long configId = tenantConfigVO.getId();
        String configName = existConfig == null ? null : existConfig.getName();
        String resourceId = String.valueOf(configId);
        AuditDiffContext.captureResource("TENANT_CONFIG", resourceId, configName);
        boolean valueChanged = existConfig != null && !Objects.equals(existConfig.getValue(), tenantConfigVO.getValue());
        TenantConfig tenantConfig = new TenantConfig();
        BeanUtil.copyProperties(tenantConfigVO, tenantConfig);
        // 组织管理员禁止迁移配置租户
        if (!SessionHolder.isSysAdmin()) {
            tenantConfig.setTenantId(SessionHolder.getCurrentTenantId());
        }
        int count = tenantConfigDao.updateDBById(tenantConfig);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.UPDATE_DATA_FAIL);
            return result;
        }
        if (existConfig != null) {
            this.invalidateConfigCache(existConfig.getTenantId());
        }
        this.invalidateConfigCache(tenantConfig.getTenantId());
        TenantConfigResult afterConfig = tenantConfigDao.queryTenantConfig(existQuery);
        Map<String, Object> afterSnapshot = this.buildConfigSnapshot(afterConfig, valueChanged);
        AuditDiffContext.captureAfter(afterSnapshot);
        boolean auditSaved = auditOperationRecorder.recordSuccess(OperateTypeEnum.TENANT_CONFIG_UPDATE, configId);
        if (!auditSaved) {
            throw new BaseException(ErrorCodeEnum.UPDATE_DATA_FAIL);
        }
        result.setObjId(configId);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 删除租户配置
     * @param tenantConfigVO 租户配置参数
     * @return 删除结果
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.TENANT_CONFIG_DELETE)
    public ResultData<Void> deleteTenantConfig(TenantConfigVO tenantConfigVO) {
        ResultData<Void> result = new ResultData<>();
        if (!SessionHolder.isSysAdmin() && !SessionHolder.isOrgAdmin()) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        if (tenantConfigVO == null || tenantConfigVO.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        // 组织管理员仅限当前租户配置
        TenantConfigQuery existQuery = new TenantConfigQuery();
        existQuery.setId(tenantConfigVO.getId());
        if (!SessionHolder.isSysAdmin()) {
            existQuery.setTenantId(SessionHolder.getCurrentTenantId());
        }
        TenantConfigResult existConfig = tenantConfigDao.queryTenantConfig(existQuery);
        if (existConfig == null && !SessionHolder.isSysAdmin()) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        TenantConfig tenantConfig = new TenantConfig();
        tenantConfig.setId(tenantConfigVO.getId());
        int count = tenantConfigDao.deleteDBById(tenantConfig);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.DELETE_DATA_FAIL);
            return result;
        }
        if (existConfig != null) {
            this.invalidateConfigCache(existConfig.getTenantId());
        }
        result.setObjId(tenantConfigVO.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 分页查询租户配置列表
     * @param query 查询参数
     * @return 分页结果
     */
    @Override
    public ResultData<PageResult<TenantConfigResult>> pageTenantConfigList(TenantConfigQuery query) {
        ResultData<PageResult<TenantConfigResult>> result = new ResultData<>();
        if (!SessionHolder.isSysAdmin() && !SessionHolder.isOrgAdmin()) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        if (query == null) {
            query = new TenantConfigQuery();
        }
        PageResult<TenantConfigResult> pageResult = super.pageList(query);
        result.setData(pageResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 创建租户默认配置
     * @param tenantId 租户id
     * @return 创建结果
     */
    @Override
    @Transactional(transactionManager = "primaryTransactionManager", rollbackFor = Exception.class)
    public ResultData<Integer> createDefaultConfig(Long tenantId) {
        ResultData<Integer> result = new ResultData<>();
        if (tenantId == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        int count = 0;
        for (TenantConfigEnum tenantConfigEnum : TenantConfigEnum.values()) {
            TenantConfig tenantConfig = new TenantConfig();
            tenantConfig.setTenantId(tenantId);
            tenantConfig.setName(tenantConfigEnum.getName());
            tenantConfig.setKey(tenantConfigEnum.getKey());
            tenantConfig.setValue(tenantConfigEnum.getValue());
            int insertCount = tenantConfigDao.insertDB(tenantConfig);
            if (insertCount < 1) {
                throw new BaseException(ErrorCodeEnum.INSERT_DATA_FAIL);
            }
            count += insertCount;
        }
        this.invalidateConfigCache(tenantId);
        result.setData(count);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询租户配置value
     * @param tenantId
     * @param key
     * @return
     */
    @Override
    public ResultData<String> queryTenantConfigValue(Long tenantId, String key) {
        ResultData<String> result = new ResultData<>();
        if (tenantId == null || StringUtil.isBlank(key)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        TenantConfigQuery tenantConfigQuery = new TenantConfigQuery();
        tenantConfigQuery.setTenantId(tenantId);
        tenantConfigQuery.setKey(key);
        TenantConfigResult tenantConfigResult = tenantConfigDao.queryTenantConfig(tenantConfigQuery);
        if (tenantConfigResult == null) {
            result.setErrorCode(ErrorCodeEnum.TENANT_CONFIG_NOT_EXIST);
            return result;
        }
        result.setData(tenantConfigResult.getValue());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询租户全部配置，带内存缓存，配置写入时立即失效
     * @param tenantId 租户id
     * @return 配置key-value
     */
    @Override
    public ResultData<Map<String, String>> queryTenantConfigMap(Long tenantId) {
        ResultData<Map<String, String>> result = new ResultData<>();
        if (tenantId == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Map<String, String> configMap = configCache.get(tenantId);
        if (configMap == null) {
            configMap = this.loadConfigMap(tenantId);
            configCache.put(tenantId, configMap);
        }
        if (configMap.isEmpty()) {
            result.setErrorCode(ErrorCodeEnum.TENANT_CONFIG_NOT_EXIST);
            return result;
        }
        Map<String, String> copyMap = new HashMap<>(configMap);
        result.setData(copyMap);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询密码长度规则
     * @param tenantId 租户id，为空时使用枚举默认值
     * @return 密码长度规则
     */
    @Override
    public ResultData<PasswordRuleResult> queryPasswordRule(Long tenantId) {
        ResultData<PasswordRuleResult> result = new ResultData<>();
        Integer minLength = this.queryPwdLengthValue(tenantId, TenantConfigEnum.PWD_MIN_LENGTH);
        Integer maxLength = this.queryPwdLengthValue(tenantId, TenantConfigEnum.PWD_MAX_LENGTH);
        if (minLength > maxLength) {
            logger.warn("queryPasswordRule invalid pwd length config, tenantId={}, minLength={}, maxLength={}", tenantId, minLength, maxLength);
            minLength = Integer.valueOf(TenantConfigEnum.PWD_MIN_LENGTH.getValue());
            maxLength = Integer.valueOf(TenantConfigEnum.PWD_MAX_LENGTH.getValue());
        }
        PasswordRuleResult passwordRuleResult = new PasswordRuleResult();
        passwordRuleResult.setMinLength(minLength);
        passwordRuleResult.setMaxLength(maxLength);
        result.setData(passwordRuleResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询密码长度配置值，缺失或非法时回退枚举默认值
     * @param tenantId 租户id，为空时直接使用枚举默认值
     * @param tenantConfigEnum 密码长度配置枚举
     * @return 密码长度
     */
    private Integer queryPwdLengthValue(Long tenantId, TenantConfigEnum tenantConfigEnum) {
        Integer defaultValue = Integer.valueOf(tenantConfigEnum.getValue());
        if (tenantId == null) {
            return defaultValue;
        }
        ResultData<String> valueResult = this.queryTenantConfigValue(tenantId, tenantConfigEnum.getKey());
        if (valueResult.getCode() != ResultData.OK) {
            return defaultValue;
        }
        String value = valueResult.getData();
        if (StringUtil.isBlank(value) || !StringUtil.isNumeric(value.trim())) {
            return defaultValue;
        }
        return Integer.valueOf(value.trim());
    }

    /**
     * 补充列表数据
     * @param list 租户配置列表
     */
    @Override
    protected void supplyList(List<TenantConfigResult> list) {
        if (CollectionUtil.isEmpty(list)) {
            return;
        }
        super.supplyCreatedByName(list);
        super.supplyUpdatedByName(list);
    }

    /**
     * 分页查询总数
     * @param query 查询参数
     * @return 总数
     */
    @Override
    protected int queryCount(TenantConfigQuery query) {
        return tenantConfigDao.queryTenantConfigCount(query);
    }

    /**
     * 分页查询列表
     * @param query 查询参数
     * @return 租户配置列表
     */
    @Override
    protected List<TenantConfigResult> queryList(TenantConfigQuery query) {
        return tenantConfigDao.queryTenantConfigList(query);
    }

    /**
     * 从数据库加载租户配置map
     * @param tenantId 租户id
     * @return 配置key-value，无配置返回空map
     */
    private Map<String, String> loadConfigMap(Long tenantId) {
        TenantConfigQuery tenantConfigQuery = new TenantConfigQuery();
        tenantConfigQuery.setTenantId(tenantId);
        tenantConfigQuery.setPage(false);
        List<TenantConfigResult> tenantConfigList = tenantConfigDao.queryTenantConfigList(tenantConfigQuery);
        if (CollectionUtil.isEmpty(tenantConfigList)) {
            return Map.of();
        }
        return tenantConfigList.stream()
                .filter(v -> StringUtil.isNotBlank(v.getKey()) && StringUtil.isNotBlank(v.getValue()))
                .collect(Collectors.toMap(TenantConfigResult::getKey, TenantConfigResult::getValue, (v1, v2) -> v2));
    }

    /**
     * 构建配置审计差异快照，配置值不落明文
     * @param config 租户配置
     * @param valueChanged 值是否变更
     * @return 快照键值对，配置不存在返回空Map
     */
    private Map<String, Object> buildConfigSnapshot(TenantConfigResult config, boolean valueChanged) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        if (config == null) {
            return snapshot;
        }
        snapshot.put("key", config.getKey());
        snapshot.put("name", config.getName());
        snapshot.put("value", valueChanged ? "已变更" : "受保护值");
        return snapshot;
    }

    /**
     * 失效租户配置缓存
     * @param tenantId 租户id
     */
    private void invalidateConfigCache(Long tenantId) {
        if (tenantId == null) {
            return;
        }
        configCache.remove(tenantId);
    }
}
