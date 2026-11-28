/**
 * vue-office 预览组件类型垫片
 * 包自带声明把组件写成普通对象，模板中作为组件使用时校验不过，按消费页实际用到的 prop 修正为组件类型
 *
 * @author wangdiankun
 * @since 2026-11-28
 */

declare module '@vue-office/docx' {
  import type { DefineComponent } from 'vue';

  /**
   * word 预览组件，消费页仅传文件源
   */
  const VueOfficeDocx: DefineComponent<{ src?: string | ArrayBuffer | Blob }>;
  export default VueOfficeDocx;
}

declare module '@vue-office/excel' {
  import type { DefineComponent } from 'vue';

  /**
   * excel 预览组件，消费页仅传文件源
   */
  const VueOfficeExcel: DefineComponent<{ src?: string | ArrayBuffer | Blob }>;
  export default VueOfficeExcel;
}

declare module '@vue-office/pptx' {
  import type { DefineComponent } from 'vue';

  /**
   * ppt 预览组件，消费页传文件源与渲染选项
   */
  const VueOfficePptx: DefineComponent<{ src?: string | ArrayBuffer | Blob; options?: Record<string, unknown> }>;
  export default VueOfficePptx;
}
