/**
 * 登录用户与会话类型，字段对齐后端 UserResult 中 PC 端消费子集
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import type { MenuNode } from '@/types/menu';

/**
 * 当前登录用户
 */
export interface UserInfo {
  /**
   * 用户id
   */
  id: number;

  /**
   * 姓名
   */
  name: string;

  /**
   * 登录名
   */
  loginName: string;

  /**
   * 账号标识
   */
  account: string;

  /**
   * 部门名称
   */
  deptName: string;

  /**
   * 部门全路径
   */
  deptPath: string;

  /**
   * 当前租户名称
   */
  tenantName: string;

  /**
   * 当前租户id
   */
  currentTenantId: number;

  /**
   * 手机号
   */
  phone: string;

  /**
   * 邮箱
   */
  email: string;

  /**
   * 性别名称
   */
  sexName: string;
}

/**
 * 登录接口返回的会话数据
 */
export interface LoginData {
  /**
   * 会话令牌
   */
  sessionId: string;
}

/**
 * /auth/session 返回的会话数据，含动态路由与权限串
 */
export interface SessionData extends UserInfo {
  /**
   * 角色类型位值，组织管理员含 2 位
   */
  roleType?: number;

  /**
   * 账号类型，2为系统管理员
   */
  accountType?: number;

  /**
   * 操作权限串集合，*:*:* 为全权限
   */
  permissions?: string[];

  /**
   * 后端菜单树
   */
  routers?: MenuNode[];
}
