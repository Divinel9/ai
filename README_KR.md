# AI Player Codex Dual-Builder Overlay

이 폴더는 **마인크래프트 AI 플레이어 모드**를 두 대의 장비에서 병렬로 밀어붙이기 위한 overlay 입니다.
핵심은 **노트북도 구현자, 데스크탑도 구현자**로 두고, 서로 다른 기능군을 깊게 파게 만드는 것입니다.

## 이 번들의 핵심 목표
- 노트북을 감독/지시 전용으로 두지 않습니다.
- 데스크탑과 노트북이 **서로 다른 기능군을 실제로 구현**합니다.
- 공유 폴더는 **코드 동기화용이 아니라 coordination/handoff 동기화용**으로만 씁니다.
- 한 cycle 은 반드시 **발화 3개 이상 + 공통 병목 1개 이상 + Java 수정 + 대상 테스트 + 전체 build + 문서 갱신**을 만족해야 통과합니다.
- 레거시 감독 프롬프트/빈 handoff 문서를 치우고, 지금 구조만으로 계속 반복할 수 있게 만듭니다.

## 장비 역할 분리
- **데스크탑**: 채굴 / 전투 / 생존-위험회피 / 전투성 이동
- **노트북**: 건축 / 채집 / 사냥 / 인벤토리-정리
- **노트북 추가 소유**: prompt/schema/NLU 자산 중 노트북 소유 기능군을 직접 살리기 위해 꼭 필요한 범위

자세한 규칙은 아래 파일을 먼저 보세요.
- `coordination/ROLE_SPLIT_KR.md`
- `coordination/SHARED_FOLDER_PROTOCOL_KR.md`
- `coordination/WORK_AREA_DESKTOP.md`
- `coordination/WORK_AREA_LAPTOP.md`
- `coordination/PATCH_GATE.md`
- `coordination/MERGE_PROTOCOL.md`
- `PROJECT_STATE.md`
- `PLANS.md`

## 빠른 시작
1. **각 장비는 같은 저장소를 직접 공유하지 말고** 별도 clone/worktree 에서 작업하세요.
2. 이 overlay 를 각 저장소 루트에 덮어씁니다.
3. 필요하면 한 번만 `powershell -ExecutionPolicy Bypass -File .\scripts\Bootstrap-GradleWrapper.ps1` 를 실행해 wrapper 누락을 복구하세요.
4. 공유 폴더를 쓸 생각이면 `scripts\desktop-loop.ini`, `scripts\laptop-loop.ini` 를 예시 파일에서 생성해 `SharedRoot` 경로를 채우세요.
5. 아래 둘 중 하나를 선택해 반복합니다.

## A. AutoHotkey v2 UI 반복 모드
Codex/ChatGPT 창에 프롬프트를 자동으로 붙여넣는 방식입니다.

- 데스크탑: `scripts\Run-Desktop-CodexLoop.ahk`
- 노트북: `scripts\Run-Laptop-CodexLoop.ahk`

기본 hotkey:
- 시작: `Ctrl + Alt + 8`
- 즉시 1회 반복 전송: `Ctrl + Alt + 7`
- 중지: `Ctrl + Alt + 9`

AHK 스크립트는 다음을 수행합니다.
- 첫 실행 시 `start prompt` 1회 전송
- 이후 `repeat prompt` 를 일정 간격으로 반복 전송
- 공유 폴더가 설정되어 있으면 전송 직전에 `PullPush` 동기화
- STOP 파일이 생기면 중지

## B. Codex CLI 반복 모드
UI 대신 CLI 를 계속 돌리는 방식입니다.

- 데스크탑: `powershell -ExecutionPolicy Bypass -File .\scripts\Run-Desktop-CodexLoop.ps1`
- 노트북: `powershell -ExecutionPolicy Bypass -File .\scripts\Run-Laptop-CodexLoop.ps1`

공유 폴더를 같이 쓰려면 예시:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\Run-Desktop-CodexLoop.ps1 -SharedRoot "D:\AI_SHARED\ai-player-sync"
powershell -ExecutionPolicy Bypass -File .\scripts\Run-Laptop-CodexLoop.ps1 -SharedRoot "D:\AI_SHARED\ai-player-sync"
```

## 현재 이 overlay 가 고친 운영 문제
- 노트북이 감독 전용으로 낭비되던 구조를 제거했습니다.
- 비어 있던 handoff 문서와 legacy 프롬프트 의존성을 제거했습니다.
- 누락된 `PROJECT_STATE.md`, `PLANS.md` 를 추가했습니다.
- 공유 폴더 프로토콜과 sync 스크립트를 추가했습니다.
- AHK v2 start/repeat 자동 전송 스크립트를 양쪽 장비 모두에 맞게 정리했습니다.
- 누락된 `gradle/wrapper/gradle-wrapper.properties` 와 wrapper bootstrap 스크립트를 추가했습니다.

## 절대 하지 말 것
- 공유 폴더에 `src/`, `.gradle/`, `build/`, 월드 세이브, `.git/` 를 넣지 마세요.
- 같은 checkout 을 두 장비가 동시에 수정하지 마세요.
- 노트북을 감독/문서 전용으로 두지 마세요.
- 발화 1개짜리 얇은 패치를 success 로 치지 마세요.
