/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * MCP 服务器接口，覆盖服务器分页检索、详情、增删改、连通性测试与工具列表
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * MCP 服务器行，对应后端 McpResult
 */
export interface McpRow {
    /**
     * 服务器id
     */
    id?: number;

    /**
     * 名称，唯一标识
     */
    name?: string;

    /**
     * 传输类型：2:HTTP
     */
    transport?: number;

    /**
     * 传输类型名称
     */
    transportName?: string;

    /**
     * 服务URL
     */
    url?: string;

    /**
     * 连接超时秒
     */
    timeout?: number;

    /**
     * 描述
     */
    description?: string;

    /**
     * 状态：1:启用，-1:禁用
     */
    status?: number;

    /**
     * 状态名称
     */
    statusName?: string;

    /**
     * 健康状态：1正常，2异常
     */
    healthStatus?: number;

    /**
     * 健康状态名称
     */
    healthStatusName?: string;

    /**
     * 最近探活时间
     */
    lastCheckDt?: string;

    /**
     * 最近探活错误
     */
    lastError?: string;

    /**
     * 创建时间
     */
    createdDt?: string;
}

/**
 * MCP 工具行，对应后端 McpToolResult
 */
export interface McpToolRow {
    /**
     * 工具方法名
     */
    name?: string;

    /**
     * 工具描述
     */
    description?: string;
}

/**
 * MCP 服务器分页查询参数，对应后端 McpQuery，附 BaseQuery 分页字段
 */
export interface McpQuery {
    /**
     * 名称，模糊匹配
     */
    name?: string;

    /**
     * 传输类型
     */
    transport?: number;

    /**
     * 状态
     */
    status?: number;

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
}

/**
 * MCP 服务器详情查询参数，后端绑定 McpQuery，仅消费 id
 */
export interface McpDetailQuery {
    /**
     * 服务器id
     */
    id?: number;
}

/**
 * MCP 服务器创建/修改参数，对应后端 McpVO，走请求体
 */
export interface McpSaveParams {
    /**
     * 服务器id，修改时必传
     */
    id?: number;

    /**
     * 名称，唯一标识
     */
    name?: string;

    /**
     * 传输类型：2:HTTP
     */
    transport?: number;

    /**
     * MCP服务密钥，仅写入不回显
     */
    secretKey?: string;

    /**
     * 服务URL
     */
    url?: string;

    /**
     * 连接超时秒
     */
    timeout?: number;

    /**
     * 描述
     */
    description?: string;

    /**
     * 状态：1:启用，-1:禁用
     */
    status?: number;
}

/**
 * MCP 服务器删除参数，后端绑定 McpVO，仅消费 id
 */
export interface McpDeleteParams {
    /**
     * 服务器id
     */
    id?: number;
}

/**
 * 创建 MCP 服务器
 * @param data 服务器信息
 * @returns 仅状态信封
 */
export function createMcpAPI(data: McpSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/llm/mcp/create',
        method: 'post',
        data: data
    });
}

/**
 * 修改 MCP 服务器
 * @param data 服务器信息
 * @returns 仅状态信封
 */
export function updateMcpAPI(data: McpSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/llm/mcp/update',
        method: 'post',
        data: data
    });
}

/**
 * 删除 MCP 服务器
 * @param data { id } 服务器id
 * @returns 仅状态信封
 */
export function deleteMcpAPI(data: McpDeleteParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/llm/mcp/delete',
        method: 'post',
        params: data
    });
}

/**
 * 分页查询 MCP 服务器列表
 * @param query 查询参数
 * @returns 服务器分页数据
 */
export function pageMcpListAPI(query: McpQuery): Promise<ApiResult<PageData<McpRow>> | undefined> {
    return request<PageData<McpRow>>({
        url: '/llm/mcp/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 查询 MCP 服务器详情
 * @param query { id } 服务器id
 * @returns 服务器详情
 */
export function detailMcpAPI(query: McpDetailQuery): Promise<ApiResult<McpRow> | undefined> {
    return request<McpRow>({
        url: '/llm/mcp/detail',
        method: 'get',
        params: query
    });
}

/**
 * 测试 MCP 服务器连通性
 * @param data { id } 服务器id
 * @returns 仅状态信封
 */
export function testMcpAPI(data: McpDeleteParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/llm/mcp/test',
        method: 'post',
        params: data
    });
}

/**
 * 查询 MCP 服务器可用工具列表
 * @param query { id } 服务器id
 * @returns 工具数组
 */
export function listMcpToolsAPI(query: McpDetailQuery): Promise<ApiResult<McpToolRow[]> | undefined> {
    return request<McpToolRow[]>({
        url: '/llm/mcp/listTools',
        method: 'get',
        params: query
    });
}
