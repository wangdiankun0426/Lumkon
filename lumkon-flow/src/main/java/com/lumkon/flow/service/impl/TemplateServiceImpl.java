package com.lumkon.flow.service.impl;

import com.lumkon.config.aspectj.annotation.DataScope;
import com.lumkon.common.bean.base.BaseException;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.flow.entity.FlowTemplate;
import com.lumkon.common.bean.flow.entity.FlowTemplateVersion;
import com.lumkon.common.bean.flow.query.FlowTemplateQuery;
import com.lumkon.common.bean.flow.query.FlowTemplateVersionQuery;
import com.lumkon.common.bean.flow.result.FlowTemplateResult;
import com.lumkon.common.bean.flow.result.FlowTemplateVersionResult;
import com.lumkon.common.bean.flow.vo.FlowTemplateVO;
import com.lumkon.common.bean.form.query.FormQuery;
import com.lumkon.common.bean.form.query.FormVersionQuery;
import com.lumkon.common.bean.form.result.FormResult;
import com.lumkon.common.bean.form.result.FormVersionResult;
import com.lumkon.dao.flow.FlowTemplateDao;
import com.lumkon.dao.flow.FlowTemplateVersionDao;
import com.lumkon.dao.form.FormDao;
import com.lumkon.dao.form.FormVersionDao;
import com.lumkon.common.enums.DeleteFlagEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.FlowTypeEnum;
import com.lumkon.common.enums.ObjectTypeEnum;
import com.lumkon.common.enums.StatusEnum;
import com.lumkon.flow.service.IFlowTemplateService;
import com.lumkon.manage.BaseService;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.StringUtil;
import com.lumkon.common.utils.TextUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.lumkon.common.utils.BeanUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2025-10-29 21:15:35
 */
@Service
public class TemplateServiceImpl extends BaseService<FlowTemplateQuery, FlowTemplateResult> implements IFlowTemplateService {
    private final static Logger logger = LoggerFactory.getLogger(TemplateServiceImpl.class);
    @Autowired
    private FlowTemplateDao templateDao;
    @Autowired
    private FlowTemplateVersionDao templateVersionDao;
    @Autowired
    private FormDao formDao;
    @Autowired
    private FormVersionDao formVersionDao;

    /**
     * 创建流程模板
     * @param templateVO 流程模板数据
     * @return 创建结果
     */
    @Override
    @Transactional(transactionManager = "primaryTransactionManager", rollbackFor = Exception.class)
    public ResultData<Void> createTemplate(FlowTemplateVO templateVO) {
        ResultData<Void> result = new ResultData<>();
        if (templateVO == null || StringUtil.isBlank(templateVO.getName()) || templateVO.getFormId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        FormQuery formQuery = new FormQuery();
        Long formId = templateVO.getFormId();
        formQuery.setId(formId);
        super.scopeTenant(formQuery);
        FormResult formResult = formDao.queryForm(formQuery);
        if (formResult == null || !this.isActiveForm(formResult)) {
            result.setErrorCode(ErrorCodeEnum.FORM_NOT_EXIST);
            return result;
        }
        Long templateId = super.genObjectId(ObjectTypeEnum.FLOW_TEMPLATE);
        String processId = "process_"+ System.currentTimeMillis();
        FlowTemplateVersion templateVersion = new FlowTemplateVersion();
        templateVersion.setTemplateId(templateId);
        templateVersion.setRevNum("0.1");
        templateVersion.setRevCode(1);
        templateVersion.setProcessId(processId);
        int count = templateVersionDao.insertDB(templateVersion);
        if (count < 1) {
            throw new BaseException(ErrorCodeEnum.INSERT_DATA_FAIL);
        }
        FlowTemplate template = new FlowTemplate();
        BeanUtil.copyProperties(templateVO, template);
        // 非站点管理员强制归属当前租户
        if (!SessionHolder.isSysAdmin()) {
            template.setTenantId(SessionHolder.getCurrentTenantId());
        }
        template.setProcessId(processId);
        template.setStatus(StatusEnum.ABNORMAL.getValue());
        template.setType(templateVO.getType() == null ? FlowTypeEnum.NORMAL.getValue() : templateVO.getType());
        template.setRevNum("0.1");
        template.setRevId(templateVersion.getId());
        template.setId(templateId);
        count = templateDao.insertDB(template);
        if (count < 1) {
            throw new BaseException(ErrorCodeEnum.INSERT_DATA_FAIL);
        }
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 修改流程模板
     * @param templateVO 流程模板数据
     * @return 修改结果
     */
    @Override
    public ResultData<Void> updateTemplate(FlowTemplateVO templateVO) {
        ResultData<Void> result = new ResultData<>();
        if (templateVO == null || templateVO.getId() == null || templateVO.getFormId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        FlowTemplateQuery templateQuery = new FlowTemplateQuery();
        templateQuery.setId(templateVO.getId());
        super.scopeTenant(templateQuery);
        FlowTemplateResult templateResult = templateDao.queryTemplate(templateQuery);
        if (templateResult == null || !this.isActiveTemplate(templateResult)) {
            result.setErrorCode(ErrorCodeEnum.FLOW_TEMPLATE_NOT_EXIST);
            return result;
        }
        FormQuery formQuery = new FormQuery();
        Long formId = templateVO.getFormId();
        formQuery.setId(formId);
        super.scopeTenant(formQuery);
        FormResult formResult = formDao.queryForm(formQuery);
        if (formResult == null || !this.isActiveForm(formResult)) {
            result.setErrorCode(ErrorCodeEnum.FORM_NOT_EXIST);
            return result;
        }
        FlowTemplate template = new FlowTemplate();
        BeanUtil.copyProperties(templateVO, template);
        int count = templateDao.updateDBById(template);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.UPDATE_DATA_FAIL);
            return result;
        }
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 删除流程模板
     * @param templateVO 删除流程模板数据
     * @return 删除结果
     */
    @Override
    public ResultData<Void> deleteTemplate(FlowTemplateVO templateVO) {
        ResultData<Void> result = new ResultData<>();
        if (templateVO == null || templateVO.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        FlowTemplateQuery templateQuery = new FlowTemplateQuery();
        templateQuery.setId(templateVO.getId());
        super.scopeTenant(templateQuery);
        FlowTemplateResult templateResult = templateDao.queryTemplate(templateQuery);
        if (templateResult == null) {
            result.setCode(ResultData.OK);
            return result;
        }
        FlowTemplate template = new FlowTemplate();
        template.setId(templateVO.getId());
        int count = templateDao.deleteDBById(template);
        if (count < 1) {
            result.setErrorCode(ErrorCodeEnum.DELETE_DATA_FAIL);
            return result;
        }
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 分页查询流程模板
     * @param query 查询参数
     * @return 查询结果
     */
    @Override
    @DataScope
    public ResultData<PageResult<FlowTemplateResult>> pageTemplateList(FlowTemplateQuery query) {
        ResultData<PageResult<FlowTemplateResult>> result = new ResultData<>();
        if (query == null) {
            query = new FlowTemplateQuery();
        }
        PageResult<FlowTemplateResult> list = super.pageList(query);
        result.setData(list);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询流程模板详情
     * @param query 查询参数
     * @return 查询结果
     */
    @Override
    public ResultData<FlowTemplateResult> queryTemplateDetail(FlowTemplateQuery query) {
        ResultData<FlowTemplateResult> result = new ResultData<>();
        if (query == null || query.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        super.scopeTenant(query);
        FlowTemplateResult templateResult = templateDao.queryTemplate(query);
        if (templateResult == null || !this.isActiveTemplate(templateResult)) {
            result.setErrorCode(ErrorCodeEnum.FLOW_TEMPLATE_NOT_EXIST);
            return result;
        }
        result.setData(templateResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 显示流程模板详情
     * @param query 显示流程模板详情参数
     * @return 显示结果
     */
    @Override
    public ResultData<FlowTemplateResult> showTemplateDetail(FlowTemplateQuery query) {
        ResultData<FlowTemplateResult> result = new ResultData<>();
        if (query == null || query.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        super.scopeTenant(query);
        FlowTemplateResult templateResult = templateDao.queryTemplate(query);
        if (templateResult == null || !this.isActiveTemplate(templateResult)) {
            result.setErrorCode(ErrorCodeEnum.FLOW_TEMPLATE_NOT_EXIST);
            return result;
        }
        Long formId = templateResult.getFormId();
        FormQuery formQuery = new FormQuery();
        formQuery.setId(formId);
        super.scopeTenant(formQuery);
        FormResult formResult = formDao.queryForm(formQuery);
        if (formResult == null || !this.isActiveForm(formResult)) {
            result.setErrorCode(ErrorCodeEnum.FORM_NOT_EXIST);
            return result;
        }
        FormVersionQuery formVersionQuery = new FormVersionQuery();
        Long formRevId = formResult.getRevId();
        formVersionQuery.setId(formRevId);
        formVersionQuery.setFormId(formId);
        FormVersionResult formVersionResult = formVersionDao.queryFormVersion(formVersionQuery);
        if (formVersionResult == null) {
            result.setErrorCode(ErrorCodeEnum.FORM_VERSION_NOT_EXIST);
            return result;
        }
        templateResult.setFormRevId(formVersionResult.getId());
        String formPath = formVersionResult.getFilePath();
        if (StringUtil.isNotBlank(formPath)) {
            ResultData<String> fromText = TextUtil.getFromText(formPath, false);
            int fromTextCode = fromText.getCode();
            if (fromTextCode != ResultData.OK) {
                result.setCode(fromTextCode);
                String fromTextMessage = fromText.getMessage();
                result.setMessage(fromTextMessage);
                return result;
            }
            String formJson = fromText.getData();
            templateResult.setFormJson(formJson);
        }
        FlowTemplateVersionQuery templateVersionQuery = new FlowTemplateVersionQuery();
        templateVersionQuery.setId(templateResult.getRevId());
        FlowTemplateVersionResult templateVersionResult = templateVersionDao.queryTemplateVersion(templateVersionQuery);
        if (templateVersionResult == null) {
            result.setCode(ResultData.OK);
            return result;
        }
        String bpmPath = templateVersionResult.getBpmPath();
        if (StringUtil.isNotBlank(bpmPath)) {
            ResultData<String> fromText = TextUtil.getFromText(bpmPath, false);
            int fromTextCode = fromText.getCode();
            if (fromTextCode != ResultData.OK) {
                result.setCode(fromTextCode);
                String fromTextMessage = fromText.getMessage();
                result.setMessage(fromTextMessage);
                return result;
            }
            String bpmJson = fromText.getData();
            templateResult.setBpmJson(bpmJson);
        }
        result.setData(templateResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 补充列表数据
     * @param list 列表数据
     */
    @Override
    protected void supplyList(List<FlowTemplateResult> list) {
        if (CollectionUtil.isEmpty(list)) {
            return;
        }
        super.supplyCreatedByName(list);
        super.supplyUpdatedByName(list);
        list.forEach(item -> {
            item.setStatusName(StatusEnum.indexOf(item.getStatus()).getDesc());
            item.setTypeName(FlowTypeEnum.indexOf(item.getType()).getDesc());
        });
    }

    /**
     * 查询数量
     * @param query 查询参数
     * @return  数量
     */
    @Override
    protected int queryCount(FlowTemplateQuery query) {
        return templateDao.queryTemplateCount(query);
    }

    /**
     * 查询列表
     * @param query 查询参数
     * @return 列表
     */
    @Override
    protected List<FlowTemplateResult> queryList(FlowTemplateQuery query) {
        return templateDao.queryTemplateList(query);
    }

    /**
     * 查询最大ID
     * @return 最大ID
     */
    @Override
    protected Long queryMaxId() {
        return templateDao.queryTemplateMaxId();
    }

    /**
     * 判断流程模板是否允许当前使用
     * @param templateResult 模板详情
     * @return true模板存活
     */
    private boolean isActiveTemplate(FlowTemplateResult templateResult) {
        Integer deleteFlag = templateResult.getDeleteFlag();
        Integer normalFlag = DeleteFlagEnum.NORMAL.getValue();
        return normalFlag.equals(deleteFlag);
    }

    /**
     * 判断绑定表单是否允许当前使用
     * @param formResult 表单详情
     * @return true表单存活
     */
    private boolean isActiveForm(FormResult formResult) {
        Integer deleteFlag = formResult.getDeleteFlag();
        Integer normalFlag = DeleteFlagEnum.NORMAL.getValue();
        return normalFlag.equals(deleteFlag);
    }
}
