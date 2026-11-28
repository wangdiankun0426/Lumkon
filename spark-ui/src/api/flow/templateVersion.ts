/**
 * 流程模板版本接口
 * 流程版本创建与详情，字段对齐后端 FlowTemplateVersionController
 * 注意：后端仅暴露 create 与 detail，分页修改删除三个历史接口调用会404，暂按原形状保留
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
 * 流程模板版本行数据，对齐后端 FlowTemplateVersionResult，bpmPath 服务端置空不返回
 */
export interface FlowTemplateVersionResult extends BaseResultFields {
    /**
     * 模板id
     */
    templateId?: number;

    /**
     * 版本号
     */
    revNum?: string;

    /**
     * 模板id，flowable流程定义key
     */
    processId?: string;

    /**
     * bpm json文件保存路径，详情接口置空
     */
    bpmPath?: string;

    /**
     * bpm json文件内容，详情接口从文件读取
     */
    bpmJson?: string;

    /**
     * 表单id，详情接口取自模板
     */
    formId?: number;
}

/**
 * 流程模板版本创建入参，对齐后端 FlowTemplateVersionVO，后端 @RequestBody 接收
 */
export interface FlowTemplateVersionCreateParams {
    /**
     * 模板id
     */
    templateId: number;

    /**
     * flowable设计器导出的流程定义json
     */
    bpmJson: string;
}

/**
 * 流程模板版本查询参数，对齐后端 FlowTemplateVersionQuery，详情要求 id 必填
 */
export interface FlowTemplateVersionQuery {
    /**
     * 版本行id
     */
    id: number;

    /**
     * 模板id
     */
    templateId?: number;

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
 * 流程模板版本保存参数，对齐后端 FlowTemplateVersionVO
 */
export interface FlowTemplateVersionSaveParams {
    /**
     * 版本行id
     */
    id?: number;

    /**
     * 模板id
     */
    templateId?: number;

    /**
     * flowable设计器导出的流程定义json
     */
    bpmJson?: string;
}

/**
 * 创建流程模板版本，bpmJson 为大文本走请求体防431，后端 @RequestBody 接收
 * @param data 版本参数
 * @returns 无数据信封
 */
export function createTemplateVersionAPI(data: FlowTemplateVersionCreateParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/flow/template/version/create',
        method: 'post',
        // JSON请求体接口，保持原形状
        data
    });
}

/**
 * 分页查询流程模板版本，后端未提供该端点，保留原形状
 * @param query 查询参数
 * @returns 版本分页信封
 */
export function pageTemplateVersionListAPI(query: FlowTemplateVersionQuery): Promise<ApiResult<PageData<FlowTemplateVersionResult>> | undefined> {
    return request<PageData<FlowTemplateVersionResult>>({
        url: '/flow/template/version/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 修改流程模板版本，后端未提供该端点，保留原形状
 * @param data 版本参数
 * @returns 无数据信封
 */
export function updateTemplateVersionAPI(data: FlowTemplateVersionSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/flow/template/version/update',
        method: 'post',
        params: data
    });
}

/**
 * 删除流程模板版本，后端未提供该端点，保留原形状
 * @param data 版本参数
 * @returns 无数据信封
 */
export function deleteTemplateVersionAPI(data: FlowTemplateVersionSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/flow/template/version/delete',
        method: 'post',
        params: data
    });
}

/**
 * 查询流程模板版本详情，含从文件读取的 bpmJson
 * @param query 查询参数，id 必填
 * @returns 版本详情信封
 */
export function queryTemplateVersionDetailAPI(query: FlowTemplateVersionQuery): Promise<ApiResult<FlowTemplateVersionResult> | undefined> {
    return request<FlowTemplateVersionResult>({
        url: '/flow/template/version/detail',
        method: 'get',
        params: query
    });
}
