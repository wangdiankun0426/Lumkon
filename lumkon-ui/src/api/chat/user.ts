/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 聊天用户接口，覆盖通讯录我的聊天用户分页
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 聊天用户行，对应后端 ChatUserResult 在通讯录消费的字段
 */
export interface ChatUserRow {
    /**
     * 用户id
     */
    id?: number;

    /**
     * 用户名称
     */
    name?: string;

    /**
     * 部门名称
     */
    deptName?: string;

    /**
     * 部门全路径
     */
    deptPath?: string;

    /**
     * 头像
     */
    avatar?: string;

    /**
     * 聊天空间id
     */
    chatSpaceId?: number;

    /**
     * 未读消息数量
     */
    noReadCount?: number;
}

/**
 * 我的聊天用户分页查询参数，对应后端 UserQuery 检索字段
 */
export interface MyChatUserQuery {
    /**
     * 用户名称，模糊匹配
     */
    name?: string;

    /**
     * 登录名
     */
    loginName?: string;

    /**
     * 状态
     */
    status?: number;

    /**
     * 排除id
     */
    excludeId?: number;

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
 * 分页查询我的聊天用户列表，带会话空间id与未读数
 * @param query 查询参数
 * @returns 聊天用户分页数据
 */
export function pageMyChatUserListAPI(query: MyChatUserQuery): Promise<ApiResult<PageData<ChatUserRow>> | undefined> {
    return request<PageData<ChatUserRow>>({
        url: '/chat/user/pageMyList',
        method: 'get',
        params: query
    });
}
