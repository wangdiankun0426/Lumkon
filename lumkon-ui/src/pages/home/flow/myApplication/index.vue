<template>
  <div class="app-container">
    <!-- 顶部概览 -->
    <flow-list-header
        title="我的申请"
        subtitle="查看我发起的流程，跟踪审批进度"
    />
    <!--流程实例列表-->
    <flow-table
        ref="flowTableRef"
        :fetch-list="fetchList"
        :tail-columns="tailColumns"
        @row-click="handleRowClick"
    />

    <!--流程实例表单-->
    <flow-detail-drawer
        :visible="flowDetailVisible"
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
        @close="handleCloseFlowDetail"
    >
      <template #footer>
        <div class="drawer-footer">
          <el-button
              text
              v-if="nodeId !== undefined && instanceStatus === 2 && (nodePermission & 8) === 8"
              :loading="urging"
              type="warning"
              v-debounce="handleUrge"
              style="font-weight: 500; font-size: 14px"
          ><el-icon><BellFilled /></el-icon>催办</el-button>
          <el-button
              text
              v-if="instanceStatus === 2 && instanceCreatedBy === currentUserId && (nodePermission & 128) === 128"
              type="danger"
              v-debounce="handleRecall"
              style="font-weight: 500; font-size: 14px"
          ><el-icon><RefreshLeft /></el-icon>撤回</el-button>
          <el-button
              text
              v-if="instanceStatus === 9"
              type="primary"
              @click="handleReInitiate"
              style="font-weight: 500; font-size: 14px"
          ><el-icon><Refresh /></el-icon>重新发起</el-button>
        </div>
      </template>
    </flow-detail-drawer>

  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { BellFilled, RefreshLeft, Refresh } from '@element-plus/icons-vue';
import {
  pageMyApplicationListAPI, showInstanceDetailAPI, urgeFlowInstanceAPI, recallFlowInstanceAPI,
  type FlowInstanceResult, type FlowInstanceNodeResult,
  type FlowInstanceCopyResult
} from '@/api/flow/instance';
import FlowDetailDrawer from '@/components/FlowDetailDrawer/index.vue';
import FlowListHeader from '@/components/FlowListHeader/index.vue';
import FlowTable from '@/components/FlowTable/index.vue';
import type { FlowTableQuery, FlowTableTailColumn, FlowTablePageData } from '@/components/FlowTable/index.vue';
import { isOk } from '@/types/api';
import { useRoute, useRouter } from 'vue-router';
import { useGetter } from '@/store/typed';
import type { FormSchema } from '@/views/formDesigner/formSchema';
import { parseAs } from '@/utils/json';

// 空表单Schema占位，与关闭态一致
const EMPTY_FORM_SCHEMA: FormSchema = { formConfig: {}, widgetList: [] };

const route = useRoute();
const router = useRouter();

const userInfoGetter = useGetter('user/getUserInfo');

const currentUserId = computed<number | undefined>(() => {
  const userInfo = userInfoGetter.value;
  return userInfo ? userInfo.id : undefined;
});

// 表尾附加列：申请人/部门/申请时间
const tailColumns: FlowTableTailColumn[] = [
  { prop: 'createdByName', label: '申请人', width: '180px' },
  { prop: 'deptName', label: '申请部门', width: '180px' },
  { prop: 'createdDt', label: '申请时间', width: '220px' },
];

// 列表组件引用，关键词写入与操作后刷新走它
const flowTableRef = ref<InstanceType<typeof FlowTable> | null>(null);

/**
 * 分页查询数据源，供 FlowTable 组件调用
 * @param q 分页与筛选条件
 */
async function fetchList(q: FlowTableQuery): Promise<FlowTablePageData> {
  const res = await pageMyApplicationListAPI(q);
  if (isOk(res) && res.data) {
    return { rows: res.data.rows || [], total: res.data.total };
  }
  return { rows: [], total: 0 };
}

// 若从消息跳转携带 id 参数，自动打开对应申请详情
onMounted(() => {
  const id = route.query.id;
  if (id) {
    handleOpenInstance(Number(id));
  }
});

/**
 * 操作成功后刷新列表
 */
function reloadList(): void {
  flowTableRef.value?.reload();
}

/**
 * 点击行打开对应流程
 * @param row 行数据
 */
function handleRowClick(row: FlowInstanceResult | FlowInstanceCopyResult): void {
  handleOpenInstance(row.id);
}

// 催办按钮loading（防重复触发）
const urging = ref<boolean>(false);

/**
 * 催办流程实例（向当前审批人发送催办通知）
 */
function handleUrge(): void {
  if (instanceId.value === undefined) {
    return;
  }
  urging.value = true;
  urgeFlowInstanceAPI({ id: instanceId.value }).then(res => {
    if (isOk(res)) {
      ElMessage.success('催办通知已发送给当前审批人');
    }
  }).catch(() => {}).finally(() => {
    urging.value = false;
  });
}

/**
 * 撤回流程实例
 */
function handleRecall(): void {
  if (instanceId.value === undefined) {
    return;
  }
  ElMessageBox.confirm('确定撤回该流程实例吗？撤回后流程将终止。', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(() => {
    recallFlowInstanceAPI({ id: instanceId.value as number }).then(res => { // 闭包内类型收窄，前置守护已保证非空
      if (isOk(res)) {
        ElMessage.success('撤回成功');
        handleCloseFlowDetail();
        reloadList();
      }
    });
  }).catch(() => {});
}

/**
 * 重新发起流程，使用最新模板创建空白申请
 */
function handleReInitiate(): void {
  router.push({
    path: '/home/flow/application',
    query: { templateId: instanceTemplateId.value },
  });
}

const formJson = ref<FormSchema>(EMPTY_FORM_SCHEMA);
const bpmJson = ref<Record<string, unknown>>({});
const flowDetailVisible = ref<boolean>(false);
const nodes = ref<FlowInstanceNodeResult[]>([]);
const instanceId = ref<number | undefined>(undefined);
const nodeId = ref<number | undefined>(undefined);
const nodePermission = ref<number>(0);
const instanceStatus = ref<number | undefined>(undefined);
const instanceCreatedBy = ref<number | undefined>(undefined);
const instanceName = ref<string>('');
const instanceDescription = ref<string>('');
const instanceApplicant = ref<string>('');
const instanceDeptName = ref<string>('');
const instanceLevel = ref<number>(1);
const instanceRevNum = ref<string>('');
const instanceNo = ref<string>('');
const instanceTemplateId = ref<number | undefined>(undefined);

/**
 * 关闭流程详情抽屉
 * */
function handleCloseFlowDetail(): void {
  formJson.value = EMPTY_FORM_SCHEMA;
  bpmJson.value = {};
  flowDetailVisible.value = false;
  instanceId.value = undefined;
  nodeId.value = undefined;
  // 位运算展示条件用 0 表示无权限，与 undefined 语义一致
  nodePermission.value = 0;
  instanceStatus.value = undefined;
  instanceCreatedBy.value = undefined;
  instanceName.value = '';
  instanceDescription.value = '';
  instanceApplicant.value = '';
  instanceDeptName.value = '';
  instanceLevel.value = 1;
  instanceRevNum.value = '';
  instanceNo.value = '';
  instanceTemplateId.value = undefined;
}

/**
 * 打开流程详情
 * @param id 流程实例id
 */
function handleOpenInstance(id?: number): void {
  const query = {
    id: id,
  }
  showInstanceDetailAPI(query).then(res => {
    if (!isOk(res) || !res.data.formJson || !res.data.bpmJson) {
      return;
    }
    formJson.value = parseAs<FormSchema>(res.data.formJson);
    bpmJson.value = parseAs<Record<string, unknown>>(res.data.bpmJson);
    nodes.value = res.data.nodes || [];
    instanceName.value = res.data.name || '';
    instanceId.value = res.data.id;
    nodeId.value = res.data.nodeId;
    nodePermission.value = res.data.permission ?? 0;
    instanceStatus.value = res.data.status;
    instanceCreatedBy.value = res.data.createdBy;
    instanceDescription.value = res.data.description || '';
    instanceApplicant.value = res.data.createdByName || '';
    instanceDeptName.value = res.data.deptName || '';
    instanceLevel.value = res.data.level ?? 1;
    instanceRevNum.value = res.data.revNum || '';
    instanceNo.value = res.data.instanceNo || '';
    instanceTemplateId.value = res.data.templateId;
    const values = res.data.values || [];
    if (values.length === 0) {
      flowDetailVisible.value = true;
      return ;
    }
    // 给模板中的字段赋值
    const codes = values.map(item => item.code);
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
    })
    flowDetailVisible.value = true;
  }).catch(e => {})
}
</script>
