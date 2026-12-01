# 跃赛 · 启动后端脚本
# 用法：powershell -ExecutionPolicy Bypass -File scripts/dev/start-backend.ps1

$root = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
Set-Location (Join-Path $root "backend")

Write-Host "编译并启动后端（端口 8080，基础路径 /api）..."
mvn spring-boot:run
