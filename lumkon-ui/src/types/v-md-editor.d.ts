/**
 * v-md-editor 三方类型垫片
 * 包未内置类型声明，仅按项目内实际用到的入口与成员声明，勿随意扩展
 *
 * @author wangdiankun
 * @since 2026-11-28
 */

declare module '@kangc/v-md-editor' {
  import type { Plugin } from 'vue';

  /**
   * markdown 编辑器组件，全局注册后可作插件 use 主题
   */
  const markdownEditor: Plugin & {
    /**
     * 挂载主题插件
     * @param theme 主题对象
     * @param options 主题依赖，Hljs 传入 highlight.js 实例
     */
    use: (theme: unknown, options?: { Hljs?: unknown }) => void;
  };
  export default markdownEditor;
}

declare module '@kangc/v-md-editor/lib/preview.js' {
  import type { Plugin } from 'vue';

  /**
   * markdown 预览组件，成员与编辑器一致
   */
  const markdownPreview: Plugin & {
    /**
     * 挂载主题插件
     * @param theme 主题对象
     * @param options 主题依赖，Hljs 传入 highlight.js 实例
     */
    use: (theme: unknown, options?: { Hljs?: unknown }) => void;
  };
  export default markdownPreview;
}

declare module '@kangc/v-md-editor/lib/theme/github.js' {
  /**
   * github 主题包，仅作为 use 入参透传
   */
  const githubTheme: Record<string, unknown>;
  export default githubTheme;
}
