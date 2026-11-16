# 一键启动：后端(8081) + 前端(5173)
param(
    [string]$DbUser = "root",
    [string]$DbPassword = "",
    [string]$LlmApiKey = "",
    [string]$LlmBaseUrl = "https://api.deepseek.com",
    [string]$LlmModel = "deepseek-chat"
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$backend = Join-Path $root "backend"
$frontend = Join-Path $root "frontend"

if (-not $DbPassword) {
    $secure = Read-Host "请输入 MySQL 账号 $DbUser 的密码" -AsSecureString
    $DbPassword = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
        [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure))
}

$envBlock = @(
    "`$env:DB_USERNAME='$DbUser'",
    "`$env:DB_PASSWORD='$DbPassword'",
    "`$env:LLM_BASE_URL='$LlmBaseUrl'",
    "`$env:LLM_MODEL='$LlmModel'"
)
if ($LlmApiKey) {
    $envBlock += "`$env:LLM_API_KEY='$LlmApiKey'"
} else {
    Write-Host "未提供大模型 Key，将使用规则引擎兜底（功能完整，文案模板化）。" -ForegroundColor Yellow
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
