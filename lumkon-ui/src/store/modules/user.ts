/**
 * 用户模块 - 管理用户登录状态和信息
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import type { ActionTree, GetterTree, MutationTree } from 'vuex';
import { loginAPI } from '@/api/manage/auth/login';
import { localStorageKey } from '@/utils/keyUtils';
import type { ApiResult } from '@/types/api';
import type { LoginData, UserInfo } from '@/types/user';
import type { RootState } from '../index';

export interface UserState {
  /**
   * 当前登录用户，未登录为 null
   */
  userInfo: UserInfo | null;

  /**
   * 会话令牌，未登录为空串
   */
  token: string;
}

/**
 * 从本地缓存读取用户信息
 * @returns 用户信息，无缓存或解析失败为 null
 */
function getUserInfoFromStorage(): UserInfo | null {
  const userInfoStr = localStorage.getItem(localStorageKey.USERINFO);
  if (userInfoStr) {
    try {
      return JSON.parse(userInfoStr) as UserInfo;
    } catch (e) {
      console.error('parse userInfo from storage failed', e);
      return null;
    }
  }
  return null;
}

const state = (): UserState => ({
  userInfo: getUserInfoFromStorage(),
  token: localStorage.getItem(localStorageKey.TOKEN) || '',
});

const mutations: MutationTree<UserState> = {
  SET_USER_INFO(state, userInfo: UserInfo | null) {
    state.userInfo = userInfo;
    localStorage.setItem(localStorageKey.USERINFO, JSON.stringify(userInfo));
  },

  SET_TOKEN(state, token: string) {
    state.token = token;
    localStorage.setItem(localStorageKey.TOKEN, token);
  },

  CLEAR_USER(state) {
    state.userInfo = null;
    state.token = '';
    localStorage.removeItem(localStorageKey.TOKEN);
    localStorage.removeItem(localStorageKey.USERINFO);
  },
};

const actions: ActionTree<UserState, RootState> = {
  // 登录
  login({ commit }, { loginForm }: { loginForm: Parameters<typeof loginAPI>[0] }) {
    return new Promise<ApiResult<LoginData> | undefined>((resolve, reject) => {
      loginAPI(loginForm).then(res => {
        if (res && res.code === 200) {
          commit('SET_TOKEN', res.data.sessionId);
        }
        resolve(res);
      }).catch(err => {
        reject(err);
      });
    });
  },
  // 设置用户信息
  setUserInfo({ commit }, { userInfo }: { userInfo: UserInfo | null }) {
    commit('SET_USER_INFO', userInfo);
  },
  // 登出
  logout({ commit }) {
    commit('CLEAR_USER');
  },
};

const getters: GetterTree<UserState, RootState> = {
  getUserInfo: state => state.userInfo,
  getToken: state => state.token,
};

export default {
  namespaced: true,
  state,
  mutations,
  actions,
  getters,
};
