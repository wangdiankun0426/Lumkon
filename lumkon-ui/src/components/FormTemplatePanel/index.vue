<template>
  <div class="form-template-panel">
    <div class="form-template-header">
      <div class="form-template-header-left">
        <div class="form-template-header-title">{{ headerTitle }}</div>
        <div class="form-template-header-subtitle">{{ headerSubtitle }}</div>
      </div>
      <div class="form-template-header-right">
        <el-input
            v-model="formQuery.name"
            placeholder="搜索表单模板名称"
            clearable
            :prefix-icon="Search"
            style="width: 300px"
            @input="handleGetFormList"
        />
        <el-button
            v-hasPermi="['form:form:create']"
            type="primary"
            @click="handleOpenCreateFormForm"
        >
          <el-icon><Plus /></el-icon>新建表单模板
        </el-button>
      </div>
    </div>
    <!--表单模板卡片网格-->
    <div
        class="form-template-grid info-card-grid"
        v-if="formList.length"
    >
      <info-card
          v-for="item in formList"
          :key="item.id"
          :icon="FormTemplateIcon"
          :title="item.name"
          :description="item.remark || ''"
          :tag="cardTag(item)"
          :actions="cardActions(item)"
      />
    </div>
    <el-empty
        class="form-template-empty"
        v-else
        :description="formQuery.name ? '未找到匹配的表单模板' : '暂无表单模板'"
        :image-size="120"
    />
    <el-pagination
        class="form-template-pagination"
        :current-page="formQuery.pageNo"
        :page-size="formQuery.pageSize"
        :page-sizes="pageSizes"
        :background="true"
        layout="total, sizes, prev, pager, next, jumper"
        :total="total"
        @size-change="handlePageChangeSize"
        @current-change="handlePageChangeNo"
    />

    <!--表单表单（创建/修改）-->
    <el-drawer
        v-model="formFormVisible"
        :title="formFormTitle"
        direction="ltr"
        size="30%"
        :before-close="handleCloseFormForm"
        :close-on-click-modal="false"
    >
      <el-form
          :model="formForm"
          label-width="auto"
          :rules="formFormRules"
          ref="formFormRef"
      >
        <el-row :gutter="24">
          <el-col :span="24">
            <el-form-item
                label="名称"
                prop="name"
            >
              <el-input
                  v-model="formForm.name"
                  placeholder="请输入名称"
              />
            </el-form-item>
            <el-form-item
                label="备注"
                prop="remark"
            >
              <el-input
                  v-model="formForm.remark"
                  type="textarea"
                  :rows="3"
                  placeholder="请输入备注"
                  maxlength="512"
                  show-word-limit
              />
            </el-form-item>
            <el-form-item
                label="排序号"
                prop="orderNum"
            >
              <el-input-number
                  v-model="formForm.orderNum"
                  :min="0"
                  :max="9999"
                  controls-position="right"
                  style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button
              type="primary"
              @click="handleSubmitFormForm"
          >保存</el-button>
          <el-button @click="handleCloseFormForm">取消</el-button>
        </div>
      </template>
    </el-drawer>

    <!--表单版本列表-->
    <el-drawer
        v-model="formVersionListVisible"
        title="表单版本"
        direction="ltr"
        size="20%"
        :close-on-click-modal="false"
    >
      <div class="drawer-fill">
      <div class="version-table-wrap">
        <el-table
            height="100%"
            ref="tableFormVersionRef"
            :data="formVersionList"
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
                  v-hasPermi="['form:form:saveJson']"
                  type="primary"
                  link
                  @click="handleOpenFormDesignerV2(scope.row)"
              >
                <el-icon><EditPen /></el-icon>设计
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <div>
        <el-pagination
            :current-page="formVersionQuery.pageNo"
            :page-size="formVersionQuery.pageSize"
            :page-sizes="pageVersionSizes"
            :background="true"
            layout="total, sizes, prev, next"
            :total="versionTotal"
            @size-change="handleVersionPageChangeSize"
            @current-change="handleVersionPageChangeNo"
        />
      </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import {
  pageFormListAPI,
  createFormAPI,
  updateFormAPI,
  queryFormDetailAPI,
  deleteFormAPI,
  type FormResult,
  type FormSaveParams
} from '@/api/form/form';
import { pageFormVersionListAPI, type FormVersionResult } from '@/api/form/formVersion';
import { ElMessage, ElMessageBox } from "element-plus";
import type { FormInstance, FormRules } from "element-plus";
import { Search } from '@element-plus/icons-vue';
import FormTemplateIcon from '@/assets/icons/formTemplate.vue';
import { isOk } from '@/types/api';
import InfoCard from '@/components/InfoCard/index.vue';

/**
 * 列表查询参数，sorts 固定存在便于排序读写
 */
interface FormListQuery {
    /**
     * 页码
     */
    pageNo: number;

    /**
     * 每页数量
     */
    pageSize: number;

    /**
     * 名称模糊查询
     */
    name?: string;

    /**
     * 表单类型
     */
    type?: number;

    /**
     * 排序映射，值为 asc 或 desc
     */
    sorts: Record<string, string>;
}

/**
 * 卡片右上角标签配置，结构对齐 InfoCard 的 tag 入参
 */
interface FormCardTag {
    /**
     * 标签类型
     */
    type?: 'primary' | 'success' | 'info' | 'warning' | 'danger';

    /**
     * 标签文字
     */
    text?: string;

    /**
     * 悬浮提示
     */
    title?: string;
}

/**
 * 表单模板编辑模型
 */
interface FormFormModel {
    /**
     * 表单id
     */
    id?: number;

    /**
     * 名称
     */
    name?: string;

    /**
     * 备注
     */
    remark?: string;

    /**
     * 类型
     */
    type?: number;

    /**
     * 排序号
     */
    orderNum?: number;
}

/**
 * 版本列表查询参数
 */
interface FormVersionListQuery {
    /**
     * 页码
     */
    pageNo: number;

    /**
     * 每页数量
     */
    pageSize: number;

    /**
     * 表单id
     */
    formId?: number;
}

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

const props = withDefaults(defineProps<{
  /** 表单类型，1普通 2流程 3元数据 4workflow */
  type?: number;
}>(), {
  type: 2,
})

const formFormRef = ref<FormInstance | null>(null);
const formQuery = ref<FormListQuery>({
  pageNo: 1,
  pageSize: 30,
  name: undefined,
  type: props.type,
  sorts: {},
})
const headerTitle = computed<string>(() => props.type === 4 ? '工作流表单模板' : '表单模板')
const headerSubtitle = computed<string>(() => props.type === 4
    ? '管理与AI工作流绑定的表单模板，维护表单结构与版本'
    : '管理与流程模板绑定的表单模板，维护表单结构与版本')

const total = ref<number>(0)
const pageSizes = [30, 50, 100];
const formList = ref<FormResult[]>([]);
const formFormVisible = ref<boolean>(false)
const formFormTitle = ref<string>('')
const formForm = ref<FormFormModel>({
  id: undefined,
  name: undefined,
  remark: undefined,
  type: undefined,
  orderNum: undefined,
})
const formFormRules: FormRules<FormFormModel> = {
  name: [{ required: true, trigger: "blur", message: "请输入名称" }],
};
const formVersionListVisible = ref<boolean>(false);
const formVersionList = ref<FormVersionResult[]>([]);
const formVersionQuery = ref<FormVersionListQuery>({
  pageNo: 1,
  pageSize: 30,
  formId: undefined,
});
const versionTotal = ref<number>(0);
const pageVersionSizes = [15, 30, 50];

handleGetFormList();

/**
 * 查询表单版本列表
 * @param formId 表单id
 */
function handleGetFormVersionList(formId?: number): void {
  if (formId !== undefined) {
    formVersionQuery.value.formId = formId;
    formVersionQuery.value.pageNo = 1;
  }
  if (formVersionQuery.value.formId === undefined) {
    return;
  }
  pageFormVersionListAPI({ ...formVersionQuery.value, formId: formVersionQuery.value.formId }).then(res => {
    if (!isOk(res)) return;
    formVersionList.value = res.data.rows || [];
    versionTotal.value = res.data.total;
    formVersionListVisible.value = true;
  });
}

/**
 * 删除表单
 * @param id 表单id
 */
function handleDeleteForm(id?: number): void {
  ElMessageBox.confirm(
      '是否确定删除此条表单?',
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
      }
  ).then(() => {
    const data: FormSaveParams = {
      id: id
    };
    deleteFormAPI(data).then(res => {
      if (!isOk(res)) return;
      handleGetFormList();
      ElMessage.success("删除表单成功");
    })
  }).catch(() => {})
}

/**
 * 打开修改表单
 * @param row 表单行
 */
function handleOpenUpdateFormForm(row: FormResult): void {
  const query = {
    id: row.id
  };
  queryFormDetailAPI(query).then(res => {
    if (!isOk(res)) return;
    formForm.value.id = res.data.id;
    formForm.value.name = res.data.name;
    formForm.value.remark = res.data.remark;
    // 类型固定为入口类型，界面不展示
    formForm.value.type = props.type;
    formForm.value.orderNum = res.data.orderNum;
    formFormTitle.value = "修改表单";
    formFormVisible.value = true;
  });
}

/**
 * 打开表单设计器（当前最新版本）
 * @param row 表单行
 */
function handleOpenFormDesigner(row: FormResult): void {
  window.open("/form/designer/" + row.id);
}

/**
 * 打开表单设计器（指定版本）
 * @param row 版本行
 */
function handleOpenFormDesignerV2(row: FormVersionResult): void {
  window.open("/form/designer/" + row.formId + "/" + row.id);
}

/**
 * 打开创建表单
 */
function handleOpenCreateFormForm(): void {
  formForm.value.id = undefined;
  formForm.value.name = undefined;
  formForm.value.remark = undefined;
  formForm.value.type = props.type;
  formForm.value.orderNum = 1;
  formFormTitle.value = "创建表单";
  formFormVisible.value = true;
}

/**
 * 提交表单
 */
function handleSubmitFormForm(): void {
  formFormRef.value?.validate(valid => {
    if (valid) {
      if (!formForm.value.id) {
        const data: FormSaveParams = {
          name: formForm.value.name,
          remark: formForm.value.remark,
          type: formForm.value.type,
          orderNum: formForm.value.orderNum,
        };
        createFormAPI(data).then(res => {
          if (!isOk(res)) {
            return;
          }
          ElMessage.success("表单创建成功");
          handleCloseFormForm();
          handleGetFormList();
        })
      } else {
        const data: FormSaveParams = {
          id: formForm.value.id,
          name: formForm.value.name,
          remark: formForm.value.remark,
          type: formForm.value.type,
          orderNum: formForm.value.orderNum,
        };
        updateFormAPI(data).then(res => {
          if (!isOk(res)) {
            return;
          }
          ElMessage.success("表单修改成功");
          handleCloseFormForm();
          handleGetFormList();
        })
      }
    }
  });
}

/**
 * 关闭表单
 */
function handleCloseFormForm(): void {
  formForm.value.id = undefined;
  formForm.value.name = undefined;
  formForm.value.remark = undefined;
  formForm.value.type = undefined;
  formForm.value.orderNum = undefined;
  formFormTitle.value = "";
  formFormVisible.value = false;
}

/**
 * 查询列表
 */
function handleGetFormList(): void {
  pageFormListAPI(formQuery.value).then(res => {
    if (!isOk(res)) return;
    formList.value = res.data.rows || [];
    total.value = res.data.total;
  })
}

/**
 * 分页查询更改数量
 * @param pageSize 每页数量
 */
function handlePageChangeSize(pageSize: number): void {
  formQuery.value.pageSize = pageSize;
  handleGetFormList();
}

/**
 * 分页查询更改页码
 * @param pageNo 页码
 */
function handlePageChangeNo(pageNo: number): void {
  formQuery.value.pageNo = pageNo;
  handleGetFormList();
}

/**
 * 分页查询更改数量（版本列表）
 * @param pageSize 每页数量
 */
function handleVersionPageChangeSize(pageSize: number): void {
  formVersionQuery.value.pageSize = pageSize;
  formVersionQuery.value.pageNo = 1;
  handleGetFormVersionList();
}

/**
 * 分页查询更改页码（版本列表）
 * @param pageNo 页码
 */
function handleVersionPageChangeNo(pageNo: number): void {
  formVersionQuery.value.pageNo = pageNo;
  handleGetFormVersionList();
}

/**
 * 表单模板卡片右上角版本标签
 * @param item 表单模板
 * @returns 标签配置，无版本返回 null
 */
function cardTag(item: FormResult): FormCardTag | null {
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
 * 表单模板卡片操作
 * @param item 表单模板
 * @returns 操作集合
 */
function cardActions(item: FormResult): CardAction[] {
  return [
    { key: 'edit', label: '修改', icon: 'Edit', perms: ['form:form:update'], onClick: () => handleOpenUpdateFormForm(item) },
    { key: 'delete', label: '删除', icon: 'Delete', perms: ['form:form:delete'], onClick: () => handleDeleteForm(item.id) },
    { key: 'design', label: '设计', icon: 'EditPen', perms: ['form:form:saveJson'], onClick: () => handleOpenFormDesigner(item) },
    { key: 'version', label: '版本', icon: 'Tickets', perms: ['form:version:query'], onClick: () => handleGetFormVersionList(item.id) }
  ]
}
</script>

<style scoped lang="scss">
.version-table-wrap {
  flex: 1 1 0;
  min-height: 0;
}

.form-template-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.form-template-header {
  flex-shrink: 0;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: $spacing-md;
  margin-bottom: $spacing-md;
  padding: $spacing-sm $spacing-md;
  background-color: $bg-card;
  border: 1px solid $border-color-light;
  border-radius: $border-radius-md;
  box-shadow: $shadow-card;
}

.form-template-header-left {
  display: flex;
  flex-direction: column;
  gap: $spacing-xs;
  min-width: 0;
}

.form-template-header-title {
  display: flex;
  align-items: center;
  gap: $spacing-sm;
  font-size: 20px;
  font-weight: 700;
  color: $color-text-primary;
}

.form-template-header-subtitle {
  font-size: 13px;
  color: $color-text-secondary;
}

.form-template-header-right {
  display: flex;
  align-items: center;
  gap: $spacing-md;
}

.form-template-grid {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding-top: 6px;
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: $spacing-lg;
  align-content: start;
}

.form-template-empty {
  flex: 1;
}

.form-template-pagination {
  flex-shrink: 0;
  align-self: flex-end;
  margin-top: $spacing-md;
}
</style>
