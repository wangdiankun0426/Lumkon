<template>
  <div class="app-container">
    <div class="instance-header">
      <div class="instance-header-left">
        <el-button text @click="$router.push('/llm/workflow')">
          <el-icon><ArrowLeft /></el-icon>返回
        </el-button>
      </div>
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
        <el-button type="info" @click="loadList">
          <el-icon><Search /></el-icon>查询
        </el-button>
      </div>
    </div>

    <el-table
        :data="list"
        border
        highlight-current-row
        height="calc(100vh - 315px)"
        @row-click="handleOpenDetail"
    >
      <el-table-column prop="templateName" label="工作流" min-width="160" align="center" show-overflow-tooltip />
      <el-table-column prop="revNum" label="版本" width="80" align="center" />
      <el-table-column prop="statusName" label="状态" width="100" align="center" />
      <el-table-column prop="durationMs" label="耗时" width="100" align="center">
        <template #default="{ row }">{{ row.durationMs != null ? row.durationMs + 'ms' : '-' }}</template>
      </el-table-column>
      <el-table-column prop="createdByName" label="触发人" align="center" width="120"/>
      <el-table-column prop="createdDt" label="触发时间" width="160" align="center" />
    </el-table>

    <el-pagination
        :current-page="query.pageNo"
        :page-size="query.pageSize"
        :page-sizes="pageSizes"
        :background="true"
        layout="total, sizes, prev, pager, next, jumper"
        :total="total"
        @size-change="(s: number) => { query.pageSize = s; loadList(); }"
        @current-change="(p: number) => { query.pageNo = p; loadList(); }"
    />

    <!--运行详情弹窗-->
    <instance-detail-dialog
        v-model="detailVisible"
        :instance-id="detailInstanceId"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue';
import { useRoute } from 'vue-router';
import type { LocationQueryValue } from 'vue-router';
import { Refresh, Search } from '@element-plus/icons-vue';
import { pageInstanceHistoryAPI, type WfInstanceQuery, type WfInstanceResult } from '@/api/workflow/instance';
import { isOk } from '@/types/api';
import InstanceDetailDialog from '@/components/WfInstanceDetailDialog/index.vue';

const route = useRoute();
const query = ref<WfInstanceQuery>({
  pageNo: 1,
  pageSize: 30,
  status: undefined,
  templateId: parseRouteId(route.query.templateId)
});
const pageSizes = [30, 50, 100];
const list = ref<WfInstanceResult[]>([]);
const total = ref<number>(0);

const detailVisible = ref<boolean>(false);
const detailInstanceId = ref<string | number | undefined>(undefined);

onMounted(() => { loadList(); });

/**
 * 解析路由查询参数中的数值id，非数值或空返回 undefined
 * @param raw 路由查询参数原始值
 * @returns 数值id
 */
function parseRouteId(raw: LocationQueryValue | LocationQueryValue[] | undefined): number | undefined {
  if (typeof raw !== 'string' || !raw) {
    return undefined;
  }
  const parsed = Number(raw);
  return Number.isFinite(parsed) ? parsed : undefined;
}

/**
 * 加载实例分页列表
 */
async function loadList(): Promise<void> {
  query.value.templateId = parseRouteId(route.query.templateId);
  const res = await pageInstanceHistoryAPI(query.value);
  if (!isOk(res)) return;
  list.value = res.data.rows || [];
  total.value = res.data.total;
}

/**
 * 重置查询条件
 */
function handleReset(): void {
  query.value.pageNo = 1;
  query.value.status = undefined;
  loadList();
}

/**
 * 打开实例详情弹窗
 * @param row 实例行
 */
function handleOpenDetail(row: WfInstanceResult): void {
  detailInstanceId.value = row.id;
  detailVisible.value = true;
}
</script>

<style scoped lang="scss">
:deep(.el-table__row) {
  cursor: pointer;
}

.instance-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: $spacing-md;
  padding: $spacing-md $spacing-lg;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md;
  box-shadow: $shadow-card;
}

.instance-header-left {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
}

.query-filter {
  margin-bottom: $spacing-sm;
}

.query-actions {
  display: flex;
  align-items: center;
  margin-bottom: $spacing-sm;
}

.query-actions-right {
  margin-left: auto;
}

</style>
