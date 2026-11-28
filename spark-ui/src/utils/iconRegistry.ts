/**
 * 图标注册表 - 菜单 icon 串解析为组件，兼容自定义图标与 Element Plus 图标
 */
import * as ElIcon from '@element-plus/icons-vue';
import type { Component } from 'vue';

// 图标包按运行时名称动态索引，命名空间对象转成字符串字典
const epIcons = ElIcon as Record<string, Component | undefined>;

const iconModules = import.meta.glob<{ default: Component }>('@/assets/icons/**/*.vue', { eager: true });
const customIconMap: Record<string, Component | undefined> = {};
Object.entries(iconModules).forEach(([path, mod]) => {
  const name = path.split('/').pop()?.replace(/\.vue$/, '');
  if (name) {
    customIconMap[name] = mod.default;
  }
});

/**
 * 解析图标名为组件，自定义优先其次 EP，缺省回退工作台图标
 * @param name 图标名
 * @returns 图标组件
 */
export function resolveIcon(name: string | null | undefined): Component | undefined {
  if (!name) {
    return customIconMap['dashboard'];
  }
  return customIconMap[name] || epIcons[name] || customIconMap['dashboard'];
}
