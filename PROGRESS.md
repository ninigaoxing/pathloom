# 进度记录（PROGRESS）

> 规则：每完成一项任务就更新本文件；只记录真实执行过的命令与结果，不写「应该通过」。
> 最近更新：2026-12-09

## 任务看板

| 优先级 | 任务 | 状态 | 备注 |
| --- | --- | --- | --- |
| P1 | 清理仓库（课程材料 / README 目录名） | 已完成 | 见下方任务记录 |
| P1 | 补 JUnit 测试（≥10） | 未开始 | `backend/src/test` 目前不存在；`pom.xml` 已含 `spring-boot-starter-test` |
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
