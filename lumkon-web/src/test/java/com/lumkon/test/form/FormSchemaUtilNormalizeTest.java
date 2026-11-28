package com.lumkon.test.form;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.form.entity.FormObjValue;
import com.lumkon.form.util.FormSchemaUtil;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-27 14:00:00
 * 表单值规范化豁免矩阵测试
 */
public class FormSchemaUtilNormalizeTest {
    private static final String FORM_JSON = "{\"formConfig\":{},\"widgetList\":["
            + "{\"type\":\"input\",\"config\":{\"code\":\"question\",\"label\":\"问题\",\"required\":true}},"
            + "{\"type\":\"select-user\",\"config\":{\"code\":\"approver\",\"label\":\"审批人\",\"required\":true}},"
            + "{\"type\":\"upload-attachment\",\"config\":{\"code\":\"attachment\",\"label\":\"附件\",\"required\":true}}]}";

    /**
     * 场景：豁免开启时必填复杂控件空值直接放行，仅保留已提交的简单字段；预期：返回成功且规范化值只含question
     */
    @Test
    void shouldSkipComplexRequiredWhenAgentMode() {
        List<FormObjValue> values = new ArrayList<>();
        values.add(this.buildValue("question", "报销方案说明"));
        ResultData<List<FormObjValue>> result = FormSchemaUtil.normalizeValues(FORM_JSON, values, true);
        int resultCode = result.getCode();
        assertEquals(ResultData.OK, resultCode);
        List<FormObjValue> normalized = result.getData();
        int normalizedCount = normalized.size();
        assertEquals(1, normalizedCount);
        String firstCode = normalized.get(0).getCode();
        assertEquals("question", firstCode);
    }

    /**
     * 场景：豁免关闭时必填复杂控件空值仍拦截；预期：返回失败且提示审批人不能为空
     */
    @Test
    void shouldRejectComplexRequiredWhenNotAgentMode() {
        List<FormObjValue> values = new ArrayList<>();
        values.add(this.buildValue("question", "报销方案说明"));
        ResultData<List<FormObjValue>> result = FormSchemaUtil.normalizeValues(FORM_JSON, values, false);
        int resultCode = result.getCode();
        assertFalse(ResultData.OK == resultCode);
        String message = result.getMessage();
        boolean containsApproverError = message.contains("审批人不能为空");
        assertTrue(containsApproverError);
    }

    /**
     * 场景：豁免开启但必填简单字段缺失；预期：简单字段必填校验不受豁免影响仍拦截
     */
    @Test
    void shouldStillRejectSimpleRequiredMissingInAgentMode() {
        List<FormObjValue> values = new ArrayList<>();
        values.add(this.buildValue("approver", "12"));
        ResultData<List<FormObjValue>> result = FormSchemaUtil.normalizeValues(FORM_JSON, values, true);
        int resultCode = result.getCode();
        assertFalse(ResultData.OK == resultCode);
        String message = result.getMessage();
        boolean containsQuestionError = message.contains("问题不能为空");
        assertTrue(containsQuestionError);
    }

    /**
     * 场景：豁免开启时提交Schema外字段编码；预期：未知字段仍整单报错不静默丢弃
     */
    @Test
    void shouldRejectUnknownCodeEvenInAgentMode() {
        List<FormObjValue> values = new ArrayList<>();
        values.add(this.buildValue("question", "说明"));
        values.add(this.buildValue("ghost", "1"));
        ResultData<List<FormObjValue>> result = FormSchemaUtil.normalizeValues(FORM_JSON, values, true);
        int resultCode = result.getCode();
        assertFalse(ResultData.OK == resultCode);
        String message = result.getMessage();
        boolean containsGhostError = message.contains("表单字段ghost不存在");
        assertTrue(containsGhostError);
    }

    /**
     * 场景：豁免开启但复杂控件提交了非法ID值；预期：值格式校验不受豁免影响仍拦截
     */
    @Test
    void shouldRejectInvalidReferenceValueEvenInAgentMode() {
        List<FormObjValue> values = new ArrayList<>();
        values.add(this.buildValue("question", "说明"));
        values.add(this.buildValue("approver", "abc"));
        ResultData<List<FormObjValue>> result = FormSchemaUtil.normalizeValues(FORM_JSON, values, true);
        int resultCode = result.getCode();
        assertFalse(ResultData.OK == resultCode);
        String message = result.getMessage();
        boolean containsInvalidIdError = message.contains("审批人包含无效ID");
        assertTrue(containsInvalidIdError);
    }

    /**
     * 场景：两参重载与三参豁免关闭行为一致；预期：同样报必填复杂控件为空
     */
    @Test
    void shouldDelegateTwoArgVersionToNoSkip() {
        List<FormObjValue> values = new ArrayList<>();
        values.add(this.buildValue("question", "说明"));
        ResultData<List<FormObjValue>> result = FormSchemaUtil.normalizeValues(FORM_JSON, values);
        int resultCode = result.getCode();
        assertFalse(ResultData.OK == resultCode);
        String message = result.getMessage();
        boolean containsApproverError = message.contains("审批人不能为空");
        assertTrue(containsApproverError);
    }

    /**
     * 构造提交值
     * @param code 字段编码
     * @param value 字段值
     * @return 表单对象值
     */
    private FormObjValue buildValue(String code, String value) {
        FormObjValue formObjValue = new FormObjValue();
        formObjValue.setCode(code);
        formObjValue.setValue(value);
        return formObjValue;
    }
}
