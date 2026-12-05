<template>
  <div class="app-container">
    <!-- 顶部概览 -->
    <flow-list-header
        title="我的待办"
        subtitle="集中处理待我审批的流程事务"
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
        :type="3"
        @close="handleCloseFlowDetail"
    >
      <template #footer>
        <div class="drawer-footer">
          <el-button
              text
              style="font-weight: 500; font-size: 14px"
              v-if="nodeId !== undefined && (nodePermission & 1) === 1"
              v-debounce="() => handleApprovalFlowInstance(3)"
              type="primary"
          ><el-icon><Select /></el-icon>通过</el-button>
          <el-button
              text
              style="font-weight: 500; font-size: 14px"
              v-if="nodeId !== undefined && (nodePermission & 2) === 2"
              v-debounce="() => handleApprovalFlowInstance(4)"
              type="danger"
          ><el-icon><CloseBold /></el-icon>驳回</el-button>
          <el-button
              text
              style="font-weight: 500; font-size: 14px"
              v-if="nodeId !== undefined && (nodePermission & 16) === 16"
              v-debounce="() => openOperateDialog('transfer')"
              type="warning"
          ><el-icon><Sort /></el-icon>转办</el-button>
          <el-button
              text
              style="font-weight: 500; font-size: 14px"
              v-if="nodeId !== undefined && (nodePermission & 32) === 32"
              v-debounce="() => openOperateDialog('addSign')"
              type="primary"
          ><el-icon><CirclePlus /></el-icon>加签</el-button>
          <el-button
              text
              style="font-weight: 500; font-size: 14px"
              v-if="nodeId !== undefined && (nodePermission & 64) === 64"
              v-debounce="() => openOperateDialog('copy')"
              type="info"
          ><el-icon><Share /></el-icon>抄送</el-button>
        </div>
      </template>
    </flow-detail-drawer>

    <!-- 转办/加签/抄送选人弹窗 -->
    <el-dialog
        :title="dialogType === 'transfer' ? '转办' : dialogType === 'addSign' ? '加签' : '抄送'"
        v-model="operateDialogVisible"
        width="400px"
        :close-on-click-modal="false"
    >
      <el-form label-width="70px">
        <el-form-item :label="dialogType === 'transfer' ? '转办人' : dialogType === 'addSign' ? '加签人' : '抄送人'">
          <select-user
              v-model="selectedUserIds"
              :multiple="dialogType !== 'transfer'"
              clearable
              style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="operateDialogVisible = false">取消</el-button>
        <el-button
            type="primary"
            :loading="operating"
            v-debounce="confirmOperate"
        >确定</el-button>
      </template>
    </el-dialog>

  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue';
import { Select, CloseBold, Sort, CirclePlus, Share } from '@element-plus/icons-vue';
import {
  approvalFlowInstanceAPI,
  pageMyTodoListAPI, showInstanceDetailAPI,
  transferFlowInstanceAPI, addSignFlowInstanceAPI,
  copyFlowInstanceAPI,
  type FlowInstanceResult, type FlowInstanceCopyResult,
  type FlowInstanceNodeResult
} from '@/api/flow/instance';
import FlowDetailDrawer from '@/components/FlowDetailDrawer/index.vue';
import FlowListHeader from '@/components/FlowListHeader/index.vue';
import FlowTable from '@/components/FlowTable/index.vue';
import type { FlowTableQuery, FlowTableTailColumn, FlowTablePageData } from '@/components/FlowTable/index.vue';
import SelectUser from '@/components/SelectUser/index.vue';
import { isOk } from '@/types/api';
import { ElMessage, ElMessageBox } from 'element-plus';
import { useRoute } from 'vue-router';
import type { FormSchema } from '@/views/formDesigner/formSchema';
import { parseAs } from '@/utils/json';

// 空表单Schema占位，与关闭态一致
const EMPTY_FORM_SCHEMA: FormSchema = { formConfig: {}, widgetList: [] };

const route = useRoute();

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
  const res = await pageMyTodoListAPI(q);
  if (isOk(res) && res.data) {
    return { rows: res.data.rows || [], total: res.data.total };
  }
  return { rows: [], total: 0 };
}

// 若从消息跳转携带 id 参数，自动打开对应待办详情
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

/**
 * 审批流程实例
 * @param status 审批状态 3-通过 4-驳回
 */
const handleApprovalFlowInstance = (status: number): void => {
  ElMessageBox.prompt('请输入审批意见', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    inputType: 'textarea',
    // inputProps 在 Element Plus 运行时无效（消息框内部不读取），删除以对齐类型
    inputPattern: /\S/,
    inputErrorMessage: '审批原因不能为空'
  }).then(({ value }) => {
    if (instanceId.value === undefined || nodeId.value === undefined) {
      return;
    }
    const data = {
      id: instanceId.value,
      status: status,
      nodeId: nodeId.value,
      discuss: value
    }
    approvalFlowInstanceAPI(data).then(res => {
      if (isOk(res)) {
        ElMessage.success('审批成功');
        handleCloseFlowDetail();
        reloadList();
      }
    })
  }).catch(() => {
    // 用户取消操作
  });
}

// 转办/加签弹窗状态
const operateDialogVisible = ref<boolean>(false);
const dialogType = ref<string>('transfer');
const selectedUserIds = ref<number[] | number | undefined>(undefined);
const operating = ref<boolean>(false);

/**
 * 打开转办/加签选人弹窗
 * @param type transfer-转办 addSign-加签
 */
function openOperateDialog(type: string): void {
  dialogType.value = type;
  selectedUserIds.value = type === 'transfer' ? undefined : [];
  operateDialogVisible.value = true;
}

/**
 * 确认转办/加签/抄送
 */
function confirmOperate(): void {
  // 单选取值为标量，按原形状包装为数组
  const ids: number[] = Array.isArray(selectedUserIds.value) ? [...selectedUserIds.value] : (selectedUserIds.value === undefined ? [] : [selectedUserIds.value]);
  if (!ids.length) {
    const tipMap: Record<string, string> = { transfer: '请选择转办人', addSign: '请选择加签人', copy: '请选择抄送人' };
    ElMessage.warning(tipMap[dialogType.value] || '请选择人员');
    return;
  }
  if (instanceId.value === undefined || nodeId.value === undefined) {
    return;
  }
  operating.value = true;
  if (dialogType.value === 'copy') {
    copyFlowInstanceAPI({
      instanceId: instanceId.value,
      nodeId: nodeId.value,
      userIds: ids
    }).then(res => {
      if (isOk(res)) {
        ElMessage.success('抄送成功');
        operateDialogVisible.value = false;
      }
    }).catch(() => {}).finally(() => {
      operating.value = false;
    });
  } else {
    const api = dialogType.value === 'transfer' ? transferFlowInstanceAPI : addSignFlowInstanceAPI;
    api({
      id: instanceId.value,
      nodeId: nodeId.value,
      assigneeIds: ids
    }).then(res => {
      if (isOk(res)) {
        ElMessage.success(dialogType.value === 'transfer' ? '转办成功' : '加签成功');
        operateDialogVisible.value = false;
        handleCloseFlowDetail();
        reloadList();
      }
    }).catch(() => {}).finally(() => {
      operating.value = false;
    });
  }
}

const formJson = ref<FormSchema>(EMPTY_FORM_SCHEMA);
const bpmJson = ref<Record<string, unknown>>({});
const flowDetailVisible = ref<boolean>(false);
const nodes = ref<FlowInstanceNodeResult[]>([]);
const nodeId = ref<number | undefined>(undefined);
const nodePermission = ref<number>(0);
const instanceName = ref<string>('');
const instanceDescription = ref<string>('');
const instanceId = ref<number | undefined>(undefined);
const instanceApplicant = ref<string>('');
const instanceDeptName = ref<string>('');
const instanceLevel = ref<number>(1);
const instanceRevNum = ref<string>('');
const instanceNo = ref<string>('');

/**
 * 关闭流程详情抽屉
 * */
function handleCloseFlowDetail(): void {
  formJson.value = EMPTY_FORM_SCHEMA;
  bpmJson.value = {};
  nodes.value = [];
  nodeId.value = undefined;
  // 位运算展示条件用 0 表示无权限，与 undefined 语义一致
  nodePermission.value = 0;
  instanceId.value = undefined;
  flowDetailVisible.value = false;
  instanceName.value = '';
  instanceDescription.value = '';
  instanceApplicant.value = '';
  instanceDeptName.value = '';
  instanceLevel.value = 1;
  instanceRevNum.value = '';
  instanceNo.value = '';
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
    instanceId.value = res.data.id;
    instanceName.value = res.data.name || '';
    instanceDescription.value = res.data.description || '';
    nodeId.value = res.data.nodeId;
    nodePermission.value = res.data.permission ?? 0;
    instanceApplicant.value = res.data.createdByName || '';
    instanceDeptName.value = res.data.deptName || '';
    instanceLevel.value = res.data.level ?? 1;
    instanceRevNum.value = res.data.revNum || '';
    instanceNo.value = res.data.instanceNo || '';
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
