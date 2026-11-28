/**
 * 用户注册接口
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult } from '@/types/api';

/**
 * 注册参数，对齐后端 RegisterVO
 */
export interface RegisterForm {
    /**
     * 登录名
     */
    loginName: string;

    /**
     * 密码，经 DES 一次性密钥加密后的密文
     */
    password: string;

    /**
     * 一次性加密密钥标识
     */
    keyId: string;

    /**
     * 验证码标识，取图形验证码接口返回的 uuid
     */
    validateId: string;

    /**
     * 验证码值
     */
    validateValue: string;

    /**
     * 性别，1 男 2 女
     */
    sex?: number;
}

/**
 * 用户注册
 * @param data 注册参数
 * @returns 仅状态信封
 */
export function registerAPI(data: RegisterForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/auth/register',
        method: 'post',
        params: data
    });
}
