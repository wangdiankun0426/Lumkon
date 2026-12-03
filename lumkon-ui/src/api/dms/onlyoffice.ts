/**
 * OnlyOffice 编辑器配置接口
 * 查询编辑器初始化配置，键名对齐后端 OnlyOfficeServiceImpl 组装的 Map
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult } from '@/types/api';

/**
 * 编辑器文档权限配置
 */
export interface OnlyOfficePermissions {
    /**
     * 是否可编辑
     */
    edit?: boolean;

    /**
     * 是否可下载
     */
    download?: boolean;

    /**
     * 是否可打印
     */
    print?: boolean;
}

/**
 * 编辑器文档区配置
 */
export interface OnlyOfficeDocumentConfig {
    /**
     * 文件拓展名
     */
    fileType?: string;

    /**
     * 编辑会话key，格式 文档id_版本号
     */
    key?: string;

    /**
     * 文档标题
     */
    title?: string;

    /**
     * 文档下载地址，携带令牌
     */
    url?: string;

    /**
     * 文档权限配置
     */
    permissions?: OnlyOfficePermissions;
}

/**
 * 编辑器用户信息
 */
export interface OnlyOfficeEditorUser {
    /**
     * 用户id
     */
    id?: string;

    /**
     * 用户名称
     */
    name?: string;
}

/**
 * 编辑器外观与行为定制
 */
export interface OnlyOfficeCustomization {
    /**
     * 是否自动保存
     */
    autosave?: boolean;

    /**
     * 是否强制保存
     */
    forcesave?: boolean;
}

/**
 * 编辑器行为配置
 */
export interface OnlyOfficeEditorConfig {
    /**
     * 编辑模式，view/edit
     */
    mode?: 'view' | 'edit';

    /**
     * 界面语言，固定 zh-CN
     */
    lang?: string;

    /**
     * 保存回调地址
     */
    callbackUrl?: string;

    /**
     * 当前编辑用户
     */
    user?: OnlyOfficeEditorUser;

    /**
     * 外观与行为定制
     */
    customization?: OnlyOfficeCustomization;
}

/**
 * OnlyOffice 编辑器完整配置，对齐后端返回 Map 键
 */
export interface OnlyOfficeConfig {
    /**
     * 文档类型，word/cell/slide/pdf
     */
    documentType?: string;

    /**
     * 编辑器容器类型，固定 desktop
     */
    type?: string;

    /**
     * OnlyOffice 服务地址，前端消费后从配置中删除
     */
    serverUrl?: string;

    /**
     * 文档区配置
     */
    document?: OnlyOfficeDocumentConfig;

    /**
     * 编辑器行为配置
     */
    editorConfig?: OnlyOfficeEditorConfig;
}

/**
 * 预览编辑器配置查询参数
 */
export interface OnlyOfficeViewConfigQuery {
    /**
     * 文档或附件id
     */
    id: number;

    /**
     * 历史版本id
     */
    versionId?: number;

    /**
     * 来源类型，文档或附件
     */
    source?: 'document' | 'attachment';
}

/**
 * 编辑编辑器配置查询参数
 */
export interface OnlyOfficeEditConfigQuery {
    /**
     * 文档id
     */
    id: number;
}

/**
 * 查询预览编辑器配置
 * @param query 查询条件
 * @returns 编辑器配置信封
 */
export function queryOnlyOfficeViewConfigAPI(query: OnlyOfficeViewConfigQuery): Promise<ApiResult<OnlyOfficeConfig> | undefined> {
    return request<OnlyOfficeConfig>({
        url: '/dms/onlyoffice/config',
        method: 'get',
        params: query
    });
}

/**
 * 查询编辑编辑器配置
 * @param query 查询条件
 * @returns 编辑器配置信封
 */
export function queryOnlyOfficeEditConfigAPI(query: OnlyOfficeEditConfigQuery): Promise<ApiResult<OnlyOfficeConfig> | undefined> {
    return request<OnlyOfficeConfig>({
        url: '/dms/onlyoffice/editConfig',
        method: 'get',
        params: query
    });
}
