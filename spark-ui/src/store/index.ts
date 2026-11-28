/**
 * 全局 store，单一状态树
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { createStore } from 'vuex';
import type { Module } from 'vuex';
import user, { type UserState } from './modules/user';
import permission, { type PermissionState } from './modules/permission';

/**
 * 根状态，业务读取一律走命名空间 getter
 */
export interface RootState {
  user: UserState;
  permission: PermissionState;
}

export default createStore<RootState>({
  modules: {
    user: user as Module<UserState, RootState>,
    permission: permission as Module<PermissionState, RootState>,
  },
});
