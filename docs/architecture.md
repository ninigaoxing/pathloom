# 架构说明

## 1. 系统概览

```text
┌──────────────────────────────┐
│   Vue 3 + Vite + Tailwind    │
│   看板 / 图谱 / 路径 / 诊断   │
└──────────────┬───────────────┘
               │ /api（开发：Vite proxy；容器：Nginx 反代）
┌──────────────▼───────────────┐
│      Spring Boot 3 (8081)    │
│  Controller → Service → Mapper│
│  JWT 过滤器 / 统一异常 / 限流  │
└───────┬──────────────┬───────┘
        │              │
┌───────▼──────┐  ┌────▼─────────────────┐
│  MySQL 8     │  │ LlmClient（OpenAI 兼容）│
│  10 张表      │  │  ↓ 失败/超时/越界        │
└──────────────┘  │ RulePlanner / RuleDiagnoser │
                  └──────────────────────┘
```

## 2. 一次「生成学习路径」的调用链

1. 前端 `POST /api/plans/generate`，携带 Bearer Token。
2. `JwtAuthFilter` 解析 token，写入 `UserContext`。
3. `PlanService` 读取课程、知识点、掌握度，归档旧目标。
4. `LlmClient` 调 OpenAI 兼容接口（默认 DeepSeek），要求返回 JSON。
5. `JsonExtractor` 宽容抽取 JSON，校验 `kpId` 是否属于当前课程。
6. 解析成功 → 计划来源 `AI`；超时/异常/越界 → `RulePlanner`，来源 `RULE`。
7. 写入 `study_plan`、`plan_task`，并写 `ai_log`（success / fallback / error）。
8. 返回 `PlanVo`，前端按周渲染任务。

## 3. LLM 降级语义

| 情况 | 行为 | `ai_log.status` |
| --- | --- | --- |
| 正常返回合法 JSON | 使用模型计划 | `success` |
| 返回非 JSON / `kpId` 越界 | 规则引擎兜底 | `fallback` |
| 超时 / 网络不可达 / 额度不足 | 规则引擎兜底 | `error` |
| 未配置 Key / `LLM_ENABLED=false` | 直接规则引擎 | 不调用 |

`LLM_MAX_RETRIES` 只影响超时/5xx 的瞬时重试，不改变最终降级路径。

## 4. 核心数据模型

| 表 | 作用 |
| --- | --- |
| `user` | 账号与学习档案 |
| `course` / `knowledge_point` / `kp_relation` | 课程、知识点、前置/关联关系 |
| `user_kp_mastery` | 掌握度主数据（图谱着色、雷达、薄弱点、打卡） |
| `learning_goal` / `study_plan` / `plan_task` | 目标、周计划、任务 |
| `wrong_question` | 错题诊断结果 |
| `ai_log` | 大模型调用审计 |

## 5. 部署与交付

- 本地：`scripts/start.ps1` 自动检测/启动 MySQL，再起前后端。
- 容器：`docker compose up -d --build`
  - MySQL 8.0（healthcheck）
  - 后端 `eclipse-temurin:17-jre`，非 root（uid 999），`/actuator/health`
  - 前端 unprivileged Nginx（uid 101），反代 `/api`，带安全响应头
- CI：Gitee Go，JDK 17 跑 `mvn test`（JaCoCo 75% 门禁），Node 20 跑 typecheck / test / build。
