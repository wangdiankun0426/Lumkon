# Lumkon - Enterprise AI Collaboration Platform

Lumkon，集成 RAG 知识库、工作流引擎（Flowable）、AI Agent、知识图谱（Neo4j）、即时通讯，并配套 PC 端（Vue3 + Element Plus + Tauri 2）与移动端（uni-app）前端。

## Key Conventions
- **Minimal changes**: Only modify code related to the current feature. No unrelated refactoring.
- **Layer architecture (strict)**: `Controller → Service → DAO → Database` — cross-layer or reverse calls are forbidden. 无 `lumkon-service` 模块；`BaseService` 位于 `lumkon-manage`。
- **Return format**: All Service methods return `ResultData<T>`, success code `ResultData.OK` (200), error via `result.setErrorCode(ErrorCodeEnum.XXX)`.
- **Audit fields**: Automatically populated via `BaseDao.insertDB/updateDBById/deleteDBById` (created_by/dept_id/updated_by/timestamp); 业务层禁止直接调 `insert/updateById/deleteById`。
- **Comments & messages**: All comments and user-facing messages must be in Chinese; `logger.info/warn/error/debug` messages must be in English.
- **模块与包落位**: `lumkon-common` 只放 bean/constant/enums/utils（SPI 接口除外，如 `task/ITaskTypeHandler`）；跨模块端口接口定义在能力消费方模块并按能力分包（如 `llm/retrieve`、`llm/runner`），实现方依赖消费方模块完成注入；MQ 业务消费者放各业务域包的 `mq/` 子包，`config` 只保留死信消费与 AOP 切面；业务域包内按角色分包：接口平铺 + `impl/` + `mq/` + `util/`；会话强耦合的上下文 holder 放 `bean/{域}/holder/`；poi/itext/pdfbox/langchain4j 等重型三方依赖由实际使用方模块声明，common 不做传递。
- **审计事件模型**: 写方法标记 `@AuditEvent(eventType = AuditEventEnum.XXX)`（仅方法级；登录等不记录失败的场景加 `onlySuccess = true`），业务无需构造或挂载事件；`config/aspectj/aspect/AuditEventAspect` 是唯一投递入口：方法结束后按注解构造事件（填充租户/操作人/链路/IP，资源类型取动作首段）、按返回码补全 SUCCESS/FAILURE/DENIED 与失败原因、补耗时后经 `MqProducer` 直发 MQ，投递异常只记日志不阻断业务；审计动作统一用 `AuditEventEnum`（含 AUTH/OPERATE 分类），登录失败与越权行为不记录。
- **详细编码规范见 skills**：`.claude/skills/` 下的 `backend-coding`（Java/MyBatis）、`web-coding`（lumkon-ui）、`mobile-coding`（lumkon-app）在生成/修改对应代码时自动加载，含完整模板、禁止项与红线，以其为唯一事实来源。

## Backend Verification and Service Restrictions
- 后端功能或业务逻辑新增、修改后，必须同步编写或更新单元测试，并实际执行相关测试直至全部通过；不得只写测试不运行，不得在测试失败时交付为已完成。
- 测试代码同样遵守 `backend-coding` 的正常后端编码与中文注释规范，包括类头、命名、方法顺序、禁内部类、禁嵌套调用和测试场景注释。
- 不单独执行 `mvn compile` / `mvn install` / `mvn package` 等构建命令；单元测试所需的编译随测试命令执行。
- 不启动或重启应用服务，不自动执行前端构建（`npm run build` 等）。前端修改后必须实跑 `npm run type-check`（vue-tsc，两端均已 TS 化）与 `npm run lint:style` 直至零错误，lumkon-ui 另跑 `npm test`；这些是静态检查不属于构建，属于必跑闸门。测试未执行、失败或环境受阻时必须如实报告，不得声称验证通过。

## Git 约束
- **禁止自动提交**：未经用户在当前会话明确同意，不得执行 `git commit` / `git push` / 新建分支 / 建 PR。用户选了「按批次分几个 commit」这类方案不等于授权提交，仍须单独确认后再动 git。
- 改动完成后只汇报改动清单、验证结果与建议的分批方式，等用户明确说「提交」才执行。
- **提交信息**：单行中文 subject，前缀用 `feat:` / `fix:` / `refactor:` / `chore:` / `docs:`；不写 body，不加 `Co-Authored-By` 等任何 AI 署名尾注；author 与 committer 一律用本地 git 配置。

## Tech Stack
- JDK 21 / SpringBoot 3.4.0 / Maven 3.9.9
- MySQL 8.0.31 / Redis / RabbitMQ / Elasticsearch (8.x)
- MyBatis 3.0.4 + Druid 1.2.20 / Fastjson2 / Hutool 5.8.40
- LangChain4j 1.24.0 / Flowable 7.2.0 / Neo4j Java Driver 5.27.0
- POI 5.4.0 / iTextPDF 9.4.0 / kaptcha / javax.mail / 阿里云短信 (dysmsapi)
- 前端: lumkon-ui (Vue3 + Element Plus + Vite + Tauri 2) / lumkon-app (uni-app 微信小程序/H5)

## Module Responsibilities (Backend Maven Modules)
| Module | Responsibility |
|--------|---------------|
| `lumkon-common` | 基础类、枚举、常量、工具类。`bean/base` 下定义 `BaseEntity/BaseQuery/BaseResult/BaseVO/BaseTree/BaseAssert/BaseContext/BaseException/PageResult/ResultData/SessionHolder`；各业务域 bean（entity/query/result/vo）按 `bean/{module}/` 组织 |
| `lumkon-dao` | DAO 接口 + MyBatis Mapper XML。`BaseDao<T extends BaseEntity>` 提供 `insertDB/updateDBById/deleteDBById` 默认方法（自动填充审计字段）；各域 DAO 按 `dao/{module}/` 组织，Mapper XML 在 `resources/mapper/{module}/` |
| `lumkon-config` | 全局配置：`datasource`(Druid)、`redis`、`rabbitmq`(MQ 生产者 `MqProducer`/消费者 `MqConsumer`)、`aspecj`(AOP/操作日志切面)、`async`(异步)、`schedule`(定时)、`captcha`(验证码)、`email`(邮件)、`shortMsg`(短信)、`wecom`(企业微信) |
| `lumkon-manage` | 核心基础服务层：`BaseService`（分页/数据权限/创建人名补全等通用能力）、系统管理（`system`：用户/部门/角色/消息/通知；`log`：登录日志/操作日志；`auth`：登录认证）、`si` 企业微信组织架构同步 |
| `lumkon-web` | 接入层：`controller/{module}/` 各域 Controller、`filter`、`interceptor`、`exception` 全局异常处理、提示资源（prompts）、启动入口 `LumkonApplication` |
| `lumkon-chat` | 即时通讯（WebSocket）：会话空间/消息/用户关系 |
| `lumkon-flow` | 工作流引擎（Flowable）：流程模板/版本/节点/实例/审批人/讨论/消息，`BaseFlowService` + `FlowableService` 封装流程启停、审批、消息推送 |
| `lumkon-form` | 表单引擎：表单模板/字段/版本/对象/值 |
| `lumkon-kb` | RAG 知识库：知识库管理 `IKnowledgeService`、文档管理 `IDocumentService`（上传/分片）、文档分片 `IDocumentChunkService`、文档事件 `IDocumentEventService`（异步处理驱动）；知识库召回 `KbRetrieve`（实现 common 层 `IKbRetriever`）、向量存储 `KbVectorStore` |
| `lumkon-llm` | LLM 集成：模型管理 `IModelService`、供应商 `IProviderService`、智能体 `IAgentService`、MCP `IMcpService`；底层 `ModelFactory`/`AgentFactory`、`RedisChatMemory`、`PromptTemplateLoader`、Agent 工具 `KnowledgeSearchTool/KnowledgeGraphSearchTool/UnifiedSearchTool/CommunityReportTool`、`ChunkUtil` 分片工具 |
| `lumkon-kg` | 知识图谱：实体 `IKgEntityService`、关系 `IKgRelationService`、图谱 `IKgGraphService`（异步抽取复用文档事件链路）；Neo4j 图谱存储 `KgGraphStore`、实体向量 `KgVectorStore`、图谱召回 `KgRetrieve`（实现 common 层 `IKgRetriever`）、`Neo4jConfig`（Driver Bean） |
| `lumkon-task` | 定时/异步任务：文档处理任务 `DocumentTask`（内容解析、分片、向量化、ES/Neo4j 索引） |

## Frontend Modules
| Module | Responsibility |
|--------|---------------|
| `lumkon-ui` | PC 端（Lumkon）：Vue3 + Element Plus + Vite；`dev:web` / `build:web`；Tauri 2 桌面端（`dev:win` / `pack:win`） |
| `lumkon-app` | 移动端：uni-app（H5 / 微信小程序），uview-plus |

## 新增业务功能
生成新业务功能（Entity → DAO → Service → Controller 全链路，含 SQL 变更）时，按 `backend-coding` skill 的生成清单执行（`.claude/skills/backend-coding/references/checklist.md`），该 skill 会在编码时自动加载。要点：类头猫脸注释（`@author wangdiankun` + `@since`）；中文注释；写方法是否加 `@AuditEvent(eventType = AuditEventEnum.XXX)` 与手动 ID 生成须先询问用户；SQL 变更写入 `sql/alert.sql`（最新在底部）并同步 `sql/table.sql`；生成完成后无需编译验证。

---

# Frontend 前端

前端详细规范（目录结构、组件规范、禁止项、红线、复用能力等）见 `web-coding` 与 `mobile-coding` skill，以下仅列高频要点。

## Frontend: lumkon-ui (PC 端)

- **技术栈**：Vue 3.5 + Vite 8 + Element Plus 2.14 + Vuex 4.1 + Vue Router 5 + TypeScript（全量 strict、禁 `any`/`@ts-ignore`，tsconfig 开 `erasableSyntaxOnly`/`verbatimModuleSyntax`/`noUncheckedIndexedAccess`，启用 `element-plus/global`；导航守卫一律用返回值放行或跳转，不声明 `next` 形参）；开发后端 `http://127.0.0.1:8000`（`/api` 由 vite proxy 转发并去掉前缀）。
- **命令**：`npm run dev:web`（监听 127.0.0.1:7101，strictPort）/ `npm run build:web` / `npm run type-check`（vue-tsc，改后必跑）/ `npm test`（node --test 直跑 .test.ts）。
- **别名**：`@` → `src`（可省后缀 `.ts/.js/.vue/.json/.scss`）、`@desktop` → `src/desktop`；`.ts` 间 import 一律无后缀（`tests` 可达的 formSchema/formAction/formEvent/workflowDesigner·var/flowVariables 四文件链用显式 `.ts` 后缀供 node --test）；后端基址 `process.env.BASE_HTTP_API`（由 `.env.dev` / `.env.prod` 的 `VITE_HTTP_BASE_API` 注入，无 `.env`，类型声明在 `src/types/env.d.ts`）。
- **核心约定**：响应 `{code,message,data}`，`code===200` 成功、`code===601` 跳 `/login` 且 Promise 解析为 `undefined`；统一用 `@/api/request` 的 `request<T>()`（blob 用 `requestBlob()`），返回 `Promise<ApiResult<T>|undefined>`、消费前 `isOk()`/`unwrap()` 收窄（`@/types/api`），POST 也用 `params`（文件上传、大文本除外）；API 命名 `功能+API`（`getUserListAPI`），DTO 定义在同 api 文件内、字段以后端 bean 查证为准；组件必须 `<script setup lang="ts">` + 类型式 props/emits + ref 泛型；store getter 走 `@/store/typed` 且登记 `LumkonGetters`；Tauri 经 `@/utils/tauri` 门面；JSON 解析走 `@/utils/json#parseAs/tryParseAs`；密码等敏感字段用 `utils/encryptUtil.ts#des(明文, key)` 加密，`key` 与 `keyId` 由 `getEncryptKeyAPI()` 即时下发；页面可达性由后端菜单动态路由决定，未授权路径落 `/noPermission`，身份判定用 `utils/permissionUtil.ts#isSysAdmin()/isOrgAdmin()/checkPermi()`。
- **红线**：不改 `request.ts` 的 601 跳转与 `Authorization` 注入、不自行持久化 DES 密钥、不向 console 输出 token/密码/密钥、代码中禁止出现 `any`/`@ts-ignore`。

## Frontend: lumkon-app (移动端)

- **技术栈**：Vue 3 + uniapp + Vite + uViewPlus（easycom 自动引入，无需手动 import）+ TypeScript（全量 strict，同 lumkon-ui 口径；`@dcloudio/types` 提供 uni/wx 类型，uview 组件类型经 `src/types/env.d.ts` 接线）。
- **命令**：`npm run dev:h5` / `build:h5` / `dev:mp-weixin` / `build:mp-weixin` / `npm run type-check`（vue-tsc，改后必跑）。
- **核心约定**：`createSSRApp`；条件编译 `#ifdef H5` / `#ifdef MP-WEIXIN`；API 统一 `@/api/request` 的 `request<T>()`（自动带 Authorization，601 自动跳登录返回 `undefined`，消费前 `isOk()`/`unwrap()` 收窄，DTO 与 web 端同套路）；组件 `<script setup lang="ts">` + 类型式 props/emits，store getter 走 `@/store/typed#useGetter`；密码等敏感字段 `des()` 加密（ECB + Pkcs7）。
