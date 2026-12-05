<template>
  <div class="app-container">
    <!-- 顶部概览 -->
    <flow-list-header
        title="我的已办"
        subtitle="查看我已审批完成的历史流程"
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
        :type="4"
        @close="handleCloseFlowDetail"
    />

  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import {
  pageMyDoneList,
  showInstanceDetailAPI,
  type FlowInstanceResult, type FlowInstanceCopyResult,
  type FlowInstanceNodeResult
} from '@/api/flow/instance';
import { isOk } from '@/types/api';
import FlowDetailDrawer from '@/components/FlowDetailDrawer/index.vue';
import FlowListHeader from '@/components/FlowListHeader/index.vue';
import FlowTable from '@/components/FlowTable/index.vue';
import type { FlowTableQuery, FlowTableTailColumn, FlowTablePageData } from '@/components/FlowTable/index.vue';
import type { FormSchema } from '@/views/formDesigner/formSchema';
import { parseAs } from '@/utils/json';

// 空表单Schema占位，与关闭态一致
const EMPTY_FORM_SCHEMA: FormSchema = { formConfig: {}, widgetList: [] };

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
  const res = await pageMyDoneList(q);
  if (isOk(res) && res.data) {
    return { rows: res.data.rows || [], total: res.data.total };
  }
  return { rows: [], total: 0 };
}

/**
 * 点击行打开对应流程
 * @param row 行数据
 */
function handleRowClick(row: FlowInstanceResult | FlowInstanceCopyResult): void {
  handleOpenInstance(row.id);
}

const formJson = ref<FormSchema>(EMPTY_FORM_SCHEMA);
const bpmJson = ref<Record<string, unknown>>({});
const flowDetailVisible = ref<boolean>(false);
const nodes = ref<FlowInstanceNodeResult[]>([]);
const nodeId = ref<number | undefined>(undefined);
const instanceId = ref<number | undefined>(undefined);
const instanceName = ref<string>('');
const instanceDescription = ref<string>('');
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
    nodeId.value = res.data.nodeId;
    instanceName.value = res.data.name || '';
    instanceDescription.value = res.data.description || '';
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
