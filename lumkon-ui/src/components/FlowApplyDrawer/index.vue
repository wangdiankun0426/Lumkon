<template>
  <flow-detail-drawer
      ref="detailDrawerRef"
      :visible="modelValue"
      v-model:name="form.name"
      v-model:description="form.description"
      v-model:level="form.level"
      :created-by-name="userInfo.name"
      :dept-name="userInfo.deptName"
      title="发起流程"
      :formJson="formJson"
      :bpmJson="bpmJson"
      :type="1"
      @close="handleClose"
  >
    <template #footer>
      <div class="apply-footer">
        <el-button @click="handleSubmitFlow">发起流程</el-button>
        <el-button @click="handleClose">关闭</el-button>
      </div>
    </template>
  </flow-detail-drawer>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { showTemplateDetailAPI } from '@/api/flow/template'
import { createFlowInstanceAPI, type FlowInstanceCreateParams, type FlowInstanceValueParams } from '@/api/flow/instance'
import { isOk } from '@/types/api'
import { collectFormValues, validateFormValues, type FormSchema } from '@/views/formDesigner/formSchema'
import { parseAs } from '@/utils/json'
import { useGetter } from '@/store/typed'
import type { UserInfo } from '@/types/user'
import FlowDetailDrawer from '@/components/FlowDetailDrawer/index.vue'

/**
 * 流程申请抽屉参数
 */
interface FlowApplyDrawerProps {
  /**
   * 抽屉显隐
   */
  modelValue?: boolean;

  /**
   * 流程模板id
   */
  templateId?: number;
}

/**
 * 流程发起表单状态，字段形状对齐 FlowInstanceCreateParams
 */
interface FlowFormState {
  /**
   * 流程模板id
   */
  templateId?: number;

  /**
   * 模板版本id
   */
  templateRevId?: number;

  /**
   * 表单id
   */
  formId?: number;

  /**
   * 表单版本id
   */
  formRevId?: number;

  /**
   * flowable 流程定义key
   */
  processId?: string;

  /**
   * 实例名称
   */
  name?: string;

  /**
   * 实例描述
   */
  description?: string;

  /**
   * 紧急程度，1一般 2重要 3紧急
   */
  level: number;

  /**
   * 表单值列表
   */
  values?: FlowInstanceValueParams[];
}

/**
 * FlowDetailDrawer 暴露方法的最小契约
 */
interface FlowDrawerExpose {
  /**
   * 校验标题必填
   */
  validateTitle: () => Promise<boolean>;
}

const props = withDefaults(defineProps<FlowApplyDrawerProps>(), {
  modelValue: false
})
const emit = defineEmits<{
  'update:modelValue': [value: boolean];
  success: [];
}>()

// 空表单Schema占位，与关闭态一致
const EMPTY_FORM_SCHEMA: FormSchema = { formConfig: {}, widgetList: [] }

const userInfoGetter = useGetter('user/getUserInfo')
// 未登录时按空对象兜底，抽屉直接读字段
const userInfo = computed<Partial<UserInfo>>(() => userInfoGetter.value ?? {})
const formJson = ref<FormSchema>(EMPTY_FORM_SCHEMA)
const bpmJson = ref<Record<string, unknown>>({})
const detailDrawerRef = ref<FlowDrawerExpose | null>(null)
const form = ref<FlowFormState>(createEmptyFlowForm())

// 显隐与模板id同一批次变化，合并监听避免重复拉取模板详情
watch(
    () => [props.modelValue, props.templateId] as const,
    ([visible, templateId]) => {
      if (visible && templateId != null) {
        loadTemplate(templateId)
      }
    }
)

/**
 * 构造空流程发起表单
 */
function createEmptyFlowForm(): FlowFormState {
  return {
    templateId: undefined,
    templateRevId: undefined,
    formId: undefined,
    formRevId: undefined,
    processId: undefined,
    name: undefined,
    description: undefined,
    level: 1
  }
}

/**
 * 加载流程模板详情并初始化发起表单
 * @param templateId 流程模板id
 */
function loadTemplate(templateId: number): void {
  showTemplateDetailAPI({ id: templateId }).then(res => {
    if (!isOk(res) || !res.data.formJson || !res.data.bpmJson) {
      handleClose()
      return
    }
    formJson.value = parseAs<FormSchema>(res.data.formJson)
    bpmJson.value = parseAs<Record<string, unknown>>(res.data.bpmJson)
    form.value.templateId = res.data.id
    form.value.templateRevId = res.data.revId
    form.value.formId = res.data.formId
    form.value.formRevId = res.data.formRevId
    form.value.processId = res.data.processId
    form.value.name = res.data.name
  }).catch(() => {})
}

/**
 * 提交流程申请
 */
async function handleSubmitFlow(): Promise<void> {
  const titleValid = await detailDrawerRef.value?.validateTitle()
  if (!titleValid) {
    return
  }
  const validation = validateFormValues(formJson.value, '发起')
  if (!validation.valid) {
    ElMessage.warning(validation.message)
    return
  }
  // 字段值形状由后端绑定，采集点单点转换
  form.value.values = collectFormValues(formJson.value) as FlowInstanceValueParams[]
  createFlowInstanceAPI(form.value as FlowInstanceCreateParams).then(res => {
    if (!isOk(res)) {
      return
    }
    ElMessage.success('流程发起成功')
    emit('success')
    handleClose()
  })
}

/**
 * 关闭抽屉并重置表单
 */
function handleClose(): void {
  formJson.value = EMPTY_FORM_SCHEMA
  bpmJson.value = {}
  form.value = createEmptyFlowForm()
  emit('update:modelValue', false)
}
</script>

<style scoped lang="scss">
.apply-footer {
  padding: 0 $spacing-md;
}
</style>