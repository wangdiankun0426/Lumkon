/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 登录认证接口，覆盖登录登出、验证码与一次性密钥
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult } from '@/types/api';
import type { LoginData, UserInfo } from '@/types/user';

/**
 * 一次性加密密钥，对应后端 EncryptKey
 */
export interface EncryptKeyResult {
  /**
   * 密钥id
   */
  keyId: string;

  /**
   * 一次性密钥
   */
  key: string;
}

/**
 * 图形验证码
 */
export interface ValidateCodeResult {
  /**
   * 验证码标识
   */
  uuid: string;

  /**
   * 图片base64串
   */
  img: string;
}

/**
 * 短信与邮箱验证码
 */
export interface MsgCodeResult {
  /**
   * 验证码标识
   */
  uuid: string;
}

/**
 * 登录
 * @param data 登录参数
 * @returns 会话数据
 */
export function loginAPI(data: Record<string, unknown>): Promise<ApiResult<LoginData> | undefined> {
  return request<LoginData>({
    url: '/auth/login',
    method: 'post',
    params: data
  });
}

/**
 * 查询一次性加密密钥
 * @returns 密钥与密钥id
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
 * @returns 验证码标识与图片base64
 */
export function getValidateCodeAPI(): Promise<ApiResult<ValidateCodeResult> | undefined> {
  return request<ValidateCodeResult>({
    url: '/auth/validateCode',
    method: 'get'
  });
}

/**
 * 查询短信验证码
 * @param param 含 phone 的查询参数
 * @returns 验证码标识
 */
export function getSmsCodeAPI(param: Record<string, unknown>): Promise<ApiResult<MsgCodeResult> | undefined> {
  return request<MsgCodeResult>({
    url: '/auth/smsCode',
    method: 'get',
    params: param
  });
}

/**
 * 查询邮箱验证码
 * @param param 含 email 的查询参数
 * @returns 验证码标识
 */
export function getEmailCodeAPI(param: Record<string, unknown>): Promise<ApiResult<MsgCodeResult> | undefined> {
  return request<MsgCodeResult>({
    url: '/auth/emailCode',
    method: 'get',
    params: param
  });
}

/**
 * 查询当前会话用户信息
 * @returns 登录用户信息
 */
export function getSessionAPI(): Promise<ApiResult<UserInfo> | undefined> {
  return request<UserInfo>({
    url: '/auth/session',
    method: 'get'
  });
}
