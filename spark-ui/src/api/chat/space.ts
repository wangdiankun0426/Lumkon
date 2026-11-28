/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 会话空间接口，覆盖聊天空间创建、AI会话创建与我的会话管理
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 会话空间实体，对应后端 ChatSpace，创建接口返回
 */
export interface ChatSpaceEntity {
    /**
     * 主键id
     */
    id?: number;

    /**
     * 空间id
     */
    spaceId?: number;

    /**
     * 发送人id
     */
    senderId?: number;

    /**
     * 接收人id
     */
    receiverId?: number;

    /**
     * 会话类型
     */
    spaceType?: number;

    /**
     * 会话标题
     */
    title?: string;
}

/**
 * 我的会话空间行，对应后端 ChatSpaceResult
 */
export interface ChatSpaceRow {
    /**
     * 主键id
     */
    id?: number;

    /**
     * 空间id
     */
    spaceId?: number;

    /**
     * 发送人id
     */
    senderId?: number;

    /**
     * 接收人id
     */
    receiverId?: number;

    /**
     * 会话类型
     */
    spaceType?: number;

    /**
     * 会话标题
     */
    title?: string;

    /**
     * 接收对象名称，用户/语言模型/智能体
     */
    receiverName?: string;

    /**
     * 创建时间
     */
    createdDt?: string;

    /**
     * 修改时间
     */
    updatedDt?: string;
}

/**
 * 创建聊天空间参数，后端绑定 ChatSpaceVO
 */
export interface ChatSpaceCreateParams {
    /**
     * 发送人id
     */
    senderId?: number;

    /**
     * 接收人id
     */
    receiverId?: number;
}

/**
 * 创建AI会话参数，后端绑定 ChatSpaceVO
 */
export interface AiChatSpaceCreateParams {
    /**
     * 接收对象id，模型或智能体
     */
    receiverId?: number;
}

/**
 * 我的会话分页查询参数，对应后端 ChatSpaceQuery
 */
export interface MyChatSpaceQuery {
    /**
     * 聊天空间id
     */
    spaceId?: number;

    /**
     * 发送人id
     */
    senderId?: number;

    /**
     * 接收人id
     */
    receiverId?: number;

    /**
     * 会话类型
     */
    spaceType?: number;

    /**
     * 会话标题，模糊匹配
     */
    title?: string;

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
 * 重命名会话参数，后端绑定 ChatSpaceVO
 */
export interface ChatSpaceRenameParams {
    /**
     * 空间id
     */
    spaceId?: number;

    /**
     * 新会话标题
     */
    title?: string;
}

/**
 * 删除会话参数，后端绑定 ChatSpaceVO
 */
export interface ChatSpaceDeleteParams {
    /**
     * 空间id
     */
    spaceId?: number;
}

/**
 * 创建聊天空间
 * @param data 会话空间参数
 * @returns 新建会话空间实体
 */
export function createChatSpaceAPI(data: ChatSpaceCreateParams): Promise<ApiResult<ChatSpaceEntity> | undefined> {
    return request<ChatSpaceEntity>({
        url: '/chat/space/create',
        method: 'post',
        params: data
    });
}

/**
 * 创建AI会话
 * @param data 会话参数
 * @returns 新建会话空间实体
 */
export function createAiChatSpaceAPI(data: AiChatSpaceCreateParams): Promise<ApiResult<ChatSpaceEntity> | undefined> {
    return request<ChatSpaceEntity>({
        url: '/chat/space/aiCreate',
        method: 'post',
        params: data
    });
}

/**
 * 分页查询我的AI会话列表，支持按接收人与标题检索
 * @param query 查询参数
 * @returns 会话空间分页数据
 */
export function pageMyChatSpaceListAPI(query: MyChatSpaceQuery): Promise<ApiResult<PageData<ChatSpaceRow>> | undefined> {
    return request<PageData<ChatSpaceRow>>({
        url: '/chat/space/pageMyList',
        method: 'get',
        params: query
    });
}

/**
 * 重命名我的AI会话
 * @param data 会话参数
 * @returns 仅状态信封
 */
export function updateChatSpaceTitleAPI(data: ChatSpaceRenameParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/chat/space/rename',
        method: 'post',
        params: data
    });
}

/**
 * 删除我的AI会话
 * @param data 会话参数
 * @returns 仅状态信封
 */
export function deleteChatSpaceAPI(data: ChatSpaceDeleteParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/chat/space/delete',
        method: 'post',
        params: data
    });
}
