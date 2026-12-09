# 一键建库导数据：创建 pathloom 库并导入表结构与演示数据
param(
    [string]$DbUser = "root",
    [string]$DbHost = "localhost",
    [int]$DbPort = 3306,
    [string]$DbPassword = ""
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$schema = Join-Path $root "db\schema.sql"
$seed = Join-Path $root "db\seed.sql"

$mysqlCandidates = @(
    "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe",
    "C:\Program Files\MySQL\MySQL Server 8.4\bin\mysql.exe",
    "D:\MySQL\mysql-8.0.29-winx64\bin\mysql.exe",
    "D:\mysql\mysql-8.0.29-winx64\bin\mysql.exe"
)
foreach ($dir in Get-ChildItem 'D:\MySQL', 'D:\mysql' -Directory -ErrorAction SilentlyContinue) {
    $mysqlCandidates += Join-Path $dir.FullName 'bin\mysql.exe'
}
$mysql = $mysqlCandidates | Where-Object { Test-Path $_ } | Select-Object -First 1
if (-not $mysql) {
    $cmd = Get-Command mysql.exe -ErrorAction SilentlyContinue
    if ($cmd) { $mysql = $cmd.Source }
}
if (-not $mysql) {
    Write-Host "未找到 mysql.exe，请安装 MySQL 8 客户端或将其加入 PATH。" -ForegroundColor Red
    exit 1
}

if (-not (Test-Path $schema)) { Write-Host "缺少 db\schema.sql" -ForegroundColor Red; exit 1 }

$plain = $DbPassword
if (-not $plain) {
    $secure = Read-Host "请输入 MySQL 账号 $DbUser 的密码" -AsSecureString
    $plain = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
        [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure))
}

$env:MYSQL_PWD = $plain
try {
    Write-Host "1/3 创建数据库 pathloom ..." -ForegroundColor Cyan
    cmd /c "`"$mysql`" -h $DbHost -P $DbPort -u $DbUser --default-character-set=utf8mb4 -e `"CREATE DATABASE IF NOT EXISTS pathloom DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;`""
    if ($LASTEXITCODE -ne 0) { throw "建库失败，请检查账号密码或服务状态" }

    Write-Host "2/3 导入表结构 schema.sql ..." -ForegroundColor Cyan
    cmd /c "`"$mysql`" -h $DbHost -P $DbPort -u $DbUser --default-character-set=utf8mb4 pathloom < `"$schema`""
    if ($LASTEXITCODE -ne 0) { throw "导入表结构失败" }

    Write-Host "3/3 导入演示数据 seed.sql ..." -ForegroundColor Cyan
    cmd /c "`"$mysql`" -h $DbHost -P $DbPort -u $DbUser --default-character-set=utf8mb4 pathloom < `"$seed`""
    if ($LASTEXITCODE -ne 0) { throw "导入演示数据失败" }

    Write-Host "完成：数据库 pathloom 已就绪（演示账号由后端首次启动自动创建）。" -ForegroundColor Green
    Write-Host "启动后端时请设置环境变量 DB_PASSWORD，或直接运行 scripts\start.ps1" -ForegroundColor Yellow
}
finally {
    Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
}
