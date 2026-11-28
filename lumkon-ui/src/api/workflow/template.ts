/**
 * 工作流模板接口
 * AI工作流模板增删改查与DSL导出导入，字段对齐后端 WorkflowController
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
 * 工作流模板行数据，对齐后端 WfTemplateResult，列表不含 formJson
 */
export interface WfTemplateResult extends BaseResultFields {
    /**
     * 工作流名称
     */
    name?: string;

    /**
     * 描述
     */
    description?: string;

    /**
     * 状态，-1关闭 1开启
     */
    status?: number;

    /**
     * 状态名称
     */
    statusName?: string;

    /**
     * 当前生效版本ID
     */
    revId?: number;

    /**
     * 当前生效版本号
     */
    revNum?: string;

    /**
     * 绑定输入表单ID
     */
    formId?: number;

    /**
     * 绑定表单版本ID，仅详情返回
     */
    formRevId?: number;

    /**
     * 绑定表单JSON定义，仅详情返回
     */
    formJson?: string;
}

/**
 * 工作流模板查询参数，对齐后端 WfTemplateQuery 及父类 BaseQuery 可绑定字段
 */
export interface WfTemplateQuery {
    /**
     * 模板id，详情与导出必填
     */
    id?: number;

    /**
     * 工作流名称
     */
    name?: string;

    /**
     * 状态，-1关闭 1开启
     */
    status?: number;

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
 * 工作流模板保存参数，对齐后端 WfTemplateVO，修改与删除时 id 必填
 */
export interface WfTemplateSaveParams {
    /**
     * 模板id
     */
    id?: number;

    /**
     * 工作流名称，创建必填
     */
    name?: string;

    /**
     * 描述
     */
    description?: string;

    /**
     * 状态，-1关闭 1开启，缺省服务端置关闭
     */
    status?: number;

    /**
     * 绑定输入表单ID
     */
    formId?: number;
}

/**
 * 工作流DSL导入参数，对齐后端 WfTemplateVO 的 dsl 字段
 */
export interface WfTemplateImportParams {
    /**
     * 导入的DSL文本
     */
    dsl: string;
}

/**
 * 创建工作流
 * @param data 模板参数
 * @returns 无数据信封
 */
export function createWorkflowAPI(data: WfTemplateSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/workflow/create',
        method: 'post',
        params: data
    });
}

/**
 * 分页查询工作流列表
 * @param query 查询参数
 * @returns 模板分页信封
 */
export function pageWorkflowListAPI(query: WfTemplateQuery): Promise<ApiResult<PageData<WfTemplateResult>> | undefined> {
    return request<PageData<WfTemplateResult>>({
        url: '/workflow/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 修改工作流
 * @param data 模板参数，id 必填
 * @returns 无数据信封
 */
export function updateWorkflowAPI(data: WfTemplateSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/workflow/update',
        method: 'post',
        params: data
    });
}

/**
 * 删除工作流，存在运行实例时后端拒绝
 * @param data 模板参数，仅 id 生效
 * @returns 无数据信封
 */
export function deleteWorkflowAPI(data: WfTemplateSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/workflow/delete',
        method: 'post',
        params: data
    });
}

/**
 * 查询工作流详情，含绑定表单定义
 * @param query 查询参数，id 必填
 * @returns 模板详情信封
 */
export function queryWorkflowDetailAPI(query: WfTemplateQuery): Promise<ApiResult<WfTemplateResult> | undefined> {
    return request<WfTemplateResult>({
        url: '/workflow/detail',
        method: 'get',
        params: query
    });
}

/**
 * 导出工作流DSL，返回值为YAML文本
 * @param query 查询参数，id 必填
 * @returns DSL文本信封
 */
export function exportWorkflowAPI(query: WfTemplateQuery): Promise<ApiResult<string> | undefined> {
    return request<string>({
        url: '/workflow/export',
        method: 'get',
        params: query
    });
}

/**
 * 导入工作流DSL新建模板，DSL为大文本走请求体防431，后端 @RequestBody 接收对象 {"dsl": "..."}
 * @param data 导入参数
 * @returns 无数据信封
 */
export function importWorkflowAPI(data: WfTemplateImportParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/workflow/import',
        method: 'post',
        // JSON请求体接口，保持原形状
        data: data
    });
}
