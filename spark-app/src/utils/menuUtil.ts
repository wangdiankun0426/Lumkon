/**
 * 移动端菜单工具，底部导航项定义
 *
 * @author wangdiankun
 * @since 2026-11-28
 */

/**
 * 底部导航项
 */
export interface TabItem {
  /**
   * 项标识，与路由名对应
   */
  name: string;

  /**
   * 图标名
   */
  icon: string;

  /**
   * 展示文案
   */
  text: string;

  /**
   * 是否渲染为中间凸起圆钮
   */
  center?: boolean;
}

/**
 * 底部导航tab项：工作台 / 通讯录 / AI应用 / 流程 / 我的
 * @returns 导航项列表
 */
export function visibleTabs(): TabItem[] {
  return [
    {name: 'home', icon: 'home-fill', text: '工作台'},
    {name: 'contact', icon: 'man-add-fill', text: '通讯录'},
    // center：凸起圆钮，底栏视觉重心，AI 是平台的主入口
    {name: 'llm', icon: 'star-fill', text: 'AI应用', center: true},
    {name: 'flow', icon: 'file-text-fill', text: '流程'},
    {name: 'my', icon: 'account-fill', text: '我的'},
  ]
}
