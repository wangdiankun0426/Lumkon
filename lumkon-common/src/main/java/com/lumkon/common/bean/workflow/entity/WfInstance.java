package com.lumkon.common.bean.workflow.entity;

import com.lumkon.common.bean.base.BaseEntity;
import lombok.Data;

import java.sql.Timestamp;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-08-11 10:00:00
 * workFlow运行实例表实体
 */
@Data
public class WfInstance extends BaseEntity {

    /**
     * 工作流模板ID
     */
    private Long templateId;

    /**
     * 执行版本ID
     */
    private Long revId;

    /**
     * 执行版本号
     */
    private String revNum;

    /**
     * 运行状态：1运行中/2成功/3失败/4超时/5已取消/6已暂停/7已驳回
     */
    private Integer status;

    /**
     * 错误信息
     */
    private String errorMsg;

    /**
     * 结束时间
     */
    private Timestamp finishedDt;

    /**
     * 总耗时（毫秒）
     */
    private Long durationMs;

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
     * 工作流调用链
     */
    private String callChain;

    /**
     * 原始需求文本
     */
    private String inputText;

}
