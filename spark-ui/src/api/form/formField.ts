/**
 * 表单字段接口
 * 查询表单版本下的字段定义，字段对齐后端 FormFieldController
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
 * 表单字段行数据，对齐后端 FormFieldResult
 */
export interface FormFieldResult extends BaseResultFields {
    /**
     * 表单id
     */
    formId?: number;

    /**
     * 版本id
     */
    revId?: number;

    /**
     * 字段标题
     */
    label?: string;

    /**
     * 字段名
     */
    code?: string;

    /**
     * 字段类型
     */
    type?: string;
}

/**
 * 表单字段查询参数，对齐后端 FormFieldQuery，服务端要求 formId 必填
 */
export interface FormFieldQuery {
    /**
     * 表单id
     */
    formId: number;

    /**
     * 表单版本id，缺省取表单当前版本
     */
    revId?: number;

    /**
     * 字段编码
     */
    code?: string;

    /**
     * 字段编码集合
     */
    codes?: string[];
}

/**
 * 查询表单字段列表
 * @param query 查询条件，formId 必填
 * @returns 字段列表信封
 */
export function queryFormFieldListAPI(query: FormFieldQuery): Promise<ApiResult<FormFieldResult[]> | undefined> {
    return request<FormFieldResult[]>({
        url: '/form/field/list',
        method: 'get',
        params: query
    });
}
