/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 模型接口，覆盖模型分页检索、详情与增删改
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 模型行，对应后端 ModelResult
 */
export interface ModelRow {
    /**
     * 模型id
     */
    id?: number;

    /**
     * 供应商id
     */
    providerId?: number;

    /**
     * 供应商名称
     */
    providerName?: string;

    /**
     * 模型类型：1语言，2向量，3排序
     */
    type?: number;

    /**
     * 模型类型名称
     */
    typeName?: string;

    /**
     * 模型名称
     */
    name?: string;

    /**
     * 模型描述
     */
    description?: string;

    /**
     * 备注
     */
    remark?: string;

    /**
     * 是否开启思考模式：1:开启，-1:不开启
     */
    enableThinking?: number;

    /**
     * 是否支持图片输入：1支持 -1不支持
     */
    supportVision?: number;

    /**
     * 温度参数，范围 0.0-2.0
     */
    temperature?: number;

    /**
     * 模型调用超时毫秒
     */
    timeoutMs?: number;

    /**
     * 额外重试次数
     */
    maxRetries?: number;

    /**
     * 模型上下文窗口token数
     */
    contextLength?: number;

    /**
     * 降级模型id列表，逗号分隔，按序尝试
     */
    fallbackModelIds?: string;

    /**
     * 输入单价 元/百万token
     */
    inputPrice?: number;

    /**
     * 输出单价 元/百万token
     */
    outputPrice?: number;

    /**
     * 缓存输入单价 元/百万token
     */
    cacheInputPrice?: number;

    /**
     * 状态：1:已开启，-1:已关闭
     */
    status?: number;

    /**
     * 状态名称
     */
    statusName?: string;

    /**
     * 默认模型选取权重
     */
    weight?: number;

    /**
     * 健康状态：1正常 2异常
     */
    healthStatus?: number;

    /**
     * 健康状态名称
     */
    healthStatusName?: string;

    /**
     * 最近探活失败时间
     */
    lastFailDt?: string;

    /**
     * 创建时间
     */
    createdDt?: string;
}

/**
 * 模型分页查询参数，对应后端 ModelQuery，附 BaseQuery 分页字段
 */
export interface ModelQuery {
    /**
     * 供应商id
     */
    providerId?: number;

    /**
     * 模型类型：1语言，2向量，3排序
     */
    type?: number;

    /**
     * 模型名称，模糊匹配
     */
    name?: string;

    /**
     * 状态：1:已开启，-1:已关闭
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
 * 模型详情查询参数，后端绑定 ModelQuery，仅消费 id
 */
export interface ModelDetailQuery {
    /**
     * 模型id
     */
    id?: number;
}

/**
 * 模型创建/修改参数，对应后端 ModelVO
 */
export interface ModelSaveParams {
    /**
     * 模型id，修改时必传
     */
    id?: number;

    /**
     * 供应商id
     */
    providerId?: number;

    /**
     * 模型类型：1语言，2向量，3排序
     */
    type?: number;

    /**
     * 模型名称
     */
    name?: string;

    /**
     * 模型描述
     */
    description?: string;

    /**
     * 备注
     */
    remark?: string;

    /**
     * 是否开启思考模式：1:开启，-1:不开启
     */
    enableThinking?: number;

    /**
     * 是否支持图片输入：1支持 -1不支持
     */
    supportVision?: number;

    /**
     * 温度参数，范围 0.0-2.0
     */
    temperature?: number;

    /**
     * 模型调用超时毫秒
     */
    timeoutMs?: number;

    /**
     * 额外重试次数
     */
    maxRetries?: number;

    /**
     * 模型上下文窗口token数
     */
    contextLength?: number;

    /**
     * 降级模型id列表，逗号分隔，按序尝试
     */
    fallbackModelIds?: string;

    /**
     * 输入单价 元/百万token
     */
    inputPrice?: number;

    /**
     * 输出单价 元/百万token
     */
    outputPrice?: number;

    /**
     * 缓存输入单价 元/百万token
     */
    cacheInputPrice?: number;

    /**
     * 状态：1:已开启，-1:已关闭
     */
    status?: number;

    /**
     * 默认模型选取权重
     */
    weight?: number;
}

/**
 * 创建模型
 * @param data 模型信息
 * @returns 仅状态信封
 */
export function createModelAPI(data: ModelSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/llm/model/create',
        method: 'post',
        params: data
    });
}

/**
 * 分页查询模型
 * @param query 查询参数
 * @returns 模型分页数据
 */
export function pageModelListAPI(query: ModelQuery): Promise<ApiResult<PageData<ModelRow>> | undefined> {
    return request<PageData<ModelRow>>({
        url: '/llm/model/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 修改模型
 * @param data 模型信息
 * @returns 仅状态信封
 */
export function updateModelAPI(data: ModelSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/llm/model/update',
        method: 'post',
        params: data
    });
}

/**
 * 删除模型
 * @param data { id } 模型id
 * @returns 仅状态信封
 */
export function deleteModelAPI(data: ModelDetailQuery): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/llm/model/delete',
        method: 'post',
        params: data
    });
}

/**
 * 查询模型详情
 * @param query { id } 模型id
 * @returns 模型详情
 */
export function queryModelDetailAPI(query: ModelDetailQuery): Promise<ApiResult<ModelRow> | undefined> {
    return request<ModelRow>({
        url: '/llm/model/detail',
        method: 'get',
        params: query
    });
}
