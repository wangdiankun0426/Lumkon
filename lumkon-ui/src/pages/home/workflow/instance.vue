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
      <div class="page-header-right">
        <el-input
            v-model="query.name"
            placeholder="搜索工作流名称"
            clearable
            :prefix-icon="Search"
            style="width: 220px"
            @input="handleNameInput"
        />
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
            min-width="180"
            align="center"
            show-overflow-tooltip
        />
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
            width="100"
            align="center"
        >
          <template #header>
            状态
            <el-popover
                :visible="searchFlag.status"
                placement="bottom"
                :width="200"
                trigger="click"
            >
              <template #reference>
                <el-button :type="searchFlag.status ? 'primary' : 'info'" link :icon="Search"
                    @click.stop="searchFlag.status = !searchFlag.status" />
              </template>
              <div>
                <el-select
                    v-model="query.status"
                    clearable
                    placeholder="全部状态"
                    @change="handleSearch"
                >
                  <el-option
                      label="运行中"
                      :value="1"
                  />
                  <el-option
                      label="成功"
                      :value="2"
                  />
                  <el-option
                      label="失败"
                      :value="3"
                  />
                  <el-option
                      label="超时"
                      :value="4"
                  />
                  <el-option
                      label="已取消"
                      :value="5"
                  />
                  <el-option
                      label="已暂停"
                      :value="6"
                  />
                  <el-option
                      label="已驳回"
                      :value="7"
                  />
                </el-select>
              </div>
            </el-popover>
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
import { ref, watch, onMounted, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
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
// 表头状态检索气泡开关
const searchFlag = ref({ status: false })

const detailVisible = ref<boolean>(false)
const detailInstanceId = ref<number | undefined>(undefined)
// 名称检索防抖
let searchTimer: ReturnType<typeof setTimeout> | undefined

onMounted(() => {
  loadTemplateName()
  loadList()
})

onBeforeUnmount(() => {
  if (searchTimer) {
    clearTimeout(searchTimer)
  }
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

function handleSearch(): void {
  query.value.pageNo = 1
  loadList()
}

/**
 * 名称检索防抖，300ms 后回到第一页查询
 */
function handleNameInput(): void {
  if (searchTimer) {
    clearTimeout(searchTimer)
  }
  searchTimer = setTimeout(() => {
    query.value.pageNo = 1
    loadList()
  }, 300)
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

.page-header-right {
  display: flex;
  align-items: center;
  gap: $spacing-md;
}

</style>
