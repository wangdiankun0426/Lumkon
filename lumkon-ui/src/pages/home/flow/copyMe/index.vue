<template>
  <div class="app-container">
    <!-- 顶部概览与关键词检索 -->
    <flow-list-header
        v-model="keyword"
        title="抄送给我"
        subtitle="查看他人抄送给我的流程信息"
        @search="handleKeywordSearch"
    />
    <!--抄送列表-->
    <div>
      <el-table
          ref="tableRef"
          height="calc(100vh - 235px)"
          :data="copyList"
          highlight-current-row
          @row-click="handleRowClick"
      >
        <el-table-column
            prop="name"
            label="流程标题"
            align="center"
            min-width="240"
            show-overflow-tooltip
        />
        <el-table-column
            prop="instanceNo"
            label="流程编号"
            align="center"
            width="160px"
        />
        <el-table-column
            prop="typeName"
            label="流程类型"
            align="center"
            width="180px"
        >
          <template #default="scope">
            <el-tag
                v-if="scope.row.typeName"
                size="small"
                round
                :type="typeTagType(scope.row.typeName)"
            >
              {{ scope.row.typeName }}
            </el-tag>
            <span v-else>--</span>
          </template>
        </el-table-column>
        <el-table-column
            prop="revNum"
            label="版本"
            align="center"
            width="120px"
        />
        <el-table-column
            prop="levelName"
            label="紧急程度"
            align="center"
            width="180px"
        >
          <template #header>
            紧急程度
            <el-popover
                :visible="searchFlag.level"
                placement="bottom"
                :width="200"
                trigger="click"
            >
              <template #reference>
                <el-button :type="searchFlag.level ? 'primary':'info'" link :icon="Search"
                    @click.stop="searchFlag.level = !searchFlag.level" />
              </template>
              <div>
                <el-select
                    clearable
                    v-model="query.level"
                    @change="handleGetList"
                    placeholder="请选择紧急程度"
                >
                  <el-option
                      v-for="item in levelOptions"
                      :key="item.value"
                      :label="item.label"
                      :value="item.value"
                  />
                </el-select>
              </div>
            </el-popover>
          </template>
          <template #default="scope">
            <el-tag
                v-if="scope.row.levelName"
                size="small"
                round
                :type="levelTagType(scope.row.levelName)"
            >
              {{ scope.row.levelName }}
            </el-tag>
            <span v-else>--</span>
          </template>
        </el-table-column>
        <el-table-column
            prop="statusName"
            label="状态"
            align="center"
            width="180px"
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
                <el-button :type="searchFlag.status ? 'primary':'info'" link :icon="Search"
                    @click.stop="searchFlag.status = !searchFlag.status" />
              </template>
              <div>
                <el-select
                    clearable
                    multiple
                    v-model="query.statusList"
                    @change="handleGetList"
                    placeholder="请选择状态"
                >
                  <el-option
                      v-for="item in statusOptions"
                      :key="item.value"
                      :label="item.label"
                      :value="item.value"
                  />
                </el-select>
              </div>
            </el-popover>
          </template>
        </el-table-column>
        <el-table-column
            prop="createdByName"
            label="抄送人"
            align="center"
            width="180px"
        />
        <el-table-column
            prop="appByName"
            label="申请人"
            align="center"
            width="180px"
        />
        <el-table-column
            prop="deptName"
            label="申请部门"
            align="center"
            width="180px"
        />
        <el-table-column
            prop="createdDt"
            label="抄送时间"
            align="center"
            width="220px"
        />
      </el-table>
    </div>
    <!--分页组件-->
    <div>
      <el-pagination
          :current-page="query.pageNo"
          :page-size="query.pageSize"
          :page-sizes="pageSizes"
          :background="true"
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          @size-change="handlePageChangeSize"
          @current-change="handlePageChangeNo"
      />
    </div>

    <!--流程实例详情-->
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
        :type="5"
        @close="handleCloseFlowDetail"
    />

  </div>
</template>

<script setup lang="ts">
import {ref, onBeforeUnmount} from 'vue';
import {
  pageCopyMyListAPI, showInstanceDetailAPI,
  type FlowInstanceCopyResult, type FlowInstanceNodeResult, type FlowInstanceCopyQuery
} from '@/api/flow/instance';
import { Search } from '@element-plus/icons-vue';
import { isOk } from '@/types/api';
import FlowDetailDrawer from '@/components/FlowDetailDrawer/index.vue';
import FlowListHeader from '@/components/FlowListHeader/index.vue';
import { levelTagType, typeTagType } from '@/utils/flowUtil';
import type { FormSchema } from '@/views/formDesigner/formSchema';
import { parseAs } from '@/utils/json';

// 空表单Schema占位，与关闭态一致
const EMPTY_FORM_SCHEMA: FormSchema = { formConfig: {}, widgetList: [] };

const query = ref<FlowInstanceCopyQuery>({
  pageNo: 1,
  pageSize: 30,
  keyword: undefined,
  statusList: undefined,
  level: undefined,
});
const searchFlag = ref({ status: false, level: false });
// 顶部关键词，与表格内列检索互不影响
const keyword = ref<string>('');
let searchTimer: ReturnType<typeof setTimeout> | undefined;
// 状态选项与后端 FlowInstanceStatusEnum 编码一致
const statusOptions = [
  { label: '待处理', value: 1 },
  { label: '审批中', value: 2 },
  { label: '审批通过', value: 3 },
  { label: '审批驳回', value: 4 },
  { label: '自动通过', value: 5 },
  { label: '等待审批', value: 6 },
  { label: '已转办', value: 7 },
  { label: '已加签', value: 8 },
  { label: '已撤回', value: 9 },
  { label: '已替换', value: 10 },
];
const levelOptions = [
  { label: '一般', value: 1 },
  { label: '重要', value: 2 },
  { label: '紧急', value: 3 },
];
const total = ref<number>(0);
const pageSizes = [30,50,100];
const copyList = ref<FlowInstanceCopyResult[]>([]);

handleGetList();

onBeforeUnmount(() => {
  if (searchTimer) {
    clearTimeout(searchTimer);
  }
});

/**
 * 关键词检索防抖，300ms 后回到第一页并重新查询
 * @param value 输入框当前值
 */
function handleKeywordSearch(value: string): void {
  if (searchTimer) {
    clearTimeout(searchTimer);
  }
  searchTimer = setTimeout(() => {
    query.value.keyword = value.trim() || undefined;
    query.value.pageNo = 1;
    handleGetList();
  }, 300);
}

/**
 * 关闭流程详情抽屉
 */
function handleCloseFlowDetail(): void {
  formJson.value = EMPTY_FORM_SCHEMA;
  bpmJson.value = {};
  nodes.value = [];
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
 * 查询列表
 */
function handleGetList(): void {
  pageCopyMyListAPI(query.value).then(res => {
    if (isOk(res) && res.data) {
      copyList.value = res.data.rows || [];
      total.value = res.data.total;
    } else {
      copyList.value = [];
      total.value = 0;
    }
  })
}

/**
 * 分页查询更改数量
 */
function handlePageChangeSize(pageSize: number): void {
  query.value.pageSize = pageSize;
  handleGetList();
}

/**
 * 分页查询更改页码
 */
function handlePageChangeNo(pageNo: number): void {
  query.value.pageNo = pageNo;
  handleGetList();
}

/**
 * 点击行打开对应流程
 */
function handleRowClick(row: FlowInstanceCopyResult): void {
  handleOpenInstance(row.instanceId);
}

const formJson = ref<FormSchema>(EMPTY_FORM_SCHEMA);
const bpmJson = ref<Record<string, unknown>>({});
const flowDetailVisible = ref<boolean>(false);
const nodes = ref<FlowInstanceNodeResult[]>([]);
const instanceName = ref<string>('');
const instanceDescription = ref<string>('');
const instanceApplicant = ref<string>('');
const instanceDeptName = ref<string>('');
const instanceLevel = ref<number>(1);
const instanceRevNum = ref<string>('');
const instanceNo = ref<string>('');

/**
 * 打开流程详情
 * @param id 流程实例id
 */
function handleOpenInstance(id?: number): void {
  showInstanceDetailAPI({ id }).then(res => {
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
      flowDetailVisible.value = true;
      return;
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
    });
    flowDetailVisible.value = true;
  }).catch(() => {});
}
</script>

<style scoped lang="scss">
:deep(.el-table__row) {
  cursor: pointer;
}
</style>
