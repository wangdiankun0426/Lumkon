/**
 * 工作流版本接口
 * 保存DAG定义生成新版本与查询版本详情，字段对齐后端 WorkflowVersionController
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult } from '@/types/api';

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
 * 工作流版本详情，对齐后端 WfTemplateVersionResult
 */
export interface WfTemplateVersionResult extends BaseResultFields {
    /**
     * 工作流模板ID
     */
    templateId?: number;

    /**
     * 版本序号，1开始递增
     */
    revCode?: number;

    /**
     * 版本号，形如 0.1
     */
    revNum?: string;

    /**
     * DAG图定义，节点与边的JSON文本
     */
    dagJson?: string;

    /**
     * 全局变量定义，JSON文本
     */
    globalVars?: string;
}

/**
 * 版本保存参数，对齐后端 WfTemplateVersionVO，templateId 必填
 */
export interface WfVersionSaveParams {
    /**
     * 工作流模板ID
     */
    templateId: number;

    /**
     * DAG图定义，节点与边的JSON文本
     */
    dagJson?: string;

    /**
     * 全局变量定义，JSON文本
     */
    globalVars?: string;
}

/**
 * 版本详情查询参数，对齐后端 WfTemplateVersionQuery，id 为版本行id必填
 */
export interface WfVersionQuery {
    /**
     * 版本行id
     */
    id: number;

    /**
     * 工作流模板ID
     */
    templateId?: number;
}

/**
 * 保存版本，dagJson 为大文本走请求体防431，后端 @RequestBody 接收
 * @param data 版本参数
 * @returns 无数据信封
 */
export function saveVersionAPI(data: WfVersionSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/workflow/version/saveVersion',
        method: 'post',
        // JSON请求体接口，保持原形状
        data: data
    });
}

/**
 * 查询版本详情
 * @param query 查询参数，id 必填
 * @returns 版本详情信封
 */
export function queryVersionDetailAPI(query: WfVersionQuery): Promise<ApiResult<WfTemplateVersionResult> | undefined> {
    return request<WfTemplateVersionResult>({
        url: '/workflow/version/detail',
        method: 'get',
        params: query
    });
}
