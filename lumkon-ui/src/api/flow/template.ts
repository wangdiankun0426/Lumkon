/**
 * 流程模板接口
 * Flowable流程模板增删改查，字段对齐后端 FlowTemplateController
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 后端 BaseResult 公共审计字段，空值经 NON_NULL 序列化时省略
 */
interface BaseResultFields {
    /**
     * id
     */
    id?: number;

    /**
     * 创建人
     */
    createdBy?: number;

    /**
     * 创建人名称
     */
    createdByName?: string;

    /**
     * 创建时间，格式 yyyy-MM-dd HH:mm:ss
     */
    createdDt?: string;

    /**
     * 修改人
     */
    updatedBy?: number;

    /**
     * 修改人名称
     */
    updatedByName?: string;

    /**
     * 修改时间，格式 yyyy-MM-dd HH:mm:ss
     */
    updatedDt?: string;

    /**
     * 删除标记位
     */
    deleteFlag?: number;

    /**
     * 部门id
     */
    deptId?: number;

    /**
     * 租户id
     */
    tenantId?: number;
}

/**
 * 流程模板行数据，对齐后端 FlowTemplateResult，列表不含表单与流程图定义
 */
export interface FlowTemplateResult extends BaseResultFields {
    /**
     * 名称
     */
    name?: string;

    /**
     * 模板id，flowable流程定义key
     */
    processId?: string;

    /**
     * 表单id
     */
    formId?: number;

    /**
     * 表单版本id，仅展示详情返回
     */
    formRevId?: number;

    /**
     * 版本id
     */
    revId?: number;

    /**
     * 版本
     */
    revNum?: string;

    /**
     * 状态，-1已关闭 1已开启
     */
    status?: number;

    /**
     * 状态名称，仅分页列表返回
     */
    statusName?: string;

    /**
     * 流程类型
     */
    type?: number;

    /**
     * 流程类型名称，仅分页列表返回
     */
    typeName?: string;

    /**
     * 备注
     */
    remark?: string;

    /**
     * 表单json，仅展示详情返回
     */
    formJson?: string;

    /**
     * 流程图json，仅展示详情返回
     */
    bpmJson?: string;

    /**
     * 当前用户是否已收藏，仅分页列表返回
     */
    favorite?: boolean;
}

/**
 * 流程模板查询参数，对齐后端 FlowTemplateQuery 及父类 BaseQuery 可绑定字段
 */
export interface FlowTemplateQuery {
    /**
     * 模板id，详情查询必填
     */
    id?: number;

    /**
     * 名称，模糊查询
     */
    name?: string;

    /**
     * 模板id，flowable流程定义key
     */
    processId?: string;

    /**
     * 版本id
     */
    revId?: number;

    /**
     * 版本
     */
    revNum?: string;

    /**
     * 状态，-1已关闭 1已开启
     */
    status?: number;

    /**
     * 流程类型
     */
    type?: number;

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
 * 流程模板保存参数，对齐后端 FlowTemplateVO，修改时 id 与 formId 必填
 */
export interface FlowTemplateSaveParams {
    /**
     * 模板id
     */
    id?: number;

    /**
     * 名称，创建必填
     */
    name?: string;

    /**
     * 表单id
     */
    formId?: number;

    /**
     * 状态，-1已关闭 1已开启，创建时服务端强制关闭
     */
    status?: number;

    /**
     * 流程类型
     */
    type?: number;

    /**
     * 备注
     */
    remark?: string;
}

/**
 * 创建流程模板，新模板服务端置为已关闭
 * @param data 模板参数
 * @returns 无数据信封
 */
export function createTemplateAPI(data: FlowTemplateSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/flow/template/create',
        method: 'post',
        params: data
    });
}

/**
 * 分页查询流程模板
 * @param query 查询参数
 * @returns 模板分页信封
 */
export function pageTemplateListAPI(query: FlowTemplateQuery): Promise<ApiResult<PageData<FlowTemplateResult>> | undefined> {
    return request<PageData<FlowTemplateResult>>({
        url: '/flow/template/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 修改流程模板，查询参数绑定，后端要求同时携带 id 与 formId
 * @param data 模板参数
 * @returns 无数据信封
 */
export function updateTemplateAPI(data: FlowTemplateSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/flow/template/update',
        method: 'post',
        params: data
    });
}

/**
 * 删除流程模板，软删除
 * @param data 模板参数，仅 id 生效
 * @returns 无数据信封
 */
export function deleteTemplateAPI(data: FlowTemplateSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/flow/template/delete',
        method: 'post',
        params: data
    });
}

/**
 * 查询流程模板详情，不含名称补全与定义文本
 * @param query 查询参数，id 必填
 * @returns 模板详情信封
 */
export function queryTemplateDetailAPI(query: FlowTemplateQuery): Promise<ApiResult<FlowTemplateResult> | undefined> {
    return request<FlowTemplateResult>({
        url: '/flow/template/detail',
        method: 'get',
        params: query
    });
}

/**
 * 展示流程模板详情，含表单json与流程图json
 * @param query 查询参数，id 必填
 * @returns 模板展示详情信封
 */
export function showTemplateDetailAPI(query: FlowTemplateQuery): Promise<ApiResult<FlowTemplateResult> | undefined> {
    return request<FlowTemplateResult>({
        url: '/flow/template/showDetail',
        method: 'get',
        params: query
    });
}

/**
 * 流程模板收藏参数，对齐后端 FlowTemplateFavoriteVO
 */
export interface FlowTemplateFavoriteParams {
    /**
     * 流程模板id
     */
    templateId: number;
}

/**
 * 收藏流程模板，重复收藏幂等
 * @param data 收藏参数
 * @returns 无数据信封
 */
export function favoriteTemplateAPI(data: FlowTemplateFavoriteParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/flow/template/favorite',
        method: 'post',
        params: data
    });
}

/**
 * 取消收藏流程模板
 * @param data 收藏参数
 * @returns 无数据信封
 */
export function unfavoriteTemplateAPI(data: FlowTemplateFavoriteParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/flow/template/unfavorite',
        method: 'post',
        params: data
    });
}

/**
 * 查询当前用户收藏且已开启的流程模板列表
 * @returns 模板列表信封
 */
export function queryFavoriteTemplateListAPI(): Promise<ApiResult<FlowTemplateResult[]> | undefined> {
    return request<FlowTemplateResult[]>({
        url: '/flow/template/favoriteList',
        method: 'get'
    });
}
