package com.lumkon.common.audit;

import com.lumkon.common.bean.audit.entity.AuditEvent;
import com.lumkon.common.bean.audit.query.AuditEventQuery;
import com.lumkon.common.bean.audit.result.AuditActionResult;
import com.lumkon.common.bean.audit.result.AuditEventResult;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.enums.AuditCategoryEnum;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计事件服务
 */
public interface IAuditEventService {

    /**
     * 幂等保存审计事件
     * @param event 审计事件
     * @return 保存结果
     */
    ResultData<Void> createEvent(AuditEvent event);

    /**
     * 分页查询审计事件
     * @param category 事件分类
     * @param query 查询参数
     * @return 事件分页
     */
    ResultData<PageResult<AuditEventResult>> pageEventList(AuditCategoryEnum category, AuditEventQuery query);

    /**
     * 查询审计事件详情
     * @param category 事件分类
     * @param eventId 事件标识
     * @return 事件详情
     */
    ResultData<AuditEventResult> queryEventDetail(AuditCategoryEnum category, String eventId);

    /**
     * 查询动作目录
     * @param category 事件分类
     * @return 动作目录
     */
    ResultData<List<AuditActionResult>> queryActionList(AuditCategoryEnum category);

    /**
     * 清理到期审计事件
     * @return 清理数量
     */
    ResultData<Integer> cleanExpiredEvents();
}
