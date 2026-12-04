<template>
  <div class="kb-archive-config">
    <el-divider>知识库归档配置</el-divider>
    <el-form-item label="知识库">
      <el-select
          v-model="form.config.knowledgeId"
          placeholder="选择知识库"
          style="width:100%"
          clearable
          filterable
          @change="emit('update')">
        <el-option
            v-for="k in knowledgeList"
            :key="k.id"
            :label="k.name"
            :value="k.id"
        />
      </el-select>
    </el-form-item>
    <el-form-item
        v-if="hasKbSelected"
        label="归档分类"
    >
      <el-tree-select
          v-model="categoryId"
          :data="categoryTree"
          :props="{ label: 'name', children: 'children' }"
          node-key="id"
          check-strictly
          :render-after-expand="false"
          clearable
          placeholder="留空归档到知识库根级"
          style="width:100%"
          @change="emit('update')"
      />
    </el-form-item>
    <el-form-item label="文档ID">
      <var-field
          clearable
          v-model="form.config.fileCode"
          placeholder="点击选择变量"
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
import { ref, computed, onMounted, watch } from 'vue'
import { pageKnowledgeListAPI } from '@/api/kb/knowledge'
import { queryDocumentCategoryTreeAPI, type DocumentCategoryTreeNode } from '@/api/dms/documentCategory'
import { isOk } from '@/types/api'
import VarField from '../var/VarField.vue'
import { getNodeOutputs } from '../nodes/index'
import type { WfFormModel, WfNodeOutput } from '../nodes/index'

const props = defineProps<{ form: WfFormModel }>()
const emit = defineEmits<{ update: [] }>()

const knowledgeList = ref<Array<{ id: number; name: string }>>([])
const categoryTree = ref<DocumentCategoryTreeNode[]>([])
onMounted(async () => {
  // 字典接口失败时保持空候选，不阻断面板挂载
  try {
    const res = await pageKnowledgeListAPI({ page: false })
    if (isOk(res) && res.data.rows) {
      // 后端字典行必带 id/name，单点收敛为选项必需形状
      knowledgeList.value = res.data.rows as Array<{ id: number; name: string }>
      loadCategoryTree()
    }
  } catch (e) {
    knowledgeList.value = []
  }
})

const hasKbSelected = computed<boolean>(() => currentKbId() !== null)

// 归档目标分类，留空表示知识库根级
const categoryId = computed<number | undefined>({
  get: () => currentCategoryId(),
  set: (val: number | undefined) => {
    props.form.config.categoryId = val ?? null
  }
})

// 知识库变化后重拉分类并清理失效选择
watch(() => props.form.config.knowledgeId, () => {
  loadCategoryTree()
}, { immediate: true })

/**
 * 读取节点配置中的知识库id，兼容数值与字符串形状
 * @returns 数值id，无有效值返回null
 */
function currentKbId(): number | null {
  const raw = props.form.config.knowledgeId
  if (typeof raw === 'number') {
    return Number.isFinite(raw) ? raw : null
  }
  if (typeof raw === 'string' && raw !== '') {
    const parsed = Number(raw)
    return Number.isFinite(parsed) ? parsed : null
  }
  return null
}

/**
 * 读取节点配置中的归档分类id，非法值按未配置处理
 * @returns 分类id或undefined
 */
function currentCategoryId(): number | undefined {
  const raw = props.form.config.categoryId
  if (typeof raw === 'number') {
    return raw > 0 ? raw : undefined
  }
  if (typeof raw === 'string' && raw !== '') {
    const parsed = Number(raw)
    return Number.isFinite(parsed) && parsed > 0 ? parsed : undefined
  }
  return undefined
}

/**
 * 拉取所选知识库的分类树，失效的归档分类自动清空
 */
function loadCategoryTree(): void {
  const id = currentKbId()
  if (id === null) {
    categoryTree.value = []
    categoryId.value = undefined
    return
  }
  queryDocumentCategoryTreeAPI(id).then(res => {
    if (!isOk(res)) return
    categoryTree.value = res.data || []
    const current = currentCategoryId()
    if (current !== undefined && !hasId(categoryTree.value, current)) {
      categoryId.value = undefined
    }
  })
}

/**
 * 分类树中是否存在指定id
 * @param nodes 分类树节点
 * @param id 分类id
 * @returns 是否存在
 */
function hasId(nodes: DocumentCategoryTreeNode[], id: number): boolean {
  for (const node of nodes) {
    if (node.id === id) {
      return true
    }
    if (node.children && hasId(node.children, id)) {
      return true
    }
  }
  return false
}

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
