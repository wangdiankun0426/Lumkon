/**
 * 操作权限指令 - 无权限时移除元素
 * 用法 v-hasPermi="['sys:user:create']"，命中任一权限串即保留
 *
 * @author wangdiankun
 * @since 2026-11-28
 */
import type { App, ObjectDirective } from 'vue';
import { checkPermi } from '@/utils/permissionUtil';

export const hasPermi: ObjectDirective<HTMLElement, string[] | undefined> = {
  mounted(el, binding) {
    const perms = binding.value;
    if (!perms || !perms.length) {
      return;
    }
    const allowed = perms.some(perm => checkPermi(perm));
    if (!allowed && el.parentNode) {
      el.parentNode.removeChild(el);
    }
  },
};

/**
 * 注册权限指令
 * @param app Vue 应用实例
 */
export function installPermissionDirectives(app: App): void {
  app.directive('hasPermi', hasPermi);
}
