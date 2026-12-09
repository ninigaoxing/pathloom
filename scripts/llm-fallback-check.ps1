# 降级验证：把大模型地址指向不可达端口，确认自动回退到规则引擎并写入审计日志。
# 默认使用仓库根目录、自动打包并定位 MySQL 客户端；只停止本脚本启动的后端进程。
param(
    [string]$Root = "",
    [string]$BaseUrl = "http://localhost:8081",
    [string]$DbUser = "root",
    [string]$DbPassword = "",
    [string]$MySqlPath = "",
    [switch]$SkipBuild,
    [int]$StartupTimeoutSeconds = 90
)

[Console]::OutputEncoding = [Text.Encoding]::UTF8
$ErrorActionPreference = "Stop"

if (-not $Root) { $Root = Split-Path -Parent $PSScriptRoot }
if (-not $DbPassword -and $env:DB_PASSWORD) { $DbPassword = $env:DB_PASSWORD }

$backend = Join-Path $Root "backend"
$jar = Join-Path $backend "target\pathloom-backend-1.0.0.jar"
$base = $BaseUrl.TrimEnd('/')
$port = ([Uri]$base).Port

Write-Host "== 大模型降级验证 ==" -ForegroundColor Cyan
Write-Host "仓库: $Root"
Write-Host "后端: $base"

$existing = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue |
    Select-Object -First 1
if ($existing) {
    $owner = Get-Process -Id $existing.OwningProcess -ErrorAction SilentlyContinue
    Write-Host ("端口 {0} 已被 {1}(PID {2}) 占用，请先停止该进程再运行本脚本。" -f `
            $port, $owner.ProcessName, $existing.OwningProcess) -ForegroundColor Red
    exit 1
}

if (-not $SkipBuild -and -not (Test-Path $jar)) {
    Write-Host "未找到 jar，先执行 mvnw package -DskipTests ..." -ForegroundColor Cyan
    Push-Location $backend
    try {
        & .\mvnw.cmd -B -DskipTests package
        if ($LASTEXITCODE -ne 0) { throw "Maven 打包失败" }
    } finally {
        Pop-Location
    }
}
if (-not (Test-Path $jar)) { throw "找不到 $jar，请先打包" }

$tmp = Join-Path $Root "tmp"
New-Item -ItemType Directory -Force -Path $tmp | Out-Null
$stdout = Join-Path $tmp "fallback-check.out.log"
$stderr = Join-Path $tmp "fallback-check.err.log"

$env:DB_PASSWORD = $DbPassword
$env:JWT_SECRET = ([guid]::NewGuid().ToString("N") + [guid]::NewGuid().ToString("N"))
$env:LLM_API_KEY = "sk-test-invalid"
$env:LLM_BASE_URL = "http://127.0.0.1:9"
$env:LLM_TIMEOUT = "8"
$env:LLM_MAX_RETRIES = "0"

$proc = $null
$exitCode = 0
try {
    Write-Host "启动后端（模型地址指向不可达端口）..." -ForegroundColor Cyan
    $proc = Start-Process -FilePath "java" -ArgumentList "-jar", $jar `
        -WorkingDirectory $backend -PassThru -WindowStyle Hidden `
        -RedirectStandardOutput $stdout -RedirectStandardError $stderr

    $loginBody = @{ username = "demo"; password = "123456" } | ConvertTo-Json
    $login = $null
    for ($i = 1; $i -le $StartupTimeoutSeconds; $i++) {
        if ($proc.HasExited) { break }
        try {
            $resp = Invoke-RestMethod "$base/api/auth/login" -Method Post `
                -ContentType "application/json; charset=utf-8" `
                -Body ([Text.Encoding]::UTF8.GetBytes($loginBody)) -TimeoutSec 3
            if ($resp.code -eq 0) { $login = $resp; break }
        } catch { }
        Start-Sleep -Seconds 1
    }

    if (-not $login) {
        Write-Host "后端未在 $StartupTimeoutSeconds 秒内就绪，最后日志：" -ForegroundColor Red
        Get-Content $stderr -Tail 20 -ErrorAction SilentlyContinue
        $exitCode = 1
    } else {
        $headers = @{ Authorization = "Bearer $($login.data.token)" }
        $deadline = (Get-Date).AddDays(10).ToString("yyyy-MM-dd")
        $payload = @{
            courseId    = 1
            goal        = "降级验证：一周内复习最短路径与最小生成树"
            deadline    = $deadline
            weeklyHours = 5
        } | ConvertTo-Json

        $sw = [Diagnostics.Stopwatch]::StartNew()
        $plan = Invoke-RestMethod "$base/api/plans/generate" -Method Post -Headers $headers `
            -ContentType "application/json; charset=utf-8" `
            -Body ([Text.Encoding]::UTF8.GetBytes($payload))
        $sw.Stop()

        Write-Host ("生成耗时 {0:N1}s / 来源 {1} / 周数 {2}" -f `
                $sw.Elapsed.TotalSeconds, $plan.data.source, $plan.data.totalWeeks) -ForegroundColor Cyan
        if ($plan.data.source -eq "RULE") {
            Write-Host "结论：模型不可达时已自动降级，功能未中断" -ForegroundColor Green
        } else {
            Write-Host "结论：未降级，请检查 LLM 配置" -ForegroundColor Red
            $exitCode = 1
        }

        if (-not $MySqlPath) {
            $cmd = Get-Command mysql -ErrorAction SilentlyContinue
            if ($cmd) { $MySqlPath = $cmd.Source }
        }
        if (-not $MySqlPath) {
            foreach ($candidate in @(
                    "D:\MySQL\mysql-8.0.29-winx64\bin\mysql.exe",
                    "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe")) {
                if (Test-Path $candidate) { $MySqlPath = $candidate; break }
            }
        }

        if ($MySqlPath -and (Test-Path $MySqlPath)) {
            Write-Host "`n最近 3 条 AI 审计日志：" -ForegroundColor Cyan
            if ($DbPassword) { $env:MYSQL_PWD = $DbPassword } else { Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue }
            try {
                & $MySqlPath --no-defaults -h 127.0.0.1 -P 3306 -u $DbUser --default-character-set=utf8mb4 `
                    -e "SELECT id, scene, status, latency_ms, LEFT(response,100) AS resp FROM pathloom.ai_log ORDER BY id DESC LIMIT 3;"
            } catch {
                Write-Host "查询 ai_log 失败（不影响降级结论）：$($_.Exception.Message)" -ForegroundColor Yellow
            } finally {
                Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
            }
        } else {
            Write-Host "未找到 mysql 客户端，跳过 ai_log 查询（可用 -MySqlPath 指定）。" -ForegroundColor Yellow
        }
    }
} finally {
    if ($proc -and -not $proc.HasExited) {
        Stop-Process -Id $proc.Id -Force -ErrorAction SilentlyContinue
        Write-Host "已停止本脚本启动的后端进程（PID $($proc.Id)）。" -ForegroundColor DarkGray
    }
}

exit $exitCode
