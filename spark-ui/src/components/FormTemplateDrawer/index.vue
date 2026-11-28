<template>
  <el-drawer
      :model-value="modelValue"
      :title="title"
      direction="ltr"
      size="80%"
      destroy-on-close
      :close-on-click-modal="false"
      @update:model-value="onUpdate"
  >
    <!--查询/操作区-->
    <el-form :model="formQuery" label-width="auto">
      <el-row :gutter="24">
        <el-col :span="6">
          <el-button v-hasPermi="['form:form:create']" type="primary" @click="handleOpenCreateFormForm">
            <el-icon><Plus /></el-icon>新建表单模板
          </el-button>
          <el-button type="warning" @click="handleResetFormQuery">
            <el-icon><Refresh /></el-icon>重置
          </el-button>
          <el-button type="info" @click="handleGetFormList">
            <el-icon><Search /></el-icon>查询
          </el-button>
        </el-col>
      </el-row>
    </el-form>
    <!--表单列表-->
    <el-table
        height="calc(100vh - 180px)"
        ref="tableRef"
        :data="formList"
        highlight-current-row
        @sort-change="handleSortChange"
        :header-cell-style="handleHeaderCellClass"
    >
      <el-table-column prop="id" label="编号" width="70" align="center"/>
      <el-table-column prop="name" label="名称" sortable="custom" min-width="170" align="center">
        <template #header>
          名称
          <el-popover
              :visible="formSearchFlag.name"
              placement="bottom"
              :width="200"
              trigger="click">
            <template #reference>
              <el-button
                  :type="formSearchFlag.name ? 'primary':'info'"
                  link
                  :icon="Search"
                  @click.stop="formSearchFlag.name = !formSearchFlag.name"
              />
            </template>
            <div>
              <el-input
                  v-model="formQuery.name"
                  placeholder="请输入名称"
                  clearable
                  @input="handleGetFormList"
              />
            </div>
          </el-popover>
        </template>
      </el-table-column>
      <el-table-column prop="revNum" label="版本号" align="center">
        <template #default="scope">
          <el-button type='primary' text @click="handleGetFormVersionList(scope.row.id)">
            {{ scope.row.revNum }}
          </el-button>
        </template>
      </el-table-column>
      <el-table-column prop="typeName" label="表单类型" align="center" width="150"/>
      <el-table-column prop="orderNum" label="排序号" sortable="custom" align="center" width="100"/>
      <el-table-column prop="createdByName" label="创建人" align="center"/>
      <el-table-column prop="createdDt" label="创建时间" width="160" align="center"/>
      <el-table-column prop="updatedByName" label="修改人" align="center"/>
      <el-table-column prop="updatedDt" label="修改时间" width="160" align="center"/>
      <el-table-column fixed="right" label="操作" width="210">
        <template #default="scope">
          <el-button
              type="primary"
              text
              @click="handleOpenFormDesigner(scope.row)"
          >
            <el-icon><EditPen /></el-icon>
            <span style="font-size: 12px; font-weight: 500">设计</span>
          </el-button>
          <el-button
              v-hasPermi="['form:form:update']"
              type="success"
              text
              @click="handleOpenUpdateFormForm(scope.row)"
          >
            <el-icon><Edit /></el-icon>
            <span style="font-size: 12px; font-weight: 500">修改</span>
          </el-button>
          <el-button
              v-hasPermi="['form:form:delete']"
              type="danger"
              text
              @click="handleDeleteForm(scope.row.id)"
          >
            <el-icon><Delete /></el-icon>
            <span style="font-size: 12px; font-weight: 500">删除</span>
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <!--分页组件-->
    <el-pagination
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
            <el-form-item label="名称" prop="name">
              <el-input v-model="formForm.name" placeholder="请输入名称" />
            </el-form-item>
            <el-form-item label="表单类型" prop="type">
              <el-select
                  v-model="formForm.type"
                  placeholder="请选择表单类型"
                  :disabled="true"
                  style="width: 100%"
              >
                <el-option
                    v-for="item in formTypeOptions"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="排序号" prop="orderNum">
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
      <form-tip
          :tips="[
            '普通表单：通用数据采集表单，字段可自由配置；',
            '流程表单：流程表单，字段可自由配置；',
            '元数据表单：用于知识库文档元数据管理，由系统按文档结构调用；'
          ]"
          :warn-tips="['表单类型一经创建不可修改，请谨慎选择。']"
      />
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="handleSubmitFormForm">保存</el-button>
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
      <div>
        <el-table
            height="calc(100vh - 130px)"
            ref="tableFormVersionRef"
            :data="formVersionList"
        >
          <el-table-column prop="id" label="编号" align="center"/>
          <el-table-column prop="revNum" label="版本号" align="center"/>
          <el-table-column fixed="right" label="">
            <template #default="scope">
              <el-tooltip content="表单模版" placement="bottom">
                <el-button type="primary" circle @click="handleOpenFormDesignerV2(scope.row)">
                  <el-icon><EditPen /></el-icon>
                </el-button>
              </el-tooltip>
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
    </el-drawer>
  </el-drawer>
</template>

<script setup lang="ts">
import { ref } from 'vue';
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
import type { FormInstance, FormRules, TableInstance } from "element-plus";
import type { CSSProperties } from "vue";
import { Search } from '@element-plus/icons-vue';
import { isOk } from '@/types/api';
import FormTip from '@/components/FormTip/index.vue';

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
 * 排序变化事件负载
 */
interface TableSortChange {
    /**
     * 列对象
     */
    column: unknown;

    /**
     * 列属性名，清空排序时为 null
     */
    prop: string | null;

    /**
     * 排序方向
     */
    order: 'ascending' | 'descending' | null;
}

const props = withDefaults(defineProps<{
  /** 表单模板抽屉是否可见 */
  modelValue?: boolean;
  /** 抽屉标题 */
  title?: string;
  /** 表单类型，1普通 2流程 3元数据 4workflow */
  type?: number;
}>(), {
  modelValue: false,
  title: '表单模板',
  type: 1,
})
const emit = defineEmits<{
  'update:modelValue': [value: boolean];
}>()

/**
 * 外部 v-model 显隐控制
 * @param visible 显隐值
 */
function onUpdate(visible: boolean): void {
  emit('update:modelValue', visible)
}

const tableRef = ref<TableInstance | null>(null);
const formFormRef = ref<FormInstance | null>(null);
const formQuery = ref<FormListQuery>({
  pageNo: 1,
  pageSize: 30,
  name: undefined,
  type: props.type,
  sorts: {},
})
const formSearchFlag = ref({
  name: false,
})
const total = ref<number>(0)
const pageSizes = [30, 50, 100];
const formList = ref<FormResult[]>([]);
const formFormVisible = ref<boolean>(false)
const formFormTitle = ref<string>('')
const formForm = ref<FormFormModel>({
  id: undefined,
  name: undefined,
  type: undefined,
  orderNum: undefined,
})
const formTypeOptions = [
  { value: 1, label: '普通表单' },
  { value: 2, label: '流程表单' },
  { value: 3, label: '元数据表单' },
  { value: 4, label: 'workflow表单' },
]
const formFormRules: FormRules<FormFormModel> = {
  name: [{ required: true, trigger: "blur", message: "请输入名称" }],
  type: [{ required: true, trigger: "change", message: "请选择表单类型" }],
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
    // 类型以抽屉传入 type 为准，带出且不可修改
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
  formForm.value.type = props.type;
  formForm.value.orderNum = 99;
  formFormTitle.value = "创建表单";
  formFormVisible.value = true;
}

/**
 * 重置查询条件
 */
function handleResetFormQuery(): void {
  formQuery.value.pageNo = 1;
  formQuery.value.pageSize = 15;
  formQuery.value.name = undefined;
  formQuery.value.type = props.type;
  formSearchFlag.value.name = false;
  // 清除表头排序状态
  tableRef.value?.clearSort();
  formQuery.value.sorts = {};
  handleGetFormList();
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
 * 表头排序状态还原
 * @param data 表头单元格数据
 * @returns 单元格样式，仅改列状态不附加样式
 */
function handleHeaderCellClass(data: { column: { property?: string; order?: 'ascending' | 'descending' | null } }): CSSProperties {
  const property = data.column.property;
  const order = property ? formQuery.value.sorts[property] : undefined;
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
 * @param param0 排序变化负载
 */
function handleSortChange({ prop, order }: TableSortChange): void {
  // prop 仅在清空排序时为 null，此时任意键删除均等价于无列参与排序
  const key = prop ?? '';
  if (order === 'ascending') {
    formQuery.value.sorts[key] = 'asc';
  } else if (order === 'descending') {
    formQuery.value.sorts[key] = 'desc';
  } else {
    // 清空排序等价于该列不参与排序
    delete formQuery.value.sorts[key];
  }
  handleGetFormList();
}
</script>
