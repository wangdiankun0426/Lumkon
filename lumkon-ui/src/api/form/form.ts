/**
 * 表单模板接口
 * 表单增删改查、列表与表单json读写，字段对齐后端 FormController
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 后端 BaseEntity 公共审计字段，空值经 NON_NULL 序列化时省略
 */
interface BaseEntityFields {
    /**
     * id
     */
    id?: number;

    /**
     * 创建人
     */
    createdBy?: number;

    /**
     * 创建时间，格式 yyyy-MM-dd HH:mm:ss
     */
    createdDt?: string;

    /**
     * 修改人
     */
    updatedBy?: number;

    /**
     * 修改时间，格式 yyyy-MM-dd HH:mm:ss
     */
    updatedDt?: string;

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
 * 后端 BaseResult 公共字段，含审计与名称补全字段
 */
interface BaseResultFields extends BaseEntityFields {
    /**
     * 创建人名称
     */
    createdByName?: string;

    /**
     * 修改人名称
     */
    updatedByName?: string;

    /**
     * 删除标记位
     */
    deleteFlag?: number;
}

/**
 * 创建表单返回的实体，对齐后端 Form
 */
export interface FormInfo extends BaseEntityFields {
    /**
     * 类型，0未知 1普通 2流程 3元数据 4workflow
     */
    type?: number;

    /**
     * 名称
     */
    name?: string;

    /**
     * 备注
     */
    remark?: string;

    /**
     * 当前版本id
     */
    revId?: number;

    /**
     * 当前版本号
     */
    revNum?: string;

    /**
     * 排序号
     */
    orderNum?: number;
}

/**
 * 表单行数据，对齐后端 FormResult
 */
export interface FormResult extends BaseResultFields {
    /**
     * 名称
     */
    name?: string;

    /**
     * 备注
     */
    remark?: string;

    /**
     * 当前版本id
     */
    revId?: number;

    /**
     * 当前版本号
     */
    revNum?: string;

    /**
     * 排序号
     */
    orderNum?: number;

    /**
     * 类型，0未知 1普通 2流程 3元数据 4workflow
     */
    type?: number;

    /**
     * 类型名称
     */
    typeName?: string;
}

/**
 * 表单查询参数，对齐后端 FormQuery 及父类 BaseQuery 可绑定字段
 */
export interface FormQuery {
    /**
     * id
     */
    id?: number;

    /**
     * ids集合
     */
    ids?: number[];

    /**
     * 删除标记位
     */
    deleteFlag?: number;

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

    /**
     * 创建时间起始，格式 yyyy-MM-dd HH:mm:ss
     */
    createdStartTime?: string;

    /**
     * 创建时间结束，格式 yyyy-MM-dd HH:mm:ss
     */
    createdEndTime?: string;

    /**
     * 创建人
     */
    createdBy?: number;

    /**
     * 部门id
     */
    deptId?: number;

    /**
     * 租户id
     */
    tenantId?: number;

    /**
     * 排序列表，键为列名值为 asc 或 desc
     */
    sorts?: Record<string, string>;

    /**
     * 类型，0未知 1普通 2流程 3元数据 4workflow
     */
    type?: number;

    /**
     * 名称
     */
    name?: string;

    /**
     * 版本id
     */
    revId?: number;

    /**
     * 排序号
     */
    orderNum?: number;
}

/**
 * 表单保存参数，对齐后端 FormVO，修改与删除时 id 必填
 */
export interface FormSaveParams {
    /**
     * 表单id
     */
    id?: number;

    /**
     * 租户id
     */
    tenantId?: number;

    /**
     * 类型，0未知 1普通 2流程 3元数据 4workflow
     */
    type?: number;

    /**
     * 名称
     */
    name?: string;

    /**
     * 备注
     */
    remark?: string;

    /**
     * 表单json
     */
    formJson?: string;

    /**
     * 排序号
     */
    orderNum?: number;
}

/**
 * 创建表单
 * @param data 表单参数
 * @returns 新建表单实体信封
 */
export function createFormAPI(data: FormSaveParams): Promise<ApiResult<FormInfo> | undefined> {
    return request<FormInfo>({
        url: '/form/create',
        method: 'post',
        params: data
    });
}

/**
 * 分页查询表单
 * @param query 查询条件
 * @returns 表单分页信封
 */
export function pageFormListAPI(query: FormQuery): Promise<ApiResult<PageData<FormResult>> | undefined> {
    return request<PageData<FormResult>>({
        url: '/form/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 查询表单列表，服务端强制不分页返回全量
 * @param query 查询条件
 * @returns 表单列表信封
 */
export function queryFormListAPI(query: FormQuery): Promise<ApiResult<FormResult[]> | undefined> {
    return request<FormResult[]>({
        url: '/form/list',
        method: 'get',
        params: query
    });
}

/**
 * 修改表单
 * @param data 表单参数，id 必填
 * @returns 无数据信封
 */
export function updateFormAPI(data: FormSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/form/update',
        method: 'post',
        params: data
    });
}

/**
 * 删除表单
 * @param data 表单参数，仅 id 生效
 * @returns 无数据信封
 */
export function deleteFormAPI(data: FormSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/form/delete',
        method: 'post',
        params: data
    });
}

/**
 * 查询表单详情
 * @param query 查询条件，id 必填
 * @returns 表单详情信封
 */
export function queryFormDetailAPI(query: FormQuery): Promise<ApiResult<FormResult> | undefined> {
    return request<FormResult>({
        url: '/form/detail',
        method: 'get',
        params: query
    });
}

/**
 * 查询表单json，返回值为设计器schema原文，version无文件时可能为空
 * @param query 查询条件，id 必填，revId 选填
 * @returns 表单json字符串信封
 */
export function queryFormJsonAPI(query: FormQuery): Promise<ApiResult<string> | undefined> {
    return request<string>({
        url: '/form/queryJson',
        method: 'get',
        params: query
    });
}

/**
 * 保存表单json并生成新版本，formJson 为大文本走请求体防431，后端 @RequestBody 接收
 * @param data 表单参数，id 与 formJson 必填
 * @returns 无数据信封
 */
export function saveFormJsonAPI(data: FormSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/form/saveJson',
        method: 'post',
        // 大文本走请求体，后端 @RequestBody 接收
        data
    });
}
