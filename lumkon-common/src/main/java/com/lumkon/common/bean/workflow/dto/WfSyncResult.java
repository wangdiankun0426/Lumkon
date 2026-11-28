package com.lumkon.common.bean.workflow.dto;

import lombok.Data;

import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-21 14:00:00
 * 工作流同步执行结果
 */
@Data
public class WfSyncResult {

    /**
     * 运行实例id
     */
    private Long instanceId;

    /**
     * 工作流模板名称
     */
    private String templateName;

    /**
     * 实例状态
     */
    private Integer status;

    /**
     * 实例状态名称
     */
    private String statusName;

    /**
     * 错误信息
     */
    private String errorMsg;

    /**
     * 结束节点输出文本
     */
    private String text;

    /**
     * 结束节点输出键值
     */
    private Map<String, String> outputs;
}