package com.lumkon.workflow.engine;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.form.dto.FormFieldDefinition;
import com.lumkon.common.bean.form.entity.FormObjValue;
import com.lumkon.common.bean.form.query.FormQuery;
import com.lumkon.common.bean.workflow.dto.WfAgentRunRequest;
import com.lumkon.common.bean.workflow.dto.WfAgentToolDefinition;
import com.lumkon.common.bean.workflow.dto.WfAgentToolField;
import com.lumkon.common.bean.workflow.dto.WfSyncResult;
import com.lumkon.common.bean.workflow.entity.WfInstance;
import com.lumkon.common.bean.workflow.query.WfTemplateQuery;
import com.lumkon.common.bean.workflow.result.WfTemplateResult;
import com.lumkon.common.bean.workflow.vo.WfRunVO;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.StatusEnum;
import com.lumkon.common.enums.WorkflowInstanceStatusEnum;
import com.lumkon.common.enums.WorkflowTriggerTypeEnum;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.common.workflow.IWfAgentRunner;
import com.lumkon.common.workflow.IWfSyncRunner;
import com.lumkon.dao.workflow.WfTemplateDao;
import com.lumkon.form.service.IFormService;
import com.lumkon.form.util.FormSchemaUtil;
import com.lumkon.manage.BaseService;
import com.lumkon.workflow.service.IWorkflowInstanceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-24 12:00:00
 * 智能体工作流运行器，提供结构化工具定义并异步启动限时等待
 */
@Component
public class WfAgentRunner extends BaseService implements IWfAgentRunner {
    private static final Logger logger = LoggerFactory.getLogger(WfAgentRunner.class);
    @Autowired
    private WfTemplateDao templateDao;
    @Autowired
    private IFormService formService;
    @Autowired
    private IWorkflowInstanceService instanceService;
    @Autowired
    private IWfSyncRunner syncRunner;
    private long maxWaitMs = 30000L;
    private long pollIntervalMs = 500L;

    /**
     * 查询可装配给智能体的工作流工具定义
     * @param workflowIds 工作流id列表
     * @return 工具定义列表
     */
    @Override
    public ResultData<List<WfAgentToolDefinition>> queryAgentToolList(List<Long> workflowIds) {
        ResultData<List<WfAgentToolDefinition>> result = new ResultData<>();
        if (CollectionUtil.isEmpty(workflowIds)) {
            result.setData(new ArrayList<>());
            result.setCode(ResultData.OK);
            return result;
        }
        WfTemplateQuery query = new WfTemplateQuery();
        query.setIds(workflowIds);
        Integer status = StatusEnum.NORMAL.getValue();
        query.setStatus(status);
        query.setPage(false);
        super.scopeTenant(query);
        List<WfTemplateResult> templates = templateDao.queryTemplateList(query);
        if (CollectionUtil.isEmpty(templates)) {
            result.setData(new ArrayList<>());
            result.setCode(ResultData.OK);
            return result;
        }
        List<WfAgentToolDefinition> definitions = new ArrayList<>();
        for (WfTemplateResult template : templates) {
            if (template.getRevId() == null) {
                continue;
            }
            Long templateId = template.getId();
            WfAgentToolDefinition definition = this.buildTemplateDefinition(template, templateId);
            if (definition != null) {
                definitions.add(definition);
            }
        }
        result.setData(definitions);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 异步启动工作流并在限定时间内等待执行状态
     * @param request 运行请求
     * @return 工作流执行结果
     */
    @Override
    public ResultData<WfSyncResult> runAgent(WfAgentRunRequest request) {
        ResultData<WfSyncResult> result = new ResultData<>();
        if (request == null || request.getTemplateId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Map<String, Object> requestValues = request.getValues();
        if (requestValues != null) {
            for (Map.Entry<String, Object> entry : requestValues.entrySet()) {
                String code = entry.getKey();
                Object fieldValue = entry.getValue();
                if (StringUtil.isBlank(code) || fieldValue == null) {
                    result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
                    result.setMessage("工作流字段编码和值不能为空");
                    return result;
                }
            }
        }
        WfRunVO runVO = new WfRunVO();
        Long templateId = request.getTemplateId();
        runVO.setTemplateId(templateId);
        String inputText = request.getInputText();
        runVO.setInputText(inputText);
        Integer triggerType = WorkflowTriggerTypeEnum.AGENT.getValue();
        Long triggerId = request.getTriggerId();
        runVO.setTriggerId(triggerId);
        String requestKey = request.getRequestKey();
        runVO.setRequestKey(requestKey);
        List<Long> callChain = request.getCallChain();
        runVO.setCallChain(callChain);
        List<FormObjValue> values = new ArrayList<>();
        if (requestValues != null) {
            for (Map.Entry<String, Object> entry : requestValues.entrySet()) {
                String code = entry.getKey();
                Object fieldValue = entry.getValue();
                FormObjValue value = new FormObjValue();
                value.setCode(code);
                String valueText = String.valueOf(fieldValue);
                value.setValue(valueText);
                values.add(value);
            }
        }
        runVO.setValues(values);
        // 豁免复杂控件必填与需求文本灌入由 runWorkflow 按可信触发类型判定，本方法不另设标志位
        ResultData<WfInstance> runResult = instanceService.runWorkflow(runVO, triggerType);
        if (runResult.getCode() != ResultData.OK) {
            int errorCode = runResult.getCode();
            String errorMessage = runResult.getMessage();
            result.setCode(errorCode);
            result.setMessage(errorMessage);
            return result;
        }
        WfInstance instance = runResult.getData();
        if (instance == null || instance.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.SYSTEM_ERROR);
            return result;
        }
        Long instanceId = instance.getId();
        long deadline = System.currentTimeMillis() + maxWaitMs;
        while (true) {
            ResultData<WfSyncResult> queryResult = syncRunner.querySyncResult(instanceId);
            if (queryResult.getCode() != ResultData.OK) {
                int errorCode = queryResult.getCode();
                String errorMessage = queryResult.getMessage();
                result.setCode(errorCode);
                result.setMessage(errorMessage);
                return result;
            }
            WfSyncResult syncResult = queryResult.getData();
            Integer syncStatus = syncResult.getStatus();
            if (!WorkflowInstanceStatusEnum.RUNNING.getValue().equals(syncStatus)) {
                result.setData(syncResult);
                result.setCode(ResultData.OK);
                return result;
            }
            if (System.currentTimeMillis() >= deadline) {
                logger.info("wf agent wait finished, instanceId={}, status={}", instanceId, syncStatus);
                result.setData(syncResult);
                result.setCode(ResultData.OK);
                return result;
            }
            try {
                Thread.sleep(pollIntervalMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                logger.warn("wf agent wait interrupted, instanceId={}", instanceId);
                result.setData(syncResult);
                result.setCode(ResultData.OK);
                return result;
            }
        }
    }

    /**
     * 构建单模板工具定义，表单解析失败仅跳过当前模板不影响其余装配
     * @param template 模板查询结果
     * @param templateId 模板id
     * @return 工具定义，模板不可用返回null
     */
    private WfAgentToolDefinition buildTemplateDefinition(WfTemplateResult template, Long templateId) {
        try {
            WfAgentToolDefinition definition = new WfAgentToolDefinition();
            definition.setTemplateId(templateId);
            String name = template.getName();
            definition.setName(name);
            String description = template.getDescription();
            definition.setDescription(description);
            Long formId = template.getFormId();
            if (formId == null) {
                return definition;
            }
            FormQuery formQuery = new FormQuery();
            formQuery.setId(formId);
            ResultData<String> formResult = formService.queryFormJson(formQuery);
            if (formResult.getCode() != ResultData.OK) {
                logger.warn("queryAgentToolList skip template, templateId={}, formId={}, errMsg={}",
                        templateId, formId, formResult.getMessage());
                return null;
            }
            String formJson = formResult.getData();
            ResultData<List<FormFieldDefinition>> fieldResult = FormSchemaUtil.analyzeFieldDefinitions(formJson);
            if (fieldResult.getCode() != ResultData.OK) {
                logger.warn("queryAgentToolList skip template, templateId={}, formId={}, errMsg={}",
                        templateId, formId, fieldResult.getMessage());
                return null;
            }
            definition.setFormBound(true);
            List<FormFieldDefinition> fieldDefinitions = fieldResult.getData();
            List<WfAgentToolField> fields = this.buildToolFields(fieldDefinitions);
            definition.setFields(fields);
            return definition;
        } catch (RuntimeException e) {
            logger.warn("queryAgentToolList skip template, templateId={}, error", templateId, e);
            return null;
        }
    }

    /**
     * 转换表单字段定义为工具字段定义，仅暴露简单控件且一律选填
     * @param fieldDefinitions 表单字段定义
     * @return 工具字段定义列表
     */
    private List<WfAgentToolField> buildToolFields(List<FormFieldDefinition> fieldDefinitions) {
        List<WfAgentToolField> fields = new ArrayList<>();
        if (CollectionUtil.isEmpty(fieldDefinitions)) {
            return fields;
        }
        for (FormFieldDefinition fieldDefinition : fieldDefinitions) {
            String type = fieldDefinition.getType();
            // 引用类与未识别控件不进工具参数，服务端对智能体触发已豁免其必填
            if (!FormSchemaUtil.isSimpleFieldType(type)) {
                continue;
            }
            WfAgentToolField field = new WfAgentToolField();
            String code = fieldDefinition.getCode();
            field.setCode(code);
            String label = fieldDefinition.getLabel();
            field.setLabel(label);
            field.setType(type);
            // 工具参数一律选填，漏填由服务端必填校验兜底并报明确字段名
            field.setRequired(false);
            String description = fieldDefinition.getDescription();
            if (fieldDefinition.isRequired()) {
                description = description + "（必填，未填写将导致工作流执行失败）";
            }
            field.setDescription(description);
            List<String> optionValues = fieldDefinition.getOptionValues();
            field.setOptionValues(optionValues);
            fields.add(field);
        }
        return fields;
    }
}
