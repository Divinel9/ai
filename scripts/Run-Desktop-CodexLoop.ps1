param(
    [int]$MaxCycles = 0,
    [int]$SleepSeconds = 5,
    [switch]$ForceNewThread,
    [string]$SharedRoot = $env:AIPLAYER_SHARED_ROOT
)

& (Join-Path $PSScriptRoot 'Run-CodexLoop.ps1') -Role desktop -MaxCycles $MaxCycles -SleepSeconds $SleepSeconds -ForceNewThread:$ForceNewThread.IsPresent -SharedRoot $SharedRoot
