## 2026-03-16 추가 보고 73

- This desktop cycle stayed inside the mining family and used the third/final confirmation pass on the bounded-inventory-count-search-patience subtopic.
- `DigController` now aligns bounded inventory-count no-target search patience with bounded danger-pause patience after partial progress, so multi-count item-target mining no longer times out sooner in quiet gaps than under nearby danger.
- The same patch improves at least these utterances together:
  - `석탄 3개 캐`
  - `철광석 2개 캐`
  - `글로우스톤 2개 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for bounded inventory-count search patience. This session does not execute or close that step, and this subtopic has now reached its three automatic passes.

## 2026-03-16 추가 보고 72

- This desktop cycle stayed inside the mining family and used the same-stage correction pass on the bounded-inventory-count-search-patience subtopic.
- `DigController` now gives bounded inventory-count mining the longer danger-pause patience path after partial progress, so multi-count item-target mining no longer falls back to the shorter bounded-mining danger abort between already-counted blocks and the next valid target.
- The same patch improves at least these utterances together:
  - `석탄 3개 캐`
  - `철광석 2개 캐`
  - `글로우스톤 2개 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for bounded inventory-count search patience. This session does not execute or close that step.

## 2026-03-16 추가 보고 71

- This desktop cycle stayed inside the mining family and moved to the next broader bottleneck after the initial-danger-safe-inventory-acquisition subtopic reached its three-pass limit.
- `DigController` now gives bounded inventory-count mining the longer no-target search patience path after partial progress, so multi-count item-target mining no longer falls back to the normal single-target timeout between already-counted blocks and the next valid target.
- The same patch improves at least these utterances together:
  - `석탄 3개 캐`
  - `철광석 2개 캐`
  - `글로우스톤 2개 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for bounded inventory-count search patience. This session does not execute or close that step.

## 2026-03-16 추가 보고 70

- This desktop cycle stayed inside the mining family and used the third/final confirmation pass on the initial-danger-safe-inventory-acquisition subtopic.
- `DigController` now gives first-target inventory acquisition the longer no-target search patience path as well as the longer danger-pause path, so item-target mining no longer falls back to the normal 30-tick single-target search timeout before the first source block is locked.
- The same patch improves at least these utterances together:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for initial danger-safe inventory acquisition. This session does not execute or close that step, and this subtopic has now reached its three automatic passes.

## 2026-03-16 추가 보고 69

- This desktop cycle stayed inside the mining family and used the same-stage correction pass on the initial-danger-safe-inventory-acquisition subtopic.
- `DigController` now gives first-target inventory acquisition the longer danger-pause patience path, so item-target mining no longer aborts on the old short single-target timer while danger is still blocking the first target lock.
- The same patch improves at least these utterances together:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for initial danger-safe inventory acquisition. This session does not execute or close that step.

## 2026-03-16 추가 보고 68

- This desktop cycle stayed inside the mining family and moved to the next broader bottleneck after the outstanding-inventory-retry-patience subtopic reached its three-pass limit.
- `DigController` now treats initial inventory-target acquisition as active danger work, so item-target mining pauses under nearby danger even before the first source block is locked.
- The same patch improves at least these utterances together:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for initial danger-safe inventory acquisition. This session does not execute or close that step.

## 2026-03-16 추가 보고 67

- This desktop cycle stayed inside the mining family and moved to the next broader bottleneck after the danger-safe deictic-locality subtopic reached its three-pass limit.
- `DigController` now preserves the pointed block's material during danger-interrupted generic deictic fallback, so generic deictic mining keeps both location and material identity after the exact anchor is skipped.
- The same patch improves at least these utterances together:
  - `거기 블록 하나 캐`
  - `앞에 있는 블록 하나 깨`
  - `break that block`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for deictic material-retention behavior. This session does not execute or close that step.

## 2026-03-16 추가 보고 66

- This desktop cycle stayed inside the mining family and used the third/final confirmation pass on the danger-safe deictic-locality subtopic.
- `DigController` now uses the terrain anchor as the reference position for danger-interrupted deictic resume/frontier selection, so locality stays centered on the pointed spot through the whole post-danger fallback chain.
- The same patch improves at least these utterances together:
  - `거기 블록 하나 캐`
  - `앞에 있는 철광석 하나 캐`
  - `저 레드스톤 두 개 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for danger-safe deictic locality behavior. This session does not execute or close that step, and this subtopic has reached its three automatic passes.

## 2026-03-16 추가 보고 65

- This desktop cycle stayed inside the mining family and used the same-stage correction pass on the new danger-safe deictic-locality subtopic.
- `DigController` now strengthens terrain-anchor locality scoring during danger-interrupted deictic fallback, so the pointed area is no longer just another search origin but the actual preferred locality for safe alternatives.
- The same patch improves at least these utterances together:
  - `거기 블록 하나 캐`
  - `앞에 있는 철광석 하나 캐`
  - `저 레드스톤 두 개 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for danger-safe deictic locality behavior. This session does not execute or close that step.

## 2026-03-16 추가 보고 64

- This desktop cycle stayed inside the mining family and moved to the next broader bottleneck after the danger-safe deictic-anchor subtopic reached its three-pass limit.
- `DigController` now keeps the original terrain anchor as a generic search origin during danger-interrupted deictic fallback, so deictic mining stays centered on the pointed location even when the exact anchor is unsafe.
- The same patch improves at least these utterances together:
  - `거기 블록 하나 캐`
  - `앞에 있는 철광석 하나 캐`
  - `저 레드스톤 두 개 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for danger-safe deictic locality behavior. This session does not execute or close that step.

## 2026-03-16 추가 보고 63

- This desktop cycle stayed inside the mining family and used the third/final confirmation pass on the danger-safe deictic-anchor subtopic.
- `DigController` now remembers danger-interrupted deictic anchor resume across the short state gap where target/evidence may already be cleared, so the same nearby-danger rule still applies on the next retarget.
- The same patch improves at least these utterances together:
  - `거기 블록 하나 캐`
  - `앞에 있는 철광석 하나 캐`
  - `저 레드스톤 두 개 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for danger-safe deictic anchor behavior. This session does not execute or close that step, and this subtopic has reached its three automatic passes.

## 2026-03-16 추가 보고 62

- This desktop cycle stayed inside the mining family and used the same-stage correction pass on the danger-safe deictic-anchor subtopic.
- `DigController` now widens deictic danger-resume context beyond verified dig progress, so anchor reuse still respects nearby danger after target lock or blocked-target evidence even before the first verified break.
- The same patch improves at least these utterances together:
  - `거기 블록 하나 캐`
  - `앞에 있는 철광석 하나 캐`
  - `저 레드스톤 두 개 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for danger-safe deictic anchor behavior. This session does not execute or close that step.

## 2026-03-16 추가 보고 61

- This desktop cycle stayed inside the mining family and moved to the next broader bottleneck after the danger-safe bounded-resume subtopic reached its three-pass limit.
- `DigController` now extends the same danger guard into deictic anchor reuse, so interrupted anchor-driven mining cannot bypass the nearby-danger rule through the anchor path.
- The same patch improves at least these utterances together:
  - `거기 블록 하나 캐`
  - `앞에 있는 철광석 하나 캐`
  - `저 레드스톤 두 개 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for danger-safe deictic anchor behavior. This session does not execute or close that step.

## 2026-03-16 추가 보고 60

- This desktop cycle stayed inside the mining family and used the third/final confirmation pass on the danger-safe bounded-resume subtopic.
- `DigController` now extends the same hard danger guard into broad generic fallback, so danger-interrupted mining no longer skips risky saved/local continuation only to re-enter the same branch through the normal exposed-target search.
- The same patch improves at least these utterances together:
  - `돌 3개 캐`
  - `철광석 2개 캐`
  - `레드스톤 2개 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for danger-safe bounded-mining resume behavior. This session does not execute or close that step, and this subtopic has reached its three automatic passes.

## 2026-03-16 추가 보고 59

- This desktop cycle stayed inside the mining family and used the same-stage correction pass on the new danger-safe bounded-resume subtopic.
- `DigController` now extends the same hard danger guard into adjacent-vein and nearby-cluster continuation fallback, so skipping a risky saved resume target no longer leaks straight back into the same branch through the next local continuation step.
- The same patch improves at least these utterances together:
  - `돌 3개 캐`
  - `철광석 2개 캐`
  - `레드스톤 2개 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for danger-safe bounded-mining resume behavior. This session does not execute or close that step.

## 2026-03-16 추가 보고 58

- This desktop cycle stayed inside the mining family and moved to the next broader bounded-mining bottleneck after the previous completion topic hit its three-pass limit.
- `DigController` now hard-rejects saved resume targets and queued vein-frontier candidates when they would send danger-interrupted mining back toward a nearby danger source while also moving closer to it.
- The same patch improves at least these utterances together:
  - `돌 3개 캐`
  - `철광석 2개 캐`
  - `레드스톤 2개 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for danger-safe bounded-mining resume behavior. This session does not execute or close that step.

## 2026-03-15 추가 보고 8

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now measures bounded dig progress in verified broken-block count, so mining requests stay in the same unit the player used.
- The same patch improves at least these utterances together:
  - `돌 3개 캐`
  - `철광석 두 개 캐`
  - `레드스톤 두 개 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for block-count progress truthfulness before the desktop lane can rotate.

## 2026-03-15 추가 보고 7

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now normalizes multi-drop ore progress to requested ore-block count, so redstone/lapis mining no longer treats one block's drops as several requested units.
- The same patch improves at least these utterances together:
  - `레드스톤 두 개 캐`
  - `레드스톤 세 개 캐`
  - `청금석 두 개 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for multi-drop ore count truthfulness before the desktop lane can rotate.

## 2026-03-15 추가 보고 6

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now aligns requested-count completion with verified block removal as well as inventory pickup, so bounded mining stops selecting new targets once the player-visible count is already satisfied.
- The same patch improves at least these utterances together:
  - `돌 3개 캐`
  - `철광석 두 개 캐`
  - `저 블록 세 개 깨`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for requested-count stop alignment before the desktop lane can rotate.

## 2026-03-15 추가 보고 5

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now preserves verified block-removal progress across interruption paths, so bounded mining no longer depends only on inventory pickup before it can stop truthfully.
- The same patch improves at least these utterances together:
  - `돌 3개 캐`
  - `철광석 두 개 캐`
  - `저 블록 세 개 깨`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for interrupted bounded digs before the desktop lane can rotate.

## 2026-03-15 추가 보고 4

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `KoreanIntentHeuristics` now routes explicit mining utterances into `DIG_TERRAIN` on the fallback path, with bounded count extraction and shared terrain-task normalization.
- The same patch improves at least these utterances together:
  - `돌 3개 캐`
  - `철광석 두 개 캐`
  - `저 블록 세 개 깨`
  - `break four blocks there`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for these bounded fallback utterances before the desktop lane can rotate.

## 2026-03-15 추가 보고 3

- This desktop cycle stayed inside the mining family again and fixed a bounded-request bottleneck instead of rotating early.
- `ActionRegistry` now recovers missing dig count from the original utterance before arming `DIG_TERRAIN`, so bounded mining requests no longer collapse to the runtime default of `1` whenever planner slots omit `item_count`.
- The same patch improves at least these utterances together:
  - `돌 3개 캐`
  - `철광석 두 개 캐`
  - `저 블록 세 개 깨`
  - `break four blocks there`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for the new bounded-count utterances before the desktop lane can rotate.

# FINAL_REPORT.md

## 2026-03-15 추가 보고 2

- 이번 desktop cycle은 mining family를 유지하고 `deictic terrain anchor`를 실제 runtime 경로에 연결했다.
- 플레이어가 가리키며 말하는 발화:
  - "거기 블록 하나만 캐"
  - "이 앞에 있는 블록 깨"
  - "저 블록 하나 캐"
  가 이제 generic 주변 탐색으로 흩어지지 않고 `player look -> terrain anchor -> DigController anchored target` 경로를 탄다.
- 구현 포인트:
  - `ActionRegistry`가 owner raycast로 terrain anchor를 잡는다.
  - `CompanionBehaviorSettings`와 `CompanionEntity`가 그 anchor를 carryover/serialization 동안 유지한다.
  - `DigController`가 anchored block을 generic search보다 먼저 집는다.
- 검증:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`

## 2026-03-15 추가 보고

- `DigController`의 runtime dig gate를 넓혀 explicit terrain block mining 요청이 실제 target selection / break / verify 경로까지 내려가도록 수정했다.
- `matchesTerrainKeyForTask(...)`를 normalized block path 기준으로 바꿔 `mine stone near player`가 `redstone_ore`로 새는 substring 오탐을 막았다.
- 이번 채굴 사이클로 같이 좋아진 대표 발화:
  - "흑암석 하나 캐"
  - "현무암 하나 캐"
  - "엔드스톤 하나 캐"
  - "돌 하나 캐"
- 검증:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- 남은 채굴 blocker:
  - sandbox에서는 `runClient` GUI 수동 검증을 직접 못 하고, obsidian 같은 high-tier block은 추후 tool-tier truthfulness 보강이 필요하다.

## 1. 이번 실행에서 실제 구현한 것

- OpenAI 연결이 실제로 살아 있음을 로그로 확인했다.
- OpenAI 응답이 단순 대화형(`FREEFORM_CONVERSATION + CHAT`)으로만 떨어질 때는 휴리스틱/룰 기반으로 자동 강등해서 실제 executor 로 보내도록 수정했다.
- LLM 출력 파서를 구조화된 `speech / intent / plan / confidence / brief_reason` 계약으로 정리했다.
- `DIG_TERRAIN` 의도와 최소 지형 정리 executor 를 추가했다.
- 텍스트와 음성 전사가 같은 runtime/brain/executor 경로를 공유하도록 유지했다.
- build / gather / combat / dig 경로에 실행기 dispatch/result 로그를 넣었다.
- 최근 응답을 설정 상태에 저장해서 완전히 같은 문장이 반복될 때 덜 반복되게 보정했다.

## 2. 지금 존재하는 end-to-end 경로

- 텍스트:
  - player message
  - `DialogueChatRouter`
  - `CompanionInteractionRuntime`
  - `AsyncDialogueOrchestrator`
  - `OpenAiDialogueModelClient` 또는 heuristic/rule fallback
  - `DialogueIntent` / `DialoguePlanStep`
  - `DialogueIntentExecutor`
  - `CompanionBrain`
  - `CombatController` / `GatherController` / `BuildController` / `DigController`

- 음성:
  - microphone/STT provider 자리
  - `RoutedVoiceSystem`
  - transcript
  - 같은 `CompanionInteractionRuntime`
  - 같은 interpreter / intent / executor / controller 경로
  - response
  - optional TTS provider / playback 자리

## 3. voice 와 text 가 같은 brain 을 공유하는가

- 예.
- 둘 다 같은 `CompanionInteractionRuntime` 으로 들어가고, 같은 `DialogueIntentExecutor`, 같은 `CompanionBrain`, 같은 controller 들을 사용한다.

## 4. 아직 남은 미완료 항목

- 실제 마이크 캡처와 클라이언트 오디오 업로드
- 실제 STT 공급자 연결
- 실제 TTS / 위치 기반 재생 연결
- 더 넓은 executor 범위: 정밀 채굴, 더 복잡한 건축, 제작 지원
- 실제 보이는 GUI 세션에서의 상호작용 검증 자동화

## 5. 이번에 바뀐 정확한 파일

- `prompts/companion_system_prompt.txt`
- `prompts/output_schema.json`
- `src/main/java/dev/aicompanion/mod/behavior/CompanionDirective.java`
- `src/main/java/dev/aicompanion/mod/behavior/CompanionBehaviorSettings.java`
- `src/main/java/dev/aicompanion/mod/entity/CompanionEntity.java`
- `src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java`
- `src/main/java/dev/aicompanion/mod/build/DigController.java`
- `src/main/java/dev/aicompanion/mod/build/BuildController.java`
- `src/main/java/dev/aicompanion/mod/gather/GatherController.java`
- `src/main/java/dev/aicompanion/mod/combat/CombatController.java`
- `src/main/java/dev/aicompanion/mod/dialogue/DialogueIntentType.java`
- `src/main/java/dev/aicompanion/mod/dialogue/DialogueIntent.java`
- `src/main/java/dev/aicompanion/mod/dialogue/DialoguePlanStep.java`
- `src/main/java/dev/aicompanion/mod/dialogue/DialogueStateUpdater.java`
- `src/main/java/dev/aicompanion/mod/dialogue/DialogueIntentExecutor.java`
- `src/main/java/dev/aicompanion/mod/dialogue/NaturalLanguageInterpreter.java`
- `src/main/java/dev/aicompanion/mod/dialogue/KoreanTextNormalizer.java`
- `src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java`
- `src/main/java/dev/aicompanion/mod/dialogue/RuleBasedDialogueInterpreter.java`
- `src/main/java/dev/aicompanion/mod/dialogue/OpenAiDialogueModelClient.java`
- `src/main/java/dev/aicompanion/mod/dialogue/AsyncDialogueOrchestrator.java`
- `src/main/java/dev/aicompanion/mod/dialogue/DynamicResponseGenerationAdapter.java`
- `src/main/java/dev/aicompanion/mod/dialogue/LlmRuntimeDiagnostics.java`
- `src/test/java/dev/aicompanion/mod/dialogue/OpenAiDialogueModelClientTest.java`
- `PROJECT_STATE.md`
- `FINAL_REPORT.md`
- `REMAINING_FIXES.md`

## 6. 다음에 할 일, 순서대로

1. 실제 클라이언트 마이크 캡처 경로를 추가한다.
2. STT provider 를 붙여 `audio -> transcript -> same runtime` 을 실사용 경로로 만든다.
3. TTS/provider playback 을 붙여 음성 출력도 실제화한다.
4. executor 범위를 넓혀 더 많은 자연어 요청을 월드 액션으로 연결한다.
5. visible client 세션에서 summon -> text -> voice -> executor 결과를 검증한다.

## 빌드 결과

- `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-user-home .\gradlew.bat build` 통과
## 2026-03-10 추가 보고

- OpenAI 런타임 기본 요청을 Responses API로 전환했다.
- `text.format` + JSON schema 기반 structured outputs로 intent/plan 출력 제약을 강화했다.
- 응답 파서는 신/구 envelope를 모두 읽도록 유지했다.
- `companion_system_prompt.txt` 의 intent 목록에 `dig` 를 명시했다.
- `OpenAiDialogueModelClientTest` 에 Responses API 응답 파싱 테스트를 추가했고 `test build` 가 통과했다.
## 2026-03-10 음성 추가 보고

- `OpenAiSpeechToTextProvider`, `OpenAiTextToSpeechProvider` 로 실제 OpenAI 음성 provider를 붙였다.
- 클라이언트는 `V` 로 녹음 시작/전송, `P` 로 전사 문장 입력이 가능하다.
- 서버는 C2S payload를 받아 전사/라우팅하고, reply TTS는 S2C payload로 클라이언트 재생까지 연결된다.
- 따라서 음성과 텍스트는 같은 `CompanionInteractionRuntime` / intent / executor 경로를 공유한다.
- `test build` 통과, `runClient` 기동 로그 확인 완료.
## 2026-03-15 추가 보고 9

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now enforces pickaxe tier truthfulness for high-tier targets, and `InventoryController` can auto-equip the weakest qualifying pickaxe from inventory before the dig starts.
- The same patch improves at least these utterances together:
  - `흑요석 하나 캐`
  - `울고 있는 흑요석 하나 캐`
  - `다이아 블록 하나 캐`
  - `에메랄드 블록 하나 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for high-tier tool truthfulness before the desktop lane can rotate.
## 2026-03-15 추가 보고 10

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now maps intermediate mineral targets to real stone-tier and iron-tier pickaxe requirements instead of letting them fall back to the old tier-1 default.
- The same patch improves at least these utterances together:
  - `철광석 하나 캐`
  - `구리광석 하나 캐`
  - `금광석 하나 캐`
  - `금 블록 하나 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for intermediate mineral tool-tier truthfulness before the desktop lane can rotate.
## 2026-03-15 추가 보고 11

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now distinguishes preferred tools from actually required tools, so hand-breakable terrain no longer aborts before target selection just because a shovel is missing.
- The same patch improves at least these utterances together:
  - `흙 하나 캐`
  - `모래 하나 캐`
  - `잔디 블록 하나 깨`
  - `여기 평탄화해`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for preferred-vs-required tool truthfulness before the desktop lane can rotate.
## 2026-03-15 추가 보고 12

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now delays tool auto-equip until a real target block is selected, so shovel-preferred terrain no longer swaps equipment from task text alone.
- The same patch improves at least these utterances together:
  - `흙 하나 캐`
  - `모래 하나 캐`
  - `잔디 블록 하나 깨`
  - `여기 평탄화해`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for target-state tool equip timing before the desktop lane can rotate.
## 2026-03-15 추가 보고 13

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now filters target candidates by actually available tools, so mixed mineral areas no longer select impossible blocks only to fail on the next tick.
- The same patch improves at least these utterances together:
  - `철광석 하나 캐`
  - `구리광석 하나 캐`
  - `금광석 하나 캐`
  - `다이아 블록 하나 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for tool-aware target selection before the desktop lane can rotate.
## 2026-03-15 추가 보고 18

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now requeues reopened area columns back into the worklist instead of only biasing them for future selection.
- The same patch improves at least these utterances together:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for reopened area-column retry behavior before the desktop lane can rotate.

## 2026-03-15 추가 보고 17

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now scales blocked-cell reopen patience by area footprint size instead of using one fixed wait window for every area dig.
- The same patch improves at least these utterances together:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for footprint-scaled blocked-cell patience before the desktop lane can rotate.

## 2026-03-15 추가 보고 16

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now gives area-dig search longer patience while blocked cells cool down, instead of aborting the whole footprint on the old generic timeout.
- The same patch improves at least these utterances together:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for blocked-cell reopen behavior before the desktop lane can rotate.

## 2026-03-15 추가 보고 15

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now stops area dig immediately with a truthful partial result once only tool-blocked remainder blocks are left in the requested footprint.
- The same patch improves at least these utterances together:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for mixed area footprints before the desktop lane can rotate.

## 2026-03-15 추가 보고 14

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now makes area dig and flatten target selection tool-aware, so mixed footprints prefer blocks the current tool path can actually clear before falling back to impossible targets.
- The same patch improves at least these utterances together:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for mixed area footprints before the desktop lane can rotate.
## 2026-03-15 추가 보고 19

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now retains blocked pending area-frontier columns so temporarily blocked cells remain on the fast retry queue instead of falling out of frontier retry.
- The same patch improves at least these utterances together:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for blocked frontier retry behavior before the desktop lane can rotate.
## 2026-03-15 추가 보고 20

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now moves reopened area-frontier columns to the front of the pending retry queue so blocked cells that reopen are retried promptly rather than waiting behind older pending work.
- The same patch improves at least these utterances together:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for reopened frontier retry priority before the desktop lane can rotate.
## 2026-03-15 추가 보고 21

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now keeps newly discovered area-frontier columns when the pending queue is saturated, instead of dropping the newest frontier work and circling on older stale entries.
- The same patch improves at least these utterances together:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for pending-frontier saturation behavior before the desktop lane can rotate.
## 2026-03-15 추가 보고 22

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now lets reopened pending frontier cells preempt a different active area column, so blocked cells that reopen are retried immediately instead of waiting behind stale active-column commitment.
- The same patch improves at least these utterances together:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for reopened-frontier active-column preemption before the desktop lane can rotate.
## 2026-03-15 추가 보고 23

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now moves reopened area columns to the front of the area worklist, so reopen retry stays immediate even when selection runs through worklist rather than pending frontier.
- The same patch improves at least these utterances together:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for reopened-worklist retry priority before the desktop lane can rotate.
## 2026-03-15 異붽? 蹂닿퀬 24

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now resumes progressed area columns below the deepest verified Y first, so area retry continues the open cut instead of reselecting shallower exposed blocks from the top.
- The same patch improves at least these utterances together:
  - `?ш린 3x3 ??`
  - `?ш린 ?됲깂?뷀빐`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for resumed area-column depth continuity before the desktop lane can rotate.
## 2026-03-15 Mining Area-Column Progress Resume Order Milestone

- Re-centered the desktop cycle on the same mining slice again: area-footprint retry order was stronger already, but a resumed column still scanned from the surface and could visibly bounce back upward instead of continuing the deeper cut it had already verified.
- This changes live behavior in a player-testable way:
  - `?�기 3x3 ??`, `?�기 ?�탄?�해`, and `dig 7x7 area here` now continue below the deepest verified block in a retried column before falling back to shallower exposed blocks,
  - reopened or retained area columns therefore preserve vertical progress continuity instead of looking like they restarted the same column from the top,
  - mixed area footprints keep the same retry-priority wins from earlier cycles while making the resumed dig motion look consistent with actual verified progress.
- Wired the loop through progress-aware column search:
  - `DigController.findAreaDigTargetForColumn(...)` now consults `areaColumnDeepestVerifiedY` when ordering Y-level search inside a column,
  - the new `preferredAreaColumnSearchOrder(...)` helper makes deeper-than-verified continuation the first search band and only falls back to shallow Y afterward,
  - `DigControllerProgressTest` now locks that resumed search order to a deeper-first pattern.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification before the desktop lane can rotate, especially for area footprints where resumed columns should continue downward before retrying shallower exposed terrain.
## 2026-03-15 cycle 25

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now prefers already-progressed columns when choosing from `areaColumnWorklist`, so worklist-driven area retry no longer drifts to a fresh queued column before finishing an opened one.
- The same patch improves at least these utterances together:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for worklist-driven progress continuity before the desktop lane can rotate.
## 2026-03-15 cycle 26

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now prefers already-progressed columns when choosing from `pendingAreaColumns`, so pending-frontier area retry no longer drifts to a fresher queued column before finishing an opened one.
- The same patch improves at least these utterances together:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for pending-frontier progress continuity before the desktop lane can rotate.
## 2026-03-15 cycle 27

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now lets a fresher active area column yield to a queued column with deeper verified progress, so area retry no longer stays glued to the active column when stronger continuity exists elsewhere in queue.
- The same patch improves at least these utterances together:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for active-column progress preemption before the desktop lane can rotate.
## 2026-03-15 cycle 28

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now lets broad full-scan area fallback prefer a column with deeper verified progress, so area retry no longer drifts to a fresher nearby column when queue-driven paths are empty.
- The same patch improves at least these utterances together:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for broad-scan progress preemption before the desktop lane can rotate.
## 2026-03-15 cycle 29

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now keeps broad full-scan progress preemption behind an attemptability guard, so a deeper impossible column cannot beat a reachable fresh one on mixed area terrain.
- The same patch improves at least these utterances together:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for broad-scan reachability guard behavior before the desktop lane can rotate.
## 2026-03-15 cycle 30

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now keeps active-column preemption behind real attemptability checks, so a deeper impossible queued column cannot beat a reachable active one.
- The same patch improves at least these utterances together:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for active-column attemptability guard behavior before the desktop lane can rotate.
## 2026-03-15 cycle 31

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now scans the full pending queue for reopened columns, so a reopened pending retry can preempt stale queue order even when the reopened column is not at the head.
- The same patch improves at least these utterances together:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for reopened pending scan breadth before the desktop lane can rotate.
## 2026-03-15 cycle 32

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now carries the exact reopened pending key into pending selection, so reopened retry no longer degrades into a generic pending-column pick.
- The same patch improves at least these utterances together:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for reopened pending selection priority before the desktop lane can rotate.

## 2026-03-15 additional report 33

- This desktop cycle stayed in the mining family and closed one more area-dig retry bottleneck.
- Player-visible change:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now go back to the specific reopened worklist cut instead of merely selecting some other progressed worklist column.
- Implementation:
  - added `DigController.prioritizedWorklistAreaColumn(...)`
  - threaded the exact reopened key into `consumeAreaColumnWorklist(...)`
  - added reopened-worklist detection and priority regressions in `DigControllerToolSelectionTest`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - `runClient` manual verification is still required for reopened worklist selection specificity.


## 2026-03-15 additional report 34

- This desktop cycle stayed in the mining family and closed one more area-dig retry bottleneck.
- Player-visible change:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now let a reopened worklist cut interrupt unrelated active-column work instead of waiting behind stale commitment.
- Implementation:
  - added reopened-worklist-vs-active preemption ahead of the active-column branch in `DigController.findAreaDigTarget(...)`
  - added `DigController.shouldPrioritizeReopenedWorklistAreaColumn(...)`
  - added regression coverage in `DigControllerToolSelectionTest`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - `runClient` manual verification is still required for reopened worklist active-column preemption.


## 2026-03-15 additional report 35

- This desktop cycle stayed in the mining family and closed one more area-dig continuity bottleneck.
- Player-visible change:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now return to reopened blocked cuts without silently dropping the interrupted active cut from later retry.
- Implementation:
  - added displaced-active requeue during `DigController` active-column replacement
  - reused the existing worklist instead of creating a new retry structure
  - added displaced-active retention regression coverage in `DigControllerToolSelectionTest`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - `runClient` manual verification is still required for reopened-worklist interruption with displaced-active retention.


## 2026-03-15 additional report 36

- This desktop cycle stayed in the mining family and corrected one more area-dig continuity edge.
- Player-visible change:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now keep reopened-worklist interruption continuity without recycling already exhausted active cuts back into retry.
- Implementation:
  - separated exhausted-active clear from displaced-active retention in `DigController`
  - kept the earlier displaced-active requeue behavior only on true replacement/interruption paths
  - added exhausted-active clear regression coverage in `DigControllerToolSelectionTest`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - `runClient` manual verification is still required for reopened-worklist continuity without exhausted-column recycling.


## 2026-03-15 additional report 37

- This desktop cycle stayed in the mining family and corrected one more area-dig continuity edge.
- Player-visible change:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now keep retry-worthy active cuts queued while letting exhausted active cuts disappear cleanly from later retry.
- Implementation:
  - split active release into retry-worthy blocked/yielded retention versus exhausted clear in `DigController.findAreaDigTarget(...)`
  - reused the same worklist instead of introducing another retry state structure
  - added matching regressions in `DigControllerToolSelectionTest`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - `runClient` manual verification is still required for active-release retry versus exhausted-clear behavior.

## 2026-03-15 additional report 38

- This desktop cycle stayed in the mining family and closed one more area-dig continuity edge.
- Player-visible change:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now keep a valid active cut alive when queued-progress preemption looks promising but does not actually return a replacement target.
- Implementation:
  - treated active-column yield as provisional in `DigController.findAreaDigTarget(...)`
  - restored yielded active columns back out of the worklist when queued replacement did not materialize
  - added regression coverage in `DigControllerToolSelectionTest`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - `runClient` manual verification is still required for active-yield fallback restore when queued replacement disappears.

## 2026-03-15 additional report 39

- This desktop cycle stayed in the mining family and closed one more area-dig continuity edge.
- Player-visible change:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now hand off a yielded active cut to the exact deeper queued column that caused the yield instead of degrading into generic queue selection.
- Implementation:
  - carried the exact queued-progress winner through `DigController.findAreaDigTarget(...)`
  - kept pending/worklist source identity attached to the same yield decision
  - added regression coverage in `DigControllerToolSelectionTest`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - `runClient` manual verification is still required for exact queued-progress routing after active yield.

## 2026-03-15 additional report 40

- This desktop cycle stayed in the mining family and closed one more area-dig continuity edge.
- Player-visible change:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now either hand off a yielded active cut to the exact deeper queued source or restore active continuity, instead of drifting to another queued column in the same pass.
- Implementation:
  - restricted yielded queued takeover to the exact pending/worklist source inside `DigController.findAreaDigTarget(...)`
  - blocked same-pass generic queue fallback when that exact yielded source vanished
  - added regression coverage in `DigControllerToolSelectionTest`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - `runClient` manual verification is still required for no-drift exact yielded-source handoff.

## 2026-03-15 additional report 41

- This desktop cycle stayed in the mining family and closed one more area-dig continuity edge.
- Player-visible change:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now keep an unresolved exact yielded source alive for later retry instead of dropping it from queue state on the same handoff pass.
- Implementation:
  - retained unresolved exact yielded sources in pending/worklist selection inside `DigController`
  - avoided marking that exact prioritized source completed when it failed only for the current pass
  - added regression coverage in `DigControllerToolSelectionTest`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - `runClient` manual verification is still required for unresolved exact yielded-source retention.

## 2026-03-15 additional report 42

- This desktop cycle stayed in the mining family and closed one more area-dig continuity edge.
- Player-visible change:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now keep a deferred exact yielded source near the front of retry instead of preserving it only to let stale queued work go first.
- Implementation:
  - front-loaded retained exact yielded sources in `DigController` pending/worklist retry paths
  - kept the same deferred takeover cut both alive and high-priority
  - added regression coverage in `DigControllerToolSelectionTest`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - `runClient` manual verification is still required for front-loaded retry of deferred exact yielded sources.

## 2026-03-15 additional report 43

- This desktop cycle stayed in the mining family and closed one more area-dig continuity edge.
- Player-visible change:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now avoid yielding toward deeper stale completed worklist cuts that cannot actually take over.
- Implementation:
  - skipped completed worklist columns during active-yield queued-progress scanning in `DigController`
  - aligned preemption source selection with real worklist eligibility
  - added regression coverage in `DigControllerToolSelectionTest`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - `runClient` manual verification is still required for stale-worklist preemption guard behavior.

## 2026-03-15 additional report 44

- This desktop cycle stayed in the mining family and closed one more area-dig continuity edge.
- Player-visible change:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now bring a temporarily blocked active cut back ahead of older queued work once it can retry.
- Implementation:
  - front-loaded blocked active requeue inside `DigController`
  - left ordinary yield/displacement requeue behavior unchanged
  - added regression coverage in `DigControllerToolSelectionTest`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - `runClient` manual verification is still required for blocked-active retry frontload.

## 2026-03-15 additional report 45

- This desktop cycle stayed in the mining family and closed one more area-dig continuity edge.
- Player-visible change:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now bring a blocked current cut back ahead of stale pending frontier work as well as stale worklist work once retry opens.
- Implementation:
  - front-loaded blocked active continuity into `pendingAreaColumns` as well as `areaColumnWorklist`
  - kept the existing blocked-active worklist frontload intact
  - added regression coverage in `DigControllerToolSelectionTest`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - `runClient` manual verification is still required for blocked-active pending-frontier frontload.

## 2026-03-15 additional report 46

- This desktop cycle stayed in the mining family and closed one more area-dig continuity edge.
- Player-visible change:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now return to a temporarily blocked current cut with exact retry priority instead of only relying on front-loaded queue order while other progressed columns can still outrank it.
- Implementation:
  - stored blocked active continuity as `blockedActiveRetryColumnKey` in `DigController`
  - threaded that retry key through pending/worklist selection via `preferredPrioritizedRetryAreaColumn(...)`
  - added regression coverage in `DigControllerToolSelectionTest`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - `runClient` manual verification is still required for blocked-active exact retry priority.

## 2026-03-15 additional report 47

- This desktop cycle stayed in the mining family and closed one more area-dig continuity edge.
- Player-visible change:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now stop getting stuck behind stale blocked current-cut retry state after that cut is gone, so generic progressed queue work resumes immediately instead of waiting behind a dead exact retry key.
- Implementation:
  - split unresolved prioritized retention so exact yielded sources stay retained while blocked-active retry keys do not
  - cleared stale blocked-active retry priority into same-pass generic pending/worklist fallback in `DigController`
  - added regression coverage in `DigControllerToolSelectionTest`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - `runClient` manual verification is still required for blocked-active stale-retry release.

## 2026-03-15 additional report 48

- This desktop cycle stayed in the mining family and closed one more area-dig continuity edge.
- Player-visible change:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now keep the old blocked current cut available for later queue continuity after its exact retry miss clears, instead of silently losing that cut while generic progressed work resumes.
- Implementation:
  - split unresolved prioritized miss handling so blocked-current retry misses stay queued without the front-loaded exact-priority treatment
  - kept deferred exact yielded-source retention/frontload behavior intact in `DigController`
  - added regression coverage in `DigControllerToolSelectionTest`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - `runClient` manual verification is still required for blocked-retry miss queue retention.

## 2026-03-16 additional report 49

- This desktop cycle stayed in the mining family and closed one more area-dig continuity edge.
- Player-visible change:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now let generic progressed queue work resume without the old blocked current cut immediately reclaiming pending-frontier precedence after exact retry priority clears.
- Implementation:
  - demoted stale blocked-current retry misses out of `pendingAreaColumns` in `DigController`
  - kept the same blocked cut alive on the worklist as ordinary queued continuity
  - added regression coverage in `DigControllerToolSelectionTest`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - `runClient` manual verification is still required for blocked-retry pending demotion.

## 2026-03-16 additional report 50
- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now demotes stale blocked-current retry misses out of worklist-head precedence after exact retry priority and pending-frontier precedence have already been cleared, while still keeping the old blocked cut queued for later continuity.
- The same patch improves at least these utterances together:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for blocked-retry worklist demotion before the desktop lane can rotate.

## 2026-03-16 additional report 51
- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now prevents stale blocked-current retry cleanup from reviving an already completed area column while exact retry priority is being demoted.
- The same patch improves at least these utterances together:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification remains pending for completed blocked-retry cleanup; this session intentionally leaves it open as a recorded blocker.

## 2026-03-16 additional report 52
- This desktop cycle stayed inside the mining family again and fixed the next broader shared bottleneck instead of going deeper into the same blocked-retry loop.
- `DigController` now limits pending drop recovery as a completion gate to mining tasks that actually require carried item recovery, so area dig and flatten can finish from verified footprint removal.
- The same patch improves at least these utterances together:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification remains pending for area-dig completion behavior; this session intentionally leaves it open as a recorded blocker.

## 2026-03-16 additional report 53
- This desktop cycle stayed inside the mining family again and used the same-stage correction pass on area-dig completion.
- `DigController` now finishes area dig and flatten before optional pending drop recovery is attempted once verified completion is already true, including right after the final verified block removal.
- The same patch improves at least these utterances together:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification remains pending for area-dig completion timing; this session intentionally leaves it open as a recorded blocker.

## 2026-03-16 additional report 54
- This desktop cycle stayed inside the mining family again and used the third/final confirmation pass on the same broader area-dig completion topic.
- `DigController` now stops queueing optional pending drop recovery entirely for area dig and flatten, leaving that path only for mining tasks that actually require carried item recovery.
- The same patch improves at least these utterances together:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification remains pending for area-dig completion behavior; this session intentionally leaves it open as a recorded blocker.

## 2026-03-16 additional report 55
- This desktop cycle stayed inside the mining family again and moved to the next broader mining bottleneck after finishing the three-pass area-dig completion subtopic.
- `DigController` now bypasses pending recovery once explicit inventory-target mining has already reached the requested carried count, and it also stops queueing new recovery in that state.
- The same patch improves at least these utterances together:
  - `돌 3개 캐`
  - `철광석 2개 캐`
  - `레드스톤 2개 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification remains pending for bounded mining completion behavior; this session intentionally leaves it open as a recorded blocker.

## 2026-03-16 additional report 56
- This desktop cycle stayed inside the mining family again and used the same-stage correction pass on bounded mining completion after requested carried count is already satisfied.
- `DigController` now also removes stale pending recovery from danger pause/abort once the requested carried count is already met.
- The same patch improves at least these utterances together:
  - `돌 3개 캐`
  - `철광석 2개 캐`
  - `레드스톤 2개 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification remains pending for bounded mining completion behavior; this session intentionally leaves it open as a recorded blocker.

## 2026-03-16 additional report 57
- This desktop cycle stayed inside the mining family again and used the third/final confirmation pass on the bounded mining completion topic after requested carried count is already satisfied.
- `DigController` now clears stale pending recovery queue state outright once explicit inventory-target mining has already reached the requested carried count.
- The same patch improves at least these utterances together:
  - `돌 3개 캐`
  - `철광석 2개 캐`
  - `레드스톤 2개 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification remains pending for bounded mining completion behavior; this session intentionally leaves it open as a recorded blocker.
## 2026-03-16 異붽? 蹂닿퀬 69

- This desktop cycle stayed inside the mining family and moved to the next broader bottleneck after the deictic-material-retention topic reached its three-pass limit.
- `DigController` now remembers the pointed anchor block type across the task, so danger-interrupted deictic retargeting keeps pointed material identity even after the exact pointed block is gone.
- The same patch improves at least these utterances together:
  - `椰꾧퀗由??됰뗀以???롪돌 筌?`
  - `??롫퓠 ??덈뮉 ?됰뗀以???롪돌 繹?`
  - `break that block`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for deictic anchor-material memory behavior. This session does not execute or close that step.

## 2026-03-16 異붽? 蹂닿퀬 68

- This desktop cycle stayed inside the mining family and used the third/final confirmation pass on the deictic-material-retention subtopic.
- `DigController` now preserves the pointed block type during danger-interrupted anchored retarget selection, so the whole post-danger deictic chain keeps both pointed location and pointed material.
- The same patch improves at least these utterances together:
  - `嫄곌린 釉붾줉 ?섎굹 罹?`
  - `?욎뿉 ?덈뒗 釉붾줉 ?섎굹 源?`
  - `break that block`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for deictic material-retention behavior. This session does not execute or close that step, and this subtopic has reached its three automatic passes.
## 2026-03-16 additional report 72

- This desktop cycle stayed inside the mining family and moved to the next broader deictic-mining bottleneck after the remembered-anchor-memory topic reached its three automatic passes.
- `DigController` now keeps deictic anchor identity alive on interrupted generic retarget even when the interruption was not danger-flagged, so retarget still prefers the originally pointed location and block type.
- The same patch improves at least these utterances together:
  - `거기 블록 하나 캐`
  - `앞에 있는 블록 하나 깨`
  - `break that block`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for non-danger deictic retarget continuity. This session does not execute or close that step.

## 2026-03-16 additional report 71

- This desktop cycle stayed inside the mining family and used the third/final confirmation pass on deictic anchor-material memory.
- `DigController` now keeps the first remembered pointed material ahead of later live anchor changes, so deictic retargeting does not flip to a newer block type after the original anchor identity has already been captured.
- The same patch improves at least these utterances together:
  - `癲꾧퀗???㏓뎨???怨?繞???嚥▲굥猷?癲?`
  - `??嚥▲꺆諭?????덉툗 ??怨?繞???嚥▲굥猷?嚥?`
  - `break that block`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for remembered-anchor priority behavior. This session does not execute or close that step, and this subtopic has reached its three automatic passes.

## 2026-03-16 additional report 70

- This desktop cycle stayed inside the mining family and used the same-stage correction pass on deictic anchor-material memory.
- `DigController` now backfills remembered pointed material when the first task-start anchor snapshot is blank, and it keeps that first remembered material instead of overwriting it with later live anchor changes.
- The same patch improves at least these utterances together:
  - `濾곌쑨?쀧뵳???곕?餓???濡る룎 嶺?`
  - `??濡ロ뱺 ???덈츎 ??곕?餓???濡る룎 濚?`
  - `break that block`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for remembered-anchor late-snapshot behavior. This session does not execute or close that step.
## 2026-03-16 additional report 73

- This desktop cycle stayed inside the mining family and used the same-stage correction pass on the non-danger deictic continuity subtopic.
- `DigController` now carries pointed-location and pointed-material scoring into adjacent-vein and nearby-cluster continuation, so local continuation from the last verified break preserves the original deictic identity instead of only the broader retarget stages.
- The same patch improves at least these utterances together:
  - `거기 블록 하나 캐`
  - `앞에 있는 블록 하나 깨`
  - `break that block`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for non-danger deictic local continuation. This session does not execute or close that step.
## 2026-03-16 additional report 74

- This desktop cycle stayed inside the mining family and used the third/final confirmation pass on the non-danger deictic continuity subtopic.
- `DigController` now carries exact pointed-anchor bias into preferred resume, retained frontier, and short local continuation, so interrupted deictic mining can recover the original exact block instead of only a nearby same-material alternative.
- The same patch improves at least these utterances together:
  - `거기 블록 하나 캐`
  - `앞에 있는 블록 하나 깨`
  - `break that block`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for non-danger deictic exact-anchor recovery. This session does not execute or close that step.
## 2026-03-16 additional report 75

- This desktop cycle stayed inside the mining family and started a new broader mining subtopic after non-danger deictic continuity reached its three-pass limit.
- `DigController` now converts stale pending drop recovery into renewed target search for inventory-target mining, so a lost first drop no longer forces an immediate terminal failure if another equivalent block can still satisfy the request.
- The same patch improves at least these utterances together:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for lost-drop retry reacquisition. This session does not execute or close that step.
## 2026-03-16 additional report 76

- This desktop cycle stayed inside the mining family and used the same-stage correction pass on the lost-drop retry reacquisition subtopic.
- `DigController` now keeps single-target inventory mining on the failure path when stale drop recovery and replacement-target search both fail, instead of auto-completing from verified removal alone.
- The same patch improves at least these utterances together:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for lost-drop retry truthfulness. This session does not execute or close that step.
## 2026-03-16 additional report 77

- This desktop cycle stayed inside the mining family and used the third/final confirmation pass on the lost-drop retry reacquisition subtopic.
- `DigController` now keeps inventory-target completion gated on actual recovered item progress even after stale pending recovery is cleared, so replacement-target retry can stay open across ticks.
- The same patch improves at least these utterances together:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for lost-drop retry completion gating. This session does not execute or close that step.
## 2026-03-16 additional report 78

- This desktop cycle stayed inside the mining family and started a new broader mining subtopic after lost-drop retry reached its three-pass limit.
- `DigController` now extends search exhaustion patience while inventory-target mining is retrying to recover a still-missing requested item after verified removal already happened.
- The same patch improves at least these utterances together:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for outstanding-inventory retry patience. This session does not execute or close that step.
## 2026-03-16 additional report 79

- This desktop cycle stayed inside the mining family and used the same-stage correction pass on the outstanding-inventory retry patience subtopic.
- `DigController` now extends danger-pause abort patience as well as no-target search patience while inventory-target retry is still trying to recover a requested item after verified removal already happened.
- The same patch improves at least these utterances together:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for outstanding-inventory danger retry patience. This session does not execute or close that step.
## 2026-03-16 additional report 80

- This desktop cycle stayed inside the mining family and used the third/final confirmation pass on the outstanding-inventory retry patience subtopic.
- `DigController` now treats outstanding inventory retry as active work for danger pause, so replacement-target search does not slip through the `currentTarget == null` gap after the first source block was already consumed.
- The same patch improves at least these utterances together:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for outstanding-inventory danger-gap handling. This session does not execute or close that step.
## 2026-03-16 additional report 87

- This desktop cycle stayed inside the mining family and started a new broader mining subtopic after bounded-inventory-count search patience reached its three-pass limit.
- `DigController` now keeps bounded inventory-target mining on the longer replacement-search path even after requested block-count progress is already satisfied, so multi-count item-target mining does not drop back to the shorter single-target outstanding-retry timeout when the final requested item is still missing.
- The same patch improves at least these utterances together:
  - `?앺깂 3媛?罹?
  - `泥좉킅??2媛?罹?
  - `湲濡쒖슦?ㅽ넠 2媛?罹?
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for bounded inventory outstanding-retry search timing. This session does not execute or close that step, and this new subtopic is currently on pass 1.
## 2026-03-16 additional report 88

- This desktop cycle stayed inside the mining family and used the same-stage correction pass on the bounded-inventory-outstanding-retry-search subtopic.
- `DigController` now keeps bounded inventory-target mining on the same longer danger-pause path that bounded outstanding replacement search already uses after requested block-count progress is already satisfied but the requested inventory amount is still missing.
- The same patch improves at least these utterances together:
  - `??브퉪 3揶?筌?
  - `筌ｌ쥒???2揶?筌?
  - `疫꼲嚥≪뮇???쎈꽑 2揶?筌?
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for bounded inventory outstanding-retry timing. This session does not execute or close that step, and this subtopic is now on pass 2.
## 2026-03-16 additional report 90

- This desktop cycle stayed inside the mining family and moved to the next broader mining bottleneck after the bounded-inventory-outstanding-retry subtopic reached its three-pass limit.
- `DigController` now keeps requested-inventory progress for multi-drop ores on ore-equivalent block count instead of raw item count.
- The same patch improves at least these utterances together:
  - `??ㅻ뱶?ㅽ넠 2媛?罹?
  - `泥?툑?깆꽍 2媛?罹?
  - `? 鍮④컮 寃?2媛?罹?
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for multi-drop requested-count inventory normalization. This session does not execute or close that step, and this subtopic is currently on pass 1.

## 2026-03-16 additional report 89

- This desktop cycle stayed inside the mining family and used the third/final confirmation pass on the bounded-inventory-outstanding-retry-search subtopic.
- `DigController` now keeps stale pending-drop recovery retry on the same requested-inventory-amount criterion that bounded outstanding search, danger pause, and completion already use.
- The same patch improves at least these utterances together:
  - `??釉뚰돦 3??嶺?
  - `嶺뚳퐣伊???2??嶺?
  - `?リ섣??β돦裕????덇퐨 2??嶺?
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for bounded inventory outstanding-retry timing. This session does not execute or close that step, and this subtopic has now reached its three automatic passes.
## 2026-03-16 Additional Report 74

- This desktop cycle stayed inside the mining family and used the same-stage correction pass on the multi-drop requested-count inventory normalization subtopic.
- `DigController` now keeps glowstone and sea lantern on raw requested-inventory counting while aligning pending-drop recovery and stale-retry accounting to a four-unit multi-drop model.
- The same patch improves at least these utterances together:
  - `dig glowstone near player`
  - `dig sea lantern near player`
  - `break that glowing block`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for multi-drop pending-recovery unit alignment. This session does not execute or close that step.
## 2026-03-16 Additional Report 75

- This desktop cycle stayed inside the mining family and used the third/final confirmation pass on the multi-drop requested-count inventory normalization subtopic.
- `DigController` now weights pending-drop resume by remaining multi-drop units, so one glowstone/sea-lantern recovery keeps a longer resume-pickup window than a one-item drop.
- The same patch improves at least these utterances together:
  - `dig glowstone near player`
  - `dig sea lantern near player`
  - `break that glowing block`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for multi-drop pending-recovery resume weighting. This session does not execute or close that step.
## 2026-03-16 Additional Report 76

- This desktop cycle stayed inside the mining family and started a new broader mining subtopic after the multi-drop pending-recovery topic reached its three-pass limit.
- `DigController` now counts mining progress/truthful-stop inventory against exact mined-drop ids, and `InventoryController` exposes exact item-id counting for that runtime path.
- The same patch improves at least these utterances together:
  - `mine redstone ore near player`
  - `mine lapis ore near player`
  - `mine coal ore near player`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for exact mined-drop inventory counting. This session does not execute or close that step.

## 2026-03-16 Additional Report 77

- This desktop cycle stayed inside the mining family and used the second pass on exact mined-drop inventory counting.
- Ore mining inventory targets now align to exact mined-drop ids for iron, copper, gold, and lapis instead of broad aliases, which keeps runtime progress and completion semantics on the same exact item identity.
- The same patch improves at least these utterances together:
  - `mine redstone ore near player`
  - `mine lapis ore near player`
  - `mine iron ore near player`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for exact mined-drop ore inventory targets. This session does not execute or close that step.
## 2026-03-16 Additional Report 80

- This desktop cycle stayed inside the mining family and used the second pass on the origin-anchored pending-drop sensing subtopic.
- Pending-drop recovery now combines origin-based sensing with the same bounded remote-chase window already used by return-to-origin recovery, so mining can still reacquire nearby origin drops without reopening unlimited long-distance pickup pursuit.
- The same patch improves at least these utterances together:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for bounded origin-drop chase. This session does not execute or close that step.

## 2026-03-16 Additional Report 79

- This desktop cycle stayed inside the mining family and started a new broader mining subtopic after exact mined-drop inventory counting completed its three automatic passes.
- Pending-drop recovery now searches around the original break origin as well as the companion, so real dropped items near the break point stay visible to mining recovery even after short movement detours.
- The same patch improves at least these utterances together:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for origin-anchored pending-drop sensing. This session does not execute or close that step.

## 2026-03-16 Additional Report 78

- This desktop cycle stayed inside the mining family and used the final confirmation pass on exact mined-drop inventory counting.
- Ore mining now verifies dropped items with exact item-id matching as well as exact carried-progress counting, so the same exact mined-drop identity survives through progress, recovery, and truthful stop.
- The same patch improves at least these utterances together:
  - `mine redstone ore near player`
  - `mine lapis ore near player`
  - `mine iron ore near player`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for exact mined-drop drop verification. This session does not execute or close that step, and this subtopic has now reached its three automatic passes.
## 2026-03-16 Additional Report 87

- This desktop cycle stayed inside the mining family and used the third/final confirmation pass on the value-aware pending-drop queue trimming subtopic.
- `DigController` now anchors overflow trimming on the strongest connected local pending-drop cohort, so isolated newest weak drops no longer hijack queue retention focus.
- The same patch improves at least these utterances together:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
- Validation:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for cohort-first pending-queue focus. This session does not execute or close that step, and this subtopic has now reached its three automatic passes.

## 2026-03-16 Additional Report 86

- This desktop cycle stayed inside the mining family and used the same-stage correction pass on the value-aware pending-drop queue trimming subtopic.
- `DigController` now scores queue retention from the full bounds of a pending recovery cluster, so edge-adjacent local recovery stays local during overflow trimming.
- The same patch improves at least these utterances together:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
- Validation:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for cluster-bounds queue retention. This session does not execute or close that step, and this subtopic is currently on pass 2.

## 2026-03-16 Additional Report 85

- This desktop cycle stayed inside the mining family and started the broader value-aware pending-drop queue trimming subtopic.
- `DigController` now trims pending-drop queue overflow by retention value, so nearby burst recovery and higher-unit pending drops survive longer than weak distant pickup work.
- The same patch improves at least these utterances together:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
- Validation:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for value-aware pending-drop queue trimming. This session does not execute or close that step, and this subtopic is currently on pass 1.

## 2026-03-16 Additional Report 84

- This desktop cycle stayed inside the mining family and used the third/final confirmation pass on the burst pending-drop cluster retention subtopic.
- `DigController` now stores bounds for merged pending-drop clusters, so later same-drop breaks can keep extending one local recovery cluster from its edge.
- The same patch improves at least these utterances together:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
- Validation:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for edge-extending pending-drop cluster bounds. This session does not execute or close that step, and this subtopic has now reached its three automatic passes.

## 2026-03-16 Additional Report 83

- This desktop cycle stayed inside the mining family and used the same-stage correction pass on the burst pending-drop cluster retention subtopic.
- `DigController` now lets a new bridge drop collapse multiple nearby same-drop pending recovery clusters into one local cluster.
- The same patch improves at least these utterances together:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
- Validation:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for bridged pending-drop cluster merge. This session does not execute or close that step, and this subtopic is currently on pass 2.

## 2026-03-16 Additional Report 82

- This desktop cycle stayed inside the mining family and started the broader burst pending-drop cluster retention subtopic.
- `DigController` now merges adjacent same-drop pending recoveries into one local cluster, so burst mining keeps nearby repeated drop recovery alive longer instead of spending one queue slot per break.
- The same patch improves at least these utterances together:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
- Validation:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for burst pending-drop cluster retention. This session does not execute or close that step, and this subtopic is currently on pass 1.

## 2026-03-16 Additional Report 81

- This desktop cycle stayed inside the mining family and used the third/final confirmation pass on the origin-anchored pending-drop sensing subtopic.
- `DigController` now prefers the matching pending-drop candidate closest to the original break origin, with companion distance only deciding ties.
- The same patch improves at least these utterances together:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for origin-anchored pending-drop candidate priority. This session does not execute or close that step, and this subtopic has now reached its three automatic passes.
## 2026-03-16 Additional Report 89

- This desktop cycle stayed inside the mining family and used the same-stage correction pass on the cluster-bounds pending-drop recovery selection subtopic.
- `DigController` now adds local cluster-strength weighting to pending-drop recovery selection, so a stronger nearby merged cluster can beat a slightly closer weak singleton during visible or resumable pickup recovery.
- The same patch improves at least these utterances together:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
- Validation:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for cluster-strength pending-drop recovery selection. This session does not execute or close that step, and this subtopic is currently on pass 2.

## 2026-03-16 Additional Report 88

- This desktop cycle stayed inside the mining family and started the broader cluster-bounds pending-drop recovery selection subtopic.
- `DigController` now searches, prioritizes, and resumes pending-drop recovery from full merged-cluster bounds instead of queue-head representative-origin order.
- The same patch improves at least these utterances together:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
- Validation:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - deferred manual client verification is still pending for cluster-bounds pending-drop recovery selection. This session does not execute or close that step, and this subtopic is currently on pass 1.
