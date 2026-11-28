/**
 * 部门管理接口，覆盖部门树查询与增删改
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult } from '@/types/api';

/**
 * 部门表单参数，对齐后端 DepartmentVO
 */
export interface DeptForm {
    /**
     * 部门id，修改与删除时必填
     */
    id?: number;

    /**
     * 部门名称
     */
    name?: string;

    /**
     * 上级部门id
     */
    prtId?: number;

    /**
     * 部门负责人用户id
     */
    headerId?: number;

    /**
     * 部门编码
     */
    deptNum?: string;

    /**
     * 状态，1 启用 0 停用
     */
    status?: number;

    /**
     * 排序号
     */
    orderNum?: number;

    /**
     * 企业微信部门id
     */
    wecomId?: number;
}

/**
 * 部门树节点，对齐后端 DepartmentTree
 */
export interface DeptTreeNode {
    /**
     * 部门id
     */
    id: number;

    /**
     * 上级部门id
     */
    prtId?: number;

    /**
     * 部门名称
     */
    name?: string;

    /**
     * 部门编码
     */
    code?: string;

    /**
     * 部门负责人用户id
     */
    headerId?: number;

    /**
     * 部门负责人姓名
     */
    headerName?: string;

    /**
     * 部门编号
     */
    deptNum?: string;

    /**
     * 状态，1 启用 0 停用
     */
    status?: number;

    /**
     * 状态名称
     */
    statusName?: string;

    /**
     * 排序号
     */
    orderNum?: number;

    /**
     * 下级部门
     */
    children?: DeptTreeNode[];
}

/**
 * 创建部门
 * @param data 部门表单参数
 * @returns 仅状态信封
 */
export function createDeptAPI(data: DeptForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/dept/create',
        method: 'post',
        params: data
    });
}

/**
 * 查询部门树
 * @returns 部门树数组
 */
export function treeDeptAPI(): Promise<ApiResult<DeptTreeNode[]> | undefined> {
    return request<DeptTreeNode[]>({
        url: '/sys/dept/tree',
        method: 'get'
    });
}

/**
 * 修改部门
 * @param data 部门表单参数，含部门 id
 * @returns 仅状态信封
 */
export function updateDeptAPI(data: DeptForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/dept/update',
        method: 'post',
        params: data
    });
}

/**
 * 删除部门
 * @param data 删除参数，含部门 id
 * @returns 仅状态信封
 */
export function deleteDeptAPI(data: DeptForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/dept/delete',
        method: 'post',
        params: data
    });
}
