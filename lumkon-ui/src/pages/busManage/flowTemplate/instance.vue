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
          <div class="page-header-subtitle">查看当前流程模板的运行实例与审批进度</div>
        </div>
      </div>
    </div>
    <!--流程实例列表-->
    <el-table
        height="calc(100vh - 235px)"
        :data="tableList"
        highlight-current-row
        @sort-change="handleSortChange"
        :header-cell-style="handleHeaderCellClass"
    >
      <el-table-column
          prop="name"
          label="流程标题"
          min-width="260"
          align="center"
      >
        <template #header>
          <div class="header-filter">
            <span>流程标题</span>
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
                title="流程标题检索"
                @click.stop="toggleNameSearch"
            />
          </div>
        </template>
      </el-table-column>
      <el-table-column
          prop="instanceNo"
          label="流程编号"
          width="160"
          align="center"
      />
      <el-table-column
          prop="levelName"
          label="紧急程度"
          width="120"
          align="center"
      />
      <el-table-column
          prop="revNum"
          label="版本"
          width="110"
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
          prop="createdByName"
          label="申请人"
          width="100"
          align="center"
      />
      <el-table-column
          prop="deptName"
          label="申请部门"
          width="120"
          align="center"
      />
      <el-table-column
          prop="createdDt"
          label="申请时间"
          width="160"
          align="center"
      />
      <el-table-column
          label="操作"
          width="340"
          align="center"
          fixed="right"
      >
        <template #default="{ row }">
          <el-button
              v-hasPermi="['flow:instance:detail']"
              text
              @click="handleOpenDetail(row)"
          >
            <el-icon><View /></el-icon>
            <span style="font-size: 12px; font-weight: 500">
               详情
            </span>
          </el-button>
          <el-button
              v-hasPermi="['task:instance:query']"
              type="warning"
              text
              @click="handleOpenTaskList(row)"
          >
            <el-icon><Tickets /></el-icon>
            <span style="font-size: 12px; font-weight: 500">
               任务
            </span>
          </el-button>
          <el-button
              v-hasPermi="['flow:instance:adminApproval']"
              type="success"
              text
              v-if="isAdmin && row.status === 2"
              v-debounce="() => handleAdminApproval(row, 3)"
          >
            <el-icon><Select /></el-icon>
            <span style="font-size: 12px; font-weight: 500">
               通过
            </span>
          </el-button>
          <el-button
              v-hasPermi="['flow:instance:adminApproval']"
              type="danger"
              text
              v-if="isAdmin && row.status === 2"
              v-debounce="() => handleAdminApproval(row, 4)"
          >
            <el-icon><CircleClose /></el-icon>
            <span style="font-size: 12px; font-weight: 500">
               驳回
            </span>
          </el-button>
          <el-button
              v-hasPermi="['flow:instance:replaceAssignee']"
              type="primary"
              text
              v-if="isAdmin && row.status === 2"
              v-debounce="() => handleOpenReplace(row)"
          >
            <el-icon><Switch /></el-icon>
            <span style="font-size: 12px; font-weight: 500">
               换人
            </span>
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <!--分页-->
    <el-pagination
        :current-page="query.pageNo"
        :page-size="query.pageSize"
        :page-sizes="pageSizes"
        :background="true"
        layout="total, sizes, prev, pager, next, jumper"
        :total="total"
        @size-change="(s: number) => { query.pageSize = s; handleGetList(); }"
        @current-change="(p: number) => { query.pageNo = p; handleGetList(); }"
    />
    <!--流程实例详情抽屉-->
    <flow-detail-drawer
        :visible="detailVisible"
        :name="instanceName"
        :description="instanceDescription"
        :created-by-name="instanceApplicant"
        :dept-name="instanceDeptName"
        :level="instanceLevel"
        :rev-num="instanceRevNum"
        :instance-no="instanceNo"
        :formJson="formJson"
        :bpmJson="bpmJson"
        :nodes="nodes"
        :type="2"
        @close="handleCloseDetail"
    />
    <!--流程任务抽屉-->
    <el-drawer
        v-model="taskListVisible"
        :title="taskListTitle"
        direction="ltr"
        size="40%"
        :close-on-click-modal="false"
    >
      <el-table
          :data="taskList"
          highlight-current-row
          height="calc(100vh - 160px)"
      >
        <el-table-column
            prop="id"
            label="编号"
            width="80"
            align="center"
        />
        <el-table-column
            prop="taskTypeName"
            label="任务类型"
            width="140"
            align="center"
        />
        <el-table-column
            prop="statusName"
            label="任务状态"
            width="100"
            align="center"
        />
        <el-table-column
            prop="taskTime"
            label="下次执行时间"
            width="180"
            align="center"
        />
        <el-table-column
            prop="intervalHours"
            label="重复间隔(小时)"
            width="120"
            align="center"
        />
        <el-table-column
            prop="remark"
            label="备注"
            width="120"
            align="center"
        >
          <template #default="scope">
            <el-tooltip
                :content="scope.row.remark"
                placement="bottom"
                effect="dark"
            >
              <span>{{ scope.row.remark }}</span>
            </el-tooltip>
          </template>
        </el-table-column>
        <el-table-column
            prop="createdDt"
            label="创建时间"
            width="180"
            align="center"
        />
        <el-table-column
            fixed="right"
            label="操作"
            width="80"
            align="center"
        >
          <template #default="scope">
            <el-button
                text
                @click="handleOpenTaskDetail(scope.row)"
            >
              <el-icon><View /></el-icon>
              <span style="font-size: 12px; font-weight: 500">
               详情
            </span>
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
          :current-page="taskQuery.pageNo"
          :page-size="taskQuery.pageSize"
          :page-sizes="taskPageSizes"
          :background="true"
          layout="total, sizes, prev, pager, next, jumper"
          :total="taskTotal"
          @size-change="(s: number) => { taskQuery.pageSize = s; handleGetTaskList(); }"
          @current-change="(p: number) => { taskQuery.pageNo = p; handleGetTaskList(); }"
      />
    </el-drawer>
    <!--任务实例详情弹窗-->
    <task-instance-detail
        v-model="taskDetailVisible"
        :task-id="taskDetailId"
    />
    <!--替换审批人弹窗-->
    <el-dialog
        v-model="replaceVisible"
        title="替换审批人"
        width="560px"
        :close-on-click-modal="false"
    >
      <el-radio-group
          v-model="replaceMode"
          style="margin-bottom: 16px;"
      >
        <el-radio value="oneToOne">一对一替换</el-radio>
        <el-radio value="batch">批量替换</el-radio>
      </el-radio-group>
      <div
          v-loading="replaceLoading"
          style="min-height: 120px;"
      >
        <el-table
            v-if="replaceMode === 'oneToOne'"
            :data="replaceList"
            max-height="320"
        >
          <el-table-column
              prop="assigneeName"
              label="原审批人"
              width="110"
              align="center"
          />
          <el-table-column
              prop="statusName"
              label="状态"
              width="90"
              align="center"
          />
          <el-table-column
              label="替换为"
              align="center"
          >
            <template #default="{ row }">
              <select-user
                  v-model="row.targetUserId"
                  placeholder="不替换"
                  style="width: 100%"
              />
            </template>
          </el-table-column>
        </el-table>
        <el-form
            v-else
            label-width="80px"
        >
          <el-form-item label="新审批人">
            <select-user
                v-model="batchTargetIds"
                multiple
                clearable
                style="width: 100%"
            />
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button @click="replaceVisible = false">取消</el-button>
        <el-button
            type="primary"
            :loading="replacing"
            @click="confirmReplace"
        >确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { nextTick, ref, watch } from 'vue';
import {useRoute, useRouter} from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import type { CellStyle, InputInstance } from 'element-plus';
import {
  pageInstanceListAPI, showInstanceDetailAPI, adminApprovalFlowInstanceAPI, queryInstanceAssigneeListAPI, replaceFlowInstanceAssigneeAPI,
  type FlowInstanceResult,
  type FlowInstanceNodeResult,
  type FlowInstanceAssigneeResult,
  type FlowAssigneeReplaceParams,
  type FlowReplaceAssigneeParams
} from '@/api/flow/instance';
import { pageTaskInstanceListAPI, type TaskInstanceResult } from '@/api/task/instance';
import { queryTemplateDetailAPI } from '@/api/flow/template';
import TaskInstanceDetail from '@/components/TaskInstanceDetail/index.vue';
import {ArrowLeft, CircleClose, Search, Select, Switch} from '@element-plus/icons-vue';
import { isOk } from '@/types/api';
import FlowDetailDrawer from '@/components/FlowDetailDrawer/index.vue';
import SelectUser from '@/components/SelectUser/index.vue';
import {isOrgAdmin, isSysAdmin} from '@/utils/permissionUtil';
import type { FormSchema } from '@/views/formDesigner/formSchema';
import { parseAs } from '@/utils/json';

/**
 * 流程实例列表分页查询条件，sorts 值清空时删除键位
 */
interface FlowInstancePageQuery {
  /**
   * 页码
   */
  pageNo: number;

  /**
   * 每页条数
   */
  pageSize: number;

  /**
   * 实例名称
   */
  name?: string;

  /**
   * 实例状态
   */
  status?: number;

  /**
   * 模板 id，自流程模板卡片进入时过滤
   */
  templateId?: number;

  /**
   * 列排序映射
   */
  sorts: Record<string, string>;
}


/**
 * 替换审批人行，追加新审批人选择
 */
interface ReplaceAssigneeItem extends FlowInstanceAssigneeResult {
  /**
   * 新审批人用户id
   */
  targetUserId?: number;
}

// 空表单Schema占位，与关闭态一致
const EMPTY_FORM_SCHEMA: FormSchema = { formConfig: {}, widgetList: [] };

const route = useRoute();
const isAdmin = isSysAdmin() || isOrgAdmin();
const query = ref<FlowInstancePageQuery>({
  pageNo: 1,
  pageSize: 30,
  name: undefined,
  status: undefined,
  // 从流程模板卡片「记录」进入时按对应模板过滤
  templateId: route.query.templateId ? Number(route.query.templateId) || undefined : undefined,
  sorts: {}
});
const total = ref<number>(0);
const pageSizes = [30, 50, 100];
const tableList = ref<FlowInstanceResult[]>([]);
// 当前流程模板名称，头部标题展示
const templateName = ref<string>('');
const statusOptions = [
  { label: '待处理', value: 1 },
  { label: '审批中', value: 2 },
  { label: '审批通过', value: 3 },
  { label: '审批驳回', value: 4 },
  { label: '自动通过', value: 5 },
];
const searchVisible = ref({ name: false, status: false });
const nameInputRef = ref<InputInstance | null>(null);
const lastSearched = ref<{ name: string | undefined | null; status: number | undefined | null }>({
  name: null,
  status: null
});

loadTemplateName();
handleGetList();

// 路由模板变化时同步刷新标题与列表
watch(() => route.query.templateId, () => {
  loadTemplateName();
  query.value.pageNo = 1;
  handleGetList();
});

/**
 * 按路由模板 id 加载流程模板名称
 */
function loadTemplateName(): void {
  const templateId = route.query.templateId ? Number(route.query.templateId) || undefined : undefined;
  if (!templateId) {
    templateName.value = '';
    return;
  }
  queryTemplateDetailAPI({ id: templateId }).then(res => {
    if (!isOk(res) || !res.data) return;
    templateName.value = res.data.name || '';
  });
}

/**
 * 展开流程标题检索并聚焦
 */
function toggleNameSearch(): void {
  searchVisible.value.name = true;
  nextTick(() => nameInputRef.value?.focus());
}

/**
 * 表头检索回到第一页查询，分页回调保持原页码加载
 */
function handleSearch(): void {
  query.value.pageNo = 1;
  handleGetList();
}

/**
 * 提交流程标题检索：值未变化时跳过，避免回车与失焦重复请求
 */
function commitNameSearch(): void {
  if (query.value.name === lastSearched.value.name) return;
  lastSearched.value.name = query.value.name;
  handleSearch();
}

/**
 * 提交状态检索：值未变化时跳过，避免选择与失焦重复请求
 */
function commitStatusSearch(): void {
  if (query.value.status === lastSearched.value.status) return;
  lastSearched.value.status = query.value.status;
  handleSearch();
}

/**
 * 流程标题检索失焦：无值收起控件，有值保留展开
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
 * 查询流程实例列表
 */
async function handleGetList(): Promise<void> {
  query.value.templateId = route.query.templateId ? Number(route.query.templateId) || undefined : undefined;
  const res = await pageInstanceListAPI(query.value);
  if (isOk(res) && res.data) {
    tableList.value = res.data.rows || [];
    total.value = res.data.total;
  }
}

// 表头样式回调，借用其调用时机还原排序箭头，返回空样式无视觉影响
const handleHeaderCellClass: CellStyle<FlowInstanceResult> = (data) => {
  if (data.column.property) {
    const order = query.value.sorts[data.column.property];
    if (order === 'asc') {
      data.column.order = 'ascending';
    } else if (order === 'desc') {
      data.column.order = 'descending';
    } else {
      data.column.order = null;
    }
  }
  return {};
};

/**
 * 处理排序
 */
function handleSortChange({ prop, order }: { prop: string | null; order: 'ascending' | 'descending' | null }): void {
  if (!prop) {
    return;
  }
  if (order === 'ascending') {
    query.value.sorts[prop] = 'asc';
  } else if (order === 'descending') {
    query.value.sorts[prop] = 'desc';
  } else {
    // axios 会跳过 null 值，删除键位与原置 null 等效
    delete query.value.sorts[prop];
  }
  handleGetList();
}

const detailVisible = ref<boolean>(false);
const formJson = ref<FormSchema>(EMPTY_FORM_SCHEMA);
const bpmJson = ref<Record<string, unknown>>({});
const nodes = ref<FlowInstanceNodeResult[]>([]);
const instanceName = ref<string>('');
const instanceDescription = ref<string>('');
const instanceApplicant = ref<string>('');
const instanceDeptName = ref<string>('');
const instanceLevel = ref<number>(1);
const instanceRevNum = ref<string>('');
const instanceNo = ref<string>('');

/**
 * 打开流程实例详情
 * @param row 行数据
 */
function handleOpenDetail(row: FlowInstanceResult): void {
  showInstanceDetailAPI({ id: row.id }).then(res => {
    if (!isOk(res) || !res.data.formJson || !res.data.bpmJson) {
      return;
    }
    formJson.value = parseAs<FormSchema>(res.data.formJson);
    bpmJson.value = parseAs<Record<string, unknown>>(res.data.bpmJson);
    nodes.value = res.data.nodes || [];
    instanceName.value = res.data.name || '';
    instanceDescription.value = res.data.description || '';
    instanceApplicant.value = res.data.createdByName || '';
    instanceDeptName.value = res.data.deptName || '';
    instanceLevel.value = res.data.level ?? 1;
    instanceRevNum.value = res.data.revNum || '';
    instanceNo.value = res.data.instanceNo || '';
    const values = res.data.values || [];
    if (values.length === 0) {
      detailVisible.value = true;
      return;
    }
    // 给模板中的字段赋值
    const codes = values.map(value => value.code);
    formJson.value.widgetList.forEach(widget => {
      const index = codes.indexOf(widget.config.code);
      if (index === -1) {
        return;
      }
      const matched = values[index];
      if (!matched) {
        return;
      }
      widget.config.value = matched.value;
      widget.config.showValue = matched.showValue;
    });
    detailVisible.value = true;
  });
}

/**
 * 关闭流程实例详情
 */
function handleCloseDetail(): void {
  formJson.value = EMPTY_FORM_SCHEMA;
  bpmJson.value = {};
  nodes.value = [];
  detailVisible.value = false;
}

const taskListVisible = ref<boolean>(false);
const taskListTitle = ref<string>('');
const taskList = ref<TaskInstanceResult[]>([]);
// 裸 undefined 会被推断为 undefined 类型，断言让 objId 后续可赋数值过滤条件
const taskQuery = ref({ pageNo: 1, pageSize: 10, objId: undefined as number | undefined });
const taskTotal = ref<number>(0);
const taskPageSizes = [10, 30, 50];
const taskDetailVisible = ref<boolean>(false);
const taskDetailId = ref<number | undefined>(undefined);

/**
 * 查询流程任务列表
 */
function handleGetTaskList(): void {
  pageTaskInstanceListAPI(taskQuery.value).then(res => {
    if (isOk(res) && res.data) {
      taskList.value = res.data.rows || [];
      taskTotal.value = res.data.total;
    }
  });
}

/**
 * 打开流程任务列表抽屉
 * @param row 行数据
 */
function handleOpenTaskList(row: FlowInstanceResult): void {
  taskQuery.value.pageNo = 1;
  taskQuery.value.objId = row.id;
  taskListTitle.value = '流程任务 - ' + (row.name || row.id);
  handleGetTaskList();
  taskListVisible.value = true;
}

/**
 * 打开任务实例详情弹窗
 * @param row 行数据
 */
function handleOpenTaskDetail(row: TaskInstanceResult): void {
  taskDetailId.value = row.id;
  taskDetailVisible.value = true;
}

// 管理员干预审批动作配置
const adminApprovalConfig: Record<number, { title: string; successMessage: string }> = {
  3: { title: '通过', successMessage: '审批通过成功' },
  4: { title: '驳回', successMessage: '审批驳回成功' }
};

/**
 * 管理员干预审批流程实例
 * @param row 行数据
 * @param status 审批状态 3通过 4驳回
 */
function handleAdminApproval(row: FlowInstanceResult, status: number): void {
  const config = adminApprovalConfig[status];
  if (!isAdmin || row.status !== 2 || !config || row.id === undefined) {
    return;
  }
  const instanceId = row.id;
  ElMessageBox.prompt('请输入审批意见', config.title, {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    inputType: 'textarea',
    // inputProps 在 Element Plus 运行时无效（消息框内部不读取），删除以对齐类型
  }).then(({ value }) => {
    adminApprovalFlowInstanceAPI({
      id: instanceId,
      status: status,
      discuss: value
    }).then(res => {
      if (isOk(res)) {
        ElMessage.success(config.successMessage);
        handleGetList();
      }
    }).catch(() => {});
  }).catch(() => {
    // 用户取消操作
  });
}

// 替换审批人弹窗状态
const replaceVisible = ref<boolean>(false);
const replaceMode = ref<string>('oneToOne');
const replaceLoading = ref<boolean>(false);
const replacing = ref<boolean>(false);
const replaceRow = ref<FlowInstanceResult>({});
const replaceList = ref<ReplaceAssigneeItem[]>([]);
const batchTargetIds = ref<number[]>([]);

/**
 * 打开替换审批人弹窗
 * @param row 行数据
 */
function handleOpenReplace(row: FlowInstanceResult): void {
  if (!isAdmin || row.status !== 2 || row.id === undefined) {
    return;
  }
  replaceRow.value = row;
  replaceMode.value = 'oneToOne';
  replaceList.value = [];
  batchTargetIds.value = [];
  replaceVisible.value = true;
  replaceLoading.value = true;
  queryInstanceAssigneeListAPI({ instanceId: row.id }).then(res => {
    if (isOk(res)) {
      const list = res.data || [];
      replaceList.value = list.map(item => ({ ...item, targetUserId: undefined }));
    }
    replaceLoading.value = false;
  }).catch(() => {
    replaceLoading.value = false;
  });
}

/**
 * 提交替换审批人
 */
function confirmReplace(): void {
  if (replaceRow.value.id === undefined) {
    return;
  }
  if (replaceMode.value === 'oneToOne') {
    const replacements: FlowAssigneeReplaceParams[] = [];
    replaceList.value.forEach(item => {
      if (item.id !== undefined && item.targetUserId !== undefined && item.targetUserId !== null) {
        replacements.push({ sourceId: item.id, targetUserId: item.targetUserId });
      }
    });
    if (replacements.length === 0) {
      ElMessage.warning('请至少选择一位替换审批人');
      return;
    }
    const targetIds = replacements.map(item => item.targetUserId);
    if (new Set(targetIds).size !== targetIds.length) {
      ElMessage.warning('替换审批人不能重复');
      return;
    }
    handleSubmitReplace({ id: replaceRow.value.id, replacements });
    return;
  }
  if (batchTargetIds.value.length === 0) {
    ElMessage.warning('请选择新的审批人');
    return;
  }
  handleSubmitReplace({ id: replaceRow.value.id, assigneeIds: [...batchTargetIds.value] });
}

/**
 * 调用替换审批人接口
 * @param data 提交参数
 */
function handleSubmitReplace(data: FlowReplaceAssigneeParams): void {
  replacing.value = true;
  replaceFlowInstanceAssigneeAPI(data).then(res => {
    if (isOk(res)) {
      ElMessage.success('替换审批人成功');
      replaceVisible.value = false;
      handleGetList();
    }
  }).catch(() => {}).finally(() => {
    replacing.value = false;
  });
}

const router = useRouter();

/**
 * 返回上一页
 */
function handleBack(): void {
  router.back();
}
</script>

<style scoped lang="scss">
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
