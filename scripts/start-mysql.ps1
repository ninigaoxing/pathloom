# 启动本机 MySQL：已在运行则直接返回；优先 Windows 服务，其次便携版 mysqld。
param(
    [string]$DataDir = "",
    [string]$BaseDir = "",
    [int]$Port = 3306,
    [int]$TimeoutSeconds = 60,
    [switch]$DryRun
)

[Console]::OutputEncoding = [Text.Encoding]::UTF8
$ErrorActionPreference = "Stop"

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

if (Test-PathloomPort "127.0.0.1" $Port) {
    Write-Host "MySQL 已在 127.0.0.1:$Port 运行。"
    exit 0
}

# 1) 优先使用已注册的 Windows 服务
$service = Get-Service -ErrorAction SilentlyContinue |
    Where-Object { $_.Name -match 'mysql' -or $_.DisplayName -match 'MySQL' } |
    Select-Object -First 1
if ($service) {
    if ($DryRun) {
        Write-Host "[DryRun] 将启动服务 $($service.Name)（当前状态：$($service.Status)）"
        exit 0
    }
    if ($service.Status -ne 'Running') {
        Write-Host "启动 MySQL 服务 $($service.Name) ..." -ForegroundColor Cyan
        Start-Service $service.Name
    }
    for ($i = 1; $i -le $TimeoutSeconds; $i++) {
        if (Test-PathloomPort "127.0.0.1" $Port) {
            Write-Host "MySQL 服务已就绪（$Port）。" -ForegroundColor Green
            exit 0
        }
        Start-Sleep -Seconds 1
    }
    throw "服务 $($service.Name) 已启动，但 $Port 端口仍未监听，请检查服务配置。"
}

# 2) 便携版：常见安装目录 + 显式 -BaseDir
$candidates = @()
if ($BaseDir) { $candidates += $BaseDir }
$candidates += @(
    'D:\MySQL\mysql-8.0.29-winx64',
    'D:\mysql\mysql-8.0.29-winx64',
    'C:\Program Files\MySQL\MySQL Server 8.0',
    'C:\Program Files\MySQL\MySQL Server 8.4',
    'C:\Program Files (x86)\MySQL\MySQL Server 8.0'
)
foreach ($dir in Get-ChildItem 'D:\MySQL', 'D:\mysql' -Directory -ErrorAction SilentlyContinue) {
    $candidates += $dir.FullName
}

$base = $null
foreach ($candidate in $candidates) {
    if ($candidate -and (Test-Path (Join-Path $candidate 'bin\mysqld.exe'))) {
        $base = $candidate
        break
    }
}
if (-not $base) {
    throw "未找到 MySQL。请安装 MySQL 8，或用 -BaseDir 指定安装目录。"
}

$mysqld = Join-Path $base 'bin\mysqld.exe'
$mysqlArgs = @()
if ($DataDir) {
    if (-not (Test-Path $DataDir)) { throw "数据目录不存在：$DataDir" }
    $mysqlArgs += @('--no-defaults', "--basedir=$base", "--datadir=$DataDir", "--port=$Port",
        '--bind-address=127.0.0.1', '--character-set-server=utf8mb4',
        '--collation-server=utf8mb4_unicode_ci')
} else {
    $myIni = Join-Path $base 'my.ini'
    if (Test-Path $myIni) { $mysqlArgs += "--defaults-file=$myIni" }
    $mysqlArgs += "--port=$Port"
}
$mysqlArgs += '--console'

$quotedArgs = $mysqlArgs | ForEach-Object { if ($_ -match '\s') { '"' + $_ + '"' } else { $_ } }

if ($DryRun) {
    Write-Host "[DryRun] $mysqld $($quotedArgs -join ' ')"
    exit 0
}

Write-Host "启动 MySQL：$mysqld"
$logOut = Join-Path $env:TEMP 'pathloom-mysqld.out.log'
$logErr = Join-Path $env:TEMP 'pathloom-mysqld.err.log'
$proc = Start-Process -FilePath $mysqld -ArgumentList $quotedArgs -PassThru -WindowStyle Hidden `
    -RedirectStandardOutput $logOut -RedirectStandardError $logErr

for ($i = 1; $i -le $TimeoutSeconds; $i++) {
    if (Test-PathloomPort "127.0.0.1" $Port) {
        Write-Host "MySQL 已启动（PID $($proc.Id)）。" -ForegroundColor Green
        exit 0
    }
    if ($proc.HasExited) { break }
    Start-Sleep -Seconds 1
}

Write-Host "MySQL 启动失败，最后日志：" -ForegroundColor Red
Get-Content $logErr -Tail 15 -ErrorAction SilentlyContinue
exit 1
