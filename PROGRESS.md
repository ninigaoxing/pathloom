# 进度记录（PROGRESS）

> 规则：每完成一项任务就更新本文件；只记录真实执行过的命令与结果，不写「应该通过」。
> 最近更新：2026-12-09

## 任务看板

| 优先级 | 任务 | 状态 | 备注 |
| --- | --- | --- | --- |
| P1 | 清理仓库（课程材料 / README 目录名） | 已完成 | 见下方任务记录 |
| P1 | 补 JUnit 测试（≥10） | 已完成 | 5 个测试类、16 个用例，`mvnw test` 退出码 0 |
| P2 | README「测试 / 验收」章节 | 未开始 | |
| P3 | 演示录屏 / `LLM_MAX_RETRIES` 参数化 | 未开始（可选） | |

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
