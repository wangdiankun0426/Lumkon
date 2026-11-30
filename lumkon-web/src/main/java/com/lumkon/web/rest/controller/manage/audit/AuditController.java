package com.lumkon.web.rest.controller.manage.audit;

import com.lumkon.manage.audit.IAuditEventService;
import com.lumkon.common.bean.audit.query.AuditEventQuery;
import com.lumkon.common.bean.audit.result.AuditActionResult;
import com.lumkon.common.bean.audit.result.AuditEventResult;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.enums.AuditCategoryEnum;
import com.lumkon.config.aspectj.annotation.RequiresPermi;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 15:40:00
 * 审计中心控制器
 */
@RestController
@RequestMapping("audit")
public class AuditController {

    @Autowired
    private IAuditEventService auditEventService;

    /**
     * 查询认证审计列表
     * @param query 查询参数
     * @return 事件分页
     */
    @RequiresPermi("log:login:query")
    @GetMapping("auth/pageList")
    public ResultData<PageResult<AuditEventResult>> pageAuditAuthList(AuditEventQuery query) {
        return auditEventService.pageEventList(AuditCategoryEnum.AUTH, query);
    }

    /**
     * 查询操作审计列表
     * @param query 查询参数
     * @return 事件分页
     */
    @RequiresPermi("log:operate:query")
    @GetMapping("operate/pageList")
    public ResultData<PageResult<AuditEventResult>> pageAuditOperateList(AuditEventQuery query) {
        return auditEventService.pageEventList(AuditCategoryEnum.OPERATE, query);
    }

    /**
     * 查询认证审计详情
     * @param eventId 事件标识
     * @return 事件详情
     */
    @RequiresPermi("log:login:query")
    @GetMapping("auth/detail")
    public ResultData<AuditEventResult> queryAuditAuthDetail(String eventId) {
        return auditEventService.queryEventDetail(AuditCategoryEnum.AUTH, eventId);
    }

    /**
     * 查询操作审计详情
     * @param eventId 事件标识
     * @return 事件详情
     */
    @RequiresPermi("log:operate:query")
    @GetMapping("operate/detail")
    public ResultData<AuditEventResult> queryAuditOperateDetail(String eventId) {
        return auditEventService.queryEventDetail(AuditCategoryEnum.OPERATE, eventId);
    }

    /**
     * 查询认证动作目录
     * @return 动作目录
     */
    @RequiresPermi("log:login:query")
    @GetMapping("auth/actionList")
    public ResultData<List<AuditActionResult>> queryAuditAuthActionList() {
        return auditEventService.queryActionList(AuditCategoryEnum.AUTH);
    }

    /**
     * 查询操作动作目录
     * @return 动作目录
     */
    @RequiresPermi("log:operate:query")
    @GetMapping("operate/actionList")
    public ResultData<List<AuditActionResult>> queryAuditOperateActionList() {
        return auditEventService.queryActionList(AuditCategoryEnum.OPERATE);
    }
}
