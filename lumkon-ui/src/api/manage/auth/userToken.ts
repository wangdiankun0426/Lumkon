/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 访问令牌接口，覆盖 Word 插件令牌的申请、我的令牌列表与吊销
 *
 * @author wangdiankun
 * @since 2026-12-05
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 访问令牌行，对应后端 UserTokenResult
 */
export interface UserTokenRow {
    /**
     * 令牌id
     */
    id?: number;

    /**
     * 令牌名称
     */
    name?: string;

    /**
     * 令牌前缀，用于辨认是哪一个令牌
     */
    tokenPrefix?: string;

    /**
     * 过期时间
     */
    expiresDt?: string;

    /**
     * 最近使用时间
     */
    lastUsedDt?: string;

    /**
     * 创建时间
     */
    createdDt?: string;
}

/**
 * 创建访问令牌参数，对应后端 UserTokenVO
 */
export interface UserTokenCreateParams {
    /**
     * 令牌名称
     */
    name?: string;

    /**
     * 有效天数，后端限制 1-365，缺省 90 天
     */
    expireDays?: number;
}

/**
 * 吊销访问令牌参数，后端绑定 UserTokenVO，仅消费 id
 */
export interface UserTokenRevokeParams {
    /**
     * 令牌id
     */
    id?: number;
}

/**
 * 访问令牌查询参数，对应后端 UserTokenQuery，userId 由服务端按会话收口
 */
export interface UserTokenQuery {
    /**
     * 令牌名称，模糊匹配
     */
    name?: string;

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
 * 查询我的访问令牌
 * @param query 查询参数
 * @returns 令牌分页数据
 */
export function pageUserTokenAPI(query: UserTokenQuery): Promise<ApiResult<PageData<UserTokenRow>> | undefined> {
    return request<PageData<UserTokenRow>>({
        url: '/sys/userToken/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 创建访问令牌，明文只在本次响应中返回
 * @param data 令牌参数
 * @returns 明文令牌
 */
export function createUserTokenAPI(data: UserTokenCreateParams): Promise<ApiResult<string> | undefined> {
    return request<string>({
        url: '/sys/userToken/create',
        method: 'post',
        params: data
    });
}

/**
 * 吊销访问令牌
 * @param data 令牌参数
 * @returns 仅状态信封
 */
export function revokeUserTokenAPI(data: UserTokenRevokeParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/userToken/revoke',
        method: 'post',
        params: data
    });
}
