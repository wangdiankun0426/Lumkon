/**
 * Tauri 2 全局注入对象（withGlobalTauri）的类型声明，只声明项目实测用到的成员
 *
 * @author wangdiankun
 * @since 2026-11-28
 */

interface TauriInvoke {
  /**
   * 调用 Rust 命令
   * @param cmd 命令名
   * @param args 参数包
   * @returns 命令结果 Promise
   */
  invoke: <T>(cmd: string, args?: Record<string, unknown>) => Promise<T>;
}

interface TauriEvent<T> {
  /**
   * 事件名
   */
  event: string;

  /**
   * 事件载荷
   */
  payload: T;
}

interface TauriEventApi {
  /**
   * 监听前端事件
   * @param name 事件名
   * @param handler 回调
   * @returns 取消监听的函数 Promise
   */
  listen: <T>(name: string, handler: (e: TauriEvent<T>) => void) => Promise<() => void>;
}

interface TauriWindow {
  /**
   * 窗口标签，主窗口为 main
   */
  label: string;

  /**
   * 是否最大化
   * @returns 最大化状态
   */
  isMaximized: () => Promise<boolean>;

  /**
   * 最小化窗口
   * @returns 完成 Promise
   */
  minimize: () => Promise<void>;

  /**
   * 切换最大化/还原
   * @returns 完成 Promise
   */
  toggleMaximize: () => Promise<void>;

  /**
   * 隐藏窗口
   * @returns 完成 Promise
   */
  hide: () => Promise<void>;

  /**
   * 监听窗口尺寸变化
   * @param handler 回调
   * @returns 取消监听的函数 Promise
   */
  onResized: (handler: () => void) => Promise<() => void>;

  /**
   * 监听最大化事件
   * @param handler 回调
   * @returns 取消监听的函数 Promise
   */
  onMaximized: (handler: () => void) => Promise<() => void>;

  /**
   * 监听还原事件
   * @param handler 回调
   * @returns 取消监听的函数 Promise
   */
  onUnmaximized: (handler: () => void) => Promise<() => void>;
}

interface TauriWindowApi {
  /**
   * 取当前窗口句柄
   * @returns 当前窗口
   */
  getCurrentWindow: () => TauriWindow;
}

interface TauriPathApi {
  /**
   * 拼接路径片段
   * @param parts 片段
   * @returns 拼接结果 Promise
   */
  join: (...parts: string[]) => Promise<string>;

  /**
   * 系统文档目录
   * @returns 目录路径 Promise
   */
  documentDir: () => Promise<string>;
}

interface TauriFsApi {
  /**
   * 创建目录
   * @param path 目录路径
   * @param options 递归选项
   * @returns 完成 Promise
   */
  mkdir: (path: string, options?: { recursive?: boolean }) => Promise<void>;

  /**
   * 写文件
   * @param path 文件路径
   * @param data 内容
   * @returns 完成 Promise
   */
  writeFile: (path: string, data: Uint8Array) => Promise<void>;

  /**
   * 判断路径是否存在
   * @param path 路径
   * @returns 是否存在 Promise
   */
  exists: (path: string) => Promise<boolean>;
}

interface TauriDialogApi {
  /**
   * 打开系统选择对话框
   * @param options 对话框选项
   * @returns 选中路径，取消为 null
   */
  open: (options: { directory?: boolean; defaultPath?: string }) => Promise<string | null>;
}

interface TauriGlobal {
  /**
   * 核心命令通道
   */
  core: TauriInvoke;

  /**
   * Rust 到前端事件
   */
  event: TauriEventApi;

  /**
   * 窗口控制
   */
  window: TauriWindowApi;

  /**
   * 路径工具
   */
  path: TauriPathApi;

  /**
   * 文件系统
   */
  fs: TauriFsApi;

  /**
   * 系统对话框
   */
  dialog: TauriDialogApi;
}

interface Window {
  /**
   * Tauri 注入的全局对象，浏览器环境不存在
   */
  __TAURI__?: TauriGlobal;

  /**
   * Tauri 内核注入标识，用于环境检测
   */
  __TAURI_INTERNALS__?: unknown;
}
