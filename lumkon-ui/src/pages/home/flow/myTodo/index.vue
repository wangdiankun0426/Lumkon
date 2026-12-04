<template>
  <div class="app-container">
    <!-- 顶部概览与关键词检索 -->
    <flow-list-header
        v-model="keyword"
        title="我的待办"
        subtitle="集中处理待我审批的流程事务"
        @search="handleKeywordSearch"
    />
    <!--流程实例列表-->
    <div>
      <el-table
          ref="tableRef"
          height="calc(100vh - 235px)"
          :data="instanceList"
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
                    v-model="instanceQuery.level"
                    @change="handleGetInstanceList"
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
                    v-model="instanceQuery.status"
                    @change="handleGetInstanceList"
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
            label="申请时间"
            align="center"
            width="220px"
        />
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
import {ref, onMounted, onBeforeUnmount} from 'vue';
import {
  approvalFlowInstanceAPI,
  pageMyTodoListAPI, showInstanceDetailAPI,
  transferFlowInstanceAPI, addSignFlowInstanceAPI,
  copyFlowInstanceAPI,
  type FlowInstanceResult,
  type FlowInstanceNodeResult,
  type FlowInstanceQuery
} from '@/api/flow/instance';
import { Search } from '@element-plus/icons-vue';
import { isOk } from '@/types/api';
import FlowDetailDrawer from '@/components/FlowDetailDrawer/index.vue';
import FlowListHeader from '@/components/FlowListHeader/index.vue';
import SelectUser from '@/components/SelectUser/index.vue';
import { levelTagType, typeTagType } from '@/utils/flowUtil';
import {ElMessage, ElMessageBox} from "element-plus";
import { useRoute } from 'vue-router';
import type { FormSchema } from '@/views/formDesigner/formSchema';
import { parseAs } from '@/utils/json';

// 空表单Schema占位，与关闭态一致
const EMPTY_FORM_SCHEMA: FormSchema = { formConfig: {}, widgetList: [] };

const route = useRoute();
const instanceQuery = ref<FlowInstanceQuery>({
  pageNo: 1,
  pageSize: 30,
  keyword: undefined,
  status: undefined,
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
const instanceList = ref<FlowInstanceResult[]>([]);

handleGetInstanceList();

// 若从消息跳转携带 id 参数，自动打开对应待办详情
onMounted(() => {
  const id = route.query.id;
  if (id) {
    handleOpenInstance(Number(id));
  }
});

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
    instanceQuery.value.keyword = value.trim() || undefined;
    instanceQuery.value.pageNo = 1;
    handleGetInstanceList();
  }, 300);
}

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
  detailActiveTab.value = 'form';
  instanceName.value = '';
  instanceDescription.value = '';
  instanceApplicant.value = '';
  instanceDeptName.value = '';
  instanceLevel.value = 1;
  instanceRevNum.value = '';
  instanceNo.value = '';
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
        handleGetInstanceList();
      }
    })
  }).catch(() => {
    // 用户取消操作
  });
}

/**
 * 查询列表
 */
function handleGetInstanceList(): void {
  pageMyTodoListAPI(instanceQuery.value).then(res => {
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
        handleGetInstanceList();
      }
    }).catch(() => {}).finally(() => {
      operating.value = false;
    });
  }
}

const formJson = ref<FormSchema>(EMPTY_FORM_SCHEMA);
const bpmJson = ref<Record<string, unknown>>({});
const flowDetailVisible = ref<boolean>(false);
const detailActiveTab = ref<string>('form');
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

<style scoped lang="scss">
:deep(.el-table__row) {
  cursor: pointer;
}
</style>

