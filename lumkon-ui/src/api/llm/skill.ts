/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 技能接口，覆盖技能分页检索、详情与增删改
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 技能文件行，对应后端 SkillFileResult
 */
export interface SkillFileRow {
    /**
     * 文件id
     */
    id?: number;

    /**
     * 技能id
     */
    skillId?: number;

    /**
     * 文件虚拟路径
     */
    filePath?: string;

    /**
     * 文件用途描述
     */
    description?: string;

    /**
     * 文件内容
     */
    content?: string;

    /**
     * 排序
     */
    sort?: number;
}

/**
 * 技能行，对应后端 SkillResult
 */
export interface SkillRow {
    /**
     * 技能id
     */
    id?: number;

    /**
     * 名称，唯一
     */
    name?: string;

    /**
     * 一句话描述，注入装配目录供模型判断是否命中
     */
    description?: string;

    /**
     * 技能主文件，Markdown
     */
    content?: string;

    /**
     * 状态：1:启用，-1:禁用
     */
    status?: number;

    /**
     * 状态名称
     */
    statusName?: string;

    /**
     * 创建时间
     */
    createdDt?: string;

    /**
     * 技能文件列表，详情接口返回
     */
    files?: SkillFileRow[];
}

/**
 * 技能分页查询参数，对应后端 SkillQuery，附 BaseQuery 分页字段
 */
export interface SkillQuery {
    /**
     * 名称，模糊匹配
     */
    name?: string;

    /**
     * 状态
     */
    status?: number;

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
 * 技能详情查询参数，后端绑定 SkillQuery，仅消费 id
 */
export interface SkillDetailQuery {
    /**
     * 技能id
     */
    id?: number;
}

/**
 * 技能创建/修改参数，对应后端 SkillVO，走请求体，files 为 JSON 字符串
 */
export interface SkillSaveParams {
    /**
     * 技能id，修改时必传
     */
    id?: number;

    /**
     * 名称，唯一
     */
    name?: string;

    /**
     * 一句话描述
     */
    description?: string;

    /**
     * 技能主文件，Markdown
     */
    content?: string;

    /**
     * 状态：1:启用，-1:禁用
     */
    status?: number;

    /**
     * 技能文件列表，JSON 字符串
     */
    files?: string;
}

/**
 * 技能删除参数，后端绑定 SkillVO，仅消费 id
 */
export interface SkillDeleteParams {
    /**
     * 技能id
     */
    id?: number;
}

/**
 * 创建技能
 * @param data 技能表单数据
 * @returns 仅状态信封
 */
export function createSkillAPI(data: SkillSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/llm/skill/create',
        method: 'post',
        data: data
    });
}

/**
 * 分页查询技能
 * @param query 查询参数
 * @returns 技能分页数据
 */
export function pageSkillListAPI(query: SkillQuery): Promise<ApiResult<PageData<SkillRow>> | undefined> {
    return request<PageData<SkillRow>>({
        url: '/llm/skill/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 修改技能
 * @param data 技能表单数据
 * @returns 仅状态信封
 */
export function updateSkillAPI(data: SkillSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/llm/skill/update',
        method: 'post',
        data: data
    });
}

/**
 * 删除技能
 * @param data { id } 技能id
 * @returns 仅状态信封
 */
export function deleteSkillAPI(data: SkillDeleteParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/llm/skill/delete',
        method: 'post',
        params: data
    });
}

/**
 * 查询技能详情，含文件列表
 * @param query { id } 技能id
 * @returns 技能详情
 */
export function querySkillDetailAPI(query: SkillDetailQuery): Promise<ApiResult<SkillRow> | undefined> {
    return request<SkillRow>({
        url: '/llm/skill/detail',
        method: 'get',
        params: query
    });
}
