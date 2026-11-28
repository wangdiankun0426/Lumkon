/**
 * 审计中心接口，覆盖认证与操作审计分页、详情、动作目录、导出任务与文件下载
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request, requestBlob } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 审计视图范围，认证审计与操作审计分别走独立接口前缀
 */
export type AuditScope = 'AUTH' | 'OPERATE';

/**
 * 审计事件查询参数，对齐后端 AuditEventQuery，时间按 ISO 串传递
 */
export interface AuditEventQuery {
    /**
     * 事件开始时间，ISO 格式
     */
    startTime?: string;

    /**
     * 事件结束时间，ISO 格式
     */
    endTime?: string;

    /**
     * 动作编码
     */
    action?: string;

    /**
     * 结果，SUCCESS 成功，FAILURE 失败，DENIED 已拒绝
     */
    result?: string;

    /**
     * 操作人id
     */
    actorId?: number;

    /**
     * 登录尝试账号
     */
    attemptAccount?: string;

    /**
     * 资源名称
     */
    resourceName?: string;

    /**
     * 来源IP
     */
    sourceIp?: string;

    /**
     * 链路追踪id
     */
    traceId?: string;

    /**
     * 是否分页，false 查全量
     */
    page?: boolean;

    /**
     * 页码
     */
    pageNo?: number;

    /**
     * 每页条数
     */
    pageSize?: number;
}

/**
 * 审计导出任务查询参数，对齐后端 AuditExportTaskQuery
 */
export interface AuditExportTaskQuery {
    /**
     * 申请人id
     */
    applicantId?: number;

    /**
     * 状态，PENDING 待执行，RUNNING 执行中，SUCCESS 成功，FAILED 失败，EXPIRED 已过期
     */
    status?: string;

    /**
     * 是否分页，false 查全量
     */
    page?: boolean;

    /**
     * 页码
     */
    pageNo?: number;

    /**
     * 每页条数
     */
    pageSize?: number;
}

/**
 * 在线会话查询参数，对齐后端 BaseQuery
 */
export interface OnlineSessionQuery {
    /**
     * 是否分页，false 查全量
     */
    page?: boolean;

    /**
     * 页码
     */
    pageNo?: number;

    /**
     * 每页条数
     */
    pageSize?: number;
}

/**
 * 审计事件数据行，对齐后端 AuditEventResult
 */
export interface AuditEventRow {
    /**
     * 事件唯一id，详情查询依据
     */
    eventId: string;

    /**
     * 审计分类，AUTH 认证，OPERATE 操作
     */
    category?: string;

    /**
     * 审计分类名称
     */
    categoryName?: string;

    /**
     * 动作编码
     */
    action?: string;

    /**
     * 动作名称
     */
    actionName?: string;

    /**
     * 事件发生时间
     */
    eventTime?: string;

    /**
     * 耗时毫秒
     */
    durationMs?: number;

    /**
     * 操作人id
     */
    actorId?: number;

    /**
     * 操作人名称
     */
    actorName?: string;

    /**
     * 登录尝试账号
     */
    attemptAccount?: string;

    /**
     * 资源类型
     */
    resourceType?: string;

    /**
     * 资源id
     */
    resourceId?: string;

    /**
     * 资源名称
     */
    resourceName?: string;

    /**
     * 结果，SUCCESS 成功，FAILURE 失败，DENIED 已拒绝
     */
    result?: string;

    /**
     * 结果名称
     */
    resultName?: string;

    /**
     * 失败原因
     */
    failReason?: string;

    /**
     * 变更前值
     */
    beforeValue?: Record<string, unknown>;

    /**
     * 变更后值
     */
    afterValue?: Record<string, unknown>;

    /**
     * 来源IP
     */
    sourceIp?: string;

    /**
     * 链路追踪id
     */
    traceId?: string;
}

/**
 * 审计动作目录项，对齐后端 AuditActionResult
 */
export interface AuditActionRow {
    /**
     * 动作编码
     */
    action?: string;

    /**
     * 动作名称
     */
    actionName?: string;
}

/**
 * 审计导出任务数据行，对齐后端 AuditExportTaskResult
 */
export interface AuditExportTaskRow {
    /**
     * 导出任务唯一id，下载依据
     */
    exportId: string;

    /**
     * 状态，PENDING 待执行，RUNNING 执行中，SUCCESS 成功，FAILED 失败，EXPIRED 已过期
     */
    status?: string;

    /**
     * 导出行数
     */
    rowCount?: number;

    /**
     * 导出文件名
     */
    fileName?: string;

    /**
     * 文件字节大小
     */
    fileSize?: number;

    /**
     * 失败原因
     */
    errorMessage?: string;

    /**
     * 完成时间
     */
    finishedDt?: string;

    /**
     * 文件过期时间
     */
    expireDt?: string;

    /**
     * 申请人名称
     */
    createdByName?: string;

    /**
     * 申请时间
     */
    createdDt?: string;
}

/**
 * 在线会话数据行，对齐后端 OnlineSessionResult
 */
export interface OnlineSessionRow {
    /**
     * 会话id，强制退出依据
     */
    sessionId?: string;

    /**
     * 租户id
     */
    tenantId?: number;

    /**
     * 用户id
     */
    userId?: number;

    /**
     * 用户名称
     */
    userName?: string;

    /**
     * 登录平台
     */
    loginPlatform?: number;

    /**
     * 登录时间毫秒
     */
    loginTime?: number;
}

/**
 * 按视图范围取审计接口前缀
 * @param scope 视图范围
 * @returns 接口前缀路径
 */
function getAuditPath(scope: AuditScope): string {
    return scope === 'AUTH' ? '/audit/auth' : '/audit/operate';
}

/**
 * 分页查询审计事件
 * @param scope 视图范围
 * @param query 查询参数
 * @returns 审计事件分页数据
 */
export function pageAuditEventListAPI(scope: AuditScope, query: AuditEventQuery): Promise<ApiResult<PageData<AuditEventRow>> | undefined> {
    return request<PageData<AuditEventRow>>({
        url: `${getAuditPath(scope)}/pageList`,
        method: 'get',
        params: query
    });
}

/**
 * 查询审计事件详情
 * @param scope 视图范围
 * @param eventId 事件标识
 * @returns 事件详情
 */
export function queryAuditEventDetailAPI(scope: AuditScope, eventId: string): Promise<ApiResult<AuditEventRow> | undefined> {
    return request<AuditEventRow>({
        url: `${getAuditPath(scope)}/detail`,
        method: 'get',
        params: { eventId }
    });
}

/**
 * 查询审计动作目录
 * @param scope 视图范围
 * @returns 动作目录数组
 */
export function queryAuditActionListAPI(scope: AuditScope): Promise<ApiResult<AuditActionRow[]> | undefined> {
    return request<AuditActionRow[]>({
        url: `${getAuditPath(scope)}/actionList`,
        method: 'get'
    });
}

/**
 * 分页查询在线会话
 * @param query 查询参数
 * @returns 在线会话分页数据
 */
export function pageOnlineSessionListAPI(query: OnlineSessionQuery): Promise<ApiResult<PageData<OnlineSessionRow>> | undefined> {
    return request<PageData<OnlineSessionRow>>({
        url: '/auth/session/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 创建审计导出任务
 * @param scope 视图范围
 * @param query 查询参数，按当前筛选条件导出
 * @returns 导出任务标识
 */
export function createAuditExportAPI(scope: AuditScope, query: AuditEventQuery): Promise<ApiResult<string> | undefined> {
    return request<string>({
        url: `${getAuditPath(scope)}/export`,
        method: 'post',
        params: query
    });
}

/**
 * 分页查询审计导出任务
 * @param scope 视图范围
 * @param query 查询参数
 * @returns 导出任务分页数据
 */
export function pageAuditExportTaskListAPI(scope: AuditScope, query: AuditExportTaskQuery): Promise<ApiResult<PageData<AuditExportTaskRow>> | undefined> {
    return request<PageData<AuditExportTaskRow>>({
        url: `${getAuditPath(scope)}/export/pageList`,
        method: 'get',
        params: query
    });
}

/**
 * 下载审计导出文件
 * @param scope 视图范围
 * @param exportId 导出任务标识
 * @returns CSV 文件 Blob
 */
export function downloadAuditExportAPI(scope: AuditScope, exportId: string): Promise<Blob | undefined> {
    return requestBlob({
        url: `${getAuditPath(scope)}/export/download`,
        method: 'get',
        params: { exportId }
    });
}
