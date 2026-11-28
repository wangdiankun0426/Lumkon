/**
 * 租户成员接口，覆盖成员添加、移除、角色修改与分页查询
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 租户成员查询参数，对齐后端 TenantUserQuery
 */
export interface TenantUserQuery {
    /**
     * 租户id
     */
    tenantId?: number;

    /**
     * 用户id
     */
    userId?: number;

    /**
     * 用户id集合，逗号分隔串
     */
    userIds?: string;

    /**
     * 是否分页，false 查全量
     */
    page?: boolean;

    /**
     * 页码
     */
    pageNo?: number;

    /**
     * 每页条数
     */
    pageSize?: number;
}

/**
 * 租户成员操作参数，对齐后端 TenantUserVO，批量用户以逗号分隔串传递
 */
export interface TenantUserForm {
    /**
     * 租户id
     */
    tenantId?: number;

    /**
     * 用户id，移除与修改角色时必填
     */
    userId?: number;

    /**
     * 用户id集合，逗号分隔串，批量添加时必填
     */
    userIds?: string;

    /**
     * 角色类型位值，组织管理员含 2 位
     */
    roleType?: number;

    /**
     * 归属部门id
     */
    deptId?: number;
}

/**
 * 租户成员数据行，对齐后端 TenantUserResult
 */
export interface TenantUserRow {
    /**
     * 关系记录id
     */
    id: number;

    /**
     * 租户id
     */
    tenantId?: number;

    /**
     * 用户id
     */
    userId?: number;

    /**
     * 用户姓名
     */
    userName?: string;

    /**
     * 登录名
     */
    loginName?: string;

    /**
     * 角色类型位值
     */
    roleType?: number;

    /**
     * 角色类型名称
     */
    roleTypeName?: string;

    /**
     * 归属部门id
     */
    deptId?: number;

    /**
     * 加入时间
     */
    createdDt?: string;
}

/**
 * 添加用户到租户
 * @param data 添加参数，tenantId 与逗号分隔的 userIds
 * @returns 新建关系记录id
 */
export function addTenantUserAPI(data: TenantUserForm): Promise<ApiResult<number> | undefined> {
    return request<number>({
        url: '/sys/tenant/user/add',
        method: 'post',
        params: data
    });
}

/**
 * 分页查询租户用户列表
 * @param query 查询参数，含 tenantId
 * @returns 租户成员分页数据
 */
export function pageTenantUserListAPI(query: TenantUserQuery): Promise<ApiResult<PageData<TenantUserRow>> | undefined> {
    return request<PageData<TenantUserRow>>({
        url: '/sys/tenant/user/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 从租户移除用户
 * @param data 移除参数，userId 定位成员
 * @returns 仅状态信封
 */
export function removeTenantUserAPI(data: TenantUserForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/tenant/user/remove',
        method: 'post',
        params: data
    });
}

/**
 * 修改租户用户，设置或取消组织管理员
 * @param data 修改参数，tenantId、userId 与 roleType
 * @returns 仅状态信封
 */
export function updateTenantUserAPI(data: TenantUserForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/tenant/user/update',
        method: 'post',
        params: data
    });
}
