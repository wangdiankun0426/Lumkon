/**
 * 我的租户接口，覆盖可切换租户列表与租户切换
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult } from '@/types/api';

/**
 * 租户数据行，对齐后端 TenantResult 中我的租户消费字段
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
}

/**
 * 切换租户参数，按租户 id 生效
 */
export interface SwitchTenantForm {
    /**
     * 目标租户id
     */
    id: number;
}

/**
 * 查询当前用户已加入且可用的租户列表
 * @returns 租户数组
 */
export function queryMyTenantListAPI(): Promise<ApiResult<TenantRow[]> | undefined> {
    return request<TenantRow[]>({
        url: '/sys/tenant/user/myList',
        method: 'get'
    });
}

/**
 * 切换当前用户默认租户
 * @param data 租户参数，含目标租户 id
 * @returns 仅状态信封
 */
export function switchTenantAPI(data: SwitchTenantForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/tenant/user/switch',
        method: 'post',
        params: data
    });
}
