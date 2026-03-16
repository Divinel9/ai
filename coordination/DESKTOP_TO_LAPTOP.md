# DESKTOP_TO_LAPTOP.md

## 이번에 실제로 한 일
- `coordination/LAPTOP_TO_DESKTOP.md` 목표가 비어 있어 이번 사이클 목표를 가장 작은 mining visible slice로 축소했습니다.
- `ActionRegistry.inferDigTaskFromGatherTarget(...)`에 `crafting table/작업대 -> dig crafting table near player` fallback을 추가했습니다.
- `DigController`에 `crafting_table` 전용 terrain match와 self-drop 기준 `crafting_table` inventory target / expected drop key-item 추적을 추가했습니다.
- `ActionRegistryDigFallbackTest`, `DigControllerProgressTest`에 `crafting table` 대상 테스트를 추가했습니다.

## 바뀐 파일 목록
- `src/main/java/dev/aicompanion/mod/action/ActionRegistry.java`
- `src/main/java/dev/aicompanion/mod/build/DigController.java`
- `src/test/java/dev/aicompanion/mod/action/ActionRegistryDigFallbackTest.java`
- `src/test/java/dev/aicompanion/mod/build/DigControllerProgressTest.java`
- `coordination/CURRENT_TARGET.md`
- `coordination/DESKTOP_TO_LAPTOP.md`
- `coordination/MANUAL_TEST_CHECKLIST.md`

## 실행한 테스트 / 빌드 명령
- `$env:GRADLE_USER_HOME='H:\\aipz\\ai\\.gradle-home'; .\\gradlew.bat test --tests dev.aicompanion.mod.action.ActionRegistryDigFallbackTest --tests dev.aicompanion.mod.build.DigControllerProgressTest`
- `$env:GRADLE_USER_HOME='H:\\aipz\\ai\\.gradle-home'; .\\gradlew.bat build`

## 성공 / 실패
- 코드 수정: 성공
- 대상 테스트: 실패
  - `gradle-8.12.1-bin.zip.lck` access denied
- 전체 build: 실패
  - `gradle-8.12.1-bin.zip.lck` access denied

## 남은 blocker
- repo-local Gradle wrapper lock 접근 거부가 계속 재현됩니다.
- 루트 문서 파일 권한 문제로 `PROJECT_STATE.md` 생성/복구와 `PLANS.md`, `STATUS.md` 갱신이 현재 세션에서 막혀 있습니다.

## 다음 사이클에 노트북이 판단해야 할 것
- `crafting table`처럼 self-drop utility block family를 계속 기존 dig path로 붙일지, 아니면 runClient 검증 가능한 기존 slice를 실제 월드 확인으로 우선 전환할지 판단이 필요합니다.
- runClient 수동 검증이 가능해지면 `dig crafting table near player`가 `block.minecraft.crafting_table`을 target으로 잡고 수집 추적이 `crafting_table`로 이어지는지 먼저 확인해야 합니다.
