<template>
  <div class="app-container is-fill">
    <div class="kd-header">
      <div class="kd-header-left">
        <el-button
            text
            @click="handleBack"
        >
          <el-icon><ArrowLeft /></el-icon>返回
        </el-button>
        <el-divider direction="vertical" />
        <div class="kd-header-title-wrap">
          <div class="kd-header-title">
            {{ headerTitle }}
          </div>
          <div class="kd-header-subtitle">{{ headerSubtitle }}</div>
        </div>
      </div>
      <div class="kd-header-right">
        <el-input
            v-model="searchName"
            placeholder="搜索文档名称"
            clearable
            :prefix-icon="Search"
            style="width: 220px"
            @input="handleSearchDocument"
        />
        <el-button
            v-if="hasDmsPermi('dms:upload:create')"
            type="primary"
            @click="docTableRef?.openUpload()"
        >
          <el-icon style="margin-right: 4px"><DocumentAdd /></el-icon>上传文档
        </el-button>
        <el-button
            v-if="hasDmsPermi('dms:upload:importZip')"
            type="primary"
            plain
            @click="docTableRef?.openZipImport()"
        >
          <el-icon style="margin-right: 4px"><FolderAdd /></el-icon>压缩包导入
        </el-button>
      </div>
    </div>
    <!-- 主体：左分类树 + 右文档列表 -->
    <div class="kd-body fill-body">
      <!-- 左侧文档分类树 -->
      <document-category-tree
          ref="categoryTreeRef"
          :base-id="numericPrtId"
          :can-create="hasDmsPermi('dms:category:create')"
          :can-update="hasDmsPermi('dms:category:update')"
          :can-delete="hasDmsPermi('dms:category:delete')"
          @select-all="handleSelectAllDocuments"
          @select-category="handleSelectCategory"
          @change="handleCategoryListChange"
      />
      <!-- 右侧文档表格与分页 -->
      <div class="kd-main">
        <document-table
            ref="docTableRef"
            :base-id="numericPrtId"
            table-height="100%"
            :has-permi="hasDmsPermi"
            :show-graph-action="isGraph"
            :show-name-search="false"
            @changed="handleCategoryChanged"
        />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { checkPermi } from '@/utils/permissionUtil'
import DocumentCategoryTree from '@/components/DocumentCategoryTree/index.vue'
import DocumentTable from '@/components/DocumentTable/index.vue'
import type { DocumentCategoryTreeNode } from '@/api/dms/documentCategory'
import { queryKnowledgeDetailAPI } from '@/api/kb/knowledge'
import { queryGraphDetailAPI } from '@/api/kg/graph'
import { isOk } from '@/types/api'
import { Search, ArrowLeft, DocumentAdd, FolderAdd } from '@element-plus/icons-vue'

/**
 * 解析路由查询参数中的数值id，非法值返回 null
 * @param raw 路由查询参数原始值
 * @returns 数值id
 */
function parseRouteId(raw: string | number | null | undefined): number | null {
  if (raw === null || raw === undefined || raw === '') {
    return null
  }
  const parsed = Number(raw)
  return Number.isFinite(parsed) ? parsed : null
}

const route = useRoute()
const router = useRouter()

// 上传组件透传展示用，归属对象由路由参数传入
const prtId = computed<string | undefined>(() => {
  const raw = route.query.prtId
  const text = Array.isArray(raw) ? raw[0] : raw
  return text ?? undefined
})
// 接口消费用数值 prtId
const numericPrtId = computed<number | null>(() => parseRouteId(prtId.value))
// prtId 末两位区分知识库 14 / 图谱 16
const isGraph = computed<boolean>(() => String(prtId.value ?? '').endsWith('16'))

// 头部标题图标与文本
const parentName = ref<string>('')
const headerTitle = computed<string>(() => {
  return parentName.value || (isGraph.value ? '知识图谱文档' : '知识库文档')
})
const headerSubtitle = computed<string>(() => {
  return isGraph.value ? '浏览与管理知识图谱文档' : '浏览与管理知识库文档'
})

// 顶部名称搜索关键字
const searchName = ref<string>('')

// 文档表格组件与分类树组件
const docTableRef = ref<InstanceType<typeof DocumentTable> | null>(null)
const categoryTreeRef = ref<InstanceType<typeof DocumentCategoryTree> | null>(null)

/**
 * 知识库 / 图谱文档权限判断
 * @param perm 文档管理权限串
 * @returns 是否具备该操作权限
 */
function hasDmsPermi(perm: string): boolean {
  return checkPermi(perm)
}

// 归属参数变化时重载标题，列表由表格组件自刷新
watch(() => numericPrtId.value, () => {
  searchName.value = ''
  loadParentDetail()
}, { immediate: true })

/**
 * 加载所属知识库 / 知识图谱详情，用于头部标题展示
 */
function loadParentDetail(): void {
  const id = numericPrtId.value
  if (id === null) {
    parentName.value = ''
    return
  }
  if (isGraph.value) {
    queryGraphDetailAPI({ id }).then(res => {
      if (isOk(res) && res.data) {
        parentName.value = res.data.name || ''
      }
    })
  } else {
    queryKnowledgeDetailAPI({ id }).then(res => {
      if (isOk(res) && res.data) {
        parentName.value = res.data.name || ''
      }
    })
  }
}

/**
 * 返回上一层
 */
function handleBack(): void {
  router.back();
}

/**
 * 顶部名称搜索
 */
function handleSearchDocument(): void {
  docTableRef.value?.searchByName(searchName.value)
}

/**
 * 选中全部文档，清除分类过滤
 */
function handleSelectAllDocuments(): void {
  docTableRef.value?.setCategoryFilter()
}

/**
 * 点击分类节点，按分类码前缀穿透查询子树文档
 * @param data 分类节点
 */
function handleSelectCategory(data: DocumentCategoryTreeNode): void {
  docTableRef.value?.setCategoryFilter({ id: data.id, name: data.name, code: data.code })
}

/**
 * 分类树增删改后刷新文档列表
 */
function handleCategoryListChange(): void {
  docTableRef.value?.reload()
}

/**
 * 文档上传或导入成功后刷新分类树，列表已由表格组件刷新
 */
function handleCategoryChanged(): void {
  categoryTreeRef.value?.reload()
}
</script>

<style scoped lang="scss">
.kd-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: $spacing-md;
  padding: $spacing-sm $spacing-md;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md;
  box-shadow: $shadow-card;
}

.kd-header-left {
  display: flex;
  align-items: center;
  gap: $spacing-md;
}

.kd-header-title-wrap {
  display: flex;
  flex-direction: column;
  gap: $spacing-xs;
}

.kd-header-title {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  font-size: 20px;
  font-weight: 700;
  color: $color-text-primary;
}

.kd-header-subtitle {
  font-size: 13px;
  color: $color-text-secondary;
}

.kd-header-right {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
}

.kd-body {
  display: flex;
  gap: $spacing-lg;
  align-items: stretch;
  min-height: 0;
}

.kd-main {
  flex: 1;
  min-width: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;

  > :deep(.document-table) {
    flex: 1 1 0;
    min-height: 0;
  }
}
</style>
