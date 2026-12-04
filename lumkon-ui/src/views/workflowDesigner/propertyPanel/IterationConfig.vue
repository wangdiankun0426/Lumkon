<template>
  <div class="iteration-config">
    <el-divider>迭代配置</el-divider>
    <el-form-item label="子工作流">
      <el-select
          v-model="form.config.templateId"
          placeholder="选择已发布的子工作流"
          style="width:100%"
          filterable
          clearable
          @change="emit('update')"
      >
        <el-option
            v-for="w in workflowList"
            :key="w.id"
            :label="w.name"
            :value="w.id"
        />
      </el-select>
    </el-form-item>
    <el-form-item label="迭代数组">
      <var-field
          clearable
          v-model="form.config.itemsVar"
          textarea
          :rows="3"
          placeholder="选择数组变量，支持JSON数组或换行分隔文本"
          @change="emit('update')"
      />
    </el-form-item>
    <el-form-item label="迭代上限">
      <el-input-number
          v-model="form.config.maxIterations"
          :min="1"
          :max="100"
          :step="1"
          @change="emit('update')"
      />
    </el-form-item>
    <el-form-item label="单项失败时">
      <el-radio-group
          v-model="form.config.failStrategy"
          @change="emit('update')"
      >
        <el-radio value="abort">终止迭代</el-radio>
        <el-radio value="skip">跳过继续</el-radio>
      </el-radio-group>
    </el-form-item>
    <el-form-item label="单项输出键">
      <el-input
          v-model="form.config.outputKey"
          placeholder="选填，取子工作流结束节点声明的键，不填取汇总文本"
          clearable
          @change="emit('update')"
      />
    </el-form-item>
    <el-divider>输出数据</el-divider>
    <div
        v-for="b in outputVar"
        :key="b.value"
        class="var-row"
    >
      <span class="var-label">{{ b.label }}</span>
      <code
          class="var-code"
          :title="b.value"
          v-text="b.value"
      ></code>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { pageWorkflowListAPI } from '@/api/workflow/template'
import type { WfTemplateQuery } from '@/api/workflow/template'
import { isOk } from '@/types/api'
import VarField from '../var/VarField.vue'
import { getNodeOutputs } from '../nodes/index'
import type { WfFormModel, WfNodeOutput } from '../nodes/index'

const props = withDefaults(defineProps<{
  /** 节点表单态 */
  form: WfFormModel;
  /** 当前工作流id，排除自递归 */
  workflowId?: string | number | null;
}>(), {
  workflowId: null
})
const emit = defineEmits<{ update: [] }>()

if (props.form.config.maxIterations === undefined || props.form.config.maxIterations === null) {
  props.form.config.maxIterations = 10
}
if (!props.form.config.failStrategy) {
  props.form.config.failStrategy = 'abort'
}

const workflowList = ref<Array<{ id: number; name?: string; status?: number; revId?: number }>>([])
onMounted(async () => {
  // 字典接口失败时保持空候选，不阻断面板挂载
  try {
    // page 为服务端分页开关参数，DTO 查询类型未声明，单点扩展类型透传
    const wfQuery: WfTemplateQuery & { page?: boolean } = { page: false }
    const res = await pageWorkflowListAPI(wfQuery)
    if (isOk(res) && res.data.rows) {
      // 排除当前工作流自身，避免迭代直接自递归
      // 后端字典行必带 id/name，单点收敛为选项必需形状
      workflowList.value = (res.data.rows as Array<{ id: number; name?: string; status?: number; revId?: number }>).filter(w =>
        w.status === 1 && w.revId && String(w.id) !== String(props.workflowId)
      )
    }
  } catch (e) {
    workflowList.value = []
  }
})

const outputVar = computed<WfNodeOutput[]>(() => getNodeOutputs(props.form))
</script>

<style scoped lang="scss">
.var-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px;
  .var-label {
    flex-shrink: 0;
    font-size: 13px;
    color: $color-text-primary;
  }
  .var-code {
    flex: 1;
    min-width: 0;
    font-size: 12px;
    color: $app-primary;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
}
</style>