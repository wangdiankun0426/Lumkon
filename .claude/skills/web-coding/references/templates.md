# lumkon-ui 前端代码模板（生成新文件前必读）

配套规范：`.claude/skills/web-coding/SKILL.md`（禁止项/必须项/红线）。

## 1. 页面模板（CRUD 管理页，参考 `manage/system/dept.vue`）

```vue
<template>
  <div class="app-container">
    <!-- 顶部按钮 -->
    <el-button type="primary" @click="openCreateForm()">
      <el-icon><Plus /></el-icon>新建
    </el-button>

    <!-- 数据表格 -->
    <el-table :data="list" ref="tableRef" v-loading="loading">
      <el-table-column prop="name" label="名称" min-width="160" align="left"/>
      <el-table-column prop="statusName" label="状态" width="100" align="center"/>
      <el-table-column prop="createdByName" label="创建人" width="120" align="center"/>
      <el-table-column prop="createdDt" label="创建时间" width="180" align="center"/>
      <el-table-column fixed="right" label="操作" width="160" align="center">
        <template #default="scope">
          <el-button type="success" text @click="openUpdateForm(scope.row)">修改</el-button>
          <el-button type="danger" text @click="deleteRow(scope.row.id)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <el-pagination
        v-model:current-page="query.pageNo"
        v-model:page-size="query.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        @current-change="getList"
        @size-change="getList"
    />

    <!-- 表单抽屉/弹窗 -->
    <el-drawer v-model="formVisible" :title="formTitle" direction="ltr" size="40%">
      <el-form :model="form" :rules="formRules" ref="formRef" label-width="auto">
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入名称"/>
        </el-form-item>
      </el-form>
      <form-tip
          :tips="[
            '名称为必填项，建议简明体现用途；',
            '状态关闭后该记录将不再可用。'
          ]"
      />
      <template #footer>
        <el-button type="primary" @click="submitForm">保存</el-button>
        <el-button @click="closeForm">取消</el-button>
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import {pageXxxListAPI, createXxxAPI, updateXxxAPI, deleteXxxAPI, type XxxRow, type XxxForm} from '@/api/xxx/xxx';
import {ElMessage, ElMessageBox} from 'element-plus';
import type {FormInstance, FormRules} from 'element-plus';
import {nextTick, ref} from 'vue';
import {isOk} from '@/types/api';
import FormTip from '@/components/FormTip/index.vue';

const formRef = ref<FormInstance | null>(null);
const list = ref<XxxRow[]>([]);
const total = ref<number>(0);
const loading = ref<boolean>(false);
const query = ref({ pageNo: 1, pageSize: 10 });
const formVisible = ref<boolean>(false);
const formTitle = ref<string>('');
const form = ref<XxxForm>({ name: '' });
const formRules: FormRules<XxxForm> = {
  name: [{ required: true, trigger: "blur", message: "请输入名称" }]
};

getList();

/**
 * 分页查询列表
 */
function getList(): void {
  loading.value = true;
  pageXxxListAPI(query.value).then(res => {
    if (!isOk(res)) return;
    list.value = res.data.rows || [];
    total.value = res.data.total;
    loading.value = false;
  })
}

/**
 * 提交表单（新增/修改）
 */
async function submitForm(): Promise<void> {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;
  const data = { ...form.value };
  const api = data.id ? updateXxxAPI : createXxxAPI;
  api(data).then(res => {
    if (!isOk(res)) return;
    ElMessage.success(data.id ? "修改成功" : "创建成功");
    closeForm();
    getList();
  })
}

/**
 * 删除数据（带确认）
 */
function deleteRow(id: number): void {
  ElMessageBox.confirm('是否确定删除?', '提示', {
    confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning',
  }).then(() => {
    deleteXxxAPI({ id }).then(res => {
      if (!isOk(res)) return;
      ElMessage.success("删除成功");
      getList();
    })
  }).catch(() => {})
}
</script>

<style scoped lang="scss">
</style>
```

**页面规范**：
- 结构严格：`<template>` → `<script setup lang="ts">` → `<style scoped lang="scss">`
- 顶层容器 `class="app-container"`（布局容器/弹窗/全屏预览除外）
- 分页数据取自 `res.data.rows` / `res.data.total`
- 表单校验用模板 ref：`const formRef = ref<FormInstance | null>(null)` + `<el-form ref="formRef">`，禁止 `getCurrentInstance().proxy.$refs`；校验规则 `{ required, trigger: "blur", message }`（中文）
- 删除用 `ElMessageBox.confirm`，成功用 `ElMessage.success`，失败由 request.ts 统一提示
- 图标：`<el-icon><Plus /></el-icon>`，图标组件从 `@element-plus/icons-vue` 按需导入（已在 main.ts 全局注册可直接用 `<Plus />`）
- 新增/修改编辑表单统一用左侧抽屉（`<el-drawer>` + `direction="ltr"`，参考 `role.vue`/`user.vue`/`dept.vue`），新建与"修改"操作打开同款抽屉
- 函数加中文 JSDoc 注释，注释在代码上方；只写一眼看不出来的核心信息（注释规范见 SKILL.md）

实际页面示例（参考现有代码）：
- `src/pages/manage/system/user.vue`、`dept.vue`、`role.vue`、`notice.vue`（后台管理 CRUD）
- `src/pages/kb/document/index.vue`、`src/pages/llm/agent/index.vue`（业务页）

### 1.1 表单解释面板（字段说明统一收口处）

**字段解释一律放抽屉/面板底部的解释面板，禁止在控件旁写内联说明**（`el-text` 小注、灰色 tips div、淡彩提示块等全部禁止，见 SKILL.md 禁止项 21）。解释面板统一用公共组件 `@/components/FormTip/index.vue`，禁止手写 `el-alert` + `.form-tip` 结构或在页面里复制其样式。位置在 `el-form` 之后、`#footer` 之前：

```vue
<form-tip
    :tips="[
      '降级模型在调用失败时按选择顺序依次尝试；',
      '额外重试次数为 0 表示关闭重试。'
    ]"
    :warn-tips="['类型一经创建不可修改，请谨慎选择。']"
/>
```

- `tips` 常规行字符串数组，`warn-tips` 谨慎操作类警示行字符串数组（橙色，追加在常规行之后）；两者皆空时组件自动隐藏，无需外层 `v-if`
- 文案一行一个字段/主题，行尾用「；」，末行用「。」；单行说明也用同一组件；条件文案在数组元素里写三元
- 布局微调（如 `margin-top`）用 class 挂在 `<form-tip>` 标签上透传到根 `el-alert`，禁止改组件内部字色/行高/间距配方
- 设计器浮层属性面板同样适用：解释面板放内容区底部，文案按节点类型用 computed 聚合成字符串数组传 `:tips`（先例 `views/workflowDesigner/PropertyDrawer.vue` 与 `views/flowDesigner/PropertyDrawer.vue` 的 `configTips`，末条标点归一在 computed 里做）
- 动态状态反馈（如条件表达式解析失败警告、校验问题清单）不属于字段解释，保留原有警示样式

### 1.2 管理端列表页检索模板（顶部查询卡片）

适用于后台管理 CRUD 列表页：有完整查询条件区、增删改操作。参考 `pages/orgMange/sys/user.vue`、`pages/orgMange/sys/message.vue`、`pages/busManage/flowTemplate/instance.vue`、`pages/llmMange/graph/entity/index.vue`。

```vue
<template>
  <div class="app-container">
    <!--查询条件-->
    <el-card class="query-filter">
      <el-form :model="query" label-width="auto">
        <el-row :gutter="16">
          <el-col :xs="24" :sm="12" :md="8">
            <el-form-item label="名称">
              <el-input v-model="query.name" clearable placeholder="请输入名称" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :sm="12" :md="8">
            <el-form-item label="状态">
              <el-select v-model="query.status" clearable placeholder="全部状态">
                <el-option
                    v-for="item in statusOptions"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </el-card>
    <!--操作按钮-->
    <div class="query-actions">
      <el-button v-hasPermi="['xxx:create']" type="primary" @click="openCreateForm">
        <el-icon><Plus /></el-icon>新建
      </el-button>
      <div class="query-actions-right">
        <el-button type="warning" @click="handleResetQuery">
          <el-icon><Refresh /></el-icon>重置
        </el-button>
        <el-button type="info" @click="handleGetList">
          <el-icon><Search /></el-icon>查询
        </el-button>
      </div>
    </div>
    <!--数据列表-->
    <el-table :data="list" height="calc(100vh - 315px)">
      <!-- 省略列定义 -->
    </el-table>
  </div>
</template>
```

```scss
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
```

**关键规则**：
- 查询条件一律放顶部 `el-card.query-filter`，禁止塞进标题栏 `*-header-right` 或工具栏
- 栅格固定 `:gutter="16"` + `:xs="24" :sm="12" :md="8"`（字段数可整行分配，如 6 列用 `:md="4"`）
- 主操作（新建/批量操作）放 `query-actions` 左侧，重置/查询包在 `query-actions-right`
- 条件控件统一 `clearable` + 中文占位（输入框「请输入…」、下拉「全部…」）
- 新增查询卡片与操作行后，表格 `calc(100vh - Npx)` 需同步扣减（经验增量约 100~125px，以页面实际布局为准）

### 1.3 用户端列表页检索模板（表头弹窗检索）

适用于个人工作台列表、抽屉/面板内的局部列表等空间受限场景。参考 `pages/home/flow/{myTodo,myDone,myApplication,copyMe}/index.vue`、`components/TaskTemplateDrawer/index.vue`、`components/FormTemplateDrawer/index.vue`。

```vue
<template>
  <div class="app-container">
    <!--操作按钮-->
    <div class="query-actions">
      <div class="query-actions-right">
        <el-button type="warning" @click="handleResetQuery">
          <el-icon><Refresh /></el-icon>重置
        </el-button>
        <el-button type="info" @click="handleGetList">
          <el-icon><Search /></el-icon>查询
        </el-button>
      </div>
    </div>
    <!--数据列表-->
    <el-table :data="list" height="calc(100vh - 168px)">
      <el-table-column prop="name" label="流程标题" align="center">
        <template #header>
          流程标题
          <el-popover :visible="searchFlag.name" placement="bottom" :width="200" trigger="click">
            <template #reference>
              <el-button
                  :type="searchFlag.name ? 'primary':'info'"
                  link
                  :icon="Search"
                  @click.stop="searchFlag.name = !searchFlag.name"
              />
            </template>
            <div>
              <el-input
                  v-model="query.name"
                  placeholder="请输入流程标题"
                  clearable
                  @input="handleGetList"
              />
            </div>
          </el-popover>
        </template>
      </el-table-column>
      <el-table-column prop="statusName" label="状态" align="center">
        <template #header>
          状态
          <el-popover :visible="searchFlag.status" placement="bottom" :width="200" trigger="click">
            <template #reference>
              <el-button
                  :type="searchFlag.status ? 'primary':'info'"
                  link
                  :icon="Search"
                  @click.stop="searchFlag.status = !searchFlag.status"
              />
            </template>
            <div>
              <el-select
                  v-model="query.statusList"
                  clearable
                  multiple
                  placeholder="请选择状态"
                  @change="handleGetList"
              >
                <el-option
                    v-for="item in statusOptions"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                />
              </el-select>
            </div>
          </el-popover>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>
```

```ts
const query = ref<XxxQuery>({
  pageNo: 1,
  pageSize: 30,
  name: undefined,
  statusList: undefined
});
const searchFlag = ref({ name: false, status: false });

/**
 * 重置查询条件
 */
function handleResetQuery(): void {
  query.value.pageNo = 1;
  query.value.pageSize = 30;
  query.value.name = undefined;
  query.value.statusList = undefined;
  searchFlag.value.name = false;
  searchFlag.value.status = false;
  handleGetList();
}
```

**关键规则**：
- 检索入口收进表头，一个可检索列对应一个 `searchFlag` 字段；顶部不再放常驻输入框/下拉
- 弹层固定 `placement="bottom" :width="200" trigger="click"`，按钮 `link` + `:type="flag ? 'primary':'info'"` + `@click.stop`
- 输入框用 `@input`、下拉用 `@change` 触发查询，弹层内不再放查询按钮
- 重置时同步把所有 `searchFlag` 置 `false`，关闭全部弹层
- 抽屉/面板变体：顶部只保留主操作按钮，检索全部走表头（参考两个 Drawer 组件），不保留常驻搜索框与查询/重置按钮
- 表格高度按顶部操作行高度同步调整（仅一行按钮时用户端模板为 `calc(100vh - 168px)`）

**选型**：后台管理、带新增/批量操作与多条件查询 → 1.2 管理端模板；个人工作台、抽屉内局部列表 → 1.3 用户端模板。同一列表不得混用两套。

### 1.4 卡片列表页模板（InfoCard）

适用于 AI 管理、业务管理下的卡片网格页，参考 `pages/llmMange/agent/index.vue`、`components/FormTemplatePanel/index.vue`、`pages/busManage/taskTemplate/index.vue`。

- 顶部为白底大卡片 header：标题 + 副标题 + 搜索框 + 新建按钮，样式复用现有 `xxx-header` 配方（`$bg-card` + `$border-color-light` + `$shadow-card`）
- 列表用 `InfoCard` 组件 + `grid-template-columns: repeat(5, minmax(0, 1fr))`，空态用 `el-empty`，分页保留
- **卡片操作按钮顺序统一：`修改`、`删除` 固定在最前，其余操作按业务顺序依次排列**，例如：
  - 表单模板：`修改 → 删除 → 设计 → 版本`
  - 任务模板：`修改 → 删除 → 参数`
  - 流程模板：`修改 → 删除 → 实例 → 设计`
  - 知识图谱：`修改 → 删除 → 文档 → 实体 → 关系 → 图谱 → ...`
- 没有修改/删除权限的卡片页（如用户端发起页）按原业务顺序排列，不强行补位
- 页面改为 flex 列布局时，分页容器用 `align-self: flex-end` 右对齐（全局 `.el-pagination` 的 `float: right` 对 flex 子项无效）

## 2. API 模板（参考 `api/manage/sys/user.ts`）

```ts
import { request } from '@/api/request';
import type { ApiResult, PageData } from '@/types/api';

/**
 * 用户列表行
 */
export interface UserRow {
  /**
   * 用户id
   */
  id: number;

  /**
   * 姓名
   */
  name: string;
}

/**
 * 分页查询用户列表
 * @param query 查询参数
 * @returns 分页信封
 */
export function pageUserListAPI(query: UserQuery): Promise<ApiResult<PageData<UserRow>> | undefined> {
  return request<PageData<UserRow>>({
    url: '/system/user/pageList',
    method: 'get',
    params: query
  });
}

/**
 * 创建用户
 * @param data 表单数据
 * @returns 新用户id信封
 */
export function createUserAPI(data: UserForm): Promise<ApiResult<number> | undefined> {
  return request<number>({
    url: '/system/user/create',
    method: 'post',
    params: data
  });
}
```

- 命名 `功能+API`：`pageXxxListAPI` / `createXxxAPI` / `updateXxxAPI` / `deleteXxxAPI` / `xxxDetailAPI` / `xxxTreeAPI`
- GET 与 POST **都用 `params`**；例外：文件上传、大文本保存（拼 URL 后可能超 8KB 触发 431），改用 `data` 且后端对应加 `@RequestBody`
- 每函数显式返回 `Promise<ApiResult<DTO> | undefined>`；blob 下载用 `requestBlob` 返回 `Promise<Blob | undefined>`；分页 data 用 `PageData<Row>`；无数据写接口 DTO 用 `null`
- DTO/Query 在本文件 export、逐字段中文块注释，字段以后端 bean/controller 查证为准禁止臆造；后端 `@JsonInclude(NON_NULL)` 的可空字段设可选 `?:`
- 每个函数加中文 JSDoc（只写描述不写类型标签）
- URL 与后端 `@RequestMapping` 保持一致

## 3. 路由注册（参考 `router/index.ts`）

- 模块路由文件：`src/router/<模块>.routes.ts`，导出 `const routes: RouteRecordRaw[]`
- 在 `router/index.ts` 导入并注入 `layoutRoutes[0].children`（`...xxxRoutes`）
- 页面级路由设置 `meta.title`（中文，用于页面标题与菜单）
- 组件懒加载：`component: () => import('@/pages/xxx/index')`
- 后台管理路由挂 `/manage` 下，可达性由后端菜单动态路由决定，未授权路径落 `/noPermission`

```ts
// router/xxx.routes.ts
import type { RouteRecordRaw } from 'vue-router';

const routes: RouteRecordRaw[] = [
  {
    path: '/xxx',
    name: 'xxx',
    component: () => import('@/pages/xxx/index'),
    meta: { title: 'xxx' },
    children: [
      { path: '/xxx/index', name: 'xxx', component: () => import('@/pages/xxx/index') }
    ]
  }
];

export default routes;
```

meta 可用字段已在 `src/types/router.d.ts` 增强：`title` / `icon` / `code` / `hidden`。

## 4. Vuex 模块

- 新模块必须 `namespaced: true`，并在 `store/index.ts` 注册；state 用工厂函数，mutations/actions/getters 标注 `MutationTree<S>`/`ActionTree<S, RootState>`/`GetterTree<S, RootState>`
- 登录态与 token 在 `user` 模块，getter 键表在 `store/typed.ts` 的 `LumkonGetters`（新增 getter 必须登记）
- 组件读 getter 用 `useGetter('user/getToken')`，非组件用 `getTyped(...)`，dispatch 字符串键保留

## 5. 性能与质量

- 列表渲染 `:key` 必须唯一
- 大组件或路由页面用 `() => import(...)` 懒加载
- 频繁切换用 `v-show`，条件渲染用 `v-if`
- `v-for` 与 `v-if` 禁止同元素使用
- 异步逻辑用 `async/await`，避免回调嵌套
