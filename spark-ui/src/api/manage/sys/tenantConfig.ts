/**
 * 租户配置接口，覆盖配置增删改查与密码长度规则
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 租户配置查询参数，对齐后端 TenantConfigQuery
 */
export interface TenantConfigQuery {
    /**
     * 配置id
     */
    id?: number;

    /**
     * 配置名称
     */
    name?: string;

    /**
     * 配置键
     */
    key?: string;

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
 * 租户配置表单参数，对齐后端 TenantConfigVO
 */
export interface TenantConfigForm {
    /**
     * 配置id，修改与删除时必填
     */
    id?: number;

    /**
     * 配置名称
     */
    name?: string;

    /**
     * 配置键
     */
    key?: string;

    /**
     * 配置值
     */
    value?: string;
}

/**
 * 租户配置数据行，对齐后端 TenantConfigResult
 */
export interface TenantConfigRow {
    /**
     * 配置id
     */
    id: number;

    /**
     * 配置名称
     */
    name?: string;

    /**
     * 配置键
     */
    key?: string;

    /**
     * 配置值
     */
    value?: string;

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
 * 密码长度规则，对齐后端 PasswordRuleResult
 */
export interface PasswordRuleResult {
    /**
     * 密码最小长度
     */
    minLength: number;

    /**
     * 密码最大长度
     */
    maxLength: number;
}

/**
 * 创建租户配置
 * @param data 租户配置表单数据
 * @returns 仅状态信封
 */
export function createTenantConfigAPI(data: TenantConfigForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/tenant/config/create',
        method: 'post',
        params: data
    });
}

/**
 * 分页查询租户配置列表
 * @param query 查询参数
 * @returns 租户配置分页数据
 */
export function pageTenantConfigListAPI(query: TenantConfigQuery): Promise<ApiResult<PageData<TenantConfigRow>> | undefined> {
    return request<PageData<TenantConfigRow>>({
        url: '/sys/tenant/config/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 修改租户配置
 * @param data 租户配置表单数据，含配置 id
 * @returns 仅状态信封
 */
export function updateTenantConfigAPI(data: TenantConfigForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/tenant/config/update',
        method: 'post',
        params: data
    });
}

/**
 * 删除租户配置
 * @param data 删除参数，含配置 id
 * @returns 仅状态信封
 */
export function deleteTenantConfigAPI(data: TenantConfigForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/tenant/config/delete',
        method: 'post',
        params: data
    });
}

/**
 * 查询当前租户密码长度规则
 * @returns 密码长度上下限
 */
export function getPasswordRuleAPI(): Promise<ApiResult<PasswordRuleResult> | undefined> {
    return request<PasswordRuleResult>({
        url: '/sys/tenant/config/passwordRule',
        method: 'get'
    });
}
