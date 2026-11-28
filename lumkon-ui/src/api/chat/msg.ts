/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 聊天消息接口，覆盖未读拉取、历史分页与失败重试
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 聊天消息附件行，对应后端 ChatMsgAttResult
 */
export interface ChatMsgAttRow {
    /**
     * 附件id
     */
    id?: number;

    /**
     * 聊天消息id
     */
    msgId?: number;

    /**
     * 消息附件类型
     */
    msgAttType?: number;

    /**
     * 关联对象id
     */
    objId?: number;

    /**
     * 关联对象名称
     */
    objName?: string;
}

/**
 * 聊天消息行，对应后端 ChatMsgResult
 */
export interface ChatMsgRow {
    /**
     * 消息id
     */
    id?: number;

    /**
     * 会话空间id
     */
    spaceId?: number;

    /**
     * 发送人id
     */
    senderId?: number;

    /**
     * 发送人名称
     */
    senderName?: string;

    /**
     * 接收人id
     */
    receiverId?: number;

    /**
     * 接收人名称
     */
    receiverName?: string;

    /**
     * 消息内容
     */
    message?: string;

    /**
     * 签收状态，-1 未签收，1 已签收
     */
    signStatus?: number;

    /**
     * 签收状态名称
     */
    signStatusName?: string;

    /**
     * 阅读状态，-1 未读，1 已读
     */
    readStatus?: number;

    /**
     * 阅读状态名称
     */
    readStatusName?: string;

    /**
     * 链路追踪id
     */
    traceId?: string;

    /**
     * 失败错误分类，成功消息不返回
     */
    errorType?: string;

    /**
     * 创建时间
     */
    createdDt?: string;

    /**
     * RAG参考文档列表
     */
    references?: ChatMsgAttRow[];

    /**
     * 用户图片列表
     */
    images?: ChatMsgAttRow[];

    /**
     * 工作流实例附件列表
     */
    workflowInstances?: ChatMsgAttRow[];
}

/**
 * 未读消息查询参数，对应后端 ChatMsgQuery
 */
export interface NoReadMsgQuery {
    /**
     * 会话空间id
     */
    spaceId?: number;
}

/**
 * 消息分页查询参数，对应后端 ChatMsgQuery，附 BaseQuery 分页与时间过滤字段
 */
export interface ChatMsgPageQuery {
    /**
     * 会话空间id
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
     * 阅读状态，-1 未读，1 已读
     */
    readStatus?: number;

    /**
     * 查询该id之前的消息
     */
    beforeId?: number;

    /**
     * 创建时间起始
     */
    createdStartTime?: string;

    /**
     * 创建时间结束
     */
    createdEndTime?: string;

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
 * 重试失败消息参数，后端绑定 ChatMsgVO，仅消费 id
 */
export interface ChatMsgRetryParams {
    /**
     * 失败消息id
     */
    id?: number;
}

/**
 * 查询未读消息列表
 * @param query 查询参数
 * @returns 未读消息数组
 */
export function getNoReadMsgListAPI(query: NoReadMsgQuery): Promise<ApiResult<ChatMsgRow[]> | undefined> {
    return request<ChatMsgRow[]>({
        url: '/chat/msg/noReadList',
        method: 'get',
        params: query
    });
}

/**
 * 分页查询消息列表
 * @param query 查询参数
 * @returns 消息分页数据
 */
export function pageMsgListAPI(query: ChatMsgPageQuery): Promise<ApiResult<PageData<ChatMsgRow>> | undefined> {
    return request<PageData<ChatMsgRow>>({
        url: '/chat/msg/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 重试失败消息
 * @param query { id } 失败消息id
 * @returns 仅状态信封
 */
export function retryMsgAPI(query: ChatMsgRetryParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/chat/msg/retry',
        method: 'post',
        params: query
    });
}
