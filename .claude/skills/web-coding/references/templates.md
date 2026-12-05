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

### 1.2 顶部查询卡片模板（siteManage/orgMange）

适用于 `pages/siteManage/**`、`pages/orgMange/**` 菜单下的 CRUD 列表页：有完整查询条件区、增删改操作。参考 `pages/orgMange/sys/user.vue`、`pages/orgMange/sys/message.vue`、`pages/orgMange/log/components/AuditEventPage.vue`、`pages/siteManage/sys/menu.vue`、`pages/siteManage/sys/tenant.vue`。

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
    <el-table class="fill-body" :data="list" height="100%">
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
- 条件控件统一 `clearable` + 中文占位（输入框「请输入…」、下拉「全部…」），一律不绑 `@change` / `@input` / `@keyup.enter` / `@clear` 查询事件，只能由「查询」按钮触发；本地过滤页维护「已应用条件」，点「查询」后再赋给过滤计算，重置同步清空
- 页面根容器写 `app-container is-fill`、表格写 `class="fill-body" height="100%"`：查询卡、操作行、分页保持内容高度，表格吃掉剩余高度；禁止手写 `calc(100vh - Npx)`，页头或间距再调整也不会留白/溢出

### 1.3 表头内嵌检索模板（llmMange/busManage/home 及抽屉弹窗）

适用于 `pages/llmMange/**`、`pages/busManage/**`、`pages/home/**` 菜单下的列表页，以及所有抽屉/弹窗内的表格；抽屉/弹窗表格本身没有检索条件时不加表头控件，也不补重置/查询按钮。检索控件统一内嵌在表头标题之后，禁止使用 `el-popover` 弹层。参考 `components/FlowTable/index.vue`、`components/DocumentTable/index.vue`、`pages/home/flow/{myTodo,myDone,myApplication,copyMe}/index.vue`、`pages/llmMange/workflow/instance.vue`、`pages/llmMange/graph/entity/index.vue`。

```vue
<template>
  <div class="app-container is-fill">
    <!--数据列表-->
    <el-table class="fill-body" :data="list" height="100%">
      <el-table-column prop="name" label="流程标题" align="center">
        <template #header>
          <div class="header-filter">
            <span>流程标题</span>
            <el-input
                v-if="searchVisible.name"
                ref="nameInputRef"
                v-model="query.name"
                class="header-search"
                size="small"
                clearable
                placeholder="检索"
                @clear="commitNameSearch"
                @keyup.enter="commitNameSearch"
                @blur="handleNameBlur"
                @keyup.esc="searchVisible.name = false"
            />
            <el-button
                v-else
                link
                :icon="Search"
                title="名称检索"
                @click.stop="toggleNameSearch"
            />
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="statusName" label="状态" align="center">
        <template #header>
          <div class="header-filter">
            <span>状态</span>
            <el-select
                v-if="searchVisible.status"
                v-model="query.statusList"
                class="header-select"
                clearable
                multiple
                collapse-tags
                placeholder="选择"
                @change="commitStatusSearch"
                @blur="handleStatusBlur"
                @keyup.esc="searchVisible.status = false"
            >
              <el-option
                  v-for="item in statusOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
              />
            </el-select>
            <el-button
                v-else
                link
                :icon="Search"
                title="状态检索"
                @click.stop="searchVisible.status = true"
            />
          </div>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>
```

```ts
import { nextTick, ref } from 'vue';
import type { InputInstance } from 'element-plus';

const query = ref<XxxQuery>({
  pageNo: 1,
  pageSize: 30,
  name: undefined,
  statusList: undefined
});
const searchVisible = ref({ name: false, status: false });
const nameInputRef = ref<InputInstance | null>(null);
// null 表示尚未检索，确保首次失焦无值也触发一次查询
const lastSearched = ref<{ name: string | undefined | null; status: string | undefined | null }>({
  name: null,
  status: null
});

/**
 * 展开名称检索并聚焦
 */
function toggleNameSearch(): void {
  searchVisible.value.name = !searchVisible.value.name;
  if (searchVisible.value.name) {
    nextTick(() => nameInputRef.value?.focus());
  }
}

/**
 * 表头检索回到第一页查询，分页回调保持原页码加载
 */
function handleSearch(): void {
  query.value.pageNo = 1;
  handleGetList();
}

/**
 * 提交名称检索：值未变化时跳过，避免回车与失焦重复请求
 */
function commitNameSearch(): void {
  if (query.value.name === lastSearched.value.name) return;
  lastSearched.value.name = query.value.name;
  handleSearch();
}

/**
 * 提交状态检索：值未变化时跳过，避免选择与失焦重复请求
 */
function commitStatusSearch(): void {
  const statusKey = (query.value.statusList || []).join(',') || undefined;
  if (statusKey === lastSearched.value.status) return;
  lastSearched.value.status = statusKey;
  handleSearch();
}

/**
 * 名称检索失焦：无值收起控件，有值保留展开
 */
function handleNameBlur(): void {
  if (!query.value.name) {
    searchVisible.value.name = false;
  }
  commitNameSearch();
}

/**
 * 状态检索失焦：无选中收起控件，有选中保留展开
 */
function handleStatusBlur(): void {
  if (!query.value.statusList?.length) {
    searchVisible.value.status = false;
  }
  commitStatusSearch();
}
```

**关键规则**：
- 检索入口一律内嵌表头，禁止 `el-popover` / 下拉弹层；一个可检索列对应一个 `searchVisible` 布尔字段
- 名称与编号是同一实体的两个字段时各占一列、各自独立检索（`name` / `instanceNo` 分别绑定并各自去重），禁止合并成一个「标题或编号」的 `keyword` 输入框挂在名称列下；先例 `components/FlowTable/index.vue`
- 图标与控件 `v-if`/`v-else` 互斥：收起时只显示 `link` + `:icon="Search"` 图标，展开后只显示控件本身，右侧不再保留图标
- 输入控件统一挂全局类名 `header-search`，下拉统一挂 `header-select`；高度（30px）、字号、不加粗由 `styles/element.scss` 全局接管，组件内只写各自宽度（如名称 200px、状态 100px），不得在组件内重复写高度/字号
- 全局表头单元格高度 50px（`.el-table__header th.el-table__cell`），内嵌控件在其中垂直居中
- 失焦行为统一：无值 → 收起控件；有值 → 保留展开态；两种情况都走去重提交
- 去重强制：每个检索列对应一个 `lastSearched` 值（初始 `null` 表示尚未检索），`enter`/`clear`/`change` 与 `blur` 统一调 `commitXxxSearch()`，值未变化直接 return，确保一次检索操作只发一次请求；禁止把 `handleGetList` 直接绑到多个事件
- 检索提交必须回第一页：新增 `handleSearch()` 内设 `pageNo = 1` 后调用列表加载函数，分页回调继续调原加载函数，禁止在加载函数内重置页码
- 下拉多选必须加 `collapse-tags`，防止选中多项撑爆表头
- 触发时机输入用 `enter`/`clear`/`blur`，下拉用 `change`/`blur`；弹层式的 `@input` 实时查询不再使用
- 无顶部检索区时禁止放重置/查询按钮，顶部只保留主操作按钮（新建/批量操作等）；检索全部走表头，页面头部卡只保留标题/副标题与主操作，禁止再放常驻关键词输入框（先例 `components/FlowListHeader/index.vue` 已移除搜索框，关键词并入 `components/FlowTable/index.vue` 的「流程标题」列表头）
- 表格高度交给 `fill-body` 弹性填充（`height="100%"`），不再按页头/分页手算 `calc(100vh - Npx)`；抽屉内表格用全局 `.drawer-fill` 包裹层（`height: 100%` + 表格 `flex: 1 1 0`），抽屉尺寸是视口百分比，写死 calc 必然溢出或留白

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
- 卡片页版面统一（参考 `busManage/taskTemplate` 与 `busManage/flowTemplate`）：根容器 `app-container is-fill`，卡片网格与 `el-empty` 加 `fill-body` 吃掉剩余高度，分页统一包进 `class="card-pagination"`（全局样式：`flex: none` + `align-self: flex-end` + `margin-top: $spacing-md`）落在右下角；禁止给网格写死 `calc(100vh - Npx)`，否则页头/间距一变分页位置就上下漂移

### 1.5 报表筛选栏模板（成本/模型用量/链路追踪）

适用于统计与可观测类报表页：`pages/llmMange/cost/index.vue`、`pages/llmMange/modelUsage/index.vue`、`pages/llmMange/trace/index.vue`、`pages/siteManage/monitor/**`。这类页面的筛选是**报表参数**，同时驱动趋势图、汇总卡与明细表，日期区间/月份控件宽度远超表头单元格，不能收进表头。

```vue
<el-date-picker v-model="month" type="month" placeholder="统计月份" value-format="YYYY-MM" :clearable="false" />
<el-select v-model="sceneFilter" placeholder="调用场景" clearable filterable style="width: 220px" />
```

```ts
watch([month, tenantFilter, sceneFilter], () => {
  query.pageNo = 1;
  loadStats();
});
```

**关键规则**：
- 筛选行常驻页面顶部工具栏（`xxx-toolbar`），不进表头、不套 `el-card.query-filter`，也不放重置/查询按钮
- 筛选变更由 `watch` 统一驱动、重查强制回 `pageNo = 1`；日期区间/月份这类必填参数不设 `clearable`，下拉统一 `clearable` + `filterable`
- 明细表放白底卡片内，`height="100%"` 由 `xxx-table-fill` 弹性填充，不写 `calc(100vh - Npx)`
- **不得为了套用 1.3 把筛选拆成「表头一部分、顶部一部分」**——报表参数必须与图表、汇总卡共用同一份状态，拆分会导致图表与明细口径不一致

**选型硬规则**：`pages/siteManage/**`、`pages/orgMange/**` 菜单页 → 1.2 顶部查询卡片，仅查询按钮触发；`pages/llmMange/**`、`pages/busManage/**`、`pages/home/**` 菜单页及所有抽屉/弹窗内表格 → 1.3 表头内嵌检索，没有顶部检索区时禁止放重置/查询按钮；统计/可观测报表页（筛选驱动图表与汇总）→ 1.5 报表筛选栏；卡片/磁贴列表页 → 1.4。按目录与页面性质判定，不按「管理端/用户端」主观判断；同一列表不得混用两套。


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
