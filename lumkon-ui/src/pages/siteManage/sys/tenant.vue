<template>
  <div class="app-container">
    <!-- 左侧租户列表 -->
    <div class="tenant-box">
      <el-card class="query-filter">
        <el-form
            :model="query"
            label-width="auto"
            @submit.prevent
        >
          <el-row :gutter="16">
            <el-col
                :xs="24"
                :sm="12"
                :md="8"
            >
              <el-form-item label="租户名称">
                <el-input
                    v-model="query.name"
                    clearable
                    placeholder="请输入租户名称"
                />
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
      </el-card>
      <div class="query-actions">
        <el-button
            type="primary"
            @click="openCreateForm"
        >
          <el-icon><Plus /></el-icon>新建租户
        </el-button>
        <div class="query-actions-right">
          <el-button
              type="warning"
              @click="handleResetQuery"
          >
            <el-icon><Refresh /></el-icon>重置
          </el-button>
          <el-button
              type="info"
              @click="handleSearch"
          >
            <el-icon><Search /></el-icon>查询
          </el-button>
        </div>
      </div>

      <el-table
          :data="list"
          ref="tenantTableRef"
          v-loading="loading"
          highlight-current-row
          class="tenant-table"
          height="100%"
          @current-change="selectTenantRow"
      >
        <el-table-column
            prop="name"
            label="租户名称"
            min-width="140"
            align="left"
            show-overflow-tooltip
        />
        <el-table-column
            prop="statusName"
            label="状态"
            width="120"
            align="center"
        />
        <el-table-column
            prop="accountCount"
            label="账号数量"
            width="90"
            align="center"
        />
        <el-table-column
            prop="deadline"
            label="截止时间"
            width="170"
            align="center"
        />
        <el-table-column
            fixed="right"
            label="操作"
            width="360"
            align="center"
        >
          <template #default="scope">
            <el-button
                type="primary"
                text
                @click="openConfig(scope.row)"
            >
              <el-icon><SetUp /></el-icon>
              <span style="font-size: 14px; font-weight: 500">
                租户配置
              </span>
            </el-button>
            <el-button
                type="primary"
                text
                @click="openTenantMenuConfig(scope.row)"
            >
              <el-icon><Menu /></el-icon>
              <span style="font-size: 14px; font-weight: 500">
                菜单配置
              </span>
            </el-button>
            <el-button
                type="success"
                text
                @click="openUpdateForm(scope.row)"
            >
              <el-icon><Edit /></el-icon>
              <span style="font-size: 14px; font-weight: 500">
                修改
              </span>
            </el-button>
            <el-button
                type="danger"
                text
                @click="deleteRow(scope.row)"
            >
              <el-icon><Delete /></el-icon>
              <span style="font-size: 14px; font-weight: 500">
                删除
              </span>
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
          class="panel-pagination"
          v-model:current-page="query.pageNo"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          @current-change="getTenantList"
          @size-change="handleSearch"
      />
    </div>

    <!-- 右侧租户用户列表 -->
    <div class="tenant-user-box">
      <div class="user-toolbar">
        <span class="user-title">{{ currentTenantName ? currentTenantName + ' 下的用户' : '请先在左侧选择租户' }}</span>
        <select-user
            v-model="selectedUserIds"
            ref="selectUserRef"
            multiple
            :disabled="currentTenantId == null"
            placeholder="请选择要加入的用户"
            @change="submitAddUser"
            class="user-select"
        />
        <el-button
            type="primary"
            :disabled="currentTenantId == null"
            @click="openCreateUserForm"
        >
          <el-icon><Plus /></el-icon>新建用户
        </el-button>
      </div>

      <el-table
          :data="tenantUserList"
          v-loading="userLoading"
          class="tenant-user-table"
          height="100%"
      >
        <el-table-column
            label=""
            width="60"
            align="center"
        >
          <template #default="scope">
            <user-avatar
                :user-id="scope.row.userId"
                :size="36"
            />
          </template>
        </el-table-column>
        <el-table-column
            prop="userName"
            label="用户名称"
            min-width="80"
            align="center"
        />
        <el-table-column
            prop="loginName"
            label="登录名"
            min-width="100"
            align="center"
        />
        <el-table-column
            prop="roleTypeName"
            label="用户角色"
            min-width="96"
            align="center"
        />
        <el-table-column
            fixed="right"
            label="操作"
            width="220"
            align="center"
        >
          <template #default="scope">
            <el-button
                v-if="!isOrgAdminRole(scope.row.roleType)"
                type="success"
                text
                @click="setTenantUserAdmin(scope.row)"
            >
              <el-icon><TurnOff /></el-icon>
              <span style="font-size: 14px; font-weight: 500">
                设为管理员
              </span>
            </el-button>
            <el-button
                v-else
                type="danger"
                text
                @click="cancelTenantUserAdmin(scope.row)"
            >
              <el-icon><TurnOff /></el-icon>
              <span style="font-size: 14px; font-weight: 500">
                取消管理员
              </span>
            </el-button>
            <el-button
                type="warning"
                text
                @click="removeUser(scope.row.userId)"
            >
              <el-icon><Delete /></el-icon>
              <span style="font-size: 14px; font-weight: 500">移除</span>
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
          class="panel-pagination"
          v-model:current-page="tenantUserQuery.pageNo"
          v-model:page-size="tenantUserQuery.pageSize"
          :total="tenantUserTotal"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @current-change="getTenantUserList"
          @size-change="getTenantUserList"
      />
    </div>

    <!-- 租户表单抽屉 -->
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
            label="租户名称"
            prop="name"
        >
          <el-input
              v-model="form.name"
              placeholder="请输入租户名称"
              maxlength="200"
          />
        </el-form-item>
        <el-form-item
            label="账号数量"
            prop="accountCount"
        >
          <el-input-number
              v-model="form.accountCount"
              :min="1"
              :max="100000"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch
              v-model="form.status"
              :active-value="1"
              :inactive-value="-1"
              active-text="已启用"
              inactive-text="已停用"
              inline-prompt
          />
        </el-form-item>
        <el-form-item label="截止时间">
          <el-date-picker
              v-model="form.deadline"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="选择截止时间，为空表示不限制"
              style="width: 100%"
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

    <!-- 新建用户抽屉 -->
    <el-drawer
        v-model="userFormVisible"
        title="新建用户"
        direction="ltr"
        size="40%"
        :close-on-click-modal="false"
    >
      <el-form
          :model="userForm"
          :rules="userFormRules"
          ref="userFormRef"
          label-width="90px"
      >
        <el-form-item
            label="用户名"
            prop="name"
        >
          <el-input
              v-model="userForm.name"
              placeholder="请输入用户名"
              maxlength="50"
          />
        </el-form-item>
        <el-form-item
            label="登录名"
            prop="loginName"
        >
          <el-input
              v-model="userForm.loginName"
              placeholder="请输入登录名"
              maxlength="50"
          />
        </el-form-item>
        <el-form-item
            label="手机号"
            prop="phone"
        >
          <el-input
              v-model="userForm.phone"
              placeholder="请输入手机号"
              maxlength="11"
          />
        </el-form-item>
        <el-form-item
            label="邮箱"
            prop="email"
        >
          <el-input
              v-model="userForm.email"
              placeholder="请输入邮箱"
              maxlength="100"
          />
        </el-form-item>
        <el-form-item
            label="性别"
            prop="sex"
        >
          <el-radio-group v-model="userForm.sex">
            <el-radio
                v-for="item in sexOptions"
                :key="item.value"
                :value="item.value"
            >
              {{ item.label }}
            </el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item
            label="状态"
            prop="status"
        >
          <el-switch
              v-model="userForm.status"
              :active-value="1"
              :inactive-value="-1"
              active-text="已启用"
              inactive-text="已停用"
              inline-prompt
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button
            type="primary"
            @click="submitUserForm"
        >保存</el-button>
        <el-button @click="closeUserForm">取消</el-button>
      </template>
    </el-drawer>

    <!-- 租户菜单配置抽屉 -->
    <el-drawer
        v-model="tenantMenuFormVisible"
        :title="tenantMenuFormTitle"
        direction="ltr"
        size="40%"
        :close-on-click-modal="false"
    >
      <div class="tenant-menu-box">
        <div class="tenant-menu-toolbar">
          <el-button
              link
              type="primary"
              size="small"
              @click="checkAllTenantMenu(true)"
          >全部勾选</el-button>
          <el-button
              link
              type="info"
              size="small"
              @click="checkAllTenantMenu(false)"
          >全部清空</el-button>
        </div>
        <div class="tenant-menu-tree">
          <el-tree
              ref="tenantMenuTreeRef"
              :data="tenantMenuTree"
              node-key="id"
              :props="tenantMenuTreeProps"
              show-checkbox
              :check-strictly="false"
              :indent="16"
              default-expand-all
              :expand-on-click-node="false"
          />
        </div>
      </div>
      <template #footer>
        <el-button
            type="primary"
            @click="submitTenantMenuForm"
        >保存</el-button>
        <el-button @click="closeTenantMenuForm">取消</el-button>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import {pageTenantListAPI, createTenantAPI, updateTenantAPI, deleteTenantAPI, queryTenantMenuIdsAPI, saveTenantMenusAPI, type TenantForm, type TenantQuery, type TenantRow, type TenantMenuSaveForm} from '@/api/manage/sys/tenant';
import {addTenantUserAPI, pageTenantUserListAPI, removeTenantUserAPI, updateTenantUserAPI, type TenantUserQuery, type TenantUserRow} from '@/api/manage/sys/tenantUser';
import {tenantMenuTreeAPI, type MenuTreeRow} from '@/api/manage/sys/menu';
import {createUserAPI, type UserForm} from '@/api/manage/sys/user';
import {ElMessage, ElMessageBox} from 'element-plus';
import type { FormInstance, FormRules, TreeInstance, TableInstance } from 'element-plus';
import SelectUser from '@/components/SelectUser/index.vue';
import UserAvatar from '@/components/UserAvatar/index.vue';
import {nextTick, ref} from 'vue';
import {useRouter} from 'vue-router';
import {Delete} from "@element-plus/icons-vue";
import { isOk } from '@/types/api';

/**
 * select-user 组件暴露方法的最小契约
 */
interface SelectUserExpose {
  /**
   * 重新加载候选用户
   */
  reload: () => void;
}

/**
 * 租户菜单配置表单状态
 */
interface TenantMenuFormState {
  /**
   * 租户id
   */
  tenantId?: number;

  /**
   * 租户名称
   */
  tenantName: string;
}

const router = useRouter();

const list = ref<TenantRow[]>([]);
const tenantTableRef = ref<TableInstance | null>(null);
const total = ref<number>(0);
const loading = ref<boolean>(false);
const query = ref<TenantQuery>({ pageNo: 1, pageSize: 10, name: undefined });
const currentTenantId = ref<number | null>(null);
const currentTenantName = ref<string>('');
// 已选待加入用户 ID 数组
const selectedUserIds = ref<number[]>([]);
// 用户下拉组件引用，用于新建用户后刷新可选项
const selectUserRef = ref<SelectUserExpose | null>(null);
const sexOptions = [
  { value: 1, label: '男' },
  { value: 2, label: '女' }
];
const tenantUserList = ref<TenantUserRow[]>([]);
const tenantUserTotal = ref<number>(0);
const userLoading = ref<boolean>(false);
const tenantUserQuery = ref<TenantUserQuery>({ pageNo: 1, pageSize: 15 });
const formVisible = ref<boolean>(false);
const formTitle = ref<string | undefined>(undefined);
const formRef = ref<FormInstance | null>(null);
const form = ref<TenantForm>({ id: undefined, name: undefined, status: 1, accountCount: 10, deadline: undefined });
const formRules: FormRules<TenantForm> = {
  name: [{ required: true, trigger: 'blur', message: '请输入租户名称' }],
  accountCount: [{ required: true, trigger: 'blur', message: '请输入账号数量' }],
};
const userFormVisible = ref<boolean>(false);
const userFormRef = ref<FormInstance | null>(null);
const userForm = ref<UserForm>({ name: undefined, loginName: undefined, phone: undefined, email: undefined, sex: 1, status: 1 });
const userFormRules: FormRules<UserForm> = {
  name: [{ required: true, trigger: 'blur', message: '请输入用户名' }],
  loginName: [{ required: true, trigger: 'blur', message: '请输入登录名' }],
};
const tenantMenuFormVisible = ref<boolean>(false);
const tenantMenuFormTitle = ref<string>('');
const tenantMenuForm = ref<TenantMenuFormState>({ tenantId: undefined, tenantName: '' });
const tenantMenuTree = ref<MenuTreeRow[]>([]);
const tenantMenuTreeRef = ref<TreeInstance | null>(null);
// 租户菜单树叶子节点 id，用于全选与联动加载
const tenantMenuLeafIds = ref<number[]>([]);
const tenantMenuTreeProps = {label: 'name', children: 'children'};

getTenantList();
getTenantMenuTree();

/**
 * 分页查询租户列表
 */
function getTenantList(): void {
  loading.value = true;
  pageTenantListAPI(query.value).then(res => {
    if (!isOk(res)) {
      loading.value = false;
      return;
    }
    list.value = res.data.rows || [];
    total.value = res.data.total;
    loading.value = false;
    // 列表刷新后恢复原选中租户的选中状态
    restoreTenantSelection();
  })
}

/**
 * 恢复左侧租户表格的选中行，并同步右侧标题的租户名称
 */
function restoreTenantSelection(): void {
  if (currentTenantId.value == null) {
    return;
  }
  nextTick(() => {
    const row = list.value.find(item => item.id === currentTenantId.value);
    if (!row) {
      return;
    }
    tenantTableRef.value?.setCurrentRow(row);
    currentTenantName.value = row.name ?? '';
  });
}

/**
 * 搜索租户
 */
function handleSearch(): void {
  query.value.pageNo = 1;
  getTenantList();
}

/**
 * 重置租户查询条件并重新查询
 */
function handleResetQuery(): void {
  query.value.name = undefined;
  handleSearch();
}

/**
 * 选中租户
 * @param row 租户行数据
 */
function selectTenantRow(row?: Partial<TenantRow> | null): void {
  if (!row || row.id === currentTenantId.value) {
    return;
  }
  currentTenantId.value = row.id ?? null;
  currentTenantName.value = row.name ?? '';
  getTenantUserList();
}

/**
 * 分页查询当前租户下的用户
 */
function getTenantUserList(): void {
  if (currentTenantId.value == null) {
    return;
  }
  userLoading.value = true;
  tenantUserQuery.value.tenantId = currentTenantId.value;
  pageTenantUserListAPI(tenantUserQuery.value).then(res => {
    userLoading.value = false;
    if (!isOk(res)) {
      return;
    }
    tenantUserList.value = res.data.rows || [];
    tenantUserTotal.value = res.data.total;
  })
}

/**
 * 提交加入用户
 * @param userIds 选中的用户id集合
 */
function submitAddUser(userIds?: number | string | (number | string)[] | null): void {
  // 多选为 id 数组，标量按单元素收口
  const list = Array.isArray(userIds) ? userIds : (userIds === null || userIds === undefined ? [] : [userIds]);
  if (currentTenantId.value == null || list.length === 0) {
    return;
  }
  const data = {
    tenantId: currentTenantId.value,
    userIds: list.join(','),
  };
  addTenantUserAPI(data).then(res => {
    if (!isOk(res)) {
      return;
    }
    ElMessage.success('添加成功');
    selectedUserIds.value = [];
    getTenantUserList();
  })
}

/**
 * 从当前租户移除用户
 * @param id 用户id
 */
function removeUser(id?: number): void {
  ElMessageBox.confirm('是否确定从此租户移除该用户?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(() => {
    const data = {
      tenantId: currentTenantId.value ?? undefined,
      userId: id,
    };
    removeTenantUserAPI(data).then(res => {
      if (!isOk(res)) {
        return;
      }
      ElMessage.success('移除成功');
      getTenantUserList();
    })
  }).catch(() => {
  })
}

/**
 * 取消租户用户组织管理员角色
 * @param row 租户用户行数据
 */
function cancelTenantUserAdmin(row: Partial<TenantUserRow>): void {
  if (currentTenantId.value == null || !row || row.userId == null) {
    return;
  }
  const tenantIdValue = currentTenantId.value;
  const userIdValue = row.userId;
  ElMessageBox.confirm('是否确定取消用户【' + row.userName + '】的组织管理员角色?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(() => {
    const data = {
      tenantId: tenantIdValue,
      userId: userIdValue,
      roleType: 1,
    };
    updateTenantUserAPI(data).then(res => {
      if (!isOk(res)) {
        return;
      }
      ElMessage.success('取消组织管理员成功');
      getTenantUserList();
    })
  }).catch(() => {
  })
}

/**
 * 设为组织管理员
 * @param row 租户用户行数据
 */
function setTenantUserAdmin(row: Partial<TenantUserRow>): void {
  if (currentTenantId.value == null || !row || row.userId == null) {
    return;
  }
  const tenantIdValue = currentTenantId.value;
  const userIdValue = row.userId;
  ElMessageBox.confirm('是否确定将用户【' + row.userName + '】设为组织管理员?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(() => {
    const data = {
      tenantId: tenantIdValue,
      userId: userIdValue,
      roleType: 2,
    };
    updateTenantUserAPI(data).then(res => {
      if (!isOk(res)) {
        return;
      }
      ElMessage.success('设为组织管理员成功');
      getTenantUserList();
    })
  }).catch(() => {
  })
}

/**
 * 查询租户菜单授权树
 */
function getTenantMenuTree(): void {
  tenantMenuTreeAPI().then(res => {
    if (!isOk(res)) {
      return;
    }
    tenantMenuTree.value = res.data || [];
    tenantMenuLeafIds.value = collectTenantMenuLeafIds(tenantMenuTree.value);
  })
}

/**
 * 收集租户菜单树叶子节点 id
 * @param nodes 租户菜单树
 * @returns 叶子节点 id
 */
function collectTenantMenuLeafIds(nodes: MenuTreeRow[] | undefined): number[] {
  const leafIds: number[] = [];
  const walk = (items: MenuTreeRow[]): void => items.forEach(item => {
    if (item.children && item.children.length) {
      walk(item.children);
    } else {
      leafIds.push(item.id);
    }
  });
  walk(nodes || []);
  return leafIds;
}

/**
 * 全部勾选或全部清空租户菜单
 * @param checked 是否勾选
 */
function checkAllTenantMenu(checked: boolean): void {
  if (!tenantMenuTreeRef.value) {
    return;
  }
  if (!checked) {
    tenantMenuTreeRef.value.setCheckedKeys([]);
    return;
  }
  // 联动只设叶子节点，父节点由 el-tree 推导，避免半选父被全选
  tenantMenuTreeRef.value.setCheckedKeys(tenantMenuLeafIds.value);
}

/**
 * 按租户已授权菜单 id 回填勾选
 * @param menuIds 菜单 id 列表
 */
function applyTenantMenuChecked(menuIds: number[]): void {
  if (!tenantMenuTreeRef.value) {
    return;
  }
  // 只回填叶子节点，父节点由 el-tree 推导
  const leafIdSet = new Set(tenantMenuLeafIds.value);
  const leafChecked = menuIds.filter(id => leafIdSet.has(id));
  tenantMenuTreeRef.value.setCheckedKeys(leafChecked);
}

/**
 * 读取当前勾选的租户菜单 id，含半选父节点
 * @returns 勾选与半选节点 id
 */
function collectCheckedTenantMenuIds(): number[] {
  if (!tenantMenuTreeRef.value) {
    return [];
  }
  // el-tree 键类型为 string|number，本树 id 均为数值
  const checkedKeys = tenantMenuTreeRef.value.getCheckedKeys() as number[];
  const halfCheckedKeys = tenantMenuTreeRef.value.getHalfCheckedKeys() as number[];
  return [...checkedKeys, ...halfCheckedKeys];
}

/**
 * 打开租户菜单配置抽屉并回填已授权菜单
 * @param row 租户行数据
 */
function openTenantMenuConfig(row: Partial<TenantRow>): void {
  if (!row || row.id == null) {
    return;
  }
  const tenantIdValue = row.id;
  queryTenantMenuIdsAPI({ id: tenantIdValue }).then(res => {
    if (!isOk(res)) {
      return;
    }
    tenantMenuForm.value = { tenantId: tenantIdValue, tenantName: row.name ?? '' };
    tenantMenuFormTitle.value = '菜单配置 - ' + row.name;
    tenantMenuFormVisible.value = true;
    const menuIds = res.data || [];
    nextTick(() => {
      applyTenantMenuChecked(menuIds);
    });
  })
}

/**
 * 关闭租户菜单配置抽屉
 */
function closeTenantMenuForm(): void {
  if (tenantMenuTreeRef.value) {
    tenantMenuTreeRef.value.setCheckedKeys([]);
  }
  tenantMenuFormVisible.value = false;
}

/**
 * 提交租户菜单授权
 */
function submitTenantMenuForm(): void {
  if (tenantMenuForm.value.tenantId == null) {
    return;
  }
  const menuIds = collectCheckedTenantMenuIds();
  // 菜单 id 以逗号串传递，后端绑定 List<Long>
  const data: TenantMenuSaveForm = {
    id: tenantMenuForm.value.tenantId,
    menuIds: menuIds.join(','),
  };
  saveTenantMenusAPI(data).then(res => {
    if (!isOk(res)) {
      return;
    }
    ElMessage.success('租户菜单保存成功');
    closeTenantMenuForm();
  })
}

/**
 * 判断租户用户角色是否为组织管理员
 * @param roleType 角色类型
 * @returns 是否为组织管理员
 */
function isOrgAdminRole(roleType?: number | null): boolean {
  if (roleType == null) {
    return false;
  }
  return (roleType & 2) === 2;
}

/**
 * 打开新建用户抽屉
 */
function openCreateUserForm(): void {
  if (currentTenantId.value == null) {
    return;
  }
  userForm.value = { name: undefined, loginName: undefined, phone: undefined, email: undefined, sex: 1, status: 1 };
  userFormVisible.value = true;
}

/**
 * 关闭新建用户抽屉
 */
function closeUserForm(): void {
  userFormVisible.value = false;
}

/**
 * 提交新建用户表单，用户直接归属当前选中租户
 */
async function submitUserForm(): Promise<void> {
  const valid = await userFormRef.value?.validate().catch(() => false);
  if (!valid) {
    return;
  }
  const data: UserForm = {
    ...userForm.value,
    tenantId: currentTenantId.value ?? undefined,
  };
  createUserAPI(data).then(res => {
    if (!isOk(res)) {
      return;
    }
    ElMessage.success('用户创建成功');
    closeUserForm();
    getTenantUserList();
    // 账号数量变化，刷新左侧租户列表
    getTenantList();
    // 刷新下拉可选用户
    selectUserRef.value?.reload();
  })
}

/**
 * 打开新建租户抽屉
 */
function openCreateForm(): void {
  form.value = { id: undefined, name: undefined, status: 1, accountCount: 10, deadline: undefined };
  formTitle.value = '新建租户';
  formVisible.value = true;
}

/**
 * 打开修改租户抽屉
 * @param row 租户行数据
 */
function openUpdateForm(row: Partial<TenantRow>): void {
  form.value = {
    id: row.id,
    name: row.name,
    status: row.status,
    accountCount: row.accountCount,
    deadline: row.deadline,
  };
  formTitle.value = '修改租户';
  formVisible.value = true;
}

/**
 * 关闭租户抽屉
 */
function closeForm(): void {
  formVisible.value = false;
}

/**
 * 提交租户表单（新增/修改）
 */
async function submitForm(): Promise<void> {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) {
    return;
  }
  const api = form.value.id ? updateTenantAPI : createTenantAPI;
  api(form.value).then(res => {
    if (!isOk(res)) {
      return;
    }
    ElMessage.success(form.value.id ? '修改成功' : '创建成功');
    closeForm();
    getTenantList();
  })
}

/**
 * 删除租户
 * @param row 租户行数据
 */
function deleteRow(row: Partial<TenantRow>): void {
  ElMessageBox.confirm('是否确定删除此租户?', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(() => {
    deleteTenantAPI({ id: row.id }).then(res => {
      if (!isOk(res)) {
        return;
      }
      ElMessage.success('删除成功');
      // 删除的是当前选中租户时，清空右侧用户列表
      if (currentTenantId.value === row.id) {
        currentTenantId.value = null;
        currentTenantName.value = '';
        tenantUserList.value = [];
        tenantUserTotal.value = 0;
      }
      getTenantList();
    })
  }).catch(() => {
  })
}

/**
 * 跳转到当前租户的配置页面
 * @param row 租户行数据
 */
function openConfig(row: Partial<TenantRow>): void {
  router.push({
    path: '/site/sys/tenant/config',
    query: {
      tenantId: row.id,
      tenantName: row.name,
    },
  });
}
</script>

<style scoped lang="scss">
.app-container {
  display: flex;
  align-items: stretch;
  gap: $spacing-md;
  height: calc(100vh - $nav-height);
  overflow: hidden;
}
// 两栏为 flex 列，分页靠右由 .panel-pagination 提供
.tenant-box,
.tenant-user-box {
  min-width: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;

  > * {
    flex: none;
  }
}
.tenant-box {
  flex: 0 0 55%;
  width: 55%;

  > :deep(.tenant-table) {
    flex: 1 1 0;
    min-height: 0;
  }
}
.tenant-user-box {
  flex: 1 1 45%;
  width: 45%;

  > :deep(.tenant-user-table) {
    flex: 1 1 0;
    min-height: 0;
  }
}
.query-filter {
  margin-bottom: $spacing-sm;
}

.query-actions {
  display: flex;
  align-items: center;
  margin-bottom: $spacing-sm;
}

.query-actions-right {
  margin-left: auto;
}
.user-toolbar {
  display: flex;
  align-items: center;
  margin-bottom: $spacing-sm;
  .user-title {
    flex: none;
    font-size: 14px;
    color: $color-text-primary;
    margin-right: $spacing-sm;
    white-space: nowrap;
  }
  .user-select {
    flex: 1;
    min-width: 0;
  }
}
.tenant-menu-box {
  width: 100%;
  .tenant-menu-toolbar {
    display: flex;
    justify-content: flex-end;
    margin-bottom: $spacing-xs;
  }
  .tenant-menu-tree {
    max-height: calc(100vh - 180px);
    overflow-x: hidden;
    overflow-y: auto;
  }
}
</style>
