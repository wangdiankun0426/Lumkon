import {ref, onMounted, onBeforeUnmount} from 'vue'
import type {Ref} from 'vue'
import {isDesktop} from './env'
import {currentWindow, hasTauri} from '@/utils/tauri'

/**
 * Tauri 无边框窗口控制，仅桌面端可用，浏览器环境调用为空操作
 */
export function useDesktopWindow(): {
  isMainWindow: Ref<boolean>
  isMaximized: Ref<boolean>
  minimize: () => Promise<void>
  toggleMaximize: () => Promise<void>
  hideWindow: () => Promise<void>
} {
  // 仅主窗口使用自定义标题栏，子窗口保留系统标题栏
  const isMainWindow = ref(false)
  const isMaximized = ref(false)

  let unlistenResize: (() => void) | undefined
  let unlistenMaximize: (() => void) | undefined
  let unlistenUnmaximize: (() => void) | undefined

  // 浏览器调试态没有 Tauri 窗口 API，窗口操作一律降级为空操作
  function hasTauriApi(): boolean {
    return isDesktop && hasTauri()
  }

  async function syncMaximized(): Promise<void> {
    if (!hasTauriApi()) return
    isMaximized.value = await currentWindow().isMaximized()
  }

  async function minimize(): Promise<void> {
    if (!hasTauriApi()) return
    await currentWindow().minimize()
  }

  async function toggleMaximize(): Promise<void> {
    if (!hasTauriApi()) return
    await currentWindow().toggleMaximize()
  }

  // 关闭主窗口只隐藏到系统托盘，进程保留，点击托盘图标恢复，真正退出走托盘菜单
  async function hideWindow(): Promise<void> {
    if (!hasTauriApi()) return
    await currentWindow().hide()
  }

  onMounted(async () => {
    if (!isDesktop) return
    // 浏览器调试态按主窗口处理，让标题栏布局完整可见，窗口操作不生效
    if (!hasTauri()) {
      isMainWindow.value = true
      return
    }
    const appWindow = currentWindow()
    isMainWindow.value = appWindow.label === 'main'
    await syncMaximized()
    unlistenResize = await appWindow.onResized(syncMaximized)
    unlistenMaximize = await appWindow.onMaximized(() => { isMaximized.value = true })
    unlistenUnmaximize = await appWindow.onUnmaximized(() => { isMaximized.value = false })
  })

  onBeforeUnmount(() => {
    unlistenResize?.()
    unlistenMaximize?.()
    unlistenUnmaximize?.()
  })

  return { isMainWindow, isMaximized, minimize, toggleMaximize, hideWindow }
}
