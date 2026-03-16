param(
    [Parameter(Mandatory=$true)]
    [ValidateSet('desktop', 'laptop')]
    [string]$Role,
    [int]$MaxCycles = 0,
    [int]$SleepSeconds = 5,
    [switch]$ForceNewThread,
    [string]$SharedRoot = $env:AIPLAYER_SHARED_ROOT
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

function Ensure-Directory {
    param([string]$Path)
    if (-not (Test-Path $Path)) {
        New-Item -ItemType Directory -Force -Path $Path | Out-Null
    }
}

function Load-JsonFile {
    param([string]$Path)
    if (-not (Test-Path $Path)) { return $null }
    $raw = Get-Content -Path $Path -Raw -Encoding UTF8
    if ([string]::IsNullOrWhiteSpace($raw)) { return $null }
    return $raw | ConvertFrom-Json
}

function Save-JsonFile {
    param(
        [string]$Path,
        [Parameter(Mandatory=$true)]$Data
    )
    $Data | ConvertTo-Json -Depth 20 | Set-Content -Path $Path -Encoding UTF8
}

function Get-DefaultState {
    return [ordered]@{
        cycle_number = 0
        current_domain_index = 0
        failures_on_current_domain = 0
        active_session_id = $null
        active_domain = $null
        last_cycle_id = $null
        last_domain = $null
        last_gate_passed = $false
    }
}

function Parse-UsageFromJsonLog {
    param([string]$Path)
    $usage = [ordered]@{
        input_tokens = 0
        cached_input_tokens = 0
        output_tokens = 0
    }

    if (-not (Test-Path $Path)) { return $usage }

    Get-Content -Path $Path -Encoding UTF8 | ForEach-Object {
        $line = $_.Trim()
        if (-not [string]::IsNullOrWhiteSpace($line)) {
            try {
                $obj = $line | ConvertFrom-Json -ErrorAction Stop
                if ($null -ne $obj.type -and $obj.type -eq 'turn.completed' -and $null -ne $obj.usage) {
                    if ($null -ne $obj.usage.input_tokens) { $usage.input_tokens = [int]$obj.usage.input_tokens }
                    if ($null -ne $obj.usage.cached_input_tokens) { $usage.cached_input_tokens = [int]$obj.usage.cached_input_tokens }
                    if ($null -ne $obj.usage.output_tokens) { $usage.output_tokens = [int]$obj.usage.output_tokens }
                }
            } catch {
            }
        }
    }

    return $usage
}

function Parse-ThreadIdFromJsonLog {
    param([string]$Path)
    $threadId = $null
    if (-not (Test-Path $Path)) { return $threadId }

    Get-Content -Path $Path -Encoding UTF8 | ForEach-Object {
        $line = $_.Trim()
        if (-not [string]::IsNullOrWhiteSpace($line)) {
            try {
                $obj = $line | ConvertFrom-Json -ErrorAction Stop
                if ($null -ne $obj.type -and $obj.type -eq 'thread.started' -and $null -ne $obj.thread_id) {
                    $threadId = [string]$obj.thread_id
                }
            } catch {
            }
        }
    }

    return $threadId
}

function Append-JsonLine {
    param(
        [string]$Path,
        [Parameter(Mandatory=$true)]$Data
    )
    $json = $Data | ConvertTo-Json -Depth 20 -Compress
    Add-Content -Path $Path -Value $json -Encoding UTF8
}

function Render-DomainDetails {
    param([Parameter(Mandatory=$true)]$Domain)

    $lines = New-Object System.Collections.Generic.List[string]
    $lines.Add('## 반드시 직접 체감시킬 발화')
    foreach ($u in $Domain.utterances) {
        $lines.Add("- $u")
    }
    $lines.Add('')
    $lines.Add('## 내부 병목 후보')
    foreach ($h in $Domain.hotspots) {
        $lines.Add("- $h")
    }
    $lines.Add('')
    $lines.Add('## 이번 cycle 에 기록해야 할 문서')
    foreach ($d in $Domain.docs) {
        $lines.Add("- $d")
    }
    return ($lines -join "`n")
}

function Start-CodexRun {
    param(
        [string]$Role,
        [string]$RepoRoot,
        [string]$WorkDir,
        [string]$PromptTemplatePath,
        [string]$SchemaPath,
        [string]$JsonLogPath,
        [string]$StderrPath,
        [string]$OutPath,
        [object]$State,
        [pscustomobject]$Domain,
        [string]$CycleId,
        [bool]$ForceNewSession
    )

    $template = Get-Content -Path $PromptTemplatePath -Raw -Encoding UTF8
    $details = Render-DomainDetails -Domain $Domain

    $renderedPrompt = $template
    $renderedPrompt = $renderedPrompt.Replace('{{ROLE}}', $Role)
    $renderedPrompt = $renderedPrompt.Replace('{{CYCLE_ID}}', $CycleId)
    $renderedPrompt = $renderedPrompt.Replace('{{DOMAIN_NAME}}', [string]$Domain.name)
    $renderedPrompt = $renderedPrompt.Replace('{{DOMAIN_OBJECTIVE}}', [string]$Domain.objective)
    $renderedPrompt = $renderedPrompt.Replace('{{DOMAIN_DETAILS}}', $details)

    $baseArgs = @(
        '--cd', $WorkDir,
        '--add-dir', $RepoRoot,
        '--ask-for-approval', 'never',
        '--sandbox', 'workspace-write',
        '--model', 'gpt-5.4',
        '-c', 'model_reasoning_effort=high',
        '-c', 'model_verbosity=high',
        '--json',
        '--output-schema', $SchemaPath,
        '--output-last-message', $OutPath
    )

    $invokeArgs = @()
    if ((-not $ForceNewSession) -and $State.active_session_id -and $State.active_domain -eq $Domain.name) {
        $invokeArgs += @('exec', 'resume', $State.active_session_id)
        $invokeArgs += $baseArgs
        $invokeArgs += @(@"
이전 세션을 이어서 같은 기능군을 더 깊게 파세요.
직전 결과가 아직 PATCH_GATE 통과에 부족했습니다.
이번에는 발화 3개 이상 + 공통 병목 1개 이상 + tests + build + docs 를 반드시 채우세요.

$renderedPrompt
"@)
    } else {
        $invokeArgs += @('exec')
        $invokeArgs += $baseArgs
        $invokeArgs += @($renderedPrompt)
    }

    & codex @invokeArgs 1> $JsonLogPath 2> $StderrPath
}

function Get-GateResult {
    param([Parameter(Mandatory=$true)]$Report)

    $gate = [ordered]@{
        passed = $false
        reason = ''
    }

    $hasStatus = $Report.status -eq 'success'
    $hasVisible = ([int]$Report.player_visible_cases_fixed_count) -ge 3
    $hasCore = ([int]$Report.core_fix_count) -ge 1
    $hasBuild = $Report.build_result -eq 'passed'

    if ($hasStatus -and $hasVisible -and $hasCore -and $hasBuild) {
        $gate.passed = $true
        $gate.reason = 'success>=3_visible>=1_core_build_passed'
    } else {
        $reasons = New-Object System.Collections.Generic.List[string]
        if (-not $hasStatus) { $reasons.Add('status_not_success') }
        if (-not $hasVisible) { $reasons.Add('visible_lt_3') }
        if (-not $hasCore) { $reasons.Add('core_fix_lt_1') }
        if (-not $hasBuild) { $reasons.Add('build_not_passed') }
        $gate.reason = ($reasons -join ',')
    }

    return $gate
}

function Invoke-SharedSync {
    param(
        [string]$Role,
        [string]$SharedRoot
    )
    if ([string]::IsNullOrWhiteSpace($SharedRoot)) { return }
    $syncScript = Join-Path $PSScriptRoot 'Sync-SharedCoordination.ps1'
    if (-not (Test-Path $syncScript)) { return }
    & $syncScript -Role $Role -SharedRoot $SharedRoot -Mode PullPush | Out-Null
}

$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$WorkDir = Join-Path $RepoRoot ".codex\workareas\$Role"
$PromptTemplatePath = Join-Path $WorkDir 'LOOP_PROMPT.md'
$QueuePath = Join-Path $WorkDir 'DOMAIN_QUEUE.json'
$SchemaPath = Join-Path $RepoRoot '.codex\schemas\patch_result.schema.json'
$RuntimeDir = Join-Path $WorkDir 'runtime'
$LogsDir = Join-Path $RuntimeDir 'logs'
$ReportsDir = Join-Path $RuntimeDir 'reports'
$StatePath = Join-Path $RuntimeDir 'state.json'
$LedgerPath = Join-Path $RuntimeDir 'cycle-ledger.jsonl'
$StopPath = Join-Path $RuntimeDir 'STOP'

Ensure-Directory $RuntimeDir
Ensure-Directory $LogsDir
Ensure-Directory $ReportsDir

$queue = Load-JsonFile $QueuePath
if ($null -eq $queue -or $null -eq $queue.domains -or $queue.domains.Count -eq 0) {
    throw 'DOMAIN_QUEUE.json 이 비어 있습니다.'
}

$state = Load-JsonFile $StatePath
if ($null -eq $state) {
    $state = Get-DefaultState
}

$cyclesDone = 0

while ($true) {
    if ($MaxCycles -gt 0 -and $cyclesDone -ge $MaxCycles) { break }
    if (Test-Path $StopPath) { break }

    Invoke-SharedSync -Role $Role -SharedRoot $SharedRoot

    $domain = $queue.domains[[int]$state.current_domain_index]
    $timestamp = Get-Date -Format 'yyyyMMdd-HHmmss'
    $cycleId = "$Role-$timestamp"

    $jsonLogPath = Join-Path $LogsDir "$cycleId.jsonl"
    $stderrPath = Join-Path $LogsDir "$cycleId.stderr.log"
    $outPath = Join-Path $ReportsDir "$cycleId.report.json"

    Start-CodexRun `
        -Role $Role `
        -RepoRoot $RepoRoot `
        -WorkDir $WorkDir `
        -PromptTemplatePath $PromptTemplatePath `
        -SchemaPath $SchemaPath `
        -JsonLogPath $jsonLogPath `
        -StderrPath $stderrPath `
        -OutPath $outPath `
        -State $state `
        -Domain $domain `
        -CycleId $cycleId `
        -ForceNewSession:$ForceNewThread.IsPresent

    $threadId = Parse-ThreadIdFromJsonLog $jsonLogPath
    if ($threadId) {
        $state.active_session_id = $threadId
    }

    $usage = Parse-UsageFromJsonLog $jsonLogPath
    $report = Load-JsonFile $outPath
    if ($null -eq $report) {
        $report = [ordered]@{
            cycle_id = $cycleId
            role = $Role
            domain = [string]$domain.name
            status = 'failed'
            summary = 'Codex final JSON report missing'
            player_visible_cases_fixed_count = 0
            core_fix_count = 0
            player_visible_changes = @()
            core_changes = @()
            files_touched = @()
            tests_run = @()
            build_command = ''
            build_result = 'not_run'
            docs_updated = @()
            blockers = @('final_json_report_missing')
            next_same_domain_targets = @()
            merge_required = $false
            notes_to_other_machine = @()
        }
    }

    $gate = Get-GateResult -Report $report

    $ledgerRecord = [ordered]@{
        timestamp = (Get-Date).ToString('s')
        role = $Role
        cycle_id = $cycleId
        domain = [string]$domain.name
        gate_passed = $gate.passed
        gate_reason = $gate.reason
        session_id = $state.active_session_id
        usage = $usage
        report = $report
    }
    Append-JsonLine -Path $LedgerPath -Data $ledgerRecord

    $state.cycle_number = [int]$state.cycle_number + 1
    $state.last_cycle_id = $cycleId
    $state.last_domain = [string]$domain.name
    $state.last_gate_passed = [bool]$gate.passed

    if ($gate.passed) {
        $state.failures_on_current_domain = 0
        $state.current_domain_index = ([int]$state.current_domain_index + 1) % $queue.domains.Count
        $state.active_session_id = $null
        $state.active_domain = $null
    } else {
        $state.failures_on_current_domain = [int]$state.failures_on_current_domain + 1
        $state.active_domain = [string]$domain.name

        $isBlocked = ($report.status -eq 'blocked')
        if ($isBlocked -and [int]$state.failures_on_current_domain -ge 2) {
            $state.current_domain_index = ([int]$state.current_domain_index + 1) % $queue.domains.Count
            $state.failures_on_current_domain = 0
            $state.active_session_id = $null
            $state.active_domain = $null
        }
    }

    Save-JsonFile -Path $StatePath -Data $state
    Invoke-SharedSync -Role $Role -SharedRoot $SharedRoot

    $cyclesDone += 1

    if (Test-Path $StopPath) { break }
    Start-Sleep -Seconds $SleepSeconds
}
