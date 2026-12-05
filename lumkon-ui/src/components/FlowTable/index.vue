<template>
  <div class="flow-table">
    <!--流程实例列表-->
    <el-table
        :height="tableHeight"
        :data="list"
        highlight-current-row
        @row-click="handleRowClick"
    >
      <el-table-column
          prop="name"
          label="流程标题"
          align="center"
          min-width="240"
          show-overflow-tooltip
      >
        <template #header>
          <div class="header-filter">
            <span>流程标题</span>
            <el-input
                v-if="searchFlag.name"
                ref="nameInputRef"
                v-model="query.name"
                class="header-search"
                size="small"
                clearable
                placeholder="检索标题"
                @clear="commitNameSearch"
                @keyup.enter="commitNameSearch"
                @blur="handleNameFilterBlur"
                @keyup.esc="searchFlag.name = false"
            />
            <el-button
                v-else
                type="info"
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
          align="center"
          width="200px"
      >
        <template #header>
          <div class="header-filter">
            <span>流程编号</span>
            <el-input
                v-if="searchFlag.instanceNo"
                ref="noInputRef"
                v-model="query.instanceNo"
                class="header-search header-search-no"
                size="small"
                clearable
                placeholder="检索编号"
                @clear="commitNoSearch"
                @keyup.enter="commitNoSearch"
                @blur="handleNoFilterBlur"
                @keyup.esc="searchFlag.instanceNo = false"
            />
            <el-button
                v-else
                type="info"
                link
                :icon="Search"
                title="流程编号检索"
                @click.stop="toggleNoSearch"
            />
          </div>
        </template>
      </el-table-column>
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
          <div class="header-filter">
            <span>紧急程度</span>
            <el-select
                v-if="searchFlag.level"
                v-model="query.level"
                class="header-select"
                size="small"
                clearable
                placeholder="选择紧急程度"
                @change="commitLevelSearch"
                @blur="handleLevelFilterBlur"
            >
              <el-option
                  v-for="item in levelOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
              />
            </el-select>
            <el-button
                v-else
                type="info"
                link
                :icon="Search"
                title="紧急程度检索"
                @click.stop="searchFlag.level = true"
            />
          </div>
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
          <div class="header-filter">
            <span>状态</span>
            <el-select
                v-if="searchFlag.status && statusMultiple"
                v-model="query.statusList"
                class="header-select"
                size="small"
                clearable
                multiple
                collapse-tags
                placeholder="选择状态"
                @change="commitStatusSearch"
                @blur="handleStatusFilterBlur"
            >
              <el-option
                  v-for="item in statusOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
              />
            </el-select>
            <el-select
                v-else-if="searchFlag.status"
                v-model="query.status"
                class="header-select"
                size="small"
                clearable
                placeholder="选择"
                @change="commitStatusSearch"
                @blur="handleStatusFilterBlur"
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
                type="info"
                link
                :icon="Search"
                title="状态检索"
                @click.stop="searchFlag.status = true"
            />
          </div>
        </template>
      </el-table-column>
      <el-table-column
          v-for="col in tailColumns"
          :key="col.prop"
          :prop="col.prop"
          :label="col.label"
          :width="col.width"
          align="center"
      />
    </el-table>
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
  </div>
</template>

<script lang="ts">
import type { FlowInstanceResult, FlowInstanceCopyResult } from '@/api/flow/instance'

/**
 * 流程列表查询参数，供 FlowTable 与使用方的 fetchList 共用
 */
export interface FlowTableQuery {
  /**
   * 页码
   */
  pageNo: number;

  /**
   * 每页数量
   */
  pageSize: number;

  /**
   * 流程标题，模糊查询
   */
  name?: string;

  /**
   * 流程编号，模糊查询
   */
  instanceNo?: string;

  /**
   * 状态单选值，状态单选场景使用
   */
  status?: number;

  /**
   * 状态多选集合，状态多选场景使用
   */
  statusList?: number[];

  /**
   * 紧急程度
   */
  level?: number;
}

/**
 * 表尾附加普通列配置
 */
export interface FlowTableTailColumn {
  /**
   * 字段名
   */
  prop: string;

  /**
   * 列标题
   */
  label: string;

  /**
   * 列宽
   */
  width: string;
}

/**
 * fetchList 返回的分页数据
 */
export interface FlowTablePageData {
  /**
   * 当页行数据
   */
  rows: Array<FlowInstanceResult | FlowInstanceCopyResult>;

  /**
   * 总条数
   */
  total: number;
}
</script>

<script setup lang="ts">
import { nextTick, ref } from 'vue'
import { Search } from '@element-plus/icons-vue'
import type { InputInstance } from 'element-plus'
import { levelTagType, typeTagType } from '@/utils/flowUtil'

/**
 * 组件入参，数据源与差异开关由使用方传入
 */
interface Props {
  /**
   * 分页与筛选数据源，由使用方对接各自列表 API
   */
  fetchList: (query: FlowTableQuery) => Promise<FlowTablePageData>;

  /**
   * 状态列是否多选筛选（抄送给我场景）
   */
  statusMultiple?: boolean;

  /**
   * 表尾附加普通列，各场景的申请人/时间等列
   */
  tailColumns?: FlowTableTailColumn[];

  /**
   * 表格高度表达式
   */
  tableHeight?: string;
}

const props = withDefaults(defineProps<Props>(), {
  statusMultiple: false,
  tailColumns: () => [],
  tableHeight: '100%'
})

const emit = defineEmits<{
  /**
   * 点击表格行，供使用方打开流程详情
   */
  rowClick: [row: FlowInstanceResult | FlowInstanceCopyResult];
}>()

// 表头筛选展开开关
const searchFlag = ref({ name: false, instanceNo: false, status: false, level: false })
const nameInputRef = ref<InputInstance | null>(null)
const noInputRef = ref<InputInstance | null>(null)
// 最近一次已检索的表头条件，用于回车/选择与失焦之间去重
const lastSearched = ref<{
  name: string | undefined | null
  instanceNo: string | undefined | null
  level: number | undefined | null
  status: string | undefined | null
}>({
  name: null,
  instanceNo: null,
  level: null,
  status: null
})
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
]
const levelOptions = [
  { label: '一般', value: 1 },
  { label: '重要', value: 2 },
  { label: '紧急', value: 3 },
]
// 分页与筛选条件
const query = ref<FlowTableQuery>({
  pageNo: 1,
  pageSize: 30,
  name: undefined,
  instanceNo: undefined,
  status: undefined,
  statusList: undefined,
  level: undefined
})
const total = ref<number>(0)
const pageSizes = [30, 50, 100]
const list = ref<Array<FlowInstanceResult | FlowInstanceCopyResult>>([])

handleGetList()

/**
 * 查询列表，数据获取交给使用方的 fetchList
 */
async function handleGetList(): Promise<void> {
  const result = await props.fetchList({ ...query.value })
  list.value = result.rows
  total.value = result.total
}

/**
 * 分页查询更改数量
 * @param pageSize 每页数量
 */
function handlePageChangeSize(pageSize: number): void {
  query.value.pageSize = pageSize
  handleGetList()
}

/**
 * 分页查询更改页码
 * @param pageNo 页码
 */
function handlePageChangeNo(pageNo: number): void {
  query.value.pageNo = pageNo
  handleGetList()
}

/**
 * 表头筛选回到第一页查询，分页回调保持原页码加载
 */
function handleSearch(): void {
  query.value.pageNo = 1
  handleGetList()
}

/**
 * 展开流程标题检索并聚焦
 */
function toggleNameSearch(): void {
  searchFlag.value.name = true
  nextTick(() => nameInputRef.value?.focus())
}

/**
 * 提交流程标题检索：值未变化时跳过，避免回车与失焦重复请求
 */
function commitNameSearch(): void {
  const name = query.value.name || undefined
  if (name === lastSearched.value.name) return
  lastSearched.value.name = name
  handleSearch()
}

/**
 * 流程标题检索失焦：无值收起输入框，有值保留展开
 */
function handleNameFilterBlur(): void {
  if (!query.value.name) {
    searchFlag.value.name = false
  }
  commitNameSearch()
}

/**
 * 展开流程编号检索并聚焦
 */
function toggleNoSearch(): void {
  searchFlag.value.instanceNo = true
  nextTick(() => noInputRef.value?.focus())
}

/**
 * 提交流程编号检索：值未变化时跳过，避免回车与失焦重复请求
 */
function commitNoSearch(): void {
  const instanceNo = query.value.instanceNo || undefined
  if (instanceNo === lastSearched.value.instanceNo) return
  lastSearched.value.instanceNo = instanceNo
  handleSearch()
}

/**
 * 流程编号检索失焦：无值收起输入框，有值保留展开
 */
function handleNoFilterBlur(): void {
  if (!query.value.instanceNo) {
    searchFlag.value.instanceNo = false
  }
  commitNoSearch()
}

/**
 * 提交紧急程度检索：值未变化时跳过，避免选择与失焦重复请求
 */
function commitLevelSearch(): void {
  if (query.value.level === lastSearched.value.level) return
  lastSearched.value.level = query.value.level
  handleSearch()
}

/**
 * 提交状态检索：值未变化时跳过，避免选择与失焦重复请求
 */
function commitStatusSearch(): void {
  const statusKey = props.statusMultiple
    ? (query.value.statusList || []).join(',')
    : String(query.value.status ?? '')
  const lastKey = lastSearched.value.status
  const currentKey = statusKey || undefined
  if (currentKey === lastKey) return
  lastSearched.value.status = currentKey
  handleSearch()
}

/**
 * 紧急程度表头筛选失焦：无值时收起下拉，有值保留展开
 */
function handleLevelFilterBlur(): void {
  if (query.value.level == null) {
    searchFlag.value.level = false
  }
  commitLevelSearch()
}

/**
 * 状态表头筛选失焦：无值（多选空集合）时收起下拉，有值保留展开
 */
function handleStatusFilterBlur(): void {
  const statusList = query.value.statusList
  const hasValue = props.statusMultiple
      ? !!(statusList && statusList.length > 0)
      : query.value.status != null
  if (!hasValue) {
    searchFlag.value.status = false
  }
  commitStatusSearch()
}

/**
 * 点击表格行交给使用方处理
 * @param row 行数据
 */
function handleRowClick(row: FlowInstanceResult | FlowInstanceCopyResult): void {
  emit('rowClick', row)
}

defineExpose({
  /**
   * 分页与筛选条件，使用方写入外部条件后调用 reload
   */
  query,
  /**
   * 按当前条件重新查询列表
   */
  reload: handleGetList
})
</script>

<style scoped lang="scss">
// 表格吃满剩余高度，分页保持内容高度
.flow-table {
  display: flex;
  flex-direction: column;
  min-height: 0;
  height: 100%;

  :deep(.el-table) {
    flex: 1 1 0;
    min-height: 0;
  }
}

:deep(.el-table__row) {
  cursor: pointer;
}

// 表头内嵌筛选：点击图标展开下拉，点击外部失焦收起
.header-filter {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: $spacing-xs;

  .header-search {
    width: 160px;
  }

  .header-search-no {
    width: 120px;
  }

  .header-select {
    width: 100px;
  }
}
</style>
