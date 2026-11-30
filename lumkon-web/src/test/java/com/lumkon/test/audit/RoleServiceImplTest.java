package com.lumkon.test.audit;

import com.lumkon.config.audit.AuditDiffContext;
import com.lumkon.manage.audit.AuditOperationRecorder;
import com.lumkon.common.bean.audit.dto.AuditDiffSnapshot;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.common.bean.sys.entity.Session;
import com.lumkon.common.bean.sys.result.RoleResult;
import com.lumkon.common.bean.sys.vo.RoleVO;
import com.lumkon.common.enums.AccountTypeEnum;
import com.lumkon.common.enums.DataScopeEnum;
import com.lumkon.common.enums.OperateTypeEnum;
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
    private AuditOperationRecorder operationRecorder;
    private RoleServiceImpl roleService;

    @BeforeEach
    void setUp() {
        roleDao = mock(RoleDao.class);
        roleMenuDao = mock(RoleMenuDao.class);
        roleDeptDao = mock(RoleDeptDao.class);
        operationRecorder = mock(AuditOperationRecorder.class);
        roleService = new RoleServiceImpl();
        ReflectionTestUtils.setField(roleService, "roleDao", roleDao);
        ReflectionTestUtils.setField(roleService, "roleMenuDao", roleMenuDao);
        ReflectionTestUtils.setField(roleService, "roleDeptDao", roleDeptDao);
        ReflectionTestUtils.setField(roleService, "auditOperationRecorder", operationRecorder);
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
        while (AuditDiffContext.snapshot() != null) {
            AuditDiffContext.pop();
        }
    }

    /**
     * 验证角色名称和数据权限更新后形成前后快照且在业务事务内录制成功事件
     */
    @Test
    void shouldCaptureRoleUpdateDiffAndRecordWithinTransaction() {
        RoleResult validation = this.createRole("旧角色", 1);
        RoleResult before = this.createRole("旧角色", 1);
        RoleResult after = this.createRole("新角色", 4);
        when(roleDao.queryRole(any())).thenReturn(validation, before, after);
        when(roleDao.querySameNameRole(anyString(), anyLong())).thenReturn(null);
        when(roleDao.updateDBById(any())).thenReturn(1);
        when(roleMenuDao.queryMenuIdsByRoleId(99L)).thenReturn(List.of(2L, 1L));
        when(roleDeptDao.queryDeptIdsByRoleId(99L)).thenReturn(List.of(4L, 3L));
        when(operationRecorder.recordSuccess(OperateTypeEnum.ROLE_UPDATE, 99L)).thenReturn(true);
        RoleVO roleVO = new RoleVO();
        roleVO.setId(99L);
        roleVO.setName("新角色");
        roleVO.setDataScope(DataScopeEnum.ALL_ACCESS.getValue());
        roleVO.setStatus(1);
        AuditDiffContext.push();
        ResultData<Void> result = roleService.updateRole(roleVO);
        AuditDiffSnapshot snapshot = AuditDiffContext.pop();
        assertEquals(ResultData.OK, result.getCode());
        assertEquals("旧角色", snapshot.getBeforeValue().get("name"));
        assertEquals("新角色", snapshot.getAfterValue().get("name"));
        assertEquals(List.of(1L, 2L), snapshot.getAfterValue().get("menuIds"));
        verify(operationRecorder).recordSuccess(OperateTypeEnum.ROLE_UPDATE, 99L);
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
