[CmdletBinding()]
param(
    [string]$BaseUrl = 'http://47.94.95.110:8080',
    [int]$RouteId = 601,
    [string]$Password = '123456',
    [switch]$Preview,
    [switch]$SkipTests,
    [switch]$NoLaunch
)

$ErrorActionPreference = 'Stop'

function Write-Step {
    param([string]$Message)
    Write-Host "`n==> $Message" -ForegroundColor Cyan
}

function Write-Success {
    param([string]$Message)
    Write-Host $Message -ForegroundColor Green
}

function Resolve-Pwsh {
    $pwsh = Get-Command pwsh -ErrorAction SilentlyContinue
    if ($null -ne $pwsh) {
        return $pwsh.Source
    }
    $windowsPowerShell = Get-Command powershell -ErrorAction SilentlyContinue
    if ($null -ne $windowsPowerShell) {
        return $windowsPowerShell.Source
    }
    throw '未找到 PowerShell，无法运行演示数据脚本。'
}

function Get-AdbPath {
    param([string]$RepositoryRoot)

    $adb = Get-Command adb -ErrorAction SilentlyContinue
    if ($null -ne $adb) {
        return $adb.Source
    }

    $localProperties = Join-Path $RepositoryRoot 'local.properties'
    if (-not (Test-Path -LiteralPath $localProperties)) {
        return $null
    }
    $sdkLine = Get-Content -LiteralPath $localProperties |
        Where-Object { $_ -match '^sdk\.dir=' } |
        Select-Object -First 1
    if ([string]::IsNullOrWhiteSpace($sdkLine)) {
        return $null
    }
    $sdkPath = ($sdkLine -replace '^sdk\.dir=', '').Trim()
    $sdkPath = $sdkPath -replace '\\:', ':'
    $sdkPath = $sdkPath -replace '\\\\', '\'
    $candidate = Join-Path $sdkPath 'platform-tools\adb.exe'
    if (Test-Path -LiteralPath $candidate) {
        return $candidate
    }
    $null
}

function Start-DemoApp {
    param([string]$RepositoryRoot)

    $adbPath = Get-AdbPath -RepositoryRoot $RepositoryRoot
    if ([string]::IsNullOrWhiteSpace($adbPath)) {
        Write-Host '未找到 adb，已跳过自动启动 App。数据已准备完成。' -ForegroundColor Yellow
        return
    }

    $devices = & $adbPath devices 2>&1
    $readyDevices = @($devices | Where-Object { $_ -match "\tdevice$" })
    if ($readyDevices.Count -eq 0) {
        Write-Host '未检测到已授权的 Android 设备，已跳过自动启动 App。' -ForegroundColor Yellow
        return
    }

    $launchOutput = & $adbPath shell monkey -p com.example.Japp `
        -c android.intent.category.LAUNCHER 1 2>&1
    if ($LASTEXITCODE -eq 0) {
        Write-Success '已在连接的 Android 设备上启动 App。'
    } else {
        Write-Host '设备已连接，但 App 启动失败；请确认已安装 debug APK。' -ForegroundColor Yellow
        $launchOutput | ForEach-Object { Write-Host $_ }
    }
}

$repositoryRoot = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$seedScript = Join-Path $repositoryRoot 'app\src\main\java\com\example\Japp\leader-workflow-test-account.ps1'
$testScript = Join-Path $repositoryRoot 'app\src\main\java\com\example\Japp\leader-workflow-test-account.tests.ps1'
$outputDirectory = Join-Path $repositoryRoot 'docs\demo-runs'
$latestOutput = Join-Path $outputDirectory 'latest.json'
$runId = Get-Date -Format 'ddHHmmss'
$outputPath = Join-Path $outputDirectory "demo-run-$runId.json"
$pwshPath = Resolve-Pwsh

if (-not (Test-Path -LiteralPath $seedScript)) {
    throw "未找到种子脚本：$seedScript"
}
if ($RouteId -le 0) {
    throw 'RouteId 必须大于 0。'
}

Write-Host '研学导览 App · 一键全流程演示数据' -ForegroundColor White
Write-Host "后端：$BaseUrl"
Write-Host "路线：$RouteId"
Write-Host "批次：$runId"
if ($Preview) {
    Write-Host '当前为预览模式，不会向后端写入数据。' -ForegroundColor Yellow
} else {
    Write-Host '本次将向测试后端创建账号、项目、群聊关联和评价数据。' -ForegroundColor Yellow
}

if (-not $SkipTests) {
    Write-Step '检查种子脚本'
    & $pwshPath -NoProfile -File $testScript
    if ($LASTEXITCODE -ne 0) {
        throw '种子脚本测试未通过，已停止写入后端。'
    }
}

if ($Preview) {
    Write-Step '预览本次账号与项目计划'
    & $pwshPath -NoProfile -File $seedScript `
        -BaseUrl $BaseUrl `
        -RouteId $RouteId `
        -RunId $runId `
        -Password $Password
    if ($LASTEXITCODE -ne 0) {
        throw '预览失败。'
    }
    Write-Success '预览完成，未写入后端。'
    return
}

if (-not (Test-Path -LiteralPath $outputDirectory)) {
    New-Item -ItemType Directory -Path $outputDirectory | Out-Null
}

Write-Step '创建演示账号和全流程项目'
& $pwshPath -NoProfile -File $seedScript `
    -BaseUrl $BaseUrl `
    -RouteId $RouteId `
    -RunId $runId `
    -Password $Password `
    -Apply `
    -OutputPath $outputPath | Out-Host
if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $outputPath)) {
    throw '演示数据创建失败，未生成结果文件。'
}

$result = Get-Content -Raw -LiteralPath $outputPath | ConvertFrom-Json
if ($result.Mode -ne 'Applied') {
    throw '结果校验失败：脚本没有进入 Applied 模式。'
}
if (-not $result.CompletedFixtureReady) {
    throw "结果校验失败：已完成项目未准备成功。$($result.CompletedFixtureMessage)"
}
if (-not $result.ReviewCreated) {
    throw "结果校验失败：领队评价未创建成功。$($result.CompletedFixtureMessage)"
}
if ($result.Projects.Available.Id -le 0 -or
    $result.Projects.Accepted.Id -le 0 -or
    $result.Projects.AbandonCandidate.Id -le 0 -or
    $result.Projects.Completed.Id -le 0) {
    throw '结果校验失败：项目 ID 不完整。'
}

Copy-Item -LiteralPath $outputPath -Destination $latestOutput -Force

Write-Step '演示数据已准备完成'
Write-Success "领队账号：$($result.Leader.Phone) / $($result.Leader.Password)"
Write-Success "发布者账号：$($result.Publisher.Phone) / $($result.Publisher.Password)"
Write-Host "待接单项目：$($result.Projects.Available.Id)"
Write-Host "稳定已接单：$($result.Projects.Accepted.Id)"
Write-Host "放弃候选：$($result.Projects.AbandonCandidate.Id)"
Write-Host "已完成项目：$($result.Projects.Completed.Id)"
Write-Host "评价 ID：$($result.ReviewId)"
Write-Host "账号卡：$outputPath"
Write-Host "最新账号卡：$latestOutput"

if (-not $NoLaunch) {
    Write-Step '尝试启动 Android App'
    Start-DemoApp -RepositoryRoot $repositoryRoot
}

Write-Host "`n建议演示顺序：待接单 → 详情/地图 → 接单 → 群聊 → 放弃候选 → 历史/评价。" `
    -ForegroundColor Magenta
