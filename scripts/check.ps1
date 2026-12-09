# 一键检查：后端测试 + 前端类型检查/生产构建；加 -E2E 时再跑全链路自测（需后端已启动）。
param(
    [switch]$E2E,
    [switch]$SkipFrontend
)

[Console]::OutputEncoding = [Text.Encoding]::UTF8
$ErrorActionPreference = "Continue"

$root = Split-Path -Parent $PSScriptRoot
$backend = Join-Path $root "backend"
$frontend = Join-Path $root "frontend"
$tmp = Join-Path $root "tmp"
New-Item -ItemType Directory -Force -Path $tmp | Out-Null

$script:passed = 0
$script:failed = 0

function Invoke-Checked([string]$Name, [scriptblock]$Action, [string]$LogFile) {
    Write-Host "`n== $Name ==" -ForegroundColor Cyan
    $sw = [Diagnostics.Stopwatch]::StartNew()
    & $Action
    $code = $LASTEXITCODE
    $sw.Stop()
    if ($code -eq 0) {
        $script:passed++
        Write-Host ("[PASS] {0}（{1:N1}s）" -f $Name, $sw.Elapsed.TotalSeconds) -ForegroundColor Green
    } else {
        $script:failed++
        Write-Host ("[FAIL] {0}（exit={1}）" -f $Name, $code) -ForegroundColor Red
        if ($LogFile -and (Test-Path $LogFile)) {
            Write-Host "---- 日志末尾 ----" -ForegroundColor Yellow
            Get-Content $LogFile -Tail 20 -ErrorAction SilentlyContinue
        }
    }
    return ($code -eq 0)
}

# 1) 后端单元 + 控制器测试
$backendLog = Join-Path $tmp "check-backend.log"
Invoke-Checked "后端单元/控制器测试" {
    Push-Location $backend
    try {
        cmd /c ".\mvnw.cmd -B test > `"$backendLog`" 2>&1"
    } finally { Pop-Location }
} $backendLog | Out-Null
$summary = Select-String -Path $backendLog -Pattern 'Tests run: \d+, Failures: 0, Errors: 0' -ErrorAction SilentlyContinue |
    Select-Object -Last 1
if ($summary) { Write-Host ("  " + $summary.Line.Trim()) -ForegroundColor DarkGray }

# 2) 前端
if (-not $SkipFrontend) {
    $vitestLog = Join-Path $tmp "check-vitest.log"
    Invoke-Checked "前端组件测试" {
        Push-Location $frontend
        try {
            cmd /c "npm test > `"$vitestLog`" 2>&1"
        } finally { Pop-Location }
    } $vitestLog | Out-Null
    $testSummary = Select-String -Path $vitestLog -Pattern 'Tests\s+\d+ passed' -ErrorAction SilentlyContinue |
        Select-Object -Last 1
    if ($testSummary) { Write-Host ("  " + $testSummary.Line.Trim()) -ForegroundColor DarkGray }

    $typeLog = Join-Path $tmp "check-typecheck.log"
    Invoke-Checked "前端类型检查" {
        Push-Location $frontend
        try {
            cmd /c "npm run typecheck > `"$typeLog`" 2>&1"
        } finally { Pop-Location }
    } $typeLog | Out-Null

    $buildLog = Join-Path $tmp "check-build.log"
    Invoke-Checked "前端生产构建" {
        Push-Location $frontend
        try {
            cmd /c "npm run build > `"$buildLog`" 2>&1"
        } finally { Pop-Location }
    } $buildLog | Out-Null
}

# 3) 可选：全链路 e2e（需要后端 + MySQL 已启动）
if ($E2E) {
    Invoke-Checked "全链路 e2e" {
        & powershell -ExecutionPolicy Bypass -File (Join-Path $PSScriptRoot "e2e-check.ps1")
    } $null | Out-Null
}

Write-Host ""
Write-Host ("检查结果：通过 {0} 项，失败 {1} 项" -f $script:passed, $script:failed) -ForegroundColor Cyan
if ($script:failed -gt 0) { exit 1 }
exit 0
