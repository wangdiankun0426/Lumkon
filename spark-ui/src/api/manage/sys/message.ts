/**
 * 站内消息接口，覆盖我的消息分页、分类计数、已读标记与消息管理
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 消息查询参数，对齐后端 MessageQuery
 */
export interface MessageQuery {
    /**
     * 消息id
     */
    id?: number;

    /**
     * 消息类型
     */
    type?: number;

    /**
     * 消息标题
     */
    title?: string;

    /**
     * 接收人用户id
     */
    userId?: number;

    /**
     * 我的消息过滤页签，all 全部 unread 未读 read 已读
     */
    filterType?: string;

    /**
     * 已读标记，0 未读 1 已读
     */
    readFlag?: number;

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
 * 发送消息参数，对齐后端 MessageVO，接收人以逗号分隔串传递
 */
export interface MessageForm {
    /**
     * 消息类型
     */
    type?: number;

    /**
     * 消息标题
     */
    title?: string;

    /**
     * 消息内容
     */
    content?: string;

    /**
     * 接收人用户id集合，逗号分隔串
     */
    userIds?: string;

    /**
     * 关联业务id，流程类消息用于跳转详情
     */
    refId?: number;
}

/**
 * 消息操作参数，已读与删除按消息 id 生效
 */
export interface MessageOperateForm {
    /**
     * 消息id
     */
    id: number;
}

/**
 * 消息数据行，对齐后端 MessageResult
 */
export interface MessageRow {
    /**
     * 消息id
     */
    id: number;

    /**
     * 消息类型
     */
    type?: number;

    /**
     * 消息类型名称
     */
    typeName?: string;

    /**
     * 消息标题
     */
    title?: string;

    /**
     * 消息内容
     */
    content?: string;

    /**
     * 关联业务id，流程类消息用于跳转详情
     */
    refId?: number;

    /**
     * 已读标记，0 未读 1 已读
     */
    readFlag?: number;

    /**
     * 接收人用户id集合
     */
    userIds?: number[];

    /**
     * 接收人姓名集合
     */
    userNames?: string[];

    /**
     * 发送人名称
     */
    createdByName?: string;

    /**
     * 发送时间
     */
    createdDt?: string;
}

/**
 * 我的消息分类计数，对齐后端 MessageCountResult
 */
export interface MessageCountResult {
    /**
     * 全部条数
     */
    total: number;

    /**
     * 未读条数
     */
    unread: number;

    /**
     * 已读条数
     */
    readCount: number;
}

/**
 * 查询我的消息列表
 * @param query 查询参数
 * @returns 消息分页数据
 */
export function pageMyMessageListAPI(query: MessageQuery): Promise<ApiResult<PageData<MessageRow>> | undefined> {
    return request<PageData<MessageRow>>({
        url: '/sys/message/pageMyList',
        method: 'get',
        params: query
    });
}

/**
 * 查询我的消息分类计数，覆盖全部、未读、已读
 * @returns 分类计数
 */
export function queryMyMessageCountAPI(): Promise<ApiResult<MessageCountResult> | undefined> {
    return request<MessageCountResult>({
        url: '/sys/message/myCount',
        method: 'get'
    });
}

/**
 * 标记消息已读，已读状态在服务端持久化，重复调用幂等
 * @param data 消息参数，含 id
 * @returns 仅状态信封
 */
export function readMessageAPI(data: MessageOperateForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/message/read',
        method: 'post',
        params: data
    });
}

/**
 * 分页查询消息列表
 * @param query 查询参数
 * @returns 消息分页数据
 */
export function pageMessageListAPI(query: MessageQuery): Promise<ApiResult<PageData<MessageRow>> | undefined> {
    return request<PageData<MessageRow>>({
        url: '/sys/message/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 发送消息
 * @param data 消息参数
 * @returns 仅状态信封
 */
export function sendMessageAPI(data: MessageForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/message/send',
        method: 'post',
        params: data
    });
}

/**
 * 删除消息
 * @param data 删除参数，含 id
 * @returns 仅状态信封
 */
export function deleteMessageAPI(data: MessageOperateForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/message/delete',
        method: 'post',
        params: data
    });
}
