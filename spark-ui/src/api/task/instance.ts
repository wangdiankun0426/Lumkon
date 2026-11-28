/**
 * 任务实例接口
 * 按业务对象分页查询任务实例与详情，字段对齐后端 TaskInstanceController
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
 * 任务实例行数据，对齐后端 TaskInstanceResult
 */
export interface TaskInstanceResult extends BaseResultFields {
    /**
     * 任务类型
     */
    taskType?: number;

    /**
     * 业务对象id
     */
    objId?: number;

    /**
     * 业务对象类型
     */
    objType?: number;

    /**
     * 业务对象类型名称
     */
    objTypeName?: string;

    /**
     * 任务组id
     */
    setId?: string;

    /**
     * 执行顺序
     */
    sort?: number;

    /**
     * 下次执行时间，格式 yyyy-MM-dd HH:mm:ss
     */
    taskTime?: string;

    /**
     * 重复间隔小时数
     */
    intervalHours?: number;

    /**
     * 任务状态
     */
    status?: number;

    /**
     * 任务类型名称
     */
    taskTypeName?: string;

    /**
     * 任务状态名称
     */
    statusName?: string;

    /**
     * 备注
     */
    remark?: string;

    /**
     * 任务实例入参JSON
     */
    inputJson?: string;

    /**
     * 任务实例出参JSON
     */
    outputJson?: string;
}

/**
 * 任务实例查询参数，对齐后端 TaskInstanceQuery 及父类 BaseQuery 可绑定字段
 */
export interface TaskInstanceQuery {
    /**
     * 任务实例id，详情查询必填
     */
    id?: number;

    /**
     * 任务类型
     */
    taskType?: number;

    /**
     * 业务对象id
     */
    objId?: number;

    /**
     * 任务状态
     */
    status?: number;

    /**
     * 任务组id
     */
    setId?: string;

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
 * 分页查询任务实例列表，按业务对象id查询
 * @param query 查询参数
 * @returns 任务实例分页信封
 */
export function pageTaskInstanceListAPI(query: TaskInstanceQuery): Promise<ApiResult<PageData<TaskInstanceResult>> | undefined> {
    return request<PageData<TaskInstanceResult>>({
        url: '/task/instance/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 查询任务实例详情，含参数与产出数据
 * @param query 查询参数，任务实例id必填
 * @returns 任务实例详情信封
 */
export function queryTaskInstanceDetailAPI(query: TaskInstanceQuery): Promise<ApiResult<TaskInstanceResult> | undefined> {
    return request<TaskInstanceResult>({
        url: '/task/instance/detail',
        method: 'get',
        params: query
    });
}
