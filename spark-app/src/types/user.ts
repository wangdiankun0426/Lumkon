/**
 * 登录用户信息类型，字段对齐后端 UserResult 中移动端消费的子集
 *
 * @author wangdiankun
 * @since 2026-11-28
 */

/**
 * 缓存与 store 中的当前登录用户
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
   * 部门全路径
   */
  deptPath: string;

  /**
   * 当前租户名称
   */
  tenantName: string;

  /**
   * 角色名称串
   */
  roleNames: string;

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

  /**
   * 当前租户id
   */
  currentTenantId: number;
}

/**
 * 登录接口返回的会话数据
 */
export interface LoginData {
  /**
   * 会话令牌
   */
  sessionId: string;

  /**
   * 用户信息
   */
  userInfo?: UserInfo;
}
