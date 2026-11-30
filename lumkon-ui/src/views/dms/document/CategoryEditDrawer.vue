<template>
  <el-drawer
      v-model="drawerVisible"
      :title="editNode ? '修改分类' : '新增分类'"
      direction="ltr"
      size="26%"
      :before-close="handleClose"
      :close-on-click-modal="false"
  >
    <el-form
        ref="formRef"
        :model="form"
        :rules="formRules"
        label-width="auto"
    >
      <el-form-item label="分类名称" prop="name">
        <el-input v-model="form.name" placeholder="请输入分类名称" maxlength="64" show-word-limit />
      </el-form-item>
      <el-form-item label="上级分类" prop="prtId">
        <el-tree-select
            v-model="form.prtId"
            :data="parentOptions"
            :props="{ label: 'name', children: 'children' }"
            node-key="id"
            check-strictly
            :render-after-expand="false"
            placeholder="请选择上级分类"
            style="width: 100%"
        />
      </el-form-item>
      <el-form-item label="排序" prop="orderNum">
        <el-input-number v-model="form.orderNum" :min="1" :max="999" />
      </el-form-item>
    </el-form>
    <form-tip
        :tips="[
          '分类名称在同一上级下不允许重复；',
          '上级分类调整会同步迁移其下所有子分类与文档的归属；',
          '排序控制同级分类的展示顺序，数字越小越靠前。'
        ]"
    />
    <template #footer>
      <div class="drawer-footer">
        <el-button type="primary" @click="handleSubmit">保存</el-button>
        <el-button @click="handleClose">取消</el-button>
      </div>
    </template>
  </el-drawer>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import {
  createDocumentCategoryAPI,
  updateDocumentCategoryAPI,
  type DocumentCategorySaveParams,
  type DocumentCategoryTreeNode
} from '@/api/dms/documentCategory'
import { isOk } from '@/types/api'
import FormTip from '@/components/FormTip/index.vue'

interface CategoryForm {
  /**
   * 分类名称
   */
  name?: string;

  /**
   * 上级分类id，0为根
   */
  prtId: number;

  /**
   * 排序
   */
  orderNum?: number;
}

const props = defineProps<{
  /** 抽屉是否可见 */
  modelValue: boolean;
  /** 归属对象id */
  ownerId: number;
  /** 全部分类树，用于上级选择 */
  tree: DocumentCategoryTreeNode[];
  /** 编辑目标节点，空表示新增 */
  editNode: DocumentCategoryTreeNode | null;
  /** 新增时的默认父级id，0为根 */
  defaultPrtId?: number;
}>()

const emit = defineEmits<{
  'update:modelValue': [value: boolean];
  success: [];
}>()

const formRef = ref<FormInstance | null>(null)
const form = ref<CategoryForm>({ name: undefined, prtId: 0, orderNum: 99 })
const formRules: FormRules<CategoryForm> = {
  name: [{ required: true, trigger: 'blur', message: '请输入分类名称' }],
  prtId: [{ required: true, message: '请选择上级分类' }]
}

const drawerVisible = computed<boolean>({
  get: () => props.modelValue,
  set: (val: boolean) => emit('update:modelValue', val)
})

// 上级候选：根分类 + 裁剪掉自身子树的分类树，修改时禁止选自己或后代
const parentOptions = computed<DocumentCategoryTreeNode[]>(() => {
  const rootOption: DocumentCategoryTreeNode = { id: 0, name: '根分类' }
  const tree = props.editNode ? pruneTree(props.tree, props.editNode.id) : props.tree
  return [rootOption, ...tree]
})

watch(() => props.modelValue, (val: boolean) => {
  if (val) {
    if (props.editNode) {
      form.value = {
        name: props.editNode.name,
        prtId: props.editNode.prtId ?? 0,
        orderNum: props.editNode.orderNum ?? 99
      }
    } else {
      form.value = { name: undefined, prtId: props.defaultPrtId ?? 0, orderNum: 99 }
    }
    formRef.value?.clearValidate()
  }
})

/**
 * 从树中剔除指定节点及其子树
 * @param nodes 树节点
 * @param excludeId 剔除节点id
 * @returns 剔除后的树
 */
function pruneTree(nodes: DocumentCategoryTreeNode[], excludeId: number): DocumentCategoryTreeNode[] {
  const result: DocumentCategoryTreeNode[] = []
  for (const node of nodes) {
    if (node.id === excludeId) {
      continue
    }
    const children = node.children && node.children.length > 0 ? pruneTree(node.children, excludeId) : undefined
    result.push({ ...node, children })
  }
  return result
}

/**
 * 提交分类新增或修改
 */
function handleSubmit(): void {
  formRef.value?.validate(valid => {
    if (!valid) return
    const data: DocumentCategorySaveParams = {
      ownerId: props.ownerId,
      name: form.value.name,
      prtId: form.value.prtId,
      orderNum: form.value.orderNum
    }
    if (props.editNode) {
      data.id = props.editNode.id
      updateDocumentCategoryAPI(data).then(res => {
        if (!isOk(res)) return
        ElMessage.success('分类修改成功')
        emit('success')
        handleClose()
      })
      return
    }
    createDocumentCategoryAPI(data).then(res => {
      if (!isOk(res)) return
      ElMessage.success('分类新增成功')
      emit('success')
      handleClose()
    })
  })
}

/**
 * 关闭抽屉
 */
function handleClose(): void {
  form.value = { name: undefined, prtId: 0, orderNum: 99 }
  drawerVisible.value = false
}
</script>

<style scoped lang="scss">
.drawer-footer {
  display: flex;
  justify-content: flex-end;
  gap: $spacing-sm;
}
</style>
