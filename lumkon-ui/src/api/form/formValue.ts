/**
 * 表单数据接口
 * 业务对象表单值保存与详情，字段对齐后端 FormValueController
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
 * 单条表单字段值，对齐后端 FormObjValueResult
 */
export interface FormObjValueResult extends BaseResultFields {
    /**
     * 对象id
     */
    objId?: number;

    /**
     * 表单id
     */
    formId?: number;

    /**
     * 类型
     */
    type?: string;

    /**
     * 字段code
     */
    code?: string;

    /**
     * 字段值
     */
    value?: string;

    /**
     * 字段值展示文本
     */
    showValue?: string;
}

/**
 * 表单数据详情，对齐后端 FormObjResult，无绑定记录时 data 缺省
 */
export interface FormObjResult extends BaseResultFields {
    /**
     * 对象id
     */
    objId?: number;

    /**
     * 表单id
     */
    formId?: number;

    /**
     * 表单版本id
     */
    formRevId?: number;

    /**
     * 表单值列表
     */
    values?: FormObjValueResult[];

    /**
     * 绑定版本的表单json
     */
    formJson?: string;
}

/**
 * 保存的单条字段值入参，对齐后端 FormObjValue，objId 与 formId 由服务端覆写
 */
export interface FormObjValueParams {
    /**
     * 对象id，服务端按顶层 objId 覆写
     */
    objId?: number;

    /**
     * 表单id，服务端按顶层 formId 覆写
     */
    formId?: number;

    /**
     * 类型
     */
    type?: string;

    /**
     * 字段code
     */
    code?: string;

    /**
     * 字段值
     */
    value?: string;

    /**
     * 字段值展示文本
     */
    showValue?: string;
}

/**
 * 表单数据保存参数，对齐后端 FormObjValueVO，objId 与 formId 必填
 */
export interface FormValueSaveParams {
    /**
     * 对象id
     */
    objId: number;

    /**
     * 表单id
     */
    formId: number;

    /**
     * 表单版本id，缺省取表单当前版本
     */
    formRevId?: number;

    /**
     * 表单值列表
     */
    values?: FormObjValueParams[];
}

/**
 * 表单数据详情查询参数，对齐后端 FormObjQuery，服务端要求 objId 必填
 */
export interface FormObjQuery {
    /**
     * 对象id
     */
    objId: number;

    /**
     * 表单id，服务端按绑定关系解析
     */
    formId?: number;
}

/**
 * 保存表单数据，values 为大文本走请求体，后端 @RequestBody 接收
 * @param data 保存参数
 * @returns 无数据信封
 */
export function saveFormValueAPI(data: FormValueSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/form/value/save',
        method: 'post',
        // 结构化字段值集合走请求体，保持原形状
        data
    });
}

/**
 * 查询表单数据
 * @param query 查询条件，objId 必填
 * @returns 表单数据详情信封
 */
export function detailFormValueAPI(query: FormObjQuery): Promise<ApiResult<FormObjResult> | undefined> {
    return request<FormObjResult>({
        url: '/form/value/detail',
        method: 'get',
        params: query
    });
}
