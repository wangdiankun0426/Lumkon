<template>
  <div class="app-container wfi-container">
    <!-- 顶部：返回 -->
    <div class="wfi-header">
      <el-button class="wfi-back-btn" @click="handleBack">
        <el-icon><ArrowLeft /></el-icon>返回
      </el-button>
    </div>
    <!--查询条件-->
    <el-card class="query-filter">
      <el-form :model="query" label-width="auto">
        <el-row :gutter="16">
          <el-col :xs="24" :sm="12" :md="8">
            <el-form-item label="状态">
              <el-select v-model="query.status" clearable placeholder="全部状态">
                <el-option label="运行中" :value="1" />
                <el-option label="成功" :value="2" />
                <el-option label="失败" :value="3" />
                <el-option label="超时" :value="4" />
                <el-option label="已取消" :value="5" />
                <el-option label="已暂停" :value="6" />
                <el-option label="已驳回" :value="7" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </el-card>
    <!--操作按钮-->
    <div class="query-actions">
      <div class="query-actions-right">
        <el-button type="warning" @click="handleReset">
          <el-icon><Refresh /></el-icon>重置
        </el-button>
        <el-button type="info" @click="handleSearch">
          <el-icon><Search /></el-icon>查询
        </el-button>
      </div>
    </div>

    <!-- 实例列表 -->
    <div class="wfi-body">
      <el-table
          v-loading="loading"
          class="wfi-table"
          :data="list"
          border
          highlight-current-row
          height="100%"
          empty-text="暂无运行实例"
          @row-click="handleOpenDetail"
      >
        <el-table-column prop="templateName" label="工作流" min-width="180" align="center" show-overflow-tooltip />
        <el-table-column label="版本" width="90" align="center">
          <template #default="{ row }">{{ row.revNum ? 'v' + row.revNum : '-' }}</template>
        </el-table-column>
        <el-table-column prop="statusName" label="状态" width="100" align="center" />
        <el-table-column label="耗时" width="110" align="center">
          <template #default="{ row }">{{ row.durationMs != null ? row.durationMs + 'ms' : '-' }}</template>
        </el-table-column>
        <el-table-column prop="createdByName" label="触发人" width="140" align="center" />
        <el-table-column prop="createdDt" label="触发时间" width="180" align="center" />
      </el-table>

      <div class="wfi-footer">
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
    </div>

    <!-- 运行详情弹窗 -->
    <wf-instance-detail-dialog
        v-model="detailVisible"
        :instance-id="detailInstanceId"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Refresh, Search } from '@element-plus/icons-vue'
import { pageInstanceHistoryAPI, type WfInstanceResult } from '@/api/workflow/instance'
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
   * 运行状态
   */
  status?: number;
}

const query = ref<WfHistoryQuery>({
  pageNo: 1,
  pageSize: 30,
  templateId: queryTemplateId,
  status: undefined
})
const pageSizes = [30, 50, 100]
const list = ref<WfInstanceResult[]>([])
const total = ref<number>(0)
const loading = ref<boolean>(false)

const detailVisible = ref<boolean>(false)
const detailInstanceId = ref<number | undefined>(undefined)

onMounted(() => {
  loadList()
})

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
 * 重置查询条件
 */
function handleReset(): void {
  query.value.pageNo = 1
  query.value.status = undefined
  loadList()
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

.wfi-container {
  display: flex;
  flex-direction: column;
  gap: $spacing-sm;
  height: calc(100vh - 60px);
}

.wfi-header {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: $spacing-sm;
  padding: $spacing-sm $spacing-md;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md;
  box-shadow: $shadow-card;
}

.wfi-back-btn {
  flex-shrink: 0;
}

.query-filter {
  flex-shrink: 0;
}

.query-actions {
  flex-shrink: 0;
  display: flex;
  align-items: center;
}

.query-actions-right {
  margin-left: auto;
}

.wfi-body {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: $spacing-sm;
  padding: $spacing-md;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md;
  box-shadow: $shadow-card;
}

.wfi-table {
  flex: 1;
  min-height: 0;
}

.wfi-footer {
  flex-shrink: 0;
  display: flex;
  justify-content: flex-end;
}

</style>
