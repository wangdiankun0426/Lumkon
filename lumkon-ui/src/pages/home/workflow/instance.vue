<template>
  <div class="app-container">
    <!-- 顶部头部 -->
    <div class="page-header">
      <div class="page-header-left">
        <el-button
            text
            @click="handleBack"
        >
          <el-icon><ArrowLeft /></el-icon>返回
        </el-button>
        <el-divider direction="vertical" />
        <div class="page-header-title-wrap">
          <div class="page-header-title">{{ templateName || '运行实例' }}</div>
          <div class="page-header-subtitle">查看工作流的运行记录与执行结果</div>
        </div>
      </div>
    </div>
    <!-- 实例列表 -->
    <el-table
        v-loading="loading"
        :data="list"
        highlight-current-row
        height="calc(100vh - 235px)"
        empty-text="暂无运行实例"
        @row-click="handleOpenDetail"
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
            label="版本"
            width="90"
            align="center"
        >
          <template #default="{ row }">{{ row.revNum ? 'v' + row.revNum : '-' }}</template>
        </el-table-column>
        <el-table-column
            prop="statusName"
            label="状态"
            width="160"
            align="center"
        >
          <template #header>
            <div class="header-filter">
              <span>状态</span>
              <el-select
                  v-if="searchVisible.status"
                  v-model="query.status"
                  class="header-select"
                  size="small"
                  clearable
                  placeholder="选择"
                  @change="commitStatusSearch"
                  @blur="handleStatusBlur"
              >
                <el-option
                    v-for="item in statusOptions"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                />
              </el-select>
              <el-button
                  v-else
                  link
                  :icon="Search"
                  title="状态检索"
                  @click.stop="searchVisible.status = true"
              />
            </div>
          </template>
        </el-table-column>
        <el-table-column
            label="耗时"
            width="110"
            align="center"
        >
          <template #default="{ row }">{{ row.durationMs != null ? row.durationMs + 'ms' : '-' }}</template>
        </el-table-column>
        <el-table-column
            prop="createdByName"
            label="触发人"
            width="140"
            align="center"
        />
        <el-table-column
            prop="createdDt"
            label="触发时间"
            width="180"
            align="center"
        />
      </el-table>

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

    <!-- 运行详情弹窗 -->
    <wf-instance-detail-dialog
        v-model="detailVisible"
        :instance-id="detailInstanceId"
    />
  </div>
</template>

<script setup lang="ts">
import { nextTick, ref, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import type { InputInstance } from 'element-plus'
import { ArrowLeft, Search } from '@element-plus/icons-vue'
import { pageInstanceHistoryAPI, type WfInstanceResult } from '@/api/workflow/instance'
import { queryWorkflowDetailAPI } from '@/api/workflow/template'
import { isOk } from '@/types/api'
import WfInstanceDetailDialog from '@/components/WfInstanceDetailDialog/index.vue'

const route = useRoute()
const router = useRouter()

// 从工作流运行页带过来的模板 id
const queryTemplateId = route.query.templateId ? Number(route.query.templateId) : undefined

/**
 * 运行实例分页查询条件
 */
interface WfHistoryQuery {
  /**
   * 页码
   */
  pageNo: number;

  /**
   * 每页条数
   */
  pageSize: number;

  /**
   * 模板 id
   */
  templateId?: number;

  /**
   * 工作流名称，模糊匹配模板名称
   */
  name?: string;

  /**
   * 运行状态
   */
  status?: number;
}

const query = ref<WfHistoryQuery>({
  pageNo: 1,
  pageSize: 30,
  templateId: queryTemplateId,
  name: undefined,
  status: undefined
})
const pageSizes = [30, 50, 100]
const list = ref<WfInstanceResult[]>([])
const total = ref<number>(0)
const loading = ref<boolean>(false)
// 当前工作流模板名称，头部标题展示
const templateName = ref<string>('')
// 状态选项
const statusOptions = [
  { label: '运行中', value: 1 },
  { label: '成功', value: 2 },
  { label: '失败', value: 3 },
  { label: '超时', value: 4 },
  { label: '已取消', value: 5 },
  { label: '已暂停', value: 6 },
  { label: '已驳回', value: 7 }
] as const

const detailVisible = ref<boolean>(false)
const detailInstanceId = ref<number | undefined>(undefined)
const searchVisible = ref({ name: false, status: false })
const nameInputRef = ref<InputInstance | null>(null)
const lastSearched = ref<{ name: string | undefined | null; status: number | undefined | null }>({
  name: null,
  status: null
})

onMounted(() => {
  loadTemplateName()
  loadList()
})

// 路由模板变化时同步刷新标题与列表
watch(() => route.query.templateId, () => {
  query.value.templateId = route.query.templateId ? Number(route.query.templateId) || undefined : undefined
  query.value.pageNo = 1
  loadTemplateName()
  loadList()
})

/**
 * 按路由模板 id 加载工作流名称
 */
function loadTemplateName(): void {
  const templateId = query.value.templateId
  if (!templateId) {
    templateName.value = ''
    return
  }
  queryWorkflowDetailAPI({ id: templateId }).then(res => {
    if (!isOk(res) || !res.data) return
    templateName.value = res.data.name || ''
  })
}

/**
 * 分页查询运行实例；清空筛选时不传空串，避免后端 Long 转换异常
 */
async function loadList(): Promise<void> {
  loading.value = true
  try {
    const res = await pageInstanceHistoryAPI({
      pageNo: query.value.pageNo,
      pageSize: query.value.pageSize,
      templateId: query.value.templateId || undefined,
      name: query.value.name || undefined,
      status: query.value.status || undefined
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
 * 按当前查询条件回到第一页查询
 */
function handleGetList(): void {
  query.value.pageNo = 1
  loadList()
}

/**
 * 展开工作流名称检索并聚焦
 */
function toggleNameSearch(): void {
  searchVisible.value.name = true
  nextTick(() => nameInputRef.value?.focus())
}

/**
 * 提交名称检索：值未变化时跳过，避免回车与失焦重复请求
 */
function commitNameSearch(): void {
  if (query.value.name === lastSearched.value.name) return
  lastSearched.value.name = query.value.name
  handleGetList()
}

/**
 * 提交状态检索：值未变化时跳过，避免选择与失焦重复请求
 */
function commitStatusSearch(): void {
  if (query.value.status === lastSearched.value.status) return
  lastSearched.value.status = query.value.status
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

/**
 * 状态检索失焦：无选中收起控件，有选中保留展开
 */
function handleStatusBlur(): void {
  if (!query.value.status) {
    searchVisible.value.status = false
  }
  commitStatusSearch()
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

function handleOpenDetail(row: WfInstanceResult): void {
  detailInstanceId.value = row.id
  detailVisible.value = true
}

function handleBack(): void {
  // 带上模板 id，返回运行页时仍停在这个工作流上
  router.push({
    path: '/home/workflow',
    query: query.value.templateId ? { id: query.value.templateId } : {}
  })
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
  align-items: center;
  gap: $spacing-md;
}

.page-header-title-wrap {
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

  .header-select {
    width: 100px;
  }
}
</style>
