/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 智能体接口，覆盖智能体分页检索、详情与增删改
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 智能体行，对应后端 AgentResult
 */
export interface AgentRow {
    /**
     * 智能体id
     */
    id?: number;

    /**
     * 名称
     */
    name?: string;

    /**
     * 语言模型id
     */
    chatModelId?: number;

    /**
     * 语言模型名称
     */
    chatModelName?: string;

    /**
     * 系统提示词
     */
    sysPrompt?: string;

    /**
     * 对话记忆大小
     */
    maxMessages?: number;

    /**
     * 单次提问工具调用上限
     */
    maxToolCalls?: number;

    /**
     * 工具，逗号分隔
     */
    tools?: string;

    /**
     * 知识库id列表，逗号分隔
     */
    kbIds?: string;

    /**
     * 知识图谱id列表，逗号分隔
     */
    graphIds?: string;

    /**
     * MCP id列表，逗号分隔
     */
    mcpIds?: string;

    /**
     * 技能id列表，逗号分隔
     */
    skills?: string;

    /**
     * 工作流id列表，逗号分隔
     */
    workflowIds?: string;

    /**
     * 描述
     */
    description?: string;

    /**
     * 状态
     */
    status?: number;

    /**
     * 状态名称
     */
    statusName?: string;

    /**
     * 工具名称
     */
    toolNames?: string;

    /**
     * 知识库名称
     */
    kbNames?: string;

    /**
     * 知识图谱名称
     */
    graphNames?: string;

    /**
     * MCP名称
     */
    mcpNames?: string;

    /**
     * 技能名称
     */
    skillNames?: string;

    /**
     * 创建时间
     */
    createdDt?: string;
}

/**
 * 智能体分页查询参数，对应后端 AgentQuery，附 BaseQuery 分页字段
 */
export interface AgentQuery {
    /**
     * 名称，模糊匹配
     */
    name?: string;

    /**
     * 语言模型id
     */
    chatModelId?: number;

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
 * 智能体详情查询参数，后端绑定 AgentQuery，仅消费 id
 */
export interface AgentDetailQuery {
    /**
     * 智能体id
     */
    id?: number;
}

/**
 * 智能体创建/修改参数，对应后端 AgentVO，多值字段为逗号分隔字符串
 */
export interface AgentSaveParams {
    /**
     * 智能体id，修改时必传
     */
    id?: number;

    /**
     * 名称
     */
    name?: string;

    /**
     * 语言模型id
     */
    chatModelId?: number;

    /**
     * 系统提示词
     */
    sysPrompt?: string;

    /**
     * 对话记忆大小
     */
    maxMessages?: number;

    /**
     * 单次提问工具调用上限
     */
    maxToolCalls?: number;

    /**
     * 工具，逗号分隔
     */
    tools?: string;

    /**
     * 知识库id列表，逗号分隔
     */
    kbIds?: string;

    /**
     * 知识图谱id列表，逗号分隔
     */
    graphIds?: string;

    /**
     * MCP id列表，逗号分隔
     */
    mcpIds?: string;

    /**
     * 技能id列表，逗号分隔
     */
    skills?: string;

    /**
     * 工作流id列表，逗号分隔
     */
    workflowIds?: string;

    /**
     * 描述
     */
    description?: string;

    /**
     * 状态
     */
    status?: number;
}

/**
 * 创建智能体
 * @param data 智能体信息
 * @returns 仅状态信封
 */
export function createAgentAPI(data: AgentSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/llm/agent/create',
        method: 'post',
        params: data
    });
}

/**
 * 分页查询智能体
 * @param query 查询参数
 * @returns 智能体分页数据
 */
export function pageAgentListAPI(query: AgentQuery): Promise<ApiResult<PageData<AgentRow>> | undefined> {
    return request<PageData<AgentRow>>({
        url: '/llm/agent/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 修改智能体
 * @param data 智能体信息
 * @returns 仅状态信封
 */
export function updateAgentAPI(data: AgentSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/llm/agent/update',
        method: 'post',
        params: data
    });
}

/**
 * 删除智能体
 * @param data { id } 智能体id
 * @returns 仅状态信封
 */
export function deleteAgentAPI(data: AgentDetailQuery): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/llm/agent/delete',
        method: 'post',
        params: data
    });
}

/**
 * 查询智能体详情
 * @param query { id } 智能体id
 * @returns 智能体详情
 */
export function queryAgentDetailAPI(query: AgentDetailQuery): Promise<ApiResult<AgentRow> | undefined> {
    return request<AgentRow>({
        url: '/llm/agent/detail',
        method: 'get',
        params: query
    });
}
