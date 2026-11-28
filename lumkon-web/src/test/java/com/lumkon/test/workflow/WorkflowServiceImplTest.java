package com.lumkon.test.workflow;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.workflow.entity.WfTemplate;
import com.lumkon.common.bean.workflow.query.WfTemplateQuery;
import com.lumkon.common.bean.workflow.result.WfTemplateResult;
import com.lumkon.common.bean.workflow.vo.WfTemplateVO;
import com.lumkon.common.enums.AccountTypeEnum;
import com.lumkon.dao.form.FormDao;
import com.lumkon.dao.workflow.WfTemplateDao;
import com.lumkon.workflow.service.impl.WorkflowServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.doReturn;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-24 12:00:00
 * 工作流基础配置无表单更新测试
 */
public class WorkflowServiceImplTest {

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 验证修改工作流时允许清空输入表单绑定，不查询表单且将null写入模板更新
     */
    @Test
    void shouldAllowUpdateWithoutForm() {
        WorkflowServiceImpl service = new WorkflowServiceImpl();
        WfTemplateDao templateDao = mock(WfTemplateDao.class);
        FormDao formDao = mock(FormDao.class);
        ReflectionTestUtils.setField(service, "templateDao", templateDao);
        ReflectionTestUtils.setField(service, "formDao", formDao);
        SessionHolder.setCurrentTenantId(103L);
        Integer accountType = AccountTypeEnum.COMMON.getValue();
        SessionHolder.setAccountType(accountType);
        WfTemplateResult existing = new WfTemplateResult();
        existing.setId(9L);
        WfTemplateDao stubbedDao = doReturn(existing).when(templateDao);
        WfTemplateQuery templateQuery = any(WfTemplateQuery.class);
        stubbedDao.queryTemplate(templateQuery);
        WfTemplateDao updateStubbedDao = doReturn(1).when(templateDao);
        WfTemplate template = any(WfTemplate.class);
        updateStubbedDao.updateDBById(template);
        WfTemplateVO templateVO = new WfTemplateVO();
        templateVO.setId(9L);
        templateVO.setName("无表单工作流");
        ResultData<Void> result = service.updateWorkflow(templateVO);
        int resultCode = result.getCode();
        assertEquals(ResultData.OK, resultCode);
        ArgumentCaptor<WfTemplate> templateCaptor = ArgumentCaptor.forClass(WfTemplate.class);
        WfTemplateDao verifiedTemplateDao = verify(templateDao);
        WfTemplate templateArg = templateCaptor.capture();
        verifiedTemplateDao.updateDBById(templateArg);
        WfTemplate updatedTemplate = templateCaptor.getValue();
        Long formId = updatedTemplate.getFormId();
        assertNull(formId);
        verifyNoInteractions(formDao);
    }
}
