# 进度记录（PROGRESS）

> 规则：每完成一项任务就更新本文件；只记录真实执行过的命令与结果，不写「应该通过」。
> 约定（2026-12-09）：所有安装、工具、临时文件与任务产物统一放 D 盘；C 盘不新增安装。
> Docker 安装目录 `D:\Docker`，数据目录 `D:\DockerData`。
> 最近更新：2026-12-09

## 任务看板

| 优先级 | 任务 | 状态 | 备注 |
| --- | --- | --- | --- |
| P1 | 清理仓库（课程材料 / README 目录名） | 已完成 | 见下方任务记录 |
| P1 | 补 JUnit 测试（≥10） | 已完成 | 7 个测试类、29 个用例，`mvnw test` 退出码 0 |
| P2 | README「测试 / 验收」章节 | 已完成 | 新增「六、测试与验收」：21 项单测、10 项 e2e 覆盖点、3 种降级验证方法、演示账号 |
| P3 | `LLM_MAX_RETRIES` 参数化 | 已完成 | 默认 0 保持旧行为；顺带修复 4xx 重试后异常未包装、导致不降级的缺陷 |
| P3 | 演示录屏 / GIF | 已完成 | 79 秒 MP4 + 46 秒 GIF，真实 AI 生成路径与诊断 |
| 补充 | 降级脚本 `llm-fallback-check.ps1` 参数化 | 已完成 | 去掉旧机器硬编码；临时 MySQL 上真跑 `EXIT=0` |
| 补充 | 一键启动（MySQL 自动检测/启动） | 已完成 | 新增 `start-mysql.ps1`；`start.ps1` 增加 `-CheckOnly` 与端口预检 |
| 补充 | 控制器层 `@WebMvcTest` | 已完成 | 8 个用例；测试切片不加载 MyBatis/数据库 |
| 补充 | 数据脚本一致性核对 | 已完成 | `db` 与 `resources` 下的 schema/seed 字节一致（SHA-256 相同） |
| 补充 | 测试/验收文档同步 | 已完成 | `report.md` 补 7.7 自动化回归；`acceptance.md` 更新为 29 个测试 |
| 补充 | 一键检查 `check.ps1` + `.gitattributes` | 已完成 | 3/3 通过（29 测试 + typecheck + build） |
| 补充 | 前端 Vitest 组件测试 | 已完成 | 4 个文件 / 7 个用例，`npm test` 全绿 |
| 补充 | 构建可移植性 + 真实 LLM 门控测试 | 已完成（真实调用通过） | JDK 17 CI 通过；DeepSeek 实连成功，e2e 来源 AI |
| 补充 | Gitee Go CI | 已完成（已跑通） | `.workflow/pathloom-ci.yml`；`#1`/`#2` 构建全绿 |
| 补充 | Docker 部署 | 已完成（已构建运行） | 容器版 e2e 10/10；安装与数据均在 D 盘 |
| 补充 | 真实 MySQL 验证 | 已完成 | 密码 123456：init-db + 后端 + e2e 10/10 |
| 补充 | 安全加固（CORS / 登录限流 / LICENSE） | 已完成 | CORS 可配置、5 次失败限流、MIT |
| 补充 | JaCoCo + CI typecheck | 已完成 | 行覆盖 83.4%，门禁 75% |
| 补充 | 生产化加固 | 已完成 | Actuator 健康检查、Compose healthcheck、非 root、Nginx 安全头、覆盖率门禁 |
| 补充 | 容器全链路去 root | 已完成 | 前端 unprivileged Nginx（101）、后端 999、MySQL 应用账号 |

## 任务记录

### 2026-12-09 P1 仓库清理

**目的**：让 `git status` 干净，仓库里不混入课程提交材料，README 目录名与真实目录一致。

**决定**：`课程报告交付/` 和根目录的 `Vue课程报告-*.docx` 加进 `.gitignore`，只留在本地、不提交。
原因：两者合计约 15 MB 二进制（其中 `Vue课程作业源代码-*.zip` 是 6.7 MB 的源码快照），
一旦提交就会永久留在 git 历史里，之后很难瘦身；交作业只需要本地文件，不影响任何功能。

**改动文件**：
- `.gitignore`：新增 `tmp/`、`课程报告交付/`、`/Vue课程报告-*.docx` 三条规则
- `README.md`：目录树里的 `campus-learning-ai/` 改为 `Pathloom/`
- `PROGRESS.md`：新增本文件

**验证**：
- `git check-ignore -v` 确认两条课程材料规则命中
- `git status --porcelain` 只显示 `.gitignore`、`README.md` 两个受控修改，课程材料不再出现在未跟踪列表

**提交**：已在本地提交（`chore(repo): ignore course submission files and fix README directory name`），**未 push**，远程仓库无变化。

### 2026-12-09 P1 补 JUnit 测试（16 个用例）

**目的**：给核心链路补自动化回归，覆盖登录、课程/图谱查询、路径生成的 LLM 正常与降级分支、
kpId 越界、`ai_log` 写入；让 `cd backend; .\mvnw.cmd test` 可独立验收。

**方案**：纯 JUnit 5 + Mockito 单元测试，**不启动 Spring、不连 MySQL**。
原因：本机 MySQL 服务未运行，且仓库的 `schema.sql` 是 MySQL 方言；用 mock 控制 LLM 与 Mapper，
测试在任何机器都能稳定跑，也不会污染演示数据。

**新增文件**（`backend/src/test/java/com/pathloom/`）：
- `common/JwtUtilTest.java`（3）：签发/解析闭环、篡改 token 返回 null、短密钥启动即拒绝
- `service/AuthServiceTest.java`（5）：登录成功、密码错误 401、用户不存在 401、重名注册 409、注册时 BCrypt + 初始化掌握度 + 签发 token
- `service/CourseServiceTest.java`（2）：课程列表、课程知识点列表
- `service/GraphServiceTest.java`（2）：节点/边/平均掌握度/薄弱与优势计数；课程不存在 404
- `service/PlanServiceTest.java`（4）：LLM 返回合法 JSON → `source=AI` 且 `ai_log=success`；
  LLM 抛 `LlmException` → `source=RULE` 且 `ai_log=error`；kpId 全部越界 → 规则兜底且 `ai_log=fallback`；课程不存在 404

**构建兼容性修复**（不改业务代码）：
- 本机只有 JDK 23（`java -version` = 23.0.2），而 Boot 3.2.5 默认 Lombok 1.18.30 在 JDK 23 下不生成 getter/setter。
  已在 `backend/pom.xml` 固定 `lombok.version=1.18.36`。
- JDK 23 默认不自动执行注解处理器，已在 `maven-compiler-plugin` 增加 `-proc:full`。
- Mockito 5.7.0 / ByteBuddy 1.14.13 在 JDK 23 上无法 inline mock，已覆盖 `mockito.version=5.23.0`、`byte-buddy.version=1.18.11`。

**验证（真实执行）**：
- `cd backend; .\mvnw.cmd test` → `EXIT=0`，`Tests run: 16, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`
- surefire 报告逐类确认：Jwt 3、Auth 5、Course 2、Graph 2、Plan 4

**已知非阻塞现象**：
- 测试日志里的中文在 PowerShell 控制台显示为乱码（控制台编码问题，不影响断言）。
- Mockito 在 JDK 23 上通过动态挂载 agent 工作，会打印 self-attaching 警告；未来 JDK 可能禁止，属 P3 可优化项。

### 2026-12-09 P2 README 增加「测试 / 验收」章节

**目的**：让验收过程可照着做，不依赖口头说明；同时把「预期结果」写清楚，避免把没跑过的结果说成通过。

**改动**：
- `README.md` 新增「六、测试与验收」：
  - 6.1 单元测试：命令、16 个用例逐类覆盖点、JDK 17/23 兼容说明
  - 6.2 全链路自测：`e2e-check.ps1` 的 10 个 `[PASS]` 覆盖点逐条列出，并提示会写入演示数据
  - 6.3 降级验证：方法 A 关闭大模型、方法 B 指向不可达地址、方法 C 脚本自动化；附 `ai_log` 查询 SQL 与 status 含义
  - 6.4 演示账号：`demo / 123456`
- 原来的「五之二、自测脚本」并入上章并删除；目录结构顺延为「七」、常见问题为「八」
- 环境要求 JDK 一行改为「17 及以上，JDK 23 已兼容验证」；目录树补上 `PROGRESS.md`

**验证**：
- 章节序号人工核对：一～八连续，无重复标题
- 10 项 e2e 覆盖点逐条对照 `scripts/e2e-check.ps1` 的 `Check` 调用与断言
- **未运行 e2e / 降级脚本**：本机 MySQL 服务不存在、3306 无监听、无 mysql 客户端，跑不了就不写「已通过」

**遗留**：
- `scripts/llm-fallback-check.ps1` 的 `-Root` 默认值仍是旧机器路径（`C:\Users\ASUS\Desktop\campus-learning-ai`）、
  `-DbPassword` 默认 123456，且会强制结束所有 java 进程。README 已注明用参数覆盖；后续可单独参数化。

### 2026-12-09 P3 LLM_MAX_RETRIES 参数化（含 4xx 异常包装修复）

**目的**：让模型瞬时失败（超时/5xx）可配置重试，同时保持默认行为不变。

**发现并修复的缺陷**：原 `OpenAiCompatibleClient` 遇到 4xx 会去掉 `response_format` 再调一次，
但第二次失败抛的是 `RestClientResponseException`，而 `PlanService` 只捕获 `LlmException`。
后果：Key 无效 / 额度不足（401/402/429）时**不会降级、不写 `ai_log`，接口直接 500**，
与 README 宣称的降级语义不符。

**改动**：
- `LlmProperties` 新增 `maxRetries`（默认 0）；`application.yml` 映射 `LLM_MAX_RETRIES`
- `OpenAiCompatibleClient.chatJson` 改为循环：5xx/超时按 `maxRetries`（钳制 0-5）重试，
  退避 `200ms × 次数`（最多 600ms）；4xx 只做一次「去掉 `response_format`」的重试（不占重试次数），
  之后统一包装为 `LlmException` 交给降级逻辑
- 新增 `OpenAiCompatibleClientTest`（5 个用例，用 JDK 自带 `HttpServer` 模拟上游，不依赖外网）
- README 环境变量表新增 `LLM_MAX_RETRIES`

**验证**：
- `cd backend; .\mvnw.cmd test` → `EXIT=0`，`Tests run: 21, Failures: 0, Errors: 0, Skipped: 0`
- 新增用例：5xx 重试到上限、默认 0 不重试、4xx 去掉 `response_format` 后成功、4xx 持续失败包装为 `LlmException`、缺 Key 不发请求

**未验证**：没有调用真实 DeepSeek 接口（本机无 Key、无 MySQL），重试与 4xx 行为由本地 HTTP 服务模拟。

### 2026-12-09 环境补测：真实 e2e 与降级验证（非代码改动，仅验证）

**背景**：本机没有 MySQL 服务（3306 无监听），但发现 `D:\MySQL\mysql-8.0.29-winx64` 有完整安装。
为了不碰原有 `data` 目录，新建了隔离实例：

- `tmp/mysql-data`（git 忽略）用 `mysqld --initialize-insecure` 初始化，root 空密码
- `--port=3306 --character-set-server=utf8mb4` 启动，只监听 127.0.0.1
- 后端以 `DB_PASSWORD`（空）启动，`schema.sql` / `data.sql` 自动建表与灌入 2 门课 66 个知识点

**e2e 结果（真实执行 `scripts/e2e-check.ps1`）**：
- `EXIT=0`，`10 [PASS] / 0 [FAIL]`
- 关键数据：课程 2 门；图谱节点 36 / 关系 42 / 均掌握度 56%；看板 4 卡；
  路径生成 2 周；打卡后回滚；诊断归因「背包问题」掌握度 50 → 43；诊断历史 2 条

**降级结果（手工等价流程，`LLM_API_KEY=sk-test-invalid`、`LLM_BASE_URL=http://127.0.0.1:9`、`LLM_MAX_RETRIES=1`）**：
- 生成路径耗时 0.3 秒，`source=RULE`，`usedAi=false`
- `ai_log` 新增记录：`scene=plan, status=error, latency_ms=243, response=模型服务超时或不可达`

**清理**：后端与临时 MySQL 均已停止，3306 / 8081 已释放；`tmp/mysql-data` 保留以便下次复用（已在 .gitignore）。

**说明**：当时未运行 `scripts/llm-fallback-check.ps1` 本身——它硬编码旧机器路径、默认密码 123456，
并会 `Stop-Process java` 杀掉所有 Java 进程；先用等价手工流程验证。该脚本已在下方任务中参数化并真跑通过。

### 2026-12-09 降级脚本参数化（`scripts/llm-fallback-check.ps1`）

**问题**：原脚本写死旧机器路径 `C:\Users\ASUS\Desktop\campus-learning-ai`、默认密码 123456，
用 `Stop-Process java` 杀掉所有 Java 进程，固定 `Start-Sleep 16`，并写死 MySQL 客户端路径。
换机器/换密码就跑不了，还会误杀其它 Java 程序。

**改动**：
- 默认 `-Root` 取仓库根目录；新增 `-BaseUrl`、`-DbUser`、`-DbPassword`、`-MySqlPath`、
  `-SkipBuild`、`-StartupTimeoutSeconds`
- 8081 被占用时直接报错并提示 PID，不再结束其它进程
- jar 不存在时自动 `mvnw package -DskipTests`
- 轮询登录接口判断就绪（最多 90 秒），替代固定 sleep
- 只停止自己 `Start-Process` 的 PID；日志写到 `tmp/`
- MySQL 客户端自动从 PATH 与常见路径查找；找不到就跳过查询并提示
- 文件保存为 UTF-8 with BOM：Windows PowerShell 5.1 才能正确解析中文

**验证（真实执行，与验收命令一致）**：
- 临时 MySQL 8.0.29 运行中，执行 `powershell -ExecutionPolicy Bypass -File scripts\llm-fallback-check.ps1`
- 自动打包 `BUILD SUCCESS`；生成耗时 0.2s，来源 `RULE`；
  `ai_log` 新增 `error / 38ms / 模型服务超时或不可达`；脚本退出码 `0`
- 结束时只停止自己启动的 PID（33300），未影响其它进程

**限制**：脚本要求 8081 空闲、MySQL 已在 3306 运行；若后端已在跑，请先停止再执行。

### 2026-12-09 P3 演示录屏（GIF + MP4）

**目标**：产出可直接放 README / 面试展示的演示素材。

**工具**：Playwright（Python 1.65.3）+ 系统 Edge（headless）+ ffmpeg（imageio-ffmpeg 9.0.2）。
本机未下载 Playwright 浏览器，使用 `channel="msedge"` 免下载；`playwright install ffmpeg` 补齐录制所需编码器。

**录制流程（1280×720，67 秒）**：
1. 登录页点击「使用演示账号 demo / 123456」
2. 学习看板：四张指标卡、雷达图、周节奏
3. 知识图谱：悬停节点、滚轮缩放
4. 学习路径：重新生成一次路径
5. 错题诊断：填入示例题 → 开始诊断 → 查看归因与掌握度变化
6. 设计规范页
7. 回到看板收尾

**产物**（`output/`）：
- `Pathloom-demo.gif`：32 秒高光，800px / 7fps，6.49 MB
- `Pathloom-demo.mp4`：完整 67 秒，H.264，1.52 MB
- 原始 webm 已删除；`output/demo-raw/` 与 `output/*.webm` 已加入 .gitignore

**验证**：
- 抽取 4s / 12s / 22s / 47s 帧，确认登录、看板（41% 进度、11 个薄弱点）、图谱、诊断结果均正常渲染
- 为保证演示数据干净，录制前重置了临时库 `pathloom`（仅临时实例，不影响原数据）
- 录制后已停止后端 / Vite / 临时 MySQL，3306 / 8081 / 5173 均已释放

**说明**：录屏未配置 LLM Key，界面会标注「规则引擎」，符合项目的降级设计。

### 2026-12-09 一键启动完善（MySQL 自动检测/启动）

**背景**：本机 MySQL 未注册服务、3306 不监听，直接跑 `start.ps1` 会连不上数据库；
`init-db.ps1` 也只在 `Program Files` 找 mysql.exe，识别不到 `D:\MySQL`。

**改动**：
- 新增 `scripts/start-mysql.ps1`：3306 已监听则直接返回；优先启动 Windows 服务；
  否则在常见目录（`D:\MySQL`、`D:\mysql`、`Program Files`）查找便携版 mysqld；
  支持 `-BaseDir`、`-DataDir`、`-Port`、`-DryRun`；启动后轮询端口，失败打印日志尾部。
- `scripts/start.ps1`：启动前自动调用 `start-mysql.ps1`；新增 `-CheckOnly` 只做环境检查；
  预检 8081/5173，被占用时明确报错；`Test-PathloomPort` 用 TcpClient 600ms 探测。
- `scripts/init-db.ps1`：mysql.exe 搜索范围补上 `D:\MySQL\mysql-8.0.29-winx64` 等便携版路径。
- README：环境要求、快速启动、FAQ（MySQL 未运行）同步；`docs/acceptance.md` 更新为 2026-12-09 实测环境。

**验证（真实执行）**：
- `start-mysql.ps1 -DryRun` → 正确识别 `D:\MySQL\mysql-8.0.29-winx64\bin\mysqld.exe` 与 `my.ini`
- `start-mysql.ps1 -DataDir tmp/mysql-data` → 启动成功（PID 28912），3306 可查询（course=2）
- MySQL 运行时 `start.ps1 -CheckOnly` → `EXIT=0`
- 停止 MySQL 后 `start.ps1 -CheckOnly` → `EXIT=1`，提示「MySQL 未监听 3306」
- 两个脚本通过 PowerShell 语法解析（UTF-8 BOM，兼容 Windows PowerShell 5.1）

**未验证**：没有用真实 root 密码完整跑一遍 `start.ps1` 启动前后端（密码未知）；
自动启动分支用的是隔离数据目录，`-CheckOnly` 与 `start-mysql.ps1` 已单独验证。

### 2026-12-09 控制器层 @WebMvcTest（8 个用例）

**目标**：补 HTTP 层契约测试：统一响应体、参数校验、JWT 过滤器、异常映射，且不依赖数据库。

**问题**：直接用 `@WebMvcTest` 会加载主类上的 `@MapperScan`，启动时报
`Property 'sqlSessionFactory' or 'sqlSessionTemplate' are required`。

**解决**：新增测试专用配置 `com.pathloom.webtest.WebSliceTestApplication`，
只 `@Import` 控制器、`GlobalExceptionHandler`、`JwtAuthFilter`、`WebConfig`，不扫描 MyBatis；
测试用 `@WebMvcTest` + `@ContextConfiguration` 指向它，`JwtUtil` 用 `@MockBean`。

**覆盖（8 个）**：
- 登录成功返回 token 与用户信息
- 用户名空白 → `code=422`
- 缺 token → HTTP 401 / `code=401`「请先登录」
- 坏 token → HTTP 401 / `code=401`「登录已过期」
- 带 token 查课程列表
- 带 token 查图谱（节点掌握度与统计）
- 带 token 生成路径（source / totalWeeks）
- 目标空白 → `code=422`

**验证**：
- `-Dtest=ApiControllerTest` → 8 个用例全过
- 全量 `.\mvnw.cmd test` → `EXIT=0`，`Tests run: 29, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`

### 2026-12-09 数据脚本一致性核对

**目的**：确认 `db/schema.sql`、`db/seed.sql` 与后端启动自动执行的
`backend/src/main/resources/schema.sql`、`data.sql` 没有分叉。

**结果（SHA-256）**：
- schema：`DEC56913…B0D1338`，两处哈希相同；大小 6962 字节
- seed/data：`B1C06F25…2838458C`，两处哈希相同；大小 14655 字节

**结论**：两套文件当前字节级一致，`init-db.ps1` 与后端自动初始化导入的是同一份数据。
后续若修改种子数据，必须同时更新两处，否则会分叉。

### 2026-12-09 测试/验收文档同步

**改动**：
- `docs/acceptance.md`：单元测试数字 21 → 29；一键脚本清单补 `start-mysql.ps1`
- `docs/report.md`：7.1 测试环境更新为当前机器（JDK 23.0.2 / Node 22.12 / MySQL 8.0.29）；
  7.3 模型超时表述改为「连接被拒绝约 0.2s 降级，网络超时最多 `LLM_TIMEOUT`」；
  7.6 标注为原始开发机记录；新增 7.7 自动化回归表（29 个测试 / e2e 10 项 / 降级 / 前端构建）

**验证**：核对文档中的命令与数字；本次只改文档，未改代码，未重复跑测试。

### 2026-12-09 一键检查与换行规范

**改动**：
- 新增 `scripts/check.ps1`：依次跑后端 `mvnw test`、前端 `typecheck`、`build`；
  支持 `-E2E`（需后端已启动）与 `-SkipFrontend`；失败时打印日志末尾并返回非 0。
- 新增 `.gitattributes`：`* text=auto`，ps1/cmd 用 CRLF、sh 用 LF，
  gif/mp4/webm/docx/zip 标记为二进制，消除每次提交的 LF→CRLF 警告。
- README 6.1 增加一键检查用法。

**验证（真实执行）**：
- `powershell -ExecutionPolicy Bypass -File scripts\check.ps1` → 3 项全部 `[PASS]`，`CHECK_EXIT=0`
- 后端：`Tests run: 29, Failures: 0, Errors: 0`
- `git check-attr` 确认 `*.ps1` 为 `text eol=crlf`、GIF 为 binary

**E2E 分支验证**：临时 MySQL 8.0.29 + 后端启动后执行 `check.ps1 -E2E` → 4 项全部 `[PASS]`
（29 测试 / typecheck / build / e2e），`CHECK_EXIT=0`；验证后已停止服务，3306/8081/5173 已释放。

### 2026-12-09 前端 Vitest 组件测试

**目的**：补前端自动化测试，覆盖状态展示、指标卡、Toast 与登录页表单。

**改动**：
- `frontend/package.json`：新增 `test` / `test:watch`，devDependencies 增加 vitest、@vue/test-utils、jsdom
- 新增 `frontend/vitest.config.ts`（jsdom 环境）
- 新增 4 个测试文件：
  - `stores/toast.test.ts`（2）：追加与 3.2s 自动移除、按 id 移除
  - `components/StateView.test.ts`（2）：loading 骨架数量、error 文案与 action 事件
  - `components/MetricCard.test.ts`（1）：名称 / 数值 / 单位 / 提示
  - `views/LoginView.test.ts`（2）：空表单校验、演示账号登录并跳转看板
- `scripts/check.ps1`：加入 `npm test` 步骤

**验证**：
- `npm test` → `Test Files 4 passed`、`Tests 7 passed`，`EXIT=0`
- `npm run typecheck` → `EXIT=0`（测试文件也通过 vue-tsc）

### 2026-12-09 构建可移植性与真实 LLM 门控测试

**背景**：`-proc:full` 只在部分 JDK 补丁版本可用（JDK 17.0.11+ / 11.0.23+ / 23），
CI 使用早期 JDK 17 会报 `invalid flag: -proc:full`。

**改动**：
- `backend/pom.xml`：移除 `-proc:full`，改为 `annotationProcessorPaths` 显式声明 Lombok 处理器，
  JDK 17 与 23 都不再依赖该参数。
- 新增 `backend/src/test/java/com/pathloom/llm/OpenAiCompatibleClientLiveTest.java`，
  用 `@EnabledIfEnvironmentVariable(named = "LLM_API_KEY", matches = ".+")` 门控；
  设置 Key 后真实调用一次模型，校验返回包含可解析 JSON。

**验证**：
- `.\mvnw.cmd clean test` → 29 个用例全绿，`EXIT=0`
- 默认 `.\mvnw.cmd test` → `Tests run: 30, Failures: 0, Errors: 0, Skipped: 1`（29 通过 + 1 跳过）

**真实调用验证（2026-12-09）**：
- 用户临时提供 DeepSeek Key（未写入仓库，建议用后轮换）
- `OpenAiCompatibleClientLiveTest` → 1 个用例通过（1.1s，返回可解析 JSON）
- 后端接真实 Key + 临时 MySQL 跑 e2e → 10/10 PASS；路径来源 AI，诊断来源 AI
- `ai_log`：`plan/success/3219ms`、`diagnose/success/1189ms`

### 2026-12-09 Gitee Go CI 配置

**改动**：新增 `.workflow/pathloom-ci.yml`：
- push `main` 触发
- 后端阶段：`build@maven`，JDK 17，`mvn -B -f backend/pom.xml test`
- 前端阶段：`build@nodejs`，Node 20，`npm --prefix frontend ci` / `test` / `run build`

**验证**：
- Python PyYAML 解析通过（`name=pathloom-ci`，两个 stage：backend / frontend）
- 2026-12-09 在 Gitee Go 实际运行：`#1`（Webhook 触发）与 `#2`（手动触发）两次构建均成功，
  「后端测试」「前端测试与构建」两个阶段全绿；后端跑在 JDK 17，前端跑在 Node 20。
- 这同时验证了 `annotationProcessorPaths` 在 JDK 17 下可用（此前只在本机 JDK 23 验证过）。
- 2026-12-09 复验：`9a3f266`（61 个测试 / 83.4% 覆盖率）推送后构建全绿（用户确认）。

**踩过的坑**：新版 Gitee Go 的 `stage` 是标识字符串，`steps` 必须与 `stage` 同级；
触发器分支用 `precise`/`prefix` 而不是 `include`（`include` 是正则匹配）。

### 2026-12-09 演示素材更新（真实 AI 版）

**目的**：把 README 里的演示从“规则引擎”换成真实 DeepSeek 生成。

**过程**：
- 临时 MySQL + 后端接真实 Key 启动，重置演示库后录制。
- 第一次录制时路径页目标输入框为空，点「重新生成」实际未触发生成（数据库只有 seed 的 RULE 计划）；
  修正脚本先填入目标再点击，重新录制。
- 第二次结果：路径 `source=AI`（5.2s），诊断 `source=AI`（1.5s），`ai_log` 两条 `success`。

**产物**：
- `output/Pathloom-demo.mp4`：79 秒完整流程，1.73 MB
- `output/Pathloom-demo.gif`：46 秒高光，760px / 6fps，6.87 MB
- 原始 webm 与 demo-raw 已删除（保留在 .gitignore 规则内）

**说明**：Key 由用户临时提供，未写入仓库；演示数据来自隔离的 `tmp/mysql-data`，不影响原库。

### 2026-12-09 Docker 部署与真实 MySQL 验证

**Docker（本机无 Docker，未实际构建）**：
- `backend/Dockerfile`：`maven:3.9-eclipse-temurin-17` 构建 → `eclipse-temurin:17-jre` 运行
- `frontend/Dockerfile`：`node:20-alpine` 构建 → `nginx:1.27-alpine`；`nginx.conf` 将 `/api` 反代到 `backend:8081`
- `docker-compose.yml`：MySQL 8.0（healthcheck）+ 后端 + 前端；数据放 `mysql-data` volume
- `.env.example` 提供 `MYSQL_ROOT_PASSWORD` / `JWT_SECRET` / LLM 参数模板；`.env` 已加入 `.gitignore`
- `application.yml` 支持 `DB_HOST` / `DB_PORT`，便于容器内网访问 mysql
- 校验：PyYAML 解析通过；**本机未安装 Docker，未构建运行**

### 2026-12-09 Docker 实际安装与运行（全在 D 盘）

**安装曲折**：
- 第一次用 winget 默认安装到 `C:\Program Files\Docker`（约 3.9 GB），随后卸载并清理，C 盘恢复。
- 重新下载安装器，使用 `--installation-dir=D:\Docker --wsl-default-data-root=D:\DockerData` 安装；
  主程序 3.22 GB 在 `D:\Docker`，数据盘 `D:\DockerData`。
- 安装器仍把 689 MB CLI 插件放回 `C:\Program Files\Docker`，已移到 `D:\DockerCli`，
  原路径用目录联接（Junction）指回，C 盘只剩联接。
- WSL 3.0.5 通过提权 winget 安装（先 `dism` 启用 WSL / VirtualMachinePlatform 并重启）。
- Docker Hub 直连超时，在 `%USERPROFILE%\.docker\daemon.json` 配置 registry mirror
  （`docker.m.daocloud.io`、`docker.1panel.live`）后拉取成功。
- 当前 C 盘可用约 34.2 GB，D 盘约 156 GB。

**构建运行**：
- `docker compose up -d --build` 成功：mysql / backend / frontend 三个容器 Up，MySQL healthy；
- 后端镜像内 JDK 17.0.21，启动 3.7s；
- 容器版 `e2e-check.ps1` → **10/10 PASS**；`http://localhost:5173` 返回 200；
- `.env` 仅本地生成（`MYSQL_ROOT_PASSWORD`、随机 `JWT_SECRET`），已被 `.gitignore` 忽略，未提交。

**真实 MySQL 验证（用户提供密码 123456）**：
- `start-mysql.ps1` 启动 `D:\MySQL` 实例，root 连接成功（8.0.29）
- `init-db.ps1 -DbPassword 123456`（新增 `-DbPassword` 参数）→ 建库 / 表 / 种子导入成功
- 后端以 `DB_PASSWORD=123456` + `JWT_SECRET` 启动，e2e **10/10 PASS**
- 不提供 `JWT_SECRET` 启动 → 进程退出，日志报「JWT_SECRET 必须提供且至少 32 字节」

**安全改动（工作区已有并保留）**：
- `application.yml` 的 JWT secret 改为 `${JWT_SECRET:}`，不再内置默认值
- `JwtUtil` 错误信息明确指向 `JWT_SECRET`
- `start.ps1` 新增 `-JwtSecret`，未设置时自动生成临时密钥
- `llm-fallback-check.ps1` 启动 jar 前自动生成 `JWT_SECRET`，避免直接启动失败

### 2026-12-09 安全加固、JaCoCo 与 CI 增强

**安全**：
- `WebConfig` 的 CORS 来源改为 `${CORS_ALLOWED_ORIGINS:*}` 可配置；compose 与 `.env.example` 同步
- 新增 `LoginRateLimiter`：同一用户名 5 分钟内最多 5 次失败，成功清零；`AuthController` 接入，超限返回 429
- 新增 MIT `LICENSE`（Li Jiaxiang, 2026）

**测试**：
- 新增 `LoginRateLimiterTest`（4 个）；`ApiControllerTest` 增加限流 429 与 CORS 预检（共 10 个）
- 全量：`Tests run: 36, Failures: 0, Errors: 0, Skipped: 1`（35 通过 + 1 跳过）

**运行时验证（真实后端 + 真实 MySQL）**：
- 同一用户名连续 5 次错误密码 → `401, 401, 401, 401, 401`
- 第 6 次 → `429`（登录尝试过于频繁）
- 同时 `demo` 正常登录仍为 `code=0`，说明限流按用户名隔离

**覆盖率**：
- JaCoCo 0.8.13 接入 `mvn test`，生成 `backend/target/site/jacoco/index.html`
- 行覆盖：493 / 1053（46.8%）；未设阈值，仅生成报告

**CI**：
- 后端命令后追加 `ls backend/target/site/jacoco/index.html`，确保报告生成
- 前端命令增加 `npm run typecheck`
- 推送后会触发新一轮 Gitee Go 构建（结果待确认）

### 2026-12-09 生产化加固（健康检查 / 非 root / 安全头 / 覆盖率门禁）

**改动**：
- 后端引入 `spring-boot-starter-actuator`，只暴露 `/actuator/health`（不显示详情）
- Compose：mysql / backend / frontend 全部 `restart: unless-stopped`；
  backend 用 `curl /actuator/health` 健康检查；frontend 等 backend healthy 后再启动
- 后端 Dockerfile 增加 `curl`，创建非 root 用户 `pathloom`（uid 999）并 `USER pathloom`
- Nginx 增加 `X-Content-Type-Options`、`X-Frame-Options`、`Referrer-Policy`、`Permissions-Policy`
- JaCoCo `check` 绑定到 `test` 阶段，行覆盖低于 40% 直接失败；CI 的 `mvn test` 会执行该门禁

**验证（真实执行）**：
- `docker compose ps`：mysql / backend / frontend 均 `(healthy)`
- `docker exec pathloom-backend-1 id` → `uid=999(pathloom)`
- `/actuator/health` → `{"status":"UP"}`
- 5173 响应头包含四项安全头
- 容器版 e2e → **10/10 PASS**
- `mvnw test` → 36 个（35 通过 + 1 跳过），JaCoCo 输出 `All coverage checks have been met.`

### 2026-12-09 容器全链路去 root

**改动**：
- 前端镜像改为 `nginxinc/nginx-unprivileged:1.27-alpine`，容器内监听 8080；Compose 映射 `5173:8080`
- MySQL 增加 `MYSQL_USER=pathloom` / `MYSQL_PASSWORD`；后端 `DB_USERNAME=pathloom`，不再用 root 连库
- `.env.example` 增加 `MYSQL_PASSWORD`

**验证（真实执行）**：
- `docker compose down -v` 后重建（新 volume，演示数据重新初始化）
- `docker compose ps`：mysql / backend / frontend 全部 `(healthy)`
- `docker exec pathloom-frontend-1 id` → `uid=101(nginx)`
- `docker exec pathloom-backend-1 id` → `uid=999(pathloom)`
- 应用账号查询：`CURRENT_USER()=pathloom@%`，`course=2`
- e2e → **10/10 PASS**；`/actuator/health` 为 UP；四项安全头仍在

### 2026-12-09 覆盖率提升（46.8% → 72%）

**新增测试**：
- `MasteryServiceTest`（4）：掌握度 map/get、缺失行插入、0/100 边界
- `DiagnoseServiceTest`（5）：AI 诊断成功、kpId 越界 fallback、LlmException fallback、课程 404、历史记录
- `DashboardServiceTest`（4）：掌握度/连续打卡/薄弱点聚合、计划任务、首课程回退、无用户

**结果**：
- 全量测试：`Tests run: 49, Failures: 0, Errors: 0, Skipped: 1`（48 通过 + 1 跳过）
- 行覆盖：758 / 1053 = **72%**（此前 493 / 1053 = 46.8%）
- JaCoCo 门禁从 40% 上调到 **60%**，`mvnw test` 输出 `All coverage checks have been met.`

### 2026-12-09 覆盖率再提升（72% → 83.4%）与文档同步

**新增测试（12 个）**：
- `DataInitializerTest`（2）：首次启动创建 demo、播种计划与错题；已有数据时跳过
- `RulePlannerTest`（3）：掌握度/难度排序、周任务分配、空知识点
- `RuleDiagnoserTest`（3）：关键词命中、最低掌握度兜底、空列表
- `JsonExtractorTest`（4）：纯 JSON、代码块包裹、非法输入、trim

**结果**：
- 全量：`Tests run: 61, Failures: 0, Errors: 0, Skipped: 1`（60 通过 + 1 跳过）
- 行覆盖：878 / 1053 = **83.4%**（此前 72%）
- JaCoCo 门禁从 60% 上调到 **75%**，`mvnw test` 通过

**文档同步**：
- README：测试清单补 4 个测试类，数字改为 61、门禁 75%、当前 83%
- `docs/acceptance.md`：29 → 61 个测试
- `docs/report.md` 7.7：补前端测试、容器化部署与 83.4% 覆盖率

### 2026-12-09 清理临时产物

- 删除 `tmp/docker-setup`（577 MB 安装器）、`tmp/mysql-data`（189 MB 隔离库）、
  `tmp` 下日志/截图/临时脚本、`backend/target`（38 MB）、`frontend/dist`
- 保留 `tmp/record-demo.py`（真实 AI 演示录制脚本）
- `docker builder prune` 清理 **1.626 GB** 构建缓存（WSL 虚拟盘未自动收缩，
  主机可见空间增加约 0.8 GB；缓存从 2.27 GB 降到 646 MB）
- 清理本会话 `%TEMP%` 下的 dsh-spill / pathloom 日志
- 未动运行中的镜像、容器、MySQL 数据卷，三个容器仍 healthy

### 2026-12-10 仓库更名为 pathloom

- Gitee 仓库由 `vue-major-project` 改名为 `pathloom`
- 本地 `origin` 更新为 `https://gitee.com/lijiaxiang-git/pathloom.git`
- 核对：新远程 `main` = 本地 `8779bb7`，`0 ahead / 0 behind`
- 仓库内没有旧地址引用；README 顶部补充在线仓库地址
