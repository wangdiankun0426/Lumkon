package com.spark.test.audit;

import com.spark.common.bean.audit.entity.AuditEvent;
import com.spark.common.bean.audit.query.AuditEventQuery;
import com.spark.common.bean.audit.result.AuditActionResult;
import com.spark.common.bean.audit.result.AuditEventResult;
import com.spark.common.bean.base.PageResult;
import com.spark.common.bean.base.ResultData;
import com.spark.common.bean.base.SessionHolder;
import com.spark.common.bean.sys.entity.Session;
import com.spark.common.enums.AccountTypeEnum;
import com.spark.common.enums.AuditCategoryEnum;
import com.spark.common.enums.ErrorCodeEnum;
import com.spark.common.enums.RoleTypeEnum;
import com.spark.dao.audit.AuditEventDao;
import com.spark.manage.audit.impl.AuditEventServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 审计事件查询服务测试
 */
class AuditEventServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-11-23T05:00:00Z");
    private AuditEventDao auditEventDao;
    private AuditEventServiceImpl auditEventService;

    @BeforeEach
    void setUp() {
        auditEventDao = mock(AuditEventDao.class);
        auditEventService = new AuditEventServiceImpl();
        ReflectionTestUtils.setField(auditEventService, "auditEventDao", auditEventDao);
        Session session = new Session();
        session.setTenantId(103L);
        session.setUserId(201L);
        session.setAccountType(AccountTypeEnum.COMMON.getValue());
        session.setRoleType(RoleTypeEnum.ORG_ADMIN.getValue());
        SessionHolder.initLocalSession(session);
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 验证分页查询按当前租户和视图分类收口并返回标准分页结构
     */
    @Test
    void shouldPageEventsWithTenantAndCategory() {
        AuditEventQuery query = this.createQuery();
        AuditEventResult row = new AuditEventResult();
        row.setEventId("event-1");
        row.setCategory("AUTH");
        row.setAction("auth.login.success");
        row.setResult("SUCCESS");
        when(auditEventDao.queryEventCount(any(AuditEventQuery.class))).thenReturn(1);
        when(auditEventDao.queryEventList(any(AuditEventQuery.class))).thenReturn(List.of(row));
        ResultData<PageResult<AuditEventResult>> result = auditEventService.pageEventList(AuditCategoryEnum.AUTH, query);
        PageResult<AuditEventResult> page = result.getData();
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(103L, query.getTenantId());
        assertEquals("AUTH", query.getCategory());
        assertEquals(1, page.getTotal());
        assertEquals(1, page.getRows().size());
        AuditEventResult first = page.getRows().get(0);
        assertEquals("认证审计", first.getCategoryName());
        assertEquals("登录成功", first.getActionName());
        assertEquals("成功", first.getResultName());
    }

    /**
     * 验证查询范围超过31天时直接拒绝且不访问DAO
     */
    @Test
    void shouldRejectRangeBeyondMaxDays() {
        AuditEventQuery query = new AuditEventQuery();
        query.setStartTime(NOW.minusSeconds(32L * 86400L));
        query.setEndTime(NOW);
        ResultData<PageResult<AuditEventResult>> result = auditEventService.pageEventList(AuditCategoryEnum.AUTH, query);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), result.getCode());
        verifyNoInteractions(auditEventDao);
    }

    /**
     * 验证每页数量超过100时直接拒绝且不访问DAO
     */
    @Test
    void shouldRejectOversizedPage() {
        AuditEventQuery query = this.createQuery();
        query.setPageSize(101);
        ResultData<PageResult<AuditEventResult>> result = auditEventService.pageEventList(AuditCategoryEnum.AUTH, query);
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), result.getCode());
        verifyNoInteractions(auditEventDao);
    }

    /**
     * 验证认证视图不能读取属于操作分类的事件详情
     */
    @Test
    void shouldRejectDetailOutsideCategory() {
        AuditEvent event = this.createEvent(1L, NOW);
        event.setCategory("OPERATE");
        when(auditEventDao.queryByEventId("event-1", 103L)).thenReturn(event);
        ResultData<AuditEventResult> result = auditEventService.queryEventDetail(AuditCategoryEnum.AUTH, "event-1");
        assertEquals(ErrorCodeEnum.AUDIT_EVENT_NOT_EXIST.getValue(), result.getCode());
    }

    /**
     * 验证详情返回白名单差异JSON解析结果和操作动作名称
     */
    @Test
    void shouldReturnDetailWithDiffAndActionName() {
        AuditEvent event = this.createEvent(1L, NOW);
        event.setCategory("OPERATE");
        event.setAction("ROLE_UPDATE");
        event.setBeforeValue("{\"name\":\"旧角色\"}");
        event.setAfterValue("{\"name\":\"新角色\"}");
        when(auditEventDao.queryByEventId("event-1", 103L)).thenReturn(event);
        ResultData<AuditEventResult> result = auditEventService.queryEventDetail(AuditCategoryEnum.OPERATE, "event-1");
        AuditEventResult detail = result.getData();
        assertEquals(ResultData.OK, result.getCode());
        assertEquals("修改角色", detail.getActionName());
        assertEquals("旧角色", detail.getBeforeValue().get("name"));
        assertEquals("新角色", detail.getAfterValue().get("name"));
    }

    /**
     * 验证认证动作目录只包含认证动作且不含操作类型
     */
    @Test
    void shouldListAuthActionsOnly() {
        ResultData<List<AuditActionResult>> result = auditEventService.queryActionList(AuditCategoryEnum.AUTH);
        List<AuditActionResult> actions = result.getData();
        assertEquals(ResultData.OK, result.getCode());
        assertFalse(actions.isEmpty());
        for (AuditActionResult action : actions) {
            assertNotNull(action.getAction());
            assertNotNull(action.getActionName());
        }
        boolean containsOperate = actions.stream().anyMatch(item -> item.getAction().equals("ROLE_UPDATE"));
        assertFalse(containsOperate);
    }

    /**
     * 验证消费端重复插入同一事件时按幂等成功处理
     */
    @Test
    void shouldTreatDuplicateEventAsSuccess() {
        AuditEvent event = this.createEvent(1L, NOW);
        doThrow(new DuplicateKeyException("duplicate")).when(auditEventDao).insertDB(event);
        ResultData<Void> result = auditEventService.createEvent(event);
        assertEquals(ResultData.OK, result.getCode());
    }

    /**
     * 构造一小时时间范围的合法查询参数
     * @return 查询参数
     */
    private AuditEventQuery createQuery() {
        AuditEventQuery query = new AuditEventQuery();
        query.setStartTime(NOW.minusSeconds(3600));
        query.setEndTime(NOW);
        return query;
    }

    /**
     * 构造登录成功审计事件
     * @param id 主键id
     * @param eventTime 事件时间
     * @return 审计事件
     */
    private AuditEvent createEvent(Long id, Instant eventTime) {
        AuditEvent event = new AuditEvent();
        event.setId(id);
        event.setEventId("event-1");
        event.setTenantId(103L);
        event.setCategory("AUTH");
        event.setAction("auth.login.success");
        event.setResult("SUCCESS");
        event.setEventTime(eventTime);
        return event;
    }
}
