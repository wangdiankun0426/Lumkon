<template>
  <el-select
      v-model="innerValue"
      :multiple="multiple"
      :disabled="disabled"
      :placeholder="placeholder"
      :clearable="clearable"
      :size="size"
      :collapse-tags="collapseTags"
      :fit-input-width="fitInputWidth"
      filterable
      :loading="loading"
      @change="handleChange"
  >
    <el-option
        v-for="role in roleList"
        :key="role.id"
        :label="role.name"
        :value="role.id"
    />
  </el-select>
</template>

<script setup lang="ts">
import { ref, watch, onMounted } from 'vue'
import { pageRoleListAPI } from '@/api/manage/sys/role'
import type { RoleRow } from '@/api/manage/sys/role'
import { isOk } from '@/types/api'

defineOptions({ name: 'selectRole' })

// 选中值，单选为单个 id，多选为 id 数组，与 el-select 值域对齐
type SelectedValue = number | string | Array<number | string> | null

interface Props {
  /**
   * 多选绑 ID 数组；单选绑单个 ID
   */
  modelValue?: SelectedValue

  /**
   * 是否多选
   */
  multiple?: boolean

  /**
   * 整体禁用
   */
  disabled?: boolean

  /**
   * 占位文案
   */
  placeholder?: string

  /**
   * 是否可清空
   */
  clearable?: boolean

  /**
   * 透传 el-select size，取值为 EP size 字面量联合
   */
  size?: '' | 'small' | 'default' | 'large'

  /**
   * 多选时是否折叠 tag
   */
  collapseTags?: boolean

  /**
   * 下拉宽度跟随输入框
   */
  fitInputWidth?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: null,
  multiple: false,
  disabled: false,
  placeholder: '请选择角色',
  clearable: true,
  size: '',
  collapseTags: false,
  fitInputWidth: true
})

const emit = defineEmits<{
  /**
   * 同步选中值
   */
  'update:modelValue': [value: SelectedValue]

  /**
   * 同步选中名称，多选为名称数组、单选为名称串
   */
  'update:showValue': [value: string | string[]]

  /**
   * 选中值变化
   */
  change: [value: SelectedValue]
}>()

const roleList = ref<RoleRow[]>([])
const loading = ref<boolean>(false)

const innerValue = ref<SelectedValue>(
    props.multiple
      ? (Array.isArray(props.modelValue) ? [...props.modelValue] : [])
      : props.modelValue
)

watch(() => props.modelValue, (val) => {
  if (props.multiple) {
    innerValue.value = Array.isArray(val) ? [...val] : []
  } else {
    innerValue.value = val
  }
}, { deep: true })

async function loadRoleList(): Promise<void> {
  loading.value = true
  try {
    const res = await pageRoleListAPI({ page: false })
    if (isOk(res)) {
      roleList.value = res.data.rows || []
    }
  } finally {
    loading.value = false
  }
}

function getNamesByIds(ids: Array<number | string>): string[] {
  return ids
      .map(id => roleList.value.find(r => r.id === id)?.name)
      .filter((name): name is string => Boolean(name))
}

function handleChange(val: SelectedValue): void {
  emit('update:modelValue', val)
  if (props.multiple) {
    emit('update:showValue', Array.isArray(val) ? getNamesByIds(val) : [])
  } else {
    const role = roleList.value.find(r => r.id === val)
    emit('update:showValue', role?.name || '')
  }
  emit('change', val)
}

onMounted(loadRoleList)
</script>

<style scoped lang="scss">
</style>