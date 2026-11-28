/**
 * 主题模块 - 亮暗主题状态，切换即写本地缓存并同步 H5 根节点
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import type { ActionTree, GetterTree, MutationTree } from 'vuex';
import { THEME_DARK, THEME_LIGHT, getStoredTheme, setStoredTheme, applyDocumentTheme } from '@/utils/themeUtil';
import type { ThemeName } from '@/utils/themeUtil';
import type { RootState } from '../index';

export interface ThemeState {
  /**
   * 当前主题
   */
  theme: ThemeName;
}

const state = (): ThemeState => ({
  theme: getStoredTheme(),
});

const mutations: MutationTree<ThemeState> = {
  SET_THEME(state, theme: ThemeName) {
    state.theme = theme === THEME_DARK ? THEME_DARK : THEME_LIGHT;
    setStoredTheme(state.theme);
    applyDocumentTheme(state.theme);
  },
};

const actions: ActionTree<ThemeState, RootState> = {
  toggleTheme({ commit, state }) {
    commit('SET_THEME', state.theme === THEME_DARK ? THEME_LIGHT : THEME_DARK);
  },
  setTheme({ commit }, theme: ThemeName) {
    commit('SET_THEME', theme);
  },
  // state 初始化已读过缓存，这里补一次是为了把主题应用出去
  initTheme({ commit, state }) {
    commit('SET_THEME', state.theme);
  },
};

const getters: GetterTree<ThemeState, RootState> = {
  getTheme: state => state.theme,
  isDark: state => state.theme === THEME_DARK,
};

export default {
  namespaced: true,
  state,
  mutations,
  actions,
  getters,
};
