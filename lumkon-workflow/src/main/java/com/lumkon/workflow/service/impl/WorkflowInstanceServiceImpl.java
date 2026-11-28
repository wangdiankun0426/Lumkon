package com.lumkon.workflow.service.impl;

import com.lumkon.common.bean.base.BaseContext;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.home.result.DashboardHotResult;
import com.lumkon.common.bean.workflow.entity.WfInstance;
import com.lumkon.common.bean.workflow.entity.WfInstanceNode;
import com.lumkon.common.bean.workflow.query.WfInstanceNodeQuery;
import com.lumkon.common.bean.workflow.query.WfInstanceQuery;
import com.lumkon.common.bean.workflow.query.WfTemplateQuery;
import com.lumkon.common.bean.workflow.query.WfTemplateVersionQuery;
import com.lumkon.common.bean.workflow.result.WfInstanceNodeResult;
import com.lumkon.common.bean.workflow.result.WfInstanceResult;
import com.lumkon.common.bean.workflow.result.WfInstanceReviewResult;
import com.lumkon.common.bean.workflow.result.WfTemplateResult;
import com.lumkon.common.bean.workflow.result.WfTemplateVersionResult;
import com.lumkon.common.bean.workflow.vo.WfReviewVO;
import com.lumkon.common.bean.workflow.vo.WfRunVO;
import com.lumkon.common.bean.form.dto.FormFieldDefinition;
import com.lumkon.common.bean.form.entity.FormObjValue;
import com.lumkon.common.bean.form.query.FormObjQuery;
import com.lumkon.common.bean.form.query.FormObjValueQuery;
import com.lumkon.common.bean.form.query.FormQuery;
import com.lumkon.common.bean.form.result.FormObjResult;
import com.lumkon.common.bean.form.result.FormObjValueResult;
import com.lumkon.common.bean.form.result.FormResult;
import com.lumkon.common.bean.form.vo.FormObjValueVO;
import com.lumkon.config.aspectj.annotation.DataScope;
import com.lumkon.config.aspectj.annotation.LogPrint;
import com.lumkon.dao.form.FormObjDao;
import com.lumkon.dao.form.FormObjValueDao;
import com.lumkon.dao.workflow.WfInstanceDao;
import com.lumkon.dao.workflow.WfInstanceNodeDao;
import com.lumkon.dao.workflow.WfTemplateDao;
import com.lumkon.dao.workflow.WfTemplateVersionDao;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.FormFieldTypeEnum;
import com.lumkon.common.enums.ObjectTypeEnum;
import com.lumkon.common.enums.StatusEnum;
import com.lumkon.common.enums.WorkflowInstanceStatusEnum;
import com.lumkon.common.enums.WorkflowNodeStatusEnum;
import com.lumkon.common.enums.WorkflowTemplateTypeEnum;
import com.lumkon.common.enums.WorkflowTriggerTypeEnum;
import com.lumkon.form.service.IFormObjValueService;
import com.lumkon.form.service.IFormService;
import com.lumkon.form.util.FormSchemaUtil;
import com.lumkon.manage.BaseService;
import com.lumkon.common.utils.BeanUtil;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.JsonUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.workflow.engine.DagExecutor;
import com.lumkon.workflow.service.IWorkflowInstanceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-08-11 15:00:00
 * workFlow实例Service实现
 */
@Service
@LogPrint
public class WorkflowInstanceServiceImpl extends BaseService<WfInstanceQuery, WfInstanceResult> implements IWorkflowInstanceService {
    private static final Logger logger = LoggerFactory.getLogger(WorkflowInstanceServiceImpl.class);
    @Autowired
    private WfInstanceDao instanceDao;
    @Autowired
    private WfInstanceNodeDao instanceNodeDao;
    @Autowired
    private WfTemplateDao templateDao;
    @Autowired
    private WfTemplateVersionDao templateVersionDao;
    @Autowired
    private DagExecutor dagExecutor;
    @Autowired
    private IFormObjValueService formObjValueService;
    @Autowired
    private IFormService formService;
    @Autowired
    private FormObjDao formObjDao;
    @Autowired
    private FormObjValueDao formObjValueDao;

    /**
     * 分页查询运行实例
     *
     * @param query 查询参数
     * @return 分页结果
     */
    @Override
    // join了wf_template，别名固定ri防止created_by/dept_id列名歧义
    @DataScope(tableAlias = "ri")
    public ResultData<PageResult<WfInstanceResult>> pageInstanceHistory(WfInstanceQuery query) {
        ResultData<PageResult<WfInstanceResult>> result = new ResultData<>();
        if (query == null) {
            query = new WfInstanceQuery();
        }
        PageResult<WfInstanceResult> list = super.pageList(query);
        result.setData(list);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询运行实例详情
     *
     * @param query 查询参数
     * @return 实例详情
     */
    @Override
    public ResultData<WfInstanceResult> queryInstanceDetail(WfInstanceQuery query) {
        ResultData<WfInstanceResult> result = new ResultData<>();
        if (query == null || query.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        super.scopeTenant(query);
        WfInstanceResult instanceResult = instanceDao.queryInstance(query);
        if (instanceResult == null) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_RUN_NOT_FOUND);
            return result;
        }
        instanceResult.setStatusName(WorkflowInstanceStatusEnum.indexOf(instanceResult.getStatus()).getDesc());
        super.supplyCreatedByName(instanceResult);
        result.setData(instanceResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询实例节点执行记录
     *
     * @param query 查询参数
     * @return 节点执行记录列表
     */
    @Override
    public ResultData<List<WfInstanceNodeResult>> queryInstanceNodes(WfInstanceNodeQuery query) {
        ResultData<List<WfInstanceNodeResult>> result = new ResultData<>();
        if (query == null || query.getInstanceId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        WfInstanceQuery instanceQuery = new WfInstanceQuery();
        instanceQuery.setId(query.getInstanceId());
        super.scopeTenant(instanceQuery);
        WfInstanceResult instanceResult = instanceDao.queryInstance(instanceQuery);
        if (instanceResult == null) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_RUN_NOT_FOUND);
            return result;
        }
        query.setPage(false);
        List<WfInstanceNodeResult> nodes = instanceNodeDao.queryInstanceNodeList(query);
        if (CollectionUtil.isNotEmpty(nodes)) {
            nodes.forEach(node -> {
                String nodeStatusName = WorkflowNodeStatusEnum.indexOf(node.getStatus()).getDesc();
                boolean reviewWaiting = WorkflowTemplateTypeEnum.HUMAN_REVIEW.getValue().equals(node.getNodeType())
                        && WorkflowNodeStatusEnum.WAITING.getValue().equals(node.getStatus());
                if (reviewWaiting) {
                    nodeStatusName = "待审核";
                }
                node.setStatusName(nodeStatusName);
            });
        }
        result.setData(nodes);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 运行工作流，REST 入口专用，强制按表单触发，忽略外部传入的触发类型
     *
     * @param runVO 运行入参
     * @return 运行实例
     */
    @Override
    public ResultData<WfInstance> runWorkflow(WfRunVO runVO) {
        if (runVO != null) {
            runVO.setTriggerType(null);
        }
        ResultData<WfInstance> result = this.doRunWorkflow(runVO);
        return result;
    }

    /**
     * 运行工作流并指定可信触发类型，仅供智能体等服务端内部链路调用
     *
     * @param runVO 运行入参
     * @param trustedTriggerType 可信触发类型
     * @return 运行实例
     */
    @Override
    public ResultData<WfInstance> runWorkflow(WfRunVO runVO, Integer trustedTriggerType) {
        if (runVO != null) {
            runVO.setTriggerType(trustedTriggerType);
        }
        ResultData<WfInstance> result = this.doRunWorkflow(runVO);
        return result;
    }

    /**
     * 运行工作流核心逻辑，触发类型以 runVO 已收口的值为准
     *
     * @param runVO 运行入参
     * @return 运行实例
     */
    private ResultData<WfInstance> doRunWorkflow(WfRunVO runVO) {
        ResultData<WfInstance> result = new ResultData<>();
        if (runVO == null || runVO.getTemplateId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Long templateId = runVO.getTemplateId();
        List<Long> callChain = runVO.getCallChain();
        if (callChain == null) {
            callChain = new ArrayList<>();
        }
        if (callChain.contains(templateId)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            result.setMessage("检测到工作流循环调用");
            return result;
        }
        if (callChain.size() >= 8) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            result.setMessage("工作流嵌套层级超过限制");
            return result;
        }
        List<Long> nextCallChain = new ArrayList<>(callChain);
        nextCallChain.add(templateId);
        String requestKey = runVO.getRequestKey();
        if (StringUtil.isNotBlank(requestKey)) {
            WfInstance existing = this.queryExistingRun(templateId, requestKey);
            if (existing != null) {
                result.setData(existing);
                result.setCode(ResultData.OK);
                return result;
            }
        }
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
        if (versionResult == null) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_VERSION_NOT_FOUND);
            return result;
        }
        if (StringUtil.isBlank(versionResult.getDagJson())) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_DAG_INVALID);
            return result;
        }
        Long formId = template.getFormId();
        Long requestFormId = runVO.getFormId();
        if (requestFormId != null && !Objects.equals(formId, requestFormId)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            result.setMessage("工作流与输入表单绑定关系不一致");
            return result;
        }
        List<FormObjValue> originalValues = runVO.getValues();
        if (formId == null && CollectionUtil.isNotEmpty(originalValues)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            result.setMessage("无表单工作流不接受结构化字段值");
            return result;
        }
        String inputText = runVO.getInputText();
        if (formId == null && StringUtil.isBlank(inputText)) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            result.setMessage("工作流输入文本不能为空");
            return result;
        }
        Long formRevId = null;
        if (formId != null) {
            FormQuery formQuery = new FormQuery();
            formQuery.setId(formId);
            ResultData<FormResult> formDetailResult = formService.queryFormDetail(formQuery);
            if (formDetailResult.getCode() != ResultData.OK) {
                int errorCode = formDetailResult.getCode();
                String errorMessage = formDetailResult.getMessage();
                result.setCode(errorCode);
                result.setMessage(errorMessage);
                return result;
            }
            FormResult formResult = formDetailResult.getData();
            formRevId = formResult.getRevId();
            if (formRevId == null) {
                result.setErrorCode(ErrorCodeEnum.FORM_VERSION_NOT_EXIST);
                return result;
            }
            Long requestFormRevId = runVO.getFormRevId();
            if (requestFormRevId != null && !Objects.equals(requestFormRevId, formRevId)) {
                result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
                result.setMessage("输入表单版本已更新，请刷新后重试");
                return result;
            }
        }
        // 智能体触发时需求文本灌入第一个文本字段并豁免复杂控件必填，复杂控件不进工具参数无人可填
        Integer effectiveTriggerType = runVO.getTriggerType();
        if (effectiveTriggerType == null) {
            effectiveTriggerType = WorkflowTriggerTypeEnum.FORM.getValue();
        }
        boolean agentTrigger = WorkflowTriggerTypeEnum.AGENT.getValue().equals(effectiveTriggerType);
        if (agentTrigger && formId != null) {
            originalValues = this.injectAgentInputText(inputText, formId, formRevId, originalValues);
        }
        Long instanceId = super.genObjectId(ObjectTypeEnum.WORKFLOW_INSTANCE);
        Map<String, String> valueMap = new HashMap<>();
        Map<String, String> showValueMap = new HashMap<>();
        Map<String, String> valueTypeMap = new HashMap<>();
        boolean formSaved = false;
        if (formId != null) {
            FormObjValueVO formObjValueVO = new FormObjValueVO();
            formObjValueVO.setObjId(instanceId);
            formObjValueVO.setFormId(formId);
            formObjValueVO.setFormRevId(formRevId);
            formObjValueVO.setValues(originalValues);
            ResultData<Void> saveFormData = formObjValueService.saveFormObjValues(formObjValueVO, agentTrigger);
            if (saveFormData.getCode() != ResultData.OK) {
                result.setCode(saveFormData.getCode());
                result.setMessage(saveFormData.getMessage());
                return result;
            }
            formSaved = true;
            List<FormObjValue> values = formObjValueVO.getValues();
            for (FormObjValue value : values) {
                String code = value.getCode();
                String fieldValue = value.getValue();
                String showValue = value.getShowValue();
                String fieldType = value.getType();
                valueMap.put(code, fieldValue);
                showValueMap.put(code, showValue);
                valueTypeMap.put(code, fieldType);
            }
        }
        if (StringUtil.isNotBlank(inputText) && !valueMap.containsKey("input")) {
            valueMap.put("input", inputText);
        }
        WfInstance instance = new WfInstance();
        instance.setId(instanceId);
        instance.setTemplateId(templateId);
        instance.setRevId(template.getRevId());
        instance.setRevNum(template.getRevNum());
        instance.setStatus(WorkflowInstanceStatusEnum.RUNNING.getValue());
        instance.setTriggerType(effectiveTriggerType);
        Long triggerId = runVO.getTriggerId();
        instance.setTriggerId(triggerId);
        instance.setRequestKey(requestKey);
        String callChainText = JsonUtil.toString(nextCallChain);
        instance.setCallChain(callChainText);
        instance.setInputText(inputText);
        int count;
        try {
            count = instanceDao.insertDB(instance);
        } catch (RuntimeException e) {
            if (formSaved) {
                this.compensateRunWorkflowForm(instanceId);
            }
            if (StringUtil.isNotBlank(requestKey)) {
                WfInstance existing = this.queryExistingRun(templateId, requestKey);
                if (existing != null) {
                    result.setData(existing);
                    result.setCode(ResultData.OK);
                    return result;
                }
            }
            throw e;
        }
        if (count < 1) {
            if (formSaved) {
                this.compensateRunWorkflowForm(instanceId);
            }
            logger.error("runWorkflow error, insert instance fail, instanceId={}", instanceId);
            result.setErrorCode(ErrorCodeEnum.INSERT_DATA_FAIL);
            return result;
        }
        BaseContext context = new BaseContext();
        context.putVal(WfInstance.class, instance);
        context.put("valueMap", valueMap);
        context.put("showValueMap", showValueMap);
        context.put("valueTypeMap", valueTypeMap);
        context.put("callChain", nextCallChain);
        String templateName = template.getName();
        context.put("templateName", templateName);
        String dagJson = versionResult.getDagJson();
        try {
            dagExecutor.executeAsync(context, dagJson);
        } catch (RuntimeException e) {
            this.markWorkflowFailed(instanceId, "工作流提交执行失败");
            logger.error("runWorkflow submit error, instanceId={}", instanceId, e);
            result.setErrorCode(ErrorCodeEnum.SYSTEM_ERROR);
            return result;
        }
        result.setData(instance);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询我常用的工作流
     *
     * @param limit 条数
     * @return 热门工作流列表
     */
    @Override
    public List<DashboardHotResult> queryMyHotWorkflows(int limit) {
        if (limit <= 0) {
            return List.of();
        }
        Long userId = SessionHolder.getCurrentUserId();
        Long tenantId = SessionHolder.getCurrentTenantId();
        return instanceDao.queryMyHotWorkflows(userId, tenantId, limit);
    }

    /**
     * 提交人工审核，通过恢复执行，驳回终止实例
     *
     * @param reviewVO 审核入参
     * @return 审核结果
     */
    @Override
    public ResultData<Void> reviewInstance(WfReviewVO reviewVO) {
        ResultData<Void> result = new ResultData<>();
        if (reviewVO == null || reviewVO.getInstanceId() == null || reviewVO.getNodeRunId() == null || reviewVO.getApproved() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        String comment = reviewVO.getComment();
        if (comment != null && comment.length() > 1000) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Long instanceId = reviewVO.getInstanceId();
        WfInstanceQuery instanceQuery = new WfInstanceQuery();
        instanceQuery.setId(instanceId);
        WfInstanceResult instance = instanceDao.queryInstance(instanceQuery);
        if (instance == null) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_RUN_NOT_FOUND);
            return result;
        }
        Long tenantId = SessionHolder.getCurrentTenantId();
        boolean sameTenant = tenantId != null && tenantId.equals(instance.getTenantId());
        if (!SessionHolder.isSysAdmin() && !sameTenant) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        if (!WorkflowInstanceStatusEnum.PAUSED.getValue().equals(instance.getStatus())) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_REVIEW_INVALID);
            return result;
        }
        WfInstanceNodeQuery nodeQuery = new WfInstanceNodeQuery();
        nodeQuery.setInstanceId(instanceId);
        nodeQuery.setPage(false);
        List<WfInstanceNodeResult> nodeRows = instanceNodeDao.queryInstanceNodeList(nodeQuery);
        WfInstanceNodeResult reviewRow = this.locateWaitingReviewNode(nodeRows);
        if (reviewRow == null) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_REVIEW_INVALID);
            return result;
        }
        Long nodeRunId = reviewVO.getNodeRunId();
        Long currentNodeRunId = reviewRow.getId();
        if (!Objects.equals(nodeRunId, currentNodeRunId)) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_REVIEW_INVALID);
            return result;
        }
        Map<String, String> reviewInfo = JsonUtil.parseMap(reviewRow.getOutputJson());
        if (reviewInfo == null) {
            reviewInfo = new HashMap<>();
        }
        String reviewerIds = reviewInfo.get("reviewerIds");
        Long currentUserId = SessionHolder.getCurrentUserId();
        boolean isReviewer = this.checkReviewer(reviewerIds, currentUserId);
        if (!isReviewer) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        BaseContext resumeContext = null;
        if (reviewVO.getApproved()) {
            ResultData<BaseContext> prepareResult = this.prepareResumeDag(instance);
            if (prepareResult.getCode() != ResultData.OK) {
                int errorCode = prepareResult.getCode();
                String errorMessage = prepareResult.getMessage();
                result.setCode(errorCode);
                result.setMessage(errorMessage);
                return result;
            }
            resumeContext = prepareResult.getData();
        }
        Integer toStatus = WorkflowInstanceStatusEnum.RUNNING.getValue();
        if (!reviewVO.getApproved()) {
            toStatus = WorkflowInstanceStatusEnum.REJECTED.getValue();
        }
        // 实例状态与指定待审行必须在同一原子条件中有效，防止并发及跨节点重复审核
        Integer pausedStatus = WorkflowInstanceStatusEnum.PAUSED.getValue();
        Integer waitingStatus = WorkflowNodeStatusEnum.WAITING.getValue();
        int locked = instanceDao.updateInstanceStatusCas(instanceId, nodeRunId, pausedStatus, toStatus, waitingStatus, currentUserId);
        if (locked < 1) {
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_REVIEW_INVALID);
            return result;
        }
        // 审核行改写为成功记录，结论按节点前缀键写入输出供后继节点引用
        String approvedText = String.valueOf(reviewVO.getApproved());
        String commentText = comment == null ? "" : comment;
        Map<String, String> finalOutput = new HashMap<>(reviewInfo);
        String nodeKey = reviewRow.getNodeId();
        finalOutput.put(nodeKey + "approved", approvedText);
        finalOutput.put(nodeKey + "comment", commentText);
        finalOutput.put("approved", approvedText);
        finalOutput.put("comment", commentText);
        String finalJson = JsonUtil.toString(finalOutput);
        WfInstanceNode nodeUpdate = new WfInstanceNode();
        nodeUpdate.setId(currentNodeRunId);
        nodeUpdate.setStatus(WorkflowNodeStatusEnum.SUCCESS.getValue());
        nodeUpdate.setOutputJson(finalJson);
        int nodeCount;
        try {
            nodeCount = instanceNodeDao.updateDBById(nodeUpdate);
        } catch (RuntimeException e) {
            this.markWorkflowFailed(instanceId, "人工审核记录更新异常");
            throw e;
        }
        if (nodeCount < 1) {
            this.markWorkflowFailed(instanceId, "人工审核记录更新失败");
            result.setErrorCode(ErrorCodeEnum.UPDATE_DATA_FAIL);
            return result;
        }
        if (!reviewVO.getApproved()) {
            WfInstance meta = new WfInstance();
            meta.setId(instanceId);
            meta.setErrorMsg("人工审核驳回");
            long currentTime = System.currentTimeMillis();
            Timestamp finishedDt = new Timestamp(currentTime);
            meta.setFinishedDt(finishedDt);
            int metaCount;
            try {
                metaCount = instanceDao.updateDBById(meta);
            } catch (RuntimeException e) {
                this.markWorkflowFailed(instanceId, "人工审核驳回状态更新异常");
                throw e;
            }
            if (metaCount < 1) {
                this.markWorkflowFailed(instanceId, "人工审核驳回状态更新失败");
                result.setErrorCode(ErrorCodeEnum.UPDATE_DATA_FAIL);
                return result;
            }
            result.setCode(ResultData.OK);
            return result;
        }
        if (resumeContext == null) {
            this.markWorkflowFailed(instanceId, "工作流恢复上下文缺失");
            result.setErrorCode(ErrorCodeEnum.SYSTEM_ERROR);
            return result;
        }
        Object dagObject = resumeContext.get("dagJson");
        String dagJson = String.valueOf(dagObject);
        try {
            dagExecutor.resumeAsync(resumeContext, dagJson);
        } catch (RuntimeException e) {
            this.markWorkflowFailed(instanceId, "工作流恢复提交失败");
            logger.error("reviewInstance resume submit error, instanceId={}", instanceId, e);
            result.setErrorCode(ErrorCodeEnum.SYSTEM_ERROR);
            return result;
        }
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 分页查询待我审核的运行实例
     *
     * @param query 查询参数
     * @return 分页结果
     */
    @Override
    public ResultData<PageResult<WfInstanceReviewResult>> pageMyReviewList(WfInstanceQuery query) {
        ResultData<PageResult<WfInstanceReviewResult>> result = new ResultData<>();
        if (query == null) {
            query = new WfInstanceQuery();
        }
        Long tenantId = SessionHolder.getCurrentTenantId();
        Long currentUserId = SessionHolder.getCurrentUserId();
        WfInstanceNodeQuery nodeQuery = new WfInstanceNodeQuery();
        nodeQuery.setNodeType(WorkflowTemplateTypeEnum.HUMAN_REVIEW.getValue());
        nodeQuery.setStatus(WorkflowNodeStatusEnum.WAITING.getValue());
        nodeQuery.setInstanceStatus(WorkflowInstanceStatusEnum.PAUSED.getValue());
        nodeQuery.setTenantId(tenantId);
        List<WfInstanceNodeResult> candidates = instanceNodeDao.queryPendingReviewNodeList(nodeQuery);
        Map<Long, WfInstanceNodeResult> mineMap = new LinkedHashMap<>();
        Map<Long, Map<String, String>> reviewInfoMap = new HashMap<>();
        if (CollectionUtil.isNotEmpty(candidates)) {
            for (WfInstanceNodeResult row : candidates) {
                Map<String, String> reviewInfo = JsonUtil.parseMap(row.getOutputJson());
                if (reviewInfo == null) {
                    reviewInfo = new HashMap<>();
                }
                String reviewerIds = reviewInfo.get("reviewerIds");
                boolean matched = this.checkReviewer(reviewerIds, currentUserId);
                // 候选按id倒序返回，同一实例首条即最新待审行
                if (matched && row.getInstanceId() != null && !mineMap.containsKey(row.getInstanceId())) {
                    mineMap.put(row.getInstanceId(), row);
                    reviewInfoMap.put(row.getInstanceId(), reviewInfo);
                }
            }
        }
        PageResult<WfInstanceReviewResult> pageResult = new PageResult<>();
        List<WfInstanceReviewResult> rows = new ArrayList<>();
        pageResult.setRows(rows);
        if (mineMap.isEmpty()) {
            result.setData(pageResult);
            result.setCode(ResultData.OK);
            return result;
        }
        query.setIds(new ArrayList<>(mineMap.keySet()));
        query.setStatus(WorkflowInstanceStatusEnum.PAUSED.getValue());
        PageResult<WfInstanceResult> page = super.pageList(query);
        if (CollectionUtil.isNotEmpty(page.getRows())) {
            for (WfInstanceResult item : page.getRows()) {
                WfInstanceReviewResult reviewResult = new WfInstanceReviewResult();
                BeanUtil.copyProperties(item, reviewResult);
                reviewResult.setInstanceId(item.getId());
                WfInstanceNodeResult reviewRow = mineMap.get(item.getId());
                if (reviewRow != null) {
                    reviewResult.setNodeId(reviewRow.getNodeId());
                    reviewResult.setNodeRunId(reviewRow.getId());
                    reviewResult.setNodeName(reviewRow.getNodeName());
                    Map<String, String> reviewInfo = reviewInfoMap.get(item.getId());
                    String prompt = reviewInfo.get("prompt");
                    String reviewerIds = reviewInfo.get("reviewerIds");
                    reviewResult.setPrompt(prompt);
                    reviewResult.setReviewerIds(reviewerIds);
                }
                rows.add(reviewResult);
            }
        }
        pageResult.setTotal(page.getTotal());
        result.setData(pageResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 补充列表数据
     *
     * @param list 列表
     */
    @Override
    protected void supplyList(List<WfInstanceResult> list) {
        if (CollectionUtil.isEmpty(list)) { return; }
        super.supplyCreatedByName(list);
        list.forEach(item -> item.setStatusName(WorkflowInstanceStatusEnum.indexOf(item.getStatus()).getDesc()));
    }

    /**
     * 查询数量
     *
     * @param query 查询参数
     * @return 数量
     */
    @Override
    protected int queryCount(WfInstanceQuery query) { return instanceDao.queryInstanceCount(query); }

    /**
     * 查询列表
     *
     * @param query 查询参数
     * @return 列表
     */
    @Override
    protected List<WfInstanceResult> queryList(WfInstanceQuery query) { return instanceDao.queryInstanceList(query); }

    /**
     * 查询最大ID
     *
     * @return 最大ID
     */
    @Override
    protected Long queryMaxId() { return instanceDao.queryInstanceMaxId(); }

    /**
     * 按幂等请求键查询已创建实例
     * @param templateId 工作流模板id
     * @param requestKey 幂等请求键
     * @return 已创建实例
     */
    private WfInstance queryExistingRun(Long templateId, String requestKey) {
        if (templateId == null || StringUtil.isBlank(requestKey)) {
            return null;
        }
        WfInstanceQuery instanceQuery = new WfInstanceQuery();
        instanceQuery.setTemplateId(templateId);
        instanceQuery.setRequestKey(requestKey);
        super.scopeTenant(instanceQuery);
        WfInstanceResult instanceResult = instanceDao.queryInstance(instanceQuery);
        if (instanceResult == null) {
            return null;
        }
        WfInstance instance = new WfInstance();
        BeanUtil.copyProperties(instanceResult, instance);
        return instance;
    }

    /**
     * 智能体触发时将需求文本灌入表单设计顺序第一个文本字段，灌入值随表单值落库供审核恢复重建变量
     * @param inputText 需求文本
     * @param formId 绑定表单id
     * @param formRevId 表单版本id
     * @param originalValues 原始提交值
     * @return 灌入后的提交值
     */
    private List<FormObjValue> injectAgentInputText(String inputText, Long formId, Long formRevId, List<FormObjValue> originalValues) {
        if (StringUtil.isBlank(inputText)) {
            return originalValues;
        }
        FormQuery formQuery = new FormQuery();
        formQuery.setId(formId);
        formQuery.setRevId(formRevId);
        ResultData<String> schemaResult = formService.queryFormJson(formQuery);
        if (schemaResult.getCode() != ResultData.OK) {
            logger.warn("inject agent input failed, formId={}, errMsg={}", formId, schemaResult.getMessage());
            return originalValues;
        }
        String formJson = schemaResult.getData();
        ResultData<List<FormFieldDefinition>> fieldResult = FormSchemaUtil.analyzeFieldDefinitions(formJson);
        if (fieldResult.getCode() != ResultData.OK) {
            logger.warn("inject agent input analyze failed, formId={}, errMsg={}", formId, fieldResult.getMessage());
            return originalValues;
        }
        List<FormFieldDefinition> definitions = fieldResult.getData();
        if (CollectionUtil.isEmpty(definitions)) {
            return originalValues;
        }
        String firstTextCode = null;
        for (FormFieldDefinition definition : definitions) {
            String type = definition.getType();
            boolean textType = FormFieldTypeEnum.INPUT.getValue().equals(type)
                    || FormFieldTypeEnum.TEXTAREA.getValue().equals(type);
            if (textType && StringUtil.isNotBlank(definition.getCode())) {
                firstTextCode = definition.getCode();
                break;
            }
        }
        if (firstTextCode == null) {
            return originalValues;
        }
        List<FormObjValue> injected = new ArrayList<>();
        if (originalValues != null) {
            injected.addAll(originalValues);
        }
        for (FormObjValue value : injected) {
            if (firstTextCode.equals(value.getCode())) {
                return originalValues;
            }
        }
        FormObjValue injectedValue = new FormObjValue();
        injectedValue.setCode(firstTextCode);
        injectedValue.setValue(inputText);
        injected.add(injectedValue);
        logger.info("inject agent input, formId={}, code={}", formId, firstTextCode);
        return injected;
    }

    /**
     * 审核前准备恢复执行上下文，恢复路径不重校验必填，表单值已在运行入口按触发类型豁免并落库
     * @param instance 实例查询结果
     * @return 恢复执行上下文
     */
    private ResultData<BaseContext> prepareResumeDag(WfInstanceResult instance) {
        ResultData<BaseContext> result = new ResultData<>();
        if (instance == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Long instanceId = instance.getId();
        Long templateId = instance.getTemplateId();
        Long revId = instance.getRevId();
        if (instanceId == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        if (templateId == null || revId == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        WfTemplateVersionQuery versionQuery = new WfTemplateVersionQuery();
        versionQuery.setId(revId);
        versionQuery.setTemplateId(templateId);
        WfTemplateVersionResult versionResult = templateVersionDao.queryVersion(versionQuery);
        if (versionResult == null || StringUtil.isBlank(versionResult.getDagJson())) {
            logger.error("prepareResumeDag dag missing, instanceId={}", instanceId);
            result.setErrorCode(ErrorCodeEnum.WORKFLOW_DAG_INVALID);
            return result;
        }
        FormObjQuery formObjQuery = new FormObjQuery();
        formObjQuery.setObjId(instanceId);
        FormObjResult formObj = formObjDao.queryFormObj(formObjQuery);
        List<FormObjValueResult> formValues = new ArrayList<>();
        if (formObj != null) {
            FormObjValueQuery valueQuery = new FormObjValueQuery();
            valueQuery.setObjId(instanceId);
            valueQuery.setPage(false);
            ResultData<List<FormObjValueResult>> valueResult = formObjValueService.queryFormObjValueList(valueQuery);
            if (valueResult.getCode() != ResultData.OK) {
                int errorCode = valueResult.getCode();
                String errorMessage = valueResult.getMessage();
                result.setCode(errorCode);
                result.setMessage(errorMessage);
                return result;
            }
            formValues = valueResult.getData();
        }
        Map<String, String> valueMap = new HashMap<>();
        Map<String, String> showValueMap = new HashMap<>();
        Map<String, String> valueTypeMap = new HashMap<>();
        String inputText = instance.getInputText();
        if (StringUtil.isNotBlank(inputText)) {
            valueMap.put("input", inputText);
        }
        if (formValues != null) {
            for (FormObjValueResult formValue : formValues) {
                String code = formValue.getCode();
                if (StringUtil.isBlank(code)) {
                    continue;
                }
                String fieldValue = formValue.getValue();
                String showValue = formValue.getShowValue();
                String fieldType = formValue.getType();
                if (StringUtil.isNotBlank(fieldValue)) {
                    valueMap.put(code, fieldValue);
                }
                if (StringUtil.isNotBlank(showValue)) {
                    showValueMap.put(code, showValue);
                }
                if (StringUtil.isNotBlank(fieldType)) {
                    valueTypeMap.put(code, fieldType);
                }
            }
        }
        WfInstance instanceEntity = new WfInstance();
        instanceEntity.setId(instanceId);
        instanceEntity.setTemplateId(templateId);
        instanceEntity.setRevId(revId);
        BaseContext context = new BaseContext();
        context.putVal(WfInstance.class, instanceEntity);
        context.put("valueMap", valueMap);
        context.put("showValueMap", showValueMap);
        context.put("valueTypeMap", valueTypeMap);
        String callChainText = instance.getCallChain();
        List<Long> callChain = JsonUtil.toList(callChainText, Long.class);
        if (callChain == null) {
            callChain = new ArrayList<>();
            callChain.add(templateId);
        }
        context.put("callChain", callChain);
        String templateName = instance.getTemplateName();
        context.put("templateName", templateName);
        String dagJson = versionResult.getDagJson();
        context.put("dagJson", dagJson);
        result.setData(context);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 定位节点记录中最新的等待审核人工审核行
     * @param nodeRows 节点记录列表，按id升序
     * @return 待审核行，无则返回null
     */
    private WfInstanceNodeResult locateWaitingReviewNode(List<WfInstanceNodeResult> nodeRows) {
        if (CollectionUtil.isEmpty(nodeRows)) {
            return null;
        }
        WfInstanceNodeResult latest = null;
        for (WfInstanceNodeResult row : nodeRows) {
            boolean reviewWaiting = WorkflowTemplateTypeEnum.HUMAN_REVIEW.getValue().equals(row.getNodeType())
                    && WorkflowNodeStatusEnum.WAITING.getValue().equals(row.getStatus());
            if (reviewWaiting) {
                latest = row;
            }
        }
        return latest;
    }

    /**
     * 判断当前用户是否在审核人列表中，审核人未配置视为不限制
     * @param reviewerIds 逗号分隔审核人ID串
     * @param currentUserId 当前用户ID
     * @return true允许审核
     */
    private boolean checkReviewer(String reviewerIds, Long currentUserId) {
        if (StringUtil.isBlank(reviewerIds)) {
            return true;
        }
        if (currentUserId == null) {
            return false;
        }
        List<String> ids = Arrays.asList(reviewerIds.split(","));
        String userIdText = String.valueOf(currentUserId);
        return ids.contains(userIdText);
    }

    /**
     * 清理实例创建失败前保存的表单对象
     * @param instanceId 实例id
     */
    private void compensateRunWorkflowForm(Long instanceId) {
        if (instanceId == null) {
            return;
        }
        try {
            formObjValueDao.deleteDBByObjId(instanceId);
        } catch (RuntimeException e) {
            logger.error("runWorkflow value compensation error, instanceId={}", instanceId, e);
        }
        try {
            formObjDao.deleteDBByObjId(instanceId);
        } catch (RuntimeException e) {
            logger.error("runWorkflow form compensation error, instanceId={}", instanceId, e);
        }
    }

    /**
     * 标记工作流实例失败
     * @param instanceId 实例id
     * @param errorMsg 失败原因
     */
    private void markWorkflowFailed(Long instanceId, String errorMsg) {
        if (instanceId == null) {
            return;
        }
        try {
            WfInstance failed = new WfInstance();
            failed.setId(instanceId);
            Integer failedStatus = WorkflowInstanceStatusEnum.FAILED.getValue();
            failed.setStatus(failedStatus);
            failed.setErrorMsg(errorMsg);
            long currentTime = System.currentTimeMillis();
            Timestamp finishedDt = new Timestamp(currentTime);
            failed.setFinishedDt(finishedDt);
            int count = instanceDao.updateDBById(failed);
            if (count < 1) {
                logger.error("markWorkflowFailed update fail, instanceId={}", instanceId);
            }
        } catch (RuntimeException e) {
            logger.error("markWorkflowFailed error, instanceId={}", instanceId, e);
        }
    }
}
