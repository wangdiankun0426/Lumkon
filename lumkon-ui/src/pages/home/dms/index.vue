<template>
  <div class="app-container is-fill">
    <!-- 顶部资料库模块切换 -->
    <div class="kd-header">
      <div class="kd-header-row">
        <div class="kd-header-left">
          <div
              class="kd-library-switch"
              role="tablist"
              aria-label="资料库类型切换"
          >
            <button
                type="button"
                role="tab"
                class="kd-library-switch-item"
                :class="{ 'kd-library-switch-item-active': libraryMode === 'shared' }"
                :aria-selected="libraryMode === 'shared'"
                @click="libraryMode = 'shared'"
            >
              <el-icon class="kd-library-switch-icon"><SharedLibrary /></el-icon>
              <span class="kd-library-switch-text">
                <span class="kd-library-switch-label">共享库</span>
                <span class="kd-library-switch-desc">租户共享文档</span>
              </span>
            </button>
            <button
                type="button"
                role="tab"
                class="kd-library-switch-item"
                :class="{ 'kd-library-switch-item-active': libraryMode === 'personal' }"
                :aria-selected="libraryMode === 'personal'"
                @click="libraryMode = 'personal'"
            >
              <el-icon class="kd-library-switch-icon"><PersonalLibrary /></el-icon>
              <span class="kd-library-switch-text">
                <span class="kd-library-switch-label">个人库</span>
                <span class="kd-library-switch-desc">我的文档</span>
              </span>
            </button>
            <button
                type="button"
                role="tab"
                class="kd-library-switch-item"
                :class="{ 'kd-library-switch-item-active': libraryMode === 'related' }"
                :aria-selected="libraryMode === 'related'"
                @click="libraryMode = 'related'"
            >
              <el-icon class="kd-library-switch-icon"><Related /></el-icon>
              <span class="kd-library-switch-text">
                <span class="kd-library-switch-label">与我相关</span>
                <span class="kd-library-switch-desc">我的关注与共享</span>
              </span>
            </button>
            <button
                type="button"
                role="tab"
                class="kd-library-switch-item"
                :class="{ 'kd-library-switch-item-active': libraryMode === 'recycle' }"
                :aria-selected="libraryMode === 'recycle'"
                @click="libraryMode = 'recycle'"
            >
              <el-icon class="kd-library-switch-icon"><Recycle /></el-icon>
              <span class="kd-library-switch-text">
                <span class="kd-library-switch-label">回收站</span>
                <span class="kd-library-switch-desc">已删除文档</span>
              </span>
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- 共享库与个人库文档列表 -->
    <document-library
        v-if="isDocumentLibrary"
        class="fill-body"
        :key="libraryMode"
        :base-id="libraryBaseId"
        :base-type="libraryBaseType"
    />
    <!-- 与我相关 -->
    <document-related
        v-else-if="libraryMode === 'related'"
        class="fill-body"
    />
    <!-- 回收站 -->
    <document-recycle
        v-else
        class="fill-body"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute } from 'vue-router'
import { useGetter } from '@/store/typed'
import DocumentLibrary from './components/DocumentLibrary.vue'
import DocumentRelated from './components/DocumentRelated.vue'
import DocumentRecycle from './components/DocumentRecycle.vue'
import PersonalLibrary from '@/assets/icons/personalLibrary.vue'
import SharedLibrary from '@/assets/icons/sharedLibrary.vue'
import Related from '@/assets/icons/related.vue'
import Recycle from '@/assets/icons/recycle.vue'
import { BASE_TYPE_TENANT, BASE_TYPE_USER } from './dmsUtil'

/**
 * 解析路由查询参数中的数值id，非法值返回 null
 * @param raw 路由查询参数原始值
 * @returns 数值id
 */
function parseRouteId(raw: string | number | null | undefined): number | null {
  if (raw === null || raw === undefined || raw === '') {
    return null
  }
  const parsed = Number(raw)
  return Number.isFinite(parsed) ? parsed : null
}

const userInfoGetter = useGetter('user/getUserInfo')
// 当前登录用户id，作为个人库归属对象
const ownerId = computed<number | undefined>(() => userInfoGetter.value?.id)
// 当前租户id，作为共享库归属对象
const tenantId = computed<number | undefined>(() => userInfoGetter.value?.currentTenantId)

const route = useRoute()

// 资料库视图，默认共享库，支持从工作台直接进入与我相关
const libraryMode = ref<string>(route.query.module === 'related' ? 'related' : 'shared')
// 是否共享库或个人库文档列表
const isDocumentLibrary = computed<boolean>(() => libraryMode.value === 'shared' || libraryMode.value === 'personal')
// 归属对象 id：共享库取租户、个人库取用户，相关/回收站不查文档
const libraryBaseId = computed<number | null>(() => {
  if (!isDocumentLibrary.value) {
    return null
  }
  const raw = libraryMode.value === 'shared' ? tenantId.value : ownerId.value
  return raw == null ? null : parseRouteId(String(raw))
})
// 资料库归属对象类型：共享库为租户，个人库为用户
const libraryBaseType = computed<number>(() => libraryMode.value === 'shared' ? BASE_TYPE_TENANT : BASE_TYPE_USER)
</script>

<style scoped lang="scss">
.kd-header {
  display: flex;
  flex-direction: column;
  gap: $spacing-md;
  margin-bottom: $spacing-md;
  padding: $spacing-sm $spacing-md;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md;
  box-shadow: $shadow-card;
}

.kd-header-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: $spacing-md;
}

.kd-header-left {
  display: flex;
  align-items: center;
  gap: $spacing-md;
}

.kd-library-switch {
  display: flex;
  align-items: stretch;
  gap: $spacing-sm;
  flex-shrink: 0;
}

.kd-library-switch-item {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  min-width: 140px;
  padding: $spacing-sm $spacing-md;
  font-family: inherit;
  text-align: left;
  color: $color-text-secondary;
  cursor: pointer;
  background-color: $el-fill-color-light;
  border: none;
  border-radius: $border-radius-md;
  transition: $transition-fast;

  &:hover {
    color: $color-primary;
    background-color: $color-primary-soft;
  }

  &.kd-library-switch-item-active {
    color: $color-primary;
    background-color: $color-primary-light;
  }
}

.kd-library-switch-icon {
  display: flex;
  align-items: center;
  flex-shrink: 0;
  font-size: 30px;
}

.kd-library-switch-text {
  display: flex;
  flex-direction: column;
  line-height: $line-height-compact;
}

.kd-library-switch-label {
  font-size: 14px;
  font-weight: 600;
}

.kd-library-switch-desc {
  font-size: 12px;
  color: $color-text-placeholder;

  .kd-library-switch-item-active & {
    color: $color-text-secondary;
  }
}

</style>