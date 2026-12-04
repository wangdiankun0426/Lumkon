<!--
  桌面端工具入口，客户端顶栏与浮层控制条共用；
  截图是纯本地能力，不依赖登录态，登录页也应可用
-->
<template>
  <el-popover
      v-if="isDesktop"
      v-model:visible="toolsVisible"
      placement="bottom-end"
      :width="160"
      trigger="click"
  >
    <template #reference>
      <!-- popover 绑外层容器、tooltip 绑内层按钮，避免两个组件争抢同一个元素的 trigger 事件 -->
      <div class="dsk-tool-cell">
        <el-tooltip
            content="工具"
            placement="bottom"
            :show-after="300"
        >
          <div class="dsk-tool">
            <el-icon><Tools/></el-icon>
          </div>
        </el-tooltip>
      </div>
    </template>
    <div class="dsk-tool-panel">
      <div
          class="dsk-tool-panel__item"
          @click="startScreenshot"
      >
        <el-icon><Crop/></el-icon>
        <span>截图</span>
        <span class="dsk-tool-panel__shortcut">Ctrl+Q</span>
      </div>
    </div>
  </el-popover>
</template>

<script setup lang="ts">
import {ref} from 'vue';
import {Crop, Tools} from '@element-plus/icons-vue';
import {isDesktop} from '@desktop/env';
import {invokeTauri} from '@/utils/tauri';

const toolsVisible = ref<boolean>(false);

/**
 * 触发截图，与全局快捷键走同一个 Rust 命令
 */
function startScreenshot(): void {
  toolsVisible.value = false;
  // 等下拉收起动画结束再截图，避免把工具面板截进画面
  window.setTimeout(() => {
    void invokeTauri<void>('screenshot_start').catch(() => undefined);
  }, 160);
}
</script>

<style scoped lang="scss">
.dsk-tool-cell {
  width: 34px;
  height: 34px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex: none;
}

.dsk-tool {
  position: relative;
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  border-radius: $border-radius-md;
  color: $dsk-text-muted;
  cursor: pointer;
  transition: background-color 0.16s ease, color 0.16s ease;

  .el-icon {
    font-size: 17px;
  }

  &:hover {
    background: $dsk-hover;
    color: $dsk-text;
  }
}

.dsk-tool-panel {
  margin: -12px;
}

.dsk-tool-panel__item {
  display: flex;
  align-items: center;
  gap: 7px;
  padding: 9px 7px;
  border-radius: $border-radius-md;
  font-size: 13px;
  color: $dsk-text;
  cursor: pointer;

  .el-icon {
    font-size: 15px;
    color: $dsk-text-muted;
  }

  &:hover {
    background: $dsk-menu-hover;
  }
}

.dsk-tool-panel__shortcut {
  margin-left: auto;
  color: $dsk-text-faint;
  font-size: 12px;
}
</style>