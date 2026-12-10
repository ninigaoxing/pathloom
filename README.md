# 知径 Pathloom · AI 学习路径与知识图谱

> 在线仓库：https://gitee.com/lijiaxiang-git/pathloom

面向大学生的 Web 端学习伴侣：把一门课拆成一张可探索的知识图谱，用掌握度标记真实位置，
再让 AI 把目标铺成一周一周能执行的学习路径，并用错题诊断持续修正缺口。

作品定位对标 **蓝桥杯视觉艺术设计赛 · 交互设计（UI）非命题**，交付物包含可运行程序、课程报告（设计说明）与 A3 展板。

![Pathloom 演示：登录 → 看板 → 图谱 → 路径 → 诊断](output/Pathloom-demo.gif)

> GIF 为 46 秒高光（6fps / 760px）；完整 79 秒录屏见 [`output/Pathloom-demo.mp4`](output/Pathloom-demo.mp4)，
> 覆盖登录、看板、图谱缩放、路径重生成、错题诊断与设计规范，路径与诊断均由真实 DeepSeek 生成。

## 为什么值得看

- **完整全栈闭环**：Vue 3 + Spring Boot 3 + MySQL，登录、知识图谱、路径生成、打卡、错题诊断全链路可运行。
- **LLM 双引擎**：OpenAI 兼容接口 + 规则引擎自动降级；超时、额度不足、非 JSON、`kpId` 越界都会回退，
  每次调用写 `ai_log`（场景 / 耗时 / 状态）。
- **工程化有数据**：61 个后端测试、7 个前端测试、10 项 e2e；JaCoCo 行覆盖 **83.4%**、门禁 **75%**；
  Gitee Go CI（JDK 17 + Node 20）全绿。
- **可部署**：Docker Compose 一键起 MySQL + 后端 + 前端；多阶段构建、非 root、健康检查、安全响应头。
- **有设计取舍**：掌握度作为主数据模型，一处变化同步图谱 / 雷达 / 薄弱点 / 任务。

| 技术栈 | |
| --- | --- |
| 前端 | Vue 3 / TypeScript / Vite / Tailwind / ECharts / Pinia |
| 后端 | Spring Boot 3 / MyBatis-Plus / MySQL / JWT / Springdoc |
| AI | DeepSeek（OpenAI 兼容）/ 规则引擎兜底 / `ai_log` 审计 |
| 工程 | JUnit 5 + Mockito / Vitest / Docker Compose / Gitee Go |

```text
Browser (Vue 3)
   │  /api（Nginx 反代）
   ▼
Spring Boot 3 ── MyBatis-Plus ── MySQL 8
   │
   └── LlmClient ── OpenAI 兼容 API（DeepSeek）
          └── 超时/异常/越界 → RulePlanner / RuleDiagnoser → ai_log
```

> 30 秒体验：`Copy-Item .env.example .env` 后 `docker compose up -d --build`，
> 打开 http://localhost:5173，账号 `demo / 123456`。详细设计见 [docs/architecture.md](docs/architecture.md)。

---

## 一、项目组成

| 交付物 | 位置 | 说明 |
| --- | --- | --- |
| 可运行程序（前端） | `frontend/` | Vue 3 + Vite + TypeScript + Tailwind + ECharts |
| 可运行程序（后端） | `backend/` | Spring Boot 3 + MyBatis-Plus + MySQL + JWT |
| 数据库脚本 | `db/schema.sql`、`db/seed.sql` | 10 张表 + 2 门课 66 个知识点 + 关系与演示数据 |
| 设计说明 | `docs/report.md` | 需求、架构、交互、视觉、实现、测试 |
| 架构说明 | `docs/architecture.md` | 系统图、调用链、LLM 降级语义、数据模型 |
| 设计规范 | `docs/design-spec.md` | 色彩 / 字阶 / 组件 / 状态 / 无障碍 |
| 接口文档 | `docs/api.md` + `/swagger-ui.html` | 在线调试 |
| 视觉展板 | `docs/poster/index.html`、`docs/poster/Pathloom-A3.pdf` | 297×420mm 打印版式 |

---

## 二、环境要求

- JDK 17 及以上（JDK 17 为最低要求；本机 23.0.2 已实测编译、单测与运行）
- Node.js 18+（本机已验证 22.12.0，npm 10.9）
- MySQL 8.0+（本机 8.0.29，位于 `D:\MySQL\mysql-8.0.29-winx64`；`start.ps1` 会自动检测并尝试启动）
- `JWT_SECRET`：后端启动必需，至少 32 字节；`start.ps1` 未设置时会自动生成临时密钥
- **无需安装 Maven**：后端自带 Maven Wrapper（`backend/mvnw.cmd`），首次运行会自行下载 Maven 与依赖

---

## 三、快速启动（3 步）

### 1. 建库（可选）

后端已开启 `createDatabaseIfNotExist=true` 且启动时自动执行 `schema.sql` / `data.sql`，
**跳过这一步也能跑**。若希望用命令行先建库：

```powershell
powershell -ExecutionPolicy Bypass -File scripts\init-db.ps1
```

MySQL 还没运行时，可先单独启动：

```powershell
powershell -ExecutionPolicy Bypass -File scripts\start-mysql.ps1
```

### 2. 启动前后端

```powershell
powershell -ExecutionPolicy Bypass -File scripts\start.ps1
```

脚本会先检查 3306：MySQL 未运行时会尝试自动启动（Windows 服务或便携版）；
随后询问 MySQL 密码、可选大模型 Key，再打开两个窗口分别启动后端与前端。

只想检查环境、不启动服务：

```powershell
powershell -ExecutionPolicy Bypass -File scripts\start.ps1 -CheckOnly
```

手动启动：

```powershell
# 终端 1：后端（在 backend 目录）
$env:DB_PASSWORD="你的MySQL密码"
$env:JWT_SECRET="至少32字节的随机串"
.\mvnw.cmd spring-boot:run

# 终端 2：前端（在 frontend 目录）
npm install
npm run dev
```

### 3. 打开页面

- 前端：http://localhost:5173
- 后端：http://localhost:8081
- 接口文档：http://localhost:8081/swagger-ui.html

**演示账号：`demo` / `123456`**（首次启动自动创建，自带 3 周计划、已完成任务与错题记录）

### 4. 容器化启动（可选）

需要 Docker Desktop / Docker Engine + Compose：

```powershell
Copy-Item .env.example .env
# 编辑 .env，至少修改 MYSQL_ROOT_PASSWORD 和 JWT_SECRET（32 字节以上）
docker compose up --build
```

- 前端：http://localhost:5173（Nginx 把 `/api` 反代到后端）
- 后端：http://localhost:8081
- 数据在 `mysql-data` volume；`docker compose down -v` 会清空数据库

容器已配置健康检查与 `restart: unless-stopped`：MySQL healthy → 后端 healthy → 前端启动；
后端以非 root 用户 `pathloom`（uid 999）运行，前端使用 unprivileged Nginx（uid 101，监听 8080）；
后端通过 MySQL 应用账号 `pathloom` 连库，不使用 root；Nginx 附带基础安全响应头。

> 本机实测（2026-12-09）：`docker compose up -d --build` 成功，
> 容器版 `e2e-check.ps1` **10/10 PASS**，前端 5173 返回 200，MySQL 容器 healthy。

---

## 四、接入大模型（可选）

所有参数外置，密钥只存在后端，不进入前端打包产物：

| 环境变量 | 默认值 | 说明 |
| --- | --- | --- |
| `LLM_API_KEY` | 空 | 为空则自动使用规则引擎兜底 |
| `LLM_BASE_URL` | `https://api.deepseek.com` | 任何 OpenAI 兼容服务 |
| `LLM_MODEL` | `deepseek-chat` | 模型名 |
| `LLM_TIMEOUT` | `25` | 单次调用超时（秒） |
| `LLM_MAX_RETRIES` | `0` | 超时/5xx 的最大重试次数（0-5，0 表示不重试） |
| `LLM_ENABLED` | `true` | 临时关闭走规则引擎 |

```powershell
$env:LLM_API_KEY="sk-xxxx"
$env:LLM_BASE_URL="https://api.deepseek.com"
$env:LLM_MODEL="deepseek-chat"
.\mvnw.cmd spring-boot:run
```

> 后端启动还需要 `JWT_SECRET`（至少 32 字节）：`scripts\start.ps1` 在未设置时会自动生成临时密钥；
> 手动启动请先 `$env:JWT_SECRET="<32 字节以上的随机串>"`，生产环境务必固定配置，未提供时启动会直接失败。

**降级策略**：调用超时、额度不足、返回非 JSON、`kpId` 不在课程范围内时，自动切换到规则引擎
（按掌握度与难度切片生成路径、按关键词与掌握度定位知识点），保证任何环境都能完整演示。
每次调用都会写入 `ai_log` 表（场景、耗时、状态），便于报告里做可靠性统计。

---

## 五、演示动线（建议 5 分钟）

1. **登录** → 使用演示账号，左侧展示产品主张与知识网络动效。
2. **学习看板** → 四张指标卡、章节雷达、周节奏柱状、薄弱点 5 条、今日任务。
3. **知识图谱** → 拖拽/缩放，点节点看前置与后继，颜色即掌握度。
4. **学习路径** → 改目标与截止日期重新生成，观察「解析目标 → 匹配知识点 → 排布周次」分步提示；
   勾选任务后回到看板，掌握度与进度同步变化。
5. **错题诊断** → 用示例题目提交，查看归因知识点、错因、建议、练习与掌握度前后对比。
6. **设计规范页** → 说明设计系统如何落地（色彩语义、四态、无障碍）。

---

## 六、测试与验收

### 6.1 单元测试（无需数据库，随时可跑）

```powershell
cd backend
.\mvnw.cmd test
```

预期：`Tests run: 61, Failures: 0, Errors: 0, Skipped: 1`（60 个通过 + 1 个真实 LLM 测试按环境变量跳过），
`BUILD SUCCESS`。测试基于 JUnit 5 + Mockito，不连 MySQL、不会改动演示数据；
控制器测试只加载 MVC 切片（不加载 MyBatis）。JaCoCo 行覆盖率门禁为 **75%**（当前约 83%），低于阈值会构建失败。

一条命令跑完后端测试 + 前端检查：

```powershell
powershell -ExecutionPolicy Bypass -File scripts\check.ps1
```

加 `-E2E` 会在后端已启动时再跑全链路自测；加 `-SkipFrontend` 只跑后端。

前端组件测试（Vitest + jsdom）：

```powershell
cd frontend
npm test
```

预期：`Test Files 4 passed`、`Tests 7 passed`。

| 测试类 | 用例 | 覆盖点 |
| --- | --- | --- |
| `JwtUtilTest` | 3 | token 签发/解析闭环、篡改拒绝、短密钥启动校验 |
| `AuthServiceTest` | 5 | 登录成功、密码错误 401、用户不存在 401、重名 409、注册加密与初始化掌握度 |
| `CourseServiceTest` | 2 | 课程列表、课程知识点列表 |
| `GraphServiceTest` | 2 | 图谱节点/边/平均掌握度/薄弱与优势计数、课程不存在 404 |
| `PlanServiceTest` | 4 | LLM 正常返回 → AI 计划 + `ai_log=success`；LLM 异常 → 规则兜底 + `error`；kpId 越界 → 规则兜底 + `fallback`；课程不存在 404 |
| `OpenAiCompatibleClientTest` | 5 | 5xx 按 `LLM_MAX_RETRIES` 重试、默认 0 次不重试、4xx 去掉 `response_format` 重试一次、4xx 持续失败包装为 `LlmException`、缺 Key 不发请求 |
| `ApiControllerTest` | 10 | 统一响应体、参数校验 422、JWT 缺 token / 坏 token 401、登录限流 429、CORS 预检、课程 / 图谱 / 路径生成接口（Service mock） |
| `LoginRateLimiterTest` | 4 | 5 次失败后限流、成功重置、窗口过期、用户名大小写不敏感 |
| `MasteryServiceTest` | 4 | 掌握度 map/get、缺失行插入、0/100 边界 |
| `DiagnoseServiceTest` | 5 | AI 诊断成功、kpId 越界、模型异常降级、课程 404、历史记录 |
| `DashboardServiceTest` | 4 | 掌握度 / 连续打卡 / 薄弱点聚合、计划任务、首课程回退、无用户 |
| `DataInitializerTest` | 2 | 首次启动创建 demo 并播种计划/错题；已有数据时跳过 |
| `RulePlannerTest` | 3 | 掌握度 / 难度排序、周任务分配、空知识点 |
| `RuleDiagnoserTest` | 3 | 关键词命中、最低掌握度兜底、空列表 |
| `JsonExtractorTest` | 4 | 纯 JSON、代码块包裹、非法输入、trim |
| `OpenAiCompatibleClientLiveTest` | 1（默认跳过） | 设置 `LLM_API_KEY` 后真实调用模型，校验返回可解析 JSON |

> 本机 JDK 23 已跑通；JDK 17 也已在 Gitee Go CI 上通过 `mvn test`（Spring Boot 3.2 最低要求 17）。
> `backend/pom.xml` 已固定 `lombok 1.18.36`，并通过 `annotationProcessorPaths` 显式声明处理器，
> JDK 17 与 23 都无需 `-proc:full`；`mockito 5.23.0` 用于兼容 JDK 23。

### 6.2 全链路自测（需后端 + MySQL 已启动）

```powershell
powershell -ExecutionPolicy Bypass -File scripts\e2e-check.ps1
```

预期输出 **10 项 `[PASS]`**，覆盖：

| # | 覆盖点 | 验证内容 |
| --- | --- | --- |
| 1 | 登录 | `demo / 123456` 返回 token 与用户信息 |
| 2 | 课程列表 | 至少 2 门课 |
| 3 | 知识图谱 | 节点 > 30、关系 > 30，并返回平均掌握度 |
| 4 | 看板聚合 | 4 张指标卡，掌握度 / 近 7 天 / 连续天数 / 薄弱点齐全 |
| 5 | 读取现有路径 | 有活动计划时返回周任务（没有则提示进入生成流程） |
| 6 | 生成学习路径 | 返回周计划、来源（AI/RULE）与摘要 |
| 7 | 任务打卡 | 勾选后完成数 +1、进度上升；脚本会自动回滚，保持数据整洁 |
| 8 | 错题诊断 | 归因知识点，返回掌握度前后值与变化量 |
| 9 | 看板复核 | 诊断后薄弱点数量同步 |
| 10 | 诊断历史 | 至少 1 条记录 |

> 注意：第 6～8 项会写入演示账号数据（新计划、新诊断记录），建议在正式演示前跑一遍确认链路，
> 跑完可重新导入 `db/seed.sql` 恢复初始演示状态。
>
> 本机实测（2026-12-09）：MySQL 8.0.29 + JDK 23 下 10 项全部 `[PASS]`。
> 另用真实 DeepSeek Key 复跑一次：路径与诊断来源均为 AI，仍 10/10 `[PASS]`。

### 6.3 大模型降级验证

降级语义：**超时、额度不足、返回非 JSON、`kpId` 越界时自动切规则引擎，功能不中断**；
每次调用都会写 `ai_log`（场景、耗时、状态），便于报告里做可靠性统计。

**方法 A：直接关闭大模型（最简单）**

```powershell
$env:LLM_ENABLED="false"
# 或清空 Key
$env:LLM_API_KEY=""
```

重启后端后生成路径，预期接口返回 `source=RULE`，前端标注「规则引擎」。

**方法 B：模拟模型不可达（走超时/异常分支）**

```powershell
$env:LLM_API_KEY="sk-test-invalid"
$env:LLM_BASE_URL="http://127.0.0.1:9"
$env:LLM_TIMEOUT="8"
```

重启后端 → 生成路径。预期连接被拒绝后很快回退（若网络层超时，最多 8 秒），`source=RULE`。
本机实测（2026-12-09，`LLM_MAX_RETRIES=1`）：0.3 秒回退，`source=RULE`，`ai_log` 新增 `error / 243ms`。

**查审计日志**（确认降级被记录）：

```sql
SELECT id, scene, status, latency_ms, created_at
FROM pathloom.ai_log ORDER BY id DESC LIMIT 5;
```

`status` 取值：`success`（模型正常）、`fallback`（返回不可解析或 `kpId` 越界）、`error`（超时/额度/网络）。

**方法 C：脚本自动化**

```powershell
# 前置：MySQL 已启动；脚本会自动打包 jar（已有 jar 可加 -SkipBuild）
powershell -ExecutionPolicy Bypass -File scripts\llm-fallback-check.ps1 -DbPassword 你的密码
```

脚本默认以仓库根目录为 `-Root`，会检查 8081 是否空闲、自动 `mvnw package`、以不可达模型地址启动后端，
生成一次路径并打印来源与最近 3 条 `ai_log`；结束后**只停止自己启动的进程**。
MySQL 客户端会从 PATH 或常见安装路径自动查找（也可用 `-MySqlPath` 指定）。
本机实测（2026-12-09）：自动打包 → 0.2 秒回退 `RULE` → `ai_log` 新增 `error / 38ms`，脚本退出码 0。

**方法 D：真实模型连通性测试（需 Key）**

```powershell
$env:LLM_API_KEY="sk-..."
cd backend
.\mvnw.cmd "-Dtest=OpenAiCompatibleClientLiveTest" test
```

未设置 `LLM_API_KEY` 时该测试会自动跳过；设置后真实调用一次模型，校验返回是否包含可解析 JSON。
2026-12-09 实测：真实 DeepSeek 调用成功（1.1s）；整套 e2e 中路径与诊断来源均为 AI，
`ai_log` 记录 `plan/success/3219ms` 与 `diagnose/success/1189ms`。

### 6.4 演示账号

| 账号 | 密码 | 说明 |
| --- | --- | --- |
| `demo` | `123456` | 首次启动自动创建，自带 3 周计划、已完成任务、错题记录与掌握度基线 |

### 6.5 持续集成（Gitee Go）

仓库根目录 `.workflow/pathloom-ci.yml` 定义流水线：推送 `main` 时
后端用 JDK 17 跑 `mvn test`（含 JaCoCo 75% 行覆盖门禁并生成报告），前端用 Node 20 跑
`npm ci`、`npm run typecheck`、`npm test`、`npm run build`。

本地等价命令：

```powershell
powershell -ExecutionPolicy Bypass -File scripts\check.ps1
```

> 已在本仓库 Gitee Go 上跑通（2026-12-09）：`#1`、`#2` 及后续提交（含 `9a3f266`）构建均成功，
> 后端 JDK 17 的 `mvn test`（含 75% 覆盖率门禁）与前端 Node 20 的
> `npm ci / typecheck / test / build` 全绿。

### 6.6 安全与许可

- `JWT_SECRET` 必须由环境变量提供（至少 32 字节），未提供时后端直接启动失败；
- `CORS_ALLOWED_ORIGINS` 可配置允许来源（默认 `*`，生产建议填具体前端域名，逗号分隔）；
- 登录失败限流：同一用户名 5 分钟内最多 5 次失败，超出返回 `code=429`
  （实测：5 次 `401` 后第 6 次 `429`，其它用户名不受影响）；
- 后端容器以非 root（uid 999）运行；前端为 unprivileged Nginx（uid 101）；
- 后端使用 MySQL 应用账号 `pathloom`，root 账号仅用于容器初始化；
- Nginx 添加 `X-Content-Type-Options`、`X-Frame-Options`、
  `Referrer-Policy`、`Permissions-Policy`；
- 健康检查：`/actuator/health`（仅暴露 health），Docker Compose 按健康状态编排启动；
- 许可证：MIT，见 [LICENSE](LICENSE)。

---

## 七、目录结构

```
Pathloom/
├── backend/            Spring Boot 服务（mvnw 自带）
├── frontend/           Vue 3 前端
├── db/                 建表与种子数据
├── docs/               课程报告、设计规范、接口文档、A3 展板
├── scripts/            建库、启动与自测脚本
├── .workflow/          Gitee Go 流水线配置
├── docker-compose.yml  容器化部署（MySQL + 后端 + 前端）
└── PROGRESS.md         任务进度记录（每完成一项更新）
```

---

## 八、常见问题

**Q：后端启动报 `Access denied for user 'root'`**
A：数据库密码只从环境变量读取（仓库里不存任何密码）。设置 `$env:DB_PASSWORD="你的密码"` 后再启动，
或直接用 `scripts\start.ps1`，它会交互式询问密码。

**Q：MySQL 未运行 / 3306 没有监听**
A：`scripts\start.ps1` 会自动尝试启动；也可单独运行
`powershell -ExecutionPolicy Bypass -File scripts\start-mysql.ps1`。
它会优先启动 Windows 服务，其次在常见目录查找便携版 mysqld。
仍失败时用 `-BaseDir`（安装目录）或 `-DataDir`（数据目录）显式指定。

**Q：8080 / 5173 端口被占用**
A：本机 8080 已被系统服务 `ApplicationWebServer.exe` 占用，因此后端默认端口改为 **8081**；
如需再改，设置环境变量 `SERVER_PORT` 或修改 `application.yml`；前端可用 `npm run dev -- --port 5174`。

**Q：首次启动很慢**
A：Maven Wrapper 需要下载 Maven 与依赖（约 1-3 分钟），之后有本地缓存会快很多。

**Q：AI 功能看起来「不智能」**
A：说明没有配置 `LLM_API_KEY`，当前走规则引擎。配置后重启即可，无需改代码。

**Q：`docker compose` 拉镜像超时**
A：Docker Hub 在部分网络不可达。可在 Docker Desktop 的 `daemon.json` 配置
`registry-mirrors`（例如 `https://docker.m.daocloud.io`），重启引擎后重试。

**Q：中文在数据库里乱码**
A：脚本已统一 `utf8mb4`；如手工导入，请加 `--default-character-set=utf8mb4`。
