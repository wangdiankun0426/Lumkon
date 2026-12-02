/**
 * 工作流运行实例接口
 * 运行历史、详情、节点记录、运行、待审核与人工审核，字段对齐后端 WorkflowInstanceController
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
 * 运行实例行数据，对齐后端 WfInstanceResult
 */
export interface WfInstanceResult extends BaseResultFields {
    /**
     * 工作流模板ID
     */
    templateId?: number;

    /**
     * 工作流模板名称
     */
    templateName?: string;

    /**
     * 执行版本ID
     */
    revId?: number;

    /**
     * 执行版本号
     */
    revNum?: string;

    /**
     * 运行状态，1运行中 2成功 3失败 4超时 5已取消 6已暂停 7已驳回
     */
    status?: number;

    /**
     * 状态名称
     */
    statusName?: string;

    /**
     * 错误信息
     */
    errorMsg?: string;

    /**
     * 结束时间，无格式注解按ISO-8601序列化
     */
    finishedDt?: string;

    /**
     * 总耗时毫秒
     */
    durationMs?: number;

    /**
     * 触发类型，1表单 2智能体 3迭代节点
     */
    triggerType?: number;

    /**
     * 触发来源id
     */
    triggerId?: number;

    /**
     * 幂等请求键
     */
    requestKey?: string;

    /**
     * 工作流调用链，JSON数组文本
     */
    callChain?: string;

    /**
     * 原始需求文本
     */
    inputText?: string;
}

/**
 * 运行接口返回的实例实体，对齐后端 WfInstance，不含名称补全字段
 */
export interface WfInstanceInfo extends BaseEntityFields {
    /**
     * 工作流模板ID
     */
    templateId?: number;

    /**
     * 执行版本ID
     */
    revId?: number;

    /**
     * 执行版本号
     */
    revNum?: string;

    /**
     * 运行状态，1运行中 2成功 3失败 4超时 5已取消 6已暂停 7已驳回
     */
    status?: number;

    /**
     * 错误信息
     */
    errorMsg?: string;

    /**
     * 结束时间，无格式注解按ISO-8601序列化
     */
    finishedDt?: string;

    /**
     * 总耗时毫秒
     */
    durationMs?: number;

    /**
     * 触发类型，1表单 2智能体 3迭代节点
     */
    triggerType?: number;

    /**
     * 触发来源id
     */
    triggerId?: number;

    /**
     * 幂等请求键
     */
    requestKey?: string;

    /**
     * 工作流调用链，JSON数组文本
     */
    callChain?: string;

    /**
     * 原始需求文本
     */
    inputText?: string;
}

/**
 * 运行节点记录，对齐后端 WfInstanceNodeResult
 */
export interface WfInstanceNodeResult extends BaseResultFields {
    /**
     * 运行实例ID
     */
    instanceId?: number;

    /**
     * DAG节点ID
     */
    nodeId?: string;

    /**
     * 节点名称
     */
    nodeName?: string;

    /**
     * 节点类型
     */
    nodeType?: string;

    /**
     * 节点状态，0未知 1等待 2运行中 3成功 4失败 5跳过 6失败继续
     */
    status?: number;

    /**
     * 状态名称
     */
    statusName?: string;

    /**
     * 节点输入JSON快照
     */
    inputJson?: string;

    /**
     * 节点输出JSON快照
     */
    outputJson?: string;

    /**
     * 错误信息
     */
    errorMsg?: string;

    /**
     * 错误类型
     */
    errorType?: string;

    /**
     * 开始时间，无格式注解按ISO-8601序列化
     */
    startedDt?: string;

    /**
     * 结束时间，无格式注解按ISO-8601序列化
     */
    finishedDt?: string;

    /**
     * 耗时毫秒
     */
    durationMs?: number;
}

/**
 * 待审核实例行数据，对齐后端 WfInstanceReviewResult
 */
export interface WfInstanceReviewResult extends BaseResultFields {
    /**
     * 运行实例ID
     */
    instanceId?: number;

    /**
     * 工作流模板ID
     */
    templateId?: number;

    /**
     * 工作流模板名称
     */
    templateName?: string;

    /**
     * 执行版本号
     */
    revNum?: string;

    /**
     * 运行状态，待审核实例为6已暂停
     */
    status?: number;

    /**
     * 状态名称
     */
    statusName?: string;

    /**
     * 待审核节点的DAG节点ID
     */
    nodeId?: string;

    /**
     * 待审核节点运行记录行ID
     */
    nodeRunId?: number;

    /**
     * 待审核节点名称
     */
    nodeName?: string;

    /**
     * 审核提示信息
     */
    prompt?: string;

    /**
     * 审核人ID列表，逗号分隔
     */
    reviewerIds?: string;
}

/**
 * 运行实例查询参数，对齐后端 WfInstanceQuery 及父类 BaseQuery 可绑定字段
 */
export interface WfInstanceQuery {
    /**
     * 实例id，详情查询必填
     */
    id?: number;

    /**
     * 工作流模板ID
     */
    templateId?: number;

    /**
     * 工作流名称，模糊匹配模板名称
     */
    name?: string;

    /**
     * 运行状态
     */
    status?: number;

    /**
     * 幂等请求键
     */
    requestKey?: string;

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
 * 运行节点记录查询参数，对齐后端 WfInstanceNodeQuery，服务端要求 instanceId 必填
 */
export interface WfInstanceNodeQuery {
    /**
     * 运行实例ID
     */
    instanceId: number;

    /**
     * 节点类型
     */
    nodeType?: string;

    /**
     * 节点状态
     */
    status?: number;
}

/**
 * 运行的单条表单字段值入参，objId 与 formId 由服务端覆写
 */
export interface WfRunValueParams {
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
 * 运行工作流入参，对齐后端 WfRunVO，templateId 必填
 */
export interface WfRunParams {
    /**
     * 工作流模板ID
     */
    templateId: number;

    /**
     * 绑定输入表单ID
     */
    formId?: number;

    /**
     * 绑定输入表单版本ID
     */
    formRevId?: number;

    /**
     * 表单值列表，无表单模板不接受
     */
    values?: WfRunValueParams[];

    /**
     * 原始需求文本，无绑定表单时必填
     */
    inputText?: string;

    /**
     * 幂等请求键
     */
    requestKey?: string;
}

/**
 * 人工审核入参，对齐后端 WfReviewVO，服务端要求 instanceId、nodeRunId、approved
 */
export interface WfReviewParams {
    /**
     * 运行实例ID
     */
    instanceId: number;

    /**
     * 待审核节点运行记录行ID，取自待审核列表或节点记录
     */
    nodeRunId?: number;

    /**
     * 审核结果，true通过 false驳回
     */
    approved: boolean;

    /**
     * 审核意见
     */
    comment?: string;
}

/**
 * 分页查询运行历史
 * @param query 查询参数
 * @returns 实例分页信封
 */
export function pageInstanceHistoryAPI(query: WfInstanceQuery): Promise<ApiResult<PageData<WfInstanceResult>> | undefined> {
    return request<PageData<WfInstanceResult>>({
        url: '/workflow/instance/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 查询运行详情
 * @param query 查询参数，id 必填
 * @returns 实例详情信封
 */
export function queryInstanceDetailAPI(query: WfInstanceQuery): Promise<ApiResult<WfInstanceResult> | undefined> {
    return request<WfInstanceResult>({
        url: '/workflow/instance/detail',
        method: 'get',
        params: query
    });
}

/**
 * 查询运行节点记录
 * @param query 查询参数，instanceId 必填
 * @returns 节点记录列表信封
 */
export function queryInstanceNodesAPI(query: WfInstanceNodeQuery): Promise<ApiResult<WfInstanceNodeResult[]> | undefined> {
    return request<WfInstanceNodeResult[]>({
        url: '/workflow/instance/nodes',
        method: 'get',
        params: query
    });
}

/**
 * 运行工作流，入参含表单值集合走请求体，后端 @RequestBody 接收
 * @param data 运行入参
 * @returns 新建运行实例实体信封
 */
export function runWorkflowAPI(data: WfRunParams): Promise<ApiResult<WfInstanceInfo> | undefined> {
    return request<WfInstanceInfo>({
        url: '/workflow/instance/run',
        method: 'post',
        // JSON请求体接口，保持原形状
        data: data
    });
}

/**
 * 分页查询待我审核实例
 * @param query 查询参数
 * @returns 待审核实例分页信封
 */
export function pageMyReviewListAPI(query: WfInstanceQuery): Promise<ApiResult<PageData<WfInstanceReviewResult>> | undefined> {
    return request<PageData<WfInstanceReviewResult>>({
        url: '/workflow/instance/pageMyReview',
        method: 'get',
        params: query
    });
}

/**
 * 提交人工审核，查询参数绑定，JSON体不会被后端接收
 * @param data 审核入参
 * @returns 无数据信封
 */
export function reviewWorkflowInstanceAPI(data: WfReviewParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/workflow/instance/review',
        method: 'post',
        params: data
    });
}
