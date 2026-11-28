/**
 * 权限模块 - 后端菜单树驱动动态路由与操作权限
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import type { ActionTree, GetterTree, MutationTree } from 'vuex';
import { isDesktop } from '@desktop/env';
import type { MenuNode } from '@/types/menu';
import type { RootState } from '../index';

/**
 * 守卫挂载用的路由节点，component 在挂载前允许未解析
 */
export interface PermissionRoute {
  /**
   * 路由路径
   */
  path: string;

  /**
   * 路由名称，取菜单编码
   */
  name?: string;

  /**
   * 模块重定向目标
   */
  redirect?: string;

  /**
   * 页面组件
   */
  component: unknown;

  /**
   * 路由元信息
   */
  meta: { title?: string; icon?: string; code?: string; hidden?: boolean };

  /**
   * 平铺子路由
   */
  children: PermissionRoute[];
}

type ComponentLoader = () => Promise<unknown>;

// 懒加载页面组件映射，键为相对 src 无后缀路径，与后端菜单 component 串一致
const pageModules = import.meta.glob('@/pages/**/*.vue');
const viewModules = import.meta.glob('@/views/**/*.vue');
const componentMap: Record<string, ComponentLoader> = {};
const allModules = { ...pageModules, ...viewModules };
Object.keys(allModules).forEach(key => {
  const loader = allModules[key];
  const idx = key.indexOf('src/');
  const rel = idx >= 0 ? key.slice(idx + 4) : key.replace(/^@\//, '');
  if (loader) {
    componentMap[rel.replace(/\.vue$/, '')] = loader as ComponentLoader;
  }
});

export interface PermissionState {
  /**
   * 操作权限串集合
   */
  permissions: string[];

  /**
   * 后端菜单树
   */
  menuTree: MenuNode[];

  /**
   * 已生成的模块路由
   */
  routes: PermissionRoute[];

  /**
   * 动态路由是否已生成
   */
  routesGenerated: boolean;
}

const state = (): PermissionState => ({
  permissions: [],
  menuTree: [],
  routes: [],
  routesGenerated: false,
});

const mutations: MutationTree<PermissionState> = {
  SET_PERMISSIONS(state, permissions: string[]) {
    state.permissions = permissions;
  },
  SET_MENU_TREE(state, menuTree: MenuNode[]) {
    state.menuTree = menuTree;
  },
  SET_ROUTES(state, routes: PermissionRoute[]) {
    state.routes = routes;
  },
  SET_ROUTES_GENERATED(state, generated: boolean) {
    state.routesGenerated = generated;
  },
  RESET(state) {
    state.permissions = [];
    state.menuTree = [];
    state.routes = [];
    state.routesGenerated = false;
  },
};

/**
 * 解析组件串为懒加载函数，未命中告警并跳过
 * @param component 相对 src 无后缀组件路径
 * @returns 懒加载函数，未命中为 undefined
 */
function resolveComponent(component?: string): ComponentLoader | undefined {
  if (!component) {
    return undefined;
  }
  const loader = componentMap[component];
  if (!loader) {
    console.warn('route component miss, component=' + component);
    return undefined;
  }
  return loader;
}

/**
 * 取首个非隐藏子路由作为模块重定向目标
 * @param children 子路由数组
 * @returns 重定向路径，全隐藏为 undefined
 */
function firstReachable(children: PermissionRoute[]): string | undefined {
  const target = children.find(child => !child.meta.hidden);
  return target ? target.path : undefined;
}

/**
 * 递归收集叶子菜单为平铺子路由，分组目录无组件仅向下递归
 * @param nodes 菜单节点数组
 * @param out 收集结果数组
 */
function collectLeafMenus(nodes: MenuNode[], out: PermissionRoute[]): void {
  nodes.forEach(node => {
    if (node.path && node.component) {
      const comp = resolveComponent(node.component);
      if (comp) {
        out.push({
          path: node.path,
          name: node.code,
          component: comp,
          meta: { title: node.title, hidden: node.hidden, icon: node.icon, code: node.code },
          children: [],
        });
      }
    }
    if (node.children && node.children.length) {
      collectLeafMenus(node.children, out);
    }
  });
}

/**
 * 将模块菜单树转为 vue-router 模块路由，分组目录拍平为平铺子路由
 * @param menuTree 后端菜单树
 * @returns 可挂载的模块路由
 */
function buildRoutes(menuTree: MenuNode[]): PermissionRoute[] {
  const routes: PermissionRoute[] = [];
  menuTree.forEach(mod => {
    if (!mod.path) {
      return;
    }
    const children: PermissionRoute[] = [];
    collectLeafMenus(mod.children || [], children);
    const route: PermissionRoute = {
      path: mod.path,
      name: mod.code,
      redirect: firstReachable(children),
      meta: { title: mod.title, icon: mod.icon, code: mod.code },
      component: undefined,
      children,
    };
    // 桌面端首页由独立外壳承担导航，避免双份侧栏
    if (mod.code === 'module.home' && isDesktop) {
      route.component = () => import('@desktop/pages/homeContainer.vue');
    } else {
      route.component = resolveComponent(mod.component);
    }
    // 模块组件缺失时跳过，避免挂载空组件路由致白屏
    if (!route.component) {
      return;
    }
    routes.push(route);
  });
  return routes;
}

const actions: ActionTree<PermissionState, RootState> = {
  /**
   * 由后端菜单树生成动态路由并缓存权限串
   * @param routers 后端菜单树
   * @param permissions 操作权限串集合
   * @returns 可挂载的模块路由
   */
  generateRoutes({ commit }, { routers, permissions }: { routers?: MenuNode[]; permissions?: string[] }) {
    const menuTree = routers || [];
    commit('SET_PERMISSIONS', permissions || []);
    commit('SET_MENU_TREE', menuTree);
    const accessRoutes = buildRoutes(menuTree);
    commit('SET_ROUTES', accessRoutes);
    commit('SET_ROUTES_GENERATED', true);
    return Promise.resolve(accessRoutes);
  },
  reset({ commit }) {
    commit('RESET');
  },
};

const getters: GetterTree<PermissionState, RootState> = {
  permissions: state => state.permissions,
  menuTree: state => state.menuTree,
  routes: state => state.routes,
  routesGenerated: state => state.routesGenerated,
  // 落地页取首个模块的首个可达菜单，站点管理员无首页模块时自然落到站点管理
  defaultPath: state => {
    const first = state.routes.find(route => route.redirect);
    return first ? first.redirect : undefined;
  },
  hasPermi: state => (perm: string) => {
    return state.permissions.includes('*:*:*') || state.permissions.includes(perm);
  },
};

export default {
  namespaced: true,
  state,
  mutations,
  actions,
  getters,
};
