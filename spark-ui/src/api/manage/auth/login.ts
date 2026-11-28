/**
 * 登录认证接口，覆盖登录登出、验证码、一次性密钥、强制退出与会话查询
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult } from '@/types/api';
import type { LoginData, SessionData } from '@/types/user';

/**
 * 登录参数，对齐后端 LoginVO，按登录类型取用不同字段
 */
export interface LoginForm {
    /**
     * 登录名，账号密码登录必填，第三方免密登录复用该字段携带授权码
     */
    loginName?: string;

    /**
     * 密码，经 DES 一次性密钥加密后的密文
     */
    password?: string;

    /**
     * 手机号，短信登录必填
     */
    phone?: string;

    /**
     * 邮箱，邮箱登录必填
     */
    email?: string;

    /**
     * 登录类型，1 账号密码，2 短信，3 邮箱，4 第三方免密
     */
    loginType?: number;

    /**
     * 登录平台，web 传 1，桌面端传 3，第三方跳转传 4
     */
    loginPlatform?: number;

    /**
     * 验证码标识，取验证码接口返回的 uuid
     */
    validateId?: string;

    /**
     * 验证码值
     */
    validateValue?: string;

    /**
     * 一次性加密密钥标识，密码类请求必带
     */
    keyId?: string;

    /**
     * 租户标识，第三方免密跳转携带，服务端登录时按账号重新计算
     */
    tenantId?: number;
}

/**
 * 强制退出参数，对齐后端 LoginVO 中退出生效的字段
 */
export interface ForceLogoutForm {
    /**
     * 待退出的会话标识
     */
    sessionId: string;
}

/**
 * 短信验证码查询参数
 */
export interface SmsCodeQuery {
    /**
     * 接收验证码的手机号
     */
    phone: string;
}

/**
 * 邮箱验证码查询参数
 */
export interface EmailCodeQuery {
    /**
     * 接收验证码的邮箱
     */
    email: string;
}

/**
 * 一次性加密密钥，对应后端 EncryptKey
 */
export interface EncryptKeyResult {
    /**
     * 密钥标识
     */
    keyId: string;

    /**
     * 一次性密钥明文，仅用于前端 DES 加密不落盘
     */
    key: string;
}

/**
 * 图形验证码，对应后端 ValidateCode
 */
export interface ValidateCodeResult {
    /**
     * 验证码标识，登录时回传 validateId
     */
    uuid: string;

    /**
     * 验证码图片 base64 串
     */
    img: string;
}

/**
 * 短信与邮箱验证码返回，仅含验证码标识
 */
export interface MsgCodeResult {
    /**
     * 验证码标识，登录时回传 validateId
     */
    uuid: string;
}

/**
 * 登录
 * @param data 登录参数
 * @returns 会话数据，含 sessionId
 */
export function loginAPI(data: LoginForm): Promise<ApiResult<LoginData> | undefined> {
    return request<LoginData>({
        url: '/auth/login',
        method: 'post',
        params: data
    });
}

/**
 * 查询一次性加密密钥
 * @returns 密钥与密钥标识
 */
export function getEncryptKeyAPI(): Promise<ApiResult<EncryptKeyResult> | undefined> {
    return request<EncryptKeyResult>({
        url: '/auth/encryptKey',
        method: 'post'
    });
}

/**
 * 登出
 * @returns 仅状态信封
 */
export function logoutAPI(): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/auth/logout',
        method: 'post'
    });
}

/**
 * 查询图形验证码
 * @returns 验证码标识与图片
 */
export function getValidateCodeAPI(): Promise<ApiResult<ValidateCodeResult> | undefined> {
    return request<ValidateCodeResult>({
        url: '/auth/validateCode',
        method: 'get'
    });
}

/**
 * 查询短信验证码
 * @param param 含手机号的查询参数
 * @returns 验证码标识
 */
export function getSmsCodeAPI(param: SmsCodeQuery): Promise<ApiResult<MsgCodeResult> | undefined> {
    return request<MsgCodeResult>({
        url: '/auth/smsCode',
        method: 'get',
        params: param
    });
}

/**
 * 查询邮箱验证码
 * @param param 含邮箱的查询参数
 * @returns 验证码标识
 */
export function getEmailCodeAPI(param: EmailCodeQuery): Promise<ApiResult<MsgCodeResult> | undefined> {
    return request<MsgCodeResult>({
        url: '/auth/emailCode',
        method: 'get',
        params: param
    });
}

/**
 * 强制退出指定在线会话
 * @param data 含会话标识的参数
 * @returns 仅状态信封
 */
export function forceLogoutAPI(data: ForceLogoutForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/auth/forceLogout',
        method: 'post',
        params: data
    });
}

/**
 * 查询当前登录会话，含用户信息、权限串与动态路由菜单
 * @returns 会话用户数据
 */
export function getSessionAPI(): Promise<ApiResult<SessionData> | undefined> {
    return request<SessionData>({
        url: '/auth/session',
        method: 'get'
    });
}
