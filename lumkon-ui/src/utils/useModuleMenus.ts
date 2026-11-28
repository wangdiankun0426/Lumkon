/**
 * 模块侧栏菜单 - 按当前路由所属模块从菜单树派生分组侧栏项
 */
import {computed} from 'vue';
import type {ComputedRef, Component} from 'vue';
import {useRoute} from 'vue-router';
import {useGetter} from '@/store/typed';
import type {MenuNode} from '@/types/menu';
import {resolveIcon} from '@/utils/iconRegistry';

/**
 * 侧栏分组标题项
 */
export interface SidebarGroupItem {
    /**
     * 项类型
     */
    type: 'group';

    /**
     * 唯一键
     */
    key: string;

    /**
     * 分组标题
     */
    title: string;
}

/**
 * 侧栏菜单跳转项
 */
export interface SidebarLinkItem {
    /**
     * 项类型
     */
    type: 'item';

    /**
     * 唯一键
     */
    key: string;

    /**
     * 路由路径
     */
    path: string;

    /**
     * 展示文案
     */
    label: string;

    /**
     * 图标组件
     */
    icon: Component | undefined;
}

/**
 * 侧栏项，分组标题或跳转项
 */
export type SidebarItem = SidebarGroupItem | SidebarLinkItem;

/**
 * 派生当前模块的侧栏菜单项，分组目录保留标题、叶子菜单解析图标，隐藏项跳过
 * @returns 侧栏菜单项集合
 */
export function useModuleMenus(): { sidebarItems: ComputedRef<SidebarItem[]> } {
  const route = useRoute();
  const menuTreeGetter = useGetter('permission/menuTree');
  const sidebarItems = computed<SidebarItem[]>(() => {
    const menuTree = menuTreeGetter.value;
    const segment = route.path.split('/')[1];
    const modulePath = segment ? '/' + segment : '';
    const mod = menuTree.find(node => node.path === modulePath);
    if (!mod || !mod.children) {
      return [];
    }
    const items: SidebarItem[] = [];
    flattenSidebar(mod.children, items);
    return items;
  });
  return {sidebarItems};
}

/**
 * 递归拍平菜单为侧栏项，无路径目录转为分组标题，空分组与隐藏节点跳过
 * @param nodes 菜单节点数组
 * @param out 收集结果数组
 */
function flattenSidebar(nodes: MenuNode[], out: SidebarItem[]): void {
  nodes.forEach(node => {
    if (node.hidden) {
      return;
    }
    if (!node.path && node.children && node.children.length) {
      const groupItems: SidebarItem[] = [];
      flattenSidebar(node.children, groupItems);
      if (groupItems.length) {
        out.push({type: 'group', key: node.code ?? node.path ?? '', title: node.title ?? ''});
        out.push(...groupItems);
      }
      return;
    }
    if (node.path) {
      out.push({type: 'item', key: node.code ?? node.path ?? '', path: node.path, label: node.title ?? '', icon: resolveIcon(node.icon)});
    }
  });
}
