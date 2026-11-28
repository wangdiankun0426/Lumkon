/**
 * 角色管理接口，覆盖角色增删改查与详情
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 角色查询参数，对齐后端 RoleQuery
 */
export interface RoleQuery {
    /**
     * 角色id，详情查询必填
     */
    id?: number;

    /**
     * 角色id集合，逗号分隔串
     */
    ids?: string;

    /**
     * 状态，1 启用 0 停用
     */
    status?: number;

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
 * 角色表单参数，对齐后端 RoleVO，集合字段以逗号分隔串传递
 */
export interface RoleForm {
    /**
     * 角色id，修改与删除时必填
     */
    id?: number;

    /**
     * 角色名称
     */
    name?: string;

    /**
     * 数据范围档位，1 仅本人 2 仅本部门 3 本部门及以下 4 所有数据 5 自定义
     */
    dataScope?: number;

    /**
     * 状态，1 启用 0 停用
     */
    status?: number;

    /**
     * 授权菜单id集合，逗号分隔串
     */
    menuIds?: string;

    /**
     * 自定义数据范围部门id集合，逗号分隔串
     */
    deptIds?: string;

    /**
     * 菜单父子联动，1 联动 0 独立
     */
    menuCheckStrictly?: number;
}

/**
 * 角色数据行，对齐后端 RoleResult
 */
export interface RoleRow {
    /**
     * 角色id
     */
    id: number;

    /**
     * 角色名称
     */
    name?: string;

    /**
     * 数据范围档位
     */
    dataScope?: number;

    /**
     * 数据范围名称
     */
    dataScopeName?: string;

    /**
     * 菜单父子联动，1 联动 0 独立
     */
    menuCheckStrictly?: number;

    /**
     * 授权菜单id集合
     */
    menuIds?: number[];

    /**
     * 自定义数据范围部门id集合
     */
    deptIds?: number[];

    /**
     * 状态，1 启用 0 停用
     */
    status?: number;

    /**
     * 状态名称
     */
    statusName?: string;

    /**
     * 创建人名称
     */
    createdByName?: string;

    /**
     * 创建时间
     */
    createdDt?: string;
}

/**
 * 创建角色
 * @param data 角色表单参数
 * @returns 仅状态信封
 */
export function createRoleAPI(data: RoleForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/role/create',
        method: 'post',
        params: data
    });
}

/**
 * 分页查询角色列表
 * @param query 查询参数
 * @returns 角色分页数据
 */
export function pageRoleListAPI(query: RoleQuery): Promise<ApiResult<PageData<RoleRow>> | undefined> {
    return request<PageData<RoleRow>>({
        url: '/sys/role/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 查询角色详情
 * @param query 查询参数，含角色 id
 * @returns 角色详情
 */
export function detailRoleAPI(query: RoleQuery): Promise<ApiResult<RoleRow> | undefined> {
    return request<RoleRow>({
        url: '/sys/role/detail',
        method: 'get',
        params: query
    });
}

/**
 * 修改角色
 * @param data 角色表单参数，含角色 id
 * @returns 仅状态信封
 */
export function updateRoleAPI(data: RoleForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/role/update',
        method: 'post',
        params: data
    });
}

/**
 * 删除角色
 * @param data 删除参数，含角色 id
 * @returns 仅状态信封
 */
export function deleteRoleAPI(data: RoleForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/role/delete',
        method: 'post',
        params: data
    });
}
