/**
 * 租户管理接口，覆盖租户增删改查与菜单授权
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 租户查询参数，对齐后端 TenantQuery
 */
export interface TenantQuery {
    /**
     * 租户id
     */
    id?: number;

    /**
     * 租户id集合，逗号分隔串
     */
    ids?: string;

    /**
     * 租户名称
     */
    name?: string;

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
 * 租户表单参数，对齐后端 TenantVO
 */
export interface TenantForm {
    /**
     * 租户id，修改与删除时必填
     */
    id?: number;

    /**
     * 租户名称
     */
    name?: string;

    /**
     * 状态，1 启用 0 停用
     */
    status?: number;

    /**
     * 服务截止时间
     */
    deadline?: string;

    /**
     * 账号数量上限
     */
    accountCount?: number;

    /**
     * 授权菜单id集合，逗号分隔串，保存菜单授权时必填
     */
    menuIds?: string;
}

/**
 * 租户菜单授权查询参数，按租户 id 查询
 */
export interface TenantMenuQuery {
    /**
     * 租户id
     */
    id: number;
}

/**
 * 租户菜单授权保存参数，菜单 id 以逗号分隔串传递
 */
export interface TenantMenuSaveForm {
    /**
     * 租户id
     */
    id: number;

    /**
     * 授权菜单id集合，逗号分隔串
     */
    menuIds: string;
}

/**
 * 租户数据行，对齐后端 TenantResult
 */
export interface TenantRow {
    /**
     * 租户id
     */
    id: number;

    /**
     * 租户名称
     */
    name?: string;

    /**
     * 状态，1 启用 0 停用
     */
    status?: number;

    /**
     * 状态名称
     */
    statusName?: string;

    /**
     * 服务截止时间
     */
    deadline?: string;

    /**
     * 账号数量
     */
    accountCount?: number;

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
 * 创建租户
 * @param data 租户表单数据
 * @returns 仅状态信封
 */
export function createTenantAPI(data: TenantForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/tenant/create',
        method: 'post',
        params: data
    });
}

/**
 * 分页查询租户列表
 * @param query 查询参数
 * @returns 租户分页数据
 */
export function pageTenantListAPI(query: TenantQuery): Promise<ApiResult<PageData<TenantRow>> | undefined> {
    return request<PageData<TenantRow>>({
        url: '/sys/tenant/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 修改租户
 * @param data 租户表单数据，含租户 id
 * @returns 仅状态信封
 */
export function updateTenantAPI(data: TenantForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/tenant/update',
        method: 'post',
        params: data
    });
}

/**
 * 删除租户
 * @param data 删除参数，含租户 id
 * @returns 仅状态信封
 */
export function deleteTenantAPI(data: TenantForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/tenant/delete',
        method: 'post',
        params: data
    });
}

/**
 * 查询租户已授权的菜单id集合
 * @param query 查询参数，含租户 id
 * @returns 菜单id数组
 */
export function queryTenantMenuIdsAPI(query: TenantMenuQuery): Promise<ApiResult<number[]> | undefined> {
    return request<number[]>({
        url: '/sys/tenant/menuIds',
        method: 'get',
        params: query
    });
}

/**
 * 保存租户菜单授权
 * @param data 授权参数，租户 id 与逗号分隔菜单 id 串
 * @returns 仅状态信封
 */
export function saveTenantMenusAPI(data: TenantMenuSaveForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/tenant/saveMenu',
        method: 'post',
        params: data
    });
}
