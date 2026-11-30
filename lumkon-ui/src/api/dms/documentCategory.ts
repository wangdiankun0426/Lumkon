/**
 * DMS 文档分类接口
 * 知识库与图谱归属对象下的多级目录树管理，字段对齐后端 DocumentCategoryController
 *
 * @author wangdiankun
 * @since 2026-11-30
 */
import { request } from '@/api/request';
import type { ApiResult } from '@/types/api';

/**
 * 分类树节点，对齐后端 DocumentCategoryTree
 */
export interface DocumentCategoryTreeNode {
    /**
     * 分类id
     */
    id: number;

    /**
     * 父分类id，根为0
     */
    prtId?: number;

    /**
     * 归属对象id
     */
    ownerId?: number;

    /**
     * 分类名称
     */
    name?: string;

    /**
     * 层级节点码，每层3位，文档列表按前缀穿透查询子树
     */
    code?: string;

    /**
     * 排序
     */
    orderNum?: number;

    /**
     * 分类下文档数量
     */
    documentCount?: number;

    /**
     * 子分类
     */
    children?: DocumentCategoryTreeNode[];
}

/**
 * 分类写操作参数，对齐后端 DocumentCategoryVO
 */
export interface DocumentCategorySaveParams {
    /**
     * 分类id，修改与删除时必填
     */
    id?: number;

    /**
     * 归属对象id，新增时必填
     */
    ownerId?: number;

    /**
     * 分类名称
     */
    name?: string;

    /**
     * 父分类id，根传0或不传
     */
    prtId?: number;

    /**
     * 排序
     */
    orderNum?: number;
}

/**
 * 查询归属对象下的分类树
 * @param ownerId 归属对象id
 * @returns 分类树信封
 */
export function queryDocumentCategoryTreeAPI(ownerId: number): Promise<ApiResult<DocumentCategoryTreeNode[]> | undefined> {
    return request<DocumentCategoryTreeNode[]>({
        url: '/dms/category/treeList',
        method: 'get',
        params: { ownerId }
    });
}

/**
 * 新增分类
 * @param data 分类参数
 * @returns 无数据信封
 */
export function createDocumentCategoryAPI(data: DocumentCategorySaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/dms/category/create',
        method: 'post',
        params: data
    });
}

/**
 * 修改分类，可改名、排序与调整父级
 * @param data 分类参数，id 必填
 * @returns 无数据信封
 */
export function updateDocumentCategoryAPI(data: DocumentCategorySaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/dms/category/update',
        method: 'post',
        params: data
    });
}

/**
 * 删除分类，存在子分类或文档时后端拒绝
 * @param data 分类参数，id 必填
 * @returns 无数据信封
 */
export function deleteDocumentCategoryAPI(data: DocumentCategorySaveParams): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/dms/category/delete',
        method: 'post',
        params: data
    });
}
