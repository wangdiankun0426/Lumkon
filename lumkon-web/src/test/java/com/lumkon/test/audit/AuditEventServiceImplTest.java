package com.lumkon.test.audit;

import com.lumkon.common.bean.audit.entity.AuditEvent;
import com.lumkon.common.bean.audit.query.AuditEventQuery;
import com.lumkon.common.bean.audit.result.AuditActionResult;
import com.lumkon.common.bean.audit.result.AuditEventResult;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.bean.sys.query.UserQuery;
import com.lumkon.common.bean.sys.result.UserResult;
import com.lumkon.common.enums.AccountTypeEnum;
import com.lumkon.common.enums.AuditCategoryEnum;
import com.lumkon.common.enums.AuditResultEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.ObjectTypeEnum;
import com.lumkon.common.enums.RoleTypeEnum;
import com.lumkon.dao.audit.AuditEventDao;
import com.lumkon.dao.sys.UserDao;
import com.lumkon.manage.audit.impl.AuditEventServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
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
    private UserDao userDao;
    private AuditEventServiceImpl auditEventService;

    @BeforeEach
    void setUp() {
        auditEventDao = mock(AuditEventDao.class);
        userDao = mock(UserDao.class);
        auditEventService = new AuditEventServiceImpl();
        ReflectionTestUtils.setField(auditEventService, "auditEventDao", auditEventDao);
        ReflectionTestUtils.setField(auditEventService, "userDao", userDao);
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
     * 验证分页查询按当前租户收口且认证视图派生命中动作集合过滤，列表补全动作、结果与使用平台名称
     */
    @Test
    void shouldPageEventsWithTenantAndCategory() {
        AuditEventQuery query = this.createQuery();
        AuditEventResult row = new AuditEventResult();
        row.setEventId("event-1");
        row.setAction("LOGIN_SUCCESS");
        row.setResult(AuditResultEnum.SUCCESS.getValue());
        row.setObjectType(ObjectTypeEnum.USER.getValue());
        row.setLoginPlatform(1);
        when(auditEventDao.queryEventCount(any(AuditEventQuery.class))).thenReturn(1);
        when(auditEventDao.queryEventList(any(AuditEventQuery.class))).thenReturn(List.of(row));
        ResultData<PageResult<AuditEventResult>> result = auditEventService.pageEventList(AuditCategoryEnum.AUTH, query);
        PageResult<AuditEventResult> page = result.getData();
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(103L, query.getTenantId());
        assertNotNull(query.getActionIn());
        org.junit.jupiter.api.Assertions.assertTrue(query.getActionIn().contains("LOGIN_SUCCESS"));
        assertEquals(1, page.getTotal());
        assertEquals(1, page.getRows().size());
        AuditEventResult first = page.getRows().get(0);
        assertEquals("认证审计", first.getCategoryName());
        assertEquals("登录成功", first.getActionName());
        assertEquals("成功", first.getResultName());
        assertEquals("用户", first.getObjectTypeName());
        assertEquals("PC浏览器端", first.getLoginPlatformName());
    }

    /**
     * 验证非系统管理员会话缺失租户时分页直接拒绝且不访问DAO，防止空租户绕过过滤泄露全租户数据
     */
    @Test
    void shouldRejectPageWhenSessionTenantMissing() {
        SessionHolder.clearLocalSession();
        Session session = new Session();
        session.setUserId(201L);
        session.setAccountType(AccountTypeEnum.COMMON.getValue());
        session.setRoleType(RoleTypeEnum.ORG_ADMIN.getValue());
        SessionHolder.initLocalSession(session);
        AuditEventQuery query = this.createQuery();
        ResultData<PageResult<AuditEventResult>> result = auditEventService.pageEventList(AuditCategoryEnum.AUTH, query);
        assertEquals(ErrorCodeEnum.NO_PERMISSION.getValue(), result.getCode());
        verifyNoInteractions(auditEventDao);
    }

    /**
     * 验证非系统管理员请求携带他租户id时被强制覆盖为当前会话租户
     */
    @Test
    void shouldOverrideForeignTenantId() {
        AuditEventQuery query = this.createQuery();
        query.setTenantId(999L);
        when(auditEventDao.queryEventCount(any(AuditEventQuery.class))).thenReturn(0);
        when(auditEventDao.queryEventList(any(AuditEventQuery.class))).thenReturn(List.of());
        ResultData<PageResult<AuditEventResult>> result = auditEventService.pageEventList(AuditCategoryEnum.AUTH, query);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(103L, query.getTenantId());
    }

    /**
     * 验证系统管理员分页豁免租户收口，会话无租户时仍可查询且不写入租户条件
     */
    @Test
    void shouldPageForSysAdminWithoutTenant() {
        SessionHolder.clearLocalSession();
        Session session = new Session();
        session.setUserId(101L);
        session.setAccountType(AccountTypeEnum.SITE_ADMIN.getValue());
        SessionHolder.initLocalSession(session);
        AuditEventQuery query = this.createQuery();
        when(auditEventDao.queryEventCount(any(AuditEventQuery.class))).thenReturn(0);
        when(auditEventDao.queryEventList(any(AuditEventQuery.class))).thenReturn(List.of());
        ResultData<PageResult<AuditEventResult>> result = auditEventService.pageEventList(AuditCategoryEnum.AUTH, query);
        assertEquals(ResultData.OK, result.getCode());
        assertNull(query.getTenantId());
    }

    /**
     * 验证列表操作人名称不落库，按操作人id实时批量查询用户表补齐
     */
    @Test
    void shouldSupplyActorNamesFromUserTable() {
        AuditEventQuery query = this.createQuery();
        AuditEventResult row = new AuditEventResult();
        row.setEventId("event-1");
        row.setAction("ROLE_UPDATE");
        row.setResult(AuditResultEnum.SUCCESS.getValue());
        row.setActorId(201L);
        when(auditEventDao.queryEventCount(any(AuditEventQuery.class))).thenReturn(1);
        when(auditEventDao.queryEventList(any(AuditEventQuery.class))).thenReturn(List.of(row));
        UserResult user = new UserResult();
        user.setId(201L);
        user.setName("张三");
        when(userDao.queryUserList(any(UserQuery.class))).thenReturn(List.of(user));
        ResultData<PageResult<AuditEventResult>> result = auditEventService.pageEventList(AuditCategoryEnum.OPERATE, query);
        assertEquals(ResultData.OK, result.getCode());
        AuditEventResult first = result.getData().getRows().get(0);
        assertEquals("张三", first.getActorName());
    }

    /**
     * 验证操作审计按操作人id精确过滤且排除集合派生，条件不被分页收口改写
     */
    @Test
    void shouldKeepActorIdFilter() {
        AuditEventQuery query = this.createQuery();
        query.setActorId(201L);
        when(auditEventDao.queryEventCount(any(AuditEventQuery.class))).thenReturn(0);
        when(auditEventDao.queryEventList(any(AuditEventQuery.class))).thenReturn(List.of());
        ResultData<PageResult<AuditEventResult>> result = auditEventService.pageEventList(AuditCategoryEnum.OPERATE, query);
        assertEquals(ResultData.OK, result.getCode());
        assertEquals(201L, query.getActorId());
        assertNotNull(query.getActionNotIn());
        org.junit.jupiter.api.Assertions.assertTrue(query.getActionNotIn().contains("LOGIN_SUCCESS"));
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
        event.setAction("ROLE_UPDATE");
        when(auditEventDao.queryByEventId("event-1", 103L)).thenReturn(event);
        ResultData<AuditEventResult> result = auditEventService.queryEventDetail(AuditCategoryEnum.AUTH, "event-1");
        assertEquals(ErrorCodeEnum.AUDIT_EVENT_NOT_EXIST.getValue(), result.getCode());
    }

    /**
     * 验证详情返回动作名称、使用平台名称与实时补齐的操作人名称
     */
    @Test
    void shouldReturnDetailWithActionName() {
        AuditEvent event = this.createEvent(1L, NOW);
        event.setAction("ROLE_UPDATE");
        event.setObjectType(ObjectTypeEnum.ROLE.getValue());
        event.setActorId(201L);
        event.setLoginPlatform(1);
        when(auditEventDao.queryByEventId("event-1", 103L)).thenReturn(event);
        UserResult user = new UserResult();
        user.setId(201L);
        user.setName("张三");
        when(userDao.queryUser(any(UserQuery.class))).thenReturn(user);
        ResultData<AuditEventResult> result = auditEventService.queryEventDetail(AuditCategoryEnum.OPERATE, "event-1");
        AuditEventResult detail = result.getData();
        assertEquals(ResultData.OK, result.getCode());
        assertEquals("修改角色", detail.getActionName());
        assertEquals("角色", detail.getObjectTypeName());
        assertEquals("PC浏览器端", detail.getLoginPlatformName());
        assertEquals("张三", detail.getActorName());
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
     * 操作审计动作目录应包含在线编辑文档动作
     */
    @Test
    void shouldContainOnlineEditActionInOperateCategory() {
        ResultData<List<AuditActionResult>> result = auditEventService.queryActionList(AuditCategoryEnum.OPERATE);
        List<AuditActionResult> actions = result.getData();
        assertEquals(ResultData.OK, result.getCode());
        boolean containsOnlineEdit = actions.stream().anyMatch(item -> item.getAction().equals("DOCUMENT_ONLINE_EDIT"));
        assertTrue(containsOnlineEdit);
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
     * 验证分页查询将来源地区关键词与使用平台编码原样传给DAO
     */
    @Test
    void shouldKeepRegionAndPlatformFilters() {
        AuditEventQuery query = this.createQuery();
        query.setIpRegion("江苏");
        query.setLoginPlatform(1);
        when(auditEventDao.queryEventCount(any(AuditEventQuery.class))).thenReturn(0);
        when(auditEventDao.queryEventList(any(AuditEventQuery.class))).thenReturn(List.of());
        auditEventService.pageEventList(AuditCategoryEnum.OPERATE, query);
        ArgumentCaptor<AuditEventQuery> captor = ArgumentCaptor.forClass(AuditEventQuery.class);
        verify(auditEventDao).queryEventCount(captor.capture());
        AuditEventQuery daoQuery = captor.getValue();
        assertEquals("江苏", daoQuery.getIpRegion());
        assertEquals(1, daoQuery.getLoginPlatform());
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
        event.setAction("LOGIN_SUCCESS");
        event.setResult(AuditResultEnum.SUCCESS.getValue());
        event.setEventTime(eventTime);
        return event;
    }
}
