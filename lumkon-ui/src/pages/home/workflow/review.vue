<template>
  <div class="app-container">
    <!-- 顶部头部 -->
    <div class="page-header">
      <div class="page-header-left">
        <div class="page-header-title">待审核</div>
        <div class="page-header-subtitle">审核工作流中需要人工确认的运行实例</div>
      </div>
    </div>
    <!--待审核实例列表-->
    <div>
      <el-table
          v-loading="loading"
          :data="list"
          highlight-current-row
          height="calc(100vh - 235px)"
          empty-text="暂无待审核实例"
          @row-click="handleRowOpen"
      >
        <el-table-column
            prop="templateName"
            label="工作流"
            min-width="260"
            align="center"
            show-overflow-tooltip
        >
          <template #header>
            <div class="header-filter">
              <span>工作流</span>
              <el-input
                  v-if="searchVisible.name"
                  ref="nameInputRef"
                  v-model="query.name"
                  class="header-search"
                  size="small"
                  clearable
                  placeholder="检索"
                  @clear="commitNameSearch"
                  @keyup.enter="commitNameSearch"
                  @blur="handleNameBlur"
                  @keyup.esc="searchVisible.name = false"
              />
              <el-button
                  v-else
                  link
                  :icon="Search"
                  title="工作流检索"
                  @click.stop="toggleNameSearch"
              />
            </div>
          </template>
        </el-table-column>
        <el-table-column
            prop="prompt"
            label="审核提示"
            align="center"
            show-overflow-tooltip
        />
        <el-table-column
            prop="revNum"
            label="版本"
            align="center"
            width="120px"
        />
        <el-table-column
            prop="createdByName"
            label="提交人"
            align="center"
            width="180px"
        />
        <el-table-column
            prop="createdDt"
            label="提交时间"
            align="center"
            width="220px"
        />
      </el-table>
    </div>
    <!--分页组件-->
    <div>
      <el-pagination
          :current-page="query.pageNo"
          :page-size="query.pageSize"
          :page-sizes="pageSizes"
          :background="true"
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
      />
    </div>

    <wf-instance-detail-dialog
        v-model="detailVisible"
        :instance-id="detailInstanceId"
        @reviewed="loadList"
    />
  </div>
</template>

<script setup lang="ts">
import { nextTick, ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import type { InputInstance } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { pageMyReviewListAPI, type WfInstanceReviewResult } from '@/api/workflow/instance'
import { isOk } from '@/types/api'
import WfInstanceDetailDialog from '@/components/WfInstanceDetailDialog/index.vue'

const route = useRoute()

const query = ref({
  pageNo: 1,
  pageSize: 30,
  name: undefined as string | undefined
})
const searchVisible = ref({ name: false })
const nameInputRef = ref<InputInstance | null>(null)
const lastSearchedName = ref<string | undefined | null>(null)
const pageSizes = [30, 50, 100]
const list = ref<WfInstanceReviewResult[]>([])
const total = ref<number>(0)
const loading = ref<boolean>(false)

const detailVisible = ref<boolean>(false)
const detailInstanceId = ref<number | undefined>(undefined)

onMounted(() => {
  loadList()
  // 消息中心点击跳转带实例 id，直接打开详情弹窗
  if (route.query.id) {
    detailInstanceId.value = Number(route.query.id)
    detailVisible.value = true
  }
})

/**
 * 分页查询待我审核实例
 */
async function loadList(): Promise<void> {
  loading.value = true
  try {
    const res = await pageMyReviewListAPI({
      pageNo: query.value.pageNo,
      pageSize: query.value.pageSize,
      name: query.value.name || undefined
    })
    if (isOk(res) && res.data) {
      list.value = res.data.rows || []
      total.value = res.data.total || 0
    }
  } finally {
    loading.value = false
  }
}

/**
 * 按当前条件回到第一页查询
 */
function handleGetList(): void {
  query.value.pageNo = 1
  loadList()
}

/**
 * 展开名称检索并聚焦
 */
function toggleNameSearch(): void {
  searchVisible.value.name = true
  nextTick(() => nameInputRef.value?.focus())
}

/**
 * 提交名称检索：值未变化时跳过，避免回车与失焦重复请求
 */
function commitNameSearch(): void {
  if (query.value.name === lastSearchedName.value) return
  lastSearchedName.value = query.value.name
  handleGetList()
}

/**
 * 名称检索失焦：无值收起控件，有值保留展开
 */
function handleNameBlur(): void {
  if (!query.value.name) {
    searchVisible.value.name = false
  }
  commitNameSearch()
}

function handleSizeChange(size: number): void {
  query.value.pageSize = size
  query.value.pageNo = 1
  loadList()
}

function handleCurrentChange(pageNo: number): void {
  query.value.pageNo = pageNo
  loadList()
}

// 行点击打开详情弹窗，审核操作在弹窗底部进行
function handleRowOpen(row: WfInstanceReviewResult): void {
  detailInstanceId.value = row.instanceId
  detailVisible.value = true
}
</script>

<style scoped lang="scss">
:deep(.el-table__row) {
  cursor: pointer;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: $spacing-md;
  padding: $spacing-md $spacing-xl;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md;
  box-shadow: $shadow-card;
}

.page-header-left {
  display: flex;
  flex-direction: column;
  gap: $spacing-xs;
}

.page-header-title {
  font-size: 20px;
  font-weight: 700;
  color: $color-text-primary;
}

.page-header-subtitle {
  font-size: 13px;
  color: $color-text-secondary;
}

.header-filter {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: $spacing-xs;

  .header-search {
    width: 200px;
  }
}
</style>
