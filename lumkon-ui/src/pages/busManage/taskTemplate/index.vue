<template>
  <div class="app-container">
    <div class="template-container">
      <!--左侧任务模板列表-->
      <div class="template-left">
        <div class="template-header">
          <div class="template-header-left">
            <div class="template-header-title">任务模板</div>
            <div class="template-header-subtitle">管理流程与知识库归档任务模板及参数</div>
          </div>
          <div class="template-header-right">
            <el-input
                v-model="templateQuery.name"
                placeholder="搜索任务名称"
                clearable
                :prefix-icon="Search"
                style="width: 220px"
                @input="handleGetTemplateList"
            />
            <el-button
                v-hasPermi="['task:template:create']"
                type="primary"
                @click="handleOpenCreateTemplate"
            >
              <el-icon><Plus /></el-icon>新建任务模板
            </el-button>
          </div>
        </div>
        <div
            class="template-grid info-card-grid"
            v-if="templateList.length"
        >
          <div
              v-for="item in templateList"
              :key="item.id"
              class="template-card"
          >
            <info-card
                :icon="TaskTemplateIcon"
                :title="item.name"
                :description="cardDescription(item)"
                :actions="cardActions(item)"
            />
          </div>
        </div>
        <el-empty
            v-else
            class="template-empty"
            :description="templateQuery.name ? '未找到匹配的任务模板' : '暂无任务模板'"
            :image-size="100"
        />
        <div class="template-pagination">
          <el-pagination
              :current-page="templateQuery.pageNo"
              :page-size="templateQuery.pageSize"
              :page-sizes="pageSizes"
              :background="true"
              layout="total, sizes, prev, pager, next, jumper"
              :total="templateTotal"
              @size-change="(s: number) => { templateQuery.pageSize = s; handleGetTemplateList(); }"
              @current-change="(p: number) => { templateQuery.pageNo = p; handleGetTemplateList(); }"
          />
        </div>
      </div>
      </div>

    <!--任务模板参数抽屉-->
    <el-drawer
        v-model="paramDrawerVisible"
        :title="paramDrawerTitle"
        direction="ltr"
        size="60%"
        :close-on-click-modal="false"
        @closed="handleCloseParamDrawer"
    >
      <div class="panel-header">
        <el-button
            v-hasPermi="['task:templateParam:create']"
            type="primary"
            :disabled="!selectedTemplate"
            @click="handleOpenCreateParam">
          <el-icon><Plus /></el-icon>新建参数
        </el-button>
      </div>
      <el-table
          height="calc(100vh - 160px)"
          :data="paramList"
          v-loading="paramLoading"
      >
        <el-table-column
            prop="name"
            label="参数名称"
            align="center"
        />
        <el-table-column
            prop="code"
            label="参数编码"
            align="center"
        />
        <el-table-column
            prop="typeName"
            label="参数类型"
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
                v-hasPermi="['task:templateParam:update']"
                type="success"
                text
                @click="handleOpenUpdateParam(scope.row)"
            >
              <el-icon><EditPen /></el-icon>
              <span style="font-size: 12px; font-weight: 500">修改</span>
            </el-button>
            <el-button
                v-hasPermi="['task:templateParam:delete']"
                type="danger"
                text
                @click="handleDeleteParam(scope.row.id)"
            >
              <el-icon><Delete /></el-icon>
              <span style="font-size: 12px; font-weight: 500">删除</span>
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-drawer>

    <!--任务模板表单抽屉-->
    <el-drawer
        v-model="templateFormVisible"
        :title="templateFormTitle"
        direction="ltr"
        size="40%"
        :before-close="handleCloseTemplateForm"
        :close-on-click-modal="false"
    >
      <el-form
          :model="templateForm"
          :rules="templateFormRules"
          ref="templateFormRef"
          label-width="auto"
      >
        <el-form-item
            label="任务名称"
            prop="name"
        >
          <el-input
              v-model="templateForm.name"
              placeholder="请输入任务名称"
          />
        </el-form-item>
        <el-form-item
            label="任务类型"
            prop="taskType"
        >
          <el-select
              v-model="templateForm.taskType"
              placeholder="请选择任务类型"
              style="width: 100%"
          >
            <el-option
                v-for="item in taskTypeOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item
            label="备注"
            prop="remark"
        >
          <el-input
              v-model="templateForm.remark"
              type="textarea"
              :rows="3"
              placeholder="请输入备注"
          />
        </el-form-item>
      </el-form>
      <form-tip
          :tips="[
            '任务名称为必填项，用于在任务模板列表中标识；',
            '任务类型决定执行方式：流程催办任务按流程实例催办，知识库文档归档任务按文档归档；',
            '保存后可在卡片「参数」中维护模板参数，供任务执行时引用。'
          ]"
          :warn-tips="['删除任务模板会同时删除其下全部参数，请谨慎操作。']"
      />
      <template #footer>
        <el-button
            type="primary"
            @click="handleSubmitTemplateForm"
        >保存</el-button>
        <el-button @click="handleCloseTemplateForm">取消</el-button>
      </template>
    </el-drawer>

    <!--任务模板参数表单-->
    <el-dialog
        v-model="paramFormVisible"
        :title="paramFormTitle"
        width="480px"
        :close-on-click-modal="false"
    >
      <el-form
          :model="paramForm"
          :rules="paramFormRules"
          ref="paramFormRef"
          label-width="auto"
      >
        <el-form-item
            label="参数名称"
            prop="name"
        >
          <el-input
              v-model="paramForm.name"
              placeholder="请输入参数名称"
          />
        </el-form-item>
        <el-form-item
            label="参数编码"
            prop="code"
        >
          <el-input
              v-model="paramForm.code"
              placeholder="请输入参数编码"
          />
        </el-form-item>
        <el-form-item
            label="参数类型"
            prop="type"
        >
          <el-select
              v-model="paramForm.type"
              placeholder="请选择参数类型"
              style="width: 100%"
          >
            <el-option
                v-for="item in paramTypeOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button
            type="primary"
            @click="handleSubmitParamForm"
        >保存</el-button>
        <el-button @click="handleCloseParamForm">取消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import type { FormInstance, FormRules } from 'element-plus';
import { Search, Plus, EditPen, Delete } from '@element-plus/icons-vue';
import TaskTemplateIcon from '@/assets/icons/taskTemplate.vue';
import {
  pageTaskTemplateListAPI,
  createTaskTemplateAPI,
  updateTaskTemplateAPI,
  deleteTaskTemplateAPI,
  listTaskTemplateParamAPI,
  createTaskTemplateParamAPI,
  updateTaskTemplateParamAPI,
  deleteTaskTemplateParamAPI,
  type TaskTemplateResult,
  type TaskTemplateParamResult,
  type TaskTemplateQuery,
  type TaskTemplateSaveParams,
  type TaskTemplateParamSaveParams,
} from '@/api/task/template';
import { isOk } from '@/types/api';
import InfoCard from '@/components/InfoCard/index.vue';
import FormTip from '@/components/FormTip/index.vue';

/**
 * 卡片工具栏动作
 */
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
   * 所需权限串
   */
  perms?: string[];

  /**
   * 点击回调
   */
  onClick?: () => void;
}

const templateFormRef = ref<FormInstance | null>(null);
const paramFormRef = ref<FormInstance | null>(null);
const templateQuery = ref<TaskTemplateQuery>({ pageNo: 1, pageSize: 30, name: undefined, taskType: undefined });
const templateTotal = ref<number>(0);
const pageSizes = [30, 50, 100];
const templateList = ref<TaskTemplateResult[]>([]);
const selectedTemplate = ref<TaskTemplateResult | null>(null);
const paramList = ref<TaskTemplateParamResult[]>([]);
const paramLoading = ref<boolean>(false);
const paramDrawerVisible = ref<boolean>(false);
const paramDrawerTitle = computed<string>(() => {
  const name = selectedTemplate.value?.name
  return name ? `参数 - ${name}` : '任务参数'
})

const taskTypeOptions = [
  { label: '流程催办任务', value: 1 },
  { label: '知识库文档归档任务', value: 2 },
];
const paramTypeOptions = [
  { label: '常量', value: 1 },
  { label: '表单数据', value: 2 },
];

const templateFormVisible = ref<boolean>(false);
const templateFormTitle = ref<string>('');
const templateForm = ref<TaskTemplateSaveParams>({ id: undefined, name: undefined, taskType: undefined, remark: undefined });
const templateFormRules: FormRules<TaskTemplateSaveParams> = {
  name: [{ required: true, trigger: "blur", message: "请输入任务名称" }],
  taskType: [{ required: true, trigger: "change", message: "请选择任务类型" }],
};

const paramFormVisible = ref<boolean>(false);
const paramFormTitle = ref<string>('');
const paramForm = ref<TaskTemplateParamSaveParams>({ id: undefined, templateId: undefined, name: undefined, code: undefined, type: undefined });
const paramFormRules: FormRules<TaskTemplateParamSaveParams> = {
  name: [{ required: true, trigger: "blur", message: "请输入参数名称" }],
  code: [{ required: true, trigger: "blur", message: "请输入参数编码" }],
  type: [{ required: true, trigger: "change", message: "请选择参数类型" }],
};

handleGetTemplateList();

/**
 * 分页查询任务模板列表
 */
function handleGetTemplateList(): void {
  pageTaskTemplateListAPI(templateQuery.value).then(res => {
    if (!isOk(res)) {
      return;
    }
    templateList.value = res.data.rows || [];
    templateTotal.value = res.data.total;
    // 重新选中之前选中的模板，保持右侧参数面板联动
    const current = selectedTemplate.value;
    if (!current || !current.id) {
      return;
    }
    const match = templateList.value.find(item => item.id === current.id);
    if (match) {
      handleSelectTemplate(match);
    } else {
      selectedTemplate.value = null;
      paramList.value = [];
    }
  });
}

/**
 * 选中任务模板，加载其参数列表
 * @param row 当前选中行
 */
function handleSelectTemplate(row: TaskTemplateResult | null): void {
  if (!row) {
    selectedTemplate.value = null;
    paramList.value = [];
    return;
  }
  selectedTemplate.value = row;
  handleGetParamList(row.id);
}

/**
 * 查询任务模板参数列表
 * @param templateId 模板id
 */
function handleGetParamList(templateId?: number): void {
  paramLoading.value = true;
  // 选中模板行主键必有值
  listTaskTemplateParamAPI({ templateId: templateId as number }).then(res => {
    if (isOk(res) && res.data) {
      paramList.value = res.data;
    }
    paramLoading.value = false;
  });
}

/**
 * 打开创建任务模板表单
 */
function handleOpenCreateTemplate(): void {
  templateForm.value = {
    id: undefined,
    name: undefined,
    taskType: undefined,
    remark: undefined
  };
  templateFormTitle.value = "创建任务模板";
  templateFormVisible.value = true;
}

/**
 * 打开修改任务模板表单
 * @param row 模板数据
 */
function handleOpenUpdateTemplate(row: TaskTemplateResult): void {
  templateForm.value = {
    id: row.id,
    name: row.name,
    taskType: row.taskType,
    remark: row.remark,
  };
  templateFormTitle.value = "修改任务模板";
  templateFormVisible.value = true;
}

/**
 * 提交任务模板表单（新增/修改）
 */
function handleSubmitTemplateForm(): void {
  templateFormRef.value?.validate(valid => {
    if (!valid) {
      return;
    }
    const data: TaskTemplateSaveParams = { ...templateForm.value };
    const api = data.id ? updateTaskTemplateAPI : createTaskTemplateAPI;
    api(data).then(res => {
      if (!isOk(res)) {
        return;
      }
      ElMessage.success(data.id ? "修改任务模板成功" : "创建任务模板成功");
      handleCloseTemplateForm();
      handleGetTemplateList();
    });
  });
}

/**
 * 关闭任务模板表单
 */
function handleCloseTemplateForm(): void {
  templateForm.value = { id: undefined, name: undefined, taskType: undefined, remark: undefined };
  templateFormTitle.value = "";
  templateFormVisible.value = false;
}

/**
 * 删除任务模板
 * @param id 模板id
 */
function handleDeleteTemplate(id?: number): void {
  ElMessageBox.confirm('是否确定删除此任务模板及其下参数?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(() => {
    deleteTaskTemplateAPI({ id }).then(res => {
      if (!isOk(res)) {
        return;
      }
      ElMessage.success("删除任务模板成功");
      if (selectedTemplate.value && selectedTemplate.value.id === id) {
        paramDrawerVisible.value = false;
        selectedTemplate.value = null;
        paramList.value = [];
      }
      handleGetTemplateList();
    });
  }).catch(() => {});
}

/**
 * 打开创建任务模板参数表单
 */
function handleOpenCreateParam(): void {
  if (!selectedTemplate.value) {
    ElMessage.warning("请先选择任务模板");
    return;
  }
  paramForm.value = {
    id: undefined,
    templateId: selectedTemplate.value.id,
    name: undefined,
    code: undefined,
    type: undefined,
  };
  paramFormTitle.value = "创建任务模板参数";
  paramFormVisible.value = true;
}

/**
 * 打开修改任务模板参数表单
 * @param row 参数数据
 */
function handleOpenUpdateParam(row: TaskTemplateParamResult): void {
  paramForm.value = {
    id: row.id,
    templateId: row.templateId,
    name: row.name,
    code: row.code,
    type: row.type,
  };
  paramFormTitle.value = "修改任务模板参数";
  paramFormVisible.value = true;
}

/**
 * 提交任务模板参数表单（新增/修改）
 */
function handleSubmitParamForm(): void {
  paramFormRef.value?.validate(valid => {
    if (!valid) {
      return;
    }
    const data: TaskTemplateParamSaveParams = { ...paramForm.value };
    const api = data.id ? updateTaskTemplateParamAPI : createTaskTemplateParamAPI;
    api(data).then(res => {
      if (!isOk(res)) {
        return;
      }
      ElMessage.success(data.id ? "修改任务模板参数成功" : "创建任务模板参数成功");
      handleCloseParamForm();
      if (selectedTemplate.value) {
        handleGetParamList(selectedTemplate.value.id);
      }
    });
  });
}

/**
 * 关闭任务模板参数表单
 */
function handleCloseParamForm(): void {
  paramForm.value = {
    id: undefined,
    templateId: undefined,
    name: undefined,
    code: undefined,
    type: undefined,
  };
  paramFormTitle.value = "";
  paramFormVisible.value = false;
}

/**
 * 删除任务模板参数
 * @param id 参数id
 */
function handleDeleteParam(id?: number): void {
  ElMessageBox.confirm('是否确定删除此任务模板参数?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(() => {
    deleteTaskTemplateParamAPI({ id }).then(res => {
      if (!isOk(res)) {
        return;
      }
      ElMessage.success("删除任务模板参数成功");
      if (selectedTemplate.value) {
        handleGetParamList(selectedTemplate.value.id);
      }
    });
  }).catch(() => {});
}

/**
 * 任务模板卡片描述
 * @param item 任务模板
 * @returns 描述文案
 */
function cardDescription(item: TaskTemplateResult): string {
  const parts = [item.taskTypeName, item.remark || '']
  const text = parts.filter(Boolean).join(' · ')
  return text || '暂无描述'
}

/**
 * 任务模板卡片操作
 * @param item 任务模板
 * @returns 操作集合
 */
function cardActions(item: TaskTemplateResult): CardAction[] {
  return [
    { key: 'edit', label: '修改', icon: 'EditPen', perms: ['task:template:update'], onClick: () => handleOpenUpdateTemplate(item) },
    { key: 'delete', label: '删除', icon: 'Delete', perms: ['task:template:delete'], onClick: () => handleDeleteTemplate(item.id) },
    { key: 'param', label: '参数', icon: 'Operation', perms: ['task:templateParam:query'], onClick: () => handleOpenParamDrawer(item) }
  ]
}

/**
 * 打开任务模板参数抽屉
 * @param item 任务模板
 */
function handleOpenParamDrawer(item: TaskTemplateResult): void {
  selectedTemplate.value = item
  paramDrawerVisible.value = true
  handleGetParamList(item.id)
}

/**
 * 关闭任务模板参数抽屉
 */
function handleCloseParamDrawer(): void {
  selectedTemplate.value = null
  paramList.value = []
}
</script>

<style scoped lang="scss">
.template-container {
  display: flex;
  height: 100%;
  gap: 16px;
}

.template-left {
  width: 100%;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.panel-header {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.template-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: $spacing-md;
  margin-bottom: $spacing-md;
  padding: $spacing-md $spacing-xl;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md;
  box-shadow: $shadow-card;
}

.template-header-left {
  display: flex;
  flex-direction: column;
  gap: $spacing-xs;
  min-width: 0;
}

.template-header-title {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  font-size: 20px;
  font-weight: 700;
  color: $color-text-primary;
}

.template-header-subtitle {
  font-size: 13px;
  color: $color-text-secondary;
}

.template-header-right {
  display: flex;
  align-items: center;
  gap: $spacing-md;
}

.template-grid {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding-top: 6px;
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: $spacing-lg;
  align-content: start;
}

.template-empty {
  flex: 1;
}

.template-pagination {
  flex-shrink: 0;
  align-self: flex-end;
  margin-top: $spacing-md;
}
</style>
