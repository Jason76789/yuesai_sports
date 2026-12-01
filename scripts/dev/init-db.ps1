# 跃赛 · 初始化数据库脚本
# 用法：在仓库根目录执行  powershell -ExecutionPolicy Bypass -File scripts/dev/init-db.ps1
# 功能：创建 yuesai_sports 库 + 导入 schema.sql + 导入 seed.sql

$ErrorActionPreference = "Stop"

# MySQL 客户端路径（按本机安装位置调整）
$MysqlCandidates = @(
    "D:\MySQL\MySQL Server 8.0\bin\mysql.exe",
    "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
)
$mysql = $MysqlCandidates | Where-Object { Test-Path $_ } | Select-Object -First 1
if (-not $mysql) {
    Write-Error "未找到 mysql.exe，请编辑本脚本中的 MysqlCandidates 路径"
    exit 1
}

$root = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)  # 仓库根目录
$schema = Join-Path $root "database\schema.sql"
$seed = Join-Path $root "database\seed.sql"

$User = "root"
$Password = "123456"
$Database = "yuesai_sports"

Write-Host "[1/3] 创建数据库 $Database ..."
& $mysql -u $User -p$Password -e "CREATE DATABASE IF NOT EXISTS $Database DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
if ($LASTEXITCODE -ne 0) { Write-Error "建库失败"; exit 1 }

Write-Host "[2/3] 导入表结构 schema.sql ..."
Get-Content $schema -Encoding UTF8 | & $mysql -u $User -p$Password $Database --default-character-set=utf8mb4
if ($LASTEXITCODE -ne 0) { Write-Error "schema.sql 导入失败"; exit 1 }

Write-Host "[3/3] 导入演示数据 seed.sql ..."
Get-Content $seed -Encoding UTF8 | & $mysql -u $User -p$Password $Database --default-character-set=utf8mb4
if ($LASTEXITCODE -ne 0) { Write-Error "seed.sql 导入失败"; exit 1 }

Write-Host "初始化完成：演示账号 admin / leader_cs / athlete_cs01，密码均为 123456"
