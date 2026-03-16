#Requires AutoHotkey v2.0
#SingleInstance Force
Persistent

if !IsSet(LOOP_ROLE) {
    MsgBox "LOOP_ROLE 값이 없습니다.`nRun-Desktop-CodexLoop.ahk 또는 Run-Laptop-CodexLoop.ahk 로 실행하세요.", "CodexLoop", "Icon!"
    ExitApp
}

global gLoop := Map()

InitLoop()

InitLoop() {
    global gLoop, LOOP_ROLE

    gLoop["Role"] := LOOP_ROLE
    gLoop["ScriptDir"] := A_ScriptDir
    gLoop["RepoRoot"] := ResolveRepoRoot(A_ScriptDir)
    gLoop["ConfigPath"] := A_ScriptDir "\" LOOP_ROLE "-loop.ini"
    gLoop["ExampleConfigPath"] := A_ScriptDir "\" LOOP_ROLE "-loop.example.ini"
    gLoop["Running"] := false
    gLoop["StartSent"] := false
    gLoop["Config"] := Map()
    gLoop["TimerFn"] := SendTimerTick
    gLoop["Busy"] := false

    EnsureConfigFile()
    LoadConfig()
    RegisterHotkeys()

    LogEvent("ready")
    TrayTip "CodexLoop 준비 완료", LOOP_ROLE " | 시작=" gLoop["Config"]["HotkeyStart"] " | 즉시반복=" gLoop["Config"]["HotkeyRepeat"] " | 중지=" gLoop["Config"]["HotkeyStop"], "Mute"
}

StartLoop(*) {
    global gLoop
    if gLoop["Busy"]
        return
    gLoop["Running"] := true
    LogEvent("start-loop")
    if !gLoop["StartSent"] {
        if SendPrompt("start")
            gLoop["StartSent"] := true
    } else {
        SendPrompt("repeat")
    }
    ScheduleNext()
    TrayTip "CodexLoop 시작", gLoop["Role"] " 반복 전송을 시작했습니다.", "Mute"
}

RepeatNow(*) {
    global gLoop
    if gLoop["Busy"]
        return
    kind := gLoop["StartSent"] ? "repeat" : "start"
    if SendPrompt(kind)
        gLoop["StartSent"] := true
    if gLoop["Running"]
        ScheduleNext()
}

StopLoop(*) {
    global gLoop
    gLoop["Running"] := false
    try SetTimer gLoop["TimerFn"], 0
    LogEvent("stop-loop")
    TrayTip "CodexLoop 중지", gLoop["Role"] " 반복 전송을 중지했습니다.", "Mute"
}

SendTimerTick() {
    global gLoop
    if !gLoop["Running"]
        return
    if gLoop["Busy"]
        return
    if SendPrompt("repeat")
        gLoop["StartSent"] := true
    if gLoop["Running"]
        ScheduleNext()
}

ScheduleNext() {
    global gLoop
    intervalSeconds := ToInt(gLoop["Config"]["IntervalSeconds"], 900)
    intervalMs := intervalSeconds * 1000
    if (intervalMs < 1000)
        intervalMs := 1000
    try SetTimer gLoop["TimerFn"], 0
    SetTimer gLoop["TimerFn"], -intervalMs
    LogEvent("schedule-next=" intervalSeconds "s")
}

SendPrompt(kind) {
    global gLoop
    gLoop["Busy"] := true
    try {
        stopFile := gLoop["Config"]["StopFile"]
        if (stopFile != "" && FileExist(stopFile)) {
            LogEvent("stop-file-detected=" stopFile)
            StopLoop()
            return false
        }

        if (gLoop["Config"]["AutoSync"] = "1")
            RunSync()

        promptPath := (kind = "start") ? gLoop["Config"]["PromptStart"] : gLoop["Config"]["PromptRepeat"]
        if !FileExist(promptPath) {
            LogEvent("missing-prompt=" promptPath)
            MsgBox "프롬프트 파일이 없습니다.`n`n" promptPath, "CodexLoop", "Icon!"
            return false
        }

        targetTitle := Trim(gLoop["Config"]["TargetWindowTitle"])
        if (targetTitle != "" && !WinActive(targetTitle)) {
            LogEvent("window-not-active=" targetTitle)
            TrayTip "CodexLoop 대기", "대상 창이 활성화되어 있지 않아 이번 전송은 건너뜁니다.", "Mute"
            return false
        }

        promptText := FileRead(promptPath, "UTF-8")
        if (Trim(promptText) = "") {
            LogEvent("empty-prompt=" promptPath)
            TrayTip "CodexLoop 경고", "프롬프트 파일이 비어 있습니다.", "Mute"
            return false
        }

        backupClip := ClipboardAll()
        A_Clipboard := ""
        A_Clipboard := promptText
        if !ClipWait(2) {
            A_Clipboard := backupClip
            LogEvent("clipwait-timeout")
            TrayTip "CodexLoop 오류", "클립보드 복사 대기 시간이 초과되었습니다.", "Mute"
            return false
        }

        Send "^v"
        Sleep 200

        if (gLoop["Config"]["SendEnter"] = "1") {
            Send "{Enter}"
            Sleep 150
        }

        A_Clipboard := backupClip
        LogEvent("sent=" kind)
        return true
    } catch Error as err {
        LogEvent("send-error=" err.Message)
        TrayTip "CodexLoop 오류", err.Message, "Mute"
        return false
    } finally {
        try {
            if IsSet(backupClip)
                A_Clipboard := backupClip
        }
        gLoop["Busy"] := false
    }
}

RunSync() {
    global gLoop
    sharedRoot := Trim(gLoop["Config"]["SharedRoot"])
    if (sharedRoot = "")
        return

    scriptPath := A_ScriptDir "\Sync-SharedCoordination.ps1"
    if !FileExist(scriptPath) {
        LogEvent("sync-script-missing=" scriptPath)
        return
    }

    workDir := gLoop["RepoRoot"]
    args := '-NoProfile -ExecutionPolicy Bypass -File "' scriptPath '" -Role "' gLoop["Role"] '" -SharedRoot "' sharedRoot '" -Mode PullPush'
    try {
        exitCode := RunWait(A_ComSpec ' /c powershell ' args, workDir, "Hide")
        LogEvent("sync-exit=" exitCode)
    } catch Error as err {
        LogEvent("sync-error=" err.Message)
    }
}

RegisterHotkeys() {
    global gLoop
    Hotkey gLoop["Config"]["HotkeyStart"], StartLoop, "On"
    Hotkey gLoop["Config"]["HotkeyRepeat"], RepeatNow, "On"
    Hotkey gLoop["Config"]["HotkeyStop"], StopLoop, "On"
}

EnsureConfigFile() {
    global gLoop
    if FileExist(gLoop["ConfigPath"])
        return
    if FileExist(gLoop["ExampleConfigPath"])
        FileCopy gLoop["ExampleConfigPath"], gLoop["ConfigPath"], true
}

LoadConfig() {
    global gLoop

    cfgPath := gLoop["ConfigPath"]
    repoRoot := gLoop["RepoRoot"]

    defaultStart := (gLoop["Role"] = "desktop")
        ? (repoRoot "\03-desktop-start-prompt.txt")
        : (repoRoot "\01-laptop-start-prompt.txt")

    defaultRepeat := (gLoop["Role"] = "desktop")
        ? (repoRoot "\04-desktop-repeat-prompt.txt")
        : (repoRoot "\02-laptop-repeat-prompt.txt")

    defaultStop := repoRoot "\.codex\workareas\" gLoop["Role"] "\runtime\STOP"
    defaultLog := repoRoot "\.codex\workareas\" gLoop["Role"] "\runtime\" gLoop["Role"] "-ahk-loop.log"

    cfg := Map()
    cfg["PromptStart"] := ResolveMaybeRelative(IniRead(cfgPath, "paths", "PromptStart", defaultStart), A_ScriptDir)
    cfg["PromptRepeat"] := ResolveMaybeRelative(IniRead(cfgPath, "paths", "PromptRepeat", defaultRepeat), A_ScriptDir)
    cfg["SharedRoot"] := IniRead(cfgPath, "paths", "SharedRoot", EnvGet("AIPLAYER_SHARED_ROOT"))
    cfg["StopFile"] := ResolveMaybeRelative(IniRead(cfgPath, "paths", "StopFile", defaultStop), A_ScriptDir)
    cfg["LogFile"] := ResolveMaybeRelative(IniRead(cfgPath, "paths", "LogFile", defaultLog), A_ScriptDir)

    cfg["IntervalSeconds"] := IniRead(cfgPath, "loop", "IntervalSeconds", "900")
    cfg["SendEnter"] := IniRead(cfgPath, "loop", "SendEnter", "1")
    cfg["AutoSync"] := IniRead(cfgPath, "loop", "AutoSync", "1")

    cfg["TargetWindowTitle"] := IniRead(cfgPath, "window", "TargetWindowTitle", "")

    cfg["HotkeyStart"] := IniRead(cfgPath, "hotkeys", "Start", "^!8")
    cfg["HotkeyRepeat"] := IniRead(cfgPath, "hotkeys", "RepeatNow", "^!7")
    cfg["HotkeyStop"] := IniRead(cfgPath, "hotkeys", "Stop", "^!9")

    gLoop["Config"] := cfg
}

LogEvent(message) {
    global gLoop
    try {
        logPath := gLoop["Config"].Has("LogFile") ? gLoop["Config"]["LogFile"] : ""
        if (logPath = "")
            return
        EnsureParentDir(logPath)
        FileAppend FormatTime(A_Now, "yyyy-MM-dd HH:mm:ss") " [" gLoop["Role"] "] " message "`r`n", logPath, "UTF-8"
    }
}

EnsureParentDir(pathValue) {
    SplitPath pathValue, , &dirPath
    if (dirPath != "" && !DirExist(dirPath))
        DirCreate dirPath
}

ResolveRepoRoot(scriptDir) {
    SplitPath scriptDir, &folderName, &parentDir
    if (StrLower(folderName) = "scripts")
        return parentDir
    return scriptDir
}

ResolveMaybeRelative(pathValue, baseDir) {
    pathValue := Trim(pathValue)
    if (pathValue = "")
        return ""
    if RegExMatch(pathValue, "i)^[A-Z]:\\") || SubStr(pathValue, 1, 2) = "\\\\"
        return pathValue
    return GetFullPathName(baseDir "\" pathValue)
}

GetFullPathName(pathValue) {
    buf := Buffer(520 * 2, 0)
    len := DllCall("Kernel32.dll\GetFullPathNameW", "Str", pathValue, "UInt", 520, "Ptr", buf.Ptr, "Ptr", 0, "UInt")
    if (len = 0)
        return pathValue
    return StrGet(buf, "UTF-16")
}

ToInt(value, fallback := 0) {
    try return Integer(value)
    catch
        return fallback
}
