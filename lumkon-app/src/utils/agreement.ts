/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 协议内容获取与同意凭证读写收口，登录页与协议页共用
 *
 * @author wangdiankun
 * @since 2026-11-29
 */
import { getAgreementAPI, type AgreementDto } from '@/api/auth/agreement';
import { isOk } from '@/types/api';
import { localStorageKey } from '@/utils/keyUtils';

/**
 * 协议同意本地凭证，版本不一致视为未同意
 */
export interface AgreementAck {
  /**
   * 同意时的协议版本
   */
  version: string;

  /**
   * 同意时间戳
   */
  time: number;
}

// 协议为低频变更的静态内容，模块级缓存避免登录页与协议页重复请求，失败复位允许重试
let cachedPromise: Promise<AgreementDto | null> | null = null;

/**
 * 获取全量协议，成功后驻留缓存
 * @returns 协议内容，失败返回 null
 */
export function getAgreement(): Promise<AgreementDto | null> {
  if (!cachedPromise) {
    cachedPromise = loadAgreement();
  }
  return cachedPromise;
}

/**
 * 读取本地协议同意凭证
 * @returns 同意凭证，未写入返回 null
 */
export function readStoredAgreementAck(): AgreementAck | null {
  const record = uni.getStorageSync(localStorageKey.AGREEMENT) as AgreementAck | '';
  return record ? record : null;
}

/**
 * 写入本地协议同意凭证
 * @param version 同意的协议版本
 */
export function writeAgreementAck(version: string): void {
  const ack: AgreementAck = { version: version, time: Date.now() };
  uni.setStorageSync(localStorageKey.AGREEMENT, ack);
}

/**
 * 清除本地协议同意凭证
 */
export function clearAgreementAck(): void {
  uni.removeStorageSync(localStorageKey.AGREEMENT);
}

/**
 * 请求协议内容，失败时复位缓存
 * @returns 协议内容，失败返回 null
 */
async function loadAgreement(): Promise<AgreementDto | null> {
  try {
    const res = await getAgreementAPI();
    if (!isOk(res)) {
      cachedPromise = null;
      return null;
    }
    return res.data;
  } catch {
    // HTTP 级失败（断网/5xx）时 axios 直接 reject，不收口会让 rejected 缓存驻留、协议初始化回调被跳过
    cachedPromise = null;
    return null;
  }
}
