package com.lumkon.test.auth;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.bean.sys.entity.UserToken;
import com.lumkon.common.bean.sys.query.DepartmentQuery;
import com.lumkon.common.bean.sys.query.TenantQuery;
import com.lumkon.common.bean.sys.query.UserQuery;
import com.lumkon.common.bean.sys.query.UserTokenQuery;
import com.lumkon.common.bean.sys.result.DepartmentResult;
import com.lumkon.common.bean.sys.result.TenantResult;
import com.lumkon.common.bean.sys.result.UserResult;
import com.lumkon.common.bean.sys.result.UserTokenResult;
import com.lumkon.common.bean.sys.vo.UserTokenVO;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.dao.sys.DepartmentDao;
import com.lumkon.dao.sys.TenantDao;
import com.lumkon.dao.sys.UserDao;
import com.lumkon.dao.sys.UserTokenDao;
import com.lumkon.manage.auth.impl.UserTokenServiceImpl;
import com.lumkon.manage.sys.IPermissionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.sql.Timestamp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-12-05 23:30:00
 * 访问令牌服务测试，覆盖创建落库、过期与停用账号拒绝、有效令牌换取会话
 */
public class UserTokenServiceTest {
    private final static Long USER_ID = 303L;
    private final static Long TENANT_ID = 106L;
    private final static Long DEPT_ID = 89L;
    private UserTokenServiceImpl userTokenService;
    private UserTokenDao userTokenDao;
    private UserDao userDao;
    private DepartmentDao departmentDao;
    private TenantDao tenantDao;
    private IPermissionService permissionService;

    @BeforeEach
    void setUp() {
        userTokenService = new UserTokenServiceImpl();
        userTokenDao = mock(UserTokenDao.class);
        userDao = mock(UserDao.class);
        departmentDao = mock(DepartmentDao.class);
        tenantDao = mock(TenantDao.class);
        permissionService = mock(IPermissionService.class);
        ReflectionTestUtils.setField(userTokenService, "userTokenDao", userTokenDao);
        ReflectionTestUtils.setField(userTokenService, "userDao", userDao);
        ReflectionTestUtils.setField(userTokenService, "departmentDao", departmentDao);
        ReflectionTestUtils.setField(userTokenService, "tenantDao", tenantDao);
        ReflectionTestUtils.setField(userTokenService, "permissionService", permissionService);
        this.initSession();
    }

    @AfterEach
    void tearDown() {
        SessionHolder.clearLocalSession();
    }

    /**
     * 创建令牌时只落库哈希与前缀，返回的明文不进入实体
     */
    @Test
    void shouldStoreHashOnlyWhenCreateToken() {
        when(userTokenDao.insertDB(any(UserToken.class))).thenReturn(1);
        UserTokenVO userTokenVO = new UserTokenVO();
        userTokenVO.setName("Word 插件");
        ResultData<String> result = userTokenService.createToken(userTokenVO);
        assertEquals(ResultData.OK, result.getCode());
        assertTrue(result.getData().startsWith("lk_"));
        ArgumentCaptor<UserToken> captor = ArgumentCaptor.forClass(UserToken.class);
        verify(userTokenDao).insertDB(captor.capture());
        UserToken saved = captor.getValue();
        assertEquals(USER_ID, saved.getUserId());
        assertNotNull(saved.getTokenHash());
        assertEquals(64, saved.getTokenHash().length());
        assertTrue(result.getData().startsWith(saved.getTokenPrefix()));
        assertTrue(!result.getData().equals(saved.getTokenHash()));
    }

    /**
     * 令牌名称为空时拒绝创建，避免生成无法辨认的令牌
     */
    @Test
    void shouldRejectCreateWithoutName() {
        ResultData<String> result = userTokenService.createToken(new UserTokenVO());
        assertEquals(ErrorCodeEnum.INVALID_PARAM.getValue(), result.getCode());
        verify(userTokenDao, never()).insertDB(any(UserToken.class));
    }

    /**
     * 令牌过期后不换取会话，避免使用长期未轮换的凭据
     */
    @Test
    void shouldRejectExpiredToken() {
        UserTokenResult tokenResult = new UserTokenResult();
        tokenResult.setId(1L);
        tokenResult.setUserId(USER_ID);
        tokenResult.setExpiresDt(new Timestamp(System.currentTimeMillis() - 1000L));
        when(userTokenDao.queryUserToken(any(UserTokenQuery.class))).thenReturn(tokenResult);
        Session session = userTokenService.resolveSession("lk_expired");
        assertNull(session);
        verify(userDao, never()).queryUser(any(UserQuery.class));
    }

    /**
     * 有效令牌换取会话时带上用户、租户与角色，并刷新最近使用时间
     */
    @Test
    void shouldResolveSessionForValidToken() {
        UserTokenResult tokenResult = new UserTokenResult();
        tokenResult.setId(2L);
        tokenResult.setUserId(USER_ID);
        tokenResult.setExpiresDt(new Timestamp(System.currentTimeMillis() + 60000L));
        when(userTokenDao.queryUserToken(any(UserTokenQuery.class))).thenReturn(tokenResult);
        UserResult userResult = new UserResult();
        userResult.setId(USER_ID);
        userResult.setStatus(1);
        userResult.setCurrentTenantId(TENANT_ID);
        userResult.setDeptId(DEPT_ID);
        userResult.setAccountType(1);
        userResult.setRoleType(2);
        when(userDao.queryUser(any(UserQuery.class))).thenReturn(userResult);
        Session session = userTokenService.resolveSession("lk_valid");
        assertNotNull(session);
        assertEquals(USER_ID, session.getUserId());
        assertEquals(TENANT_ID, session.getTenantId());
        assertEquals(DEPT_ID, session.getDeptId());
        assertEquals(2, session.getRoleType());
        verify(permissionService).loadPermission(session);
        verify(userTokenDao).updateTokenLastUsedDt(any(Long.class), any(Timestamp.class));
    }

    /**
     * 账号被停用后令牌立即失效，不再签发会话
     */
    @Test
    void shouldRejectDisabledUser() {
        UserTokenResult tokenResult = new UserTokenResult();
        tokenResult.setId(3L);
        tokenResult.setUserId(USER_ID);
        when(userTokenDao.queryUserToken(any(UserTokenQuery.class))).thenReturn(tokenResult);
        UserResult userResult = new UserResult();
        userResult.setId(USER_ID);
        userResult.setStatus(-1);
        when(userDao.queryUser(any(UserQuery.class))).thenReturn(userResult);
        Session session = userTokenService.resolveSession("lk_disabled");
        assertNull(session);
    }

    /**
     * 插件校验令牌时返回完整资料，部门与租户名称由服务端补齐
     */
    @Test
    void shouldSupplyProfileForTokenUser() {
        UserResult userResult = new UserResult();
        userResult.setId(USER_ID);
        userResult.setName("张伟");
        userResult.setLoginName("zhangwei");
        userResult.setPassword("secret");
        userResult.setDeptId(DEPT_ID);
        userResult.setCurrentTenantId(TENANT_ID);
        when(userDao.queryUser(any(UserQuery.class))).thenReturn(userResult);
        DepartmentResult departmentResult = new DepartmentResult();
        departmentResult.setName("研发部");
        when(departmentDao.queryDepartment(any(DepartmentQuery.class))).thenReturn(departmentResult);
        TenantResult tenantResult = new TenantResult();
        tenantResult.setName("蓝鲸科技");
        when(tenantDao.queryTenant(any(TenantQuery.class))).thenReturn(tenantResult);
        ResultData<UserResult> result = userTokenService.queryTokenUser();
        assertEquals(ResultData.OK, result.getCode());
        assertEquals("研发部", result.getData().getDeptName());
        assertEquals("蓝鲸科技", result.getData().getTenantName());
        assertNull(result.getData().getPassword());
    }

    /**
     * 部门与租户查不到时不阻断校验，插件展示为空即可
     */
    @Test
    void shouldTolerateMissingDeptAndTenant() {
        UserResult userResult = new UserResult();
        userResult.setId(USER_ID);
        userResult.setDeptId(DEPT_ID);
        userResult.setCurrentTenantId(TENANT_ID);
        when(userDao.queryUser(any(UserQuery.class))).thenReturn(userResult);
        when(departmentDao.queryDepartment(any(DepartmentQuery.class))).thenReturn(null);
        when(tenantDao.queryTenant(any(TenantQuery.class))).thenReturn(null);
        when(tenantDao.queryTenantList(any(TenantQuery.class))).thenReturn(null);
        ResultData<UserResult> result = userTokenService.queryTokenUser();
        assertEquals(ResultData.OK, result.getCode());
        assertNull(result.getData().getDeptName());
        assertNull(result.getData().getTenantName());
    }

    /**
     * 初始化普通用户会话，供创建令牌取当前用户
     */
    private void initSession() {
        Session session = new Session();
        session.setUserId(USER_ID);
        session.setTenantId(TENANT_ID);
        session.setDeptId(DEPT_ID);
        session.setAccountType(1);
        SessionHolder.initLocalSession(session);
    }
}
