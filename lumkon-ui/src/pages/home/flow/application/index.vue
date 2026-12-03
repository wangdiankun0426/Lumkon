<template>
  <div class="app-container">
    <!-- 顶部头部 -->
    <div class="flow-header">
      <div class="flow-header-left">
        <div class="flow-header-title">
          流程申请
        </div>
        <div class="flow-header-subtitle">浏览流程模板并发起新流程</div>
      </div>
      <div class="flow-header-right">
        <el-input
            v-model="keyword"
            placeholder="搜索流程模板名称"
            clearable
            :prefix-icon="Search"
            style="width: 300px"
        />
      </div>
    </div>

    <!-- 流程模板卡片网格 -->
    <div
        class="flow-grid"
        v-if="templateList.length"
    >
      <info-card
          v-for="item in templateList"
          :key="item.id"
          :icon="FlowApplication"
          :title="item.name"
          :description="item.remark"
          :actions="cardActions(item)"
      />
    </div>
    <!-- 空状态 -->
    <el-empty
        class="empty-grid"
        v-else
        :description="keyword ? '未找到匹配的流程模板' : '暂无流程模板'"
        :image-size="120"
    />

    <!-- 分页 -->
    <el-pagination
        :current-page="query.pageNo"
        :page-size="query.pageSize"
        :page-sizes="pageSizes"
        :background="true"
        layout="total, sizes, prev, pager, next, jumper"
        :total="total"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
    />

    <!-- 流程发起抽屉 -->
    <flow-detail-drawer
        ref="detailDrawerRef"
        :visible="flowFormVisible"
        v-model:name="flowForm.name"
        v-model:description="flowForm.description"
        v-model:level="flowForm.level"
        :created-by-name="userInfo.name"
        :dept-name="userInfo.deptName"
        title="发起流程"
        :formJson="formJson"
        :bpmJson="bpmJson"
        :type="1"
        @close="handleCloseFlowForm"
    >
      <template #footer>
        <div class="drawer-footer">
          <el-button @click="handleSubmitFlow">发起流程</el-button>
          <el-button @click="handleCloseFlowForm">关闭</el-button>
        </div>
      </template>
    </flow-detail-drawer>
  </div>
</template>

<script setup lang="ts">
import {ref, watch, onMounted, onBeforeUnmount, computed} from 'vue';
import {
  pageTemplateListAPI,
  showTemplateDetailAPI,
  favoriteTemplateAPI,
  unfavoriteTemplateAPI,
  type FlowTemplateResult,
  type FlowTemplateQuery,
} from '@/api/flow/template';
import { createFlowInstanceAPI, type FlowInstanceCreateParams, type FlowInstanceValueParams } from '@/api/flow/instance';
import { ElMessage } from 'element-plus';
import { Search } from '@element-plus/icons-vue';
import { isOk } from '@/types/api';
import FlowDetailDrawer from '@/components/FlowDetailDrawer/index.vue';
import InfoCard from '@/components/InfoCard/index.vue';
import { useGetter } from '@/store/typed';
import { useRoute } from 'vue-router';
import FlowApplication from "@/assets/icons/flowApplication.vue";
import { collectFormValues, validateFormValues, type FormSchema } from '@/views/formDesigner/formSchema';
import { parseAs } from '@/utils/json';
import type { UserInfo } from '@/types/user';

const route = useRoute();

const userInfoGetter = useGetter('user/getUserInfo');
// 未登录时按空对象兜底，模板直接读字段
const userInfo = computed<Partial<UserInfo>>(() => userInfoGetter.value ?? {});

/**
 * 流程发起表单状态，字段形状对齐 FlowInstanceCreateParams
 */
interface FlowFormState {
  /**
   * 流程模板id
   */
  templateId?: number;

  /**
   * 模板版本id
   */
  templateRevId?: number;

  /**
   * 表单id
   */
  formId?: number;

  /**
   * 表单版本id
   */
  formRevId?: number;

  /**
   * flowable 流程定义key
   */
  processId?: string;

  /**
   * 实例名称
   */
  name?: string;

  /**
   * 实例描述
   */
  description?: string;

  /**
   * 紧急程度，1一般 2重要 3紧急
   */
  level: number;

  /**
   * 表单值列表
   */
  values?: FlowInstanceValueParams[];
}

/**
 * FlowDetailDrawer 暴露方法的最小契约
 */
interface FlowDrawerExpose {
  /**
   * 校验标题必填
   */
  validateTitle: () => Promise<boolean>;
}

// 空表单Schema占位，与关闭态一致
const EMPTY_FORM_SCHEMA: FormSchema = { formConfig: {}, widgetList: [] };

const templateList = ref<FlowTemplateResult[]>([]);
const total = ref<number>(0);
const pageSizes = [10, 30, 50];
const keyword = ref<string>('');
// 分页查询条件
const query = ref({
  pageNo: 1,
  pageSize: 10,
});

// 流程发起抽屉相关
const flowFormVisible = ref<boolean>(false);
const formJson = ref<FormSchema>(EMPTY_FORM_SCHEMA);
const bpmJson = ref<Record<string, unknown>>({});
const detailDrawerRef = ref<FlowDrawerExpose | null>(null);
const flowForm = ref<FlowFormState>(createEmptyFlowForm());

let searchTimer: ReturnType<typeof setTimeout> | undefined;

onMounted(() => {
  loadTemplateList();
  const templateId = route.query.templateId;
  if (templateId) {
    handleOpenTemplate(Number(templateId));
  }
});

onBeforeUnmount(() => {
  if (searchTimer) {
    clearTimeout(searchTimer);
  }
});

/**
 * 名称搜索防抖，300ms 后回到第一页并重新查询
 */
watch(keyword, () => {
  if (searchTimer) {
    clearTimeout(searchTimer);
  }
  searchTimer = setTimeout(() => {
    query.value.pageNo = 1;
    loadTemplateList();
  }, 300);
});

/**
 * 构造空流程发起表单
 */
function createEmptyFlowForm(): FlowFormState {
  return {
    templateId: undefined,
    templateRevId: undefined,
    formId: undefined,
    formRevId: undefined,
    processId: undefined,
    name: undefined,
    description: undefined,
    level: 1,
  };
}

/**
 * 分页查询流程模板列表，携带名称关键字
 */
function loadTemplateList(): void {
  const params: FlowTemplateQuery = {
    pageNo: query.value.pageNo,
    pageSize: query.value.pageSize,
    status: 1,
  }
  if (keyword.value) {
    params.name = keyword.value;
  }
  pageTemplateListAPI(params).then(res => {
    if (isOk(res) && res.data) {
      templateList.value = res.data.rows || [];
      total.value = res.data.total || 0;
    }
  });
}

/**
 * 切换每页条数，回到第一页重新查询
 * @param size
 */
function handleSizeChange(size: number): void {
  query.value.pageSize = size;
  query.value.pageNo = 1;
  loadTemplateList();
}

/**
 * 切换页码重新查询
 * @param pageNo
 */
function handleCurrentChange(pageNo: number): void {
  query.value.pageNo = pageNo;
  loadTemplateList();
}

/**
 * 卡片底部工具栏按钮
 * @param item
 */
function cardActions(item: FlowTemplateResult): { key: string; label: string; icon: string; perms?: string[]; onClick: () => void }[] {
  const templateId = item.id;
  const favorited = item.favorite === true;
  const actions: { key: string; label: string; icon: string; perms?: string[]; onClick: () => void }[] = [
    { key: 'apply', label: '申请', icon: 'CirclePlus', perms: ['flow:instance:create'], onClick: () => handleOpenTemplate(item.id) }
  ];
  if (templateId != null) {
    actions.push({
      key: 'favorite',
      label: favorited ? '已收藏' : '收藏',
      icon: favorited ? 'StarFilled' : 'Star',
      onClick: () => handleToggleFavorite(item)
    });
  }
  return actions;
}

/**
 * 切换流程模板收藏状态
 * @param item 流程模板
 */
function handleToggleFavorite(item: FlowTemplateResult): void {
  const templateId = item.id;
  if (templateId == null) {
    return;
  }
  const favorited = item.favorite === true;
  const api = favorited ? unfavoriteTemplateAPI : favoriteTemplateAPI;
  api({ templateId }).then(res => {
    if (!isOk(res)) {
      return;
    }
    item.favorite = !favorited;
    ElMessage.success(favorited ? '已取消收藏' : '收藏成功');
  });
}

/**
 * 打开流程模板发起申请
 * @param id
 */
function handleOpenTemplate(id?: number): void {
  showTemplateDetailAPI({ id }).then(res => {
    if (!isOk(res) || !res.data.formJson || !res.data.bpmJson) {
      return;
    }
    formJson.value = parseAs<FormSchema>(res.data.formJson);
    bpmJson.value = parseAs<Record<string, unknown>>(res.data.bpmJson);
    flowForm.value.templateId = res.data.id;
    flowForm.value.templateRevId = res.data.revId;
    flowForm.value.formId = res.data.formId;
    flowForm.value.formRevId = res.data.formRevId;
    flowForm.value.processId = res.data.processId;
    flowForm.value.name = res.data.name;
    flowFormVisible.value = true;
  }).catch(() => {});
}

/**
 * 提交流程
 */
async function handleSubmitFlow(): Promise<void> {
  const titleValid = await detailDrawerRef.value?.validateTitle();
  if (!titleValid) {
    return;
  }
  const validation = validateFormValues(formJson.value, '发起');
  if (!validation.valid) {
    ElMessage.warning(validation.message);
    return;
  }
  // 字段值形状由后端绑定，采集点单点转换
  flowForm.value.values = collectFormValues(formJson.value) as FlowInstanceValueParams[];
  // 抽屉打开即已填充必填字段，提交处单点断言
  createFlowInstanceAPI(flowForm.value as FlowInstanceCreateParams).then(res => {
    if (!isOk(res)) {
      return;
    }
    ElMessage.success('流程发起成功');
    handleCloseFlowForm();
  });
}

/**
 * 关闭流程发起表单
 */
function handleCloseFlowForm(): void {
  formJson.value = EMPTY_FORM_SCHEMA;
  bpmJson.value = {};
  flowForm.value = createEmptyFlowForm();
  flowFormVisible.value = false;
}

</script>

<style scoped lang="scss">
.flow-header {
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

.flow-header-left {
  display: flex;
  flex-direction: column;
  gap: $spacing-xs;
}

.flow-header-title {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  font-size: 20px;
  font-weight: 700;
  color: $color-text-primary;
}

.flow-header-subtitle {
  font-size: 13px;
  color: $color-text-secondary;
}

.flow-header-right {
  display: flex;
  align-items: center;
  gap: $spacing-md;
}

.flow-grid {
  height: calc(100vh - #{$nav-height} - 172px);
  overflow-y: auto;
  padding-top: 3px;
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: $spacing-lg;
  align-content: start;
}

.empty-grid {
  height: calc(100vh - #{$nav-height} - 178px);
}

.drawer-footer {
  padding: 0 $spacing-md;
}

</style>
