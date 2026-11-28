/**
 * 表单版本接口
 * 分页查询表单历史版本，字段对齐后端 FormVersionController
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
 * 表单版本行数据，对齐后端 FormVersionResult
 */
export interface FormVersionResult extends BaseResultFields {
    /**
     * 表单id
     */
    formId?: number;

    /**
     * 当前版本值
     */
    revCode?: number;

    /**
     * 当前版本号
     */
    revNum?: string;

    /**
     * 文件路径
     */
    filePath?: string;

    /**
     * 排序号
     */
    orderNum?: number;
}

/**
 * 表单版本查询参数，对齐后端 FormVersionQuery，服务端要求 formId 必填
 */
export interface FormVersionQuery {
    /**
     * 表单id
     */
    formId: number;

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
 * 分页查询表单版本
 * @param query 查询参数，formId 必填
 * @returns 版本分页信封
 */
export function pageFormVersionListAPI(query: FormVersionQuery): Promise<ApiResult<PageData<FormVersionResult>> | undefined> {
    return request<PageData<FormVersionResult>>({
        url: '/form/version/pageList',
        method: 'get',
        params: query
    });
}
