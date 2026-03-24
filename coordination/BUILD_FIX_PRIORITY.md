# 빌드 수정 최우선 지시

현재 빌드가 깨진 상태입니다. 모든 코덱스는 Phase 37-40 작업 전에
빌드 에러를 먼저 수정하세요.

## 에러 파일 목록

| 파일 | 원인 | 담당 코덱스 |
|------|------|-----------|
| BuildController.java | `getInventoryController()`, `registerChain()`, `setResultSummary()` 없음 | CODEX2 |
| DigController.java | `findBestPickaxeFor()`, `isInventoryPressureRelieved()`, `setBlockedReason()` 없음 | CODEX2 |
| GatherController.java | `resetSearchRadius()`, `clearSearchState()`, `currentGatherRadius` 없음 | CODEX2 |
| AgentContextBuilder.java | `getInventoryController()`, `lastTerminalTask()`, `resultSummary()` 없음 | CODEX3 |
| ObservationReportHandler.java | `getInventoryController()` 없음 | CODEX3 |
| MaterialPalette.java | `autoSelect(CompanionEntity)` → `getInventoryController()` 없음 | CODEX2 |
| PreparedDialogueRequest.java | sealed class permits 에러 | CODEX1 |
| VoiceNoiseFilter.java | `audioMinRmsDb()` 없음 (이미 수정됨) | - |

## 수정 방법

1. 없는 메서드는 **stub으로 추가** (빈 구현이라도 컴파일 통과하게)
2. 또는 **호출하는 코드를 주석 처리**
3. 빌드 통과 확인 후 Phase 37-40 본 작업 시작

## 빌드 명령
```
GRADLE_USER_HOME=/home/hyebi/ai/.gradle-user-home ./gradlew build --no-parallel --no-daemon
```
