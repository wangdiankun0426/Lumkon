/**
 * 用户管理接口，覆盖用户增删改查、详情与改密
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 用户查询参数，对齐后端 UserQuery
 */
export interface UserQuery {
    /**
     * 用户id
     */
    id?: number;

    /**
     * 用户id集合，逗号分隔串
     */
    ids?: string;

    /**
     * 姓名
     */
    name?: string;

    /**
     * 登录名
     */
    loginName?: string;

    /**
     * 手机号
     */
    phone?: string;

    /**
     * 邮箱
     */
    email?: string;

    /**
     * 性别，1 男 2 女
     */
    sex?: number;

    /**
     * 状态，1 启用 0 停用
     */
    status?: number;

    /**
     * 部门id
     */
    deptId?: number;

    /**
     * 部门id集合，逗号分隔串
     */
    deptIds?: string;

    /**
     * 排除的用户id，角色选人时排除已有成员
     */
    excludeId?: number;

    /**
     * 是否分页，false 查全量
     */
    page?: boolean;

    /**
     * 页码
     */
    pageNo?: number;

    /**
     * 每页条数
     */
    pageSize?: number;
}

/**
 * 用户表单参数，对齐后端 UserVO，集合字段以逗号分隔串传递
 */
export interface UserForm {
    /**
     * 用户id，修改与删除时必填
     */
    id?: number;

    /**
     * 用户id集合，逗号分隔串，批量删除用
     */
    ids?: string;

    /**
     * 姓名
     */
    name?: string;

    /**
     * 登录名
     */
    loginName?: string;

    /**
     * 归属租户id
     */
    tenantId?: number;

    /**
     * 部门id
     */
    deptId?: number;

    /**
     * 角色id集合，逗号分隔串
     */
    roleIds?: string;

    /**
     * 手机号
     */
    phone?: string;

    /**
     * 邮箱
     */
    email?: string;

    /**
     * 性别，1 男 2 女
     */
    sex?: number;

    /**
     * 状态，1 启用 0 停用
     */
    status?: number;

    /**
     * 账号类型
     */
    accountType?: number;

    /**
     * 企业微信成员标识
     */
    wecomId?: string;
}

/**
 * 修改密码参数，对齐后端 UserVO 中改密生效的字段
 */
export interface UpdatePasswordForm {
    /**
     * 原密码，DES 密文
     */
    oldPassword: string;

    /**
     * 新密码，DES 密文
     */
    newPassword: string;

    /**
     * 一次性加密密钥标识，两个密码字段共用
     */
    keyId: string;
}

/**
 * 用户数据行，对齐后端 UserResult 中前端消费字段
 */
export interface UserRow {
    /**
     * 用户id
     */
    id: number;

    /**
     * 姓名
     */
    name?: string;

    /**
     * 登录名
     */
    loginName?: string;

    /**
     * 部门id
     */
    deptId?: number;

    /**
     * 部门名称
     */
    deptName?: string;

    /**
     * 部门全路径
     */
    deptPath?: string;

    /**
     * 租户名称
     */
    tenantName?: string;

    /**
     * 当前租户id
     */
    currentTenantId?: number;

    /**
     * 角色id集合
     */
    roleIds?: number[];

    /**
     * 角色名称拼接串
     */
    roleNames?: string;

    /**
     * 手机号
     */
    phone?: string;

    /**
     * 邮箱
     */
    email?: string;

    /**
     * 性别，1 男 2 女
     */
    sex?: number;

    /**
     * 性别名称
     */
    sexName?: string;

    /**
     * 头像地址
     */
    avatar?: string;

    /**
     * 状态，1 启用 0 停用
     */
    status?: number;

    /**
     * 状态名称
     */
    statusName?: string;

    /**
     * 账号类型
     */
    accountType?: number;

    /**
     * 账号类型名称
     */
    accountTypeName?: string;

    /**
     * 企业微信成员标识
     */
    wecomId?: string;

    /**
     * 角色类型位值
     */
    roleType?: number;

    /**
     * 创建人名称
     */
    createdByName?: string;

    /**
     * 创建时间
     */
    createdDt?: string;
}

/**
 * 查询用户详情
 * @param query 查询参数，含用户 id
 * @returns 用户详情
 */
export function userDetailAPI(query: UserQuery): Promise<ApiResult<UserRow> | undefined> {
    return request<UserRow>({
        url: '/sys/user/detail',
        method: 'get',
        params: query
    });
}

/**
 * 分页查询用户列表
 * @param query 查询参数
 * @returns 用户分页数据
 */
export function pageUserListAPI(query: UserQuery): Promise<ApiResult<PageData<UserRow>> | undefined> {
    return request<PageData<UserRow>>({
        url: '/sys/user/pageList',
        method: 'get',
        params: query
    });
}

/**
 * 创建用户
 * @param data 用户表单参数
 * @returns 新建用户id
 */
export function createUserAPI(data: UserForm): Promise<ApiResult<number> | undefined> {
    return request<number>({
        url: '/sys/user/create',
        method: 'post',
        params: data
    });
}

/**
 * 修改用户
 * @param data 用户表单参数，含用户 id
 * @returns 仅状态信封
 */
export function updateUserAPI(data: UserForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/user/update',
        method: 'post',
        params: data
    });
}

/**
 * 删除用户
 * @param data 删除参数，含用户 id
 * @returns 仅状态信封
 */
export function deleteUserAPI(data: UserForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/user/delete',
        method: 'post',
        params: data
    });
}

/**
 * 修改密码
 * @param data 改密参数，原密码与新密码均为 DES 密文
 * @returns 仅状态信封
 */
export function updatePasswordAPI(data: UpdatePasswordForm): Promise<ApiResult<null> | undefined> {
    return request<null>({
        url: '/sys/user/updatePassword',
        method: 'post',
        params: data
    });
}

/**
 * 上传头像，multipart 文件走统一请求通道，后端 @RequestParam file 接收
 * @param file 头像文件
 * @returns 仅状态信封
 */
export function uploadAvatarAPI(file: File): Promise<ApiResult<null> | undefined> {
    const form = new FormData();
    form.append('file', file);
    return request<null>({
        url: '/sys/user/upload/avatar',
        method: 'post',
        data: form
    });
}
