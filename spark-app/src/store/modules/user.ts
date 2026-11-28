/**
 * 用户模块 - 管理用户登录状态和信息，uni-app 移动端版本
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import type { ActionTree, GetterTree, MutationTree } from 'vuex';
import { loginAPI } from '@/api/auth/login';
import { localStorageKey } from '@/utils/keyUtils';
import { parseAs } from '@/utils/json';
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

  /**
   * 小程序手动登出后当次不再自动免密登录
   */
  wxSkipAutoLogin: boolean;
}

/**
 * 从本地缓存读取用户信息
 * @returns 用户信息，无缓存或解析失败为 null
 */
function getUserInfoFromStorage(): UserInfo | null {
  try {
    const userInfoStr = uni.getStorageSync(localStorageKey.USERINFO) as string;
    if (userInfoStr) {
      return parseAs<UserInfo>(userInfoStr);
    }
  } catch (e) {
    console.error('parse stored userInfo failed', e);
  }
  return null;
}

/**
 * 从本地缓存读取 token
 * @returns 会话令牌，无缓存为空串
 */
function getTokenFromStorage(): string {
  try {
    return (uni.getStorageSync(localStorageKey.TOKEN) as string) || '';
  } catch (e) {
    console.error('read token from storage failed', e);
    return '';
  }
}

const state = (): UserState => ({
  userInfo: getUserInfoFromStorage(),
  token: getTokenFromStorage(),
  wxSkipAutoLogin: false,
});

const mutations: MutationTree<UserState> = {
  SET_USER_INFO(state, userInfo: UserInfo | null) {
    state.userInfo = userInfo;
    uni.setStorageSync(localStorageKey.USERINFO, JSON.stringify(userInfo));
  },

  SET_TOKEN(state, token: string) {
    state.token = token;
    uni.setStorageSync(localStorageKey.TOKEN, token);
  },

  CLEAR_USER(state) {
    state.userInfo = null;
    state.token = '';
    uni.removeStorageSync(localStorageKey.TOKEN);
    uni.removeStorageSync(localStorageKey.USERINFO);
  },

  SET_WX_SKIP_AUTO_LOGIN(state, skip: boolean) {
    state.wxSkipAutoLogin = skip;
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
    // 手动登出后当次不再自动免密登录，冷启动后恢复
    commit('SET_WX_SKIP_AUTO_LOGIN', true);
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
