# LAPTOP_RESULT

아래 형식으로 **최신 cycle 결과만** 유지합니다.

## 이번 cycle
- 기능군: V8 나머지 게임플레이 001-050
- 플레이어 체감 변화: 직접 해보면 `곡괭이 만들어`, `횃불 16개 만들어`, `철 구워`, `고기 구워`, `검 인챈트해`, `물약 만들어`, `말 타`, `보트 타`, `돌아가자`가 더 이상 status code만 남기지 않고 실제로 주변 작업대를 스캔하고, 화로와 유틸리티 블록까지 걸어가고, `setBlockState`, `spawnEntity`, `startRiding`, `stopRiding`, `startMovingTo`, `swingHand` 같은 MC API 호출을 거친 뒤 다시 스캔하는 루프를 탑니다. [CraftingTaskController.java](/home/hyebi/ai/src/main/java/dev/aicompanion/mod/gather/CraftingTaskController.java), [UtilityTaskController.java](/home/hyebi/ai/src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java), [InventoryController.java](/home/hyebi/ai/src/main/java/dev/aicompanion/mod/gather/InventoryController.java), [KoreanIntentHeuristics.java](/home/hyebi/ai/src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java), [ActionRegistry.java](/home/hyebi/ai/src/main/java/dev/aicompanion/mod/action/ActionRegistry.java) 가 같은 V8 런타임 표면을 탑니다.
- 같이 좋아진 발화 3개 이상:
  - `곡괭이 만들어`
  - `횃불 16개 만들어`
  - `뭐 만들 수 있어`
  - `철 구워`
  - `고기 구워`
  - `검 인챈트해`
  - `물약 만들어`
  - `말 타`
  - `보트 타`
  - `돌아가자`
- 공통 병목: 제작·제련·유틸리티 액션은 이미 intent 와 status 표면은 있었지만, 실제 행동 루프가 `재료 확인`, `작업대/화로/유틸리티 블록 탐색`, `해당 블록까지 이동`, `실제 상호작용`, `결과 확인`, `부분 완료/재시도`, `탑승·포탈 후 후속 스캔`으로 이어지지 못하고 중간에서 끊겨 있었습니다. 이번 cycle 에서는 `KoreanIntentHeuristics -> ActionRegistry -> CRAFTING_ASSIST/utility runtime -> MC API 호출 -> memory/report` 경로를 한 런타임으로 묶고, 대량 제작/부분 완료, 화로 제련 연속 처리, 인챈트·양조·수리·숫돌·석재절단기 상호작용, 말·보트 탑승과 조향, 네더/엔드/귀환 포탈 진입과 도착 안전 확인이 같은 `scan -> move -> act -> rescan` 루프를 공유하게 만들었습니다.
- 실행한 테스트:
  - 보조 확인: `git diff --check -- src/main/java/dev/aicompanion/mod/gather/CraftingTaskController.java src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java src/main/java/dev/aicompanion/mod/gather/InventoryController.java src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java src/main/java/dev/aicompanion/mod/dialogue/RegistryLexicon.java src/main/java/dev/aicompanion/mod/action/ActionRegistry.java src/main/resources/assets/ai-companion/responses.json coordination/MEGA_CODEX2_V8_MASTERPLAN.md coordination/LAPTOP_RESULT.md`
  - 보조 확인: `python3 -m json.tool src/main/resources/assets/ai-companion/responses.json`
  - 보조 확인: `rg -c '^### \\[x\\]' coordination/MEGA_CODEX2_V8_MASTERPLAN.md`
  - Gradle build/test 는 현재 작업 지시대로 시도하지 않았다.
- 전체 build:
  - 시도하지 않음
  - 이유: 현재 작업 지시에서 Gradle 실행 금지
- 문서 갱신:
  - `coordination/LAPTOP_RESULT.md`
  - `coordination/MEGA_CODEX2_V8_MASTERPLAN.md`
