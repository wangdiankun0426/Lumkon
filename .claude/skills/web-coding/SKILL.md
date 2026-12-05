---
name: web-coding
description: Lumkon 项目前端 Web（lumkon-ui，Vue3 PC 端）编码规范。新增或修改 lumkon-ui 的 src/**、vite.config.ts、.env.*、index.html、新增页面、写 Vue 组件或对接后端接口时触发。提供目录约定、禁止项、必须项、已有能力复用与红线；完整代码模板与视觉风格细则在 references/ 下，生成代码前必须先 Read 加载，禁止凭摘要编造模板。
---

# lumkon-ui 前端（Vue3 PC 端）编码规范

## 1. 触发边界

**适用**：`lumkon-ui/` 目录下 `src/**`、`vite.config.ts`、`.env.*`、`index.html` 的创建、修改。

**不适用**：纯文档、git 操作、`dist/`、`node_modules/`。

**强制加载规则（最高优先级）**：本文件只含规则摘要，**代码模板与视觉风格细则不在本文件内**。命中第 10 节导航表的任何场景时，必须先 Read 对应 references 文件，再动手写代码；禁止凭本文件摘要或记忆编造页面/组件模板或样式写法，违者按红线处理——返工。

## 2. 项目背景

- **类型**：Vue 3 PC 端Lumkon前端（含首页、AI 应用、知识库、知识图谱、流程中心、表单/流程设计器、后台管理）。
- **类型**：Vue `^3.5` + Vite `^8` + Element Plus `^2.14` + Vuex `^4.1.0` + Vue Router `^5.5` + **TypeScript（全量 strict，禁 `any`/`@ts-ignore`）**。
- **其他依赖**：axios、echarts `^6`、@kangc/v-md-editor、@vue-office/*、pdfjs-dist `^6`、highlight.js；日历组件 @fullcalendar 已随依赖升级移除；v-md-editor 与 @vue-office 的类型垫片在 `src/types/v-md-editor.d.ts` / `vue-office.d.ts`（只声明实测成员，扩展新用法时补垫片而不是调用点 as）。
- **类型闸门**：改完 `src/**` 必须跑 `npm run type-check`（vue-tsc --noEmit）零错误；tsconfig 关键约束——`.ts` 间相对/别名 import **无后缀**（例外：`formSchema.ts`/`formAction.ts`/`formEvent.ts`/`var/flowVariables.ts` 四个测试可达文件间用显式 `.ts` 后缀，node --test 原生 strip 需要）、`erasableSyntaxOnly`（禁 enum/namespace/参数属性，常量组用 `as const`）、`verbatimModuleSyntax`（纯类型必须 `import type`）、vuex 类型经 paths 指 `node_modules/vuex/types`。tests/*.test.ts 由 `npm test` 直跑。
- **升级后约定**：导航守卫用返回值放行或跳转，禁止声明 `next` 形参；`el-pagination` 尺寸写 `size="small"`，`small` 布尔属性已废弃；pdf.js worker 以 `?url` 导入赋给 `GlobalWorkerOptions.workerSrc`，禁用 `?worker`。
- **后端代理**：vite dev server 将 `/api` 代理到 `http://127.0.0.1:8000` 并去掉 `/api` 前缀。
- **响应约定**：后端返回 `{ code, message, data }`；`code===200` 成功，`code===601` 跳转 `/login`。
- **运行时变量**：后端基址 `process.env.BASE_HTTP_API`（由 Vite 按 mode 注入 `.env.dev` / `.env.prod` 的 `VITE_HTTP_BASE_API`，仓库无 `.env`）；DES 密钥不落前端配置，由 `getEncryptKeyAPI` 下发 `key` + `keyId` 后再 `des()` 加密。
- env 文件只在 Vite 启动时读取一次，改动后必须重启 dev 服务；`vite.config.ts` 的 `envBannerPlugin` 会在启动横幅打印实际 mode、接口基址与监听端口，dev 模式基址指向远程时输出黄色警告，排查接口环境问题先看该横幅。
- **身份与权限判定**：`utils/permissionUtil.ts` 的 `isSysAdmin()`（accountType===2）/ `isOrgAdmin()`（roleType&2）/ `checkPermi(perm)`，仅前端体验校验、后端强制；禁止用 `id === 101` 硬编码判定管理员。动态路由与按钮权限详则见 `references/permission.md`。

## 3. 目录与文件约定

| 类别 | 路径 | 命名 |
|---|---|---|
| 业务页面 | `src/pages/<模块>/[子模块/]<name>.vue` | camelCase.vue |
| 通用组件 | `src/components/<分组>/<name>.vue` | camelCase.vue |
| 图标组件 | `src/assets/icons/<name>.vue` | camelCase.vue |
| API 接口 | `src/api/<模块>/<name>.ts` | camelCase.ts |
| 路由模块 | `src/router/<name>.routes.ts` | kebab-case.routes.ts |
| Vuex 模块 | `src/store/modules/<name>.ts` | camelCase.ts |
| 工具函数 | `src/utils/<name>.ts` | camelCase.ts |
| 类型契约 | `src/types/<name>.ts` / `<name>.d.ts` | camelCase；interface 名 PascalCase |
| 样式 | `src/styles/<name>.scss` | camelCase.scss |
| 桌面端代码 | `src/desktop/<分层>/<name>` | camelCase，别名 `@desktop` |

业务模块：`home` / `chat` / `kb` / `kg` / `llm` / `flow` / `llmMange` / `busManage` / `siteManage` / `orgMange`（`orgMange` 下含 `system` / `log` / `form` / `kb` / `kg` / `llm` / `workflow` / `chat` 等后台管理子页）。

桌面端分层：`src/desktop/` 根放环境引导与 Tauri 能力桥接（env / useDesktopWindow / download / hotUpdate）及浮层控制条 titlebar.vue，`components/` 放两套形态共享小部件，`shell/` 放客户端独立外壳（index / topbar / sidebar），`pages/` 放路由适配容器。桌面代码与 Web 同树同 bundle，样式一律走 `--dsk-*` 语义令牌的 `$dsk-*` 映射，类名前缀统一 `dsk-` 且类名根对齐文件名；`src-tauri/` 只放 Rust 与打包脚本，禁止再放前端代码。

## 4. 禁止项（硬性）

1. 未经用户同意引入新的 UI 库、HTTP 库、状态管理库
2. 使用 Options API、`Vue.extend`、mixin、普通 `<script>` —— 业务组件必须 `<script setup lang="ts">`
3. 在 `.vue` 中写非 `scoped` 的 `<style>`（`src/styles/*.scss` 全局文件除外）
4. 业务样式中硬编码颜色/字号/间距，或直接写 `var(--xxx)` 消费 CSS 变量 —— 三层架构：主题色只在 `theme.scss` / `element.scss` 的 `:root` 定义，`variables.scss` 做同名 `$` 映射，`.vue` / `.scss` 消费层一律引用 `variables.scss` 的 `$` 变量（如 `$app-text-secondary`、`$ds-brand`、`$shell-nav-text`），禁止直接写 `var(--app-text-secondary)`；不随主题变化的字面值也禁止写死 `#fff`，用 `$color-text-white` 等 token。豁免：组件私有动态 CSS 变量（如 `:style` 绑定的 `--z`，非主题色）、JS/echarts 画布场景（SCSS 不可达，用模块内色板常量）
    - **自定义属性右值必须插值**：给 CSS 自定义属性（`--xxx`）赋 SCSS 变量时写 `--el-tag-bg-color: #{$ds-info-bg};`，禁止裸写 `--el-tag-bg-color: $ds-info-bg;`——SCSS 对自定义属性右值按原样字符串处理、不求值，裸写会把 `$ds-info-bg` 字面输出到 CSS 导致失效。普通声明直接写 `color: $ds-brand;` 即可，仅自定义属性右值与 `calc()` 内需要 `#{}`
    - **stylelint 强制**：以上三条红线由 `lumkon-ui/.stylelintrc.cjs` 静态拦截，提交前跑 `npm run lint:style`，退出码非 0 必须修复。消费层违规一律走 token 化治理，不得新增文件级豁免；`src/styles/**` 定义层与 `src/assets/icons/**` SVG 资源为永久豁免。组件私有动态 CSS 变量（如 `--z`）用 `// stylelint-disable-next-line function-disallowed-list` 行级豁免并注明原因；mask 遮罩的不透明色用 `$mask-opaque` 而非行级豁免
5. 直接调用 `axios` —— 必须从 `@/api/request` 引入
6. 硬编码 localStorage key 字符串 —— 用 `utils/keyUtils.ts#localStorageKey`
7. 自行生成、保存或硬编码 DES 密钥 —— 密钥只来自 `getEncryptKeyAPI` 响应、即用即弃，禁写入源码/env/日志
8. 在 console 输出 token、密码、明文、密钥等敏感信息
9. POST 接口用 `data` 传参（与后端约定相悖；例外：文件上传、大文本保存——拼 URL 后可能超 8KB 触发 431，如技能全文/表单 JSON 保存，必须 `data` + 后端 `@RequestBody`，先例 `api/form/form.ts#saveFormJsonAPI`、`api/llm/skill.ts`）
10. 为兼容旧逻辑新增 fallback、过渡层、shim、"如果不存在则"判断 —— 直接修改原代码
11. 为未发生场景预写 try/catch、错误边界、空值兜底 —— 仅在系统边界（用户输入、外部 API）做必要校验
12. 预先添加"为将来扩展预留"的抽象层、配置项、参数
13. 生成 README、CHANGELOG、设计文档等，除非用户明确要求
14. 在代码中使用 emoji
15. 改动 `request.ts` 中 `code===601` 跳转 `/login` 的行为，除非用户明确要求
16. 业务 CRUD 的新增/修改编辑表单用 `el-dialog` —— 统一用左侧抽屉 `el-drawer direction="ltr"`（详情查看等非编辑场景除外）
17. 在选择器规则块 `{}` 内部写注释（声明行之间、行尾），或逐条给样式属性加注释 —— CSS 注释只允许写在选择器上方，且只写核心信息（为什么/适配意图），详则 5.1
18. 注释复述代码本身已经表达的信息（"一眼就看明白的"），只为凑注释而注释
19. 变量/函数/参数等标识符使用 `snake_case` 或首字母大写 —— 统一首字母小写驼峰（组件名 PascalCase 除外）
20. 使用 `// ===== 标题 =====`、`// ==== 标题 ====` 等装饰性分隔线注释 —— 分组标题直接写普通 `// 标题`
21. 在表单控件旁写内联说明文案（`el-text` 小注、灰色 tips div、淡彩提示块等），或手写 `el-alert` + `.form-tip` 解释面板 —— 字段解释统一收口到抽屉/面板底部的公共组件 `@/components/FormTip/index.vue`，用法见 `references/templates.md` 的「表单解释面板」
22. 出现 `any`、`@ts-ignore`、`@ts-expect-error` 字样 —— 全量 strict 红线；必要 `as` 单点收口且上方中文注释；`isOk` 谓词的 false 分支会把可空信封收窄为 undefined 丢失业务字段，需要读 message 的失败分支用 `res && res.code === 200` 内联判断（先例 `utils/chunkUploadUtil.ts`）
23. 运行时对象 `defineProps({...})`、数组 `defineEmits([...])`、无泛型裸 `ref([])`、`proxy.$refs` —— 一律类型式：`withDefaults(defineProps<Props>(), {...})`、`defineEmits<{ 事件: [参数: 类型] }>()`、模板 ref `ref<InstanceType<typeof Comp> | null>(null)`、EP 组件用 `FormInstance` 等官方类型
24. 使用 `enum`、`namespace`、构造函数参数属性 —— tsconfig 开了 `erasableSyntaxOnly`，常量组用 `as const` 对象 + 联合类型
25. 人员检索条件用用户名输入框直填 —— 名称 LIKE 查询增加数据库压力，一律用 `@/components/SelectUser/index.vue` 选择用户后按 id 精确过滤，后端查询条件同步用 `actorId`/`userId` 等 id 等值条件，禁止保留名称模糊查询入口
26. 顶部查询卡片控件绑 `change`/`input`/`keyup.enter`/`clear` 自动查询 —— 顶部表单检索只由「查询」按钮触发；表头内嵌检索的 `change`/`blur`/`enter` 与报表筛选栏的 `watch` 自动查询不受此限制
27. 表头内嵌检索页放重置/查询按钮 —— 没有顶部检索区时这两个按钮无意义，顶部只保留主操作按钮；重置/查询按钮只在顶部查询卡片形态下出现
28. 表头检索 `enter`/`clear`/`change` 与 `blur` 直接绑同一个加载函数 —— 回车/选择后失焦会重复请求，且加载函数被分页回调复用无法重置页码；每列维护 `lastSearched`（初始 `null`）统一走 `commitXxxSearch()` 去重，另设 `handleSearch()` 设 `pageNo = 1` 后调加载函数，分页回调保持原函数
29. 把「暂不提供导出/导入」扩大成全局收敛 —— 该口径只针对**统计与监控报表**（成本/模型用量导出 CSV、评估报告导出），删除时前后端一并移除；**业务流程对象与文档的导入导出属于产品能力，不得连带删除**，先例 `api/workflow/template.ts` 的 `exportWorkflowAPI`/`importWorkflowAPI`（后端 `workflow/export`、`workflow/import`）与文档压缩包导入 `views/dms/document/ZipImportDrawer.vue`
30. 表格/列表高度写死 `calc(100vh - Npx)` —— 页头、查询卡、间距任何一处变化都会让分页下方留白或内容被裁；菜单页根容器用 `app-container is-fill`、表格 `class="fill-body" height="100%"`，抽屉内用全局 `.drawer-fill` 包裹（`height: 100%`，表格 `flex: 1 1 0`），左右分栏页给两栏各自 flex 列、表格 `flex: 1 1 0`，靠弹性布局吃剩余高度

## 5. 必须项

1. 用户可见文案、注释、错误提示用中文（专有名词、品牌词除外）
2. 注释写在代码上方；公共函数加中文 JSDoc；`<style>` 内注释只写在选择器上方，规则块 `{}` 内不写 —— 详则 5.1
3. 组件结构 `<template>` → `<script setup>` → `<style scoped lang="scss">`
4. API 命名 `功能+API`，从 `@/api/request` 引入命名导出 `request`；函数显式返回 `Promise<ApiResult<DTO> | undefined>`（blob 下载用 `requestBlob` 返回 `Promise<Blob | undefined>`），DTO/Query interface 定义在同 api 文件内 export、逐字段中文块注释，字段以后端 bean 查证为准禁止臆造
5. GET/POST 都用 `params`（大文本保存等明确 body 场景除外，见禁止项 9）
6. 业务页面路由由后端菜单种子驱动（`component` 串与 permission store 的 componentMap 键一致），不手工注入 `layoutRoutes`；静态 common/layout 路由保留，页面路由设 `meta.title`
7. 新增 Vuex 模块必须 `namespaced: true` 并在 `store/index.ts` 注册；getter 消费走 `@/store/typed` 的 `useGetter`（组件）/`getTyped`（非组件），新增 getter 同步登记 `LumkonGetters` 键表
8. 内容页面顶层容器 `class="app-container"`
9. 敏感字段加密用 `utils/encryptUtil.ts#des()`
10. 日期格式化用 `utils/dateUtil.ts`
11. 路径用 `@/...` 别名（同目录工具类除外）
12. Element Plus 图标模板中直接用 `<el-icon><IconName /></el-icon>`；自定义图标组件从 `assets/icons/` 导入
13. 生成的 Vue/HTML 模板标签必须完整闭合（开始/结束一一对应，自闭合用 `/>`），避免漏 `>`、`</xxx>` 或嵌套错误
14. 代码标识符统一首字母小写驼峰（lowerCamelCase）：变量、函数、props、emits、事件处理函数、请求参数名等；组件名用 PascalCase；禁止 `snake_case`。日志/报错消息首词同样用驼峰，如 `console.log('receiverChange error', e)`
15. 表单动态规则边界：`set-hidden/set-required` 的最终运行时状态由前端事件解释器计算并校验，静态规则由服务端校验。当前协议不记录事件轨迹，不得把客户端最终动态状态包装成服务端可信事实，也不得在未改协议的情况下宣称动态规则服务端闭环
16. 列表页检索布局按目录与页面性质三选一，禁止把检索条件随手塞进标题栏/工具栏：`pages/siteManage/**`、`pages/orgMange/**` 菜单页用「顶部查询卡片 `el-card.query-filter` + `query-actions`（左主操作、右重置/查询）」，条件控件一律不绑 `change`/`input`/`keyup.enter`/`clear` 查询事件，只能由「查询」按钮触发；`pages/llmMange/**`、`pages/busManage/**`、`pages/home/**` 菜单页及所有抽屉/弹窗内表格用「表头内嵌检索（图标 toggle 展开 `header-search`/`header-select`，失焦无值收起、有值保留，禁止 `el-popover` 弹层），无顶部检索区时禁止重置/查询按钮、顶部只保留主操作按钮」。完整模板与关键规则见 `references/templates.md` 1.2 / 1.3，新增查询区后同步调整表格 `calc(100vh - Npx)` 高度。卡片/磁贴列表页（InfoCard 及左右分栏卡片视图，`references/templates.md` 1.4）不属于表格列表，顶部 header 搜索框保持原样、不走此规则；统计与可观测报表页（成本/模型用量/链路追踪、系统监控，筛选同时驱动趋势图与汇总卡，`references/templates.md` 1.5）用常驻顶部筛选栏「`xxx-toolbar` + `watch` 自动查询」，禁止收进表头、禁止放重置/查询按钮

### 5.1 注释规范

**CSS 注释只写选择器顶部**：`<style>` / `.scss` 内注释只允许写在选择器（类）上方，用 `//` 写一行核心信息——为什么有这条规则、特殊适配意图（如覆盖三方组件的原因、平台兼容）。禁止在 `{}` 规则块内部、声明行之间或行尾写注释，禁止逐条给属性加注释；选择器与变量名写成自解释的（`.form-widget-box--dragover`、`$shadow-card`），普通样式块不写注释。

- 要写：`.el-popper.is-dark` 上方写 `// 深色气泡固定深底浅字，深色主题下 EP 默认文字跟随主题会导致不可读`
- 不写：规则块内的 `// 圆角 6px`、声明行尾注释、`// 卡片样式` 这类复述选择器的注释

**JS 与模板只写核心注释**：只写"一眼看不出来"的信息 —— 为什么这么做、隐含约束、踩坑规避。写"为什么"，不写"是什么"。**注释只写核心，禁止用括号补充细化说明**。

**禁止装饰性分隔线**：不写 `// ==================== 标题 ====================`、`// ====== 标题 ======` 这类等号横线，分组标题直接写 `// 标题`。

- 要写：`使用 .stop 修饰符来阻止事件冒泡 不然会出现触发前一个组件的handleSelectWidget 导致异常`、`这里对widget进行深拷贝，不然会出现推入新对象时却发现数组中新增的对象变成了之前修改过的对象的样子`、`dragCounter 归零后取消高亮`
- 不写：`// 拖拽进入画布`、`// 记录源下标`、`// 获取列表`、`// 关闭弹窗` —— 函数名已说明，删掉

**JSDoc 只写中文描述**：公共函数保留 `/** ... */` + `@param` / `@returns`（API 文件必须），但**不写类型标签**（`@param {string}`、`@returns {Promise<AxiosResponse<any>>}` 一律删除）——类型由 TS 注解承担，JSDoc 只补充语义描述；描述行不能只把函数名翻译成中文；无参数无返回的简单函数可整块省略。

## 6. 已有能力（复用，禁止重复实现）

| 能力 | 路径 | 用途 |
|---|---|---|
| axios 实例 | `@/api/request` | 统一请求、Authorization、空值过滤、超时、错误提示、601 跳转 |
| 响应契约 | `@/types/api` | `ApiResult<T>`/`PageData<T>`/`isOk`/`unwrap`/`ApiError`，消费信封一律先收窄 |
| Tauri 门面 | `@/utils/tauri` | `hasTauri`/`tauri()`/`invokeTauri<T>(TauriCmd)`/`currentWindow()`，禁止再直引 `window.__TAURI__`；全局形状在 `@/types/tauri.d.ts` |
| JSON 收口 | `@/utils/json` | `parseAs<T>`/`tryParseAs<T>`，业务代码禁止裸 `JSON.parse` 后直接取字段 |
| store 门面 | `@/store/typed` | `useGetter`/`getTyped`/`useTypedStore` + `LumkonGetters` 键表 |
| DES 加密 | `@/utils/encryptUtil.ts#des(str)` | 敏感字段加密 |
| 日期格式化 | `@/utils/dateUtil.ts` | `getCurrentDate`、`formatDate` |
| 存储 key | `@/utils/keyUtils.ts#localStorageKey` | `LUMKON_USER_TOKEN`、`LUMKON_USER_INFO` |
| 文档类型 | `@/utils/documentUtil.ts` | `getDocumentCategory`、文件后缀映射 |
| 身份与权限判定 | `@/utils/permissionUtil.ts` | `isSysAdmin()`/`isOrgAdmin()`/`checkPermi(perm)`，仅体验校验 |
| 操作权限指令 | `@/directive/hasPermi.ts` | `v-hasPermi` 无权限移除元素，权限串与后端按钮种子一致 |
| 用户选择器 | `@/components/SelectUser/index.vue` | 单选绑单个 ID、多选绑 ID 数组，下拉分页滚动加载 + 名称搜索；人员检索条件一律用它按 id 过滤，禁止用户名输入框 |
| 设计 token | `@/styles/variables.scss` | SCSS 侧唯一变量入口：编译期参数（颜色字面值、圆角、阴影、间距、过渡、侧栏宽度）+ 全部运行时主题变量的同名 `$` 映射（`$app-*` / `$ds-*` / `$shell-*` / `$dsk-*` / `$el-*`），消费层只准引用本文件 |
| 主题变量 | `@/styles/theme.scss` | `--app-*` / `--shell-*` / `--nav-*` / `--sidebar-*` 的唯一定义处，亮/暗两套与公共主题底座（`html.dark` / `html.theme-light`）；客户端外壳令牌 `--dsk-*` 定义在 `html.desktop-shell` 下，值映射自 Web 主题变量；只放定义不放消费 |
| 退出登录 | `@/utils/useLogout.ts#useLogout()` | Web 导航栏与客户端顶栏、账号卡共用的登出确认流程 |
| 侧栏菜单派生 | `@/utils/useModuleMenus.ts#useModuleMenus` | 按后端菜单树（`permission/menuTree`）派生分组侧栏，Web 与客户端侧栏同源 |
| 桌面端环境 | `@desktop/env#isDesktop / setupDesktop` | Tauri 壳判定与 window.open 接管，浏览器端全部降级 |
| Element 覆盖 | `@/styles/element.scss` | `--el-*` / `--ds-*` 的唯一定义处与 EP 组件选择器覆盖（亮暗两套），el-* 覆盖只准放这里；选择器内消费一律用 `$` 变量 |
| 应用外壳 | `@/styles/shell.scss` | 顶部导航栏与左侧菜单栏（`.app-nav` / `.app-sidebar`）全局结构样式，由 `--shell-*` token 驱动 |
| 全局基础样式 | `@/styles/main.scss` | reset/排版、滚动条、`app-container`、第三方组件（v-md-editor 等）的 `html.dark` 深色覆盖 |

> 独立 `.scss` 文件若被 `.vue` 以 `@use` 引入（如 `monitor.scss`、`chatMarkdown.scss`），文件首行必须显式 `@use "@/styles/variables" as *;`——vite 的 variables 全局注入只作用于样式入口（.vue 的 style 块、main.ts 直接 import 的 scss），@use 子模块由 Sass 编译器直接读取、拿不到注入，漏写会报 Undefined variable。
| Markdown 编辑/预览 | `@kangc/v-md-editor` | 已在 `main.ts` 全局注册 |
| 图表 | `echarts` | 首页/统计图表 |

## 7. 响应处理与安全

`request.ts` 已统一处理：非 200 弹 `ElMessage.warning(message)`；`601` 跳 `/login` 且 Promise 解析为 `undefined`；`blob` 响应（文件下载）直接返回 Blob；`params` 空值自动过滤。业务代码用 `isOk(res)` 收窄或 `unwrap(res)` 取数（`@/types/api`），失败无需重复提示；禁止不判 code 直接 `res.data`，禁止用 `res!` 非空断言抹平 601 语义。

- DES 密钥由 `getEncryptKeyAPI` 下发（`key` + `keyId`），前端不持久化、禁止硬编码，先例 `pages/login/login.vue`
- token 由 `request.ts` 自动注入 `Authorization`，禁止手工拼接
- 用户输入在表单校验层处理；尽量避免 `v-html` 渲染用户内容
- 路由由后端菜单树动态生成（permission store + `router/index.ts` 守卫），落地页 `defaultPath` 菜单驱动；按钮权限挂 `v-hasPermi`，仅 platform0 三模块（AI/业务/组织管理）限制，公共与站点模块不限制；详则见 `references/permission.md`

## 8. 视觉风格基调

**纯白底、细描边淡投影、贴边铺满、无多余留白**；卡片复用 `element.scss` 的 `.el-card` 配方不另造；颜色/间距/圆角/阴影全走 `variables.scss` 的 `$` 变量。上述"纯白底"是浅色主题的基准，深色主题由 `theme.scss` / `element.scss` 定义、经 `variables.scss` 同名映射自动接管，消费层只写 `$` 变量即自动跟随，禁止直接写 `var(--xxx)` 或写死色值。涉及 UI 样式与布局时必读 `references/visual-style.md`。

## 9. 红线（违反必须返工）

- 引入新依赖未经用户同意
- 改动 `request.ts` 拦截器逻辑（除非用户明确要求）
- 改动 DES 密钥下发与使用流程
- 将密钥、token、明文密码写入代码或日志
- 中文项目出现英文界面文案或英文注释（专有名词除外）
- POST 接口用 `data` 传参（文件上传、大文本保存等明确 body 场景除外，见禁止项 9）
- 修改 token 存储位置或 key 名称
- 给"未来扩展"添加抽象层或配置项

## 10. 参考文件导航（命中场景必须先 Read，再动手）

| 场景 | 动手前必须先 Read |
|------|----------|
| 新增页面/组件/API/路由/Vuex 模块（即几乎一切前端编码任务） | `references/templates.md` |
| 涉及页面样式、布局、卡片、配色、留白、亮/暗主题 | `references/visual-style.md` |
| 交付前自查视觉质量 | `references/visual-style.md`（交付前自查清单） |
| 涉及身份判定、动态路由、按钮权限、登录态 | `references/permission.md` |

判断依据：拿不准是否命中时，一律按命中处理——先 Read 再写。
