package com.lumkon.workflow.service.impl;

import com.lumkon.common.bean.base.BaseException;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.workflow.entity.WfTemplate;
import com.lumkon.common.bean.workflow.entity.WfTemplateVersion;
import com.lumkon.common.bean.workflow.query.WfTemplateQuery;
import com.lumkon.common.bean.workflow.query.WfTemplateVersionQuery;
import com.lumkon.common.bean.workflow.query.WfInstanceQuery;
import com.lumkon.common.bean.workflow.result.WfTemplateResult;
import com.lumkon.common.bean.workflow.result.WfTemplateVersionResult;
import com.lumkon.common.bean.workflow.vo.WfTemplateVO;
import com.lumkon.common.bean.form.query.FormQuery;
import com.lumkon.common.bean.form.query.FormVersionQuery;
import com.lumkon.common.bean.form.result.FormResult;
import com.lumkon.common.bean.form.result.FormVersionResult;
import com.lumkon.common.enums.DeleteFlagEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.ObjectTypeEnum;
import com.lumkon.common.enums.OperateTypeEnum;
import com.lumkon.common.enums.StatusEnum;
import com.lumkon.config.aspectj.annotation.DataScope;
import com.lumkon.config.aspectj.annotation.LogPrint;
import com.lumkon.config.aspectj.annotation.LogOperate;
import com.lumkon.dao.workflow.WfTemplateDao;
import com.lumkon.dao.workflow.WfTemplateVersionDao;
import com.lumkon.dao.workflow.WfInstanceDao;
import com.lumkon.dao.form.FormDao;
import com.lumkon.dao.form.FormVersionDao;
import com.lumkon.manage.BaseService;
import com.lumkon.common.utils.BeanUtil;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.common.utils.TextUtil;
import com.lumkon.workflow.service.IWorkflowService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-08-11 10:00:00
 */
@Service
@LogPrint
public class WorkflowServiceImpl extends BaseService<WfTemplateQuery, WfTemplateResult> implements IWorkflowService {
    private final static Logger logger = LoggerFactory.getLogger(WorkflowServiceImpl.class);
    @Autowired
    private WfTemplateDao templateDao;
    @Autowired
    private WfTemplateVersionDao templateVersionDao;
    @Autowired
    private WfInstanceDao instanceDao;
    @Autowired
    private FormDao formDao;
    @Autowired
    private FormVersionDao formVersionDao;

    /**
     * 创建工作流
     * @param templateVO
     * @return
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.WORKFLOW_INSERT)
    @Transactional(transactionManager = "primaryTransactionManager", rollbackFor = Exception.class)
    public ResultData<Void> createWorkflow(WfTemplateVO templateVO) {
        ResultData<Void> result = new ResultData<>();
        if (templateVO == null || StringUtil.isBlank(templateVO.getName())) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        // 输入表单绑定可选，绑定时校验表单存在
        if (templateVO.getFormId() != null && !checkFormExist(templateVO.getFormId())) {
            result.setErrorCode(ErrorCodeEnum.FORM_NOT_EXIST);
            return result;
        }
        Long templateId = super.genObjectId(ObjectTypeEnum.WORKFLOW);
        WfTemplateVersion version = new WfTemplateVersion();
        version.setTemplateId(templateId);
        version.setRevCode(1);
        version.setRevNum("0.1");
        int count = templateVersionDao.insertDB(version);
        if (count < 1) {
            logger.error("createWorkflow error, insert version db fail");
            throw new BaseException(ErrorCodeEnum.INSERT_DATA_FAIL);
        }
        WfTemplate template = new WfTemplate();
        BeanUtil.copyProperties(templateVO, template);
        // 非站点管理员强制归属当前租户
        if (!SessionHolder.isSysAdmin()) {
            template.setTenantId(SessionHolder.getCurrentTenantId());
        }
        template.setId(templateId);
        template.setStatus(templateVO.getStatus() == null ? StatusEnum.ABNORMAL.getValue() : templateVO.getStatus());
        template.setRevId(version.getId());
        template.setRevNum("0.1");
        count = templateDao.insertDB(template);
        if (count < 1) {
            logger.error("createWorkflow error, insert template db fail");
            throw new BaseException(ErrorCodeEnum.INSERT_DATA_FAIL);
        }
        result.setObjId(templateId);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 修改工作流
     * @param templateVO
     * @return
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.WORKFLOW_UPDATE)
    public ResultData<Void> updateWorkflow(WfTemplateVO templateVO) {
        ResultData<Void> result = new ResultData<>();
        if (templateVO == null || templateVO.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        WfTemplateQuery query = new WfTemplateQuery();
        query.setId(templateVO.getId());
        super.scopeTenant(query);
        WfTemplateResult templateResult = templateDao.queryTemplate(query);
        if (templateResult == null) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_NOT_FOUND);
            return result;
        }
        // 输入表单绑定可选，绑定时校验表单存在
        if (templateVO.getFormId() != null && !checkFormExist(templateVO.getFormId())) {
            result.setErrorCode(ErrorCodeEnum.FORM_NOT_EXIST);
            return result;
        }
        WfTemplate template = new WfTemplate();
        BeanUtil.copyProperties(templateVO, template);
        int count = templateDao.updateDBById(template);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.UPDATE_DATA_FAIL);
            return result;
        }
        result.setObjId(templateVO.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 删除工作流
     * @param templateVO
     * @return
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.WORKFLOW_DELETE)
    public ResultData<Void> deleteWorkflow(WfTemplateVO templateVO) {
        ResultData<Void> result = new ResultData<>();
        if (templateVO == null || templateVO.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        WfTemplateQuery query = new WfTemplateQuery();
        query.setId(templateVO.getId());
        super.scopeTenant(query);
        WfTemplateResult templateResult = templateDao.queryTemplate(query);
        if (templateResult == null) {
            result.setCode(ResultData.OK);
            return result;
        }
        WfInstanceQuery runQuery = new WfInstanceQuery();
        runQuery.setTemplateId(templateVO.getId());
        int runCount = instanceDao.queryInstanceCount(runQuery);
        if (runCount > 0) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_HAS_RUN_HISTORY);
            return result;
        }
        WfTemplate template = new WfTemplate();
        template.setId(templateVO.getId());
        int count = templateDao.deleteDBById(template);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.DELETE_DATA_FAIL);
            return result;
        }
        result.setObjId(templateVO.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 分页查询工作流
     * @param query
     * @return
     */
    @Override
    @DataScope
    public ResultData<PageResult<WfTemplateResult>> pageWorkflowList(WfTemplateQuery query) {
        ResultData<PageResult<WfTemplateResult>> result = new ResultData<>();
        if (query == null) {
            query = new WfTemplateQuery();
        }
        result.setData(super.pageList(query));
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询工作流详情
     * @param query
     * @return
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.WORKFLOW_DETAIL)
    public ResultData<WfTemplateResult> queryWorkflowDetail(WfTemplateQuery query) {
        ResultData<WfTemplateResult> result = new ResultData<>();
        if (query == null || query.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        super.scopeTenant(query);
        WfTemplateResult templateResult = templateDao.queryTemplate(query);
        if (templateResult == null) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_NOT_FOUND);
            return result;
        }
        ResultData<Void> fillResult = this.fillFormJson(templateResult);
        if (fillResult.getCode() != ResultData.OK) {
            int errorCode = fillResult.getCode();
            String errorMessage = fillResult.getMessage();
            result.setCode(errorCode);
            result.setMessage(errorMessage);
            return result;
        }
        result.setData(templateResult);
        result.setObjId(templateResult.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 统计可用工作流数量，与工作流列表同口径
     * @param query 查询参数
     * @return 数量结果
     */
    @Override
    @DataScope
    public ResultData<Integer> countMyWorkflows(WfTemplateQuery query) {
        ResultData<Integer> result = new ResultData<>();
        if (query == null) {
            query = new WfTemplateQuery();
        }
        if (!SessionHolder.isSysAdmin()) {
            query.setTenantId(SessionHolder.getCurrentTenantId());
        }
        int count = templateDao.queryTemplateCount(query);
        result.setData(count);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 导出工作流DSL为YAML文本
     * @param templateVO 模板参数
     * @return YAML文本
     */
    @Override
    public ResultData<String> exportWorkflow(WfTemplateVO templateVO) {
        ResultData<String> result = new ResultData<>();
        if (templateVO == null || templateVO.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        WfTemplateQuery query = new WfTemplateQuery();
        query.setId(templateVO.getId());
        super.scopeTenant(query);
        WfTemplateResult templateResult = templateDao.queryTemplate(query);
        if (templateResult == null) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_NOT_FOUND);
            return result;
        }
        Long revId = templateResult.getRevId();
        if (revId == null) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_VERSION_NOT_FOUND);
            return result;
        }
        WfTemplateVersionQuery versionQuery = new WfTemplateVersionQuery();
        versionQuery.setId(revId);
        versionQuery.setTemplateId(templateResult.getId());
        WfTemplateVersionResult versionResult = templateVersionDao.queryVersion(versionQuery);
        if (versionResult == null) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_VERSION_NOT_FOUND);
            return result;
        }
        Map<String, Object> dslMap = new LinkedHashMap<>();
        dslMap.put("name", templateResult.getName());
        dslMap.put("description", templateResult.getDescription());
        dslMap.put("status", templateResult.getStatus());
        dslMap.put("revNum", versionResult.getRevNum());
        Map<String, Object> dag = JsonUtil.toMap(versionResult.getDagJson());
        if (dag == null) {
            dag = new LinkedHashMap<>();
        }
        dslMap.put("dag", dag);
        Object globalVars = this.parseGlobalVars(versionResult.getGlobalVars());
        dslMap.put("globalVars", globalVars);
        DumperOptions options = new DumperOptions();
        options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        options.setAllowUnicode(true);
        Yaml yaml = new Yaml(options);
        String dsl = yaml.dump(dslMap);
        result.setData(dsl);
        result.setObjId(templateResult.getId());
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 导入工作流DSL新建模板，导入后默认停用且不绑定输入表单
     * @param templateVO 模板参数
     * @return 导入结果
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.WORKFLOW_IMPORT)
    @Transactional(transactionManager = "primaryTransactionManager", rollbackFor = Exception.class)
    public ResultData<Void> importWorkflow(WfTemplateVO templateVO) {
        ResultData<Void> result = new ResultData<>();
        if (templateVO == null || StringUtil.isBlank(templateVO.getDsl())) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        LoaderOptions loaderOptions = new LoaderOptions();
        SafeConstructor safeConstructor = new SafeConstructor(loaderOptions);
        Yaml yaml = new Yaml(safeConstructor);
        Object loaded;
        try {
            loaded = yaml.load(templateVO.getDsl());
        } catch (RuntimeException e) {
            logger.warn("importWorkflow dsl parse fail, errMsg={}", e.getMessage());
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_DSL_INVALID);
            return result;
        }
        if (!(loaded instanceof Map)) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_DSL_INVALID);
            return result;
        }
        Map<?, ?> dslMap = (Map<?, ?>) loaded;
        Object nameValue = dslMap.get("name");
        if (!(nameValue instanceof String)) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_DSL_INVALID);
            return result;
        }
        String name = (String) nameValue;
        if (StringUtil.isBlank(name)) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_DSL_INVALID);
            return result;
        }
        Object dagValue = dslMap.get("dag");
        if (!(dagValue instanceof Map)) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_DSL_INVALID);
            return result;
        }
        Map<?, ?> dagMap = (Map<?, ?>) dagValue;
        if (dagMap.isEmpty()) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_DSL_INVALID);
            return result;
        }
        Object globalVarsValue = dslMap.get("globalVars");
        if (globalVarsValue != null && !(globalVarsValue instanceof Map) && !(globalVarsValue instanceof List)) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_DSL_INVALID);
            return result;
        }
        WfTemplateVO createVO = new WfTemplateVO();
        createVO.setName(name);
        Object descriptionValue = dslMap.get("description");
        if (descriptionValue instanceof String) {
            String description = (String) descriptionValue;
            createVO.setDescription(description);
        }
        createVO.setStatus(StatusEnum.ABNORMAL.getValue());
        ResultData<Void> createResult = this.createWorkflow(createVO);
        if (createResult.getCode() != ResultData.OK) {
            int errorCode = createResult.getCode();
            String errorMessage = createResult.getMessage();
            result.setCode(errorCode);
            result.setMessage(errorMessage);
            return result;
        }
        Long templateId = createResult.getObjId();
        WfTemplateQuery templateQuery = new WfTemplateQuery();
        templateQuery.setId(templateId);
        WfTemplateResult templateResult = templateDao.queryTemplate(templateQuery);
        if (templateResult == null || templateResult.getRevId() == null) {
            logger.error("importWorkflow error, template version missing after create");
            throw new BaseException(ErrorCodeEnum.WORKFLOW_VERSION_NOT_FOUND);
        }
        WfTemplateVersion version = new WfTemplateVersion();
        version.setId(templateResult.getRevId());
        String dagJson = JsonUtil.toString(dagValue);
        version.setDagJson(dagJson);
        if (globalVarsValue != null) {
            String globalVars = JsonUtil.toString(globalVarsValue);
            version.setGlobalVars(globalVars);
        }
        int count = templateVersionDao.updateDBById(version);
        if (count < 1) {
            logger.error("importWorkflow error, update version db fail");
            throw new BaseException(ErrorCodeEnum.UPDATE_DATA_FAIL);
        }
        logger.info("importWorkflow success, templateId={}", templateId);
        result.setObjId(templateId);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 补充列表数据
     * @param list 列表
     */
    @Override
    protected void supplyList(List<WfTemplateResult> list) {
        if (CollectionUtil.isEmpty(list)) {
            return;
        }
        super.supplyCreatedByName(list);
        super.supplyUpdatedByName(list);
        list.forEach(item -> item.setStatusName(StatusEnum.indexOf(item.getStatus()).getDesc()));
    }

    /**
     * 查询数量
     * @param query 查询参数
     * @return
     */
    @Override
    protected int queryCount(WfTemplateQuery query) { return templateDao.queryTemplateCount(query); }

    /**
     * 拆线呢列表
     * @param query 查询参数
     * @return
     */
    @Override
    protected List<WfTemplateResult> queryList(WfTemplateQuery query) { return templateDao.queryTemplateList(query); }

    /**
     * 查询最大id
     * @return
     */
    @Override
    protected Long queryMaxId() { return templateDao.queryTemplateMaxId(); }

    /**
     * 校验表单是否存在
     * @param formId 表单id
     * @return true表单存在且存活
     */
    private boolean checkFormExist(Long formId) {
        if (formId == null) {
            return false;
        }
        FormQuery formQuery = new FormQuery();
        formQuery.setId(formId);
        super.scopeTenant(formQuery);
        FormResult formResult = formDao.queryForm(formQuery);
        if (formResult == null) {
            return false;
        }
        Integer deleteFlag = formResult.getDeleteFlag();
        Integer normalFlag = DeleteFlagEnum.NORMAL.getValue();
        return normalFlag.equals(deleteFlag);
    }

    /**
     * 填充绑定表单JSON定义
     * @param templateResult 模板结果
     * @return 填充结果
     */
    private ResultData<Void> fillFormJson(WfTemplateResult templateResult) {
        ResultData<Void> result = new ResultData<>();
        if (templateResult == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Long formId = templateResult.getFormId();
        if (formId == null) {
            result.setCode(ResultData.OK);
            return result;
        }
        FormQuery formQuery = new FormQuery();
        formQuery.setId(formId);
        super.scopeTenant(formQuery);
        FormResult formResult = formDao.queryForm(formQuery);
        if (formResult == null) {
            result.setErrorCode(ErrorCodeEnum.FORM_NOT_EXIST);
            return result;
        }
        Integer deleteFlag = formResult.getDeleteFlag();
        Integer normalFlag = DeleteFlagEnum.NORMAL.getValue();
        if (!normalFlag.equals(deleteFlag)) {
            result.setErrorCode(ErrorCodeEnum.FORM_NOT_EXIST);
            return result;
        }
        Long formRevId = formResult.getRevId();
        templateResult.setFormRevId(formRevId);
        if (formRevId == null) {
            result.setErrorCode(ErrorCodeEnum.FORM_VERSION_NOT_EXIST);
            return result;
        }
        FormVersionQuery formVersionQuery = new FormVersionQuery();
        formVersionQuery.setId(formRevId);
        formVersionQuery.setFormId(formId);
        FormVersionResult formVersionResult = formVersionDao.queryFormVersion(formVersionQuery);
        if (formVersionResult == null) {
            result.setErrorCode(ErrorCodeEnum.FORM_VERSION_NOT_EXIST);
            return result;
        }
        String filePath = formVersionResult.getFilePath();
        if (StringUtil.isBlank(filePath)) {
            result.setErrorCode(ErrorCodeEnum.FORM_VERSION_NOT_EXIST);
            result.setMessage("表单版本内容不存在");
            return result;
        }
        ResultData<String> textResult = TextUtil.getFromText(filePath, false);
        if (textResult.getCode() != ResultData.OK) {
            int errorCode = textResult.getCode();
            String errorMessage = textResult.getMessage();
            result.setCode(errorCode);
            result.setMessage(errorMessage);
            return result;
        }
        String formJson = textResult.getData();
        templateResult.setFormJson(formJson);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 解析全局变量JSON为动态结构，空内容返回空Map
     * @param globalVars 全局变量JSON
     * @return 动态结构
     */
    private Object parseGlobalVars(String globalVars) {
        if (StringUtil.isBlank(globalVars)) {
            return new LinkedHashMap<String, Object>();
        }
        Object parsed = JsonUtil.toObject(globalVars, Object.class);
        if (parsed == null) {
            return new LinkedHashMap<String, Object>();
        }
        return parsed;
    }
}
