<template>
  <div class="kd-library-panel">
    <!-- 左分类树 + 右文档列表 -->
    <div class="kd-body">
      <!-- 左侧文档分类树 -->
      <document-category-tree
          ref="categoryTreeRef"
          :base-id="baseId"
          :can-create="hasDmsPermi('dms:category:create')"
          :can-update="hasDmsPermi('dms:category:update')"
          :can-delete="hasDmsPermi('dms:category:delete')"
          @select-all="handleSelectAllDocuments"
          @select-category="handleSelectCategory"
          @change="handleCategoryListChange"
      />

      <!-- 右侧文档列表 -->
      <div class="kd-main">
        <div class="kd-main-body">
          <div class="kd-table-wrap">
            <!-- 文档上传入口 -->
            <div class="kd-library-toolbar">
              <div class="kd-library-toolbar-actions">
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
              <div
                  v-if="!previewPaneVisible"
                  class="kd-library-toolbar-actions"
              >
                <el-button
                    text
                    title="展开预览"
                    @click="previewPaneVisible = true"
                >
                  <el-icon><DArrowRight /></el-icon>
                </el-button>
              </div>
            </div>
            <!-- 文档表格与分页 -->
            <document-table
                ref="docTableRef"
                :base-id="baseId"
                :base-type="baseType"
                table-height="100%"
                :has-permi="hasDmsPermi"
                sortable
                show-follow
                @changed="handleCategoryChanged"
                @row-click="handleRowClick"
            />
          </div>
          <!-- 行预览区域，可收起 -->
          <div
              v-if="previewPaneVisible"
              class="kd-preview-pane"
          >
            <div class="kd-preview-pane-header">
              <span class="kd-preview-pane-title">{{ previewDocumentName || '文档预览' }}</span>
              <el-button
                  text
                  @click="previewPaneVisible = false"
              >
                <el-icon><Close /></el-icon>
              </el-button>
            </div>
            <div class="kd-preview-pane-body">
              <iframe
                  v-if="previewUrl"
                  :src="previewUrl"
                  class="document-preview-frame"
              />
              <div
                  v-else
                  class="kd-preview-empty"
              >
                <el-icon><Document /></el-icon>
                <span>点击文档行预览</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import DocumentCategoryTree from '@/components/DocumentCategoryTree/index.vue'
import DocumentTable from '@/components/DocumentTable/index.vue'
import type { DocumentResult } from '@/api/dms/document'
import type { DocumentCategoryTreeNode } from '@/api/dms/documentCategory'
import { useRouter } from 'vue-router'
import {
  DocumentAdd, FolderAdd, DArrowRight, Document, Close
} from '@element-plus/icons-vue'
import { hasDmsPermi } from '../dmsUtil'

/**
 * 组件入参，归属对象由页面按库类型传入
 */
interface Props {
  /**
   * 归属对象id
   */
  baseId: number | null;

  /**
   * 归属对象类型
   */
  baseType: number;
}

const props = defineProps<Props>()

const router = useRouter()

// 当前归属对象id
const baseId = computed<number | null>(() => props.baseId)

// 行点击右侧预览
const previewPaneVisible = ref<boolean>(true)
const previewUrl = ref<string>('')
const previewDocumentName = ref<string>('')

// 文档表格组件与分类树组件
const docTableRef = ref<InstanceType<typeof DocumentTable> | null>(null)
const categoryTreeRef = ref<InstanceType<typeof DocumentCategoryTree> | null>(null)

// 归属对象变化时重置分类树选中态
watch(() => [props.baseId, props.baseType], () => {
  previewUrl.value = ''
  previewDocumentName.value = ''
})

/**
 * 点击表格行时在右侧抽屉中预览文档
 * @param row 文档行数据
 */
function handleRowClick(row: DocumentResult): void {
  const { href } = router.resolve({ path: '/document/preview', query: { id: row.id, embed: '1' } })
  previewUrl.value = href
  previewDocumentName.value = row.name ?? '文档预览'
  previewPaneVisible.value = true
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
.kd-library-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: $spacing-sm;
  margin-bottom: $spacing-sm;
}

.kd-library-toolbar-actions {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
}

.kd-library-panel {
  display: flex;
  flex-direction: column;
  min-height: 0;
  height: 100%;
}

.kd-body {
  flex: 1 1 0;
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
  padding: $spacing-md;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-lg;
  box-shadow: $shadow-card;
}

.kd-main-body {
  flex: 1 1 0;
  display: flex;
  gap: $spacing-md;
  align-items: stretch;
  min-height: 0;
}

.kd-table-wrap {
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

// 行预览区域，可收起
.kd-preview-pane {
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
  width: 25%;
  min-width: 260px;
  padding-left: $spacing-md;
  border-left: 1px solid $border-color-light;
}

.kd-preview-pane-header {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: space-between;
  gap: $spacing-sm;
  padding-bottom: $spacing-sm;
}

.kd-preview-pane-title {
  min-width: 0;
  overflow: hidden;
  font-size: 14px;
  font-weight: 600;
  color: $color-text-primary;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.kd-preview-pane-body {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.kd-preview-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: $spacing-sm;
  height: 100%;
  font-size: 13px;
  color: $color-text-secondary;

  .el-icon {
    font-size: 32px;
  }
}

.document-preview-frame {
  width: 100%;
  height: 100%;
  border: none;
}
</style>
