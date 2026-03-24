; ============================================================
; Codex Watchdog — AHK v2
; 서브 모니터 4분할 코덱스 창 감시 + 자동 재시작
; ============================================================
#Requires AutoHotkey v2.0
#SingleInstance Force

; ---- 설정 ----
CHECK_INTERVAL := 60000          ; 감시 간격 (밀리초). 60초마다 체크
IDLE_THRESHOLD := 120000         ; 이 시간(ms) 동안 Working 안 보이면 멈춘 것으로 판단. 2분
REPEAT_PROMPT := "멈추지 말고 계속 진행해. 지시서를 읽고 다음 태스크부터 이어서 구현하라. 절대 멈추지 마라."

; 각 창의 마지막 Working 감지 시간
lastWorkingTime := Map()

; ---- 메인 루프 ----
SetTimer(CheckAllWindows, CHECK_INTERVAL)

; 트레이 메뉴
A_TrayMenu.Delete()
A_TrayMenu.Add("Codex Watchdog 실행 중", (*) => "")
A_TrayMenu.Add("일시 정지", PauseToggle)
A_TrayMenu.Add("종료", (*) => ExitApp())

; 시작 알림
TrayTip("Codex Watchdog", "감시 시작. " CHECK_INTERVAL/1000 "초 간격, " IDLE_THRESHOLD/1000 "초 무응답 시 재시작", 1)

; ---- 함수 ----

CheckAllWindows(*) {
    global lastWorkingTime, IDLE_THRESHOLD, REPEAT_PROMPT

    ; Windows Terminal 또는 WSL 관련 창 모두 찾기
    windowList := WinGetList("ahk_exe WindowsTerminal.exe")

    if windowList.Length = 0 {
        ; Windows Terminal이 아닌 경우 (wsl.exe 또는 ubuntu.exe)
        windowList := WinGetList("ahk_exe wsl.exe")
    }
    if windowList.Length = 0 {
        windowList := WinGetList("ahk_exe ubuntu.exe")
    }

    for hwnd in windowList {
        try {
            CheckSingleWindow(hwnd)
        } catch as err {
            ; 창이 닫혔거나 접근 불가 — 무시
        }
    }
}

CheckSingleWindow(hwnd) {
    global lastWorkingTime, IDLE_THRESHOLD, REPEAT_PROMPT

    hwndStr := String(hwnd)

    ; 현재 활성 창 저장 (나중에 복원)
    prevHwnd := WinGetID("A")

    ; 대상 창 활성화
    WinActivate(hwnd)
    WinWaitActive(hwnd,, 2)
    if !WinActive(hwnd)
        return

    Sleep(300)

    ; 터미널 제목 표시줄에서 Working 확인 (창 내부 조작 안 함)
    winTitle := WinGetTitle(hwnd)
    clipText := winTitle

    ; "Working" 확인
    if InStr(clipText, "Working") {
        ; 작업 중 — 시간 기록
        lastWorkingTime[hwndStr] := A_TickCount

        ; 이전 창으로 복원
        try WinActivate(prevHwnd)
        return
    }

    ; Working이 없음 — 멈췄는지 판단
    if !lastWorkingTime.Has(hwndStr) {
        ; 처음 감지 — 일단 시간 기록하고 다음 체크 때 판단
        lastWorkingTime[hwndStr] := A_TickCount
        try WinActivate(prevHwnd)
        return
    }

    elapsed := A_TickCount - lastWorkingTime[hwndStr]

    if elapsed >= IDLE_THRESHOLD {
        ; 멈춘 것으로 판단 — repeat 프롬프트 입력
        winTitle := WinGetTitle(hwnd)
        TrayTip("Codex Watchdog", "멈춤 감지: " winTitle "`n자동 재시작 중...", 2)

        ; 프롬프트 입력
        Sleep(200)

        ; 클립보드에 프롬프트 넣고 붙여넣기
        A_Clipboard := REPEAT_PROMPT
        Sleep(100)
        Send("^+v")       ; Ctrl+Shift+V (터미널 붙여넣기)
        Sleep(300)
        Send("{Enter}")
        Sleep(200)

        ; 시간 리셋
        lastWorkingTime[hwndStr] := A_TickCount
    }

    ; 이전 창으로 복원
    try WinActivate(prevHwnd)
}

PauseToggle(*) {
    static paused := false
    paused := !paused
    if paused {
        SetTimer(CheckAllWindows, 0)
        TrayTip("Codex Watchdog", "일시 정지됨", 1)
        A_TrayMenu.Rename("일시 정지", "재개")
    } else {
        SetTimer(CheckAllWindows, CHECK_INTERVAL)
        TrayTip("Codex Watchdog", "감시 재개", 1)
        A_TrayMenu.Rename("재개", "일시 정지")
    }
}

; Ctrl+Alt+8 — 감시 시작
^!8:: {
    SetTimer(CheckAllWindows, CHECK_INTERVAL)
    TrayTip("Codex Watchdog", "감시 시작 ✓", 1)
    try A_TrayMenu.Rename("재개", "일시 정지")
}

; Ctrl+Alt+9 — 감시 중지
^!9:: {
    SetTimer(CheckAllWindows, 0)
    TrayTip("Codex Watchdog", "감시 중지 ✓", 1)
    try A_TrayMenu.Rename("일시 정지", "재개")
}

; Ctrl+F12 — 프로그램 종료
^F12:: {
    TrayTip("Codex Watchdog", "긴급 종료", 3)
    ExitApp()
}
