<template>
  <div class="app-container">
    <!-- 顶部头部 -->
    <div class="flow-header">
      <div class="flow-header-left">
        <div class="flow-header-title">
          流程模板
        </div>
        <div class="flow-header-subtitle">管理可发起的流程模板，维护表单、流程图与启停状态</div>
      </div>
      <div class="flow-header-right">
        <el-input
            v-model="keyword"
            placeholder="搜索流程模板名称"
            clearable
            :prefix-icon="Search"
            style="width: 300px"
        />
        <el-button
            v-hasPermi="['flow:template:create']"
            type="primary"
            @click="handleOpenCreateForm"
        >
          <el-icon><Plus /></el-icon>新增流程模板
        </el-button>
      </div>
    </div>

    <!-- 流程模板卡片网格 -->
    <div
        class="flow-grid info-card-grid"
        v-if="templateList.length"
    >
      <info-card
          v-for="item in templateList"
          :key="item.id"
          :icon="FlowApplication"
          :title="item.name"
          :description="item.remark"
          :tag="cardTag(item)"
          :disabled="item.status !== 1"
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

    <!-- 新增 / 修改 流程模板表单抽屉 -->
    <el-drawer
        v-model="templateFormVisible"
        :title="templateFormTitle"
        direction="ltr"
        size="30%"
        :before-close="handleCloseTemplateForm"
        :close-on-click-modal="false"
    >
      <el-form
          :model="templateForm"
          label-width="auto"
          :rules="templateFormRules"
          ref="templateFormRef"
      >
        <el-form-item
            label="名称"
            prop="name"
        >
          <el-input
              v-model="templateForm.name"
              placeholder="请输入名称"
          />
        </el-form-item>
        <el-form-item
            label="表单"
            prop="formId"
        >
          <el-select
              v-model="templateForm.formId"
              placeholder="请选择流程表单"
              style="width: 100%"
          >
            <el-option
                v-for="item in formOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item
            label="类型"
            prop="type"
        >
          <el-select
              v-model="templateForm.type"
              placeholder="请选择流程类型"
              style="width: 100%"
          >
            <el-option
                v-for="item in typeOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item
            label="状态"
            prop="status"
        >
          <el-switch
              v-model="templateForm.status"
              :active-value="1"
              :inactive-value="-1"
              active-text="已开启"
              inactive-text="已停用"
              inline-prompt
          />
        </el-form-item>
        <el-form-item
            label="备注"
            prop="remark"
        >
          <el-input
              v-model="templateForm.remark"
              type="textarea"
              placeholder="请输入备注"
              :rows="3"
          />
        </el-form-item>
      </el-form>
      <form-tip
          :tips="[
            '已开启：流程模板可用，可发起新的流程实例；',
            '已停用：流程模板停用，无法发起新的流程实例，已有实例不受影响；'
          ]"
          :warn-tips="['仅状态为「已停用」的流程模板可被删除，请谨慎操作。']"
      />
      <template #footer>
        <div class="drawer-footer">
          <el-button
              type="primary"
              @click="handleSubmitTemplateDrawer"
          >保存</el-button>
          <el-button @click="handleCloseTemplateForm">取消</el-button>
        </div>
      </template>
    </el-drawer>

    <!--流程模板版本列表-->
    <el-drawer
        v-model="versionVisible"
        title="流程版本"
        direction="ltr"
        size="30%"
        :close-on-click-modal="false"
    >
      <el-table
          :data="versionList"
          height="calc(100vh - 130px)"
      >
        <el-table-column
            prop="id"
            label="编号"
            align="center"
        />
        <el-table-column
            prop="revNum"
            label="版本号"
            align="center"
        />
        <el-table-column
            prop="createdByName"
            label="创建人"
            align="center"
        />
        <el-table-column
            prop="createdDt"
            label="创建时间"
            align="center"
            width="160"
        />
        <el-table-column
            fixed="right"
            label="操作"
            width="100"
            align="center"
        >
          <template #default="scope">
            <el-button
                v-hasPermi="['flow:templateVersion:create']"
                type="primary"
                link
                @click="handleDesignerVersion(scope.row)"
            >
              <el-icon><EditPen /></el-icon>设计
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
          :current-page="versionQuery.pageNo"
          :page-size="versionQuery.pageSize"
          :page-sizes="versionPageSizes"
          :background="true"
          layout="total, sizes, prev, next"
          :total="versionTotal"
          @size-change="handleVersionPageSize"
          @current-change="handleVersionPageNo"
      />
    </el-drawer>

    </div>
</template>

<script setup lang="ts">
import {ref, watch, onMounted, onBeforeUnmount} from 'vue';
import {
  pageTemplateListAPI,
  createTemplateAPI,
  updateTemplateAPI,
  queryTemplateDetailAPI,
  deleteTemplateAPI,
  type FlowTemplateResult,
  type FlowTemplateQuery,
  type FlowTemplateSaveParams
} from '@/api/flow/template';
import { queryFormListAPI } from '@/api/form/form';
import {
  pageTemplateVersionListAPI,
  type FlowTemplateVersionResult,
  type FlowTemplateVersionPageQuery
} from '@/api/flow/templateVersion';
import { ElMessage, ElMessageBox } from 'element-plus';
import type { FormInstance, FormRules } from 'element-plus';
import { Search, Plus } from '@element-plus/icons-vue';
import { isOk } from '@/types/api';
import InfoCard from '@/components/InfoCard/index.vue';
import FormTip from '@/components/FormTip/index.vue';
import { useRouter } from 'vue-router';
import FlowApplication from "@/assets/icons/flowApplication.vue";

const router = useRouter();

const templateList = ref<FlowTemplateResult[]>([]);
const total = ref<number>(0);
const pageSizes = [10, 30, 50];
const keyword = ref<string>('');
// 分页查询条件
const query = ref({
  pageNo: 1,
  pageSize: 10,
});

// 新增/修改模板表单
const templateFormVisible = ref<boolean>(false);
const templateFormTitle = ref<string>('');
const templateFormRef = ref<FormInstance | null>(null);

// 流程模板版本列表
const versionVisible = ref<boolean>(false);
const versionList = ref<FlowTemplateVersionResult[]>([]);
const versionTotal = ref<number>(0);
const versionPageSizes = [10, 30, 50];
const versionQuery = ref<FlowTemplateVersionPageQuery>({
  templateId: 0,
  pageNo: 1,
  pageSize: 10,
});
const templateForm = ref(createEmptyTemplateForm());
const templateFormRules: FormRules = {
  name: [{ required: true, trigger: 'blur', message: '请输入名称' }],
  formId: [{ required: true, trigger: 'change', message: '请选择流程表单' }],
  type: [{ required: true, trigger: 'change', message: '请选择流程类型' }],
  status: [{ required: true, trigger: 'change', message: '请选择状态' }],
};

const typeOptions = [
  { label: '普通流程', value: 1 },
  { label: '知识库归档流程', value: 2 },
];

const formOptions = ref<{ label: string | undefined; value: number }[]>([]);

let searchTimer: ReturnType<typeof setTimeout> | undefined;

onMounted(() => {
  loadTemplateList();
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
 * 构造空模板表单
 */
function createEmptyTemplateForm(): FlowTemplateSaveParams {
  return {
    id: undefined,
    name: undefined,
    formId: undefined,
    type: 1,
    status: 1,
    remark: undefined,
  };
}

/**
 * 分页查询流程模板列表，携带名称关键字
 */
function loadTemplateList(): void {
  const params: FlowTemplateQuery = {
    pageNo: query.value.pageNo,
    pageSize: query.value.pageSize,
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
 * 流程模板卡片右上角版本标签
 * @param item 流程模板
 * @returns 标签配置，无版本返回 null
 */
function cardTag(item: FlowTemplateResult): { type: 'info'; text: string; title: string } | null {
  if (!item.revNum) {
    return null;
  }
  return {
    type: 'info',
    text: 'v' + item.revNum,
    title: '版本 ' + item.revNum
  };
}

/**
 * 流程模板卡片操作
 * @param item 流程模板
 */
function cardActions(item: FlowTemplateResult): { key: string; label: string; icon: string; perms?: string[]; onClick: () => void }[] {
  return [
    { key: 'edit', label: '修改', icon: 'Edit',perms: ['flow:template:update'],onClick: () => handleOpenUpdateForm(item) },
    { key: 'delete', label: '删除', icon: 'Delete',perms: ['flow:template:delete'],onClick: () => handleDelete(item) },
    { key: 'designer', label: '设计', icon: 'SetUp', perms: ['flow:templateVersion:create'], onClick: () => handleOpenDesigner(item) },
    { key: 'version', label: '版本', icon: 'Tickets', perms: ['flow:templateVersion:query'], onClick: () => handleOpenVersionList(item) },
    { key: 'instance', label: '实例', icon: 'Files', perms: ['flow:instance:query'], onClick: () => handleOpenInstance(item) },
  ];
}

/**
 * 加载流程表单选项
 */
function loadTemplateFormOptions(): void {
  queryFormListAPI({ type: 2, page: false }).then(res => {
    if (isOk(res) && res.data !== undefined) {
      // 表单主键恒有值，过滤空 id 后供下拉取值
      formOptions.value = res.data
          .filter(item => item.id !== undefined)
          .map(item => ({
            label: item.name,
            value: item.id as number
          }));
    }
  });
}

/**
 * 打开新建模板表单
 */
function handleOpenCreateForm(): void {
  loadTemplateFormOptions();
  templateForm.value = createEmptyTemplateForm();
  templateFormTitle.value = '新建流程模板';
  templateFormVisible.value = true;
}

/**
 * 打开修改模板表单，先拉详情回填
 * @param item
 */
function handleOpenUpdateForm(item: FlowTemplateResult): void {
  queryTemplateDetailAPI({ id: item.id }).then(res1 => {
    if (isOk(res1) && res1.data) {
      const d = res1.data;
      loadTemplateFormOptions();
      templateForm.value = {
        id: d.id,
        name: d.name,
        formId: d.formId,
        type: d.type,
        status: d.status,
        remark: d.remark,
      };
      templateFormTitle.value = '修改流程模板';
      templateFormVisible.value = true;
    }
  });
}

/**
 * 关闭模板表单
 */
function handleCloseTemplateForm(): void {
  templateForm.value = createEmptyTemplateForm();
  if (templateFormRef.value) {
    templateFormRef.value.clearValidate();
  }
  templateFormTitle.value = '';
  templateFormVisible.value = false;
}

/**
 * 提交模板抽屉（新增 / 修改基本信息）
 */
async function handleSubmitTemplateDrawer(): Promise<void> {
  const valid = await templateFormRef.value?.validate().catch(() => false);
  if (!valid) {
    return;
  }
  const data = {
    id: templateForm.value.id,
    name: templateForm.value.name,
    formId: templateForm.value.formId,
    type: templateForm.value.type,
    status: templateForm.value.status,
    remark: templateForm.value.remark,
  };
  if (!data.id) {
    createTemplateAPI(data).then(res => {
      if (!isOk(res)) return;
      ElMessage.success('流程模板创建成功');
      handleCloseTemplateForm();
      loadTemplateList();
    });
  } else {
    updateTemplateAPI(data).then(res => {
      if (!isOk(res)) return;
      ElMessage.success('流程模板修改成功');
      handleCloseTemplateForm();
      loadTemplateList();
    });
  }
}

/**
 * 查看该流程模板的运行实例
 * @param item
 */
function handleOpenInstance(item: FlowTemplateResult): void {
  router.push({ path: '/bus/flowInstance', query: { templateId: item.id } });
}

/**
 * 打开流程模板版本列表
 * @param item 流程模板
 */
function handleOpenVersionList(item: FlowTemplateResult): void {
  if (item.id === undefined) {
    return;
  }
  versionQuery.value = { templateId: item.id, pageNo: 1, pageSize: 10 };
  loadVersionList();
}

/**
 * 查询流程模板版本列表
 */
function loadVersionList(): void {
  pageTemplateVersionListAPI(versionQuery.value).then(res => {
    if (!isOk(res) || !res.data) return;
    versionList.value = res.data.rows || [];
    versionTotal.value = res.data.total;
    versionVisible.value = true;
  });
}

/**
 * 版本列表每页数量变化
 * @param pageSize 每页数量
 */
function handleVersionPageSize(pageSize: number): void {
  versionQuery.value.pageSize = pageSize;
  versionQuery.value.pageNo = 1;
  loadVersionList();
}

/**
 * 版本列表页码变化
 * @param pageNo 页码
 */
function handleVersionPageNo(pageNo: number): void {
  versionQuery.value.pageNo = pageNo;
  loadVersionList();
}

/**
 * 打开指定版本的设计器
 * @param row 版本行
 */
function handleDesignerVersion(row: FlowTemplateVersionResult): void {
  if (row.id === undefined) {
    return;
  }
  window.open('/flow/designer/' + versionQuery.value.templateId + '/' + row.id);
}

/**
 * 打开流程设计器（编辑模板，新开窗口）
 * @param item
 */
function handleOpenDesigner(item: FlowTemplateResult): void {
  window.open('/flow/designer/' + item.id);
}

/**
 * 删除流程模板
 * @param item
 */
function handleDelete(item: FlowTemplateResult): void {
  ElMessageBox.confirm('是否确定删除此条流程模板?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(() => {
    deleteTemplateAPI({ id: item.id }).then(res => {
      if (!isOk(res)) return;
      ElMessage.success('删除流程模板成功');
      if (templateList.value.length === 1 && query.value.pageNo > 1) {
        query.value.pageNo -= 1;
      }
      loadTemplateList();
    });
  }).catch(() => {});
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
  height: calc(100vh - #{$nav-height} - 175px);
  overflow-y: auto;
  padding-top: 6px;
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: $spacing-lg;
  align-content: start;
}

.empty-grid {
  height: calc(100vh - #{$nav-height} - 175px);
}

.drawer-footer {
  padding: 0 $spacing-md;
}
</style>
