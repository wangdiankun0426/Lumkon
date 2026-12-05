<template>
  <div class="kd-category-pane">
    <div class="kd-category-pane-title-row">
      <div class="kd-category-pane-title">文档分类</div>
      <el-button
          v-if="canCreate"
          type="primary"
          size="small"
          @click="startCategoryCreate(0)"
      >
        <el-icon><Plus /></el-icon>新增分类
      </el-button>
    </div>
    <div class="kd-category-tree-box">
      <div
          class="kd-category-virtual-item"
          :class="{ 'kd-category-virtual-item-active': currentCategoryId === null }"
          @click="handleSelectAll"
      >
        <el-icon class="kd-category-node-icon"><Grid /></el-icon>全部文档
      </div>
      <el-tree
          ref="categoryTreeRef"
          :data="categoryTree"
          node-key="id"
          highlight-current
          :expand-on-click-node="false"
          :default-expanded-keys="expandedCategoryKeys"
          :props="{ children: 'children', label: 'name' }"
          @node-click="handleCategoryNodeClick"
          @node-expand="handleCategoryNodeExpand"
          @node-collapse="handleCategoryNodeCollapse"
      >
        <template #default="{ data }">
          <div class="kd-category-node">
            <el-icon class="kd-category-node-icon kd-category-folder-icon"><FolderOpened /></el-icon>
            <div
                v-if="data.id === editingNodeId"
                class="kd-category-inline-edit"
                @click.stop
            >
              <el-input
                  ref="inlineInputRef"
                  v-model="editingName"
                  size="small"
                  maxlength="64"
                  placeholder="请输入分类名称"
                  @keyup.enter="submitCategoryRename"
                  @keyup.esc="cancelCategoryRename"
              />
              <el-button
                  link
                  type="primary"
                  @click="submitCategoryRename"
              >
                <el-icon><Check /></el-icon>
              </el-button>
              <el-button
                  link
                  @click="cancelCategoryRename"
              >
                <el-icon><Close /></el-icon>
              </el-button>
            </div>
            <div
                v-else-if="data.id === NEW_CATEGORY_NODE_ID"
                class="kd-category-inline-edit"
                @click.stop
            >
              <el-input
                  ref="inlineInputRef"
                  v-model="creatingName"
                  size="small"
                  maxlength="64"
                  :placeholder="creatingParentId === 0 ? '请输入分组名称' : '请输入子分类名称'"
                  @keyup.enter="submitCategoryCreate"
                  @keyup.esc="cancelCategoryCreate"
              />
              <el-button
                  link
                  type="primary"
                  @click="submitCategoryCreate"
              >
                <el-icon><Check /></el-icon>
              </el-button>
              <el-button
                  link
                  @click="cancelCategoryCreate"
              >
                <el-icon><Close /></el-icon>
              </el-button>
            </div>
            <span
                v-else
                class="kd-category-node-label"
            >{{ data.name }}</span>
            <el-dropdown
                v-if="hasCategoryOps && data.id !== NEW_CATEGORY_NODE_ID && data.id !== editingNodeId"
                trigger="hover"
                @command="(command: string) => handleCategoryCommand(command, data)"
            >
              <span
                  class="kd-category-node-more"
                  @click.stop
              >
                <el-icon><MoreFilled /></el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item
                      v-if="canCreate"
                      command="child"
                  >
                    <el-icon><FolderAdd /></el-icon>新增分类
                  </el-dropdown-item>
                  <el-dropdown-item
                      v-if="canUpdate"
                      command="edit"
                  >
                    <el-icon><Edit /></el-icon>重命名
                  </el-dropdown-item>
                  <el-dropdown-item
                      v-if="canDelete"
                      command="delete"
                  >
                    <el-icon><Delete /></el-icon>删除
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </template>
      </el-tree>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { InputInstance, TreeInstance } from 'element-plus'
import {
  queryDocumentCategoryTreeAPI, createDocumentCategoryAPI, updateDocumentCategoryAPI,
  deleteDocumentCategoryAPI, type DocumentCategoryTreeNode
} from '@/api/dms/documentCategory'
import { isOk } from '@/types/api'
import {
  Check, Close, Delete, Edit, FolderAdd, FolderOpened, Grid, MoreFilled, Plus
} from '@element-plus/icons-vue'

/**
 * 组件入参，归属对象由调用页面传入，操作权限由页面按场景换算
 */
interface Props {
  /**
   * 归属对象id
   */
  baseId?: number | null;

  /**
   * 是否可新增分类
   */
  canCreate?: boolean;

  /**
   * 是否可重命名分类
   */
  canUpdate?: boolean;

  /**
   * 是否可删除分类
   */
  canDelete?: boolean;
}

const props = withDefaults(defineProps<Props>(), {
  baseId: null,
  canCreate: false,
  canUpdate: false,
  canDelete: false,
})

const emit = defineEmits<{
  'select-all': [];
  'select-category': [category: DocumentCategoryTreeNode];
  change: [];
}>()

// 树中临时新增节点的固定标识
const NEW_CATEGORY_NODE_ID = -1

const categoryTree = ref<DocumentCategoryTreeNode[]>([])
const categoryTreeRef = ref<TreeInstance | null>(null)
const expandedCategoryKeys = ref<number[]>([])
const currentCategoryId = ref<number | null>(null)
const creatingParentId = ref<number | null>(null)
const creatingName = ref<string>('')
const editingNodeId = ref<number | null>(null)
const editingName = ref<string>('')
const inlineInputRef = ref<InputInstance | null>(null)
const inlineSubmitting = ref<boolean>(false)

const hasCategoryOps = computed<boolean>(() => props.canCreate || props.canUpdate || props.canDelete)

watch(() => props.baseId, () => {
  currentCategoryId.value = null
  expandedCategoryKeys.value = []
  categoryTree.value = []
  loadCategoryTree()
}, { immediate: true })

/**
 * 加载归属对象下的分类树
 * @returns 加载完成后的Promise
 */
function loadCategoryTree(): Promise<void> {
  const baseId = props.baseId
  if (baseId == null) {
    categoryTree.value = []
    return Promise.resolve()
  }
  return queryDocumentCategoryTreeAPI(baseId).then(res => {
    if (!isOk(res)) return
    categoryTree.value = res.data || []
    nextTick(() => {
      if (currentCategoryId.value != null) {
        categoryTreeRef.value?.setCurrentKey(currentCategoryId.value)
      }
    })
  })
}

/**
 * 选中全部文档
 */
function handleSelectAll(): void {
  currentCategoryId.value = null
  categoryTreeRef.value?.setCurrentKey(null)
  emit('select-all')
}

/**
 * 点击分类节点
 * @param data 分类节点
 */
function handleCategoryNodeClick(data: DocumentCategoryTreeNode): void {
  if (data.id === NEW_CATEGORY_NODE_ID) {
    return
  }
  currentCategoryId.value = data.id
  emit('select-category', data)
}

/**
 * 记录展开的分类节点，刷新树后保持展开状态
 * @param data 分类节点
 */
function handleCategoryNodeExpand(data: DocumentCategoryTreeNode): void {
  if (!expandedCategoryKeys.value.includes(data.id)) {
    expandedCategoryKeys.value = [...expandedCategoryKeys.value, data.id]
  }
}

/**
 * 移除已收起的分类节点
 * @param data 分类节点
 */
function handleCategoryNodeCollapse(data: DocumentCategoryTreeNode): void {
  expandedCategoryKeys.value = expandedCategoryKeys.value.filter(id => id !== data.id)
}

/**
 * 分类节点操作命令
 * @param command 命令标识
 * @param data 分类节点
 */
function handleCategoryCommand(command: string, data: DocumentCategoryTreeNode): void {
  if (command === 'child') {
    startCategoryCreate(data.id)
    return
  }
  if (command === 'edit') {
    startCategoryRename(data)
    return
  }
  if (command === 'delete') {
    ElMessageBox.confirm(`是否确定删除分类「${data.name ?? ''}」？存在子分类或文档时不允许删除`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }).then(() => {
      deleteDocumentCategoryAPI({ id: data.id }).then(res => {
        if (!isOk(res)) return
        ElMessage.success('分类删除成功')
        expandedCategoryKeys.value = expandedCategoryKeys.value.filter(id => id !== data.id)
        const deletingCurrent = currentCategoryId.value === data.id
        if (deletingCurrent) {
          currentCategoryId.value = null
        }
        loadCategoryTree().then(() => {
          if (deletingCurrent) {
            emit('select-all')
            return
          }
          emit('change')
        })
      })
    }).catch(() => {})
  }
}

/**
 * 在指定父级下插入新增分类输入节点
 * @param parentId 父分类id，根传0
 */
function startCategoryCreate(parentId: number): void {
  cancelCategoryRename()
  cancelCategoryCreate()
  creatingParentId.value = parentId
  creatingName.value = ''
  const newNode: DocumentCategoryTreeNode = { id: NEW_CATEGORY_NODE_ID, name: '', prtId: parentId }
  if (parentId === 0) {
    categoryTree.value = [newNode, ...categoryTree.value]
    focusInlineInput()
    return
  }
  categoryTree.value = insertCategoryNode(categoryTree.value, parentId, newNode)
  nextTick(() => {
    categoryTreeRef.value?.getNode(parentId)?.expand()
    focusInlineInput()
  })
}

/**
 * 在树中指定节点下插入新节点
 * @param nodes 分类树
 * @param parentId 父分类id
 * @param newNode 新节点
 * @returns 插入后的分类树
 */
function insertCategoryNode(nodes: DocumentCategoryTreeNode[], parentId: number, newNode: DocumentCategoryTreeNode): DocumentCategoryTreeNode[] {
  return nodes.map(node => {
    if (node.id === parentId) {
      return { ...node, children: [newNode, ...(node.children ?? [])] }
    }
    if (node.children && node.children.length > 0) {
      return { ...node, children: insertCategoryNode(node.children, parentId, newNode) }
    }
    return node
  })
}

/**
 * 聚焦当前内联输入框
 */
function focusInlineInput(): void {
  nextTick(() => inlineInputRef.value?.focus())
}

/**
 * 取消新增分类并移除临时节点
 */
function cancelCategoryCreate(): void {
  if (creatingParentId.value === null) {
    return
  }
  categoryTree.value = removeCategoryNewNode(categoryTree.value)
  creatingParentId.value = null
  creatingName.value = ''
}

/**
 * 递归移除树中的新增分类临时节点
 * @param nodes 分类树
 * @returns 移除后的分类树
 */
function removeCategoryNewNode(nodes: DocumentCategoryTreeNode[]): DocumentCategoryTreeNode[] {
  return nodes
      .filter(node => node.id !== NEW_CATEGORY_NODE_ID)
      .map(node => node.children ? { ...node, children: removeCategoryNewNode(node.children) } : node)
}

/**
 * 提交新增分类
 */
function submitCategoryCreate(): void {
  if (inlineSubmitting.value) {
    return
  }
  const name = creatingName.value.trim()
  const parentId = creatingParentId.value
  const baseId = props.baseId
  if (parentId === null || baseId == null) {
    return
  }
  if (!name) {
    ElMessage.warning('请输入分类名称')
    return
  }
  inlineSubmitting.value = true
  createDocumentCategoryAPI({ baseId, name, prtId: parentId }).then(res => {
    if (!isOk(res)) {
      return
    }
    cancelCategoryCreate()
    ElMessage.success('分类新增成功')
    loadCategoryTree().then(() => {
      if (parentId !== 0) {
        categoryTreeRef.value?.getNode(parentId)?.expand()
      }
    })
    emit('change')
  }).finally(() => {
    inlineSubmitting.value = false
  })
}

/**
 * 进入分类重命名状态
 * @param data 分类节点
 */
function startCategoryRename(data: DocumentCategoryTreeNode): void {
  cancelCategoryCreate()
  editingNodeId.value = data.id
  editingName.value = data.name ?? ''
  focusInlineInput()
}

/**
 * 提交分类重命名
 */
function submitCategoryRename(): void {
  if (inlineSubmitting.value) {
    return
  }
  const id = editingNodeId.value
  const name = editingName.value.trim()
  if (id === null) {
    return
  }
  if (!name) {
    ElMessage.warning('请输入分类名称')
    return
  }
  inlineSubmitting.value = true
  updateDocumentCategoryAPI({ id, name }).then(res => {
    if (!isOk(res)) {
      return
    }
    editingNodeId.value = null
    editingName.value = ''
    ElMessage.success('分类重命名成功')
    loadCategoryTree()
    emit('change')
  }).finally(() => {
    inlineSubmitting.value = false
  })
}

/**
 * 取消分类重命名
 */
function cancelCategoryRename(): void {
  editingNodeId.value = null
  editingName.value = ''
}

/**
 * 重新加载分类树，供页面在导入等操作后刷新
 * @returns 加载完成后的Promise
 */
function reload(): Promise<void> {
  return loadCategoryTree()
}

defineExpose({ reload })
</script>

<style scoped lang="scss">
.kd-category-pane {
  width: 240px;
  flex-shrink: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-lg;
  box-shadow: $shadow-card;
  padding: $spacing-md;
}

.kd-category-pane-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: $spacing-sm;
  padding: $spacing-xs $spacing-sm $spacing-sm;
}

.kd-category-pane-title {
  font-size: 13px;
  font-weight: 600;
  color: $color-text-secondary;
}

.kd-category-tree-box {
  flex: 1 1 auto;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
  overflow-y: auto;
}

.kd-category-virtual-item {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  padding: $spacing-sm;
  border-radius: $border-radius-md;
  cursor: pointer;
  font-size: 13px;
  color: $color-text-primary;
  transition: $transition-fast;
  border: 1px solid transparent;

  &:hover {
    background-color: $color-primary-soft;
  }

  &.kd-category-virtual-item-active {
    background-color: $color-primary-light;
    border-color: $color-primary;
    color: $color-primary;
  }
}

.kd-category-node {
  display: flex;
  align-items: center;
  gap: 4px;
  width: 100%;
  min-width: 0;
  padding-right: 4px;
  font-size: 13px;
}

.kd-category-node-icon {
  flex-shrink: 0;
  color: $color-primary;
}

.kd-category-folder-icon {
  font-size: 18px;
  color: $el-color-warning;
}

:deep(.el-tree-node__content) {
  height: auto;
  min-height: 26px;
}

.kd-category-node-label {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.kd-category-inline-edit {
  display: flex;
  flex: 1;
  align-items: center;
  gap: 2px;
  min-width: 0;

  :deep(.el-input) {
    flex: 1;
    min-width: 0;
  }

  :deep(.el-input__wrapper) {
    min-height: 22px;
    padding: 0 $spacing-xs;
  }

  :deep(.el-input__inner) {
    height: 20px;
    line-height: 20px;
    font-size: 13px;
  }

  :deep(.el-button) {
    width: 18px;
    height: 18px;
    margin-left: 0;
    padding: 0;
  }
}

.kd-category-node-more {
  display: none;
  align-items: center;
  justify-content: center;
  width: 20px;
  height: 20px;
  border-radius: $border-radius-sm;
  color: $color-text-secondary;
  cursor: pointer;
  flex-shrink: 0;

  &:focus,
  &:focus-visible {
    outline: none;
  }
}

:deep(.el-tree-node__content:hover) .kd-category-node-more {
  display: flex;
}

.kd-category-node-more:hover {
  background-color: $color-primary-light;
  color: $color-primary;
}
</style>