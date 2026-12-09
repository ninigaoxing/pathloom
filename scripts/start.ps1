# 一键启动：后端(8081) + 前端(5173)
param(
    [string]$DbUser = "root",
    [string]$DbPassword = "",
    [string]$LlmApiKey = "",
    [string]$LlmBaseUrl = "https://api.deepseek.com",
    [string]$LlmModel = "deepseek-chat",
    [string]$JwtSecret = "",
    [switch]$CheckOnly
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$backend = Join-Path $root "backend"
$frontend = Join-Path $root "frontend"

function Test-PathloomPort([string]$TargetHost, [int]$TargetPort) {
    $client = New-Object System.Net.Sockets.TcpClient
    try {
        $async = $client.BeginConnect($TargetHost, $TargetPort, $null, $null)
        if (-not $async.AsyncWaitHandle.WaitOne(600)) { return $false }
        $client.EndConnect($async)
        return $true
    } catch {
        return $false
    } finally {
        $client.Close()
    }
}

$localSecretsFile = Join-Path $PSScriptRoot "local-secrets.local.ps1"
if (Test-Path $localSecretsFile) {
    . $localSecretsFile
    if (-not $DbUser -and $env:DB_USERNAME) { $DbUser = $env:DB_USERNAME }
    if (-not $DbPassword -and $env:DB_PASSWORD) { $DbPassword = $env:DB_PASSWORD }
    if (-not $LlmApiKey -and $env:LLM_API_KEY) { $LlmApiKey = $env:LLM_API_KEY }
    if ($env:LLM_BASE_URL) { $LlmBaseUrl = $env:LLM_BASE_URL }
    if ($env:LLM_MODEL) { $LlmModel = $env:LLM_MODEL }
    if (-not $JwtSecret -and $env:JWT_SECRET) { $JwtSecret = $env:JWT_SECRET }
}

$checkFailed = $false

if (-not (Test-PathloomPort "127.0.0.1" 3306)) {
    if ($CheckOnly) {
        Write-Host "MySQL 未监听 3306（正式启动时脚本会尝试自动启动）。" -ForegroundColor Yellow
        $checkFailed = $true
    } else {
        Write-Host "MySQL 未运行，尝试自动启动 ..." -ForegroundColor Cyan
        & powershell -NoProfile -ExecutionPolicy Bypass -File (Join-Path $PSScriptRoot "start-mysql.ps1")
        if ($LASTEXITCODE -ne 0 -or -not (Test-PathloomPort "127.0.0.1" 3306)) {
            Write-Host "MySQL 仍未就绪，请先手动启动（见 README 常见问题）。" -ForegroundColor Red
            exit 1
        }
    }
} else {
    Write-Host "MySQL 已就绪（3306）。" -ForegroundColor DarkGray
}

foreach ($port in 8081, 5173) {
    if (Test-PathloomPort "127.0.0.1" $port) {
        Write-Host "端口 $port 已被占用，请先停止现有进程后再启动。" -ForegroundColor Red
        $checkFailed = $true
        if (-not $CheckOnly) { exit 1 }
    }
}

if ($CheckOnly) {
    if ($checkFailed) {
        Write-Host "环境检查未通过。" -ForegroundColor Red
        exit 1
    }
    Write-Host "环境检查通过：MySQL 3306、后端 8081、前端 5173 均可用。" -ForegroundColor Green
    exit 0
}

if (-not $DbPassword) {
    $secure = Read-Host "请输入 MySQL 账号 $DbUser 的密码" -AsSecureString
    $DbPassword = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
        [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure))
}

if (-not $LlmApiKey) {
    $key = Read-Host "请输入大模型 API Key（直接回车则使用规则引擎兜底）"
    if ($key) { $LlmApiKey = $key.Trim() }
}

if (-not $JwtSecret) {
    $JwtSecret = [guid]::NewGuid().ToString("N") + [guid]::NewGuid().ToString("N")
    Write-Host "未设置 JWT_SECRET，已生成临时密钥（重启后登录态失效；生产请通过环境变量提供）。" -ForegroundColor Yellow
}

$envBlock = @(
    "`$env:DB_USERNAME='$DbUser'",
    "`$env:DB_PASSWORD='$DbPassword'",
    "`$env:JWT_SECRET='$JwtSecret'",
    "`$env:LLM_BASE_URL='$LlmBaseUrl'",
    "`$env:LLM_MODEL='$LlmModel'"
)
if ($LlmApiKey) {
    $envBlock += "`$env:LLM_API_KEY='$LlmApiKey'"
} else {
    Write-Host "未提供大模型 Key，将使用规则引擎兜底（功能完整，文案模板化）。" -ForegroundColor Yellow
}

if (-not (Test-Path (Join-Path $frontend "node_modules"))) {
    Write-Host "首次运行：安装前端依赖（可能需要几分钟）..." -ForegroundColor Cyan
    Push-Location $frontend
    npm install
    Pop-Location
}

Write-Host "启动后端（首次运行会下载依赖，可能需要几分钟）..." -ForegroundColor Cyan
$backendCmd = ($envBlock -join "; ") + "; .\mvnw.cmd spring-boot:run"
Start-Process -FilePath "powershell" -ArgumentList "-NoExit", "-Command", $backendCmd -WorkingDirectory $backend

Start-Sleep -Seconds 3

Write-Host "启动前端 ..." -ForegroundColor Cyan
Start-Process -FilePath "powershell" -ArgumentList "-NoExit", "-Command", "npm run dev" -WorkingDirectory $frontend

Write-Host ""
Write-Host "前端: http://localhost:5173" -ForegroundColor Green
Write-Host "后端: http://localhost:8081  (接口文档 /swagger-ui.html)" -ForegroundColor Green
Write-Host "演示账号: demo / 123456" -ForegroundColor Green
