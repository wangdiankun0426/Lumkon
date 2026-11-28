package com.lumkon.dao.audit;

import com.lumkon.common.bean.audit.entity.AuditEvent;
import com.lumkon.common.bean.audit.query.AuditEventQuery;
import com.lumkon.common.bean.audit.result.AuditEventResult;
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
 * 审计事件数据访问
 */
public interface AuditEventDao extends BaseDao<AuditEvent> {

    /**
     * 查询审计事件数量
     * @param query 查询参数
     * @return 事件数量
     */
    int queryEventCount(AuditEventQuery query);

    /**
     * 查询审计事件列表
     * @param query 查询参数
     * @return 事件列表
     */
    List<AuditEventResult> queryEventList(AuditEventQuery query);

    /**
     * 按事件标识和租户查询详情
     * @param eventId 事件标识
     * @param tenantId 租户id
     * @return 审计事件
     */
    AuditEvent queryByEventId(@Param("eventId") String eventId, @Param("tenantId") Long tenantId);

    /**
     * 分批删除到期事件
     * @param expireTime 过期时间
     * @param limit 删除上限
     * @return 删除数量
     */
    int deleteExpired(@Param("expireTime") Instant expireTime, @Param("limit") int limit);
}
