/**
 * 防抖与节流工具
 *
 * @author wangdiankun
 * @since 2026-11-28
 */

/**
 * 防抖后的函数，附带取消与立即执行能力
 */
export interface DebouncedFunction<TArgs extends unknown[]> {
  /**
   * 调用即重新计时
   */
  (...args: TArgs): void;

  /**
   * 取消防抖，丢弃待执行的调用
   */
  cancel(): void;

  /**
   * 丢弃待执行计时并立即调用原函数
   */
  flush(...args: TArgs): void;
}

/**
 * Vue 组合式 API：防抖函数
 * @param fn 需要防抖的函数
 * @param delay 延迟时间，单位毫秒，默认 1000
 * @returns 防抖后的函数
 */
export function useDebounceFn<TArgs extends unknown[]>(
  fn: (...args: TArgs) => unknown,
  delay = 1000
): DebouncedFunction<TArgs> {
  let timer: ReturnType<typeof setTimeout> | null = null;

  // 取消防抖
  function cancel(this: unknown): void {
    if (timer !== null) {
      clearTimeout(timer);
      timer = null;
    }
  }

  function invoke(this: unknown, ...args: TArgs): void {
    if (timer !== null) {
      clearTimeout(timer);
    }
    timer = setTimeout(() => {
      fn.apply(this, args);
      timer = null;
    }, delay);
  }

  // 立即执行
  function flush(this: unknown, ...args: TArgs): void {
    cancel.call(this);
    fn.apply(this, args);
  }

  return Object.assign(invoke, { cancel, flush });
}

/**
 * 节流函数
 * @param fn 需要节流的函数
 * @param interval 间隔时间，单位毫秒，默认 1000
 * @returns 节流后的函数
 */
export function useThrottleFn<TArgs extends unknown[]>(
  fn: (...args: TArgs) => unknown,
  interval = 1000
): (...args: TArgs) => void {
  let lastTime = 0;
  return function (this: unknown, ...args: TArgs): void {
    const now = Date.now();
    if (now - lastTime >= interval) {
      lastTime = now;
      fn.apply(this, args);
    }
  };
}
