package com.lumkon.common.bean.audit.result;

import com.lumkon.common.bean.base.BaseResult;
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
 * 审计导出任务展示结果
 */
@Data
public class AuditExportTaskResult extends BaseResult {

    /**
     * 导出任务唯一id
     */
    private String exportId;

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
     * 文件字节大小
     */
    private Long fileSize;

    /**
     * 失败原因
     */
    private String errorMessage;

    /**
     * 完成时间
     */
    private Instant finishedDt;

    /**
     * 文件过期时间
     */
    private Instant expireDt;
}