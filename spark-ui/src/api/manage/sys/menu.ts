/**
 * 菜单管理接口，覆盖菜单列表、管理树、详情、增删改与角色租户授权树
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult } from '@/types/api';

/**
 * 菜单查询参数，对齐后端 MenuQuery
 */
export interface MenuQuery {
    /**
     * 菜单id，详情查询必填
     */
    id?: number;

    /**
     * 菜单名称
     */
    name?: string;

    /**
     * 菜单编码
     */
    code?: string;

    /**
     * 父级菜单编码
     */
    parentCode?: string;

    /**
     * 菜单类型，目录 菜单 按钮等
     */
    type?: number;

    /**
     * 状态，1 启用 0 停用
     */
    status?: number;

    /**
     * 菜单归属平台，0 租户 1 站点 2 公共 3 组织
     */
    platform?: number;
}

/**
 * 菜单表单参数，对齐后端 MenuVO
 */
export interface MenuForm {
    /**
     * 菜单id，修改与删除时必填
     */
    id?: number;

    /**
     * 菜单名称
     */
    name?: string;

    /**
     * 父级菜单编码
     */
    parentCode?: string;

    /**
     * 菜单编码，动态路由清理依据
     */
    code?: string;

    /**
     * 菜单类型，目录 菜单 按钮等
     */
    type?: number;

    /**
     * 权限标识串
     */
    perms?: string;

    /**
     * 路由路径
     */
    path?: string;

    /**
     * 组件路径
     */
    component?: string;

    /**
     * 图标名
     */
    icon?: string;

    /**
     * 排序号
     */
    orderNum?: number;

    /**
     * 是否可见，1 可见 0 隐藏
     */
    visible?: number;

    /**
     * 状态，1 启用 0 停用
     */
    status?: number;

    /**
     * 菜单归属平台，0 租户 1 站点 2 公共 3 组织
     */
    platform?: number;
}

/**
 * 菜单数据行，对齐后端 Menu 实体
 */
export interface MenuRow {
    /**
     * 菜单id
     */
    id: number;

    /**
     * 菜单名称
     */
    name?: string;

    /**
     * 父级菜单编码
     */
    parentCode?: string;

    /**
     * 菜单编码
     */
    code?: string;

    /**
     * 菜单类型，目录 菜单 按钮等
     */
    type?: number;

    /**
     * 权限标识串
     */
    perms?: string;

    /**
     * 路由路径
     */
    path?: string;

    /**
     * 组件路径
     */
    component?: string;

    /**
     * 图标名
     */
    icon?: string;

    /**
     * 排序号
     */
    orderNum?: number;

    /**
     * 是否可见，1 可见 0 隐藏
     */
    visible?: number;

    /**
     * 状态，1 启用 0 停用
     */
    status?: number;

    /**
     * 菜单归属平台，0 租户 1 站点 2 公共 3 组织
     */
    platform?: number;
}

/**
 * 菜单树节点，对齐后端 MenuTree
 */
export interface MenuTreeRow {
    /**
     * 菜单id
     */
    id: number;

    /**
     * 菜单编码
     */
    code?: string;

    /**
     * 父级菜单编码
     */
    parentCode?: string;

    /**
     * 菜单名称
     */
    name?: string;

    /**
     * 菜单类型，目录 菜单 按钮等
     */
    type?: number;

    /**
     * 权限标识串
     */
    perms?: string;

    /**
     * 路由路径
     */
    path?: string;

    /**
     * 组件路径
     */
    component?: string;

    /**
     * 图标名
     */
    icon?: string;

    /**
     * 排序号
     */
    orderNum?: number;

    /**
     * 是否可见，1 可见 0 隐藏
     */
    visible?: number;

    /**
     * 状态，1 启用 0 停用
     */
    status?: number;

    /**
     * 菜单归属平台，0 租户 1 站点 2 公共 3 组织
     */
    platform?: number;

    /**
     * 子级菜单
     */
    children?: MenuTreeRow[];
}

/**
 * 查询菜单列表
 * @returns 菜单数组
 */
export function listMenuAPI(): Promise<ApiResult<MenuRow[]> | undefined> {
    return request<MenuRow[]>({
        url: '/sys/menu/list',
        method: 'get'
    });
}

/**
 * 查询菜单管理树
 * @returns 菜单树数组
 */
export function treeMenuAPI(): Promise<ApiResult<MenuTreeRow[]> | undefined> {
    return request<MenuTreeRow[]>({
        url: '/sys/menu/tree',
        method: 'get'
    });
}

/**
 * 查询菜单详情
 * @param query 查询参数，含菜单 id
 * @returns 菜单详情
 */
export function detailMenuAPI(query: MenuQuery): Promise<ApiResult<MenuRow> | undefined> {
    return request<MenuRow>({
        url: '/sys/menu/detail',
        method: 'get',
        params: query
    });
}

/**
 * 创建菜单
 * @param data 菜单表单参数
 * @returns 仅状态信封
 */
export function createMenuAPI(data: MenuForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/menu/create',
        method: 'post',
        params: data
    });
}

/**
 * 修改菜单
 * @param data 菜单表单参数，含菜单 id
 * @returns 仅状态信封
 */
export function updateMenuAPI(data: MenuForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/menu/update',
        method: 'post',
        params: data
    });
}

/**
 * 删除菜单
 * @param data 删除参数，含菜单 id
 * @returns 仅状态信封
 */
export function deleteMenuAPI(data: MenuForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/menu/delete',
        method: 'post',
        params: data
    });
}

/**
 * 查询角色授权菜单树
 * @returns 可授权范围的菜单树
 */
export function roleMenuTreeAPI(): Promise<ApiResult<MenuTreeRow[]> | undefined> {
    return request<MenuTreeRow[]>({
        url: '/sys/menu/roleTree',
        method: 'get'
    });
}

/**
 * 查询租户菜单授权树
 * @returns 站点可分配范围的菜单树
 */
export function tenantMenuTreeAPI(): Promise<ApiResult<MenuTreeRow[]> | undefined> {
    return request<MenuTreeRow[]>({
        url: '/sys/menu/tenantTree',
        method: 'get'
    });
}
