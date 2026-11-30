package com.lumkon.manage.sys.impl;

import com.lumkon.config.audit.AuditDiffContext;
import com.lumkon.config.aspectj.annotation.LogPrint;
import com.lumkon.config.aspectj.annotation.LogOperate;
import com.lumkon.common.bean.sys.entity.Role;
import com.lumkon.common.bean.sys.query.RoleQuery;
import com.lumkon.common.bean.sys.result.RoleResult;
import com.lumkon.common.bean.sys.vo.RoleVO;
import com.lumkon.common.bean.base.BaseException;
import com.lumkon.common.bean.base.PageResult;
import com.lumkon.common.bean.base.ResultData;
import com.lumkon.common.bean.base.SessionHolder;
import com.lumkon.dao.sys.RoleDao;
import com.lumkon.dao.sys.RoleDeptDao;
import com.lumkon.dao.sys.RoleMenuDao;
import com.lumkon.common.enums.DataScopeEnum;
import com.lumkon.common.enums.OperateTypeEnum;
import com.lumkon.common.enums.ErrorCodeEnum;
import com.lumkon.common.enums.ObjectTypeEnum;
import com.lumkon.manage.audit.AuditOperationRecorder;
import com.lumkon.manage.sys.IRoleService;
import com.lumkon.manage.BaseService;
import com.lumkon.common.utils.CollectionUtil;
import com.lumkon.common.utils.StringUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * @author wangdiankun
 * @since 2024/2/25 21:36
 */
@Service
@LogPrint
public class RoleServiceImpl extends BaseService<RoleQuery, RoleResult> implements IRoleService {
    @Autowired
    private RoleDao roleDao;
    @Autowired
    private RoleMenuDao roleMenuDao;
    @Autowired
    private RoleDeptDao roleDeptDao;
    @Autowired
    private AuditOperationRecorder auditOperationRecorder;

    /**
     * 创建角色
     * @param roleVO 角色参数
     * @return 创建结果
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.ROLE_INSERT)
    @Transactional(transactionManager = "primaryTransactionManager", rollbackFor = Exception.class)
    public ResultData<Void> createRole(RoleVO roleVO) {
        ResultData<Void> result = new ResultData<>();
        if (roleVO == null || StringUtil.isBlank(roleVO.getName())) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        if (!SessionHolder.isOrgAdmin()) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        Long tenantId = SessionHolder.getCurrentTenantId();
        RoleResult sameNameRole = roleDao.querySameNameRole(roleVO.getName(), tenantId);
        if (sameNameRole != null) {
            result.setErrorCode(ErrorCodeEnum.ROLE_SAME_NAME_EXIST);
            return result;
        }
        Long roleId = super.genObjectId(ObjectTypeEnum.ROLE);
        Role role = new Role();
        role.setName(roleVO.getName());
        role.setDataScope(roleVO.getDataScope());
        role.setStatus(roleVO.getStatus());
        Integer menuCheckStrictly = roleVO.getMenuCheckStrictly() == null ? 1 : roleVO.getMenuCheckStrictly();
        role.setMenuCheckStrictly(menuCheckStrictly);
        role.setId(roleId);
        int count = roleDao.insertDB(role);
        if (count < 1) {
            throw new BaseException(ErrorCodeEnum.INSERT_DATA_FAIL);
        }
        this.saveRoleRelations(roleId, tenantId, roleVO);
        result.setObjId(roleId);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 分页查询列表
     * @param query 查询参数
     * @return 结果
     */
    @Override
    public ResultData<PageResult<RoleResult>> pageRoleList(RoleQuery query) {
        ResultData<PageResult<RoleResult>> result = new ResultData<>();
        if (query == null) {
            query = new RoleQuery();
        }
        PageResult<RoleResult> list = super.pageList(query);
        result.setData(list);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 查询角色详情，含授权菜单与自定义部门勾选
     * @param query 查询参数
     * @return 角色详情
     */
    @Override
    public ResultData<RoleResult> queryRoleDetail(RoleQuery query) {
        ResultData<RoleResult> result = new ResultData<>();
        if (query == null || query.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Long roleId = query.getId();
        if (!this.validateRoleManage(roleId)) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        Long tenantId = SessionHolder.getCurrentTenantId();
        query.setTenantId(tenantId);
        RoleResult roleResult = roleDao.queryRole(query);
        if (roleResult == null) {
            result.setErrorCode(ErrorCodeEnum.ROLE_NOT_EXIST);
            return result;
        }
        List<Long> menuIds = roleMenuDao.queryMenuIdsByRoleId(roleId);
        roleResult.setMenuIds(menuIds);
        List<Long> deptIds = roleDeptDao.queryDeptIdsByRoleId(roleId);
        roleResult.setDeptIds(deptIds);
        result.setData(roleResult);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 修改角色
     * @param roleVO 修改的参数
     * @return 修改结果
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.ROLE_UPDATE)
    @Transactional(transactionManager = "primaryTransactionManager", rollbackFor = Exception.class)
    public ResultData<Void> updateRole(RoleVO roleVO) {
        ResultData<Void> result = new ResultData<>();
        if (roleVO == null || roleVO.getId() == null || StringUtil.isBlank(roleVO.getName())) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Long roleId = roleVO.getId();
        if (!this.validateRoleManage(roleId)) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        Long tenantId = SessionHolder.getCurrentTenantId();
        RoleResult sameNameRole = roleDao.querySameNameRole(roleVO.getName(), tenantId);
        if (sameNameRole != null && !sameNameRole.getId().equals(roleId)) {
            result.setErrorCode(ErrorCodeEnum.ROLE_SAME_NAME_EXIST);
            return result;
        }
        Map<String, Object> beforeSnapshot = this.buildRoleSnapshot(roleId, tenantId);
        AuditDiffContext.captureBefore(beforeSnapshot);
        String beforeName = String.valueOf(beforeSnapshot.get("name"));
        String resourceId = String.valueOf(roleId);
        AuditDiffContext.captureResource("ROLE", resourceId, beforeName);
        Role role = new Role();
        role.setId(roleId);
        role.setName(roleVO.getName());
        role.setDataScope(roleVO.getDataScope());
        role.setStatus(roleVO.getStatus());
        Integer menuCheckStrictly = roleVO.getMenuCheckStrictly() == null ? 1 : roleVO.getMenuCheckStrictly();
        role.setMenuCheckStrictly(menuCheckStrictly);
        int count = roleDao.updateDBById(role);
        if (count < 1) {
            throw new BaseException(ErrorCodeEnum.UPDATE_DATA_FAIL);
        }
        this.saveRoleRelations(roleId, tenantId, roleVO);
        Map<String, Object> afterSnapshot = this.buildRoleSnapshot(roleId, tenantId);
        AuditDiffContext.captureAfter(afterSnapshot);
        boolean auditSaved = auditOperationRecorder.recordSuccess(OperateTypeEnum.ROLE_UPDATE, roleId);
        if (!auditSaved) {
            throw new BaseException(ErrorCodeEnum.UPDATE_DATA_FAIL);
        }
        result.setObjId(roleId);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 删除角色
     * @param roleVO 删除参数
     * @return 删除结果
     */
    @Override
    @LogOperate(operateType = OperateTypeEnum.ROLE_DELETE)
    @Transactional(transactionManager = "primaryTransactionManager", rollbackFor = Exception.class)
    public ResultData<Void> deleteRole(RoleVO roleVO) {
        ResultData<Void> result = new ResultData<>();
        if (roleVO == null || roleVO.getId() == null) {
            result.setErrorCode(ErrorCodeEnum.INVALID_PARAM);
            return result;
        }
        Long roleId = roleVO.getId();
        if (!this.validateRoleManage(roleId)) {
            result.setErrorCode(ErrorCodeEnum.NO_PERMISSION);
            return result;
        }
        Role role = new Role();
        role.setId(roleId);
        int count = roleDao.deleteDBById(role);
        if (count < 1) {
            throw new BaseException(ErrorCodeEnum.DELETE_DATA_FAIL);
        }
        roleMenuDao.deleteByRoleId(roleId);
        roleDeptDao.deleteByRoleId(roleId);
        result.setObjId(roleId);
        result.setCode(ResultData.OK);
        return result;
    }

    /**
     * 补充列表
     * @param list 列表数据
     */
    @Override
    protected void supplyList(List<RoleResult> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        super.supplyCreatedByName(list);
        super.supplyUpdatedByName(list);
        for (RoleResult roleResult : list) {
            roleResult.setDataScopeName(DataScopeEnum.indexOf(roleResult.getDataScope()).getDesc());
        }
    }

    /**
     * 分页查询总数
     * @param query 查询参数
     * @return 查询总数
     */
    @Override
    protected int queryCount(RoleQuery query) {
        return roleDao.queryRoleCount(query);
    }

    /**
     * 查询列表
     * @param query 查询参数
     * @return 列表
     */
    @Override
    protected List<RoleResult> queryList(RoleQuery query) {
        return roleDao.queryRoleList(query);
    }

    /**
     * 查询最大ID
     * @return 最大ID
     */
    @Override
    protected Long queryMaxId() {
        return roleDao.queryRoleMaxId();
    }

    /**
     * 重授权角色菜单与部门关联，物理删除后批量插入
     * @param roleId 角色id
     * @param tenantId 租户id
     * @param roleVO 角色参数
     */
    private void saveRoleRelations(Long roleId, Long tenantId, RoleVO roleVO) {
        Long createdBy = SessionHolder.getCurrentUserId();
        roleMenuDao.deleteByRoleId(roleId);
        List<Long> menuIds = roleVO.getMenuIds();
        if (CollectionUtil.isNotEmpty(menuIds)) {
            int count = roleMenuDao.batchInsertByRoleId(tenantId, roleId, menuIds, createdBy);
            if (count < 1) {
                throw new BaseException(ErrorCodeEnum.INSERT_DATA_FAIL);
            }
        }
        roleDeptDao.deleteByRoleId(roleId);
        // 自定义数据范围才保存部门关联
        if (DataScopeEnum.CUSTOM.getValue().equals(roleVO.getDataScope())) {
            List<Long> deptIds = roleVO.getDeptIds();
            if (CollectionUtil.isNotEmpty(deptIds)) {
                int count = roleDeptDao.batchInsertByRoleId(tenantId, roleId, deptIds, createdBy);
                if (count < 1) {
                    throw new BaseException(ErrorCodeEnum.INSERT_DATA_FAIL);
                }
            }
        }
    }

    /**
     * 构建角色审计差异快照，菜单与部门id排序保证可比
     * @param roleId 角色id
     * @param tenantId 租户id
     * @return 快照键值对，角色不存在返回空Map
     */
    private Map<String, Object> buildRoleSnapshot(Long roleId, Long tenantId) {
        RoleQuery roleQuery = new RoleQuery();
        roleQuery.setId(roleId);
        roleQuery.setTenantId(tenantId);
        RoleResult roleResult = roleDao.queryRole(roleQuery);
        Map<String, Object> snapshot = new LinkedHashMap<>();
        if (roleResult == null) {
            return snapshot;
        }
        snapshot.put("name", roleResult.getName());
        snapshot.put("dataScope", roleResult.getDataScope());
        snapshot.put("status", roleResult.getStatus());
        snapshot.put("menuCheckStrictly", roleResult.getMenuCheckStrictly());
        List<Long> menuIds = roleMenuDao.queryMenuIdsByRoleId(roleId);
        List<Long> deptIds = roleDeptDao.queryDeptIdsByRoleId(roleId);
        List<Long> sortedMenuIds = menuIds == null ? List.of() : menuIds.stream().sorted().toList();
        List<Long> sortedDeptIds = deptIds == null ? List.of() : deptIds.stream().sorted().toList();
        snapshot.put("menuIds", sortedMenuIds);
        snapshot.put("deptIds", sortedDeptIds);
        return snapshot;
    }

    /**
     * 校验角色管理权限与角色归属，仅能操作本租户的角色
     * @param roleId 角色id
     * @return true 有权限，false 无权限或角色不存在
     */
    private boolean validateRoleManage(Long roleId) {
        if (!SessionHolder.isOrgAdmin()) {
            return false;
        }
        Long tenantId = SessionHolder.getCurrentTenantId();
        RoleQuery roleQuery = new RoleQuery();
        roleQuery.setId(roleId);
        roleQuery.setTenantId(tenantId);
        RoleResult roleResult = roleDao.queryRole(roleQuery);
        return roleResult != null;
    }
}
