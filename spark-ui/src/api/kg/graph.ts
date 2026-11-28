/**
 * +++/\_/\
 * + ( °w° )=
 * +++)   (  //
 * + (__ __)//
 *
 * 知识图谱接口，覆盖图谱分页检索、详情、增删改、重抽、可视化展开统计与社区报告
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 知识图谱行，对应后端 KgGraphResult
 */
export interface KgGraphRow {
    /**
     * 图谱id
     */
    id?: number;

    /**
     * 所属部门id
     */
    deptId?: number;

    /**
     * 图谱名称
     */
    name?: string;

    /**
     * 图谱描述
     */
    description?: string;

    /**
     * 实体类型 schema，JSON 数组字符串
     */
    entityTypes?: string;

    /**
     * 关系类型 schema，JSON 数组字符串
     */
    relationTypes?: string;

    /**
     * 抽取模型id
     */
    extractModelId?: number;

    /**
     * 抽取模型名称
     */
    extractModelName?: string;

    /**
     * 块大小
     */
    chunkSize?: number;

    /**
     * 块重叠
     */
    overlap?: number;

    /**
     * 状态
     */
    status?: number;

    /**
     * 状态名称
     */
    statusName?: string;

    /**
     * 社区报告状态：1未生成 2生成中 3已生成 -1失败
     */
    communityStatus?: number;

    /**
     * 社区报告生成时间
     */
    communityDt?: string;

    /**
     * 创建时间
     */
    createdDt?: string;

    /**
     * 创建人名称
     */
    createdByName?: string;
}

/**
 * 社区报告行，对应后端 KgCommunityResult
 */
export interface KgCommunityRow {
    /**
     * 报告id
     */
    id?: number;

    /**
     * 图谱id
     */
    graphId?: number;

    /**
     * 社区编号
     */
    communityId?: number;

    /**
     * 社区主题名
     */
    title?: string;

    /**
     * 社区综述报告
     */
    report?: string;

    /**
     * 社区实体数量
     */
    entityCount?: number;

    /**
     * 创建时间
     */
    createdDt?: string;
}

/**
 * 可视化展开子图节点，对应后端 expand 接口 nodes 元素
 */
export interface KgVisualNodeRow {
    /**
     * 实体id
     */
    id?: number;

    /**
     * 实体名称
     */
    name?: string;

    /**
     * 实体类型
     */
    type?: string;

    /**
     * 实体描述
     */
    description?: string;

    /**
     * 图谱id
     */
    graphId?: number;
}

/**
 * 可视化展开子图边，对应后端 expand 接口 edges 元素
 */
export interface KgVisualEdgeRow {
    /**
     * 关系id
     */
    id?: number;

    /**
     * 头实体id
     */
    headEntityId?: number;

    /**
     * 尾实体id
     */
    tailEntityId?: number;

    /**
     * 关系类型
     */
    relationType?: string;
}

/**
 * 可视化展开子图结果，对应后端 expand 接口返回的 Map 结构
 */
export interface KgExpandResult {
    /**
     * 子图节点列表
     */
    nodes?: KgVisualNodeRow[];

    /**
     * 子图边列表
     */
    edges?: KgVisualEdgeRow[];

    /**
     * 节点关联度，键为实体id字符串
     */
    degrees?: Record<string, number>;
}

/**
 * 图谱统计信息，对应后端 stats 接口返回的 Map 结构
 */
export interface KgGraphStatsResult {
    /**
     * 节点总数
     */
    nodeCount?: number;

    /**
     * 边总数
     */
    edgeCount?: number;

    /**
     * 实体类型分布，键为类型名
     */
    typeDistribution?: Record<string, number>;

    /**
     * 连通分量数，统计失败为 -1
     */
    componentCount?: number;
}

/**
 * 图谱分页查询参数，对应后端 KgGraphQuery，附 BaseQuery 分页字段
 */
export interface KgGraphPageQuery {
    /**
     * 图谱名称，模糊匹配
     */
    name?: string;

    /**
     * 状态（0-禁用 1-启用）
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
 * 图谱详情查询参数，后端绑定 KgGraphQuery，仅消费 id
 */
export interface KgGraphDetailQuery {
    /**
     * 图谱id
     */
    id?: number;
}

/**
 * 图谱创建/修改参数，对应后端 KgGraphVO
 */
export interface KgGraphSaveParams {
    /**
     * 图谱id，修改时必传
     */
    id?: number;

    /**
     * 图谱名称
     */
    name?: string;

    /**
     * 图谱描述
     */
    description?: string;

    /**
     * 实体类型 schema，JSON 数组字符串
     */
    entityTypes?: string;

    /**
     * 关系类型 schema，JSON 数组字符串
     */
    relationTypes?: string;

    /**
     * 抽取模型id
     */
    extractModelId?: number;

    /**
     * 块大小
     */
    chunkSize?: number;

    /**
     * 块重叠
     */
    overlap?: number;

    /**
     * 状态（0-禁用 1-启用）
     */
    status?: number;
}

/**
 * 图谱删除参数，后端绑定 KgGraphVO，仅消费 id
 */
export interface KgGraphDeleteParams {
    /**
     * 图谱id
     */
    id?: number;
}

/**
 * 图谱重抽参数，后端绑定 KgGraphVO，仅消费 id
 */
export interface KgGraphRebuildParams {
    /**
     * 图谱id
     */
    id?: number;
}

/**
 * 节点展开参数，后端 @RequestParam nodeId 与 depth
 */
export interface KgExpandParams {
    /**
     * 节点id
     */
    nodeId?: number;

    /**
     * 扩展深度，服务端限制 1-2
     */
    depth?: number;
}

/**
 * 社区报告生成参数，后端绑定 KgGraphVO，仅消费 id
 */
export interface CommunityGenerateParams {
    /**
     * 图谱id
     */
    id?: number;
}

/**
 * 社区报告分页查询参数，对应后端 KgCommunityQuery，附 BaseQuery 分页字段
 */
export interface CommunityPageQuery {
    /**
     * 图谱id
     */
    graphId?: number;

    /**
     * 社区编号
     */
    communityId?: number;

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
 * 社区报告详情查询参数，后端绑定 KgCommunityQuery，仅消费 id
 */
export interface CommunityDetailQuery {
    /**
     * 报告id
     */
    id?: number;
}

/**
 * 分页查询知识图谱列表
 * @param query 查询条件
 * @returns 图谱分页数据
 */
export function pageGraphListAPI(query: KgGraphPageQuery): Promise<ApiResult<PageData<KgGraphRow>> | undefined> {
    return request<PageData<KgGraphRow>>({
        url: '/kg/graph/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 查询知识图谱详情
 * @param query { id } 图谱id
 * @returns 图谱详情
 */
export function queryGraphDetailAPI(query: KgGraphDetailQuery): Promise<ApiResult<KgGraphRow> | undefined> {
    return request<KgGraphRow>({
        url: '/kg/graph/detail',
        method: 'get',
        params: query
    });
}

/**
 * 创建知识图谱
 * @param data 知识图谱信息
 * @returns 仅状态信封
 */
export function createGraphAPI(data: KgGraphSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/kg/graph/create',
        method: 'post',
        params: data
    });
}

/**
 * 修改知识图谱
 * @param data 知识图谱信息
 * @returns 仅状态信封
 */
export function updateGraphAPI(data: KgGraphSaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/kg/graph/update',
        method: 'post',
        params: data
    });
}

/**
 * 删除知识图谱
 * @param data { id } 图谱id
 * @returns 仅状态信封
 */
export function deleteGraphAPI(data: KgGraphDeleteParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/kg/graph/delete',
        method: 'post',
        params: data
    });
}

/**
 * 重新抽取知识图谱，清空实体关系并重置文档事件
 * @param data { id } 图谱id
 * @returns 仅状态信封
 */
export function rebuildGraphAPI(data: KgGraphRebuildParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/kg/graph/rebuild',
        method: 'post',
        params: data
    });
}

/**
 * 按需展开节点关联子图（可视化增量加载）
 * @param params { nodeId, depth } 展开参数
 * @returns 子图数据
 */
export function expandNodeAPI(params: KgExpandParams): Promise<ApiResult<KgExpandResult> | undefined> {
    return request<KgExpandResult>({
        url: '/kg/graph/visual/expand',
        method: 'get',
        params: params
    });
}

/**
 * 查询图谱统计信息
 * @param graphId 图谱 id
 * @returns 统计信息
 */
export function queryGraphStatsAPI(graphId: number): Promise<ApiResult<KgGraphStatsResult> | undefined> {
    return request<KgGraphStatsResult>({
        url: '/kg/graph/visual/stats',
        method: 'get',
        params: { graphId: graphId }
    });
}

/**
 * 触发生成图谱社区报告
 * @param data { id } 图谱id
 * @returns 仅状态信封
 */
export function generateCommunityReportAPI(data: CommunityGenerateParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/kg/graph/community/generate',
        method: 'post',
        params: data
    });
}

/**
 * 分页查询图谱社区报告
 * @param query { graphId, pageNo, pageSize } 查询条件
 * @returns 社区报告分页数据
 */
export function pageCommunityListAPI(query: CommunityPageQuery): Promise<ApiResult<PageData<KgCommunityRow>> | undefined> {
    return request<PageData<KgCommunityRow>>({
        url: '/kg/graph/community/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 查询社区报告详情
 * @param query { id } 报告id
 * @returns 社区报告详情
 */
export function queryCommunityDetailAPI(query: CommunityDetailQuery): Promise<ApiResult<KgCommunityRow> | undefined> {
    return request<KgCommunityRow>({
        url: '/kg/graph/community/detail',
        method: 'get',
        params: query
    });
}
