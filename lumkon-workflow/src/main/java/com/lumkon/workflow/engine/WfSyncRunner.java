package com.lumkon.workflow.engine;

import com.lumkon.common.bean.base.BaseContext;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.form.query.FormFieldQuery;
import com.lumkon.common.bean.form.result.FormFieldResult;
import com.lumkon.common.bean.workflow.dto.WfSyncResult;
import com.lumkon.common.bean.workflow.entity.WfInstance;
import com.lumkon.common.bean.workflow.query.WfInstanceNodeQuery;
import com.lumkon.common.bean.workflow.query.WfInstanceQuery;
import com.lumkon.common.bean.workflow.query.WfTemplateQuery;
import com.lumkon.common.bean.workflow.query.WfTemplateVersionQuery;
import com.lumkon.common.bean.workflow.result.WfInstanceNodeResult;
import com.lumkon.common.bean.workflow.result.WfInstanceResult;
import com.lumkon.common.bean.workflow.result.WfTemplateResult;
import com.lumkon.common.bean.workflow.result.WfTemplateVersionResult;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.FormFieldTypeEnum;
import com.lumkon.common.enums.ObjectTypeEnum;
import com.lumkon.common.enums.StatusEnum;
import com.lumkon.common.enums.WorkflowInstanceStatusEnum;
import com.lumkon.common.enums.WorkflowNodeStatusEnum;
import com.lumkon.common.enums.WorkflowTemplateTypeEnum;
import com.lumkon.common.enums.WorkflowTriggerTypeEnum;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.MapUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.common.utils.TraceLogUtil;
import com.lumkon.llm.runner.IWfSyncRunner;
import com.lumkon.common.bean.workflow.holder.WorkflowCallStackHolder;
import com.lumkon.dao.workflow.WfInstanceDao;
import com.lumkon.dao.workflow.WfInstanceNodeDao;
import com.lumkon.dao.workflow.WfTemplateDao;
import com.lumkon.dao.workflow.WfTemplateVersionDao;
import com.lumkon.form.service.IFormFieldService;
import com.lumkon.manage.BaseService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 14:00:00
 * 工作流同步执行器：建实例后在当前线程执行DAG，收集结束节点输出供工具与迭代节点消费
 */
@Component
public class WfSyncRunner extends BaseService implements IWfSyncRunner {
    private static final Logger logger = LoggerFactory.getLogger(WfSyncRunner.class);
    @Autowired
    private WfTemplateDao templateDao;
    @Autowired
    private WfTemplateVersionDao templateVersionDao;
    @Autowired
    private WfInstanceDao instanceDao;
    @Autowired
    private WfInstanceNodeDao instanceNodeDao;
    @Autowired
    private DagExecutor dagExecutor;
    @Autowired
    private IFormFieldService formFieldService;

    /**
     * 同步执行已发布工作流并收集结束节点输出
     * @param templateId 工作流模板id
     * @param inputText 输入文本
     * @return 同步执行结果
     */
    @Override
    public ResultData<WfSyncResult> runSync(Long templateId, String inputText) {
        ResultData<WfSyncResult> result = new ResultData<>();
        if (templateId == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        if (StringUtil.isBlank(inputText)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        List<Long> callChain = WorkflowCallStackHolder.getCallChain();
        if (callChain.contains(templateId)) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_NODE_EXEC_FAILED);
            result.setMessage("检测到工作流循环调用");
            return result;
        }
        if (callChain.size() >= 8) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_NODE_EXEC_FAILED);
            result.setMessage("工作流嵌套层级超过限制");
            return result;
        }
        List<Long> nextCallChain = new ArrayList<>(callChain);
        nextCallChain.add(templateId);
        WfTemplateQuery templateQuery = new WfTemplateQuery();
        templateQuery.setId(templateId);
        super.scopeTenant(templateQuery);
        WfTemplateResult template = templateDao.queryTemplate(templateQuery);
        if (template == null) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_NOT_FOUND);
            return result;
        }
        if (!StatusEnum.NORMAL.getValue().equals(template.getStatus())) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_NOT_FOUND);
            result.setMessage("工作流已停用");
            return result;
        }
        if (template.getRevId() == null) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_NO_PUBLISHED_VERSION);
            return result;
        }
        WfTemplateVersionQuery versionQuery = new WfTemplateVersionQuery();
        versionQuery.setId(template.getRevId());
        versionQuery.setTemplateId(templateId);
        WfTemplateVersionResult versionResult = templateVersionDao.queryVersion(versionQuery);
        if (versionResult == null || StringUtil.isBlank(versionResult.getDagJson())) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_DAG_INVALID);
            return result;
        }
        String dagJson = versionResult.getDagJson();
        if (this.containsHumanReview(dagJson)) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_NODE_EXEC_FAILED);
            result.setMessage("子工作流包含人工审核节点，不支持同步调用");
            return result;
        }
        Map<String, String> valueMap = this.buildInputMap(template.getFormId(), inputText);
        Long instanceId = super.genObjectId(ObjectTypeEnum.WORKFLOW_INSTANCE);
        WfInstance instance = new WfInstance();
        instance.setId(instanceId);
        instance.setTemplateId(templateId);
        instance.setRevId(template.getRevId());
        instance.setRevNum(template.getRevNum());
        instance.setStatus(WorkflowInstanceStatusEnum.RUNNING.getValue());
        Integer triggerType = WorkflowTriggerTypeEnum.ITERATION.getValue();
        instance.setTriggerType(triggerType);
        String callChainText = JsonUtil.toString(nextCallChain);
        instance.setCallChain(callChainText);
        instance.setInputText(inputText);
        int count = instanceDao.insertDB(instance);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.INSERT_DATA_FAIL);
            return result;
        }
        BaseContext context = new BaseContext();
        context.putVal(WfInstance.class, instance);
        context.put("valueMap", valueMap);
        context.put("showValueMap", new HashMap<>());
        context.put("valueTypeMap", new HashMap<>());
        context.put("templateName", template.getName());
        context.put("callChain", nextCallChain);
        // 子执行会重置链路id，执行后恢复父链路避免工具与迭代调用断链
        String parentTrackId = TraceLogUtil.getTrackId();
        try {
            dagExecutor.execute(context, dagJson);
        } catch (Exception e) {
            logger.error("wf sync execute error, templateId={}, instanceId={}", templateId, instanceId, e);
            this.markFailed(instanceId, "工作流同步执行失败");
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_NODE_EXEC_FAILED);
            result.setMessage("工作流同步执行失败");
            return result;
        } finally {
            if (StringUtil.isNotBlank(parentTrackId)) {
                TraceLogUtil.generateTrackId(parentTrackId);
            } else {
                TraceLogUtil.removeTrackId();
            }
        }
        ResultData<WfSyncResult> queryResult = this.querySyncResult(instanceId);
        if (queryResult.getCode() != ResultData.OK) {
            int errorCode = queryResult.getCode();
            String errorMessage = queryResult.getMessage();
            result.setCode(errorCode);
            result.setMessage(errorMessage);
            return result;
        }
        WfSyncResult syncResult = queryResult.getData();
        result.setData(syncResult);
        Integer syncStatus = syncResult.getStatus();
        if (!WorkflowInstanceStatusEnum.SUCCESS.getValue().equals(syncStatus)) {
            String errorMsg = syncResult.getErrorMsg();
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_NODE_EXEC_FAILED);
            boolean errorMsgBlank = StringUtil.isBlank(errorMsg);
            result.setMessage(errorMsgBlank ? "工作流执行未成功" : errorMsg);
            return result;
        }
        result.setData(syncResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询工作流实例执行结果
     * @param instanceId 实例id
     * @return 工作流执行结果
     */
    @Override
    public ResultData<WfSyncResult> querySyncResult(Long instanceId) {
        ResultData<WfSyncResult> result = new ResultData<>();
        if (instanceId == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        WfInstanceQuery instanceQuery = new WfInstanceQuery();
        instanceQuery.setId(instanceId);
        super.scopeTenant(instanceQuery);
        WfInstanceResult instanceResult = instanceDao.queryInstance(instanceQuery);
        if (instanceResult == null) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_RUN_NOT_FOUND);
            return result;
        }
        WfSyncResult syncResult = new WfSyncResult();
        syncResult.setInstanceId(instanceId);
        String templateName = instanceResult.getTemplateName();
        syncResult.setTemplateName(templateName);
        syncResult.setStatus(instanceResult.getStatus());
        Integer instanceStatus = instanceResult.getStatus();
        String statusName = WorkflowInstanceStatusEnum.indexOf(instanceStatus).getDesc();
        syncResult.setStatusName(statusName);
        syncResult.setErrorMsg(instanceResult.getErrorMsg());
        if (WorkflowInstanceStatusEnum.SUCCESS.getValue().equals(instanceStatus)) {
            Map<String, String> outputs = this.collectEndOutputs(instanceId);
            syncResult.setOutputs(outputs);
            String text = this.buildText(outputs);
            syncResult.setText(text);
        }
        result.setData(syncResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询最大ID
     * @return 最大id
     */
    @Override
    protected Long queryMaxId() {
        return instanceDao.queryInstanceMaxId();
    }

    /**
     * 判断DAG是否包含人工审核节点
     * @param dagJson DAG定义
     * @return 包含返回true
     */
    private boolean containsHumanReview(String dagJson) {
        Map<String, Object> dag = JsonUtil.toMap(dagJson);
        List<Map<String, Object>> nodes = JsonUtil.getMapList(dag, "nodes");
        if (CollectionUtil.isEmpty(nodes)) {
            return false;
        }
        for (Map<String, Object> node : nodes) {
            String nodeType = MapUtil.getStringVal(node, "type");
            if (WorkflowTemplateTypeEnum.HUMAN_REVIEW.getValue().equals(nodeType)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 构建输入变量，固定全局input键并映射绑定表单第一个文本类字段
     * @param formId 绑定表单id
     * @param inputText 输入文本
     * @return 输入变量集合
     */
    private Map<String, String> buildInputMap(Long formId, String inputText) {
        Map<String, String> valueMap = new HashMap<>();
        valueMap.put("input", inputText);
        if (formId == null) {
            return valueMap;
        }
        FormFieldQuery fieldQuery = new FormFieldQuery();
        fieldQuery.setFormId(formId);
        fieldQuery.setPage(false);
        ResultData<List<FormFieldResult>> fieldResult = formFieldService.queryFormFieldList(fieldQuery);
        if (fieldResult.getCode() != ResultData.OK) {
            return valueMap;
        }
        List<FormFieldResult> fields = fieldResult.getData();
        if (CollectionUtil.isEmpty(fields)) {
            return valueMap;
        }
        for (FormFieldResult field : fields) {
            String type = field.getType();
            boolean textField = FormFieldTypeEnum.INPUT.getValue().equals(type)
                    || FormFieldTypeEnum.TEXTAREA.getValue().equals(type);
            if (textField && StringUtil.isNotBlank(field.getCode())) {
                valueMap.put(field.getCode(), inputText);
                break;
            }
        }
        return valueMap;
    }

    /**
     * 收集结束节点输出并剥掉节点id前缀
     * @param instanceId 实例id
     * @return 干净键值输出
     */
    private Map<String, String> collectEndOutputs(Long instanceId) {
        WfInstanceNodeQuery nodeQuery = new WfInstanceNodeQuery();
        nodeQuery.setInstanceId(instanceId);
        nodeQuery.setNodeType(WorkflowTemplateTypeEnum.END_EVENT.getValue());
        nodeQuery.setPage(false);
        List<WfInstanceNodeResult> rows = instanceNodeDao.queryInstanceNodeList(nodeQuery);
        Map<String, String> outputs = new LinkedHashMap<>();
        if (CollectionUtil.isEmpty(rows)) {
            return outputs;
        }
        for (WfInstanceNodeResult row : rows) {
            if (!WorkflowNodeStatusEnum.SUCCESS.getValue().equals(row.getStatus())) {
                continue;
            }
            Map<String, String> rawOutput = JsonUtil.parseMap(row.getOutputJson());
            if (rawOutput == null) {
                continue;
            }
            String endNodeId = row.getNodeId();
            outputs.clear();
            for (Map.Entry<String, String> entry : rawOutput.entrySet()) {
                String key = entry.getKey();
                if (endNodeId != null && key.startsWith(endNodeId)) {
                    key = key.substring(endNodeId.length());
                }
                outputs.put(key, entry.getValue());
            }
        }
        return outputs;
    }

    /**
     * 构建输出文本，单输出取值，透传多键提取文本类键，声明多键按键值行拼接，多键按键名排序保证顺序稳定
     * @param outputs 结束节点输出
     * @return 输出文本
     */
    private String buildText(Map<String, String> outputs) {
        if (outputs == null || outputs.isEmpty()) {
            return "";
        }
        if (outputs.size() == 1) {
            return outputs.values().iterator().next();
        }
        Map<String, String> sortedOutputs = new TreeMap<>(outputs);
        List<String> textParts = new ArrayList<>();
        for (Map.Entry<String, String> entry : sortedOutputs.entrySet()) {
            String key = entry.getKey();
            boolean textKey = key.endsWith("text") || key.endsWith("result") || key.endsWith("content");
            if (textKey) {
                textParts.add(entry.getValue());
            }
        }
        if (!textParts.isEmpty()) {
            return String.join("\n\n", textParts);
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : sortedOutputs.entrySet()) {
            if (sb.length() > 0) {
                sb.append("\n");
            }
            sb.append(entry.getKey()).append(": ").append(entry.getValue());
        }
        return sb.toString();
    }

    /**
     * 标记实例失败
     * @param instanceId 实例id
     * @param errorMsg 失败原因
     */
    private void markFailed(Long instanceId, String errorMsg) {
        try {
            WfInstance failed = new WfInstance();
            failed.setId(instanceId);
            failed.setStatus(WorkflowInstanceStatusEnum.FAILED.getValue());
            failed.setErrorMsg(errorMsg);
            long currentTime = System.currentTimeMillis();
            Timestamp finishedDt = new Timestamp(currentTime);
            failed.setFinishedDt(finishedDt);
            instanceDao.updateDBById(failed);
        } catch (RuntimeException e) {
            logger.error("wf sync markFailed error, instanceId={}", instanceId, e);
        }
    }
}