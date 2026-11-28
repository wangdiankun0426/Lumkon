/**
 * 企业微信外部集成接口
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult } from '@/types/api';

/**
 * 同步企业微信组织架构
 * @returns 同步结果，后端无业务数据
 */
export function syncWeComOrgAPI(): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/weCom/syncOrg',
        method: 'get'
    });
}
