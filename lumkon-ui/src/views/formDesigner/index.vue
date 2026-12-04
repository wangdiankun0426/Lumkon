<template>
  <el-container class="component-box">
    <!--左侧面板-->
    <el-aside class="left-widget-panel">
      <widgetPanel :designer="designer" />
    </el-aside>
    <!--中间面板-->
    <el-container class="middle-form-widget">
      <!--工具栏：按钮统一 plain 白底，包一层容器靠右摆放-->
      <el-header>
        <div class="toolbar-buttons">
          <el-button
              plain
              @click="handleClearWidget"
          ><el-icon><Delete /></el-icon>清空表单</el-button>
          <el-button
              plain
              @click="handleViewForm"
          ><el-icon><View /></el-icon>预览表单</el-button>
          <el-button
              plain
              @click="handleOpenJson"
          ><el-icon><Tickets /></el-icon>JSON数据</el-button>
          <el-button
              v-hasPermi="['form:form:saveJson']"
              type="primary"
              @click="handleSaveForm"
          ><el-icon><Select /></el-icon>保存模板</el-button>
        </div>
      </el-header>
      <!--表单-->
      <el-main>
        <formWidget :designer="designer" />
      </el-main>
    </el-container>
    <!-- 右侧-->
    <el-aside
        class="right-setting-panel"
        v-if="designer.widgetList.length > 0"
    >
      <settingPanel :designer="designer" />
    </el-aside>
  </el-container>
  <!--表单预览组件-->
  <el-dialog
      v-model="viewFormVisible"
      title="表单预览"
  >
    <!-- 每次预览重建滚动容器，组件动作重新执行且滚动位置回到顶部 -->
    <div
        class="form-preview-box"
        :key="formKey"
    >
      <form-view :form="previewForm" />
    </div>
  </el-dialog>
  <!--表单JSON：可复制到其他表单应用，也可粘贴其他表单的JSON后应用到当前表单-->
  <el-drawer
      v-model="jsonVisible"
      title="表单 JSON"
      direction="ltr"
      :size="920"
  >
    <div class="json-box">
      <el-input
          v-model="jsonText"
          type="textarea"
          :rows="24"
          placeholder="打开时填入当前表单JSON，可复制到其他表单应用，也可粘贴其他表单的JSON后点击应用"
      />
    </div>
    <template #footer>
      <el-button
          plain
          @click="handleCopyJson"
      ><el-icon><CopyDocument /></el-icon>复制当前</el-button>
      <el-button
          type="primary"
          @click="handleApplyJson"
      ><el-icon><Check /></el-icon>应用</el-button>
    </template>
  </el-drawer>
</template>
<script setup lang="ts">
import {ref} from 'vue';
import widgetPanel from './widgetPanel/index.vue';
import formWidget from './formWidget/index.vue';
import settingPanel from './settingPanel/index.vue';
import FormView from '../../components/FormView/index.vue';
import { buildFormTemplate, validateFormSchema } from '@/views/formDesigner/formSchema';
import type { DesignerFormConfig, DesignerState, DesignerWidget, FormSchema } from '@/views/formDesigner/formSchema';
import type { FormQuery, FormSaveParams } from '@/api/form/form';
import {queryFormJsonAPI, saveFormJsonAPI} from '@/api/form/form';
import { useRoute, useRouter } from 'vue-router';
import {ElMessage} from "element-plus";
import { isOk } from '@/types/api';
import { tryParseAs } from '@/utils/json';
const route = useRoute();
const router = useRouter();
// 路由参数为字符串，接口按数值 id 绑定
const id = Number(route.params.id);
// 路由带版本号时编辑指定版本，不带版本号时编辑当前最新版本
const revId = route.params.revId ? Number(route.params.revId) : undefined;
const designer = ref<DesignerState>({
  widgetList: [],
  formConfig: {
    position: "right",
    size: "default",
  },
  selectedId: null,
});
const viewFormVisible = ref(false);
const formKey = ref(0);
// 预览表单数据：预览时事件动作会改写 config，必须用深拷贝，否则会被保存时落库
const previewForm = ref<DesignerState>();
const jsonVisible = ref(false);
const jsonText = ref('');

handleGetFormJson();

/**
 * 模板Schema转设计器状态，键已在 validateFormSchema 中收敛
 * @param schema 模板Schema
 * @param selectedId 初始选中下标
 * @returns 设计器状态
 */
function toDesignerState(schema: FormSchema, selectedId: number | null): DesignerState {
  return {
    // 校验通过的模板编码必为非空字符串，收窄为设计器组件形状
    widgetList: schema.widgetList as DesignerWidget[],
    // 校验通过的 formConfig 仅画布已知键被消费，收窄为设计器形状
    formConfig: schema.formConfig as DesignerFormConfig,
    selectedId: selectedId,
  };
}

/**
 * 获取表单json
 * 路由带版本号时查指定版本，不带版本号时后端默认取表单当前版本
 */
function handleGetFormJson(): void {
  if (!id) {
    return
  }
  const query: FormQuery = {
    id: id,
  }
  if (revId) {
    query.revId = revId
  }
  queryFormJsonAPI(query).then(res => {
    if (!isOk(res) || !res.data) {
      return;
    }
    const form = tryParseAs<FormSchema>(res.data);
    if (!form) {
      ElMessage.warning("表单JSON格式有误，请检查后重试");
      return;
    }
    const validation = validateFormSchema(form);
    if (!validation.valid) {
      ElMessage.warning(validation.message);
      return;
    }
    // 打开设计器默认选中第一个组件，右侧设置面板可直接编辑；无组件时不选
    designer.value = toDesignerState(buildFormTemplate(form), form.widgetList.length > 0 ? 0 : null);
  });
}

/**
 * 清空组件列表
 */
function handleClearWidget(): void {
  designer.value = {
    widgetList: [],
    formConfig: {
      position: "right",
      size: "default",
    },
    selectedId: null
  };
}

/**
 * 保存表单
 */
function handleSaveForm(): void {
  if (!id) {
    return
  }
  const validation = validateFormSchema(designer.value);
  if (!validation.valid) {
    ElMessage.warning(validation.message);
    return;
  }
  const form: FormSaveParams = {
    id: id,
    formJson: JSON.stringify(buildFormTemplate(designer.value)),
  }
  saveFormJsonAPI(form).then(res => {
    if (!isOk(res)) {
      return;
    }
    ElMessage.success("保存成功");
    if (route.params.revId) {
      router.replace(`/form/designer/${id}`);
    }
  });
}

/**
 * 预览表单
 */
function handleViewForm(): void {
  const validation = validateFormSchema(designer.value);
  if (!validation.valid) {
    ElMessage.warning(validation.message);
    return;
  }
  // 预览使用独立模板，避免事件动作污染画布数据后被保存落库
  previewForm.value = toDesignerState(buildFormTemplate(designer.value), null);
  formKey.value++;
  viewFormVisible.value = true;
}

/**
 * 当前表单可移植的JSON：组件列表与表单配置，不含选中态
 */
function buildFormJson(): FormSchema {
  return buildFormTemplate(designer.value);
}

/**
 * 打开JSON抽屉并填入当前表单JSON
 */
function handleOpenJson(): void {
  jsonText.value = JSON.stringify(buildFormJson(), null, 2);
  jsonVisible.value = true;
}

/**
 * 复制当前表单JSON到剪贴板
 */
function handleCopyJson(): void {
  const text = JSON.stringify(buildFormJson(), null, 2);
  const done = () => ElMessage.success("已复制表单JSON");
  if (navigator.clipboard && window.isSecureContext) {
    navigator.clipboard.writeText(text).then(done).catch(() => fallbackCopy(text, done));
  } else {
    fallbackCopy(text, done);
  }
}

/**
 * 剪贴板API不可用时的降级复制
 * @param text 文本内容
 * @param done 成功回调
 */
function fallbackCopy(text: string, done: () => void): void {
  const ta = document.createElement('textarea');
  ta.value = text;
  ta.style.position = 'fixed';
  ta.style.opacity = '0';
  document.body.appendChild(ta);
  ta.select();
  try {
    document.execCommand('copy');
    done();
  } finally {
    document.body.removeChild(ta);
  }
}

/**
 * 应用JSON替换当前表单：整体覆盖组件列表与表单配置，不保留原有组件
 */
function handleApplyJson(): void {
  const json = tryParseAs<FormSchema | FormSchema['widgetList']>(jsonText.value);
  if (json === null) {
    ElMessage.warning("JSON格式有误，请检查后重试");
    return;
  }
  // 兼容只粘贴组件数组的情况
  const source = Array.isArray(json) ? { widgetList: json, formConfig: undefined } : json;
  if (!source.widgetList || !Array.isArray(source.widgetList) || source.widgetList.length === 0) {
    ElMessage.warning("JSON中没有可应用的组件");
    return;
  }
  const candidate: FormSchema = {
    widgetList: source.widgetList,
    formConfig: source.formConfig === undefined ? designer.value.formConfig : source.formConfig,
  };
  const validation = validateFormSchema(candidate);
  if (!validation.valid) {
    ElMessage.warning(validation.message);
    return;
  }
  const template = buildFormTemplate(candidate);
  // 校验通过的模板收窄为设计器形状
  designer.value.widgetList = template.widgetList as DesignerWidget[];
  designer.value.formConfig = template.formConfig as DesignerFormConfig;
  designer.value.selectedId = null;
  jsonText.value = JSON.stringify(buildFormJson(), null, 2);
  ElMessage.success("已应用" + template.widgetList.length + "个组件");
}
</script>
<style lang="scss" scoped>
.component-box {
  height: 100vh;
  padding: 0;
  background-color: $bg-card;
}
.left-widget-panel {
  height: 100%;
  padding: $spacing-sm;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: 0 $border-radius-md $border-radius-md 0;
  box-shadow: $shadow-card;
  transition: $transition-normal;
  &:hover {
    box-shadow: $shadow-card-hover;
  }
  width: 15%;
  min-width: 208px;
  max-width: 240px;
}
.middle-form-widget {
  height: 100%;
  padding: 0 10px;
  .el-main {
    background-color: transparent;
    min-height: 0;
    overflow: hidden;
  }
  .el-header {
    padding: 5px 10px 0;
    height: 40px;
    border-bottom: 1px solid $border-color-light;
  }
  .toolbar-buttons {
    display: flex;
    justify-content: flex-end;
    align-items: center;
  }
}
.right-setting-panel {
  height: 100%;
  padding: $spacing-sm;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md 0 0 $border-radius-md;
  box-shadow: $shadow-card;
  transition: $transition-normal;
  &:hover {
    box-shadow: $shadow-card-hover;
  }
  width: 20%;
  min-width: 300px;
  max-width: 340px;
}
.form-preview-box {
  box-sizing: border-box;
  height: min(60vh, calc(100vh - 240px));
  padding-right: $spacing-sm;
  overflow-y: auto;
  overflow-x: hidden;
  overscroll-behavior: contain;
}
.json-box {
  height: 100%;
  display: flex;
  flex-direction: column;
}
.json-box :deep(.el-textarea) {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}
.json-box :deep(.el-textarea__inner) {
  flex: 1;
  min-height: 0;
  height: 100%;
  resize: none;
  font-family: Consolas, Monaco, 'Courier New', monospace;
  font-size: 12px;
  line-height: 1.5;
}
</style>
