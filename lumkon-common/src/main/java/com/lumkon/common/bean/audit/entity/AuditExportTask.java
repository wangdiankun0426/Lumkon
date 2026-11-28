package com.lumkon.common.bean.audit.entity;

import com.lumkon.common.bean.base.BaseEntity;
import lombok.Data;

import java.time.Instant;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计导出任务
 */
@Data
public class AuditExportTask extends BaseEntity {

    /**
     * 导出任务唯一id
     */
    private String exportId;

    /**
     * 申请人id
     */
    private Long applicantId;

    /**
     * 审计分类：AUTH认证，OPERATE操作
     */
    private String category;

    /**
     * 筛选条件JSON
     */
    private String filterJson;

    /**
     * 状态：PENDING待执行，RUNNING执行中，SUCCESS成功，FAILED失败，EXPIRED已过期
     */
    private String status;

    /**
     * 导出行数
     */
    private Integer rowCount;

    /**
     * 导出文件名
     */
    private String fileName;

    /**
     * 导出文件路径
     */
    private String filePath;

    /**
     * 文件字节大小
     */
    private Long fileSize;

    /**
     * 失败原因
     */
    private String errorMessage;

    /**
     * 抢占节点标识
     */
    private String claimOwner;

    /**
     * 抢占有效期截止时间
     */
    private Instant claimUntil;

    /**
     * 重试次数
     */
    private Integer retryCount;

    /**
     * 完成时间
     */
    private Instant finishedDt;

    /**
     * 文件过期时间
     */
    private Instant expireDt;
}