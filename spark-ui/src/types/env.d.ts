/// <reference types="vite/client" />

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
 * pdfjs worker 经 ?url 引入的模块声明补充
 */
declare module '*?worker&url' {
  const src: string;
  export default src;
}
