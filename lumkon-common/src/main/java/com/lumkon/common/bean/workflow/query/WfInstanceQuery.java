package com.lumkon.common.bean.workflow.query;

import com.lumkon.common.bean.base.BaseQuery;
import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-08-11 10:00:00
 * workFlow运行实例查询参数
 */
@Data
public class WfInstanceQuery extends BaseQuery {

    /**
     * 工作流模板ID
     */
    private Long templateId;

    /**
     * 工作流名称，模糊匹配模板名称
     */
    private String name;

    /**
     * 运行状态：1运行中/2成功/3失败/4超时/5已取消/6已暂停/7已驳回
     */
    private Integer status;

    /**
     * 幂等请求键
     */
    private String requestKey;

}
