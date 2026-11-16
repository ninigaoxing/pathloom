# 知径 Pathloom · AI 学习路径与知识图谱

面向大学生的 Web 端学习伴侣：把一门课拆成一张可探索的知识图谱，用掌握度标记真实位置，
再让 AI 把目标铺成一周一周能执行的学习路径，并用错题诊断持续修正缺口。

作品定位对标 **蓝桥杯视觉艺术设计赛 · 交互设计（UI）非命题**，交付物包含可运行程序、课程报告（设计说明）与 A3 展板。

---

## 一、交付物清单

| 交付物 | 位置 | 说明 |
| --- | --- | --- |
| 可运行程序（前端） | `frontend/` | Vue 3 + Vite + TypeScript + Tailwind + ECharts |
| 可运行程序（后端） | `backend/` | Spring Boot 3 + MyBatis-Plus + MySQL + JWT |
| 数据库脚本 | `db/schema.sql`、`db/seed.sql` | 10 张表 + 2 门课 66 个知识点 + 关系与演示数据 |
| 课程报告 | `docs/report.md` | 设计说明为主线：需求、架构、交互、视觉、实现、测试 |
| 设计规范 | `docs/design-spec.md` | 色彩 / 字阶 / 组件 / 状态 / 无障碍 |
| 接口文档 | `docs/api.md` + `/swagger-ui.html` | 在线调试 |
| A3 展板 | `docs/poster/index.html`、`docs/poster/Pathloom-A3.pdf` | 297×420mm 打印版式，已导出可打印 PDF |
| 视觉素材 | `docs/assets/` | 展板主视觉与报告封面（统一风格） |

---

## 二、环境要求

- JDK 17（本机已验证 17.0.20.1）
- Node.js 18+（本机已验证 24.19.0，npm 11.17）
- MySQL 8.0（本机已验证 8.0.46，服务名 `MySQL80`）
- **无需安装 Maven**：后端自带 Maven Wrapper（`backend/mvnw.cmd`），首次运行会自行下载 Maven 与依赖

---

## 三、快速启动（3 步）

### 1. 建库（可选）

后端已开启 `createDatabaseIfNotExist=true` 且启动时自动执行 `schema.sql` / `data.sql`，
**跳过这一步也能跑**。若希望用命令行先建库：

```powershell
powershell -ExecutionPolicy Bypass -File scripts\init-db.ps1
```

### 2. 启动前后端

```powershell
powershell -ExecutionPolicy Bypass -File scripts\start.ps1
```

脚本会依次询问 MySQL 密码、可选大模型 Key，然后打开两个窗口分别启动后端与前端。

手动启动：

```powershell
# 终端 1：后端（在 backend 目录）
$env:DB_PASSWORD="你的MySQL密码"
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

---

## 四、接入大模型（可选）

所有参数外置，密钥只存在后端，不进入前端打包产物：

| 环境变量 | 默认值 | 说明 |
| --- | --- | --- |
| `LLM_API_KEY` | 空 | 为空则自动使用规则引擎兜底 |
| `LLM_BASE_URL` | `https://api.deepseek.com` | 任何 OpenAI 兼容服务 |
| `LLM_MODEL` | `deepseek-chat` | 模型名 |
| `LLM_TIMEOUT` | `25` | 单次调用超时（秒） |
| `LLM_ENABLED` | `true` | 临时关闭走规则引擎 |

```powershell
$env:LLM_API_KEY="sk-xxxx"
$env:LLM_BASE_URL="https://api.deepseek.com"
$env:LLM_MODEL="deepseek-chat"
.\mvnw.cmd spring-boot:run
```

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

## 五之二、自测脚本

后端启动后可直接跑全链路自测（登录 → 课程 → 图谱 → 看板 → 生成路径 → 打卡 → 诊断 → 复核）：

```powershell
powershell -ExecutionPolicy Bypass -File scripts\e2e-check.ps1
```

预期输出 10 项 `[PASS]`。另有一个降级专项验证（把模型地址指向关闭端口，确认回退到规则引擎并写审计日志）：

```powershell
powershell -ExecutionPolicy Bypass -File scripts\llm-fallback-check.ps1
```

---

## 六、目录结构

```
campus-learning-ai/
├── backend/            Spring Boot 服务（mvnw 自带）
├── frontend/           Vue 3 前端
├── db/                 建表与种子数据
├── docs/               课程报告、设计规范、接口文档、A3 展板
└── scripts/            建库与一键启动脚本
```

---

## 七、常见问题

**Q：后端启动报 `Access denied for user 'root'`**
A：数据库密码只从环境变量读取（仓库里不存任何密码）。设置 `$env:DB_PASSWORD="你的密码"` 后再启动，
或直接用 `scripts\start.ps1`，它会交互式询问密码。

**Q：8080 / 5173 端口被占用**
A：本机 8080 已被系统服务 `ApplicationWebServer.exe` 占用，因此后端默认端口改为 **8081**；
如需再改，设置环境变量 `SERVER_PORT` 或修改 `application.yml`；前端可用 `npm run dev -- --port 5174`。

**Q：首次启动很慢**
A：Maven Wrapper 需要下载 Maven 与依赖（约 1-3 分钟），之后有本地缓存会快很多。

**Q：AI 功能看起来「不智能」**
A：说明没有配置 `LLM_API_KEY`，当前走规则引擎。配置后重启即可，无需改代码。

**Q：中文在数据库里乱码**
A：脚本已统一 `utf8mb4`；如手工导入，请加 `--default-character-set=utf8mb4`。
