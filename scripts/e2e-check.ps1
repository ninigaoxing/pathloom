# 全链路自测：登录 → 课程 → 图谱 → 看板 → 路径生成 → 打卡 → 错题诊断 → 看板复核
param(
    [string]$BaseUrl = "http://localhost:8081",
    [string]$Username = "demo",
    [string]$Password = "123456"
)

[Console]::OutputEncoding = [Text.Encoding]::UTF8
$ErrorActionPreference = "Stop"
$script:passed = 0
$script:failed = 0

function Check([string]$name, [bool]$ok, [string]$detail) {
    if ($ok) {
        $script:passed++
        Write-Host ("  [PASS] {0}  {1}" -f $name, $detail) -ForegroundColor Green
    } else {
        $script:failed++
        Write-Host ("  [FAIL] {0}  {1}" -f $name, $detail) -ForegroundColor Red
    }
}

function Post-Json([string]$path, $payload) {
    $json = $payload | ConvertTo-Json -Depth 6
    return Invoke-RestMethod -Uri "$BaseUrl$path" -Method Post -Headers $script:headers `
        -ContentType "application/json; charset=utf-8" `
        -Body ([Text.Encoding]::UTF8.GetBytes($json))
}

Write-Host "== 知径 Pathloom 全链路自测 ==" -ForegroundColor Cyan
Write-Host "目标服务: $BaseUrl"

# 1. 登录
$login = Post-Json "/api/auth/login" @{ username = $Username; password = $Password }
$script:headers = @{ Authorization = "Bearer $($login.data.token)" }
Check "登录" ($login.code -eq 0 -and $login.data.token) "用户 $($login.data.user.nickname) / 掌握度基线已就绪"

# 2. 课程
$courses = Invoke-RestMethod -Uri "$BaseUrl/api/courses" -Headers $script:headers
$names = ($courses.data | ForEach-Object { $_.name }) -join "、"
Check "课程列表" ($courses.data.Count -ge 2) "$($courses.data.Count) 门：$names"

# 3. 图谱
$graph = Invoke-RestMethod -Uri "$BaseUrl/api/graph?courseId=1" -Headers $script:headers
$nodeCount = $graph.data.nodes.Count
$edgeCount = $graph.data.edges.Count
Check "知识图谱" ($nodeCount -gt 30 -and $edgeCount -gt 30) "节点 $nodeCount / 关系 $edgeCount / 均掌握度 $($graph.data.stats.avgMastery)%"

# 4. 看板（首次）
$before = Invoke-RestMethod -Uri "$BaseUrl/api/dashboard?courseId=1" -Headers $script:headers
Check "看板聚合" ($null -ne $before.data.metrics -and $before.data.metrics.Count -eq 4) `
    "掌握度 $($before.data.avgMastery)% / 近7天 $($before.data.weekMinutes) 分钟 / 连续 $($before.data.streakDays) 天 / 薄弱 $($before.data.weakCount) 个"

# 5. 当前路径
$active = Invoke-RestMethod -Uri "$BaseUrl/api/plans/active" -Headers $script:headers
if ($active.data) {
    Check "读取现有路径" ($active.data.weeks.Count -gt 0) "共 $($active.data.totalWeeks) 周，进度 $($active.data.progress)%，来源 $($active.data.source)"
} else {
    Write-Host "  [INFO] 当前无路径，进入生成流程" -ForegroundColor Yellow
}

# 6. 生成路径
$deadline = (Get-Date).AddDays(14).ToString("yyyy-MM-dd")
$plan = Post-Json "/api/plans/generate" @{
    courseId   = 1
    goal       = "两周内补齐图算法与动态规划，能独立完成中等难度综合题"
    deadline   = $deadline
    weeklyHours = 6
}
Check "生成学习路径" ($plan.code -eq 0 -and $plan.data.weeks.Count -ge 1) `
    "$($plan.data.totalWeeks) 周 / 来源 $($plan.data.source) / 摘要 $($plan.data.summary)"
$plan.data.weeks | ForEach-Object {
    Write-Host ("     第{0}周 {1} 任务{2}个 共{3}分钟" -f $_.weekIndex, $_.theme, $_.totalCount, $_.minutes) -ForegroundColor DarkGray
}

# 7. 打卡（并回滚，保持演示数据干净）
$firstTask = $plan.data.weeks[0].tasks | Where-Object { $_.status -ne "done" } | Select-Object -First 1
if ($firstTask) {
    $afterToggle = Post-Json "/api/plans/tasks/$($firstTask.id)/toggle" @{}
    $doneCount = @($afterToggle.data.weeks[0].tasks | Where-Object { $_.status -eq "done" }).Count
    Check "任务打卡" ($doneCount -gt $plan.data.weeks[0].doneCount) "「$($firstTask.title)」已完成，本周完成 $doneCount/$($plan.data.weeks[0].totalCount)，进度 $($afterToggle.data.progress)%"
    $null = Post-Json "/api/plans/tasks/$($firstTask.id)/toggle" @{}
    Write-Host "     已回滚打卡，保持演示数据整洁" -ForegroundColor DarkGray
} else {
    Check "任务打卡" $false "没有可打卡任务"
}

# 8. 错题诊断
$diag = Post-Json "/api/diagnose" @{
    courseId      = 1
    stem          = "0-1 背包问题中，将二维状态压缩为一维时，内层循环为什么要倒序遍历容量？"
    myAnswer      = "正序遍历更方便，结果应该一样。"
    correctAnswer = "倒序保证每件物品只被使用一次，使用的是上一轮的状态。"
}
$delta = $diag.data.delta
Check "错题诊断" ($diag.code -eq 0 -and $diag.data.kpName) `
    "归因「$($diag.data.kpName)」/ 掌握度 $($diag.data.masteryBefore) → $($diag.data.masteryAfter)（$delta）/ 来源 $(if($diag.data.usedAi){'AI'}else{'规则引擎'})"

# 9. 看板复核
$after = Invoke-RestMethod -Uri "$BaseUrl/api/dashboard?courseId=1" -Headers $script:headers
Check "诊断后看板同步" ($after.data.weakCount -ge 1) `
    "薄弱点 $($before.data.weakCount) → $($after.data.weakCount) 个"

# 10. 诊断历史
$history = Invoke-RestMethod -Uri "$BaseUrl/api/diagnose/history?courseId=1" -Headers $script:headers
Check "诊断历史" ($history.data.Count -ge 1) "共 $($history.data.Count) 条记录"

Write-Host ""
Write-Host ("结果：通过 {0} 项，失败 {1} 项" -f $script:passed, $script:failed) -ForegroundColor Cyan
if ($script:failed -gt 0) { exit 1 }
