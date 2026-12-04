/**
 * Tauri 全局对象门面，桌面端能力统一经此访问，浏览器环境给出诚实失败
 *
 * @author wangdiankun
 * @since 2026-11-28
 */

/**
 * Rust 侧自定义命令名，新增 invoke 命令时同步登记
 */
export type TauriCmd =
  | 'hot_update_check'
  | 'hot_update_install'
  | 'hot_update_reload'
  | 'open_app_window'
  | 'open_external_url'
  | 'screenshot_start'
  | 'screenshot_overlay_ready'
  | 'screenshot_fetch'
  | 'screenshot_show'
  | 'screenshot_cancel'
  | 'screenshot_copy'
  | 'screenshot_pin'
  | 'pin_fetch'
  | 'pin_resize'
  | 'pin_close';

/**
 * 是否运行在 Tauri 壳内
 * @returns 是否存在 Tauri 全局对象
 */
export function hasTauri(): boolean {
  return window.__TAURI__ !== undefined;
}

/**
 * 取 Tauri 全局对象，浏览器环境抛错
 * @returns Tauri 全局对象
 */
export function tauri(): NonNullable<Window['__TAURI__']> {
  const api = window.__TAURI__;
  if (!api) {
    throw new Error('tauri is not available in browser mode');
  }
  return api;
}

/**
 * 调用 Rust 命令
 * @param cmd 命令名
 * @param args 参数包
 * @returns 命令结果 Promise
 */
export function invokeTauri<T>(cmd: TauriCmd, args?: Record<string, unknown>): Promise<T> {
  return tauri().core.invoke<T>(cmd, args);
}

/**
 * 取当前窗口控制句柄
 * @returns 窗口对象
 */
export function currentWindow(): TauriWindow {
  return tauri().window.getCurrentWindow();
}
