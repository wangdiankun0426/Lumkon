/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 厂商密钥接口，覆盖密钥分页检索、详情与增删改
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 厂商密钥行，对应后端 ProviderKeyResult
 */
export interface ProviderKeyRow {
    /**
     * 密钥id
     */
    id?: number;

    /**
     * 厂商id
     */
    providerId?: number;

    /**
     * 密钥末四位
     */
    keyLast4?: string;

    /**
     * 密钥掩码
     */
    keyMask?: string;

    /**
     * 状态
     */
    status?: number;

    /**
     * 冷却截止时间
     */
    cooldownUntil?: string;

    /**
     * 创建时间
     */
    createdDt?: string;

    /**
     * 修改时间
     */
    updatedDt?: string;
}

/**
 * 厂商密钥分页查询参数，对应后端 ProviderKeyQuery，附 BaseQuery 分页字段
 */
export interface ProviderKeyQuery {
    /**
     * 厂商id
     */
    providerId?: number;

    /**
     * 状态
     */
    status?: number;

    /**
     * 是否分页
     */
    page?: boolean;

    /**
     * 页码
     */
    pageNo?: number;

    /**
     * 每页数量
     */
    pageSize?: number;
}

/**
 * 厂商密钥详情查询参数，后端绑定 ProviderKeyQuery，仅消费 id
 */
export interface ProviderKeyDetailQuery {
    /**
     * 密钥id
     */
    id?: number;
}

/**
 * 厂商密钥创建/修改参数，对应后端 ProviderKeyVO，走请求体
 */
export interface ProviderKeySaveParams {
    /**
     * 密钥id，修改时必传
     */
    id?: number;

    /**
     * 厂商id
     */
    providerId?: number;

    /**
     * 厂商密钥，仅写入不回显
     */
    secretKey?: string;

    /**
     * 状态：1:启用，-1:禁用
     */
    status?: number;
}

/**
 * 厂商密钥删除参数，后端绑定 ProviderKeyVO，仅消费 id
 */
export interface ProviderKeyDeleteParams {
    /**
     * 密钥id
     */
    id?: number;
}

/**
 * 分页查询厂商密钥列表
 * @param query 查询参数
 * @returns 密钥分页数据
 */
export function pageProviderKeyListAPI(query: ProviderKeyQuery): Promise<ApiResult<PageData<ProviderKeyRow>> | undefined> {
    return request<PageData<ProviderKeyRow>>({
        url: '/llm/providerKey/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 查询厂商密钥详情
 * @param query 查询参数
 * @returns 密钥详情
 */
export function queryProviderKeyDetailAPI(query: ProviderKeyDetailQuery): Promise<ApiResult<ProviderKeyRow> | undefined> {
    return request<ProviderKeyRow>({
        url: '/llm/providerKey/detail',
        method: 'get',
        params: query
    });
}

/**
 * 创建厂商密钥
 * @param data 表单数据
 * @returns 仅状态信封
 */
export function createProviderKeyAPI(data: ProviderKeySaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/llm/providerKey/create',
        method: 'post',
        data: data
    });
}

/**
 * 修改厂商密钥
 * @param data 表单数据
 * @returns 仅状态信封
 */
export function updateProviderKeyAPI(data: ProviderKeySaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/llm/providerKey/update',
        method: 'post',
        data: data
    });
}

/**
 * 删除厂商密钥
 * @param query { id } 密钥id
 * @returns 仅状态信封
 */
export function deleteProviderKeyAPI(query: ProviderKeyDeleteParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/llm/providerKey/delete',
        method: 'post',
        params: query
    });
}
