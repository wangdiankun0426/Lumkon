<!--
  贴图窗口：显示截图选区，支持拖拽移动、右下角缩放、右键菜单调透明度或删除；
  窗口由 Rust 以无边框置顶方式创建，页面只负责内容与交互
-->
<template>
  <div
      class="pin-page"
      @contextmenu.prevent="openMenu"
      @wheel.prevent="handleWheel"
  >
    <img
        v-if="imageUrl"
        class="pin-page__image"
        :src="imageUrl"
        :style="{opacity: opacity}"
        data-tauri-drag-region
        draggable="false"
        alt="贴图"
    />
    <div
        v-if="imageUrl"
        class="pin-page__resize"
        @pointerdown="handleResizeDown"
        @pointermove="handleResizeMove"
        @pointerup="handleResizeUp"
    ></div>

    <div
        v-if="menuVisible"
        class="pin-menu"
        :style="menuStyle"
        @pointerdown.stop
    >
      <div
          class="pin-menu__item"
          @click="deletePin"
      >删除</div>
      <div
          class="pin-menu__item"
          @click="changeOpacity(0.1)"
      >透明度 +</div>
      <div
          class="pin-menu__item"
          @click="changeOpacity(-0.1)"
      >透明度 -</div>
      <div
          class="pin-menu__item"
          @click="resetOpacity"
      >重置透明度</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import {computed, onBeforeUnmount, onMounted, ref} from 'vue';
import {ElMessage} from 'element-plus';
import {hasTauri, invokeTauri, tauri} from '@/utils/tauri';

const OPACITY_MIN = 0.2;
const MIN_SIZE = 40;

const label = ref<string>('');
const imageUrl = ref<string>('');
const opacity = ref<number>(1);
const menuVisible = ref<boolean>(false);
const menuPosition = ref({x: 0, y: 0});

let pointerId = 0;
let startScreenX = 0;
let startScreenY = 0;
let startWidth = 0;
let startHeight = 0;
let startPhysicalWidth = 0;
let startPhysicalHeight = 0;
let aspectRatio = 1;
let resizeFrame = 0;
let pendingSize: {width: number, height: number} | null = null;
let closeMenuHandler: (() => void) | null = null;

const menuStyle = computed<Record<string, string>>(() => ({
  left: `${menuPosition.value.x}px`,
  top: `${menuPosition.value.y}px`
}));

onMounted(async () => {
  document.documentElement.classList.add('pin-window');
  window.addEventListener('keydown', handleKeydown);
  closeMenuHandler = () => {
    menuVisible.value = false;
  };
  window.addEventListener('pointerdown', closeMenuHandler);
  if (!hasTauri()) {
    return;
  }
  label.value = tauri().window.getCurrentWindow().label;
  try {
    const base64 = await invokeTauri<string>('pin_fetch', {label: label.value});
    imageUrl.value = `data:image/png;base64,${base64}`;
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '贴图加载失败');
  }
});

onBeforeUnmount(() => {
  document.documentElement.classList.remove('pin-window');
  window.removeEventListener('keydown', handleKeydown);
  if (closeMenuHandler) {
    window.removeEventListener('pointerdown', closeMenuHandler);
  }
  if (resizeFrame) {
    cancelAnimationFrame(resizeFrame);
  }
});

/**
 * 打开右键菜单并限制在窗口内
 * @param event 鼠标事件
 */
function openMenu(event: MouseEvent): void {
  menuVisible.value = true;
  menuPosition.value = {
    x: Math.max(0, Math.min(event.clientX, window.innerWidth - 150)),
    y: Math.max(0, Math.min(event.clientY, window.innerHeight - 150))
  };
}

/**
 * 调整透明度
 * @param delta 增减量
 */
function changeOpacity(delta: number): void {
  opacity.value = Math.min(1, Math.max(OPACITY_MIN, Number((opacity.value + delta).toFixed(2))));
  menuVisible.value = false;
}

/**
 * 重置透明度
 */
function resetOpacity(): void {
  opacity.value = 1;
  menuVisible.value = false;
}

/**
 * 滚轮调整透明度
 * @param event 滚轮事件
 */
function handleWheel(event: WheelEvent): void {
  changeOpacity(event.deltaY < 0 ? 0.1 : -0.1);
}

/**
 * 删除贴图，Rust 侧引用由窗口销毁事件清理
 */
function deletePin(): void {
  menuVisible.value = false;
  void closeWindow();
}

/**
 * 关闭贴图窗口
 */
async function closeWindow(): Promise<void> {
  await invokeTauri<void>('pin_close', {label: label.value}).catch(() => undefined);
}

/**
 * 开始拖拽缩放手柄
 * @param event 指针事件
 */
function handleResizeDown(event: PointerEvent): void {
  if (event.button !== 0) {
    return;
  }
  pointerId = event.pointerId;
  startScreenX = event.screenX;
  startScreenY = event.screenY;
  startWidth = window.innerWidth;
  startHeight = window.innerHeight;
  const ratio = window.devicePixelRatio || 1;
  startPhysicalWidth = Math.round(startWidth * ratio);
  startPhysicalHeight = Math.round(startHeight * ratio);
  aspectRatio = startPhysicalWidth / Math.max(startPhysicalHeight, 1);
  (event.currentTarget as HTMLElement).setPointerCapture(event.pointerId);
}

/**
 * 拖拽缩放，按屏幕位移与缩放因子换算物理像素
 * @param event 指针事件
 */
function handleResizeMove(event: PointerEvent): void {
  if (event.pointerId !== pointerId) {
    return;
  }
  const ratio = window.devicePixelRatio || 1;
  const deltaX = (event.screenX - startScreenX) * ratio;
  const deltaY = (event.screenY - startScreenY) * ratio;
  const candidateWidth = Math.max(MIN_SIZE, Math.round(startPhysicalWidth + deltaX));
  const candidateHeight = Math.max(MIN_SIZE, Math.round(startPhysicalHeight + deltaY));
  // 取横纵缩放比例中较大者保持宽高比，纯水平或纯垂直拖拽也能生效
  const scale = Math.max(candidateWidth / startPhysicalWidth, candidateHeight / startPhysicalHeight);
  const width = Math.max(MIN_SIZE, Math.round(startPhysicalWidth * scale));
  const height = Math.max(MIN_SIZE, Math.round(width / aspectRatio));
  pendingSize = {width, height};
  if (resizeFrame) {
    return;
  }
  resizeFrame = requestAnimationFrame(() => {
    resizeFrame = 0;
    if (!pendingSize) {
      return;
    }
    void invokeTauri<void>('pin_resize', {
      label: label.value,
      width: pendingSize.width,
      height: pendingSize.height
    }).catch(() => undefined);
  });
}

/**
 * 结束缩放
 * @param event 指针事件
 */
function handleResizeUp(event: PointerEvent): void {
  if (event.pointerId !== pointerId) {
    return;
  }
  (event.currentTarget as HTMLElement).releasePointerCapture(event.pointerId);
  pendingSize = null;
}

/**
 * 键盘关闭贴图
 * @param event 键盘事件
 */
function handleKeydown(event: KeyboardEvent): void {
  if (event.key === 'Escape' || (event.ctrlKey && event.key.toLowerCase() === 'w')) {
    event.preventDefault();
    void closeWindow();
  }
}
</script>

<style scoped lang="scss">
// 贴图窗口无底色，避免不透明背景遮住桌面
:global(html.pin-window body),
:global(html.pin-window #app) {
  background: transparent;
  overflow: hidden;
}

.pin-page {
  position: fixed;
  inset: 0;
  overflow: hidden;
  background: transparent;
}

.pin-page__image {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: fill;
  cursor: move;
  -webkit-user-drag: none;
}

.pin-page__resize {
  position: absolute;
  right: 0;
  bottom: 0;
  width: 14px;
  height: 14px;
  border-right: 2px solid $color-text-white;
  border-bottom: 2px solid $color-text-white;
  cursor: nwse-resize;
  opacity: 0.7;

  &:hover {
    opacity: 1;
  }
}

.pin-menu {
  position: fixed;
  z-index: 20;
  width: 142px;
  padding: 4px;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-sm;
  background: $bg-card;
  box-shadow: $shadow-card;
}

.pin-menu__item {
  padding: 7px 10px;
  border-radius: $border-radius-sm;
  color: $color-text-primary;
  font-size: 13px;
  cursor: pointer;

  &:hover {
    background: $bg-page;
  }
}
</style>