<template>
  <div class="app-container is-fill">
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
    </div>
    <el-table
        :data="list"
        highlight-current-row
        class="fill-body"
        height="100%"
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
          prop="revNum"
          label="版本"
          width="80"
          align="center"
      />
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
import { nextTick, ref, watch, onMounted } from 'vue';
import { useRoute } from 'vue-router';
import type { LocationQueryValue } from 'vue-router';
import type { InputInstance } from 'element-plus';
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
const statusOptions = [
  { label: '运行中', value: 1 },
  { label: '成功', value: 2 },
  { label: '失败', value: 3 },
  { label: '超时', value: 4 },
  { label: '已取消', value: 5 },
  { label: '已暂停', value: 6 },
  { label: '已驳回', value: 7 }
] as const;

const detailVisible = ref<boolean>(false);
const detailInstanceId = ref<string | number | undefined>(undefined);
const searchVisible = ref({ name: false, status: false });
const nameInputRef = ref<InputInstance | null>(null);
const lastSearched = ref<{ name: string | undefined | null; status: number | undefined | null }>({
  name: null,
  status: null
});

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
 * 按当前查询条件回到第一页查询
 */
function handleGetList(): void {
  query.value.pageNo = 1;
  loadList();
}

/**
 * 展开名称检索并聚焦
 */
function toggleNameSearch(): void {
  searchVisible.value.name = true;
  nextTick(() => nameInputRef.value?.focus());
}

/**
 * 提交名称检索：值未变化时跳过，避免回车与失焦重复请求
 */
function commitNameSearch(): void {
  if (query.value.name === lastSearched.value.name) return;
  lastSearched.value.name = query.value.name;
  handleGetList();
}

/**
 * 提交状态检索：值未变化时跳过，避免选择与失焦重复请求
 */
function commitStatusSearch(): void {
  if (query.value.status === lastSearched.value.status) return;
  lastSearched.value.status = query.value.status;
  handleGetList();
}

/**
 * 名称检索失焦：无值收起控件，有值保留展开
 */
function handleNameBlur(): void {
  if (!query.value.name) {
    searchVisible.value.name = false;
  }
  commitNameSearch();
}

/**
 * 状态检索失焦：无选中收起控件，有选中保留展开
 */
function handleStatusBlur(): void {
  if (!query.value.status) {
    searchVisible.value.status = false;
  }
  commitStatusSearch();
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
  padding: $spacing-sm $spacing-md;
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
