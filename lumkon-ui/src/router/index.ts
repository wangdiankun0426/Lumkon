/**
 * 路由实例与全局守卫，动态路由由权限模块按后端菜单树挂载
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { createRouter, createWebHistory, createWebHashHistory } from 'vue-router';
import type { RouteRecordRaw } from 'vue-router';
import { ElMessage } from 'element-plus';
import { isDesktop } from '@desktop/env';
import store from '@/store';
import { getTyped } from '@/store/typed';
import { getSessionAPI } from '@/api/manage/auth/login';
import type { PermissionRoute } from '@/store/modules/permission';
import commonRoutes from './common.routes';
import layoutRoutes from './layout.routes';

// 桌面端用 Hash 模式兼容应用内协议
const history = isDesktop ? createWebHashHistory() : createWebHistory();

const router = createRouter({
    history,
    routes: [...commonRoutes, ...layoutRoutes],
});

// 免登录白名单
const whiteList = [
    '/login',
    '/oauthLogin',
    '/register',
    '/agreement',
    // 截图与贴图窗口是纯本地能力，不依赖会话，避免覆盖层出现前等待动态路由生成
    '/tools/screenshot',
    '/tools/pin'
];

// 清除上一身份残留的动态路由，避免切换租户或重登后旧授权路由仍可直达
function clearDynamicRoutes(): void {
    router.getRoutes().forEach(route => {
        if (route.name && route.meta && route.meta.code && router.hasRoute(route.name)) {
            router.removeRoute(route.name);
        }
    });
}

// 守卫用返回值放行或跳转，声明 next 形参后 vue-router 5 会要求必须调用它
router.beforeEach(async (to, from) => {
    document.title = to.meta.title ? `Lumkon - ${to.meta.title}` : 'Lumkon';
    // 白名单页直接放行，登录页由此挂载清残留凭证，破解 601 跳转后的循环
    if (whiteList.includes(to.path)) {
        return;
    }
    const token = getTyped('user/getToken');
    if (!token) {
        return '/login';
    }
    // 动态路由未生成时拉取会话并挂载，刷新与切换租户后由此恢复
    if (!getTyped('permission/routesGenerated')) {
        try {
            const res = await getSessionAPI();
            if (!res || res.code !== 200) {
                store.dispatch('user/logout');
                return '/login';
            }
            // 客户端仅面向普通用户，站点管理员已登录态同样拦截
            if (isDesktop && res.data?.accountType === 2) {
                store.dispatch('user/logout');
                store.dispatch('permission/reset');
                ElMessage.warning('站点管理员请使用 Web 端登录，客户端仅支持普通用户使用');
                return '/login';
            }
            store.dispatch('user/setUserInfo', { userInfo: res.data });
            // vuex dispatch 返回 Promise<unknown>，结果类型由 permission 模块 action 保证
            const accessRoutes = (await store.dispatch('permission/generateRoutes', {
                routers: res.data.routers,
                permissions: res.data.permissions,
            })) as PermissionRoute[];
            clearDynamicRoutes();
            accessRoutes.forEach(route => router.addRoute('index', route as RouteRecordRaw));
            // 按路径重解析，spread to 会带上刷新时 catchAll 的 noFound 名导致复匹到 404
            return { path: to.path, query: to.query, hash: to.hash, replace: true };
        } catch (e) {
            store.dispatch('user/logout');
            return '/login';
        }
    }
    if (to.path === '/') {
        const defaultPath = getTyped('permission/defaultPath');
        return defaultPath || '/noPermission';
    }
    // 已登录但目标不在授权路由内，直达无权页
    if (to.name === 'noFound') {
        return '/noPermission';
    }
});

export default router;
