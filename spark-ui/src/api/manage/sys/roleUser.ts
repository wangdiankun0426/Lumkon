/**
 * 角色成员接口，覆盖角色用户添加、移除与分页查询
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 角色成员查询参数，对齐后端 RoleUserQuery
 */
export interface RoleUserQuery {
    /**
     * 角色id
     */
    roleId?: number;

    /**
     * 角色id集合，逗号分隔串
     */
    roleIds?: string;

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
 * 角色成员操作参数，对齐后端 RoleUserVO，批量用户以逗号分隔串传递
 */
export interface RoleUserForm {
    /**
     * 角色id
     */
    roleId?: number;

    /**
     * 用户id，移除单个成员时必填
     */
    userId?: number;

    /**
     * 用户id集合，逗号分隔串，批量添加时必填
     */
    userIds?: string;
}

/**
 * 角色成员数据行，对齐后端 RoleUserResult
 */
export interface RoleUserRow {
    /**
     * 关系记录id
     */
    id: number;

    /**
     * 角色id
     */
    roleId?: number;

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
     * 加入时间
     */
    createdDt?: string;
}

/**
 * 添加用户到角色
 * @param data 添加参数，roleId 与逗号分隔的 userIds
 * @returns 仅状态信封
 */
export function addUserAPI(data: RoleUserForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/role/user/add',
        method: 'post',
        params: data
    });
}

/**
 * 分页查询角色已添加用户列表
 * @param query 查询参数，含 roleId
 * @returns 角色成员分页数据
 */
export function pageRoleUserListAPI(query: RoleUserQuery): Promise<ApiResult<PageData<RoleUserRow>> | undefined> {
    return request<PageData<RoleUserRow>>({
        url: '/sys/role/user/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 从角色移除用户
 * @param data 移除参数，roleId 与 userId
 * @returns 仅状态信封
 */
export function removeUserAPI(data: RoleUserForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/role/user/remove',
        method: 'post',
        params: data
    });
}
