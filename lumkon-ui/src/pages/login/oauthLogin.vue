<template>
  <div class="oauth-login">
    <div class="oauth-container">
      <div class="oauth-card">
        <p class="oauth-desc">{{ statusText }}</p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { isDesktop } from '@desktop/env'
import { getSessionAPI, type LoginForm } from "@/api/manage/auth/login";
import { useTypedStore } from '@/store/typed';
import { type ApiResult } from '@/types/api';
import type { LoginData } from '@/types/user';

const router = useRouter()
const route = useRoute()
const store = useTypedStore()

const statusText = ref<string>('正在处理OAuth授权，请稍候...')

/**
 * OAuth state 解析结果
 */
interface OAuthState {
  /**
   * 登录类型
   */
  loginType: number;

  /**
   * 租户id，缺省为 undefined
   */
  tenantId?: number;
}

/**
 * 解析OAuth授权的state参数
 * state 格式为「登录类型.租户id」，如 4.103（4：企微oauth2登录，103：租户id）
 * @param stateValue state参数值
 * @returns 登录类型与租户id
 */
function parseOAuthState(stateValue: unknown): OAuthState {
  const [loginType, tenantId] = String(stateValue || '').split('.')
  return {
    loginType: Number(loginType),
    tenantId: tenantId ? Number(tenantId) : undefined
  }
}

/**
 * 处理OAuth登录
 */
function handleOAuthLogin(): void {
  const code = route.query.code
  if (!code) {
    ElMessage.error('缺少授权码参数')
    statusText.value = '登录失败：缺少授权码'
    setTimeout(() => {
      router.push('/login')
    }, 2000)
    return
  }
  statusText.value = '正在验证授权信息...'
  const oauthState = parseOAuthState(route.query.state)
  const loginForm: LoginForm = {
    loginName: String(code),
    loginType: oauthState.loginType,
    loginPlatform: 4,
    tenantId: oauthState.tenantId
  }
  store.dispatch('user/login', { loginForm }).then(async (raw) => {
    // 登录 action 透传接口信封
    const res = raw as ApiResult<LoginData> | undefined
    if (res && res.code === 200) {
      const sessionRes = await getSessionAPI()
      if (sessionRes && sessionRes.code === 200 && sessionRes.data) {
        // 客户端仅面向普通用户，站点管理员登录后立即拦截并清除凭证
        if (isDesktop && sessionRes.data.accountType === 2) {
          store.dispatch('user/logout')
          store.dispatch('permission/reset')
          statusText.value = '登录失败：站点管理员请使用 Web 端登录'
          ElMessage.warning('站点管理员请使用 Web 端登录，客户端仅支持普通用户使用')
          setTimeout(() => {
            router.push('/login')
          }, 2000)
          return
        }
        store.dispatch('user/setUserInfo', { userInfo: sessionRes.data })
        statusText.value = '登录成功，正在跳转...'
        ElMessage.success('登录成功')
        router.push({ path: '/' })
      } else {
        statusText.value = '登录失败：' + ((sessionRes && sessionRes.message) || '会话获取失败')
      }
    } else {
      statusText.value = '登录失败：' + ((res && res.message) || '授权验证失败')
    }
  })
}

onMounted(() => {
  store.dispatch('user/logout')
  store.dispatch('permission/reset')
  handleOAuthLogin()
})
</script>

<style scoped lang="scss">
.oauth-login {
  height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background: $auth-oauth-bg;
}

.oauth-container {
  display: flex;
  justify-content: center;
  align-items: center;
  width: 100%;
}

.oauth-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 60px 80px;
  background: $app-bg-card;
  border: 1px solid $app-border-light;
  border-radius: 12px;
  box-shadow: $app-shadow-card;
}

.oauth-desc {
  font-size: 14px;
  color: $app-text-secondary;
  margin: 0;
}
</style>
