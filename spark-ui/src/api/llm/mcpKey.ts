/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * MCP 密钥接口，覆盖密钥申请、删除与我的密钥列表
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult } from '@/types/api';

/**
 * MCP 密钥行，对应后端 McpKeyResult
 */
export interface McpKeyRow {
    /**
     * 密钥id
     */
    id?: number;

    /**
     * API密钥
     */
    keyValue?: string;

    /**
     * 密钥名称
     */
    name?: string;

    /**
     * 绑定用户id
     */
    userId?: number;

    /**
     * 绑定用户名称
     */
    userName?: string;

    /**
     * 过期时间
     */
    expireDt?: string;

    /**
     * 最近使用时间
     */
    lastUsedDt?: string;

    /**
     * 使用次数
     */
    useCount?: number;

    /**
     * 状态：1:启用，-1:禁用
     */
    status?: number;

    /**
     * 状态名称
     */
    statusName?: string;

    /**
     * 描述
     */
    description?: string;

    /**
     * 租户id
     */
    tenantId?: number;

    /**
     * 创建时间
     */
    createdDt?: string;
}

/**
 * MCP 密钥申请参数，对应后端 McpKeyVO
 */
export interface McpKeyCreateParams {
    /**
     * 密钥名称
     */
    name?: string;

    /**
     * 绑定用户id
     */
    userId?: number;

    /**
     * 过期时间，格式 yyyy-MM-dd HH:mm:ss，允许清空
     */
    expireDt?: string | null;

    /**
     * 状态：1:启用，-1:禁用
     */
    status?: number;

    /**
     * 描述
     */
    description?: string;
}

/**
 * MCP 密钥删除参数，后端绑定 McpKeyVO，仅消费 id
 */
export interface McpKeyDeleteParams {
    /**
     * 密钥id
     */
    id?: number;
}

/**
 * 申请 MCP 密钥
 * @param data 参数
 * @returns 新建密钥明文
 */
export function createMcpKeyAPI(data: McpKeyCreateParams): Promise<ApiResult<string> | undefined> {
    return request<string>({
        url: '/llm/mcpKey/create',
        method: 'post',
        params: data
    });
}

/**
 * 删除 MCP 密钥
 * @param data 参数
 * @returns 仅状态信封
 */
export function deleteMcpKeyAPI(data: McpKeyDeleteParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/llm/mcpKey/delete',
        method: 'post',
        params: data
    });
}

/**
 * 查询当前用户的 MCP 密钥列表
 * @returns 密钥数组
 */
export function myMcpKeyListAPI(): Promise<ApiResult<McpKeyRow[]> | undefined> {
    return request<McpKeyRow[]>({
        url: '/llm/mcpKey/myList',
        method: 'get'
    });
}
