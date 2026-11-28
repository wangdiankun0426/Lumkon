package com.lumkon.common.bean.workflow.vo;

import com.lumkon.common.bean.base.BaseVO;
import com.lumkon.common.bean.form.entity.FormObjValue;
import lombok.Data;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-08-22 10:00:00
 * 工作流运行入参
 */
@Data
public class WfRunVO extends BaseVO {

    /**
     * 工作流模板ID
     */
    private Long templateId;

    /**
     * 绑定输入表单ID
     */
    private Long formId;

    /**
     * 绑定输入表单版本ID
     */
    private Long formRevId;

    /**
     * 表单值
     */
    private List<FormObjValue> values;

    /**
     * 原始需求文本
     */
    private String inputText;

    /**
     * 触发类型
     */
    private Integer triggerType;

    /**
     * 触发来源id
     */
    private Long triggerId;

    /**
     * 幂等请求键
     */
    private String requestKey;

    /**
     * 父级工作流调用链
     */
    private List<Long> callChain;
}
