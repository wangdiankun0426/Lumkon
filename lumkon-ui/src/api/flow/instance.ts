/**
 * 流程实例接口
 * Flowable流程发起、分页、详情、审批与转办加签抄送等操作，字段对齐后端 FlowInstanceController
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
 * 表单字段值行数据，对齐后端 FormObjValueResult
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
 * 节点审批讨论记录，对齐后端 FlowInstanceDiscussResult
 */
export interface FlowInstanceDiscussResult extends BaseResultFields {
    /**
     * 流程实例节点id
     */
    instanceNodeId?: number;

    /**
     * 流程实例id
     */
    instanceId?: number;

    /**
     * 审批人id
     */
    assigneeId?: number;

    /**
     * 审批状态
     */
    status?: number;

    /**
     * 审批意见
     */
    discuss?: string;

    /**
     * 审批人名称
     */
    assigneeName?: string;

    /**
     * 审批状态名称
     */
    statusName?: string;
}

/**
 * 流程实例节点记录，对齐后端 FlowInstanceNodeResult，nodeId 为设计器字符串节点id
 */
export interface FlowInstanceNodeResult extends BaseResultFields {
    /**
     * 流程实例id
     */
    instanceId?: number;

    /**
     * 节点id，bpmn字符串id
     */
    nodeId?: string;

    /**
     * 节点名称
     */
    name?: string;

    /**
     * 节点类型
     */
    type?: string;

    /**
     * 审批人集合id
     */
    assigneeSetId?: string;

    /**
     * 待审批人名称，逗号拼接，仅当前节点
     */
    unAssigneeName?: string;

    /**
     * 节点状态
     */
    status?: number;

    /**
     * 节点状态名称
     */
    statusName?: string;

    /**
     * 讨论列表
     */
    discusses?: FlowInstanceDiscussResult[];
}

/**
 * 流程实例行与详情数据，对齐后端 FlowInstanceResult，列表行不含 nodes 等详情字段
 */
export interface FlowInstanceResult extends BaseResultFields {
    /**
     * 流程模板id
     */
    templateId?: number;

    /**
     * 流程模板版本id
     */
    templateRevId?: number;

    /**
     * 流程模板版本号
     */
    revNum?: string;

    /**
     * 表单id
     */
    formId?: number;

    /**
     * 表单版本id
     */
    formRevId?: number;

    /**
     * 模板id，flowable流程定义key
     */
    processId?: string;

    /**
     * flowable 流程实例id
     */
    flowableInstanceId?: string;

    /**
     * 流程实例状态，1待处理 2审批中 3审批通过 4审批驳回 5自动通过 6等待审批 7已转办 8已加签 9已撤回 10已替换
     */
    status?: number;

    /**
     * 紧急程度，1一般 2重要 3紧急
     */
    level?: number;

    /**
     * 紧急程度名称
     */
    levelName?: string;

    /**
     * 申请部门名称
     */
    deptName?: string;

    /**
     * 流程实例名称
     */
    name?: string;

    /**
     * 流程编号
     */
    instanceNo?: string;

    /**
     * 流程实例描述
     */
    description?: string;

    /**
     * 状态名称，仅列表行返回
     */
    statusName?: string;

    /**
     * 表单json，仅详情返回
     */
    formJson?: string;

    /**
     * 流程定义json，仅详情返回
     */
    bpmJson?: string;

    /**
     * 表单值列表，仅详情返回
     */
    values?: FormObjValueResult[];

    /**
     * 节点列表，仅详情返回
     */
    nodes?: FlowInstanceNodeResult[];

    /**
     * 待审批节点数据库主键id，仅详情存在审批中节点时返回
     */
    nodeId?: number;

    /**
     * 当前节点权限位掩码，仅详情返回
     */
    permission?: number;

    /**
     * 流程类型
     */
    type?: number;

    /**
     * 流程类型名称
     */
    typeName?: string;
}

/**
 * 流程实例当前节点待审批人，对齐后端 FlowInstanceAssigneeResult
 */
export interface FlowInstanceAssigneeResult extends BaseResultFields {
    /**
     * 流程实例id
     */
    instanceId?: number;

    /**
     * 流程实例节点id
     */
    instanceNodeId?: number;

    /**
     * 审批人集合id
     */
    assigneeSetId?: string;

    /**
     * 审批人id
     */
    assigneeId?: number;

    /**
     * 审批状态
     */
    status?: number;

    /**
     * 审批顺序
     */
    sort?: number;

    /**
     * flowable 流程实例id，当前查询不返回
     */
    flowableInstanceId?: string;

    /**
     * 审批人名称
     */
    assigneeName?: string;

    /**
     * 审批状态名称
     */
    statusName?: string;
}

/**
 * 抄送记录行数据，对齐后端 FlowInstanceCopyResult
 */
export interface FlowInstanceCopyResult extends BaseResultFields {
    /**
     * 流程实例id
     */
    instanceId?: number;

    /**
     * 被抄送人id
     */
    userId?: number;

    /**
     * 抄送来源节点id，字符串节点id
     */
    nodeId?: string;

    /**
     * 流程实例名称
     */
    name?: string;

    /**
     * 流程编号
     */
    instanceNo?: string;

    /**
     * 流程版本号
     */
    revNum?: string;

    /**
     * 流程实例状态，当前列表不填充
     */
    status?: number;

    /**
     * 状态名称
     */
    statusName?: string;

    /**
     * 紧急程度，当前列表不填充
     */
    level?: number;

    /**
     * 紧急程度名称
     */
    levelName?: string;

    /**
     * 申请部门名称
     */
    deptName?: string;

    /**
     * 申请人名称
     */
    appByName?: string;

    /**
     * 流程类型，当前列表不填充
     */
    type?: number;

    /**
     * 流程类型名称
     */
    typeName?: string;
}

/**
 * 流程实例查询参数，对齐后端 FlowInstanceQuery 及父类 BaseQuery 可绑定字段
 */
export interface FlowInstanceQuery {
    /**
     * 流程实例id，详情查询必填
     */
    id?: number;

    /**
     * ids集合
     */
    ids?: number[];

    /**
     * 页码
     */
    pageNo?: number;

    /**
     * 每页数量
     */
    pageSize?: number;

    /**
     * 创建人，服务端按当前用户覆写
     */
    createdBy?: number;

    /**
     * 创建时间起始，格式 yyyy-MM-dd HH:mm:ss
     */
    createdStartTime?: string;

    /**
     * 创建时间结束，格式 yyyy-MM-dd HH:mm:ss
     */
    createdEndTime?: string;

    /**
     * 排序列表，键为列名值为 asc 或 desc
     */
    sorts?: Record<string, string>;

    /**
     * 流程模板id
     */
    templateId?: number;

    /**
     * 流程模板版本id
     */
    templateRevId?: number;

    /**
     * 表单id
     */
    formId?: number;

    /**
     * 表单版本id
     */
    formRevId?: number;

    /**
     * 模板id，flowable流程定义key
     */
    processId?: string;

    /**
     * flowable 流程实例id
     */
    flowableInstanceId?: string;

    /**
     * 流程状态
     */
    status?: number;

    /**
     * 流程状态集合，用于进行中之类的跨状态分组筛选
     */
    statusList?: number[];

    /**
     * 紧急程度，1一般 2重要 3紧急
     */
    level?: number;

    /**
     * 流程实例名称，模糊查询
     */
    name?: string;

    /**
     * 流程编号，模糊查询
     */
    instanceNo?: string;

    /**
     * 关键字，模糊匹配流程标题或流程编号
     */
    keyword?: string;
}

/**
 * 发起流程的单条表单字段值入参，objId 与 formId 由服务端覆写
 */
export interface FlowInstanceValueParams {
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
 * 发起流程实例入参，对齐后端 FlowInstanceVO，后端 @RequestBody 接收
 */
export interface FlowInstanceCreateParams {
    /**
     * 流程实例名称
     */
    name: string;

    /**
     * 流程模板id
     */
    templateId: number;

    /**
     * 流程模板版本id
     */
    templateRevId: number;

    /**
     * 表单id
     */
    formId: number;

    /**
     * 表单版本id
     */
    formRevId: number;

    /**
     * 模板id，须与模板及版本定义一致
     */
    processId: string;

    /**
     * 表单值列表
     */
    values?: FlowInstanceValueParams[];

    /**
     * 紧急程度，1一般 2重要 3紧急
     */
    level?: number;

    /**
     * 流程实例描述
     */
    description?: string;
}

/**
 * 审批入参，对齐后端 FlowInstanceVO，查询参数绑定，审批通过状态用 3 驳回用 4
 */
export interface FlowApprovalParams {
    /**
     * 流程实例id
     */
    id: number;

    /**
     * 待审批节点数据库主键id
     */
    nodeId: number;

    /**
     * 审批结果状态，3审批通过 4审批驳回
     */
    status: number;

    /**
     * 审批意见
     */
    discuss?: string;
}

/**
 * 管理员干预审批入参，后端 @RequestBody 接收
 */
export interface FlowAdminApprovalParams {
    /**
     * 流程实例id
     */
    id: number;

    /**
     * 审批结果状态，仅允许 3通过 4驳回
     */
    status: number;

    /**
     * 审批意见，缺省服务端填默认文案
     */
    discuss?: string;
}

/**
 * 管理员替换审批人的单人映射，对齐后端 FlowInstanceAssigneeReplaceVO
 */
export interface FlowAssigneeReplaceParams {
    /**
     * 原审批人记录id
     */
    sourceId: number;

    /**
     * 新审批人用户id
     */
    targetUserId: number;
}

/**
 * 管理员替换审批人入参，replacements 与 assigneeIds 后端要求恰好传其一
 */
export interface FlowReplaceAssigneeParams {
    /**
     * 流程实例id
     */
    id: number;

    /**
     * 逐人替换映射列表
     */
    replacements?: FlowAssigneeReplaceParams[];

    /**
     * 整体替换的目标用户id列表
     */
    assigneeIds?: number[];
}

/**
 * 催办入参，查询参数绑定
 */
export interface FlowUrgeParams {
    /**
     * 流程实例id
     */
    id: number;
}

/**
 * 转办与加签入参，查询参数绑定
 */
export interface FlowTransferParams {
    /**
     * 流程实例id
     */
    id: number;

    /**
     * 审批中节点数据库主键id
     */
    nodeId: number;

    /**
     * 目标审批人用户id列表
     */
    assigneeIds: number[];
}

/**
 * 撤回入参，后端 @RequestBody 接收
 */
export interface FlowRecallParams {
    /**
     * 流程实例id
     */
    id: number;

    /**
     * 撤回原因
     */
    discuss?: string;
}

/**
 * 抄送入参，对齐后端 FlowInstanceCopyVO，后端 @RequestBody 接收
 */
export interface FlowCopyParams {
    /**
     * 流程实例id
     */
    instanceId: number;

    /**
     * 抄送来源节点数据库主键id
     */
    nodeId?: number;

    /**
     * 被抄送人id列表
     */
    userIds: number[];
}

/**
 * 待审批人查询参数，对齐后端 FlowInstanceAssigneeQuery，服务端要求 instanceId 必填
 */
export interface FlowInstanceAssigneeQuery {
    /**
     * 流程实例id
     */
    instanceId: number;
}

/**
 * 抄送列表查询参数，对齐后端 FlowInstanceCopyQuery
 */
export interface FlowInstanceCopyQuery {
    /**
     * 流程实例id
     */
    instanceId?: number;

    /**
     * 流程名称，模糊匹配所属流程实例
     */
    name?: string;

    /**
     * 流程编号，模糊匹配所属流程实例
     */
    instanceNo?: string;

    /**
     * 流程状态集合
     */
    statusList?: number[];

    /**
     * 紧急程度，1一般 2重要 3紧急
     */
    level?: number;

    /**
     * 关键字，模糊匹配流程标题或流程编号
     */
    keyword?: string;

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
 * 创建流程实例，values 为表单值集合走请求体，后端 @RequestBody 接收
 * @param data 发起入参
 * @returns 无数据信封
 */
export function createFlowInstanceAPI(data: FlowInstanceCreateParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/flow/instance/create',
        method: 'post',
        // JSON请求体接口，保持原形状
        data
    });
}

/**
 * 分页查询我申请的流程实例
 * @param query 查询参数
 * @returns 流程实例分页信封
 */
export function pageMyApplicationListAPI(query: FlowInstanceQuery): Promise<ApiResult<PageData<FlowInstanceResult>> | undefined> {
    return request<PageData<FlowInstanceResult>>({
        url: '/flow/instance/pageMyApplicationList',
        method: 'get',
        params: query
    });
}

/**
 * 分页查询我的待办流程实例，无待办时 data 整体缺省
 * @param query 查询参数
 * @returns 流程实例分页信封
 */
export function pageMyTodoListAPI(query: FlowInstanceQuery): Promise<ApiResult<PageData<FlowInstanceResult>> | undefined> {
    return request<PageData<FlowInstanceResult>>({
        url: '/flow/instance/pageMyTodoList',
        method: 'get',
        params: query
    });
}

/**
 * 分页查询我的已办流程实例，无已办时 data 整体缺省
 * @param query 查询参数
 * @returns 流程实例分页信封
 */
export function pageMyDoneList(query: FlowInstanceQuery): Promise<ApiResult<PageData<FlowInstanceResult>> | undefined> {
    return request<PageData<FlowInstanceResult>>({
        url: '/flow/instance/pageMyDoneList',
        method: 'get',
        params: query
    });
}

/**
 * 分页查询全部流程实例
 * @param query 查询参数
 * @returns 流程实例分页信封
 */
export function pageInstanceListAPI(query: FlowInstanceQuery): Promise<ApiResult<PageData<FlowInstanceResult>> | undefined> {
    return request<PageData<FlowInstanceResult>>({
        url: '/flow/instance/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 查询流程实例详情，含节点、表单值与当前节点权限
 * @param query 查询参数，id 必填
 * @returns 流程实例详情信封
 */
export function showInstanceDetailAPI(query: FlowInstanceQuery): Promise<ApiResult<FlowInstanceResult> | undefined> {
    return request<FlowInstanceResult>({
        url: '/flow/instance/showDetail',
        method: 'get',
        params: query
    });
}

/**
 * 审批流程实例，查询参数绑定，JSON体不会被后端接收
 * @param data 审批入参
 * @returns 无数据信封
 */
export function approvalFlowInstanceAPI(data: FlowApprovalParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/flow/instance/approval',
        method: 'post',
        params: data
    });
}

/**
 * 管理员干预审批流程实例，后端 @RequestBody 接收
 * @param data 审批入参
 * @returns 无数据信封
 */
export function adminApprovalFlowInstanceAPI(data: FlowAdminApprovalParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/flow/instance/adminApproval',
        method: 'post',
        // JSON请求体接口，保持原形状
        data
    });
}

/**
 * 查询流程实例当前节点待审批人列表
 * @param query 查询参数，instanceId 必填
 * @returns 待审批人列表信封
 */
export function queryInstanceAssigneeListAPI(query: FlowInstanceAssigneeQuery): Promise<ApiResult<FlowInstanceAssigneeResult[]> | undefined> {
    return request<FlowInstanceAssigneeResult[]>({
        url: '/flow/instance/assigneeList',
        method: 'get',
        params: query
    });
}

/**
 * 管理员替换流程实例审批人，后端 @RequestBody 接收
 * @param data 替换入参
 * @returns 无数据信封
 */
export function replaceFlowInstanceAssigneeAPI(data: FlowReplaceAssigneeParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/flow/instance/replaceAssignee',
        method: 'post',
        // JSON请求体接口，保持原形状
        data
    });
}

/**
 * 催办流程实例，查询参数绑定
 * @param data 催办入参
 * @returns 无数据信封
 */
export function urgeFlowInstanceAPI(data: FlowUrgeParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/flow/instance/urge',
        method: 'post',
        params: data
    });
}

/**
 * 转办流程实例，查询参数绑定
 * @param data 转办入参
 * @returns 无数据信封
 */
export function transferFlowInstanceAPI(data: FlowTransferParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/flow/instance/transfer',
        method: 'post',
        params: data
    });
}

/**
 * 加签流程实例，查询参数绑定
 * @param data 加签入参
 * @returns 无数据信封
 */
export function addSignFlowInstanceAPI(data: FlowTransferParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/flow/instance/addSign',
        method: 'post',
        params: data
    });
}

/**
 * 撤回流程实例，后端 @RequestBody 接收
 * @param data 撤回入参
 * @returns 无数据信封
 */
export function recallFlowInstanceAPI(data: FlowRecallParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/flow/instance/recall',
        method: 'post',
        // JSON请求体接口，保持原形状
        data
    });
}

/**
 * 抄送流程实例，后端 @RequestBody 接收
 * @param data 抄送入参
 * @returns 无数据信封
 */
export function copyFlowInstanceAPI(data: FlowCopyParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/flow/instance/copy',
        method: 'post',
        // JSON请求体接口，保持原形状
        data
    });
}

/**
 * 分页查询抄送给我列表
 * @param query 查询参数
 * @returns 抄送记录分页信封
 */
export function pageCopyMyListAPI(query: FlowInstanceCopyQuery): Promise<ApiResult<PageData<FlowInstanceCopyResult>> | undefined> {
    return request<PageData<FlowInstanceCopyResult>>({
        url: '/flow/instance/pageCopyMyList',
        method: 'get',
        params: query
    });
}
