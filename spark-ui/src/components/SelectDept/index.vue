<template>
  <el-tree-select
      ref="treeSelectRef"
      v-model="innerValue"
      :data="deptTree"
      :multiple="multiple"
      :disabled="disabled"
      :placeholder="placeholder"
      :clearable="clearable"
      :size="size"
      :collapse-tags="collapseTags"
      :check-strictly="checkStrictly"
      check-on-click-node
      :render-after-expand="false"
      :props="treeProps"
      node-key="id"
      :show-checkbox="multiple"
      filterable
      :loading="loading"
      @check="handleCheck"
      @change="handleChange"
  />
</template>

<script setup lang="ts">
import { ref, watch, onMounted } from 'vue'
import { ElTreeSelect } from 'element-plus'
import { treeDeptAPI } from '@/api/manage/sys/dept'
import type { DeptTreeNode } from '@/api/manage/sys/dept'
import { isOk } from '@/types/api'

defineOptions({ name: 'selectDept' })

// 选中值，单选为单个 id，多选为 id 数组，与 el-tree-select 值域对齐
type SelectedValue = number | string | Array<number | string> | null

// el-tree-select 挂载后才在实例上动态暴露取勾选键方法，类型声明未覆盖，声明本组件用到的最小能力
interface TreeCheckedKeysGetter {
  getCheckedKeys: (leafOnly?: boolean) => Array<number | string>
}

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
   * 透传 el-tree-select size，空串表示继承全局配置
   */
  size?: '' | 'small' | 'default' | 'large'

  /**
   * 多选时是否折叠 tag
   */
  collapseTags?: boolean

  /**
   * 父子不关联勾选（勾选父节点不会自动勾选子节点）
   */
  checkStrictly?: boolean

  /**
   * 外部传入部门树（不传则内部自动加载 treeDeptAPI）
   */
  data?: DeptTreeNode[]
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: null,
  multiple: false,
  disabled: false,
  placeholder: '请选择部门',
  clearable: true,
  size: '',
  collapseTags: false,
  checkStrictly: true,
  data: undefined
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

const treeSelectRef = ref<InstanceType<typeof ElTreeSelect> | null>(null)

const deptTree = ref<DeptTreeNode[]>(props.data || [])
const loading = ref<boolean>(false)
const treeProps = { label: 'name', value: 'id', children: 'children' }

// el-tree-select 内部值，由 props.modelValue 同步
const innerValue = ref<SelectedValue>(
  props.multiple
    ? (Array.isArray(props.modelValue) ? [...props.modelValue] : [])
    : props.modelValue
)

// 同步外部传入的 modelValue
watch(() => props.modelValue, (val) => {
  if (props.multiple) {
    innerValue.value = Array.isArray(val) ? [...val] : []
  } else {
    innerValue.value = val
  }
}, { deep: true })

// 外部传入 data 时同步
watch(() => props.data, (val) => {
  if (val !== undefined) deptTree.value = val
})

// 加载部门树
async function loadDeptTree(): Promise<void> {
  // 外部已传 data 则不加载
  if (props.data !== undefined) return
  loading.value = true
  try {
    const res = await treeDeptAPI()
    if (isOk(res)) {
      deptTree.value = res.data || []
    }
  } finally {
    loading.value = false
  }
}

// 递归从部门树中按 ID 找节点名称
function findNameByIds(ids: Array<number | string>): string[] {
  const result: string[] = []
  const walk = (nodes: DeptTreeNode[]): void => {
    for (const node of nodes) {
      if (ids.includes(node.id) && node.name) result.push(node.name)
      if (node.children?.length) walk(node.children)
    }
  }
  walk(deptTree.value)
  return result
}

// 统一对外 emit
function emitChange(val: SelectedValue): void {
  emit('update:modelValue', val)
  if (props.multiple) {
    emit('update:showValue', Array.isArray(val) ? findNameByIds(val) : [])
  } else {
    const names = val === null || Array.isArray(val) ? [] : findNameByIds([val])
    emit('update:showValue', names[0] || '')
  }
  emit('change', val)
}

// 多选模式下复选框勾选触发（el-tree 的 check 事件，change 事件不触发）
function handleCheck(): void {
  if (!props.multiple) return
  // 单点断言桥接实例动态暴露的取勾选键方法
  const getter = treeSelectRef.value as unknown as TreeCheckedKeysGetter | null
  const checkedKeys = getter ? getter.getCheckedKeys() : []
  innerValue.value = checkedKeys
  emitChange(checkedKeys)
}

// 单选模式或清空操作触发 el-select 的 change 事件
function handleChange(val: SelectedValue): void {
  if (props.multiple) return
  emitChange(val)
}

onMounted(loadDeptTree)
</script>

<style scoped lang="scss">
// 复用 element.scss 中的 el-tree-select 变量
// el-tree-select 默认宽度 100%（2.2.1 上 inline style 透传不稳定，用 scoped 强制）
.el-select,
:deep(.el-select) {
  width: 100%;
}
</style>

