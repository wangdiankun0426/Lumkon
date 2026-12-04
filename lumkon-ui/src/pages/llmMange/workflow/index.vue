<template>
  <div class="app-container">
    <!--顶部头部-->
    <div class="wf-header">
      <div class="wf-header-left">
        <div class="wf-header-title">
          工作流
        </div>
        <div class="wf-header-subtitle">浏览AI工作流，快速运行或在线编辑</div>
      </div>
      <div class="wf-header-right">
        <el-input
            v-model="keyword"
            placeholder="搜索工作流名称"
            clearable
            :prefix-icon="Search"
            style="width: 300px"
        />
        <el-button
            v-hasPermi="['workflow:def:create']"
            type="primary"
            @click="handleOpenCreateForm"
        >
          <el-icon><Plus /></el-icon>新增工作流
        </el-button>
        <el-button
            v-hasPermi="['workflow:def:create']"
            @click="handleTriggerImport"
        >
          <el-icon><Upload /></el-icon>导入工作流
        </el-button>
        <input
            ref="importInputRef"
            type="file"
            accept=".yaml,.yml"
            class="import-input"
            @change="handleImportFile"
        />
      </div>
    </div>

    <!--卡片网格-->
    <div
        class="wf-grid info-card-grid"
        v-if="workflowList.length"
    >
      <info-card
          v-for="item in workflowList"
          :key="item.id"
          :icon="Workflow"
          :title="item.name"
          :description="item.description"
          :disabled="item.status !== 1"
          :actions="cardActions(item)"
      />
    </div>
    <el-empty
        class="empty-grid"
        v-else
        :description="keyword ? '未找到匹配的工作流' : '暂无工作流'"
        :image-size="120"
    />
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

    <!--新增 / 修改工作流基本信息抽屉-->
    <el-drawer
        v-model="formVisible"
        :title="formTitle"
        direction="ltr"
        size="30%"
        :before-close="handleCloseForm"
        :close-on-click-modal="false"
    >
      <el-form
          :model="form"
          label-width="auto"
          :rules="formRules"
          ref="formRef"
      >
        <el-form-item
            label="名称"
            prop="name"
        >
          <el-input
              v-model="form.name"
              placeholder="请输入工作流名称"
          />
        </el-form-item>
        <el-form-item
            label="描述"
            prop="description"
        >
          <el-input
              v-model="form.description"
              type="textarea"
              :rows="3"
              placeholder="请输入描述"
          />
        </el-form-item>
        <el-form-item
            label="输入表单"
            prop="formId"
        >
          <el-select
              v-model="form.formId"
              placeholder="请选择输入表单"
              clearable
              filterable
              style="width:100%"
          >
            <el-option
                v-for="item in formOptions"
                :key="item.id"
                :label="item.name"
                :value="item.id"
            />
          </el-select>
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
      <form-tip
          :tips="[
            '名称为必填项，用于在工作流列表中标识与检索；',
            '输入表单为可选项，绑定后智能体按字段定义提取结构化参数，无表单时使用原始文本输入；',
            '描述建议写清该工作流的业务用途与适用场景，便于他人识别；',
            '停用的工作流不会出现在可启动列表中，已启动的实例不受影响；',
            '导入 YAML 会新建模板，默认停用且不绑定输入表单，请审查流程后手动启用。'
          ]"
      />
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
import { ref, onMounted, watch, onBeforeUnmount } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import type { FormInstance, FormRules } from 'element-plus';
import {
  pageWorkflowListAPI,
  createWorkflowAPI,
  updateWorkflowAPI,
  deleteWorkflowAPI,
  queryWorkflowDetailAPI,
  exportWorkflowAPI,
  importWorkflowAPI,
  type WfTemplateQuery,
  type WfTemplateResult,
  type WfTemplateSaveParams
} from '@/api/workflow/template';
import { queryFormListAPI, type FormResult } from '@/api/form/form';
import { isOk } from '@/types/api';
import InfoCard from '@/components/InfoCard/index.vue';
import FormTip from '@/components/FormTip/index.vue';
import { Search, Plus } from '@element-plus/icons-vue';
import Workflow from "@/assets/icons/workflow.vue";

interface CardAction {
  /**
   * 动作键
   */
  key: string;

  /**
   * 动作名称
   */
  label: string;

  /**
   * 图标名
   */
  icon: string;

  /**
   * 所需权限
   */
  perms?: string[];

  /**
   * 点击回调
   */
  onClick: () => void;
}

const router = useRouter();
const keyword = ref<string>('');
const workflowList = ref<WfTemplateResult[]>([]);
const total = ref<number>(0);
const pageSizes = [15, 30, 50];
// 分页查询条件
const query = ref<WfTemplateQuery>({
  pageNo: 1,
  pageSize: 15,
});

// 新增/修改表单
const formVisible = ref<boolean>(false);
const formTitle = ref<string>('');
const formRef = ref<FormInstance | null>(null);
const form = ref<WfTemplateSaveParams>(createEmptyForm());
const formRules: FormRules<WfTemplateSaveParams> = {
  name: [{ required: true, trigger: 'blur', message: '请输入工作流名称' }]
};

// 选项行 id 由后端列表接口必返，收窄为必填以对齐 el-option value 约束
type WithId<T> = T & { id: number };
const formOptions = ref<WithId<FormResult>[]>([]);
const importInputRef = ref<HTMLInputElement | null>(null);

let searchTimer: ReturnType<typeof setTimeout> | null = null;

onMounted(() => {
  loadList();
  loadFormOptions();
});

onBeforeUnmount(() => {
  if (searchTimer) clearTimeout(searchTimer);
});

watch(keyword, () => {
  if (searchTimer) clearTimeout(searchTimer);
  searchTimer = setTimeout(() => {
    query.value.pageNo = 1;
    loadList();
  }, 300);
});

/**
 * 构造空表单对象
 */
function createEmptyForm(): WfTemplateSaveParams {
  return {
    id: undefined,
    name: undefined,
    description: undefined,
    status: -1,
    formId: undefined,
  };
}

/**
 * 加载工作流输入表单选项
 */
function loadFormOptions(): void {
  queryFormListAPI({ type: 4, page: false }).then(res => {
    if (!isOk(res) || !res.data) return;
    // 列表行后端必返主键，DTO 基类声明可空，断言 WithId 保证取值非空
    formOptions.value = res.data as WithId<FormResult>[];
  });
}

/**
 * 分页查询工作流列表，携带名称关键字
 */
async function loadList(): Promise<void> {
  const params: WfTemplateQuery = {
    pageNo: query.value.pageNo,
    pageSize: query.value.pageSize,
    name: keyword.value || undefined,
  };
  const res = await pageWorkflowListAPI(params);
  if (!isOk(res)) return;
  workflowList.value = res.data.rows || [];
  total.value = res.data.total || 0;
}

/**
 * 切换每页条数，回到第一页重新查询
 * @param size 每页条数
 */
function handleSizeChange(size: number): void {
  query.value.pageSize = size;
  query.value.pageNo = 1;
  loadList();
}

/**
 * 切换页码重新查询
 * @param pageNo 页码
 */
function handleCurrentChange(pageNo: number): void {
  query.value.pageNo = pageNo;
  loadList();
}

/**
 * 卡片底部工具栏按钮
 * @param item 工作流行数据
 */
function cardActions(item: WfTemplateResult): CardAction[] {
  return [
    { key: 'edit', label: '修改', icon: 'Edit',perms: ['workflow:def:update'],onClick: () => handleOpenUpdateForm(item) },
    { key: 'delete', label: '删除', icon: 'Delete',perms: ['workflow:def:delete'],onClick: () => handleDelete(item) },
    { key: 'record', label: '实例', icon: 'Files', perms: ['workflow:instance:query'], onClick: () => handleOpenRecord(item) },
    { key: 'designer', label: '设计', icon: 'SetUp', perms: ['workflow:version:save'], onClick: () => handleOpenDesigner(item) },
    { key: 'export', label: '导出', icon: 'Download',perms: ['workflow:def:query'],onClick: () => handleExport(item) },
  ];
}

/**
 * 导出工作流DSL为YAML文件
 * @param item 工作流行数据
 */
async function handleExport(item: WfTemplateResult): Promise<void> {
  const res = await exportWorkflowAPI({ id: item.id });
  if (!isOk(res) || !res.data) return;
  const blob = new Blob([res.data], { type: 'text/yaml;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = `${item.name}.yaml`;
  link.click();
  URL.revokeObjectURL(url);
}

/**
 * 触发隐藏文件选择框选取待导入的YAML
 */
function handleTriggerImport(): void {
  importInputRef.value?.click();
}

/**
 * 读取选中的YAML文本并导入新建模板
 * @param event 文件选择事件
 */
function handleImportFile(event: Event): void {
  const input = event.target instanceof HTMLInputElement ? event.target : null;
  const file = input?.files?.[0];
  // 清空value保证重复选择同一文件仍能触发change
  if (input) {
    input.value = '';
  }
  if (!file) return;
  const reader = new FileReader();
  reader.onload = () => {
    const dsl = typeof reader.result === 'string' ? reader.result : '';
    importWorkflowAPI({ dsl }).then(res => {
      if (isOk(res)) {
        ElMessage.success('导入成功，模板默认停用，请检查流程并按需选择输入表单后启用');
        loadList();
      }
    });
  };
  reader.readAsText(file);
}

/**
 * 查看该工作流的运行记录
 * @param item 工作流行数据
 */
function handleOpenRecord(item: WfTemplateResult): void {
  router.push({ path: '/llm/workflow/instance', query: { templateId: item.id } });
}

/**
 * 打开工作流设计器
 * @param item 工作流行数据
 */
function handleOpenDesigner(item: WfTemplateResult): void {
  const revId = item.revId || 0;
  window.open('/workflow/designer/' + item.id + '/' + revId);
}

/**
 * 打开新建表单
 */
function handleOpenCreateForm(): void {
  form.value = createEmptyForm();
  formTitle.value = '新增工作流';
  formVisible.value = true;
}

/**
 * 打开修改表单，先拉取详情回填
 * @param item 工作流行数据
 */
function handleOpenUpdateForm(item: WfTemplateResult): void {
  queryWorkflowDetailAPI({ id: item.id }).then(res => {
    if (!isOk(res) || !res.data) return;
    form.value = {
      id: res.data.id,
      name: res.data.name,
      description: res.data.description,
      status: res.data.status,
      formId: res.data.formId,
    };
    formTitle.value = '修改 WorkFlow';
    formVisible.value = true;
  });
}

/**
 * 关闭表单
 */
function handleCloseForm(): void {
  form.value = createEmptyForm();
  if (formRef.value) {
    formRef.value.clearValidate();
  }
  formTitle.value = '';
  formVisible.value = false;
}

/**
 * 提交表单（新增 / 修改基本信息）
 */
function handleSubmitForm(): void {
  formRef.value?.validate(valid => {
    if (!valid) return;
    const data: WfTemplateSaveParams = {
      id: form.value.id,
      name: form.value.name,
      description: form.value.description,
      status: form.value.status,
      formId: form.value.formId,
    };
    if (!data.id) {
      createWorkflowAPI(data).then(res => {
        if (isOk(res)) {
          ElMessage.success('创建成功');
          handleCloseForm();
          loadList();
        }
      });
    } else {
      updateWorkflowAPI(data).then(res => {
        if (isOk(res)) {
          ElMessage.success('修改成功');
          handleCloseForm();
          loadList();
        }
      });
    }
  });
}

/**
 * 删除工作流
 * @param item 工作流行数据
 */
function handleDelete(item: WfTemplateResult): void {
  ElMessageBox.confirm('是否确定删除此Workflow?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(() => {
    deleteWorkflowAPI({ id: item.id }).then(res => {
      if (!isOk(res)) return;
      ElMessage.success('删除成功');
      // 删除当前页最后一条时回退上一页，避免停留在空页
      if (workflowList.value.length === 1 && (query.value.pageNo || 1) > 1) {
        query.value.pageNo = (query.value.pageNo || 1) - 1;
      }
      loadList();
    });
  }).catch(() => {});
}
</script>

<style scoped lang="scss">
.wf-header {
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

.wf-header-left {
  display: flex;
  flex-direction: column;
  gap: $spacing-xs;
}

.wf-header-title {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  font-size: 20px;
  font-weight: 700;
  color: $color-text-primary;
}

.wf-header-subtitle {
  font-size: 13px;
  color: $color-text-secondary;
}

.wf-header-right {
  display: flex;
  align-items: center;
  gap: $spacing-md;
}

.wf-grid {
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
  display: flex;
  justify-content: flex-end;
  gap: $spacing-sm;
}

.import-input {
  display: none;
}
</style>
