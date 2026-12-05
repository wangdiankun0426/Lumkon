<template>
  <div class="kd-related-body">
    <div class="kd-related-card">
      <el-table
          :data="recycleDocuments"
          size="small"
          height="100%"
      >
        <el-table-column
            label="名称"
            min-width="260"
            align="left"
        >
          <template #default="scope">
            <div class="document-name-cell">
              <DocumentIcon :ext="scope.row.ext" />
              <span
                  class="document-name-text"
                  :title="scope.row.name"
              >{{ scope.row.name }}</span>
              <el-tag
                  class="document-version-tag"
                  size="small"
                  type="info"
              >V{{ scope.row.versionNo }}</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column
            label="所属来源"
            width="100"
            align="center"
        >
          <template #default="scope">{{ followSourceLabel(scope.row.baseType) }}</template>
        </el-table-column>
        <el-table-column
            prop="ownerName"
            label="所有者"
            width="120"
            align="center"
        />
        <el-table-column
            prop="sizeStr"
            label="大小"
            width="100"
            align="center"
        />
        <el-table-column
            label="上传时间"
            width="160"
            align="center"
        >
          <template #default="scope">{{ formatDateTime(scope.row.uploadDt) }}</template>
        </el-table-column>
        <el-table-column
            label="删除时间"
            width="160"
            align="center"
        >
          <template #default="scope">{{ formatDateTime(scope.row.createdDt) }}</template>
        </el-table-column>
        <el-table-column
            label="操作"
            width="200"
            align="center"
        >
          <template #default="scope">
            <el-button
                type="primary"
                text
                @click.stop="handleRestore(scope.row)"
            >
              <el-icon><RefreshLeft /></el-icon>
              <span style="font-size: 12px; font-weight: 400">还原</span>
            </el-button>
            <el-button
                type="danger"
                text
                @click.stop="handlePurge(scope.row)"
            >
              <el-icon><Delete /></el-icon>
              <span style="font-size: 12px; font-weight: 400">彻底删除</span>
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
          class="kd-related-pagination"
          size="small"
          :current-page="recycleQuery.pageNo"
          :page-size="recycleQuery.pageSize"
          :page-sizes="[10, 20, 50]"
          :background="true"
          layout="total, sizes, prev, pager, next"
          :total="recycleTotal"
          @size-change="handlePageChangeSize"
          @current-change="handlePageChangeNo"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  pageDocumentRecycleListAPI, restoreDocumentAPI, purgeDocumentAPI,
  type DocumentRecycleQuery, type DocumentRecycleRow
} from '@/api/dms/document'
import { isOk } from '@/types/api'
import DocumentIcon from '@/components/DocumentIcon/index.vue'
import { Delete, RefreshLeft } from '@element-plus/icons-vue'
import { followSourceLabel, formatDateTime } from '../dmsUtil'

const recycleQuery = ref<DocumentRecycleQuery>({ pageNo: 1, pageSize: 10 })
const recycleTotal = ref<number>(0)
const recycleDocuments = ref<DocumentRecycleRow[]>([])

// 查询条件变化时加载回收站
watch(recycleQuery, () => {
  loadDocuments()
}, { immediate: true, deep: true })

/**
 * 分页加载当前用户的回收站文档列表
 */
function loadDocuments(): Promise<void> {
  return pageDocumentRecycleListAPI(recycleQuery.value).then(res => {
    if (!isOk(res)) return
    recycleDocuments.value = res.data.rows || []
    recycleTotal.value = res.data.total
  })
}

/**
 * 回收站分页页码变更
 * @param pageNo 页码
 */
function handlePageChangeNo(pageNo: number): void {
  recycleQuery.value.pageNo = pageNo
}

/**
 * 回收站分页数量变更
 * @param pageSize 每页数量
 */
function handlePageChangeSize(pageSize: number): void {
  recycleQuery.value.pageSize = pageSize
  recycleQuery.value.pageNo = 1
}

/**
 * 还原回收站文档
 * @param row 回收站文档行
 */
function handleRestore(row: DocumentRecycleRow): void {
  const id = row.id
  if (id == null) {
    return
  }
  ElMessageBox.confirm(`是否确定还原文档「${row.name ?? ''}」？`, '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    restoreDocumentAPI({ id }).then(res => {
      if (!isOk(res)) return
      ElMessage.success('文档还原成功')
      loadDocuments()
    })
  }).catch(() => {})
}

/**
 * 彻底删除回收站文档
 * @param row 回收站文档行
 */
function handlePurge(row: DocumentRecycleRow): void {
  const id = row.id
  if (id == null) {
    return
  }
  ElMessageBox.confirm(`彻底删除后不可恢复，是否确定删除文档「${row.name ?? ''}」？`, '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    purgeDocumentAPI({ id }).then(res => {
      if (!isOk(res)) return
      ElMessage.success('文档已彻底删除')
      loadDocuments()
    })
  }).catch(() => {})
}
</script>

<style scoped lang="scss">
.kd-related-body {
  display: flex;
  height: 100%;
  min-height: 0;
}

.kd-related-card {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
  padding: $spacing-md;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-lg;
  box-shadow: $shadow-card;
}

.kd-related-card > :deep(.el-table) {
  flex: 1 1 0;
  min-height: 0;
}

.kd-related-pagination {
  flex: none;
  justify-content: flex-end;
  margin-top: $spacing-sm;
}

.document-name-cell {
  display: flex;
  align-items: center;
  min-width: 0;
}

.document-name-text {
  min-width: 0;
  overflow: hidden;
  color: $color-text-primary;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.document-version-tag {
  flex-shrink: 0;
  margin-left: $spacing-xs;
}
</style>