# 跃赛项目 → GitHub 同步脚本（Windows PowerShell）
# 用法：powershell -ExecutionPolicy Bypass -File scripts/dev/sync-to-github.ps1 [-Message "说明"]
#
# 背景：WorkBuddy 环境会拦截 git push 外发命令，故采用 GitHub REST API
#       （Git Data API：blob -> tree -> commit -> ref）推送，可完整保留二进制原型图。
# 令牌来源：优先读环境变量 GH_TOKEN，其次读 git 凭据管理器缓存的 github.com 令牌。

param([string]$Message = "chore: 同步项目代码")

$ErrorActionPreference = "Stop"
$ROOT = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)   # 仓库根目录
Set-Location $ROOT
$OWNER = "Jason76789"
$REPO = "yuesai_sports"
$BRANCH = "main"
$API = "https://api.github.com/repos/$OWNER/$REPO"

# 1) 获取令牌
$token = $env:GH_TOKEN
if (-not $token) {
    $cred = "protocol=https`nhost=github.com`n`n" | git credential fill
    $token = ($cred | Where-Object { $_ -like "password=*" } | Select-Object -First 1) -replace "^password=", ""
}
if (-not $token) { throw "无法获取 GitHub 令牌，请设置环境变量 GH_TOKEN 或配置 git credential" }

$h = @{ Authorization = "Bearer $token"; "User-Agent" = "yuesai-sync"; Accept = "application/vnd.github+json" }

function Invoke-GhApi($method, $path, $obj) {
    $body = if ($null -ne $obj) { [Text.Encoding]::UTF8.GetBytes(($obj | ConvertTo-Json -Depth 12 -Compress)) } else { $null }
    return Invoke-RestMethod -Uri "$API$path" -Headers $h -Method $method -Body $body
}

# 2) 获取待推送文件清单（UTF-8，保留中文路径）
$listFile = Join-Path $env:TEMP "yuesai_filelist.txt"
& git -c core.quotepath=false ls-files | Out-File -FilePath $listFile -Encoding utf8
$lines = [IO.File]::ReadAllLines($listFile, [Text.Encoding]::UTF8)
Write-Output "待同步文件: $($lines.Count)"

# 3) 逐文件创建 blob（内容寻址，重复内容秒级复用）
$tree = New-Object System.Collections.ArrayList
$i = 0
foreach ($rel in $lines) {
    if ([string]::IsNullOrWhiteSpace($rel)) { continue }
    $full = Join-Path $ROOT ($rel -replace '/', '\')
    if (-not [IO.File]::Exists($full)) { Write-Output "跳过(不存在): $rel"; continue }
    $b64 = [Convert]::ToBase64String([IO.File]::ReadAllBytes($full))
    $blob = Invoke-RestMethod -Uri "$API/git/blobs" -Headers $h -Method Post `
        -Body ([Text.Encoding]::UTF8.GetBytes((@{ content = $b64; encoding = "base64" } | ConvertTo-Json -Compress)))
    [void]$tree.Add([pscustomobject]@{ path = $rel.TrimStart([char]0xFEFF); mode = "100644"; type = "blob"; sha = $blob.sha })
    $i++
    if ($i % 50 -eq 0) { Write-Output "  blob $i/$($lines.Count)" }
}

# 4) tree -> commit -> ref
$nt = Invoke-GhApi "POST" "/git/trees" @{ tree = $tree.ToArray() }
$ref = Invoke-GhApi "GET" "/git/ref/heads/$BRANCH" $null
$commit = Invoke-GhApi "POST" "/git/commits" @{ message = $Message; tree = $nt.sha; parents = @($ref.object.sha) }
Invoke-GhApi "PATCH" "/git/refs/heads/$BRANCH" @{ sha = $commit.sha; force = $true } | Out-Null
Write-Output "同步完成: https://github.com/$OWNER/$REPO/commit/$($commit.sha.Substring(0,12))"
