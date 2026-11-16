# 降级验证：把大模型地址指向不可达端口，确认自动回退到规则引擎并写入审计日志
param(
    [string]$Root = "C:\Users\ASUS\Desktop\campus-learning-ai",
    [string]$DbPassword = "123456"
)

[Console]::OutputEncoding = [Text.Encoding]::UTF8
$ErrorActionPreference = "Stop"

Get-Process java -ErrorAction SilentlyContinue | Stop-Process -Force
Start-Sleep -Seconds 2

$env:DB_PASSWORD = $DbPassword
$env:LLM_API_KEY = "sk-test-invalid"
$env:LLM_BASE_URL = "http://127.0.0.1:9"
$env:LLM_TIMEOUT = "8"

Start-Process java -ArgumentList "-jar", "target\pathloom-backend-1.0.0.jar" `
    -WorkingDirectory "$Root\backend" `
    -RedirectStandardOutput "$Root\logs\backend-llm.log" `
    -RedirectStandardError "$Root\logs\backend-llm.err.log" `
    -WindowStyle Hidden | Out-Null
Start-Sleep -Seconds 16

$login = Invoke-RestMethod "http://localhost:8081/api/auth/login" -Method Post `
    -ContentType "application/json; charset=utf-8" `
    -Body ([Text.Encoding]::UTF8.GetBytes((@{ username = "demo"; password = "123456" } | ConvertTo-Json)))
$headers = @{ Authorization = "Bearer $($login.data.token)" }

$payload = @{
    courseId    = 1
    goal        = "降级验证：一周内复习最短路径与最小生成树"
    deadline    = (Get-Date).AddDays(10).ToString("yyyy-MM-dd")
    weeklyHours = 5
} | ConvertTo-Json

$sw = [Diagnostics.Stopwatch]::StartNew()
$plan = Invoke-RestMethod "http://localhost:8081/api/plans/generate" -Method Post -Headers $headers `
    -ContentType "application/json; charset=utf-8" `
    -Body ([Text.Encoding]::UTF8.GetBytes($payload))
$sw.Stop()

Write-Host ("生成耗时 {0:N1}s / 来源 {1} / 周数 {2}" -f $sw.Elapsed.TotalSeconds, $plan.data.source, $plan.data.totalWeeks) -ForegroundColor Cyan
$verdict = if ($plan.data.source -eq 'RULE') { '模型不可达时已自动降级，功能未中断' } else { '未降级，请检查配置' }
Write-Host "结论：$verdict"

Write-Host "`n最近 3 条 AI 审计日志：" -ForegroundColor Cyan
$env:MYSQL_PWD = $DbPassword
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root --default-character-set=utf8mb4 `
    -e "select id, scene, status, latency_ms from pathloom.ai_log order by id desc limit 3"
Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
