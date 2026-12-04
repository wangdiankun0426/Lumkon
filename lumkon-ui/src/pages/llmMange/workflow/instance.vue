<template>
  <div class="app-container">
    <div class="page-header">
      <div class="page-header-left">
        <el-button
            text
            @click="$router.push('/llm/workflow')"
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
    <el-table
        :data="list"
        highlight-current-row
        height="calc(100vh - 235px)"
        @row-click="handleOpenDetail"
    >
      <el-table-column
          prop="templateName"
          label="工作流"
          min-width="160"
          align="center"
          show-overflow-tooltip
      />
      <el-table-column
          prop="revNum"
          label="版本"
          width="80"
          align="center"
      />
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
                  @change="handleFilterChange"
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
          prop="durationMs"
          label="耗时"
          width="100"
          align="center"
      >
        <template #default="{ row }">{{ row.durationMs != null ? row.durationMs + 'ms' : '-' }}</template>
      </el-table-column>
      <el-table-column
          prop="createdByName"
          label="触发人"
          align="center"
          width="120"
      />
      <el-table-column
          prop="createdDt"
          label="触发时间"
          width="160"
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
import { ref, watch, onMounted, onBeforeUnmount } from 'vue';
import { useRoute } from 'vue-router';
import type { LocationQueryValue } from 'vue-router';
import { Search } from '@element-plus/icons-vue';
import { pageInstanceHistoryAPI, type WfInstanceQuery, type WfInstanceResult } from '@/api/workflow/instance';
import { queryWorkflowDetailAPI } from '@/api/workflow/template';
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
// 当前工作流模板名称，头部标题展示
const templateName = ref<string>('');
// 表头状态检索气泡开关
const searchFlag = ref({ status: false });
// 名称检索防抖
let searchTimer: ReturnType<typeof setTimeout> | undefined;

const detailVisible = ref<boolean>(false);
const detailInstanceId = ref<string | number | undefined>(undefined);

onMounted(() => {
  loadTemplateName();
  loadList();
});

// 路由模板变化时同步刷新标题与列表
watch(() => route.query.templateId, () => {
  loadTemplateName();
  query.value.pageNo = 1;
  loadList();
});

onBeforeUnmount(() => {
  if (searchTimer) {
    clearTimeout(searchTimer);
  }
});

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
 * 按路由模板 id 加载工作流名称
 */
function loadTemplateName(): void {
  const templateId = parseRouteId(route.query.templateId);
  if (!templateId) {
    templateName.value = '';
    return;
  }
  queryWorkflowDetailAPI({ id: templateId }).then(res => {
    if (!isOk(res) || !res.data) return;
    templateName.value = res.data.name || '';
  });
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
 * 表头检索条件变化，回到第一页重新查询
 */
function handleFilterChange(): void {
  query.value.pageNo = 1;
  loadList();
}

/**
 * 名称检索防抖，300ms 后回到第一页查询
 */
function handleNameInput(): void {
  if (searchTimer) {
    clearTimeout(searchTimer);
  }
  searchTimer = setTimeout(() => {
    query.value.pageNo = 1;
    loadList();
  }, 300);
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
