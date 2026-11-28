/**
 * 任务模板接口
 * 任务模板与其参数定义的增删改查，字段对齐后端 TaskTemplateController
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
 * 任务模板行数据，对齐后端 TaskTemplateResult
 */
export interface TaskTemplateResult extends BaseResultFields {
    /**
     * 任务名称
     */
    name?: string;

    /**
     * 任务类型
     */
    taskType?: number;

    /**
     * 任务类型名称
     */
    taskTypeName?: string;

    /**
     * 备注
     */
    remark?: string;
}

/**
 * 任务模板参数行数据，对齐后端 TaskTemplateParamResult
 */
export interface TaskTemplateParamResult extends BaseResultFields {
    /**
     * 模板id
     */
    templateId?: number;

    /**
     * 参数名称
     */
    name?: string;

    /**
     * 参数编码
     */
    code?: string;

    /**
     * 参数类型
     */
    type?: number;

    /**
     * 参数类型名称
     */
    typeName?: string;
}

/**
 * 任务模板查询参数，对齐后端 TaskTemplateQuery 及父类 BaseQuery 可绑定字段
 */
export interface TaskTemplateQuery {
    /**
     * 任务名称
     */
    name?: string;

    /**
     * 任务类型
     */
    taskType?: number;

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
 * 任务模板保存参数，对齐后端 TaskTemplateVO，修改与删除时 id 必填
 */
export interface TaskTemplateSaveParams {
    /**
     * 模板id
     */
    id?: number;

    /**
     * 任务名称
     */
    name?: string;

    /**
     * 任务类型
     */
    taskType?: number;

    /**
     * 备注
     */
    remark?: string;
}

/**
 * 任务模板参数查询参数，对齐后端 TaskTemplateParamQuery
 */
export interface TaskTemplateParamQuery {
    /**
     * 模板id
     */
    templateId: number;
}

/**
 * 任务模板参数保存参数，对齐后端 TaskTemplateParamVO，修改与删除时 id 必填
 */
export interface TaskTemplateParamSaveParams {
    /**
     * 参数行id
     */
    id?: number;

    /**
     * 模板id
     */
    templateId?: number;

    /**
     * 参数名称
     */
    name?: string;

    /**
     * 参数编码
     */
    code?: string;

    /**
     * 参数类型
     */
    type?: number;
}

/**
 * 分页查询任务模板列表
 * @param query 查询参数
 * @returns 任务模板分页信封
 */
export function pageTaskTemplateListAPI(query: TaskTemplateQuery): Promise<ApiResult<PageData<TaskTemplateResult>> | undefined> {
    return request<PageData<TaskTemplateResult>>({
        url: '/task/template/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 创建任务模板
 * @param data 表单数据
 * @returns 无数据信封
 */
export function createTaskTemplateAPI(data: TaskTemplateSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/task/template/create',
        method: 'post',
        params: data
    });
}

/**
 * 修改任务模板
 * @param data 表单数据，id 必填
 * @returns 无数据信封
 */
export function updateTaskTemplateAPI(data: TaskTemplateSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/task/template/update',
        method: 'post',
        params: data
    });
}

/**
 * 删除任务模板
 * @param data 表单数据，仅 id 生效
 * @returns 无数据信封
 */
export function deleteTaskTemplateAPI(data: TaskTemplateSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/task/template/delete',
        method: 'post',
        params: data
    });
}

/**
 * 查询任务模板参数列表
 * @param query 查询参数，templateId 必填
 * @returns 参数列表信封
 */
export function listTaskTemplateParamAPI(query: TaskTemplateParamQuery): Promise<ApiResult<TaskTemplateParamResult[]> | undefined> {
    return request<TaskTemplateParamResult[]>({
        url: '/task/template/param/list',
        method: 'get',
        params: query
    });
}

/**
 * 创建任务模板参数
 * @param data 表单数据
 * @returns 无数据信封
 */
export function createTaskTemplateParamAPI(data: TaskTemplateParamSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/task/template/param/create',
        method: 'post',
        params: data
    });
}

/**
 * 修改任务模板参数
 * @param data 表单数据，id 必填
 * @returns 无数据信封
 */
export function updateTaskTemplateParamAPI(data: TaskTemplateParamSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/task/template/param/update',
        method: 'post',
        params: data
    });
}

/**
 * 删除任务模板参数
 * @param data 表单数据，仅 id 生效
 * @returns 无数据信封
 */
export function deleteTaskTemplateParamAPI(data: TaskTemplateParamSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/task/template/param/delete',
        method: 'post',
        params: data
    });
}
