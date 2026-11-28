import type { RouteRecordRaw } from 'vue-router';
import index from '@/pages/index.vue';

// 根布局常量路由，模块子路由由权限守卫按后端菜单树动态挂载
const routes: RouteRecordRaw[] = [
    {
        path: '/',
        name: 'index',
        component: index,
        children: []
    }
];

export default routes;
