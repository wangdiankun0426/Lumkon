package com.lumkon.dao.audit;

import com.lumkon.common.bean.audit.entity.AuditEventOutbox;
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
 * 审计发件箱数据访问
 */
public interface AuditEventOutboxDao extends BaseDao<AuditEventOutbox> {

    /**
     * 查询可抢占的发件箱记录
     * @param now 当前时间
     * @param limit 查询上限
     * @return 发件箱记录
     */
    List<AuditEventOutbox> queryClaimableList(@Param("now") Instant now, @Param("limit") int limit);

    /**
     * 按主键查询发件箱记录
     * @param id 主键
     * @return 发件箱记录
     */
    AuditEventOutbox queryById(@Param("id") Long id);

    /**
     * 条件抢占发件箱记录
     * @param id 主键
     * @param claimOwner 抢占节点
     * @param claimUntil 抢占截止时间
     * @param now 当前时间
     * @return 影响行数
     */
    int claim(@Param("id") Long id, @Param("claimOwner") String claimOwner,
              @Param("claimUntil") Instant claimUntil, @Param("now") Instant now);

    /**
     * 标记发布成功
     * @param id 主键
     * @param claimOwner 抢占节点
     * @param publishedTime 发布时间
     * @return 影响行数
     */
    int markPublished(@Param("id") Long id, @Param("claimOwner") String claimOwner,
                      @Param("publishedTime") Instant publishedTime);

    /**
     * 标记发布失败并等待重试
     * @param id 主键
     * @param claimOwner 抢占节点
     * @param retryCount 重试次数
     * @param nextRetryTime 下次重试时间
     * @param lastError 最后错误
     * @return 影响行数
     */
    int markRetry(@Param("id") Long id, @Param("claimOwner") String claimOwner,
                  @Param("retryCount") int retryCount, @Param("nextRetryTime") Instant nextRetryTime,
                  @Param("lastError") String lastError);

    /**
     * 标记发布失败并停止重试
     * @param id 主键
     * @param claimOwner 抢占节点
     * @param retryCount 重试次数
     * @param lastError 最后错误
     * @return 影响行数
     */
    int markDead(@Param("id") Long id, @Param("claimOwner") String claimOwner,
                 @Param("retryCount") int retryCount, @Param("lastError") String lastError);

    /**
     * 清理已发布的发件箱记录
     * @param publishedBefore 发布截止时间
     * @param limit 清理上限
     * @return 删除数量
     */
    int deletePublishedBefore(@Param("publishedBefore") Instant publishedBefore, @Param("limit") int limit);
}
