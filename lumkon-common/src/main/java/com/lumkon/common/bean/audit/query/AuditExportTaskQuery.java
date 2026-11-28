package com.lumkon.common.bean.audit.query;

import com.lumkon.common.bean.base.BaseQuery;
import lombok.Data;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计导出任务查询
 */
@Data
public class AuditExportTaskQuery extends BaseQuery {

    /**
     * 申请人id
     */
    private Long applicantId;

    /**
     * 审计分类：AUTH认证，OPERATE操作
     */
    private String category;

    /**
     * 状态：PENDING待执行，RUNNING执行中，SUCCESS成功，FAILED失败，EXPIRED已过期
     */
    private String status;
}