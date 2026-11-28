/**
 * store 字符串 getter 的类型化门面
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import store from '@/store';
import type { Store } from 'vuex';
import type { RootState } from './index';
import { useStore } from 'vuex';
import { computed } from 'vue';
import type { ComputedRef } from 'vue';
import type { SessionData } from '@/types/user';
import type { MenuNode } from '@/types/menu';
import type { PermissionRoute } from './modules/permission';

/**
 * 全项目实际使用的 getter 键表，新增 getter 时同步登记
 */
export interface LumkonGetters {
  /**
   * 登录会话数据，身份判定字段由会话下发
   */
  'user/getUserInfo': SessionData | null;
  'user/getToken': string;
  'permission/permissions': string[];
  'permission/menuTree': MenuNode[];
  'permission/routes': PermissionRoute[];
  'permission/routesGenerated': boolean;
  'permission/defaultPath': string | undefined;
  'permission/hasPermi': (perm: string) => boolean;
}

/**
 * 非组件环境读取类型化 getter
 * @param key getter 键
 * @returns getter 值
 */
export function getTyped<K extends keyof LumkonGetters>(key: K): LumkonGetters[K] {
  return store.getters[key] as LumkonGetters[K];
}

/**
 * 组件内类型化 store
 * @returns 带根状态类型的 store 实例
 */
export function useTypedStore(): Store<RootState> {
  return useStore() as Store<RootState>;
}

/**
 * 组件内响应式读取类型化 getter
 * @param key getter 键
 * @returns 计算属性包装的 getter 值
 */
export function useGetter<K extends keyof LumkonGetters>(key: K): ComputedRef<LumkonGetters[K]> {
  const store = useTypedStore();
  return computed(() => store.getters[key] as LumkonGetters[K]);
}
