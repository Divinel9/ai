"""
코덱스 창 명령어 입력기
Windows Terminal 창 4개(코덱스1~4)에 명령어를 전송한다.

CLI 모드:  python codex_input.py --target 코덱스1 --command "명령어"
           python codex_input.py --target all --command "명령어"
파일 모드:  python codex_input.py --target 코덱스2 --file "경로/파일.txt"
대화 모드:  python codex_input.py
"""

import argparse
import ctypes
import ctypes.wintypes
import sys
import pyautogui
import pyperclip
import time

TARGETS = ["코덱스1", "코덱스2", "코덱스3", "코덱스4"]

pyautogui.FAILSAFE = True
pyautogui.PAUSE = 0.05

user32 = ctypes.windll.user32

# --- Win32 창 탐색 ---
EnumWindowsProc = ctypes.WINFUNCTYPE(
    ctypes.c_bool, ctypes.wintypes.HWND, ctypes.wintypes.LPARAM
)

def _find_hwnd(title):
    """정확히 title과 일치하는 보이는 창의 HWND를 반환."""
    result = []
    def callback(hwnd, _):
        if user32.IsWindowVisible(hwnd):
            buf = ctypes.create_unicode_buffer(512)
            user32.GetWindowTextW(hwnd, buf, 512)
            if buf.value == title:
                result.append(hwnd)
                return False
        return True
    user32.EnumWindows(EnumWindowsProc(callback), 0)
    return result[0] if result else None


def _force_foreground(hwnd):
    """Alt 트릭으로 SetForegroundWindow 제한 우회."""
    user32.ShowWindow(hwnd, 9)  # SW_RESTORE
    user32.keybd_event(0x12, 0, 0, 0)  # Alt down
    user32.keybd_event(0x12, 0, 2, 0)  # Alt up
    user32.SetForegroundWindow(hwnd)


def send_command(name, command):
    hwnd = _find_hwnd(name)
    if not hwnd:
        print(f"  [FAIL] {name} 창을 찾을 수 없음")
        return False

    original = user32.GetForegroundWindow()

    # 최대한 빠르게: 활성화 → 붙여넣기 → 엔터 → 복원
    pyperclip.copy(command)
    _force_foreground(hwnd)
    time.sleep(0.3)
    pyautogui.hotkey("ctrl", "v")
    time.sleep(0.1)
    pyautogui.press("enter")
    time.sleep(0.1)

    # 즉시 원래 창으로 복원
    _force_foreground(original)

    print(f"  [OK] {name}")
    return True


def check_windows():
    for i, name in enumerate(TARGETS, 1):
        hwnd = _find_hwnd(name)
        status = f"HWND {hwnd}" if hwnd else "NOT FOUND"
        print(f"  {i}. {name} - {status}")


def cli_mode(target, command):
    if target == "all":
        selected = TARGETS
    elif target in TARGETS:
        selected = [target]
    else:
        print(f"[error] '{target}' not found. available: {TARGETS}")
        sys.exit(1)

    for name in selected:
        print(f"  -> {name} ...")
        send_command(name, command)
        time.sleep(0.3)

    print("done.")


def interactive_mode():
    print("=== codex input ===\n")
    check_windows()

    while True:
        print("\ntarget (1-4 / all / q):")
        choice = input("> ").strip()
        if choice.lower() == "q":
            break

        if choice.lower() == "all":
            selected = TARGETS
        elif choice.isdigit() and 1 <= int(choice) <= len(TARGETS):
            selected = [TARGETS[int(choice) - 1]]
        elif choice in TARGETS:
            selected = [choice]
        else:
            print("invalid input")
            continue

        command = input("command: ").strip()
        if not command:
            continue

        for name in selected:
            print(f"  -> {name} ...")
            send_command(name, command)
            time.sleep(0.3)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--target", "-t")
    parser.add_argument("--command", "-c")
    parser.add_argument("--file", "-f", help="send file contents as command")
    args = parser.parse_args()

    if args.target and args.file:
        with open(args.file, "r", encoding="utf-8") as fh:
            content = fh.read().strip()
        cli_mode(args.target, content)
    elif args.target and args.command:
        cli_mode(args.target, args.command)
    else:
        interactive_mode()


if __name__ == "__main__":
    main()
