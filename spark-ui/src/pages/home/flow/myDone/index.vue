<template>
  <div class="app-container">
    <!--操作按钮-->
    <div class="action-bar">
      <el-button
          type="warning"
          @click="handleResetInstanceQuery"
      >
        <el-icon><Refresh /></el-icon>重置
      </el-button>
      <el-button
          type="info"
          @click="handleGetInstanceList"
      >
        <el-icon><Search /></el-icon>查询
      </el-button>
    </div>
    <!--流程实例列表-->
    <div>
      <el-table
          ref="tableRef"
          height="calc(100vh - 160px)"
          :data="instanceList"
          highlight-current-row
          @row-click="handleRowClick"
      >
        <el-table-column prop="name" label="流程标题"  align="center"/>
        <el-table-column prop="typeName" label="流程类型" align="center" width="180px"/>
        <el-table-column prop="revNum" label="版本" align="center" width="120px"/>
        <el-table-column prop="levelName" label="紧急程度" align="center" width="180px"/>
        <el-table-column prop="statusName" label="状态"  align="center" width="180px"/>
        <el-table-column prop="createdByName" label="申请人" align="center" width="180px"/>
        <el-table-column prop="deptName" label="申请部门" align="center" width="180px"/>
        <el-table-column prop="createdDt" label="申请时间" align="center" width="220px"/>
      </el-table>
    </div>
    <!--分页组件-->
    <div>
      <el-pagination
          :current-page="instanceQuery.pageNo"
          :page-size="instanceQuery.pageSize"
          :page-sizes="pageSizes"
          :background="true"
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          @size-change="handlePageChangeSize"
          @current-change="handlePageChangeNo"
      />
    </div>

    <!--流程实例表单-->
    <flow-detail-drawer
        :visible="flowDetailVisible"
        :name="instanceName"
        :description="instanceDescription"
        :created-by-name="instanceApplicant"
        :dept-name="instanceDeptName"
        :level="instanceLevel"
        :rev-num="instanceRevNum"
        :formJson="formJson"
        :bpmJson="bpmJson"
        :nodes="nodes"
        :type="4"
        @close="handleCloseFlowDetail"
    />

  </div>
</template>

<script setup lang="ts">
import {ref} from 'vue';
import {
  pageMyDoneList,
  showInstanceDetailAPI,
  type FlowInstanceResult,
  type FlowInstanceNodeResult
} from '@/api/flow/instance';
import { Search } from '@element-plus/icons-vue';
import { isOk } from '@/types/api';
import FlowDetailDrawer from '@/components/FlowDetailDrawer/index.vue';
import type { FormSchema } from '@/views/formDesigner/formSchema';
import { parseAs } from '@/utils/json';

// 空表单Schema占位，与关闭态一致
const EMPTY_FORM_SCHEMA: FormSchema = { formConfig: {}, widgetList: [] };

const instanceQuery = ref({
  pageNo: 1,
  pageSize: 30,
});
const total = ref<number>(0);
const pageSizes = [30,50,100];
const instanceList = ref<FlowInstanceResult[]>([]);

handleGetInstanceList();

/**
 * 重置查询条件
 * */
function handleResetInstanceQuery(): void {
  instanceQuery.value.pageNo = 1;
  instanceQuery.value.pageSize = 15;
  handleGetInstanceList();
}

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
  detailActiveTab.value = 'form';
  instanceName.value = '';
  instanceDescription.value = '';
  instanceApplicant.value = '';
  instanceDeptName.value = '';
  instanceLevel.value = 1;
  instanceRevNum.value = '';
}

/**
 * 查询列表
 */
function handleGetInstanceList(): void {
  pageMyDoneList(instanceQuery.value).then(res => {
    if (isOk(res) && res.data) {
      instanceList.value = res.data.rows || [];
      total.value = res.data.total;
    } else {
      instanceList.value = [];
      total.value = 0;
    }
  })
}

/**
 * 分页查询更改数量
 * @param pageSize
 */
function handlePageChangeSize(pageSize: number): void {
  instanceQuery.value.pageSize = pageSize;
  handleGetInstanceList();
}

/**
 * 分页查询更改页码
 * @param pageNo
 */
function handlePageChangeNo(pageNo: number): void {
  instanceQuery.value.pageNo = pageNo;
  handleGetInstanceList();
}

/**
 * 点击行打开对应流程
 * @param row
 */
function handleRowClick(row: FlowInstanceResult): void {
  handleOpenInstance(row.id);
}

const formJson = ref<FormSchema>(EMPTY_FORM_SCHEMA);
const bpmJson = ref<Record<string, unknown>>({});
const flowDetailVisible = ref<boolean>(false);
const detailActiveTab = ref<string>('form');
const nodes = ref<FlowInstanceNodeResult[]>([]);
const nodeId = ref<number | undefined>(undefined);
const instanceId = ref<number | undefined>(undefined);
const instanceName = ref<string>('');
const instanceDescription = ref<string>('');
const instanceApplicant = ref<string>('');
const instanceDeptName = ref<string>('');
const instanceLevel = ref<number>(1);
const instanceRevNum = ref<string>('');

/**
 * 打开流程模板
 * @param id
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

<style scoped lang="scss">
:deep(.el-table__row) {
  cursor: pointer;
}

.action-bar {
  display: flex;
  justify-content: flex-end;
}
</style>

