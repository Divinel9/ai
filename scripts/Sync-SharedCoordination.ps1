param(
    [Parameter(Mandatory=$true)]
    [ValidateSet('desktop', 'laptop')]
    [string]$Role,

    [string]$SharedRoot = $env:AIPLAYER_SHARED_ROOT,

    [ValidateSet('Push', 'Pull', 'PullPush')]
    [string]$Mode = 'PullPush'
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

if ([string]::IsNullOrWhiteSpace($SharedRoot)) {
    Write-Host 'SharedRoot 가 비어 있어 sync 를 건너뜁니다.'
    return
}

$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$PeerRole = if ($Role -eq 'desktop') { 'laptop' } else { 'desktop' }
$ExportsRoot = Join-Path $SharedRoot 'exports'
$RoleExportRoot = Join-Path $ExportsRoot $Role
$PeerExportRoot = Join-Path $ExportsRoot $PeerRole

$pushMap = @{
    desktop = @(
        'coordination/DESKTOP_RESULT.md',
        'coordination/BLOCKER.md',
        'coordination/MANUAL_TEST_CHECKLIST.md',
        'PROJECT_STATE.md',
        'PLANS.md',
        'STATUS.md',
        'REMAINING_FIXES.md',
        'FINAL_REPORT.md',
        '.codex/workareas/desktop/runtime/cycle-ledger.jsonl',
        '.codex/workareas/desktop/runtime/state.json'
    )
    laptop = @(
        'coordination/LAPTOP_RESULT.md',
        'coordination/PIPELINE_STATE.md',
        'coordination/CURRENT_SLICE.md',
        'coordination/NEXT_SLICE_BUFFER.md',
        'coordination/ACCEPTANCE_CURRENT.md',
        'coordination/ACCEPTANCE_NEXT.md',
        'coordination/UTTERANCE_PACK_CURRENT_KR.md',
        'coordination/UTTERANCE_PACK_NEXT_KR.md',
        'prompts/companion_system_prompt.txt',
        'prompts/output_schema.json',
        '.agents/skills/minecraft-omni-interaction/assets/nlu_golden_set_kr.json',
        '.codex/workareas/laptop/runtime/cycle-ledger.jsonl',
        '.codex/workareas/laptop/runtime/state.json'
    )
}

function Ensure-ParentDirectory {
    param([string]$Path)
    $parent = Split-Path -Parent $Path
    if ($parent -and -not (Test-Path $parent)) {
        New-Item -ItemType Directory -Force -Path $parent | Out-Null
    }
}

function Copy-RelativeFile {
    param(
        [string]$SourceRoot,
        [string]$TargetRoot,
        [string]$RelativePath
    )

    $src = Join-Path $SourceRoot $RelativePath
    if (-not (Test-Path $src)) {
        return
    }
    $dst = Join-Path $TargetRoot $RelativePath
    Ensure-ParentDirectory $dst
    Copy-Item -Force $src $dst
}

function Write-Stamp {
    param([string]$ExportRoot)
    $stampPath = Join-Path $ExportRoot '_stamp.json'
    Ensure-ParentDirectory $stampPath
    [ordered]@{
        role = $Role
        machine = $env:COMPUTERNAME
        timestamp = (Get-Date).ToString('s')
        repo_root = $RepoRoot
    } | ConvertTo-Json -Depth 4 | Set-Content -Encoding UTF8 -Path $stampPath
}

if ($Mode -in @('Push', 'PullPush')) {
    foreach ($rel in $pushMap[$Role]) {
        Copy-RelativeFile -SourceRoot $RepoRoot -TargetRoot $RoleExportRoot -RelativePath $rel
    }
    Write-Stamp -ExportRoot $RoleExportRoot
}

if ($Mode -in @('Pull', 'PullPush')) {
    foreach ($rel in $pushMap[$PeerRole]) {
        Copy-RelativeFile -SourceRoot $PeerExportRoot -TargetRoot $RepoRoot -RelativePath $rel
    }
}
