package com.lumkon.test.audit;

import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.bean.sys.result.RoleResult;
import com.lumkon.common.bean.sys.vo.RoleVO;
import com.lumkon.common.enums.AccountTypeEnum;
import com.lumkon.common.enums.DataScopeEnum;
import com.lumkon.common.enums.RoleTypeEnum;
import com.lumkon.dao.sys.RoleDao;
import com.lumkon.dao.sys.RoleDeptDao;
import com.lumkon.dao.sys.RoleMenuDao;
import com.lumkon.manage.sys.impl.RoleServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2026-11-23 13:18:40
 * 角色更新审计测试
 */
class RoleServiceImplTest {

    private RoleDao roleDao;
    private RoleMenuDao roleMenuDao;
    private RoleDeptDao roleDeptDao;
    private RoleServiceImpl roleService;

    @BeforeEach
    void setUp() {
        roleDao = mock(RoleDao.class);
        roleMenuDao = mock(RoleMenuDao.class);
        roleDeptDao = mock(RoleDeptDao.class);
        roleService = new RoleServiceImpl();
        ReflectionTestUtils.setField(roleService, "roleDao", roleDao);
        ReflectionTestUtils.setField(roleService, "roleMenuDao", roleMenuDao);
        ReflectionTestUtils.setField(roleService, "roleDeptDao", roleDeptDao);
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
     * 构造启用状态的角色查询结果
     * @param name 角色名称
     * @param dataScope 数据权限范围
     * @return 角色结果
     */
    private RoleResult createRole(String name, Integer dataScope) {
        RoleResult role = new RoleResult();
        role.setId(99L);
        role.setName(name);
        role.setDataScope(dataScope);
        role.setStatus(1);
        return role;
    }
}
