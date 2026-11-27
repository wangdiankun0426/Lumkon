/// <reference types="vite/client" />
/// <reference types="uview-plus/types" />

/**
 * 全局环境类型声明
 *
 * @author wangdiankun
 * @since 2026-11-28
 */

/**
 * 编译期注入的应用版本号，键表与 vite.config define 同步维护
 */
declare const __APP_VERSION__: string;

/**
 * vite define 伪造的 process.env 注入键
 */
declare namespace NodeJS {
  interface ProcessEnv {
    /**
     * 后端接口基址
     */
    BASE_HTTP_API: string;
  }
}

/**
 * 包自带声明未声明默认导出，按运行时 index.js 的 export default 补齐
 */
declare module 'uview-plus' {
  const uviewPlus: import('vue').Plugin;
  export default uviewPlus;
}
