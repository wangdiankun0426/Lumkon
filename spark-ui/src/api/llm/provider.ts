/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 模型厂商接口，覆盖厂商分页检索、详情与增删改
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 厂商行，对应后端 ProviderResult
 */
export interface ProviderRow {
    /**
     * 厂商id
     */
    id?: number;

    /**
     * 厂商名称
     */
    name?: string;

    /**
     * 厂商图标
     */
    icon?: string;

    /**
     * API地址
     */
    apiUrl?: string;

    /**
     * 厂商描述
     */
    description?: string;

    /**
     * 备注
     */
    remark?: string;

    /**
     * 排序
     */
    orderNum?: number;

    /**
     * 熔断状态值
     */
    circuitState?: number;

    /**
     * 熔断状态名称
     */
    circuitStateName?: string;

    /**
     * 创建时间
     */
    createdDt?: string;
}

/**
 * 厂商分页查询参数，对应后端 ProviderQuery，附 BaseQuery 分页字段
 */
export interface ProviderQuery {
    /**
     * 厂商名称，模糊匹配
     */
    name?: string;

    /**
     * API地址
     */
    apiUrl?: string;

    /**
     * 排序
     */
    orderNum?: number;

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
 * 厂商详情查询参数，后端绑定 ProviderQuery，仅消费 id
 */
export interface ProviderDetailQuery {
    /**
     * 厂商id
     */
    id?: number;
}

/**
 * 厂商创建/修改参数，对应后端 ProviderVO，走请求体
 */
export interface ProviderSaveParams {
    /**
     * 厂商id，修改时必传
     */
    id?: number;

    /**
     * 厂商名称
     */
    name?: string;

    /**
     * 厂商图标
     */
    icon?: string;

    /**
     * API地址
     */
    apiUrl?: string;

    /**
     * 厂商密钥，仅写入不回显
     */
    secretKey?: string;

    /**
     * 厂商描述
     */
    description?: string;

    /**
     * 备注
     */
    remark?: string;

    /**
     * 排序
     */
    orderNum?: number;
}

/**
 * 厂商删除参数，后端绑定 ProviderVO，仅消费 id
 */
export interface ProviderDeleteParams {
    /**
     * 厂商id
     */
    id?: number;
}

/**
 * 创建厂商
 * @param data 厂商信息
 * @returns 仅状态信封
 */
export function createProviderAPI(data: ProviderSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/llm/provider/create',
        method: 'post',
        data: data
    });
}

/**
 * 分页查询厂商
 * @param query 查询参数
 * @returns 厂商分页数据
 */
export function pageProviderListAPI(query: ProviderQuery): Promise<ApiResult<PageData<ProviderRow>> | undefined> {
    return request<PageData<ProviderRow>>({
        url: '/llm/provider/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 修改厂商
 * @param data 厂商信息
 * @returns 仅状态信封
 */
export function updateProviderAPI(data: ProviderSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/llm/provider/update',
        method: 'post',
        data: data
    });
}

/**
 * 删除厂商
 * @param data { id } 厂商id
 * @returns 仅状态信封
 */
export function deleteProviderAPI(data: ProviderDeleteParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/llm/provider/delete',
        method: 'post',
        params: data
    });
}

/**
 * 查询厂商详情
 * @param query { id } 厂商id
 * @returns 厂商详情
 */
export function queryProviderDetailAPI(query: ProviderDetailQuery): Promise<ApiResult<ProviderRow> | undefined> {
    return request<ProviderRow>({
        url: '/llm/provider/detail',
        method: 'get',
        params: query
    });
}
