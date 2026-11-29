/**
 * 协议内容获取与同意凭证读写收口，登录、注册、协议页共用
 *
 * @author wangdiankun
 * @since 2026-11-29
 */
import { getAgreementAPI, type AgreementDto } from '@/api/manage/auth/agreement';
import { isOk } from '@/types/api';
import { localStorageKey } from '@/utils/keyUtils';
import { tryParseAs } from '@/utils/json';

/**
 * 本地协议同意凭证
 */
export interface AgreementAck {
    /**
     * 同意的协议版本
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
    return tryParseAs<AgreementAck>(localStorage.getItem(localStorageKey.AGREEMENT_KEY));
}

/**
 * 写入本地协议同意凭证
 * @param version 同意的协议版本
 */
export function writeAgreementAck(version: string): void {
    const ack: AgreementAck = { version: version, time: Date.now() };
    localStorage.setItem(localStorageKey.AGREEMENT_KEY, JSON.stringify(ack));
}

/**
 * 清除本地协议同意凭证
 */
export function clearAgreementAck(): void {
    localStorage.removeItem(localStorageKey.AGREEMENT_KEY);
}

/**
 * 请求协议内容，失败时复位缓存
 * @returns 协议内容，失败返回 null
 */
async function loadAgreement(): Promise<AgreementDto | null> {
    const res = await getAgreementAPI();
    if (!isOk(res)) {
        cachedPromise = null;
        return null;
    }
    return res.data;
}
