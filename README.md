<p align="center">
  <img src="https://spark.evancloud.top:7101/bundle/sysImg/logo.png" alt="星火云应用平台" width="128">
</p>

<h1 align="center">星火云应用平台</h1>

<p align="center">
  ✨ <b>企业级 AI 应用平台 · 低代码平台</b> ✨
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Version-v1.0.0-4C82F7?style=flat-square" alt="Version">
  <img src="https://img.shields.io/badge/JDK-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white" alt="JDK 21">
  <img src="https://img.shields.io/badge/Spring%20Boot-3.4.0-6DB33F?style=flat-square&logo=springboot&logoColor=white" alt="Spring Boot">
  <img src="https://img.shields.io/badge/Vue-3.5.46-4FC08D?style=flat-square&logo=vuedotjs&logoColor=white" alt="Vue 3">
  <img src="https://img.shields.io/badge/LangChain4j-1.4-4C82F7?style=flat-square" alt="LangChain4j">
  <img src="https://img.shields.io/badge/License-MIT-blue?style=flat-square" alt="License">
</p>

<p align="center">
  <a href="#demo">🖥️ 系统体验</a> •
  <a href="#features">✨ 核心能力</a> •
  <a href="#modules">📦 功能详解</a> •
  <a href="#stack">🛠️ 技术栈</a> •
  <a href="#quickstart">🚀 快速开始</a> •
  <a href="#acknowledgements">🙏 致谢</a> •
  <a href="#donate">☕ 打赏</a>
</p>

---

星火云应用平台是一套**企业级 AI 协同办公平台**，以「即时通信、自定义表单、自定义流程、AI Agent、AI 工作流（Workflow）」五大能力为核心，深度融合 RAG 知识库、知识图谱、多模态大模型等 AI 基础设施，帮助企业**低代码、可视化**地快速构建和落地各类业务系统。

平台对 AI 能力做了体系化建设：从模型接入与高可用、多模态对话、知识库与图谱双引擎检索，到 Agent 技能与 MCP 工具生态、DAG 工作流编排，再到链路追踪、成本统计、降级监控等 AI 治理能力，形成**「接入 — 增强 — 编排 — 治理」**的完整闭环，让 AI 能力真正可落地、可观测、可运营。

项目采用 Monorepo 架构，包含后端服务、PC 前端（浏览器端 + Tauri 2 桌面端）和移动端（H5 + 微信小程序），一套代码多端运行，开箱即用。

---

<a id="demo"></a>

## 🖥️ 系统体验

| 终端类型        | 地址                                                                                                    |
|-------------|-------------------------------------------------------------------------------------------------------|
| PC 端        | https://spark.evancloud.top:7101                                                                      |
| Windows 桌面端 | https://spark.evancloud.top:7101/bundle/sparkcloud_1.0.0_x64-setup.exe                                |
| H5 移动端      | https://spark.evancloud.top:7102                                                                      |
| 微信小程序       | <img src="https://spark.evancloud.top:7101/bundle/wechatUrl.png" alt="微信小程序" width="160" height="160"> |

> 💡 **Windows 安装提示**：桌面端安装包暂未进行代码签名，首次打开若弹出「Windows 已保护你的电脑」提示，点击 **更多信息** → **仍要运行** 即可正常安装。

**测试账号**

| 账号       | 密码 |
|----------|------|
| zhangsan | 123456 |
| wangwu   | 123456 |

---

## 📸 系统预览

### PC 浏览器端

**登录页**

<img src="https://spark.evancloud.top:7101/bundle/sysImg/pc-login.png" alt="PC 登录页" width="100%">

| 工作台 | AI 对话 |
|---|---|
| <img src="https://spark.evancloud.top:7101/bundle/sysImg/pc-workbench.png" alt="工作台" width="720"> | <img src="https://spark.evancloud.top:7101/bundle/sysImg/pc-aichat.png" alt="AI 对话" width="720"> |

| 知识库 | 知识图谱 |
|---|---|
| <img src="https://spark.evancloud.top:7101/bundle/sysImg/pc-knowledge.png" alt="知识库" width="720"> | <img src="https://spark.evancloud.top:7101/bundle/sysImg/pc-graph.png" alt="知识图谱" width="720"> |

| AI 工作流设计器 | 自定义流程设计器 |
|---|---|
| <img src="https://spark.evancloud.top:7101/bundle/sysImg/pc-workflow.png" alt="AI 工作流设计器" width="720"> | <img src="https://spark.evancloud.top:7101/bundle/sysImg/pc-flow.png" alt="流程设计器" width="720"> |

| 站点监控 · 服务器 | 站点监控 · 接口请求 |
|---|---|
| <img src="https://spark.evancloud.top:7101/bundle/sysImg/pc-monitor-server.png" alt="服务器监控" width="720"> | <img src="https://spark.evancloud.top:7101/bundle/sysImg/pc-monitor-api.png" alt="接口请求监控" width="720"> |

**深色主题**

<img src="https://spark.evancloud.top:7101/bundle/sysImg/pc-dark.png" alt="深色主题" width="100%">

### Windows 桌面端（Tauri 2）

<p float="left">
  <img src="https://spark.evancloud.top:7101/bundle/sysImg/desktop-home.png" alt="桌面端首页" width="48%">
</p>

### H5 移动端

<p float="left">
  <img src="https://spark.evancloud.top:7101/bundle/sysImg/h5-login.png" alt="H5 登录页" width="30%">
  <img src="https://spark.evancloud.top:7101/bundle/sysImg/h5-workbench.png" alt="H5 工作台" width="30%">
  <img src="https://spark.evancloud.top:7101/bundle/sysImg/h5-chat.png" alt="H5 即时通信" width="30%">
</p>

### 微信小程序

<p float="left">
  <img src="https://spark.evancloud.top:7101/bundle/sysImg/mp-workbench.png" alt="小程序工作台" width="24%">
  <img src="https://spark.evancloud.top:7101/bundle/sysImg/mp-chat.png" alt="小程序消息" width="24%">
</p>

---

<a id="position"></a>

## 🎯 平台定位

**双平台定位：**

- **企业级 AI 应用平台**：内置多模态 AI 对话、RAG 智能问答、知识图谱、AI Agent、AI 工作流编排与全链路 AI 治理，让 AI 能力融入企业日常业务。
- **低代码平台**：通过可视化表单设计器、流程设计器、工作流设计器，业务人员无需编写代码即可搭建业务应用，快速实现信息化。

---

<a id="features"></a>

## ✨ 核心能力

| 能力 | 说明 |
|------|------|
| 🤖 **多模态 AI 对话** | 智能体/模型直聊双模式，流式输出与思考过程展示，支持图片输入（视觉模型识图），失败消息一键重试，PC/移动双端一致体验 |
| 🧠 **模型生态与高可用** | 多厂商语言/向量/排序模型统一接入，API Key 加密存储，模型级健康探活与故障自动规避，默认模型健康优先选取 |
| 🕵️ **AI Agent** | 可视化配置智能体：绑定模型、知识库/图谱、技能库、MCP 工具与子工作流，自主规划与执行 |
| 📚 **RAG 知识库** | 文档上传/分块/向量化/多路召回/重排，表格版面解析与图片视觉描述增强，检索质量可评测（命中率/MRR） |
| 🕸️ **知识图谱** | Neo4j 图谱构建：Schema 约束抽取、实体消解、图谱可视化、Leiden 社区检测与 LLM 社区报告，全局综述类问题可答 |
| 🧩 **AI 工作流** | 可视化 DAG 编排：LLM/Agent/检索/HTTP/代码/迭代/子工作流/人工审核等节点，变量引用、条件分支、错误处理三档策略、DSL 导入导出 |
| 📊 **AI 治理与观测** | 全链路追踪（模型/工具/检索 span）、Token 用量与成本统计（模型/租户/场景三维度）、降级显性化监控、工具循环防护 |
| 💬 **即时通信** | WebSocket 实时沟通：一对一/群组会话、消息签收与已读、贴纸表情、在线状态，企业内安全可控 |
| 📝 **自定义表单** | 可视化表单设计器：拖拽字段、事件动作体系、版本管理，表单即配置、即发布、即收集数据 |
| 🔄 **自定义流程** | 可视化流程设计器 + Flowable 引擎：会签/或签/驳回/转办/加签/抄送、条件分支、流程监控与历史追溯 |
| 🏢 **权限与多租户** | 菜单/按钮/数据三级权限 + 动态路由，租户级菜单授权，一套平台服务多个组织，数据整体隔离 |
| 📈 **站点监控** | 自研轻量内嵌监控（无需 Prometheus）：服务器/JVM、接口请求、Redis、RabbitMQ 分钟级采集与可视化 |
| 🎨 **多端与双主题** | 浏览器 + Tauri 2 桌面端（支持热更新）+ H5 + 微信小程序，全站浅色/深色双主题一键切换 |

---

<a id="modules"></a>

## 📦 功能详解

### 🤖 多模态 AI 对话

- **双对话模式**：智能体对话（Agent 自主规划、调用工具）与模型直聊（轻量问答），流式输出逐字呈现，思考过程可视化展示
- **图片输入**：PC 与移动端均可在 AI 对话中发送图片（单条最多 3 张、单张不超过 5MB，支持 jpg/jpeg/png），视觉模型直接识图理解；历史消息图片懒加载渲染，点击全屏预览
- **失败重试**：模型异常按错误类型分类（参数无效/服务异常等）给出中文提示，可重试消息一键重发；智能体记忆自动回滚失败轮次，图片消息重试时服务端自动携带原图，前端零负担
- **引用溯源**：RAG 回答附带参考文档列表，点击直达文档预览；每轮对话可打开链路追踪抽屉查看完整执行过程
- **会话体验**：贴纸表情、消息签收/已读状态、会话空间管理，AI 对话与人人聊天统一入口

### 🧠 模型生态与高可用（spark-llm）

- **模型市场**：多厂商大模型统一接入，覆盖语言、向量（Embedding）、排序（Rerank）三类模型；供应商与模型分级管理，启停与权重配置
- **安全存储**：API Key 加密落库，界面仅展示尾 4 位，主密钥服务端保管
- **健康探活**：模型级定时探活（60 秒周期），健康状态实时可见；默认模型选取**健康优先、权重降序**，故障模型自动规避，保障对话与检索链路高可用
- **能力标记**：视觉能力（图片输入）、思考模式按需开关；上下文长度可配，超长对话自动启用 Token 预算裁剪（75% 预算双保险），防止上下文溢出
- **成本配置**：模型输入/输出单价维护，为成本统计提供计价基础

### 🕵️ AI Agent · 技能库 · MCP

- **智能体（Agent）**：绑定大模型与系统提示词，挂载知识库/知识图谱，按需勾选工具（知识库检索、图谱检索、社区报告检索、统一检索），绑定技能与子工作流，温度等参数可调；可被对话、工作流节点复用
- **技能库（Skill）**：技能文件包架构——SKILL.md 主文件 + 子文件组织，三级渐进披露（模型按需读取技能与子文件），可复用指令资产版本化沉淀
- **MCP 服务**：MCP Server 配置（HTTP/SSE 传输）与个人令牌维护，定时健康检查面板直观展示服务可用性，为 Agent 与工作流提供外部工具扩展
- **对话记忆**：基于 Redis 的会话记忆持久化，Token 预算记忆自动裁剪，多轮上下文稳定可控
- **循环防护**：工具调用循环检测与熔断，防止 Agent 陷入无效重复执行

### 📚 RAG 知识库（spark-kb）

- **文档管理中心**：文件上传（含分片上传）、在线预览（Word/Excel/PPT/PDF）、全文检索、版本管理与归档
- **智能解析管线**：文档异步解析 → 分块 → 向量化 → ES 索引，事件驱动全链路自动化
  - **表格版面解析**：自研 PDF 划线检测识别带边框表格，Excel 转 Markdown，表格原子分块并内嵌「表格/第 N 页」来源标注，表格数据可被精准检索
  - **图片视觉描述**：图片文档由视觉模型生成内容描述（含图中文字、图表数据、版面结构），无视觉模型时自动回退 OCR 并记录降级，描述与 OCR 原文共同进入检索管线
- **多路召回**：向量语义检索 + 全文检索多路召回，Rerank 模型重排精筛；知识库与图谱双绑定时自动启用**统一检索**（图谱前置增强）
- **检索质量评测**：评测集管理（示例问题骨架种子）、命中率/MRR 指标计算、运行快照可复现、两次运行对比与 CSV 导出，检索效果量化可调优
- **QA 问答对**：基于文档自动生成问答对，辅助检索与问答场景

### 🕸️ 知识图谱（spark-kg）

- **图谱构建**：基于 Neo4j 存储，复用文档事件链路异步抽取实体与关系；**Schema 浅本体约束**抽取方向，严格校验丢弃非法三元组，跨文档名称去重
- **实体消解**：同义实体识别与合并（手动触发直接合并，图谱级重抽覆盖手动数据），图谱质量持续收敛
- **可视化管理**：图谱可视化展示与交互，实体/关系手动维护，图谱详情洞察知识结构
- **社区检测与报告**：GDS Leiden 算法社区划分，逐社区 LLM 生成主题综述报告（手动触发、并发防护），报告向量化入 ES；智能体通过独立工具检索社区报告，**综述类、全局归纳类问题不再无解**
- **图谱召回**：实体向量语义召回 + 图谱推理，与知识库召回互补，支撑统一检索

### 🧩 AI 工作流 Workflow（spark-workflow）

- **可视化 DAG 设计器**：拖拽节点、连线编排 AI 能力链，变量引用下拉选择器（光标插入替代复制粘贴），网关节点条件分支，版本管理与启停控制
- **丰富节点类型**：LLM 对话、Agent 任务、知识库检索、图谱检索、统一检索、HTTP 请求、代码执行、变量操作、迭代节点（循环处理）、子工作流、人工审核、Flowable 流程集成等
- **节点错误处理**：三档策略（终止/继续/默认值）按节点配置，失败出边标记路由，失败实例支持断点重放不重跑已成功节点
- **DSL 导入导出**：工作流模板 DSL 导出分享、导入即新建停用模板，跨环境迁移与沉淀
- **运行与追踪**：运行实例与节点级执行记录全量留痕，确定性 traceId 贯穿实例，同步执行端口供子工作流与 Agent 工具调用
- **设计器体验**：画布保持类 IDE 浅色工作区，属性面板随主题适配

### 📊 AI 治理与观测

- **全链路追踪**：聊天按轮、工作流按实例生成 traceId；模型调用 span（含 Token 用量）、工具执行 span、检索 span（标注召回来源：知识库/图谱/社区）全量采集，链路数据 30 天自动清理；聊天界面一键查看本轮执行链路
- **Token 用量统计**：按模型、业务场景、日期统计调用次数与输入/输出 Token，趋势图表支撑用量观测
- **成本统计**：模型/租户/场景三维度账单，日成本趋势图，输入/输出成本拆分，CSV 导出；调用快照锁定单价，历史账单不受调价影响
- **降级显性化**：全平台降级点位（视觉回退 OCR、检索降级等）统一采集，分钟级快照留存，站点降级监控页直观呈现 AI 服务健康水位
- **场景化计量**：对话、工作流、图谱抽取/推理、检索向量化/重排、图片描述、社区报告等十余类调用场景独立计量，成本归属清晰

### 💬 即时通信（spark-chat）

基于 WebSocket 的实时通讯：会话空间管理、一对一/群组消息收发、消息签收与已读状态、贴纸表情、用户关系维护。沟通数据安全可控，AI 对话与人人聊天共用一套消息基础设施，适用于企业内部协同场景。

### 📝 自定义表单（spark-form）

可视化**表单设计器**：拖拽表单字段、配置校验与布局、版本管理；设计器可视化动作事件 + 运行时钩子体系，动态显隐/必填等交互免代码配置；表单模板即建即用，提交数据统一沉淀为结构化对象与取值，可被流程/工作流引用。

### 🔄 自定义流程（spark-flow）

可视化**流程设计器** + Flowable 流程引擎：节点编排、审批人配置（发起人/指定用户/部门/角色/表单字段）、分支条件、通知提醒、审批动作（会签/或签/驳回/转办/加签/抄送）、流程实例跟踪与历史监控，覆盖请假、报销等典型审批场景；流程讨论与消息推送内置。

### 🏢 权限与多租户（spark-manage）

- **三级权限体系**：菜单权限（动态路由，后端菜单树驱动）+ 按钮权限（操作级直接拦截）+ 数据权限（部门/个人数据范围），权限串前后端逐字一致
- **四类菜单**：租户菜单、站点菜单、公共菜单、组织菜单分域管理；站点管理员逐租户配置菜单授权，角色在授权范围内分配
- **多租户**：租户开通、账号配额、有效期管理；租户用户加入/移除、租户管理员设置；用户可加入多个租户，一键切换默认租户，菜单与数据权限整体生效
- **组织协同**：用户/部门/角色管理，企业微信组织架构同步，登录日志与操作日志全量审计

### 📈 站点监控（spark-monitor）

自研轻量内嵌监控，分钟级定时采集、快照自动过期清理，无需引入 Prometheus/Grafana，仅系统管理员可见：

- **服务器监控**：多节点在线状态、CPU、物理内存/JVM 堆与非堆、线程（阻塞/死锁）、已加载类、磁盘分区、网络吞吐、JVM 运行时长，主机/Druid 慢 SQL 快照
- **接口请求**：QPS、平均/最大响应耗时、2xx~5xx 状态码分布、错误率；URI 维度全量聚合（分页、按调用次数倒排）；节点慢 SQL Top20
- **缓存监控**：Redis 内存与 RSS、命中率趋势、命令统计
- **消息队列**：RabbitMQ 队列消息积压量、消费者数、无消费者/堆积异常告警
- **降级监控**：AI 服务降级点位分钟级快照与趋势呈现

### 📊 个人工作台（spark-home）

工作台聚合展示：模型调用量与 Token 趋势、流程待办/已办/申请分布、通知公告、员工工作日历、待办事项、快捷入口及知识库/知识图谱统计卡片，个人数据服务端强制归属校验，图表随主题自适应。

### 🗂️ 后台管理

按职能划分管理域：

- **工作台**：待办/已办/我的申请/抄送、AI 对话、智能体、AI 工作流、通讯录、流程发起
- **业务管理**：流程模板、流程实例、表单/任务模板
- **组织管理**：用户、部门、角色、登录日志、操作日志、消息通知
- **AI 管理**：模型/模型市场、技能库、MCP 服务、知识库、知识图谱、AI 工作流、模型用量、成本统计、链路追踪、检索评测
- **站点管理**：租户管理、租户配置、服务器监控、缓存监控、消息队列、接口请求、降级监控

### 🎨 多端与界面体验

- **一套代码多端运行**：PC 浏览器端、Tauri 2 Windows 桌面端、H5 移动端、微信小程序，核心能力（AI 对话含图片输入、审批、通讯录等）双端对齐
- **全局双主题**：浅色与品牌深蓝灰深色主题一键切换，覆盖页面、卡片、表格、表单、抽屉、弹窗、下拉、分页、滚动条；ECharts 图表与 Markdown 编辑器/预览同步适配
- **桌面端热更新**：前端资源在线热更新，界面与逻辑改动无需重装客户端；Hash 路由兼容应用内协议
- **品牌化设计**：纯白底细描边淡投影的简约视觉体系，品牌 Lockup 标识、圆角胶囊菜单选中态、全局弹窗拖拽
- **移动端适配**：自绘底部导航（AI 凸起圆钮）、自定义导航栏状态栏/胶囊适配、微信免密登录、深色主题跟随

---

<a id="structure"></a>

## 📁 项目结构

```
spark/
├── spark-common/      # 公共模块：基类、枚举、工具类、常量、Bean
├── spark-dao/         # 数据访问层：DAO 接口 + MyBatis Mapper XML
├── spark-config/      # 配置模块：Redis、MQ、ES、AOP、短信等
├── spark-manage/      # 系统管理：用户/部门/角色/日志/登录/通知、MQ 消费者
├── spark-web/         # Web 层：Controller、过滤器、拦截器、异常处理、启动入口
├── spark-chat/        # 即时通讯（WebSocket）
├── spark-flow/        # 流程引擎（Flowable）
├── spark-form/        # 表单引擎
├── spark-kb/          # RAG 知识库
├── spark-llm/         # 大模型接入、Agent、技能、MCP、向量/排序模型
├── spark-kg/          # 知识图谱（Neo4j、社区检测与报告）
├── spark-workflow/    # AI 工作流（DAG 编排、执行引擎）
├── spark-home/        # 用户工作台：首页看板聚合
├── spark-task/        # 定时/异步任务（任务实例框架 ITaskTypeHandler）
├── spark-monitor/     # 站点监控（主机/JVM/接口/Redis/MQ 指标采集）
├── spark-dms/         # 文档管理（上传、预览、在线编辑、分块）
├── spark-ui/          # PC 前端（Vue 3 浏览器端 + Tauri 2 桌面端）
├── spark-app/         # 移动端（uniapp：H5 + 微信小程序）
├── sql/               # 数据库初始化脚本
└── pom.xml            # Maven 父 POM
```

---

<a id="stack"></a>

## 🛠️ 技术栈

### 后端

| 技术             | 版本      | 说明              |
|----------------|---------|-----------------|
| JDK            | 21      | 运行环境            |
| SpringBoot     | 3.4.0   | 后端框架            |
| Maven          | 3.9.9   | 构建工具            |
| MySQL          | 8.0.31  | 关系型数据库          |
| Redis          | 7.2.0   | 缓存 / 对话记忆       |
| RabbitMQ       | 3.11    | 消息队列            |
| Elasticsearch  | 8.1.3   | 全文搜索引擎 / 向量检索  |
| LangChain4j    | 1.4     | 大模型开发框架         |
| MCP SDK        | 0.14.1  | MCP 工具服务接入       |
| Flowable       | 7.2.0   | 流程引擎            |
| Neo4j + GDS    | 5.27.0  | 图数据库 / 社区检测算法   |
| Druid          | 1.2.20  | 数据库连接池 / SQL 监控 |
| OSHI           | 6.6.5   | 主机与 JVM 硬件指标采集  |
| WebSocket      | Spring  | 即时通信长连接         |

### PC 前端（spark-ui）

| 技术              | 版本      | 说明              |
|-----------------|---------|-----------------|
| Vue             | 3.5.46  | 前端框架            |
| Vite            | 8.4.0   | 构建工具            |
| Element Plus    | 2.14.8  | UI 组件库          |
| Vue Router      | 5.5.3   | 路由              |
| Vuex            | 4.1.0   | 状态管理            |
| ECharts         | 6.1.0   | 数据可视化           |
| Tauri           | 2       | 桌面端框架（仅 Windows） |
| Node.js         | 22.20.0 | 运行环境            |

### 移动端（spark-app）

| 技术           | 版本      | 说明              |
|--------------|---------|-----------------|
| uniapp       | 3.0.0   | 跨平台框架           |
| Vue          | 3.4.23  | 前端框架            |
| Vite         | 4.3.5   | 构建工具            |
| uViewPlus    | 3.3.21  | UI 组件库          |
| Vuex         | 4.1.0   | 状态管理            |

---

<a id="quickstart"></a>

## 🚀 快速开始

### 后端

```bash
# 1. 初始化数据库（执行 sql/ 目录下的脚本）

# 2. 修改配置（数据库、Redis、RabbitMQ、Elasticsearch 等）
#    编辑 spark-web/src/main/resources/application.yml

# 3. 编译运行
mvn clean install -DskipTests
cd spark-web
mvn spring-boot:run
```

### PC 前端

```bash
cd spark-ui

# 安装依赖
npm install

# 浏览器端开发（默认监听 127.0.0.1:80）
npm run dev:web

# 浏览器端构建
npm run build:web

# Tauri 桌面端开发（需安装 Rust 工具链，自动启动 Vite 开发服务器）
npm run dev:win

# Tauri 桌面端打包（仅支持 Windows，产出 NSIS 安装包）
npm run pack:win
```

### 桌面端热更新

前端资源支持在线热更新，改 `src/**` 或 `src-tauri/desktop/**` 无需重装客户端；Rust 代码与 `tauri.conf.json` 仍需重新打包。

```bash
cd spark-ui

# 提升版本号（package.json 为唯一版本源）
npm pkg set version=0.0.12

# 构建前端，产出 release/desktop/{dist-0.0.12.zip, latest.json}
npm run build:web
npm run pack:update -- "本次更新说明"

# 上传到服务器静态目录，客户端启动时静默检查，也可在「设置 → 系统更新」手动触发
# scp release/desktop/dist-0.0.12.zip release/desktop/latest.json <server>:/opt/spark/bundle/desktop/
```

清单地址由 `.env.prod` 的 `VITE_HOT_UPDATE_URL` 指定，服务器需直接返回 `latest.json` 本体（不可回落到 `index.html`）。升级到首个热更版本后会掉一次登录态（窗口源由 `tauri://localhost` 变为 `http://app.localhost`）。

### 移动端

```bash
cd spark-app

# 安装依赖
npm install

# H5 开发
npm run dev:h5

# H5 构建
npm run build:h5

# 微信小程序开发
npm run dev:mp-weixin

# 微信小程序构建
npm run build:mp-weixin
```

---

<a id="acknowledgements"></a>

## 🙏 致谢

星火云应用平台的成长离不开开源社区的滋养。在设计与实现过程中，以下优秀开源项目给予了重要启发，在此一并致谢：

### 设计参考

| 项目 | 启发 |
|------|------|
| [RuoYi](https://github.com/yangzongzhuan/RuoYi) | 权限体系设计参考：菜单/按钮/数据三级权限与动态路由的组织方式 |
| [FastGPT](https://github.com/labring/FastGPT) | AI 应用能力对标：知识库问答、多模态输入与工作流编排的产品形态 |
| [Microsoft GraphRAG](https://github.com/microsoft/graphrag) | 图谱增强检索思路：社区检测与社区报告，让全局综述类问题可答 |

### 核心开源依赖

| 项目 | 用途 |
|------|------|
| [Spring Boot](https://github.com/spring-projects/spring-boot) | 后端应用框架 |
| [LangChain4j](https://github.com/langchain4j/langchain4j) | 大模型接入、Agent、对话记忆与多模态能力基座 |
| [Flowable](https://github.com/flowable/flowable-engine) | 审批流程引擎 |
| [Neo4j](https://github.com/neo4j/neo4j) + [Graph Data Science](https://github.com/neo4j/graph-data-science) | 知识图谱存储与 Leiden 社区检测 |
| [Elasticsearch](https://github.com/elastic/elasticsearch) | 全文检索与向量检索 |
| [MyBatis](https://github.com/mybatis/mybatis-3) + [Druid](https://github.com/alibaba/druid) | 数据访问与连接池监控 |
| [Vue.js](https://github.com/vuejs/core) + [Element Plus](https://github.com/element-plus/element-plus) | PC 前端框架与组件库 |
| [uni-app](https://github.com/dcloudio/uni-app) + [uView Plus](https://github.com/ijry/uview-plus) | 移动端跨平台框架与组件库 |
| [Tauri](https://github.com/tauri-apps/tauri) | Windows 桌面端框架 |
| [ECharts](https://github.com/apache/echarts) | 数据可视化 |
| [v-md-editor](https://github.com/code-farmer-i/vue-markdown-editor) | Markdown 编辑与预览 |
| [vue-office](https://github.com/501351981/vue-office) + [pdf.js](https://github.com/mozilla/pdf.js) | 文档在线预览 |
| [Apache PDFBox](https://github.com/apache/pdfbox) + [Apache POI](https://github.com/apache/poi) + [iText](https://github.com/itext/itext-java) | 文档解析与表格版面检测 |
| [OSHI](https://github.com/oshi/oshi) | 主机与 JVM 指标采集 |
| [Hutool](https://github.com/dromara/hutool) + [Fastjson2](https://github.com/alibaba/fastjson2) | 基础工具库 |

向所有开源贡献者致敬 ❤️ 如有引用遗漏或表述不当，欢迎提 Issue 指正。

---

<a id="donate"></a>

## ☕ 打赏

如果本项目对你有帮助，欢迎请作者喝杯咖啡 ☕ 你的支持是持续更新的最大动力。

| 微信                                                                                         | 支付宝                                                                                      |
|--------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------|
| <img src="https://spark.evancloud.top:7101/bundle/sysImg/wechatPay.png" alt="微信收款码" width="240"> | <img src="https://spark.evancloud.top:7101/bundle/sysImg/aliPay.png" alt="支付宝收款码" width="240"> |

---

<p align="center">
  <img src="https://spark.evancloud.top:7101/bundle/sysImg/logo.png" alt="星火云应用平台" width="36"><br><br>
  <b>星火云应用平台</b> · 让 AI 融入企业日常业务<br>
  Made with ❤️ by wangdiankun · <a href="LICENSE">MIT License</a>
</p>
