# 知径 Pathloom · 验收清单

> 用途：现场演示前的 5 分钟自检。全部勾选即可交付。
> 当前状态（2026-12-09）：JDK 23.0.2 + MySQL 8.0.29 上实测通过 61 个单元/控制器测试与 10 项 e2e；
> 服务默认不常驻，按下面步骤启动即可。

---

## 一、环境核对

| 项目 | 要求 | 本机实测 |
| --- | --- | --- |
| JDK | 17+ | 23.0.2 ✔（17 为最低要求，pom 已兼容 23） |
| Node / npm | 18+ / 9+ | 22.12.0 / 10.9.0 ✔ |
| MySQL | 8.0+ | 8.0.29（`D:\MySQL`，start.ps1 自动启动）✔ |
| Maven | 无需安装 | backend 自带 mvnw，已验证 3.9.9 ✔ |
| 端口 | 8081 后端、5173 前端 | 均可用（8080 被系统服务占用，故后端改用 8081） |

---

## 二、启动步骤（3 步）

```powershell
# 1. 一键启动（自动检查/启动 MySQL，询问密码；可选输入大模型 Key）
powershell -ExecutionPolicy Bypass -File scripts\start.ps1

# 只想检查环境、不启动服务
powershell -ExecutionPolicy Bypass -File scripts\start.ps1 -CheckOnly

# 2. 打开前端
start http://localhost:5173

# 3. 登录
#    账号 demo  密码 123456
```

冒烟测试（可选，验证全链路）：

```powershell
powershell -ExecutionPolicy Bypass -File scripts\e2e-check.ps1      # 期望 10 项 PASS
powershell -ExecutionPolicy Bypass -File scripts\llm-fallback-check.ps1  # 期望"已自动降级"
```

> 2026-12-09 实测：`e2e-check.ps1` 10/10 PASS；`llm-fallback-check.ps1` 自动降级并写入 `ai_log`。

---

## 三、功能验收清单

| # | 检查项 | 操作 | 预期 | 结果 |
| --- | --- | --- | --- | --- |
| 1 | 登录 | 输入 demo / 123456 | 进入看板，右下角显示「林知远」 | ☐ |
| 2 | 错误密码 | 随意输错 | 表单内红色提示，不弹窗、不白屏 | ☐ |
| 3 | 看板指标 | 观察顶部四卡 | 掌握度 56% / 近 7 天 280 分 / 连续 5 天 / 薄弱 11 个 | ☐ |
| 4 | 雷达与周节奏 | 看中部两卡 | 雷达按章节分布，柱状有今日高亮与轴标签 | ☐ |
| 5 | 薄弱点跳转 | 点「在图谱中查看」 | 跳到图谱页 | ☐ |
| 6 | 今日任务打卡 | 勾选第一条任务 | 掌握度 +4，路径进度上升，顶部绿色提示 | ☐ |
| 7 | 图谱交互 | 拖拽、缩放、点击节点 | 节点随掌握度着色，右侧显示前置/后继 | ☐ |
| 8 | 图谱生成路径 | 选中节点 → 围绕它生成路径 | 跳转路径页并出现新计划 | ☐ |
| 9 | 生成路径分步反馈 | 修改目标与截止日期 → 生成 | 依次显示「解析目标 → 匹配知识点 → 排布周次」 | ☐ |
| 10 | 调整任务 | hover 任务 → 改时长 / 上移下移 | 立即生效并持久化（刷新后保持） | ☐ |
| 11 | 取消打卡 | 再点一次已完成任务 | 掌握度 −4，进度回落 | ☐ |
| 12 | 错题诊断 | 填示例题目 → 开始诊断 | 归因知识点、错因、建议、练习、掌握度前后对比条 | ☐ |
| 13 | 诊断历史 | 查看左下列表 | 显示最近记录，点击可回看 | ☐ |
| 14 | 设计规范页 | 打开左侧「设计规范」 | 色彩、字阶、间距、组件、无障碍五块齐全 | ☐ |
| 15 | 错误态 | 停掉后端后刷新看板 | 显示错误原因与「重新加载」按钮，不白屏 | ☐ |
| 16 | 响应式 | 窗口缩到 1024px 以下 | 侧栏变抽屉，主流程仍可用 | ☐ |
| 17 | 键盘可达 | 仅用 Tab 与回车 | 可完成登录与任务打卡，焦点环清晰 | ☐ |
| 18 | AI 降级 | 不配 Key 或断开模型 | 结果显示「规则引擎」来源，功能不缺失 | ☐ |

---

## 四、数据核对（可选）

```sql
-- 掌握度是否随打卡/诊断变化
SELECT kp_id, mastery FROM pathloom.user_kp_mastery WHERE user_id = 1 ORDER BY updated_at DESC LIMIT 5;

-- AI 调用审计（成功 / 降级 / 失败）
SELECT scene, status, latency_ms, created_at FROM pathloom.ai_log ORDER BY id DESC LIMIT 10;

-- 数据规模
SELECT (SELECT COUNT(*) FROM course) AS 课程数,
       (SELECT COUNT(*) FROM knowledge_point) AS 知识点,
       (SELECT COUNT(*) FROM kp_relation) AS 关系;
```

---

## 五、交付物

| 类型 | 路径 |
| --- | --- |
| 可运行程序 | `frontend/`（Vue 3）、`backend/`（Spring Boot 3） |
| 数据库 | `db/schema.sql`、`db/seed.sql` |
| 一键脚本 | `scripts/init-db.ps1`、`start-mysql.ps1`、`start.ps1`、`e2e-check.ps1`、`llm-fallback-check.ps1` |
| 课程报告 | `docs/report.md` |
| 设计规范 | `docs/design-spec.md` |
| 接口文档 | `docs/api.md` |
| A3 展板 | `docs/poster/index.html` + `docs/poster/Pathloom-A3.pdf` |
| 视觉素材 | `docs/assets/poster-hero.png`、`report-cover.png` |

---

## 六、已知限制

1. 知识点为人工整理的 2 门课 66 个，扩展新课程需录入数据（后续可做批量导入）。
2. 掌握度模型为线性加减（打卡 ±4、诊断 −7），未接遗忘曲线。
3. 移动端仅基础适配，图谱在窄屏建议横屏或改用列表视图。
4. 未配置大模型 Key 时全部走规则引擎，文案模板化（功能完整，表达不够个性化）。

---

## 七、需要你补充的三项

| 项目 | 说明 | 位置 |
| --- | --- | --- |
| 署名信息 | 姓名 / 学号 / 专业 / 班级 / 指导教师 | `docs/report.md` 开头表格与第十一节；`docs/poster/index.html` 头部（已补全） |
| 大模型 Key | 决定演示时是「AI 生成」还是「规则引擎」 | 启动时 `start.ps1` 询问，或设 `LLM_API_KEY` |
| 是否参赛 | 若报名蓝桥杯交互设计（UI）非命题，需按官网要求提交作品集与原创性声明 | 官网 design.lanqiao.cn |
