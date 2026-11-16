# 知径 Pathloom · 接口文档

- 基础地址：`http://localhost:8081`（本机 8080 被系统服务占用，默认端口改为 8081，可用 `SERVER_PORT` 覆盖）
- 在线调试：`/swagger-ui.html`（springdoc-openapi 自动生成）
- 鉴权：除 `/api/auth/register`、`/api/auth/login` 外，均需请求头 `Authorization: Bearer <token>`
- 统一响应：`{ "code": 0, "message": "ok", "data": ... }`；`code != 0` 表示业务失败
- 错误码：`400` 参数/业务错误、`401` 未登录或登录过期、`404` 资源不存在、`409` 冲突、`422` 校验失败、`500` 服务异常

---

## 一、账号与学习档案

| 方法 | 路径 | 入参 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/auth/register` | `{username(3-20), password(6-32), nickname}` | 注册并返回 token，同时初始化 66 个知识点的掌握度基线 |
| POST | `/api/auth/login` | `{username, password}` | 登录，返回 `{token, user}` |
| GET | `/api/auth/me` | - | 当前用户档案 |
| PUT | `/api/auth/profile` | `{nickname, major, targetCourse, weeklyHours, preference, onboarded}` | 更新档案，字段均可选 |

`user` 结构：

```json
{ "id": 1, "username": "demo", "nickname": "林知远", "major": "软件工程",
  "targetCourse": "数据结构与算法", "weeklyHours": 6, "preference": "图示优先", "onboarded": true }
```

---

## 二、课程与图谱

| 方法 | 路径 | 入参 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/courses` | - | 课程列表（当前 2 门：数据结构与算法、计算机网络） |
| GET | `/api/courses/{courseId}/knowledge-points` | - | 知识点原始列表 |
| GET | `/api/graph?courseId=1` | query | 图谱聚合：节点含掌握度 + 边 + 统计 |

图谱响应：

```json
{
  "course": { "id": 1, "code": "DS", "name": "数据结构与算法", "accent": "#3A5BD9" },
  "nodes": [{ "id": 1, "code": "DS01", "name": "数组与线性表", "chapter": "线性结构",
              "summary": "连续内存上的随机访问结构…", "difficulty": 1, "estMinutes": 40, "mastery": 62 }],
  "edges": [{ "source": 1, "target": 2, "type": "prerequisite" }],
  "stats": { "total": 36, "avgMastery": 58, "weakCount": 11, "strongCount": 4 }
}
```

`type`：`prerequisite`（前置，实线）/ `related`（关联，虚线）。

---

## 三、学习路径

| 方法 | 路径 | 入参 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/plans/generate` | `{courseId, goal(≤200), deadline?, weeklyHours(1-40)}` | 生成路径；旧目标自动归档 |
| GET | `/api/plans/active` | - | 当前生效路径，未生成时 `data` 为空 |
| POST | `/api/plans/tasks/{taskId}/toggle` | - | 打卡/取消，同时回写掌握度（+4 / −4） |
| PUT | `/api/plans/tasks/{taskId}` | `{title?, estMinutes(15-240)}` | 调整任务强度 |
| POST | `/api/plans/tasks/{taskId}/move?direction=up` | query | 调整同周任务顺序 |

路径响应（节选）：

```json
{
  "id": 3, "courseName": "数据结构与算法",
  "goal": "期末前拿下图算法与动态规划", "deadline": "2026-12-07", "weeklyHours": 6,
  "source": "AI", "usedAi": true, "summary": "……", "totalWeeks": 3, "progress": 33,
  "weeks": [{
    "weekIndex": 1, "theme": "本周重点：线性结构", "minutes": 150, "doneCount": 1, "totalCount": 3,
    "tasks": [{ "id": 11, "weekIndex": 1, "kpId": 2, "kpName": "链表",
                "title": "攻克「链表」", "detail": "……", "estMinutes": 60, "status": "todo" }]
  }]
}
```

**生成策略**：优先调用大模型并要求返回固定 JSON；超时（25s）、解析失败或 `kpId` 越界时，
自动降级为规则引擎（按掌握度升序 + 难度升序切片），响应中的 `source` 字段区分 `AI` / `RULE`。

---

## 四、错题诊断

| 方法 | 路径 | 入参 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/diagnose` | `{courseId, stem(≤1000), myAnswer?, correctAnswer?}` | 归因并写回掌握度（−7） |
| GET | `/api/diagnose/history?courseId=1` | query 可选 | 最近 10 条诊断记录 |

响应：

```json
{
  "id": 9, "kpId": 28, "kpName": "动态规划入门", "chapter": "算法思想",
  "cause": "……", "suggestion": "……", "practice": "……",
  "masteryBefore": 71, "masteryAfter": 64, "delta": -7,
  "usedAi": true, "createdAt": "2026-11-16 10:24:31"
}
```

---

## 五、学习看板

| 方法 | 路径 | 入参 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/dashboard?courseId=1` | query 可选 | 一次返回指标卡、雷达、周节奏、薄弱点、今日任务 |

```json
{
  "greeting": "下午好，林知远", "courseId": 1, "courseName": "数据结构与算法",
  "avgMastery": 58, "weekMinutes": 210, "streakDays": 4, "weakCount": 11, "planProgress": 33,
  "metrics": [{ "key": "mastery", "label": "平均掌握度", "value": "58", "unit": "%", "hint": "仍有提升空间" }],
  "radar": [{ "name": "线性结构", "mastery": 64 }],
  "week": [{ "date": "11/16", "label": "周一", "minutes": 60, "today": true }],
  "weakPoints": [{ "kpId": 9, "name": "平衡树与AVL", "chapter": "树结构", "mastery": 41, "difficulty": 4 }],
  "todayTasks": [{ "id": 12, "title": "攻克「队列」", "estMinutes": 45, "kpId": 4, "done": false }],
  "hasPlan": true
}
```

---

## 六、AI 调用审计

每次大模型调用写入 `ai_log`（场景、请求摘要、响应摘要、状态、耗时），
状态取值：`success`（正常返回并被采纳）、`fallback`（返回但不可用，已降级）、`error`（调用失败）。
报告中可据此统计**降级率与平均耗时**，作为可靠性证据。
