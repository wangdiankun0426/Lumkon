<template>
  <div class="app-container is-fill">
    <el-table
        :data="list"
        v-loading="loading"
        class="fill-body"
        height="100%"
    >
      <el-table-column
          prop="name"
          label="配置名称"
          min-width="160"
          align="center"
          show-overflow-tooltip
      />
      <el-table-column
          prop="key"
          label="配置key"
          min-width="200"
          align="center"
          show-overflow-tooltip
      />
      <el-table-column
          prop="value"
          label="配置值"
          min-width="200"
          align="center"
          show-overflow-tooltip
      />
      <el-table-column
          prop="createdByName"
          label="创建人"
          width="120"
          align="center"
      />
      <el-table-column
          prop="createdDt"
          label="创建时间"
          width="170"
          align="center"
      />
      <el-table-column
          fixed="right"
          label="操作"
          width="130"
          align="center"
      >
        <template #default="scope">
          <el-button
              type="success"
              text
              @click="openUpdateForm(scope.row)"
          >
            <el-icon><Edit /></el-icon>
            <span style="font-size: 12px; font-weight: 500">
               修改
              </span>
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
        v-model:current-page="query.pageNo"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        @current-change="getList"
        @size-change="handleSearch"
    />

    <!-- 租户配置表单抽屉 -->
    <el-drawer
        v-model="formVisible"
        :title="formTitle"
        direction="ltr"
        size="40%"
        :close-on-click-modal="false"
    >
      <el-form
          :model="form"
          :rules="formRules"
          ref="formRef"
          label-width="90px"
      >
        <el-form-item
            label="配置名称"
            prop="name"
        >
          <el-input
              v-model="form.name"
              placeholder="请输入配置名称"
              maxlength="100"
              :disabled="form.id != null"
          />
        </el-form-item>
        <el-form-item
            label="配置key"
            prop="key"
        >
          <el-input
              v-model="form.key"
              placeholder="请输入配置key"
              maxlength="100"
              :disabled="form.id != null"
          />
        </el-form-item>
        <el-form-item
            label="配置值"
            prop="value"
        >
          <el-input
              v-model="form.value"
              placeholder="请输入配置值"
              maxlength="100"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button
            type="primary"
            @click="submitForm"
        >保存</el-button>
        <el-button @click="closeForm">取消</el-button>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import {
  pageTenantConfigListAPI, createTenantConfigAPI, updateTenantConfigAPI, deleteTenantConfigAPI,
  type TenantConfigForm, type TenantConfigRow
} from '@/api/manage/sys/tenantConfig';
import {ElMessage} from 'element-plus';
import type { FormInstance, FormRules } from 'element-plus';
import {ref} from 'vue';
import {useRoute} from 'vue-router';
import type { LocationQueryValue } from 'vue-router';
import { isOk } from '@/types/api';

/**
 * 配置行扩展，后端实际返回租户归属但 DTO 未声明
 */
interface TenantConfigRowExt extends TenantConfigRow {
  /**
   * 归属租户id
   */
  tenantId?: number;
}

/**
 * 配置表单扩展，与行数据同因保留租户字段
 */
interface TenantConfigFormExt extends TenantConfigForm {
  /**
   * 归属租户id
   */
  tenantId?: number;
}

const route = useRoute();

// 当前租户，由租户列表跳转时带入
const tenantId = ref<LocationQueryValue | LocationQueryValue[] | undefined>(route.query.tenantId);
const tenantName = ref<LocationQueryValue | LocationQueryValue[] | undefined>(route.query.tenantName);
const list = ref<TenantConfigRowExt[]>([]);
const total = ref<number>(0);
const loading = ref<boolean>(false);
const query = ref({ pageNo: 1, pageSize: 10, tenantId: route.query.tenantId });
const formVisible = ref<boolean>(false);
const formTitle = ref<string | undefined>(undefined);
const formRef = ref<FormInstance | null>(null);
const form = ref<TenantConfigFormExt>({ id: undefined, tenantId: undefined, name: undefined, key: undefined, value: undefined });
const formRules: FormRules<TenantConfigFormExt> = {
  name: [{ required: true, trigger: 'blur', message: '请输入配置名称' }],
  key: [{ required: true, trigger: 'blur', message: '请输入配置key' }],
};

init();

/**
 * 初始化页面，校验租户参数后加载配置列表
 */
function init(): void {
  getList();
}

/**
 * 分页查询租户配置列表
 */
function getList(): void {
  loading.value = true;
  pageTenantConfigListAPI(query.value).then(res => {
    if (!isOk(res)) {
      loading.value = false;
      return;
    }
    list.value = res.data.rows || [];
    total.value = res.data.total;
    loading.value = false;
  })
}

/**
 * 搜索配置，重置到第一页
 */
function handleSearch(): void {
  query.value.pageNo = 1;
  getList();
}

/**
 * 打开修改配置抽屉
 * @param row 配置行数据
 */
function openUpdateForm(row: Partial<TenantConfigRowExt>): void {
  form.value = {
    id: row.id,
    tenantId: row.tenantId,
    name: row.name,
    key: row.key,
    value: row.value,
  };
  formTitle.value = '修改配置';
  formVisible.value = true;
}

/**
 * 关闭配置抽屉
 */
function closeForm(): void {
  formVisible.value = false;
}

/**
 * 提交配置表单（新增/修改）
 */
async function submitForm(): Promise<void> {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) {
    return;
  }
  const data = { ...form.value };
  const api = data.id ? updateTenantConfigAPI : createTenantConfigAPI;
  api(data).then(res => {
    if (!isOk(res)) {
      return;
    }
    ElMessage.success(data.id ? '修改成功' : '创建成功');
    closeForm();
    getList();
  })
}
</script>

<style scoped lang="scss">
</style>
