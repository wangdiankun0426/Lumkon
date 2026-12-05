<template>
  <div class="app-container">
    <div class="role-box">
      <el-button
          type="primary"
          v-hasPermi="['sys:role:create']"
          @click="openCreateRoleForm"
      >
        <el-icon><Plus /></el-icon>新建角色
      </el-button>
      <el-table
          :data="roleList"
          @current-change="selectRoleRow"
          highlight-current-row
          class="role-table"
          height="100%">
        <el-table-column
            prop="name"
            label="角色名称"
            width="200"
            align="center"
        />
        <el-table-column
            prop="dataScopeName"
            label="数据权限"
            width="300"
            align="center"
        />
        <el-table-column
            prop="statusName"
            label="状态"
            align="center"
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
            width="160"
            align="center"
        />
        <el-table-column
            prop="updatedByName"
            label="修改人"
            width="120"
            align="center"
        />
        <el-table-column
            prop="updatedDt"
            label="修改时间"
            width="160"
            align="center"
        />
        <el-table-column
            fixed="right"
            label="操作"
            width="140"
        >
          <template #default="scope">
            <el-button
                type="success"
                text
                v-hasPermi="['sys:role:update']"
                @click="openUpdateRoleForm(scope.row)"
            >
              <el-icon><Edit /></el-icon>
              <span style="font-size: 12px; font-weight: 500">
               修改
              </span>
            </el-button>
            <el-button
                type="danger"
                v-hasPermi="['sys:role:delete']"
                @click="deleteRole(scope.row.id)"
                text
            >
              <el-icon><Delete /></el-icon>
              <span style="font-size: 12px; font-weight: 500">
               删除
              </span>
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div>
        <el-pagination
            :current-page="roleQuery.pageNo"
            :page-size="roleQuery.pageSize"
            :page-sizes="rolePageSizes"
            :background="true"
            layout="total, sizes, prev, pager, next, jumper"
            :total="roleTotal"
            @size-change="rolePageChangeSize"
            @current-change="rolePageChangeNo"
        />
      </div>
    </div>
    <!--右边用户列表-->
    <div class="role-user-box">
      <select-user
          v-model="selectedUserIds"
          multiple
          :disabled="currentRoleId == null"
          placeholder="请选择要添加的用户"
          v-hasPermi="['sys:roleUser:add']"
          @change="submitAddUser"
          style="width: 100%;"
      />
      <el-table
          :data="roleUserList"
          class="role-user-table"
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
            label="用户名"
            width="120"
            align="center"
        />
        <el-table-column
            prop="loginName"
            label="登录名"
            align="center"
        />
        <el-table-column
            fixed="right"
            label="操作"
            width="100px"
        >
          <template #default="scope">
            <el-button
                type="warning"
                text
                v-hasPermi="['sys:roleUser:remove']"
                @click="removeUser(scope.row.userId)"
            >
              <el-icon><TurnOff /></el-icon>
              <span style="font-size: 12px; font-weight: 500">
               移除
              </span>
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div>
        <el-pagination
            :current-page="roleUserQuery.pageNo"
            :page-size="roleUserQuery.pageSize"
            :page-sizes="roleUserPageSizes"
            :background="true"
            layout="total, sizes, prev, pager, next"
            :total="roleUserTotal"
            @size-change="roleUserPageChangeSize"
            @current-change="roleUserPageChangeNo"
        />
      </div>

    </div>
  </div>

  <!--角色表单抽屉-->
  <el-drawer
      v-model="roleFormVisible"
      :title="roleFormTitle"
      direction="ltr"
      size="40%"
      :before-close="closeRoleForm"
      :close-on-click-modal="false"
  >
    <el-form
        ref="roleFormRef"
        :model="roleForm"
        :rules="roleFormRules"
        label-width="80px"
    >
      <el-form-item
          label="角色名称"
          prop="name"
      >
        <el-input
            v-model="roleForm.name"
            placeholder="请输入角色名称"
        />
      </el-form-item>
      <el-form-item label="数据权限">
        <el-select
            v-model="roleForm.dataScope"
            placeholder="选择数据权限"
        >
          <el-option
              v-for="item in dataScopeOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item
          v-if="roleForm.dataScope === 5"
          label="数据部门"
      >
        <select-dept
            v-model="roleForm.deptIds"
            multiple
            :check-strictly="true"
            placeholder="请选择自定义数据范围的部门"
        />
      </el-form-item>
      <el-form-item label="状态">
        <el-switch
            v-model="roleForm.status"
            :active-value="1"
            :inactive-value="-1"
            active-text="已启用"
            inactive-text="已停用"
            inline-prompt
        />
      </el-form-item>
      <el-form-item label="菜单权限">
        <div class="menu-perm-box">
          <div class="menu-perm-toolbar">
            <el-button
                link
                type="primary"
                size="small"
                @click="checkAllMenu(true)"
            >全部勾选</el-button>
            <el-button
                link
                type="info"
                size="small"
                @click="checkAllMenu(false)"
            >全部清空</el-button>
          </div>
          <div class="menu-module-list">
            <el-tree
                ref="menuTreeRef"
                :data="menuTree"
                node-key="id"
                :props="menuTreeProps"
                show-checkbox
                :check-strictly="roleForm.menuCheckStrictly !== 1"
                :indent="16"
                default-expand-all
                :expand-on-click-node="false"
            />
          </div>
        </div>
      </el-form-item>
      <el-form-item label="父子联动">
        <el-switch
            v-model="roleForm.menuCheckStrictly"
            :active-value="1"
            :inactive-value="0"
            active-text="联动"
            inactive-text="独立"
            inline-prompt
        />
      </el-form-item>
      <form-tip
          :tips="[
            '角色名称为必填项，建议体现职责范围，如「系统管理员」、「本部门员工」；',
            '数据权限决定该角色下用户可查看的数据范围，请按业务需要谨慎选择；',
            '选择「自定义数据」时需勾选具体部门，用户仅可见所选部门的数据；',
            '菜单权限按模块勾选，决定该角色下用户可进入的功能菜单；',
            '父子联动开启时勾选父菜单会同步勾选子菜单，关闭后可独立勾选；',
            '角色创建后可在右侧用户列表中为该角色添加用户；',
            '删除角色前请先移除该角色下的所有用户；',
            '状态关闭后该角色将无法使用，已绑定该角色的用户将失去对应权限。'
          ]"
      />
    </el-form>
    <template #footer>
      <div class="drawer-footer">
        <el-button
            type="primary"
            @click="submitRoleForm"
        >保存</el-button>
        <el-button @click="closeRoleForm">取消</el-button>
      </div>
    </template>
  </el-drawer>

</template>

<script setup lang="ts">
import {createRoleAPI, pageRoleListAPI, updateRoleAPI, deleteRoleAPI, detailRoleAPI, type RoleForm, type RoleRow} from '@/api/manage/sys/role';
import {pageRoleUserListAPI, addUserAPI, removeUserAPI, type RoleUserQuery, type RoleUserRow} from '@/api/manage/sys/roleUser';
import {roleMenuTreeAPI, type MenuTreeRow} from '@/api/manage/sys/menu';
import {ElMessage, ElMessageBox} from "element-plus";
import type { FormInstance, FormRules, TreeInstance } from 'element-plus';
import SelectUser from '@/components/SelectUser/index.vue';
import SelectDept from '@/components/SelectDept/index.vue';
import {nextTick, ref} from 'vue';
import { isOk } from '@/types/api';
import UserAvatar from "@/components/UserAvatar/index.vue";
import FormTip from '@/components/FormTip/index.vue';

/**
 * 角色表单状态，菜单与部门 id 集合仅在页面内维护，提交时拼逗号串
 */
interface RoleFormState {
  /**
   * 角色id
   */
  id?: number;

  /**
   * 角色名称
   */
  name?: string;

  /**
   * 数据范围，1-5
   */
  dataScope?: number;

  /**
   * 状态，1 启用 0 停用
   */
  status?: number;

  /**
   * 菜单勾选是否联动，1 联动 0 独立
   */
  menuCheckStrictly: number;

  /**
   * 自定义数据范围的部门id集合
   */
  deptIds: number[];
}

/**
 * 菜单树收集结果
 */
interface MenuIdSet {
  /**
   * 全部节点 id
   */
  allIds: number[];

  /**
   * 叶子节点 id
   */
  leafIds: number[];
}

const dataScopeOptions = [
  {value: 1, label: '仅本人数据'},
  {value: 2, label: '仅本部门数据'},
  {value: 3, label: '本部门及以下部门数据'},
  {value: 4, label: '所有数据'},
  {value: 5, label: '自定义数据'},
];
const roleList = ref<RoleRow[]>([]);
const roleForm = ref<RoleFormState>({
  id: undefined,
  name: undefined,
  dataScope: undefined,
  status: undefined,
  menuCheckStrictly: 1,
  deptIds: [],
});
const roleFormVisible = ref<boolean>(false);
const roleFormTitle = ref<string | undefined>('');
const roleFormRef = ref<FormInstance | null>(null);
const roleFormRules: FormRules<RoleFormState> = {
  name: [{ required: true, message: '请输入角色名称', trigger: 'blur' }],
};
const roleUserList = ref<RoleUserRow[]>([]);
const roleTotal = ref<number>(0);
const roleUserTotal = ref<number>(0);
const roleQuery = ref({
      pageNo: 1,
      pageSize: 30,
    });
const roleUserQuery = ref<RoleUserQuery>({
  pageNo: 1,
  pageSize: 30,
});
const rolePageSizes = [30,50,100];
const roleUserPageSizes = [30,50,100];
const currentRoleId = ref<number | null>(null);
// 已选待添加用户 ID 数组
const selectedUserIds = ref<number[]>([]);
// 角色授权菜单树，仅租户业务平台菜单
const menuTree = ref<MenuTreeRow[]>([]);
const menuTreeRef = ref<TreeInstance | null>(null);
// 菜单树全部与叶子节点 id，用于全选与联动
const menuAllIds = ref<number[]>([]);
const menuLeafIds = ref<number[]>([]);
// el-tree 节点字段映射
const menuTreeProps = {label: 'name', children: 'children'};

getRoleList();
getMenuList();

/**
 * 提交添加用户
 */
function submitAddUser(userIds?: number | string | (number | string)[] | null): void {
  // 多选为 id 数组，标量按单元素收口
  const list = Array.isArray(userIds) ? userIds : (userIds === null || userIds === undefined ? [] : [userIds]);
  const data = {
    roleId : currentRoleId.value ?? undefined,
    userIds: list.join(",")
  };
  addUserAPI(data).then(res => {
    if (!isOk(res)) {
      return ;
    }
    ElMessage.success("添加成功");
    // 清空下拉选择，避免下次重复提交
    selectedUserIds.value = [];
    getRoleUserList();
  })
}

/**
 * 查询角色列表
 */
function getRoleList(): void {
  pageRoleListAPI(roleQuery.value).then(res => {
    if (!isOk(res)) {
      return;
    }
    roleList.value = res.data.rows || [];
    roleTotal.value = res.data.total;
  })
}

/**
 * 查询角色授权菜单树
 */
function getMenuList(): void {
  roleMenuTreeAPI().then(res => {
    if (!isOk(res)) {
      return;
    }
    menuTree.value = res.data || [];
    const ids = collectMenuIds(menuTree.value);
    menuAllIds.value = ids.allIds;
    menuLeafIds.value = ids.leafIds;
  })
}

/**
 * 收集菜单树全部节点 id 与叶子节点 id
 * @param nodes 菜单树
 * @returns 全部与叶子节点 id
 */
function collectMenuIds(nodes: MenuTreeRow[]): MenuIdSet {
  const allIds: number[] = [];
  const leafIds: number[] = [];
  const walk = (items: MenuTreeRow[]): void => items.forEach(item => {
    allIds.push(item.id);
    if (item.children && item.children.length) {
      walk(item.children);
    } else {
      leafIds.push(item.id);
    }
  });
  walk(nodes || []);
  return { allIds, leafIds };
}

/**
 * 全部勾选或全部清空菜单
 * @param checked 是否勾选
 */
function checkAllMenu(checked: boolean): void {
  if (!menuTreeRef.value) {
    return;
  }
  if (!checked) {
    menuTreeRef.value.setCheckedKeys([]);
    return;
  }
  // 联动只设叶子节点，父节点由 el-tree 推导，避免半选父被全选
  if (roleForm.value.menuCheckStrictly === 1) {
    menuTreeRef.value.setCheckedKeys(menuLeafIds.value);
  } else {
    menuTreeRef.value.setCheckedKeys(menuAllIds.value);
  }
}

/**
 * 按角色已授权菜单 id 回填勾选
 * @param menuIds 菜单 id 列表
 */
function applyMenuChecked(menuIds: number[]): void {
  if (!menuTreeRef.value) {
    return;
  }
  if (roleForm.value.menuCheckStrictly === 1) {
    const leafIdSet = new Set(menuLeafIds.value);
    const leafChecked = menuIds.filter(id => leafIdSet.has(id));
    menuTreeRef.value.setCheckedKeys(leafChecked);
  } else {
    menuTreeRef.value.setCheckedKeys(menuIds);
  }
}

/**
 * 读取当前勾选的菜单 id，联动模式含半选父节点
 * @returns 勾选与半选节点 id
 */
function collectCheckedMenuIds(): number[] {
  if (!menuTreeRef.value) {
    return [];
  }
  // el-tree 键类型为 string|number，本树 id 均为数值
  const checkedKeys = menuTreeRef.value.getCheckedKeys() as number[];
  if (roleForm.value.menuCheckStrictly === 1) {
    const halfCheckedKeys = menuTreeRef.value.getHalfCheckedKeys() as number[];
    return [...checkedKeys, ...halfCheckedKeys];
  }
  return checkedKeys;
}

/**
 * 打开创建角色表单
 */
function openCreateRoleForm(): void {
  roleForm.value.id = undefined;
  roleForm.value.name = undefined;
  roleForm.value.dataScope = 1;
  roleForm.value.status = 1;
  roleForm.value.menuCheckStrictly = 1;
  roleForm.value.deptIds = [];
  roleFormTitle.value = "创建角色";
  roleFormVisible.value = true;
  nextTick(() => {
    if (menuTreeRef.value) {
      menuTreeRef.value.setCheckedKeys([]);
    }
  });
}

/**
 * 打开修改角色表单
 */
function openUpdateRoleForm(row: Partial<RoleRow>): void {
  detailRoleAPI({ id: row.id }).then(res => {
    if (!isOk(res)) {
      return;
    }
    const detail = res.data;
    roleForm.value.id = detail.id;
    roleForm.value.name = detail.name;
    roleForm.value.dataScope = detail.dataScope;
    roleForm.value.status = detail.status;
    roleForm.value.menuCheckStrictly = detail.menuCheckStrictly == null ? 1 : detail.menuCheckStrictly;
    roleForm.value.deptIds = detail.deptIds || [];
    roleFormTitle.value = "修改角色";
    roleFormVisible.value = true;
    nextTick(() => {
      applyMenuChecked(detail.menuIds || []);
    });
  });
}

/**
 * 关闭角色表单弹窗
 */
function closeRoleForm(): void {
  roleForm.value.name = undefined;
  roleForm.value.status = undefined;
  roleForm.value.deptIds = [];
  if (menuTreeRef.value) {
    menuTreeRef.value.setCheckedKeys([]);
  }
  roleFormTitle.value = undefined;
  roleFormVisible.value = false;
}

/**
 * 提交角色表单
 */
async function submitRoleForm(): Promise<void> {
  const valid = await roleFormRef.value?.validate().catch(() => false);
  if (!valid) {
    return;
  }
  const menuIds = collectCheckedMenuIds();
  const deptIds = roleForm.value.dataScope === 5 ? (roleForm.value.deptIds || []) : [];
  // 菜单与部门 id 以逗号串传递，后端绑定 List<Long>
  const data: RoleForm = {
    id: roleForm.value.id,
    name: roleForm.value.name,
    dataScope: roleForm.value.dataScope,
    status: roleForm.value.status,
    menuCheckStrictly: roleForm.value.menuCheckStrictly,
    menuIds: menuIds.join(','),
    deptIds: deptIds.join(','),
  };
  const api = data.id ? updateRoleAPI : createRoleAPI;
  api(data).then(res => {
    if (!isOk(res)) {
      return;
    }
    ElMessage.success(data.id ? "角色修改成功" : "角色创建成功");
    closeRoleForm();
    getRoleList();
  })
}

/**
 * 删除角色
 * @param id
 * */
function deleteRole(id?: number): void {
  ElMessageBox.confirm(
      '是否确定删除此角色?',
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
      }
  ).then(() => {
    const data: RoleForm = {
      id: id
    };
    deleteRoleAPI(data).then(() => {
      getRoleList();
      ElMessage.success("删除成功");
    })
  })
  .catch(() => {
  })
}

/**
 * 角色单选框选中
 * @param row
 */
function selectRoleRow(row?: Partial<RoleRow> | null): void {
  if (!row) {
    currentRoleId.value = null;
    roleUserList.value = [];
    roleUserTotal.value = 0;
    return;
  }
  currentRoleId.value = row.id ?? null;
  getRoleUserList();
}

function getRoleUserList(): void {
  roleUserQuery.value.roleId = currentRoleId.value ?? undefined;
  pageRoleUserListAPI(roleUserQuery.value).then(res => {
    if (!isOk(res)) {
      return;
    }
    roleUserList.value = res.data.rows || [];
    roleUserTotal.value = res.data.total;
  })
}

/**
 * 移除用户
 * @param id
 * */
function removeUser(id?: number): void {
  ElMessageBox.confirm(
      '是否确定移除此用户?',
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning',
      }
  ).then(() => {
    const data = {
      roleId: currentRoleId.value ?? undefined,
      userId: id
    };
    removeUserAPI(data).then(res => {
      if (!isOk(res)) {
        return ;
      }
      getRoleUserList();
      ElMessage.success("移除成功");
    })
  })
  .catch(() => {
  })
}

/**
 * 分页查询更改数量
 * @param pageSize
 */
function rolePageChangeSize(pageSize: number): void {
  roleQuery.value.pageSize = pageSize;
  getRoleList();
}

/**
 * 分页查询更改页码
 * @param pageNo
 */
function rolePageChangeNo(pageNo: number): void {
  roleQuery.value.pageNo = pageNo;
  getRoleList();
}

/**
 * 分页查询更改数量
 * @param pageSize
 */
function roleUserPageChangeSize(pageSize: number): void {
  roleUserQuery.value.pageSize = pageSize;
  getRoleUserList();
}

/**
 * 分页查询更改页码
 * @param pageNo
 */
function roleUserPageChangeNo(pageNo: number): void {
  roleUserQuery.value.pageNo = pageNo;
  getRoleUserList();
}
</script>

<style scoped lang="scss">
// 两栏等高，表格吃剩余高度
.app-container {
  display: flex;
  gap: $spacing-sm;
  min-height: 0;
}

.role-box,
.role-user-box {
  min-width: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;

  > * {
    flex: none;
  }
}

.role-box {
  flex: 0 0 66%;
}

.role-user-box {
  flex: 1 1 34%;
}

.role-box > :deep(.role-table),
.role-user-box > :deep(.role-user-table) {
  flex: 1 1 0;
  min-height: 0;
}

.role-box > .el-button {
  align-self: flex-start;
  margin-bottom: $spacing-sm;
}

.role-user-box .el-card {
  border: 0;
}
.menu-perm-box {
  width: 100%;
  .menu-perm-toolbar {
    display: flex;
    justify-content: flex-end;
    margin-bottom: $spacing-xs;
  }
  .menu-module-list {
    max-height: 320px;
    overflow-x: hidden;
    overflow-y: auto;
    padding-left: 20px;
  }
}
</style>
