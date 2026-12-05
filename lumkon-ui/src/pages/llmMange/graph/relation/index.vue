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
          <div class="page-header-title">
            <el-icon class="page-header-icon"><Share /></el-icon>
            {{ graphName || '知识图谱关系' }}
          </div>
          <div class="page-header-subtitle">浏览与维护当前图谱的实体关系</div>
        </div>
      </div>
      <div class="page-header-right">
        <el-button
            v-hasPermi="['kg:relation:create']"
            type="primary"
            @click="handleOpenCreateForm"
        >
          <el-icon><Plus /></el-icon>新建关系
        </el-button>
      </div>
    </div>
    <!--关系列表-->
    <div>
      <el-table
          height="calc(100vh - 235px)"
          :data="relationList"
          highlight-current-row
          @sort-change="handleSortChange"
          :header-cell-style="handleHeaderCellClass"
      >
        <el-table-column
            prop="id"
            label="编号"
            width="80"
            align="center"
        />
        <el-table-column
            prop="graphName"
            label="所属图谱"
            min-width="150"
            align="center"
            show-overflow-tooltip
        />
        <el-table-column
            prop="headEntityName"
            label="头实体"
            min-width="150"
            align="center"
            show-overflow-tooltip
        />
        <el-table-column
            prop="tailEntityName"
            label="尾实体"
            min-width="150"
            align="center"
            show-overflow-tooltip
        />
        <el-table-column
            prop="relationType"
            label="关系类型"
            min-width="260"
            align="center"
        >
          <template #header>
            <div class="header-filter">
              <span>关系类型</span>
              <el-input
                  v-if="searchVisible.relationType"
                  ref="typeInputRef"
                  v-model="query.relationType"
                  class="header-search"
                  size="small"
                  clearable
                  placeholder="检索"
                  @clear="commitTypeSearch"
                  @keyup.enter="commitTypeSearch"
                  @blur="handleTypeBlur"
                  @keyup.esc="searchVisible.relationType = false"
              />
              <el-button
                  v-else
                  link
                  :icon="Search"
                  title="关系类型检索"
                  @click.stop="toggleTypeSearch"
              />
            </div>
          </template>
        </el-table-column>
        <el-table-column
            prop="weight"
            label="关系权重"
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
                    label="已启用"
                    :value="1"
                />
                <el-option
                    label="已停用"
                    :value="0"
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
            label="创建人"
            width="110"
            align="center"
        />
        <el-table-column
            prop="createdDt"
            label="创建时间"
            width="160"
            align="center"
        />
        <el-table-column
            fixed="right"
            label="操作"
            width="150"
            align="center"
        >
          <template #default="scope">
            <el-button
                v-hasPermi="['kg:relation:update']"
                type="success"
                text
                @click="handleOpenUpdateForm(scope.row)"
            >
              <el-icon><Edit /></el-icon>
              <span style="font-size: 12px; font-weight: 400">修改</span>
            </el-button>
            <el-button
                v-hasPermi="['kg:relation:delete']"
                type="danger"
                text
                @click="handleDelete(scope.row.id)"
            >
              <el-icon><Delete /></el-icon>
              <span style="font-size: 12px; font-weight: 400">删除</span>
            </el-button>
          </template>
        </el-table-column>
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
    <!--关系表单-->
    <el-drawer
        v-model="formVisible"
        :title="formTitle"
        direction="ltr"
        size="30%"
        :before-close="handleCloseForm"
        :close-on-click-modal="false"
        destroy-on-close
    >
      <el-form
          :model="form"
          label-width="auto"
          :rules="formRules"
          ref="formRef"
      >
        <el-form-item
            label="头实体"
            prop="headEntityId"
        >
          <el-select
              v-model="form.headEntityId"
              placeholder="请选择头实体"
              style="width: 100%"
              filterable
          >
            <el-option
                v-for="item in entityOptions"
                :key="item.id"
                :label="item.name"
                :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item
            label="尾实体"
            prop="tailEntityId"
        >
          <el-select
              v-model="form.tailEntityId"
              placeholder="请选择尾实体"
              style="width: 100%"
              filterable
          >
            <el-option
                v-for="item in entityOptions"
                :key="item.id"
                :label="item.name"
                :value="item.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item
            label="关系类型"
            prop="relationType"
        >
          <el-select
              v-model="form.relationType"
              placeholder="请选择关系类型"
              style="width: 100%"
              filterable
          >
            <el-option
                v-for="item in relationTypeOptions"
                :key="item"
                :label="item"
                :value="item"
            />
          </el-select>
        </el-form-item>
        <el-form-item
            label="关系权重"
            prop="weight"
        >
          <el-input-number
              v-model="form.weight"
              :min="0"
              :max="999999"
              :step="0.01"
              :precision="2"
              controls-position="right"
              style="width: 100%"
          />
        </el-form-item>
        <el-form-item
            label="状态"
            prop="status"
        >
          <el-switch
              v-model="form.status"
              :active-value="1"
              :inactive-value="-1"
              active-text="已启用"
              inactive-text="已停用"
              inline-prompt
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="drawer-footer">
          <el-button
              type="primary"
              @click="handleSubmitForm"
          >保存</el-button>
          <el-button @click="handleCloseForm">取消</el-button>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { nextTick, ref } from 'vue';
import type { CSSProperties } from 'vue';
import { useRoute, onBeforeRouteUpdate, useRouter } from 'vue-router';
import type { RouteLocationNormalized } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import type { FormInstance, FormRules, InputInstance } from 'element-plus';
import { Search, ArrowLeft } from '@element-plus/icons-vue';
import {
  pageRelationListAPI,
  createRelationAPI,
  updateRelationAPI,
  deleteRelationAPI,
  type KgRelationPageQuery,
  type KgRelationRow,
  type KgRelationSaveParams
} from '@/api/kg/relation';
import { pageEntityListAPI, type KgEntityRow } from '@/api/kg/entity';
import { queryGraphDetailAPI } from '@/api/kg/graph';
import { isOk } from '@/types/api';
import { tryParseAs } from '@/utils/json';

type RelationQuery = KgRelationPageQuery & {
  /**
   * 排序条件，键为列名值为 asc 或 desc，BaseQuery 通用字段
   */
  sorts: Record<string, string | null>;
};

interface RelationForm {
  /**
   * 关系id，修改时有值
   */
  id?: number;

  /**
   * 图谱id
   */
  graphId?: number;

  /**
   * 头实体id
   */
  headEntityId?: number;

  /**
   * 尾实体id
   */
  tailEntityId?: number;

  /**
   * 关系类型
   */
  relationType: string;

  /**
   * 关系权重
   */
  weight: number;

  /**
   * 状态，1有效 0无效
   */
  status: number;
}

interface HeaderCellData {
  /**
   * 列对象，仅消费 property 与 order
   */
  column: { property?: string; order?: string | null };
}

const route = useRoute();
const router = useRouter();

// 查询条件
const query = ref<RelationQuery>({
  pageNo: 1,
  pageSize: 30,
  graphId: route.query.graphId ? Number(route.query.graphId) : undefined,
  relationType: undefined,
  status: undefined,
  sorts: {},
});
const total = ref<number>(0);
const pageSizes = [30, 50, 100];
const relationList = ref<KgRelationRow[]>([]);
const searchVisible = ref({ relationType: false, status: false });
const typeInputRef = ref<InputInstance | null>(null);
const lastSearched = ref<{ relationType: string | undefined | null; status: number | undefined | null }>({
  relationType: null,
  status: null
});

// 表单
const formVisible = ref<boolean>(false);
const formTitle = ref<string>('');
const formRef = ref<FormInstance | null>(null);

/**
 * 获取表单默认值
 */
function getDefaultFormData(): RelationForm {
  return {
    id: undefined,
    graphId: query.value.graphId,
    headEntityId: undefined,
    tailEntityId: undefined,
    relationType: '',
    weight: 1.00,
    status: 1,
  };
}
const form = ref<RelationForm>(getDefaultFormData());

const formRules: FormRules<RelationForm> = {
  headEntityId: [
    { required: true, message: '请选择头实体', trigger: 'change' },
  ],
  tailEntityId: [
    { required: true, message: '请选择尾实体', trigger: 'change' },
  ],
  relationType: [
    { required: true, message: '请选择关系类型', trigger: 'change' },
  ],
};

// 实体选项（基于当前 graphId 加载）
// 选项行 id 由后端列表接口必返，收窄为必填以对齐 el-option value 约束
type WithId<T> = T & { id: number };
const entityOptions = ref<WithId<KgEntityRow>[]>([]);
// 关系类型选项（基于当前 graphId 从图谱详情中加载）
const relationTypeOptions = ref<string[]>([]);
// 当前图谱名称（头部标题展示）
const graphName = ref<string>('');

/**
 * 解析 schema 字符串为类型名数组
 * @param schemaStr 图谱 schema JSON 串
 * @returns 类型名列表，非法内容返回空数组
 */
function parseSchema(schemaStr: string | undefined): string[] {
  if (!schemaStr) return [];
  const parsed = tryParseAs<unknown>(schemaStr);
  // tryParseAs 返回 unknown，确认数组后按 schema 约定结构断言为类型名数组
  return Array.isArray(parsed) ? parsed as string[] : [];
}

/**
 * 按当前 graphId 加载图谱详情，解析关系类型选项
 */
function loadGraphSchema(): void {
  if (!query.value.graphId) {
    relationTypeOptions.value = [];
    graphName.value = '';
    return;
  }
  queryGraphDetailAPI({ id: query.value.graphId }).then(res => {
    if (!isOk(res) || !res.data) return
    graphName.value = res.data.name || '';
    relationTypeOptions.value = parseSchema(res.data.relationTypes);
  });
}

/**
 * 按当前 graphId 加载实体选项列表
 */
function loadEntityOptions(): void {
  if (!query.value.graphId) {
    entityOptions.value = [];
    return;
  }
  pageEntityListAPI({ page: false, graphId: query.value.graphId }).then(res => {
    if (!isOk(res) || !res.data) return
    // 列表行后端必返主键，DTO 基类声明可空，断言 WithId 保证取值非空
    entityOptions.value = (res.data.rows || []) as WithId<KgEntityRow>[];
  });
}

handleGetRelationList();
loadGraphSchema();

/**
 * 返回上一页
 */
function handleBack() {
  router.back();
}

/**
 * 监听路由 graphId 变化（从图谱卡片跳转过来时会触发），同步查询条件与表单默认值
 */
onBeforeRouteUpdate((to: RouteLocationNormalized) => {
  const gid = to.query.graphId ? Number(to.query.graphId) : undefined;
  query.value.graphId = gid;
  form.value.graphId = gid;
  query.value.pageNo = 1;
  handleGetRelationList();
  loadEntityOptions();
  loadGraphSchema();
});

/**
 * 查询关系列表
 */
function handleGetRelationList(): void {
  pageRelationListAPI(query.value).then(res => {
    if (!isOk(res)) return;
    relationList.value = res.data.rows || [];
    total.value = res.data.total;
  });
}

/**
 * 展开关系类型检索并聚焦
 */
function toggleTypeSearch(): void {
  searchVisible.value.relationType = true;
  nextTick(() => typeInputRef.value?.focus());
}

/**
 * 表头检索回到第一页查询，分页回调保持原页码加载
 */
function handleSearch(): void {
  query.value.pageNo = 1;
  handleGetRelationList();
}

/**
 * 提交关系类型检索：值未变化时跳过，避免回车与失焦重复请求
 */
function commitTypeSearch(): void {
  if (query.value.relationType === lastSearched.value.relationType) return;
  lastSearched.value.relationType = query.value.relationType;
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
 * 关系类型检索失焦：无值收起控件，有值保留展开
 */
function handleTypeBlur(): void {
  if (!query.value.relationType) {
    searchVisible.value.relationType = false;
  }
  commitTypeSearch();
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
 * 分页查询更改数量
 * @param pageSize 每页数量
 */
function handlePageChangeSize(pageSize: number): void {
  query.value.pageSize = pageSize;
  handleGetRelationList();
}

/**
 * 分页查询更改页码
 * @param pageNo 页码
 */
function handlePageChangeNo(pageNo: number): void {
  query.value.pageNo = pageNo;
  handleGetRelationList();
}

/**
 * 多选排序表头样式
 * @param data 表头单元格数据
 * @returns 单元格样式，仅改列状态不附加样式
 */
function handleHeaderCellClass(data: HeaderCellData): CSSProperties {
  const property = data.column.property;
  const order = property ? query.value.sorts[property] : undefined;
  if (order === 'asc') {
    data.column.order = 'ascending';
  } else if (order === 'desc') {
    data.column.order = 'descending';
  } else {
    data.column.order = null;
  }
  return {};
}

/**
 * 处理排序
 * @param param0 排序事件，仅消费 prop 与 order，清空排序时 prop 为 null
 */
function handleSortChange({ prop, order }: { prop?: string | null; order?: string | null }): void {
  const key = prop || '';
  if (order === 'ascending') {
    query.value.sorts[key] = 'asc';
  } else if (order === 'descending') {
    query.value.sorts[key] = 'desc';
  } else {
    query.value.sorts[key] = null;
  }
  handleGetRelationList();
}

/**
 * 打开新建表单
 */
function handleOpenCreateForm(): void {
  Object.assign(form.value, getDefaultFormData());
  loadEntityOptions();
  formTitle.value = '新建关系';
  formVisible.value = true;
}

/**
 * 打开修改表单
 * @param row 关系行数据
 */
function handleOpenUpdateForm(row: KgRelationRow): void {
  Object.assign(form.value, getDefaultFormData(), row);
  loadEntityOptions();
  formTitle.value = '修改关系';
  formVisible.value = true;
}

/**
 * 关闭表单
 */
function handleCloseForm(): void {
  Object.assign(form.value, getDefaultFormData());
  entityOptions.value = [];
  formTitle.value = '';
  formVisible.value = false;
}

/**
 * 提交表单
 */
function handleSubmitForm(): void {
  formRef.value?.validate(valid => {
    if (!valid) return;
    const data: KgRelationSaveParams = {
      id: form.value.id,
      graphId: form.value.graphId,
      headEntityId: form.value.headEntityId,
      tailEntityId: form.value.tailEntityId,
      relationType: form.value.relationType,
      weight: form.value.weight,
      status: form.value.status,
    };
    if (!data.id) {
      createRelationAPI(data).then(res => {
        if (!isOk(res)) return;
        ElMessage.success('创建成功');
        handleCloseForm();
        handleGetRelationList();
      });
    } else {
      updateRelationAPI(data).then(res => {
        if (!isOk(res)) return;
        ElMessage.success('修改成功');
        handleCloseForm();
        handleGetRelationList();
      });
    }
  });
}

/**
 * 删除关系
 * @param id 关系id
 */
function handleDelete(id: number): void {
  ElMessageBox.confirm('是否确定删除此条关系?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(() => {
    deleteRelationAPI({ id }).then(res => {
      if (!isOk(res)) return;
      ElMessage.success('删除成功');
      handleGetRelationList();
    });
  }).catch(() => {});
}
</script>

<style scoped lang="scss">
.drawer-footer {
  padding: 0 16px;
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
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  font-size: 20px;
  font-weight: 700;
  color: $color-text-primary;
}

.page-header-icon {
  font-size: 22px;
  color: $color-primary;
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

.header-filter {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: $spacing-xs;

  .header-search {
    width: 180px;
  }

  .header-select {
    width: 100px;
  }
}
</style>
