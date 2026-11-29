/**
 * 用户协议与隐私政策接口，协议文本由后端统一维护，免登录访问
 *
 * @author wangdiankun
 * @since 2026-11-29
 */
import { request } from '@/api/request';
import type { ApiResult } from '@/types/api';

/**
 * 协议章节，对应后端 AgreementSectionResult
 */
export interface AgreementSectionDto {
    /**
     * 章节标题
     */
    heading: string;

    /**
     * 章节段落列表
     */
    paragraphs: string[];
}

/**
 * 单篇协议文本，对应后端 AgreementDocResult
 */
export interface AgreementDocDto {
    /**
     * 协议标题
     */
    title: string;

    /**
     * 单篇协议展示版本号
     */
    version: string;

    /**
     * 更新日期
     */
    updateDate: string;

    /**
     * 协议章节列表
     */
    sections: AgreementSectionDto[];
}

/**
 * 全量协议内容，对应后端 AgreementResult
 */
export interface AgreementDto {
    /**
     * 协议整体版本号，本地同意凭证按此版本失效
     */
    version: string;

    /**
     * 用户服务协议
     */
    service: AgreementDocDto;

    /**
     * 隐私政策
     */
    privacy: AgreementDocDto;
}

/**
 * 协议类型，service=用户服务协议，privacy=隐私政策
 */
export type AgreementType = 'service' | 'privacy';

/**
 * 查询用户协议与隐私政策
 * @returns 全量协议内容
 */
export function getAgreementAPI(): Promise<ApiResult<AgreementDto> | undefined> {
    return request<AgreementDto>({
        url: '/auth/agreement',
        method: 'post'
    });
}
