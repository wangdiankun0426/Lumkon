/**
 * 后端菜单树节点类型，对齐 RouterVO
 *
 * @author wangdiankun
 * @since 2026-11-28
 */

/**
 * 菜单节点，模块与叶子菜单同构
 */
export interface MenuNode {
  /**
   * 路由名称
   */
  name?: string;

  /**
   * 路由路径
   */
  path?: string;

  /**
   * 相对 src 无后缀组件路径
   */
  component?: string;

  /**
   * 是否隐藏
   */
  hidden?: boolean;

  /**
   * 重定向目标
   */
  redirect?: string;

  /**
   * 菜单标题
   */
  title?: string;

  /**
   * 图标名
   */
  icon?: string;

  /**
   * 菜单编码，动态路由清理依据
   */
  code?: string;

  /**
   * 排序号
   */
  orderNum?: number;

  /**
   * 子节点
   */
  children?: MenuNode[];
}
