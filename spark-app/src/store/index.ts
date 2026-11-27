/**
 * 全局 store，单一状态树
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import { createStore } from 'vuex';
import type { Module } from 'vuex';
import user, { type UserState } from './modules/user';
import theme, { type ThemeState } from './modules/theme';

/**
 * 根状态，仅登记模块状态形状，业务读取一律走命名空间 getter
 */
export interface RootState {
  user: UserState;
  theme: ThemeState;
}

export default createStore<RootState>({
  modules: {
    user: user as Module<UserState, RootState>,
    theme: theme as Module<ThemeState, RootState>,
  },
});
