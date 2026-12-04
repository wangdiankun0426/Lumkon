<template>
  <div
      class="info-card"
      :class="{ 'is-disabled': disabled }"
  >
    <div class="info-card-head">
      <span class="info-card-icon">
        <el-icon>
          <component :is="icon" />
        </el-icon>
      </span>
      <span
          class="info-card-title"
          :title="title"
      >{{ title }}</span>
      <el-tag
          v-if="tag"
          class="info-card-tag"
          size="small"
          :type="tag.type"
          :title="tag.title"
      >{{ tag.text }}</el-tag>
    </div>
    <div
        class="info-card-desc"
        :title="description"
    >{{ description }}</div>
    <div
        ref="barRef"
        class="info-card-bar"
        :style="{ gridTemplateColumns: `repeat(${barCellCount}, minmax(0, 1fr))` }"
        v-if="permittedActions.length"
    >
      <template
          v-for="(act, i) in visibleActions"
          :key="act.key || i"
      >
        <span
            class="info-card-bar-btn"
            :class="{ 'is-disabled': act.disabled || act.loading }"
            :title="act.label"
            @click="handleAction(act)"
        >
          <el-icon
              v-if="act.loading"
              class="info-card-bar-loading">
            <Loading />
          </el-icon>
          <el-icon v-else>
            <component :is="act.icon" />
          </el-icon>
          <span class="info-card-bar-label">{{ act.label }}</span>
        </span>
      </template>

      <!-- 超出一行的按钮折叠进气泡 -->
      <template v-if="hiddenActions.length">
        <el-popover
            placement="top"
            trigger="hover"
            :show-arrow="false"
            popper-class="info-card-bar-pop"
        >
          <template #reference>
            <span class="info-card-bar-btn info-card-bar-more">···</span>
          </template>

          <div class="info-card-bar-pop-list">
            <template
                v-for="(act, i) in hiddenActions"
                :key="act.key || i"
            >
              <span
                  class="info-card-bar-btn"
                  :class="{ 'is-disabled': act.disabled || act.loading }"
                  @click="handleAction(act)"
              >
                <el-icon
                    v-if="act.loading"
                    class="info-card-bar-loading"
                ><Loading /></el-icon>
                <el-icon v-else><component :is="act.icon" /></el-icon>
                <span class="info-card-bar-label">{{ act.label }}</span>
              </span>
            </template>
          </div>
        </el-popover>
      </template>

      <!-- 空栅栏占位，让均分网格与分隔竖杠保持完整 -->
      <span
          v-for="i in blankCellCount"
          :key="`blank-${i}`"
          class="info-card-bar-blank"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import type { Component } from 'vue'
import { Loading } from '@element-plus/icons-vue'
import { checkPermi } from '@/utils/permissionUtil'

// 底栏内容宽度达到 400px 时用 7 个栅栏，否则 5 个，按底栏实际宽度判断不受窗口缩放比影响
const BAR_WIDE_THRESHOLD = 400
const isWideBar = ref(false)
const barRef = ref<HTMLElement | null>(null)
let barObserver: ResizeObserver | null = null

/**
 * 状态标签配置
 */
interface InfoCardTag {
  /**
   * 标签类型，对应 el-tag type
   */
  type?: 'primary' | 'success' | 'info' | 'warning' | 'danger'

  /**
   * 标签文字
   */
  text?: string

  /**
   * 悬浮提示文案
   */
  title?: string
}

/**
 * 工具栏按钮配置
 */
interface InfoCardAction {
  /**
   * 动作键，用于列表渲染标识
   */
  key?: string

  /**
   * 按钮文案
   */
  label?: string

  /**
   * 图标名，按全局注册图标解析
   */
  icon?: string

  /**
   * 所需权限串，任一命中即展示，未配置默认放行
   */
  perms?: string[]

  /**
   * 是否禁用
   */
  disabled?: boolean

  /**
   * 是否加载中
   */
  loading?: boolean

  /**
   * 点击回调
   */
  onClick?: (act: InfoCardAction) => void
}

interface Props {
  /**
   * 卡片图标组件
   */
  icon: Component

  /**
   * 标题
   */
  title?: string

  /**
   * 备注文案
   */
  description?: string

  /**
   * 状态标签，不传不渲染
   */
  tag?: InfoCardTag | null

  /**
   * 是否禁用
   */
  disabled?: boolean

  /**
   * 工具栏按钮配置集合
   */
  actions?: InfoCardAction[]
}

const props = withDefaults(defineProps<Props>(), {
  title: '',
  description: '',
  tag: null,
  disabled: false,
  actions: () => []
})

const emit = defineEmits<{
  /**
   * 点击工具栏按钮，抛出按钮配置项
   */
  action: [act: InfoCardAction]
}>()

// 当前用户可见的动作，未配置权限串的默认放行
const permittedActions = computed<InfoCardAction[]>(() => props.actions.filter(act => !act.perms || !act.perms.length || act.perms.some(perm => checkPermi(perm))))

// 宽底栏 7 个栅栏、窄底栏 5 个栅栏，最后一个栅栏留给「···」
const visibleActions = computed<InfoCardAction[]>(() => permittedActions.value.slice(0, isWideBar.value ? 6 : 4))

// 收进「···」气泡的按钮
const hiddenActions = computed<InfoCardAction[]>(() => permittedActions.value.slice(isWideBar.value ? 6 : 4))

// 栅栏数量固定，按钮从左往右排，不满的栅栏留空占位
const barCellCount = computed<number>(() => isWideBar.value ? 7 : 5)

const blankCellCount = computed<number>(() => {
  const filled = visibleActions.value.length + (hiddenActions.value.length ? 1 : 0)
  return Math.max(barCellCount.value - filled, 0)
})

// 卡片列表异步渲染，底栏挂载时机不定，监听 ref 变化挂载观察
onMounted(() => {
  barObserver = new ResizeObserver(entries => {
    const entry = entries[0]
    if (entry) {
      isWideBar.value = entry.contentRect.width >= BAR_WIDE_THRESHOLD
    }
  })
  if (barRef.value) {
    barObserver.observe(barRef.value)
  }
})

watch(barRef, el => {
  if (barObserver && el) {
    barObserver.observe(el)
  }
})

onBeforeUnmount(() => {
  barObserver?.disconnect()
  barObserver = null
})

/**
 * 触发工具栏按钮
 * @param act 按钮配置项
 */
function handleAction(act: InfoCardAction): void {
  if (act.disabled || act.loading) {
    return
  }
  if (typeof act.onClick === 'function') {
    act.onClick(act)
  }
  emit('action', act)
}
</script>

<style scoped lang="scss">
.info-card {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 175px;
  flex-shrink: 0;
  box-sizing: border-box;
  background-color: $bg-card;
  border: 1px solid $border-color;
  border-radius: $border-radius-md;
  overflow: hidden;
  transition: $transition-normal;
  box-shadow: $app-shadow-node;

  &:hover {
    transform: translateY(-2px);
    box-shadow: $app-shadow-accent;
  }
}

.info-card-head {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  padding: $spacing-md $spacing-md 0;
  flex-shrink: 0;
}

.info-card-icon {
  width: 42px;
  height: 42px;
  flex-shrink: 0;
  border-radius: $border-radius-sm;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: $color-primary-light;
  color: $color-primary;
  .el-icon {
    font-size: 30px;
  }
}

.info-card-title {
  flex: 1;
  min-width: 0;
  font-size: 15px;
  font-weight: 600;
  color: $color-text-primary;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.info-card-tag {
  flex-shrink: 0;
}

.info-card-desc {
  flex: 1;
  min-height: 38px;
  padding: $spacing-sm $spacing-md 0;
  font-size: 12px;
  line-height: 1.6;
  color: $color-text-secondary;
  word-break: break-all;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

// 左右内边距压到 8px，给七栅栏下的四五个字按钮留足宽度
.info-card-bar {
  display: grid;
  align-items: center;
  margin-top: $spacing-md;
  padding: $spacing-md $spacing-sm;
  background-color: $app-bg-sub;
  overflow: hidden;
  flex-shrink: 0;
}

.info-card-bar-btn {
  min-width: 0;
  font-size: 12px;
  line-height: 1;
  color: $color-text-secondary;
  cursor: pointer;
  transition: $transition-fast;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: calc(#{$spacing-xs} / 2);
  &:hover {
    color: $color-primary;
  }

  &.is-disabled {
    color: $color-text-placeholder;
    cursor: default;

    &:hover {
      color: $color-text-placeholder;
    }
  }
}

// 栅栏内最多展示五个字，超出省略
.info-card-bar-label {
  max-width: 5em;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.info-card-bar-more {
  grid-column-start: -2;
  font-weight: 600;
}

// 每个栅栏右缘展示分隔竖杠，空占位栅栏与最右侧「···」不加
.info-card-bar > * {
  position: relative;
}

.info-card-bar > *:not(.info-card-bar-blank):not(.info-card-bar-more)::after {
  content: '';
  position: absolute;
  right: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 1px;
  height: 12px;
  background-color: $el-border-color-darker;
}

.info-card-bar-blank {
  min-height: 12px;
}

.info-card-bar-loading {
  animation: info-card-spin 1s linear infinite;
}

@keyframes info-card-spin {
  to {
    transform: rotate(360deg);
  }
}

:global(.info-card-bar-pop) {
  padding: 0 !important;
  border: 1px solid $border-color;
  box-shadow: $app-shadow-accent;
  border-radius: $border-radius-sm;
}

.info-card-bar-pop-list {
  display: flex;
  flex-direction: column;
  align-items: stretch;
  padding: $spacing-xs 0;
}

.info-card-bar-pop-list .info-card-bar-btn {
  flex: none;
  padding: 6px $spacing-sm;
  justify-content: flex-start;
  white-space: nowrap;
  border-radius: 4px;
  gap: 4px;
  &:hover:not(.is-disabled) {
    background-color: $color-primary-light;
    color: $color-primary;
  }
}

// 气泡内展示完整文案，不受栅栏五字限制
.info-card-bar-pop-list .info-card-bar-label {
  max-width: none;
}

:global(.info-card-bar-pop.el-popover) {
  min-width: unset !important;
  padding: 0 !important;
  width: auto !important;
}

.info-card.is-disabled {
  opacity: 0.6;
  cursor: default;

  &:hover {
    transform: none;
    box-shadow: $app-shadow-node;
  }
}
</style>
