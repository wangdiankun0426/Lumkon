<template>
  <div
      class="app-nav"
      data-tauri-drag-region
  >
    <div
        class="app-nav__brand"
        @click="goHome"
    >
      <img
          class="app-nav__logo"
          :src="brandLogo"
          alt="Lumkon"
      />
      <span class="app-nav__name">LUMKON</span>
      <span class="app-nav__version">v{{ appVersion }}</span>
    </div>

    <nav
        v-if="hasModuleMenu"
        class="app-nav__dock"
    >
      <div
          v-for="mod in dockModules"
          :key="mod.code"
          class="app-tab"
          :class="{ 'is-active': defaultActive === mod.path }"
          @click="switchModule(mod.path)"
      >
        <el-icon><component :is="mod.icon"/></el-icon>
        <span>{{ mod.title }}</span>
      </div>
    </nav>

    <div class="app-nav__spacer"></div>

    <div class="app-nav__actions">
      <el-tooltip
          content="消息通知"
          placement="bottom"
          :show-after="300"
      >
        <div
            class="app-tool"
            @click="messageVisible = true"
        >
          <el-icon><Bell/></el-icon>
          <span
              v-if="unreadTotal > 0"
              class="app-tool__badge"
          >{{ unreadTotal > 99 ? '99+' : unreadTotal }}</span>
        </div>
      </el-tooltip>
      <el-tooltip
          content="切换租户"
          placement="bottom"
          :show-after="300"
      >
        <div
            class="app-tool"
            @click="tenantSwitchVisible = true"
        >
          <el-icon><OfficeBuilding/></el-icon>
        </div>
      </el-tooltip>
      <el-tooltip
          v-if="checkPermi('llm:mcpKey:query')"
          content="MCP 令牌"
          placement="bottom"
          :show-after="300"
      >
        <div
            class="app-tool"
            @click="mcpTokenVisible = true"
        >
          <el-icon><Key/></el-icon>
        </div>
      </el-tooltip>
      <el-tooltip
          content="访问令牌"
          placement="bottom"
          :show-after="300"
      >
        <div
            class="app-tool"
            @click="userTokenVisible = true"
        >
          <el-icon><Lock/></el-icon>
        </div>
      </el-tooltip>
    </div>

    <span class="app-nav__divider"></span>

    <div
        class="app-theme-toggle"
        :class="{ 'is-dark': currentTheme === 'dark' }"
        title="切换亮 / 深色主题"
        @click="toggleTheme"
    >
      <span class="m m-sun"><el-icon><Sunny/></el-icon></span>
      <span class="m m-moon"><el-icon><Moon/></el-icon></span>
      <span class="knob"><el-icon><Moon v-if="currentTheme === 'light'"/><Sunny v-else/></el-icon></span>
    </div>

    <el-tooltip
        content="退出登录"
        placement="bottom"
        :show-after="300"
    >
      <div
          class="app-tool app-tool--danger"
          @click="handleLogout"
      >
        <el-icon><SwitchButton/></el-icon>
      </div>
    </el-tooltip>

    <div
        class="app-nav__user"
        @click="userInfoVisible = true"
    >
      <span class="app-nav__avatar-wrap">
        <user-avatar
            :user-id="userInfo.id"
            :size="32"
        />
        <span class="app-nav__online"></span>
      </span>
      <span class="app-nav__uinfo">
        <span class="app-nav__uname">{{ userInfo.name || '用户' }}</span>
        <span class="app-nav__ulogin">{{ userInfo.loginName || userInfo.account || '' }}</span>
      </span>
    </div>
  </div>

  <user-profile
      v-model="userInfoVisible"
      @logout="handleLogout"
  />
  <tenant-switch
      v-model="tenantSwitchVisible"
      :current-tenant-id="userInfo.currentTenantId"
  />
  <mcp-token v-model="mcpTokenVisible" />
  <user-token v-model="userTokenVisible" />
  <!-- 消息中心与桌面客户端共用同一份实现，避免两端各自维护列表与跳转逻辑 -->
  <message-center
      v-model="messageVisible"
      @read="loadMessageCount"
  />
</template>

<script setup lang="ts">
import {queryMyMessageCountAPI} from "@/api/manage/sys/message";
import {ref, computed, onMounted} from "vue";
import type { Component } from 'vue';
import {
  Bell,
  Key,
  Lock,
  Moon,
  OfficeBuilding,
  Sunny,
  SwitchButton
} from "@element-plus/icons-vue";
import { useRouter, useRoute } from 'vue-router';
import {getTheme, applyTheme, setTheme} from '@/utils/themeUtil';
import type { ThemeName } from '@/utils/themeUtil';
import {resolveIcon} from '@/utils/iconRegistry';
import {useLogout} from '@/utils/useLogout';
import {checkPermi} from '@/utils/permissionUtil';
import {useGetter} from '@/store/typed';
import {isOk} from '@/types/api';
import type { MenuNode } from '@/types/menu';
import UserAvatar from '@/components/UserAvatar/index.vue';
import UserProfile from '@/components/UserProfile/index.vue';
import TenantSwitch from '@/components/TenantSwitch/index.vue';
import McpToken from '@/components/McpToken/index.vue';
import UserToken from '@/components/UserToken/index.vue';
import MessageCenter from '@/components/MessageCenter/index.vue';
import brandLogoLight from '@/assets/images/logo-light.png';
import brandLogoDark from '@/assets/images/logo.png';
import { isDesktop } from '@desktop/env';
const router = useRouter();
const route = useRoute();

// 顶栏仅消费用户信息这几个字段，登录态缺失时全为 undefined 由模板兜底
interface NavUserInfo {
  id?: number;
  name?: string;
  loginName?: string;
  account?: string;
  currentTenantId?: number;
}

const userInfoGetter = useGetter('user/getUserInfo');
const menuTreeGetter = useGetter('permission/menuTree');
const defaultPathGetter = useGetter('permission/defaultPath');

const userInfo = computed<NavUserInfo>(() => userInfoGetter.value ?? {})

// 模块坞由后端菜单树驱动，首页之外的模块即坞入口
const dockModules = computed(() => {
  const menuTree = menuTreeGetter.value || []
  return menuTree
      .filter((node): node is MenuNode & { path: string } => !!node.path && node.code !== 'module.home')
      .map(node => ({ code: node.code, path: node.path, title: node.title, icon: resolveIcon(node.icon) }))
})

// 桌面客户端面向普通用户，不提供管理模块入口，整个模块坞不渲染
const hasModuleMenu = computed(() => !isDesktop && dockModules.value.length > 0)

const appVersion: string = __APP_VERSION__

const currentTheme = ref<ThemeName>(getTheme());
applyTheme(currentTheme.value);

// 品牌图标跟随主题色系，与登录页保持一致：浅色用浅底淡色图标，深色用深蓝渐变图标
const brandLogo = computed(() => (currentTheme.value === 'light' ? brandLogoLight : brandLogoDark));

/**
 * 点击品牌区回到默认落地页，站点管理员无首页时落到站点管理
 */
function goHome(): void {
  const defaultPath = defaultPathGetter.value;
  if (defaultPath) {
    router.push(defaultPath).catch(() => {});
  }
}

/**
 * 点击按钮在深色/浅色主题间切换并持久化
 */
function toggleTheme() {
  currentTheme.value = currentTheme.value === 'light' ? 'dark' : 'light';
  setTheme(currentTheme.value);
}

const userInfoVisible = ref<boolean>(false);
const tenantSwitchVisible = ref<boolean>(false);
const mcpTokenVisible = ref<boolean>(false);
const userTokenVisible = ref<boolean>(false);

// 顶部「消息」角标：进入应用时拉一次未读总数
const unreadTotal = ref<number>(0);

/**
 * 拉取我的消息分类计数，用于顶部角标与弹窗页签
 */
function loadMessageCount(): void {
  queryMyMessageCountAPI().then(res => {
    if (isOk(res) && res.data) {
      unreadTotal.value = res.data.unread || 0;
    }
  }).catch(() => {});
}

onMounted(loadMessageCount);

/**
 * 切换模块
 * @param path 模块首页路径
 */
function switchModule(path: string): void {
  router.push(path).catch(() => {});
}

const {handleLogout} = useLogout();

const defaultActive = computed<string>(() => {
  const hit = route.path.match(/\/([^\/]+)\//);
  if (hit && hit[1]) {
    return '/'+hit[1];
  }
  return '/home';
})

const messageVisible = ref(false);
</script>
