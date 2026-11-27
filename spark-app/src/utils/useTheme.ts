/**
 * 主题 composable，从 store 读取当前皮肤并暴露切换能力
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import {computed} from 'vue';
import type {ComputedRef} from 'vue';
import store from '@/store';
import {applyStatusBarTheme, getThemeClass} from '@/utils/themeUtil';
import type {ThemeName} from '@/utils/themeUtil';

/**
 * useTheme 返回值
 */
export interface UseThemeReturn {
  /**
   * 当前主题名，light | dark
   */
  theme: ComputedRef<ThemeName>;

  /**
   * 是否暗色皮肤
   */
  isDark: ComputedRef<boolean>;

  /**
   * 页面根节点绑定的主题类名
   */
  themeClass: ComputedRef<string>;

  /**
   * 切换亮暗并同步缓存与根节点
   */
  toggleTheme: () => void;

  /**
   * 指定主题
   */
  setTheme: (value: ThemeName) => void;
}

/**
 * 页面根节点绑 themeClass 就能拿到当前皮肤的 CSS 变量
 * @returns 主题状态与操作方法
 */
export function useTheme(): UseThemeReturn {
  const theme = computed<ThemeName>(() => store.getters['theme/getTheme']);
  const isDark = computed<boolean>(() => store.getters['theme/isDark']);
  const themeClass = computed<string>(() => getThemeClass(theme.value));

  // 每个页面创建时校正一次状态栏图标颜色，切换主题后由 store 同步
  applyStatusBarTheme(theme.value);

  function toggleTheme(): void {
    store.dispatch('theme/toggleTheme');
  }

  function setTheme(value: ThemeName): void {
    store.dispatch('theme/setTheme', value);
  }

  return {theme, isDark, themeClass, toggleTheme, setTheme};
}
