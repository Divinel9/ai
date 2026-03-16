# PATCH_SUMMARY_KR.md

## 이번 패치의 목적
이 패치는 마인크래프트 AI 플레이어 모드를 **두 대의 장비에서 반복적으로 스스로 패치해 나갈 수 있는 상태**로 정리하는 데 초점을 맞췄습니다.
핵심은 다음 3가지입니다.

1. 노트북을 감독 전용이 아니라 **실제 구현자**로 전환
2. 공유 폴더를 **source merge 용도가 아닌 coordination sync 용도**로 고정
3. start/repeat prompt + AHK v2 + Codex CLI loop 만으로 계속 반복 가능한 구조로 정리

## 실제로 정리한 것
### 1) 레거시 운영 흔적 제거
삭제:
- `00-archive-stale-markers.cmd`
- `coordination/CURRENT_TARGET.md`
- `coordination/LAPTOP_TO_DESKTOP.md`
- `coordination/DESKTOP_TO_LAPTOP.md`

이 파일들은 예전 감독/지시 분업 흐름을 유지시키는 원인이어서 제거했습니다.

### 2) 누락된 운영 기준 문서 추가
추가:
- `PROJECT_STATE.md`
- `PLANS.md`
- `coordination/SHARED_FOLDER_PROTOCOL_KR.md`

이제 저장소를 처음 열어도 현재 상태, 우선순위, 공유 폴더 규칙을 바로 읽을 수 있습니다.

### 3) 역할 체계 재정의
수정:
- `coordination/ROLE_SPLIT_KR.md`
- `coordination/LAPTOP_WRITE_SCOPE_KR.md`
- `coordination/DESKTOP_WRITE_SCOPE_KR.md`
- `coordination/WORK_AREA_LAPTOP.md`
- `coordination/WORK_AREA_DESKTOP.md`
- `coordination/WORKSTREAM_SPLIT.md`
- `coordination/README_KR.md`

노트북도 `src/main/java/**`, `src/test/java/**` 를 실제로 고칠 수 있게 바꿨고,
기능군 충돌만 피하도록 정리했습니다.

### 4) 시작/반복 프롬프트 전면 교체
수정:
- `01-laptop-start-prompt.txt`
- `02-laptop-repeat-prompt.txt`
- `03-desktop-start-prompt.txt`
- `04-desktop-repeat-prompt.txt`

이제 프롬프트가 다음 원칙을 강제합니다.
- 감독 모드 금지
- 같은 기능군에서 깊게 파기
- 발화 3개 이상 + 공통 병목 1개 이상
- Java 수정 + 테스트 + 전체 build + 문서 갱신까지 포함

### 5) AHK v2 자동 반복 체계 정리
추가/수정:
- `scripts/CodexLoop.Common.ahk`
- `scripts/Run-Laptop-CodexLoop.ahk`
- `scripts/Run-Desktop-CodexLoop.ahk`
- `scripts/laptop-loop.example.ini`
- `scripts/desktop-loop.example.ini`

기능:
- 시작 프롬프트 1회 전송
- 반복 프롬프트 주기 전송
- STOP 파일 감지
- 공유 폴더 sync 연동 가능
- role 별 로그 기록

### 6) CLI 자동 반복 체계 정리
추가/수정:
- `scripts/Run-CodexLoop.ps1`
- `scripts/Run-Laptop-CodexLoop.ps1`
- `scripts/Run-Desktop-CodexLoop.ps1`

기능:
- domain queue 순환
- 실패 시 같은 domain resume
- gate 통과 시 다음 domain 회전
- JSON report / ledger / state 누적
- shared folder sync 연동

### 7) 공유 폴더 프로토콜 및 sync 스크립트 추가
추가:
- `scripts/Sync-SharedCoordination.ps1`

공유 폴더는 아래만 교환합니다.
- coordination docs
- result docs
- prompt/schema/NLU 자산(노트북 소유분)
- runtime ledger/state

공유 폴더에 source, build, `.git`, world save 를 넣지 않습니다.

### 8) Gradle wrapper 누락 대응
추가:
- `gradle/wrapper/gradle-wrapper.properties`
- `scripts/Bootstrap-GradleWrapper.ps1`

압축본에는 wrapper 가 빠져 있었기 때문에,
Windows 환경에서 wrapper 를 복원할 수 있도록 bootstrap 스크립트를 넣었습니다.

## 아직 남는 외부 작업
### 1) `gradle-wrapper.jar`
현재 컨테이너에서는 외부 네트워크로 jar 를 받아올 수 없어서,
실제 `gradle-wrapper.jar` 다운로드까지는 검증하지 못했습니다.
Windows 환경에서 아래를 먼저 실행하세요.

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\Bootstrap-GradleWrapper.ps1
```

### 2) 실제 Minecraft 안 눈검증
이 저장소는 test/build 만으로는 “진짜 플레이어처럼 보이는가”를 확정할 수 없습니다.
`runClient` 로 직접 확인하는 수동 검증은 계속 필요합니다.

## 지금 기준으로 코드상 큰 부족 영역
1. mining / gather / build / explore 에서 `trigger -> execute -> verify -> truthful report` 가 완전히 닫힌 slice 가 아직 부족함
2. inventory / storage / crafting / farming / animals / trade 가 구조는 있으나 end-to-end gameplay slice 로 덜 닫힘
3. pause / resume / stop / requeue / return-to-owner 류의 task chaining 이 더 단단해져야 함
4. unsupported 로 빠지는 발화(예: 포탈, 표지판, 리드 기반 동물 이동)는 여전히 실제 runtime 공백 신호임

## 지금 당장 권장 시작 방법
### 데스크탑
- `coordination/CURRENT_SLICE.md`
- `.codex/workareas/desktop/DOMAIN_QUEUE.json`
- `03-desktop-start-prompt.txt`

### 노트북
- `coordination/NEXT_SLICE_BUFFER.md`
- `.codex/workareas/laptop/DOMAIN_QUEUE.json`
- `01-laptop-start-prompt.txt`

## 결론
이번 패치로 이 저장소는 최소한 **“두 장비가 서로 다른 기능군을 반복적으로 구현하고, 나중에 Git 으로 병합할 수 있는 운영 상태”** 까지는 정리됐습니다.
이제 남은 것은 프롬프트를 반복하는 것 자체가 아니라,
각 lane 에서 실제 gameplay-visible slice 를 계속 닫아 나가는 것입니다.
