package com.lumkon.dao.audit;

import com.lumkon.common.bean.audit.entity.AuditExportTask;
import com.lumkon.common.bean.audit.query.AuditExportTaskQuery;
import com.lumkon.common.bean.audit.result.AuditExportTaskResult;
import com.lumkon.dao.BaseDao;
import org.apache.ibatis.annotations.Param;

import java.time.Instant;
import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计导出任务数据访问
 */
public interface AuditExportTaskDao extends BaseDao<AuditExportTask> {

    /**
     * 查询任务数量
     * @param query 查询条件
     * @return 数量
     */
    int queryTaskCount(AuditExportTaskQuery query);

    /**
     * 查询任务分页
     * @param query 查询条件
     * @return 任务列表
     */
    List<AuditExportTaskResult> queryTaskList(AuditExportTaskQuery query);

    /**
     * 查询导出任务
     * @param exportId 导出标识
     * @param tenantId 租户id
     * @return 导出任务
     */
    AuditExportTask queryByExportId(@Param("exportId") String exportId, @Param("tenantId") Long tenantId);

    /**
     * 查询可抢占任务
     * @param now 当前时间
     * @param limit 查询上限
     * @return 任务列表
     */
    List<AuditExportTask> queryClaimableList(@Param("now") Instant now, @Param("limit") int limit);

    /**
     * 条件抢占任务
     * @param id 主键
     * @param claimOwner 抢占节点
     * @param claimUntil 抢占截止时间
     * @param now 当前时间
     * @return 影响行数
     */
    int claim(@Param("id") Long id, @Param("claimOwner") String claimOwner,
              @Param("claimUntil") Instant claimUntil, @Param("now") Instant now);

    /**
     * 标记任务成功
     * @param id 主键
     * @param claimOwner 抢占节点
     * @param rowCount 行数
     * @param fileName 文件名
     * @param filePath 文件路径
     * @param fileSize 文件大小
     * @param finishedDt 完成时间
     * @param expireDt 过期时间
     * @return 影响行数
     */
    int markSuccess(@Param("id") Long id, @Param("claimOwner") String claimOwner,
                    @Param("rowCount") int rowCount, @Param("fileName") String fileName,
                    @Param("filePath") String filePath, @Param("fileSize") long fileSize,
                    @Param("finishedDt") Instant finishedDt, @Param("expireDt") Instant expireDt);

    /**
     * 标记任务等待重试
     * @param id 主键
     * @param claimOwner 抢占节点
     * @param retryCount 重试次数
     * @param errorMessage 错误信息
     * @return 影响行数
     */
    int markRetry(@Param("id") Long id, @Param("claimOwner") String claimOwner,
                  @Param("retryCount") int retryCount, @Param("errorMessage") String errorMessage);

    /**
     * 标记任务失败
     * @param id 主键
     * @param claimOwner 抢占节点
     * @param retryCount 重试次数
     * @param errorMessage 错误信息
     * @return 影响行数
     */
    int markFailed(@Param("id") Long id, @Param("claimOwner") String claimOwner,
                   @Param("retryCount") int retryCount, @Param("errorMessage") String errorMessage);

    /**
     * 查询到期任务
     * @param now 当前时间
     * @param limit 查询上限
     * @return 任务列表
     */
    List<AuditExportTask> queryExpiredList(@Param("now") Instant now, @Param("limit") int limit);

    /**
     * 标记任务过期
     * @param id 主键
     * @return 影响行数
     */
    int markExpired(@Param("id") Long id);
}
