import 'vue-router';

/**
 * 路由 meta 增强，字段集合与后端菜单树一致
 */
declare module 'vue-router' {
  interface RouteMeta {
    /**
     * 页面标题，用于 document.title
     */
    title?: string;

    /**
     * 菜单图标名
     */
    icon?: string;

    /**
     * 菜单编码，守卫据此清理上一身份残留路由
     */
    code?: string;

    /**
     * 是否在菜单中隐藏
     */
    hidden?: boolean;
  }
}
