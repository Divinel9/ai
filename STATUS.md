## 2026-03-16 Desktop Update: Mining Cluster-Strength Pending-Drop Recovery Selection

- Desktop stayed on the mining family and used the same-stage correction pass on the cluster-bounds pending-drop recovery selection subtopic.
- `DigController` now weights pending-drop recovery selection by local cluster strength as well as cluster bounds, so visible and resumable pickup recovery no longer overvalue a slightly closer weak singleton over a stronger nearby merged cluster.
- Player-visible effect:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
  now keep pickup recovery attached to the stronger nearby merged drop cluster when several pending clusters are visible at once, instead of drifting to a slightly closer but weaker singleton recovery.
- The remaining mining blocker for this session is deferred manual client verification of cluster-strength pending-drop recovery selection. This subtopic is now on pass 2, so only one final confirmation pass remains before it returns to broader review.

## 2026-03-16 Desktop Update: Mining Cluster-Bounds Pending-Drop Recovery Selection

- Desktop stayed on the mining family and moved to the next broader bottleneck after the value-aware pending-drop queue trimming subtopic reached its three-pass limit.
- `DigController` now selects pending-drop recovery from full cluster bounds instead of queue-head representative-origin order.
- Player-visible effect:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
  now keep local burst-mining pickup continuity alive even when an older pending entry sits at queue head or a merged cluster's remembered origin drifts inward.
- The remaining mining blocker for this session is deferred manual client verification of cluster-bounds pending-drop recovery selection. This new subtopic is on pass 1 and allows only one same-stage correction plus one final confirmation before it returns to broader review.

## 2026-03-16 Desktop Update: Mining Exact Mined-Drop Inventory Counting

- Desktop stayed on the mining family and moved to the next broader bottleneck after the multi-drop pending-recovery subtopic reached its three-pass limit.
- `DigController` now counts requested mining inventory against exact mined-drop ids instead of broad substring inventory targets.
- Player-visible effect:
  - `mine redstone ore near player`
  - `mine lapis ore near player`
  - `mine coal ore near player`
  now no longer let compressed block forms satisfy ore/dust mining progress just because their item ids contain the same substring.
- The remaining mining blocker for this session is deferred manual client verification of exact mined-drop inventory counting. This new subtopic is on pass 1 and allows only one same-stage correction plus one final confirmation before it returns to broader review.

## 2026-03-16 Desktop Update: Mining Multi-Drop Pending-Recovery Resume Weight

- Desktop stayed on the mining family and used the third/final confirmation pass on the multi-drop requested-count inventory normalization subtopic.
- `DigController` now keeps multi-drop pending recovery alive on a longer resume-pickup window when one queue entry still represents several missing dust/crystal units.
- Player-visible effect:
  - `dig glowstone near player`
  - `dig sea lantern near player`
  - `break that glowing block`
  now keep returning to the same dropped glowstone dust or prismarine crystals more consistently instead of treating that recovery like a one-unit pickup.
- The remaining mining blocker for this session is deferred manual client verification of multi-drop pending-recovery resume weighting. This subtopic has now reached its three automatic passes and should return to broader mining review unless new runtime evidence reopens it.

## 2026-03-16 Desktop Update: Mining Multi-Drop Pending-Recovery Unit Alignment

- Desktop stayed on the mining family and used the same-stage correction pass on the multi-drop requested-count inventory normalization subtopic.
- `DigController` now keeps glowstone and sea lantern on raw requested-inventory counting while aligning their pending recovery and stale-retry drop accounting to four-unit multi-drop output.
- Player-visible effect:
  - `dig glowstone near player`
  - `dig sea lantern near player`
  - `break that glowing block`
  now keep pickup recovery and retry accounting tied to a full multi-drop break instead of acting like glowstone dust or prismarine crystals only dropped one unit.
- The remaining mining blocker for this session is deferred manual client verification of multi-drop pending-recovery unit alignment. This subtopic is now on pass 2, so only one final confirmation pass remains before broader mining review resumes.

## 2026-03-16 cycle 90
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now converts requested-inventory progress for multi-drop ores into ore-equivalent count instead of raw item count.
  - Redstone and lapis requested-count mining therefore no longer treat one multi-drop break as inventory-satisfied for a two-block request just because dust/item count overshoots the requested count.
  - Added regression coverage in `DigControllerToolSelectionTest` for ore-equivalent requested-inventory progress, pending-recovery gating, and inventory-satisfied checks on redstone ore and lapis ore.
- player-visible changes:
  - `??ㅻ뱶?ㅽ넠 2媛?罹?
  - `泥?툑?깆꽍 2媛?罹?
  - `? 鍮④컮 寃?2媛?罹?
  now keep requested-count mining tied to ore-block count through pending recovery and truthful stop instead of letting raw dust/item count satisfy the request too early after one multi-drop break.
- common bottleneck:
  - requested-count completion for multi-drop ores was already normalized by verified removal, but requested-inventory progress still used raw item count. That let pending recovery and inventory-satisfied checks get ahead of the same request's block-count truthfulness after one redstone/lapis break.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for multi-drop requested-count inventory normalization. This session does not execute or close that step, and this subtopic is currently on pass 1.

## 2026-03-16 cycle 89
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now evaluates stale pending-drop recovery retry using the requested inventory amount directly, instead of letting that handoff depend on a mismatched amount source.
  - Coal ore, iron ore, and glowstone count-mining therefore keep the final missing-item retry on the same bounded outstanding-inventory path after stale pickup recovery, instead of letting the retry handoff drift from the search/danger/completion rules already used elsewhere in the same request.
  - Added regression coverage in `DigControllerProgressTest` for stale pending recovery retry that stays keyed to requested inventory amount on coal ore, iron ore, and glowstone.
- player-visible changes:
  - `??釉뚰돦 3??嶺?
  - `嶺뚳퐣伊???2??嶺?
  - `?リ섣??β돦裕????덇퐨 2??嶺?
  now keep the last missing-item retry on the same bounded inventory target after stale pickup recovery, instead of letting the retry handoff judge completion from a mismatched counter.
- common bottleneck:
  - bounded outstanding-retry search and danger timing were already aligned, but stale pending-drop recovery still reopened retry from a different amount source. That left the last lost-drop segment of multi-count inventory mining with one final handoff that could disagree with the rest of the same bounded retry path.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for bounded inventory outstanding-retry timing. This session does not execute or close that step, and this subtopic has now reached its three automatic passes.

## 2026-03-16 cycle 88
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now applies the same longer bounded outstanding-retry patience to nearby-danger pauses as it already applies to quiet replacement-target search after requested block-count progress is already satisfied but requested inventory is still missing.
  - Coal ore, iron ore, and glowstone count-mining therefore no longer fall back to the shorter single-target danger abort while they are still retrying to recover the final missing requested item after the last counted block was already consumed.
  - Added regression coverage in `DigControllerProgressTest` for bounded outstanding-inventory retry danger patience on coal ore, iron ore, and glowstone.
- player-visible changes:
  - `??브퉪 3揶?筌?
  - `筌ｌ쥒???2揶?筌?
  - `疫꼲嚥≪뮇???쎈꽑 2揶?筌?
  now keep bounded replacement-target retry alive longer under nearby danger after the last counted block was already broken but the final requested item is still missing, instead of dropping to the old shorter single-target danger abort.
- common bottleneck:
  - bounded inventory outstanding-retry search already had the longer 80-tick patience, but the same state still used the shorter danger-pause timing. That mismatch made lost-drop recovery for multi-count mining less patient under nearby danger than in quiet search gaps even though both belonged to the same bounded retry segment.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for bounded inventory outstanding-retry timing. This session does not execute or close that step, and this subtopic is now on pass 2.

## 2026-03-16 cycle 87
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now applies the longer bounded-count search-exhaustion patience to inventory-target mining even after requested block-count progress is already satisfied, as long as the requested inventory amount is still missing.
  - Coal ore, iron ore, and glowstone count-mining therefore no longer fall back to the shorter single-target outstanding-retry timeout when the last counted block was already consumed but the final requested item was not recovered yet.
  - Added regression coverage in `DigControllerProgressTest` for bounded outstanding-inventory retry search patience on coal ore, iron ore, and glowstone.
- player-visible changes:
  - `?앺깂 3媛?罹?
  - `泥좉킅??2媛?罹?
  - `湲濡쒖슦?ㅽ넠 2媛?罹?
  now keep replacement-target acquisition alive longer after the last counted block was already broken but the requested final item is still missing, instead of dropping to the old shorter outstanding-retry timeout.
- common bottleneck:
  - bounded inventory-count mining already had longer patience while progress was still below the requested count, but once verified block-count progress hit the requested amount with inventory still short, search timing silently dropped back to the shorter single-target outstanding-retry path. That made the last lost-drop segment of multi-count mining less patient than the rest of the same request.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for bounded inventory outstanding-retry search timing. This session does not execute or close that step, and this new subtopic is currently on pass 1.

## 2026-03-16 cycle 86
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now applies the same longer search-exhaustion patience to bounded inventory-target mining after partial counted progress that nearby-danger pauses already use.
  - Coal ore, iron ore, and glowstone count-mining therefore no longer time out earlier in quiet no-target gaps than they do under nearby danger between already-counted progress and the next valid target.
  - Added regression coverage in `DigControllerProgressTest` for aligned bounded-count search patience on coal ore, iron ore, and glowstone.
- player-visible changes:
  - `석탄 3개 캐`
  - `철광석 2개 캐`
  - `글로우스톤 2개 캐`
  now keep next-target acquisition alive longer both in calm no-target gaps and in nearby-danger pauses after partial counted progress, instead of expiring sooner on the calm search path.
- common bottleneck:
  - the previous pass extended danger-pause patience after partial progress, but quiet next-target search still expired sooner than danger pause. That left bounded count-mining with an inverted timing profile where calm gaps could terminate the task earlier than nearby danger.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for bounded inventory-count search patience. This session does not execute or close that step, and this subtopic has now reached its three automatic passes.

## 2026-03-16 cycle 85
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now applies longer danger-pause patience to bounded inventory-target mining after partial verified progress but before the requested count is complete.
  - Coal ore, iron ore, and glowstone count-mining therefore no longer fall back to the shorter bounded-mining danger abort while danger still blocks the next valid target after already-counted progress.
  - Added regression coverage in `DigControllerProgressTest` for bounded-count danger patience on coal ore, iron ore, and glowstone.
- player-visible changes:
  - `석탄 3개 캐`
  - `철광석 2개 캐`
  - `글로우스톤 2개 캐`
  now stay paused longer under nearby danger after partial counted progress instead of aborting too early between already-counted blocks and the next target.
- common bottleneck:
  - the previous pass extended quiet no-target search patience after partial progress, but bounded item-count mining still used the shorter danger-pause abort once a nearby threat appeared during next-target acquisition. That let multi-count mining survive calm gaps longer yet still collapse too early under danger between counted blocks.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for bounded inventory-count search patience. This session does not execute or close that step, and this subtopic is currently on pass 2.

## 2026-03-16 cycle 84
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now applies longer search-exhaustion patience to bounded inventory-target mining after partial verified progress but before the requested count is complete.
  - Coal ore, iron ore, and glowstone count-mining therefore no longer fall back to the normal 30-tick no-target timeout between already-counted progress and the next valid target.
  - Added regression coverage in `DigControllerProgressTest` for bounded-count search patience on coal ore, iron ore, and glowstone.
- player-visible changes:
  - `석탄 3개 캐`
  - `철광석 2개 캐`
  - `글로우스톤 2개 캐`
  now keep searching longer for the next counted block after partial progress instead of stopping on the old normal single-target timeout between targets.
- common bottleneck:
  - the previous mining passes hardened first-target acquisition, but bounded item-count mining still used the normal 30-tick no-target search threshold after one or more verified blocks had already been counted. That made multi-count mining lose momentum too early while it was still trying to satisfy the remaining requested count.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for bounded inventory-count search patience. This session does not execute or close that step, and this new subtopic is currently on pass 1.

## 2026-03-16 cycle 83
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now applies longer search-exhaustion patience to initial inventory-target acquisition before the first `currentTarget` is locked.
  - Initial coal ore, iron ore, and glowstone search therefore no longer falls back to the normal 30-tick no-target abort while danger or unsafe search still prevents the first target lock.
  - Added regression coverage in `DigControllerProgressTest` for initial-acquisition search patience on coal ore, iron ore, and glowstone.
- player-visible changes:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
  now keep the first target-search alive longer even when no safe first target is found yet, instead of abandoning the task on the normal single-target search timeout before the first block is locked.
- common bottleneck:
  - the previous passes made initial inventory-target search count as active danger work and extended danger-pause aborts, but no-target search exhaustion still used the normal 30-tick single-target threshold. That let first-target item mining survive danger pauses yet still abort too early if target reacquisition itself remained blocked.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for initial danger-safe inventory acquisition. This session does not execute or close that step, and this subtopic has now reached its three automatic passes.

## 2026-03-16 cycle 82
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now applies the longer danger-pause abort threshold to initial inventory-target acquisition before the first `currentTarget` is locked.
  - Initial coal ore, iron ore, and glowstone search therefore stays alive longer under danger instead of aborting on the old 40-tick single-target timer.
  - Added regression coverage in `DigControllerProgressTest` for longer initial-acquisition danger patience on coal, iron ore, and glowstone.
- player-visible changes:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
  now keep the first target-search alive longer under nearby danger instead of abandoning the task on the old short danger timer before the first block is locked.
- common bottleneck:
  - the previous pass made initial inventory-target search count as active danger work, but danger abort timing still used the old single-target threshold when verified progress was still zero. That let the task pause truthfully yet still collapse too early during prolonged danger before first target lock.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for initial danger-safe inventory acquisition. This session does not execute or close that step, and this subtopic is currently on pass 2.

## 2026-03-16 cycle 81
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now treats item-target mining as active danger work during initial acquisition, before the first `currentTarget` is locked.
  - Initial inventory-target search therefore enters nearby-danger pause instead of behaving like idle no-target search while the requested item is still outstanding.
  - Added regression coverage in `DigControllerProgressTest` for coal ore, iron ore, and glowstone entering danger pause from the initial target-acquisition phase.
- player-visible changes:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
  now respect danger pause during the first target search instead of waiting until the first source block is already locked.
- common bottleneck:
  - previous mining danger handling recognized either a live `currentTarget` or an outstanding post-break retry state. That left the first-search phase of inventory-target mining behaving like idle search even though the task was already an active collect request.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for initial danger-safe inventory acquisition. This session does not execute or close that step, and this new subtopic is currently on pass 1.

## 2026-03-16 cycle 80
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now treats outstanding inventory retry as active danger-pause work when the requested item is still missing after verified removal already happened.
  - Replacement-target retry therefore uses the retry-aware danger path even while `currentTarget` is temporarily null during search.
  - Added regression coverage in `DigControllerProgressTest` for coal, iron ore, and glowstone retry entering danger pause from the replacement-search gap.
- player-visible changes:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
  now stay in the retrying mining state under nearby danger instead of slipping out of danger pause just because replacement-target search temporarily cleared the current target.
- common bottleneck:
  - the previous passes extended search and danger timing for outstanding inventory retry, but the danger gate still depended on `pendingRecovery || currentTarget`. That left a short replacement-search gap where retry was still logically active but danger pause did not engage.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for outstanding-inventory danger retry handling. This session does not execute or close that step, and this subtopic has reached its three automatic passes.

## 2026-03-16 cycle 80

- feature family: `mining.origin_anchored_pending_drop_sensing.v1`
- implementation result:
  - `DigController` now gates remote pending-drop chase with the same bounded resume window that already controlled return-to-origin recovery, while still allowing immediate chase for truly local visible drops.
  - Mining therefore keeps the new origin-based drop sensing without turning it into an unlimited long-distance recovery chase.
  - Added regression coverage in `DigControllerToolSelectionTest` for bounded remote pending-drop chase semantics on top of the origin search-box geometry coverage.
- player-visible changes:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
  now still pick up drops near the break origin after short drift, but stop escalating that wider sensing into far-away origin chases once the bounded pickup return window is already over.
- common bottleneck:
  - the previous pass widened pending-drop entity sensing to include the break origin, but once a matching item was found there the controller could chase it directly even when the old bounded return-to-origin window should already have expired. That traded one recovery blind spot for an over-eager remote chase path.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for bounded origin-drop chase. This session does not execute or close that step.

## 2026-03-16 cycle 79
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now extends danger-pause abort thresholds for outstanding inventory-target retry after verified removal already happened and the requested item is still missing.
  - Replacement-target retry therefore survives short nearby-danger pauses longer instead of reverting to the old 40-tick single-target abort path.
  - Added regression coverage in `DigControllerProgressTest` for extended danger-pause patience on coal, iron ore, and glowstone retry scenarios.
- player-visible changes:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
  now keep their replacement-target retry alive longer even if danger interrupts after the first drop was lost, instead of aborting on the old one-block danger timer while the requested item is still missing.
- common bottleneck:
  - the previous pass extended no-target search patience, but danger pauses were still using the old single-target threshold. That let outstanding inventory retry survive idle search longer yet still abort too early when nearby danger briefly interrupted the replacement search.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for outstanding-inventory danger retry patience. This session does not execute or close that step.

## 2026-03-16 cycle 79

- feature family: `mining.origin_anchored_pending_drop_sensing.v1`
- implementation result:
  - `DigController` now searches pending-drop entities inside a box that covers both the companion's local pickup space and the original drop origin.
  - Mining therefore no longer misses nearby pending drops just because the companion briefly drifted outside the old 4-block companion-centered scan while the drop still remained near the break origin.
  - Added regression coverage in `DigControllerToolSelectionTest` for origin-anchored pending-drop search geometry.
- player-visible changes:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
  now keep sensing and reacquiring dropped items near the original break point more reliably after short movement or pause detours instead of treating them as missing too early.
- common bottleneck:
  - pending-drop recovery filtered by drop origin, but the initial entity query still only scanned a small box around the companion. If the companion drifted even slightly away from the break point, real drops near the origin could become invisible to recovery logic before stale-retry or failure kicked in.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for origin-anchored pending-drop sensing. This session does not execute or close that step.

## 2026-03-16 cycle 78
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now extends search exhaustion abort thresholds for inventory-target mining when verified removal already happened but the requested recovered item is still missing.
  - Replacement-target retry therefore gets a longer post-loss search window instead of being cut off by the standard single-target search timeout.
  - Added regression coverage in `DigControllerProgressTest` for extended search patience on coal, iron ore, and glowstone retry scenarios.
- player-visible changes:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
  now keep retrying another equivalent target longer after a lost first drop, instead of failing at the normal 30-tick no-target timeout while the requested item is still missing.
- common bottleneck:
  - lost-drop retry was already reopened and kept truthful, but replacement search still used the default single-target search exhaustion window. That meant inventory-target mining could give up too early even after switching into a legitimate “find another block” retry phase.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for outstanding-inventory retry patience. This session does not execute or close that step.

## 2026-03-16 cycle 77
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now uses recovered-item completion gating for inventory-target mining even after stale pending drop recovery is cleared, instead of letting an empty recovery queue plus one verified block removal complete the task.
  - Replacement-target search can therefore continue across ticks until the requested item is actually recovered or the task truthfully fails.
  - Added regression coverage in `DigControllerToolSelectionTest` for non-completion when pending recovery is empty but recovered coal, iron, or glowstone output is still missing.
- player-visible changes:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
  now keep the retry path open after a lost first drop instead of silently completing on the next tick from verified-removal progress alone.
- common bottleneck:
  - the previous passes reopened mining after stale pending recovery and blocked one false-success path, but the main completion gate still treated `requested amount reached + empty pending queue` as success for inventory-target mining. That killed replacement-target retry on the next tick before the requested item had actually been recovered.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for lost-drop retry completion gating. This session does not execute or close that step, and this subtopic has reached its three automatic passes.

## 2026-03-16 cycle 76
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now blocks the old auto-complete shortcut for single-target inventory mining when the requested item was never recovered after stale drop recovery and replacement-target search.
  - Verified block removal still counts as progress, but it no longer produces a false success if the requested inventory result was never actually obtained.
  - Added regression coverage in `DigControllerToolSelectionTest` for truthful non-completion on lost coal, iron, and glowstone item recovery.
- player-visible changes:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
  now end truthfully instead of reporting success when the first drop was lost and no replacement target remained.
- common bottleneck:
  - the previous pass reopened target search after stale pending recovery, but the single-target auto-complete shortcut still treated any verified removal as success. That meant a lost-drop one-block request could still finish falsely if no replacement target was available.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for lost-drop retry truthfulness. This session does not execute or close that step.

## 2026-03-16 cycle 75
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now abandons stale pending drop recovery for inventory-target mining after the pickup retry window stalls, clears that stale recovery entry, and reopens target search instead of failing immediately.
  - This lets lost-drop mining continue toward the requested item count by selecting another equivalent block when one exists.
  - Added regression coverage in `DigControllerToolSelectionTest` for retrying mining after stale pending drop recovery on coal, iron ore, and glowstone tasks.
- player-visible changes:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
  now reacquire another valid block when the first drop cannot be recovered, instead of waiting on stale pickup recovery and then failing that one-block request immediately.
- common bottleneck:
  - pending drop recovery was treated as terminal once its retry window stalled. That made inventory-target mining fail on a lost or unreachable first drop even when another equivalent target nearby could still satisfy the requested item count through the normal mining path.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for lost-drop retry reacquisition. This session does not execute or close that step.

## 2026-03-16 cycle 74
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now applies exact pointed-anchor bias inside preferred resume, retained frontier, adjacent-vein continuation, and nearby-cluster continuation during interrupted generic deictic mining.
  - Resume/frontier/local continuation can now reacquire the original exact pointed block when it is available again, instead of only preferring the pointed neighborhood and pointed material.
  - Added regression coverage in `DigControllerToolSelectionTest` for exact-anchor priority inside retained frontier, preferred resume, and deictic exact-anchor bias helpers.
- player-visible changes:
  - `거기 블록 하나 캐`
  - `앞에 있는 블록 하나 깨`
  - `break that block`
  now return to the exact originally pointed block more reliably after interrupted retarget, instead of merely picking a nearby same-material continuation.
- common bottleneck:
  - earlier passes restored pointed locality and pointed material across non-danger interruption, but queued resume/frontier and short local continuation still lacked an exact-anchor preference. That let deictic mining stay “near the right spot” without actually reclaiming the original pointed block when it became valid again.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for non-danger deictic continuity exact-anchor recovery. This session does not execute or close that step, and this subtopic has reached its three automatic passes.

## 2026-03-16 cycle 73
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now applies deictic anchor locality and pointed-material scoring to adjacent-vein and nearby-cluster continuation selected from `lastVerifiedDigPos` during interrupted generic deictic mining.
  - Local continuation now uses the same deictic reference position and remembered anchor material that broader retarget already used.
  - Added regression coverage in `DigControllerToolSelectionTest` for adjacent/cluster continuation bias toward remembered deictic identity without a danger-resume flag.
- player-visible changes:
  - `거기 블록 하나 캐`
  - `앞에 있는 블록 하나 깨`
  - `break that block`
  now keep following nearby continuation that stays closer to the originally pointed spot and block type, instead of drifting to unrelated adjacent or cluster blocks after a non-danger interruption.
- common bottleneck:
  - the previous pass widened deictic identity to anchored/resume/frontier and broad generic retarget, but local vein/cluster continuation still scored only from `lastVerifiedDigPos`, so non-danger interruption could still lose pointed locality and pointed material on the shortest continuation path.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for non-danger deictic continuity local continuation. This session does not execute or close that step.

## 2026-03-16 cycle 72
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now preserves deictic anchor identity for generic retarget whenever remembered anchor material or real resume context already exists, instead of limiting that identity path to danger-flagged interruption only.
  - Terrain-anchor search origin and pointed-material bias now stay available on non-danger interrupted retarget as well.
  - Added regression coverage in `DigControllerToolSelectionTest` for non-danger deictic anchor-identity preservation.
- player-visible changes:
  - `거기 블록 하나 캐`
  - `앞에 있는 블록 하나 깨`
  - `break that block`
  now keep following the originally pointed block type and pointed area after the exact target disappears or the task retargets mid-run, even when there was no danger-resume flag.
- common bottleneck:
  - the earlier deictic continuity work only stayed alive under `dangerInterruptedAnchorResume`. If the exact pointed target disappeared or the task resumed through another interruption path, fallback could still forget both anchor locality and pointed material.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for non-danger deictic retarget continuity. This session does not execute or close that step.

## 2026-03-16 cycle 71
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now uses remembered deictic anchor material as the stable winner once it has been captured, instead of letting later live anchor changes override it during retarget resolution.
  - Late snapshot fill still works when the first anchor read is blank, but later live-anchor drift no longer rewrites the originally pointed block type.
  - Updated `DigControllerToolSelectionTest` to lock remembered-anchor priority over later live anchor changes.
- player-visible changes:
  - `癲꾧퀗???㏓뎨???怨?繞???嚥▲굥猷?癲?`
  - `??嚥▲꺆諭?????덉툗 ??怨?繞???嚥▲굥猷?嚥?`
  - `break that block`
  now keep the first remembered pointed block type even if the live anchor later changes to a different block before danger-interrupted retargeting finishes.
- common bottleneck:
  - the previous pass backfilled blank task-start snapshots, but actual retarget resolution still preferred a newer live anchor material over the remembered original. That let later anchor drift override the intended pointed-material identity.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for remembered-anchor priority behavior. This session does not execute or close that step, and this subtopic has reached its three automatic passes.

## 2026-03-16 cycle 70
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now refreshes remembered deictic anchor material after task start if the first live snapshot was blank.
  - Once a real pointed material has been captured, later live anchor changes no longer overwrite that remembered identity.
  - Added regression coverage in `DigControllerToolSelectionTest` for late snapshot fill without remembered-material overwrite.
- player-visible changes:
  - `濾곌쑨?쀧뵳???곕?餓???濡る룎 嶺?`
  - `??濡ロ뱺 ???덈츎 ??곕?餓???濡る룎 濚?`
  - `break that block`
  now keep the originally pointed block type even when the live anchor block could not be read on the first tick and only becomes readable later during the same interrupted deictic task.
- common bottleneck:
  - remembered anchor material previously depended too much on task-start timing. If the first snapshot was blank, danger-interrupted retargeting could still lose pointed-material identity even though the live anchor became readable later.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for remembered-anchor late-snapshot behavior. This session does not execute or close that step.

## 2026-03-16 cycle 69
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now snapshots the pointed deictic anchor block key at task start and reuses it during danger-interrupted retargeting when the live anchor block state is gone.
  - Pointed-material bias therefore survives anchored retarget, resume/frontier, and generic fallback even if the exact pointed block has already turned into air or changed.
  - Added regression coverage in `DigControllerToolSelectionTest` for remembered anchor-material resolution during generic deictic retargeting.
- player-visible changes:
  - `椰꾧퀗由??됰뗀以???롪돌 筌?`
  - `??롫퓠 ??덈뮉 ?됰뗀以???롪돌 繹?`
  - `break that block`
  now keep following the originally pointed block type after danger interruption even when the exact pointed block is already gone by the time retarget selection runs.
- common bottleneck:
  - deictic material retention had been restored across the retarget chain, but it still depended on reading the current world state at the anchor position. Once that live anchor block disappeared, the whole deictic chain could forget the originally pointed material.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for deictic anchor-material memory behavior. This session does not execute or close that step.

## 2026-03-16 cycle 68
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now carries pointed-material bias into danger-interrupted anchored retarget selection, not just generic fallback and saved resume/frontier.
  - Once the exact anchored target is unsafe, the earliest anchored retarget now prefers a safer block of the same pointed type before drifting to unrelated exposed terrain.
  - Added regression coverage in `DigControllerToolSelectionTest` for anchored retarget material-retention bias.
- player-visible changes:
  - `嫄곌린 釉붾줉 ?섎굹 罹?`
  - `?욎뿉 ?덈뒗 釉붾줉 ?섎굹 源?`
  - `break that block`
  now preserve pointed block material through anchored retarget, saved resume/frontier, and generic fallback after danger interruption instead of only recovering that material late in the fallback chain.
- common bottleneck:
  - deictic material retention had already been restored for generic fallback and resume/frontier, but the first anchored retarget stage still forgot the originally pointed material and could drift too early.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for deictic material-retention behavior. This session does not execute or close that step, and this subtopic has reached its three automatic passes.

## 2026-03-16 cycle 67

- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now resolves the active terrain anchor's block key for danger-interrupted generic deictic mining and applies a strong fallback bias toward candidates of that same block type.
  - Generic deictic fallback therefore preserves not only the pointed location but also the pointed material identity after the exact anchor is skipped.
  - Added regression coverage in `DigControllerToolSelectionTest` for deictic anchor material bias during danger-interrupted generic fallback.
- player-visible changes:
  - `거기 블록 하나 캐`
  - `앞에 있는 블록 하나 깨`
  - `break that block`
  now prefer safer alternatives of the same block type near the pointed spot after danger interruption instead of drifting to unrelated nearby terrain just because it is diggable.
- common bottleneck:
  - the previous locality work kept fallback centered on the pointed location, but once the exact anchor target was skipped generic deictic mining still forgot which concrete block the player had pointed at.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for deictic material-retention behavior. This session does not execute or close that step.

## 2026-03-16 cycle 66

- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now uses the terrain anchor as the reference position for danger-interrupted deictic resume/frontier selection, not just for generic fallback search.
  - The whole deictic post-danger fallback chain now preserves locality around the pointed spot from saved resume candidates through generic search.
  - Added regression coverage in `DigControllerToolSelectionTest` for terrain-anchor resume reference selection during danger-interrupted deictic mining.
- player-visible changes:
  - `거기 블록 하나 캐`
  - `앞에 있는 철광석 하나 캐`
  - `저 레드스톤 두 개 캐`
  now keep their retargeting centered on the pointed location throughout the danger recovery chain, instead of letting saved resume/frontier selection drift toward companion-local targets before generic fallback restores locality.
- common bottleneck:
  - the previous two passes restored and strengthened deictic locality on generic fallback, but resume/frontier selection still scored from the companion position. That left one last early-stage drift path before the generic fallback stage.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for danger-safe deictic locality behavior. This session does not execute or close that step.

## 2026-03-16 cycle 65

- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now adds a stronger terrain-anchor locality bias to danger-interrupted deictic generic fallback scoring.
  - Keeping the terrain anchor as a search origin now materially changes winner selection instead of merely adding another weak candidate source beside companion/owner search.
  - Added regression coverage in `DigControllerToolSelectionTest` for anchor-local fallback scoring beating companion-local generic targets only during danger-interrupted deictic resume.
- player-visible changes:
  - `거기 블록 하나 캐`
  - `앞에 있는 철광석 하나 캐`
  - `저 레드스톤 두 개 캐`
  now prefer safer alternatives near the pointed location after danger interruption instead of drifting to easier arbitrary terrain near the companion.
- common bottleneck:
  - the previous cycle restored the terrain anchor as a fallback search origin, but its score impact was too weak. Companion-local generic targets could still win too often, so deictic locality was only partially preserved.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for danger-safe deictic locality behavior. This session does not execute or close that step.

## 2026-03-16 cycle 64

- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now includes the active terrain anchor as an additional generic search origin when danger-interrupted deictic mining must fall through exact anchor reuse.
  - Danger-safe deictic fallback therefore preserves locality around the pointed spot instead of degrading into companion/owner-centered generic search only.
  - Added regression coverage in `DigControllerToolSelectionTest` for using the terrain anchor as a generic search origin only during danger-interrupted deictic resume.
- player-visible changes:
  - `거기 블록 하나 캐`
  - `앞에 있는 철광석 하나 캐`
  - `저 레드스톤 두 개 캐`
  now keep retargeting around the original pointed location when the exact anchor is unsafe, instead of drifting to unrelated safe blocks near the companion.
- common bottleneck:
  - the previous deictic safety passes stopped unsafe exact anchor reacquisition, but once that exact target was skipped the generic fallback search forgot the pointed location and searched only around the companion and owner.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for danger-safe deictic locality behavior. This session does not execute or close that step.

## 2026-03-16 cycle 63

- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now remembers that a deictic anchor task was danger-interrupted, so danger-safe anchored and generic fallback rejection still applies even if `currentTarget` and blocked-target evidence were already cleared before the next retarget.
  - The whole deictic interruption path now shares one consistent nearby-danger rule from target lock through the post-interruption gap.
  - Added regression coverage in `DigControllerToolSelectionTest` for danger-biased anchored and generic fallback rejection under remembered interruption context.
- player-visible changes:
  - `거기 블록 하나 캐`
  - `앞에 있는 철광석 하나 캐`
  - `저 레드스톤 두 개 캐`
  now avoid snapping back to a danger-facing anchored target even when the interrupted task briefly lost its latched target/evidence before the next selection pass.
- common bottleneck:
  - the previous two passes guarded deictic resume context based on verified progress, target lock, and blocked-target evidence, but there was still a short interruption gap where those signals could clear before the next retarget. That let anchor safety momentarily fall back to “fresh target” behavior inside the same interrupted task.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for danger-safe deictic anchor behavior. This session does not execute or close that step.

## 2026-03-16 cycle 62

- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now widens danger-safe resume context for anchored and generic fallback target rejection beyond `lastVerifiedDigPos`, so interrupted mining still counts as resume state when only `currentTarget` or blocked-target evidence exists.
  - Deictic anchor reuse therefore no longer waits for the first verified break before honoring the nearby-danger guard.
  - Added regression coverage in `DigControllerToolSelectionTest` for danger-biased anchored and generic fallback rejection under pre-verification resume context.
- player-visible changes:
  - `거기 블록 하나 캐`
  - `앞에 있는 철광석 하나 캐`
  - `저 레드스톤 두 개 캐`
  now avoid snapping back to a danger-facing anchored target even if danger interrupts after target lock but before the first verified block removal.
- common bottleneck:
  - the previous cycle guarded interrupted deictic anchor reuse, but only once `lastVerifiedDigPos` existed. That missed interruptions that happened earlier, after target lock or block evidence but before the first verified break.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for danger-safe deictic anchor behavior. This session does not execute or close that step.

## 2026-03-16 cycle 61

- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now extends the danger-safe selection rule into deictic/anchored target reuse, so interrupted anchor-driven mining cannot bypass the same nearby-danger guard through the anchor path.
  - The anchor path still preserves exact deictic bias for fresh commands, but once resume context exists it now skips anchored candidates that would move the companion back toward a nearby threat.
  - Added regression coverage in `DigControllerToolSelectionTest` for danger-biased anchored target rejection only under resume context.
- player-visible changes:
  - `거기 블록 하나 캐`
  - `앞에 있는 철광석 하나 캐`
  - `저 레드스톤 두 개 캐`
  now avoid immediately re-locking onto a danger-facing anchored target after a danger pause, instead of letting the anchor path ignore the new safety rule.
- common bottleneck:
  - the previous mining safety passes guarded resume, local continuation, and generic fallback, but the deictic anchor path still ran earlier than all of them and could therefore pull interrupted mining straight back toward danger.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for danger-safe deictic anchor behavior. This session does not execute or close that step.

## 2026-03-16 cycle 60

- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now extends the danger-safe resume guard into generic exposed-target fallback after saved resume, frontier, adjacent-vein, and nearby-cluster continuation have all been skipped.
  - The full immediate post-danger target-selection chain now shares the same hard rule against moving the companion closer to the nearby threat.
  - Added regression coverage in `DigControllerToolSelectionTest` for danger-biased generic fallback rejection only when resume context already exists.
- player-visible changes:
  - `돌 3개 캐`
  - `철광석 2개 캐`
  - `레드스톤 2개 캐`
  now avoid broad fallback re-entry into the same danger-facing branch right after a danger pause, instead of skipping saved/local continuation only to pick the same risky target from generic search.
- common bottleneck:
  - the previous two passes guarded saved resume, frontier, and local continuation, but broad generic search could still reopen the same danger-biased target after those paths were skipped. The subtopic needed one final pass so the whole immediate resume chain followed the same safety rule.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for danger-safe bounded-mining resume behavior. This session does not execute or close that step.

## 2026-03-16 cycle 59

- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now extends the danger-safe resume guard into adjacent-vein and nearby-cluster continuation fallback, so the same hard rule applies after saved resume/frontier candidates are skipped.
  - Immediate local vein continuation no longer reintroduces the same danger-facing branch that the previous cycle already blocked on the saved resume path.
  - Added regression coverage in `DigControllerToolSelectionTest` for danger-biased adjacent and cluster continuation rejection.
- player-visible changes:
  - `돌 3개 캐`
  - `철광석 2개 캐`
  - `레드스톤 2개 캐`
  now stay off immediate adjacent/cluster continuations that would pull the companion back toward the nearby threat right after a danger pause.
- common bottleneck:
  - the previous cycle blocked danger-facing saved resume/frontier reuse, but the next fallback stage could still pick the same risky vein through adjacent or nearby-cluster continuation. That left one continuation leak in the same visible behavior.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for danger-safe bounded-mining resume behavior. This session does not execute or close that step.

## 2026-03-16 cycle 58

- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now rejects saved resume targets and queued vein-frontier candidates when they would pull danger-interrupted single-target mining back toward the nearby danger axis while also moving closer to that danger source.
  - Danger-biased resume selection is now a hard guard in the saved resume/frontier path instead of only a score penalty.
  - Added regression coverage in `DigControllerToolSelectionTest` for rejecting closer-toward-danger resume candidates.
- player-visible changes:
  - `돌 3개 캐`
  - `철광석 2개 캐`
  - `레드스톤 2개 캐`
  now avoid immediately resuming into the same danger-facing vein continuation after a danger pause when that continuation would move the companion back toward the nearby threat.
- common bottleneck:
  - danger-aware resume scoring already biased away from danger, but saved resume/frontier candidates could still win when no better-scored candidate existed. That let bounded mining re-enter the same risky vein branch right after an interruption.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for danger-safe bounded-mining resume behavior. This session does not execute or close that step.

## 2026-03-16 cycle 57

- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now clears stale pending recovery queue state outright once explicit inventory-target mining has already reached the requested carried count.
  - Completion, danger, and queue cleanup now all align on the same bounded-mining truth rule: extra recovery no longer matters after the requested carried amount is already satisfied.
  - Added regression coverage in `DigControllerToolSelectionTest` for discarding inventory-satisfied pending recovery.
- player-visible changes:
  - `돌 3개 캐`
  - `철광석 2개 캐`
  - `레드스톤 2개 캐`
  now finish with no leftover pending recovery queue state once the requested carried count is already met, instead of carrying dead recovery work into the task tail.
- common bottleneck:
  - the previous two passes removed inventory-satisfied recovery from completion and danger logic, but stale recovery entries could still remain queued until task teardown. That left dead state hanging around after the truthful result was already satisfied.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for bounded mining completion behavior. This session does not execute or close that step.

## 2026-03-16 cycle 56

- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now excludes stale pending recovery from danger pause/abort once explicit inventory-target mining has already reached the requested carried count.
  - Pending recovery only remains danger-relevant while it still matters to truthful completion for that mining request.
  - Added regression coverage in `DigControllerToolSelectionTest` for inventory-satisfied pending recovery no longer being treated as required.
- player-visible changes:
  - `돌 3개 캐`
  - `철광석 2개 캐`
  - `레드스톤 2개 캐`
  now stop cleanly once the requested carried count is already satisfied, instead of being paused or aborted for danger only because stale pending recovery still existed.
- common bottleneck:
  - the previous cycle removed pending recovery from completion and queueing once carried count was already met, but the danger path still saw that stale recovery as active work. That could still interrupt a mining task that was already truthfully complete.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for bounded mining completion behavior. This session does not execute or close that step.

## 2026-03-16 cycle 55

- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now distinguishes inventory-target mining that still needs pickup from mining that has already satisfied the requested carried count.
  - Once requested carried amount is already met, pending drop recovery no longer blocks completion or gets newly queued for that mining request.
  - Added regression coverage in `DigControllerToolSelectionTest` for inventory-satisfied pending-recovery bypass on bounded mining.
- player-visible changes:
  - `돌 3개 캐`
  - `철광석 2개 캐`
  - `레드스톤 2개 캐`
  now stop cleanly once the requested carried count is already satisfied, instead of continuing through extra pending recovery because mined drops beyond the requested amount are still around.
- common bottleneck:
  - the completion path was treating all pending drop recovery on explicit inventory-target mining as mandatory even after the requested carried count had already been met. That kept bounded mining tied to extra recovery work that no longer affected the truthful result.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for bounded mining completion behavior. This session does not execute or close that step.

## 2026-03-16 cycle 54

- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now queues pending drop recovery only for mining tasks that actually require carried item recovery as part of completion.
  - Area dig and flatten therefore stop leaving behind optional pending-recovery state after verified footprint completion, which also removes the last pickup/danger detour fed by that queue.
  - Added regression coverage in `DigControllerToolSelectionTest` for tracking pending drop recovery only on explicit inventory-target mining.
- player-visible changes:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now finish as verified area-clear tasks without leaving behind optional dropped-item recovery queue state that could trigger one more movement or pause.
- common bottleneck:
  - the previous two passes removed pending-drop recovery as a completion gate and then fixed completion timing, but area dig was still enqueueing optional drop-recovery work it never truly needed. That leftover queue state could still feed stray pickup/danger behavior even after completion was already correct.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for area-dig completion behavior. This session does not execute or close that step.

## 2026-03-16 cycle 53

- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now checks verified task completion before optional pending drop recovery on the main tick path.
  - The final verified block-removal path also skips immediate drop-recovery movement when area dig or flatten is already complete, so completion no longer takes an extra optional pickup detour.
  - Added regression coverage in `DigControllerToolSelectionTest` for skipping pending drop recovery once area-dig completion is already true.
- player-visible changes:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now finish immediately from verified footprint completion instead of taking one more optional pickup step after the requested area is already done.
- common bottleneck:
  - the previous cycle removed pending-drop recovery as a hard completion gate for area dig, but the tick order still tried optional recovery before finishing. That left one more visible pickup detour even when verified completion had already been reached.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for area-dig completion timing. This session does not execute or close that step.

## 2026-03-16 cycle 52

- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now blocks pending drop recovery only for mining tasks that actually require a carried inventory target to count as complete.
  - Area dig and flatten therefore stop treating leftover pending drop recovery entries as a mandatory completion gate once verified terrain removal has already satisfied the requested footprint.
  - Added regression coverage in `DigControllerToolSelectionTest` for area-dig completion without inventory-target drop blocking.
- player-visible changes:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now finish from verified footprint removal instead of waiting indefinitely for optional dropped items after the requested area is already cleared.
- common bottleneck:
  - the completion path was using one blanket pending-drop gate for every mining task. That was correct for explicit item-target mining, but wrong for area dig and flatten, where progress already comes from verified block removal and drop recovery is optional.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for area-dig completion behavior. This session does not execute or close that step.

## 2026-03-16 cycle 51

- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now prevents stale blocked-current retry cleanup from reviving an already completed area column when exact retry priority is demoted.
  - Pending/worklist state for that blocked cut is still cleaned out, but exhausted columns are no longer requeued as ordinary later continuity by the demotion path.
  - Added regression coverage in `DigControllerToolSelectionTest` for completed blocked-retry cleanup after priority miss.
- player-visible changes:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now stop revisiting an already exhausted blocked cut after stale retry priority clears, so ordinary queued area work can continue without reviving a finished old column.
- common bottleneck:
  - blocked-retry demotion had already removed exact, pending-frontier, and worklist-head precedence, but it still reused the generic worklist requeue helper. That helper clears `completedAreaColumns`, so a blocked cut that had already become exhausted could be resurrected as later continuity by mistake.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for blocked-retry cleanup behavior. This session does not execute or close that step.

## 2026-03-16 cycle 50

- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now demotes a stale blocked-current retry miss out of worklist-head precedence after exact retry priority and pending-frontier precedence are both cleared.
  - The same blocked cut still remains queued on the worklist as ordinary later continuity, but it no longer stays front-loaded just because it was once the blocked active cut.
  - Added regression coverage in `DigControllerToolSelectionTest` for blocked-retry worklist demotion after priority miss.
- player-visible changes:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now let generic progressed queue work continue before the old blocked current cut once that cut has already lost exact retry priority and pending-frontier precedence, while still preserving it for later retry continuity.
- common bottleneck:
  - blocked-retry miss retention had already stopped dropping the old cut and pending demotion had already removed pending-first precedence, but the same stale cut could still remain at the head of worklist because blocked-active requeue had front-loaded it earlier. That still let stale blocked continuity reclaim the next ordinary retry too aggressively.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - `runClient` manual verification is still required before rotating away from mining. The next visible checks should focus on blocked-retry worklist demotion in the real client.

## 2026-03-16 cycle 49

- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now demotes stale blocked-current retry misses out of `pendingAreaColumns` when exact retry priority is cleared.
  - The blocked cut still remains on the worklist for later ordinary continuity, but it no longer regains generic pending-first precedence immediately after stale exact priority release.
  - Added regression coverage in `DigControllerToolSelectionTest` for pending-frontier demotion after blocked retry miss.
- player-visible changes:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now resume generic progressed queue work without the old blocked current cut jumping straight back to pending-frontier precedence as soon as exact retry priority clears.
- common bottleneck:
  - blocked-retry miss retention had stopped dropping the old cut, but that cut still lived in the high-priority pending queue. That meant stale blocked continuity could immediately re-promote itself on the generic pending-first path instead of behaving like ordinary queued continuity.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - `runClient` manual verification is still required before rotating away from mining. The next visible checks should focus on blocked-retry pending demotion in the real client.

## 2026-03-15 cycle 48

- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now retains unresolved prioritized columns in two different ways: deferred exact yielded sources stay front-loaded, while blocked-current retry misses stay queued without being front-loaded or completed.
  - Blocked-active exact retry miss therefore clears stale priority and still preserves the underlying pending/worklist column for later ordinary continuity.
  - Added regression coverage in `DigControllerToolSelectionTest` for unresolved-priority frontload split on exact yielded sources.
- player-visible changes:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now keep a blocked current cut available as ordinary queue work after its exact retry miss clears, instead of resuming generic progressed work only after silently dropping that old cut.
- common bottleneck:
  - stale blocked-active retry release already reopened generic queue fallback, but unresolved prioritized miss still treated the blocked column like expendable state. That meant the controller could clear starvation by sacrificing the blocked cut completely.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - `runClient` manual verification is still required before rotating away from mining. The next visible checks should focus on blocked-retry miss queue retention in the real client.

## 2026-03-15 cycle 47

- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now treats unresolved prioritized retry differently for yielded exact sources versus blocked-active retry keys.
  - If a blocked-active exact retry key has no real pending/worklist takeover target, the controller clears that stale key and retries generic pending/worklist selection in the same pass.
  - Added regression coverage in `DigControllerToolSelectionTest` for blocked-priority miss fallback and for the retained exact-yielded-source contract after the helper signature split.
- player-visible changes:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now stop getting stuck behind stale blocked current-cut retry state after that cut is gone, so generic progressed queue work can resume immediately instead of waiting for a dead prioritized key to keep winning nothing.
- common bottleneck:
  - blocked active continuity had just gained exact retry priority, but that same priority could become stale and keep pending/worklist selection in prioritize-only mode even after the blocked cut no longer had a real target. That turned continuity preservation into queue starvation.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - `runClient` manual verification is still required before rotating away from mining. The next visible checks should focus on stale blocked-active retry releasing into generic queue fallback in the real client.

## 2026-03-15 cycle 46

- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now remembers a blocked active area column as an exact retry key instead of relying only on front-loaded queue placement.
  - Pending/worklist selection now prefers that blocked active retry key unless an exact yielded queued source is even more specific.
  - Added regression coverage in `DigControllerToolSelectionTest` for blocked-active exact retry priority fallback.
- player-visible changes:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now bring a temporarily blocked current cut back with exact retry priority instead of only nudging it toward the front and still letting deeper progressed columns outrank it.
- common bottleneck:
  - blocked active continuity was already preserved and front-loaded, but retry selection still depended on generic queue heuristics. That allowed stale progressed columns to beat the visibly current cut before its real retry chance arrived.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - `runClient` manual verification is still required before rotating away from mining. The next visible checks should focus on blocked-active exact retry priority in the real client.

## 2026-03-15 Mining Reopened Area-Column Requeue Milestone

- Re-centered the desktop cycle on the same mining slice again: area dig could already wait longer and bias reopened cells, but a reopened column was not guaranteed to return to the actual worklist.
- This changes live behavior in a player-testable way:
  - `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` now retry reopened area columns more reliably instead of depending on those columns being rediscovered incidentally,
  - mixed footprints with temporarily blocked cells now recover through the real area-column queue rather than only through selection bias,
  - reopen handling stays local to area dig, so single-target mining behavior does not change.
- Wired the loop through the reopen path:
  - `DigController.rememberReopenedAreaColumn(...)` now requeues the reopened column through `rememberAreaColumnWorkKey(...)`,
  - that clears the completed-column marker and pushes the reopened column back into the active area worklist,
  - `DigControllerToolSelectionTest` now covers the reopened-column requeue behavior directly.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification before the desktop lane can rotate, especially for reopened blocked cells that should now re-enter the area worklist and be retried visibly.

## 2026-03-15 Mining Area-Dig Footprint-Scaled Blocked Patience Milestone

- Re-centered the desktop cycle on the same mining slice again: area dig could already wait through blocked-cell cooldowns, but it still used one fixed reopen window for both small 3x3 digs and wide 7x7 footprints.
- This changes live behavior in a player-testable way:
  - `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` now wait in proportion to footprint size when blocked cells still have a chance to reopen,
  - wider area requests no longer share the same short blocked patience as small local footprints,
  - single-target mining and non-blocked no-target exits still keep the short generic timeout.
- Wired the loop through area search patience helpers:
  - `DigController.searchExhaustionAbortThreshold(...)` now delegates blocked area-dig waits to `areaDigBlockedSearchPatienceTicks(...)`,
  - the new helper scales patience from the area footprint radius, so 7x7 footprints wait longer than default flatten/3x3 tasks,
  - `DigControllerProgressTest` now covers the new scaled patience values and abort boundaries.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification before the desktop lane can rotate, especially for wide area-dig utterances where blocked-cell patience should scale with footprint size.

## 2026-03-15 Mining Area-Dig Blocked-Cooldown Patience Milestone

- Re-centered the desktop cycle on the same mining slice again: area dig could already choose reachable blocks first and stop truthfully on impossible remainders, but it still used the old generic 30-tick no-target timeout while temporarily blocked footprint cells were cooling down.
- This changes live behavior in a player-testable way:
  - `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` now keep the area task alive long enough for blocked cells to reopen instead of abandoning the whole footprint too early,
  - mixed footprints with a temporarily stalled cell no longer collapse into a premature no-target failure while blocked-target evidence is still active,
  - single-target mining keeps the old short no-target timeout, so the extra patience only applies to real area-dig footprints.
- Wired the loop through search-exhaustion handling:
  - `DigController` now uses `searchExhaustionAbortThreshold(...)` and `shouldAbortForSearchExhaustion(...)` instead of the old fixed 30-tick search timeout,
  - area-dig tasks with active blocked-target evidence now wait 120 ticks, which covers the blocked-target cooldown window before giving up,
  - `DigControllerProgressTest` now covers the new area-specific search patience threshold.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification before the desktop lane can rotate, especially for area-dig utterances where temporarily blocked cells should reopen before the footprint is abandoned.

## 2026-03-15 Mining Area-Dig Tool-Blocked Remainder Stop Milestone

- Re-centered the desktop cycle on the same mining slice again: area dig now preferred reachable blocks first, but once only impossible remainder blocks were left it could still latch onto one of them and fail as if the task had not already made visible progress.
- This changes live behavior in a player-testable way:
  - `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` now stop as partial area-clearing results once the reachable portion of the footprint is exhausted,
  - mixed footprints no longer need one final impossible target lock-on before the runtime can report that the remaining blocks need a stronger tool,
  - the same runtime still reports a direct tool-blocked failure when the area was impossible from the start, so truthful tool gating remains intact.
- Wired the loop through area-dig stop handling:
  - `DigController.findAreaDigTarget(...)` now records a pending `tool-blocked remainder` summary when the footprint has matching blocks but none are currently attemptable,
  - the tick loop now fails immediately from that pending area-remainder state instead of waiting for a fresh impossible target dispatch,
  - `DigControllerProgressTest` now covers the new area-remainder summary and the partial-progress wording built on top of it.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification before the desktop lane can rotate, especially for area-dig utterances where reachable progress should stop immediately with a truthful partial tool-blocked remainder.

## 2026-03-15 Mining Area-Dig Tool-Aware Selection Milestone

- Re-centered the desktop cycle on the same mining slice again: single-target selection was already tool-aware, but area dig and flatten still chose impossible blocks inside the footprint before checking whether any clearable block was available.
- This changes live behavior in a player-testable way:
  - `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` now keep clearing tool-reachable blocks in the requested area instead of false-starting on an impossible block one tick earlier,
  - mixed footprints now prefer blocks that the held tool or an available inventory upgrade can actually break,
  - when the footprint only has impossible blocks left, the runtime still falls back to the existing truthful tool failure instead of pretending the area is complete.
- Wired the loop through area target selection instead of widening dialogue:
  - `DigController.findAreaDigTarget(...)` now separates attemptable and fallback area candidates, preferring attemptable candidates across active columns, frontier columns, worklist columns, and broad footprint scans,
  - `findAreaDigTargetForColumn(...)` now distinguishes `tool-reachable now` from `matching but impossible`, which lets area selection keep progress moving without lying about completion,
  - `DigControllerToolSelectionTest` now covers attemptable-area-candidate preference directly.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification before the desktop lane can rotate, especially for area-dig utterances in mixed footprints where reachable blocks should be cleared before impossible ones trigger a truthful stop.

## 2026-03-15 Mining Block-Count Progress Alignment Milestone

- Re-centered the desktop cycle on the same mining slice again: bounded mining had already improved count recovery and stop alignment, but runtime progress still mixed requested block count with collected item count.
- This changes live behavior in a player-testable way:
  - `돌 3개 캐`, `철광석 두 개 캐`, and `레드스톤 두 개 캐` now progress in broken-block units instead of collected-item units,
  - partial stop and completion summaries now report the same unit the player asked for,
  - block-count requests no longer drift toward item-count behavior when drops differ from the broken block one-to-one.
- Wired the loop through runtime progress accounting:
  - `DigController.progressTowardsRequestedAmount(...)` now uses verified block removal for dig-task progress,
  - `hasReachedRequestedAmount(...)`, interruption handling, and completion summaries now stay on the same verified block-count basis,
  - prior pickup-wait and partial-progress fixes remain in place on top of the corrected progress unit.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification before the desktop lane can rotate, especially for block-count utterances that should stop by verified broken-block count.

## 2026-03-15 Mining Multi-Drop Ore Count Truthfulness Milestone

- Re-centered the desktop cycle on the same mining slice again: bounded mining could now preserve partial progress and stop at requested count more cleanly, but multi-drop ores still measured progress in raw dust/items instead of requested ore blocks.
- This changes live behavior in a player-testable way:
  - `레드스톤 두 개 캐`, `레드스톤 세 개 캐`, and `청금석 두 개 캐` no longer risk completing after a single ore because one block dropped several items,
  - requested-count truthfulness for redstone/lapis mining now tracks broken ore count rather than dust count,
  - the same runtime still falls back to verified block removal, so pickup lag does not reintroduce the old early-stop bug for these ores.
- Wired the loop through runtime count normalization:
  - `DigController.progressTowardsRequestedAmount(...)` now divides inventory delta by expected per-block drop units for multi-drop ores,
  - `expectedProgressUnitsPerTarget(...)` centralizes the ore-count normalization for redstone and lapis,
  - requested-count completion continues to use the combined verified-or-collected progress basis after normalization.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification before the desktop lane can rotate, especially for redstone/lapis utterances that should stop by ore count rather than dust count.

## 2026-03-15 Mining Requested-Count Stop Alignment Milestone

- Re-centered the desktop cycle on the same mining slice again: bounded mining could now preserve partial progress, but its completion gate still leaned too hard on inventory pickup and could keep digging extra blocks while drops were catching up.
- This changes live behavior in a player-testable way:
  - `돌 3개 캐`, `철광석 두 개 캐`, and `저 블록 세 개 깨` no longer need inventory pickup to catch up before the runtime stops selecting new dig targets,
  - once the requested count is already satisfied by verified block removal, the companion now waits on pending pickup instead of over-digging into a fourth block,
  - completion summaries now report the same verified-progress basis that the stop condition uses, so bounded mining end states stay closer to what the player actually saw happen.
- Wired the loop through runtime stop alignment:
  - `DigController.hasReachedRequestedAmount(...)` now uses the combined verified-or-collected progress basis,
  - the runtime now holds position for pending drop recovery once requested-count completion is already satisfied,
  - `hasCompletedDigTask(...)` waits for pending drop recovery to clear before finishing, which prevents premature completion while still blocking further over-digging.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification before the desktop lane can rotate, especially for bounded mining that should stop at the requested count while drops are still pending.

## 2026-03-15 Mining Failure Progress Preservation Milestone

- Re-centered the desktop cycle on the same mining slice again: explicit target routing, deictic anchors, and bounded count recovery were already stronger, but bounded mining still lost truthful partial progress whenever inventory pickup lagged behind verified block removal.
- This changes live behavior in a player-testable way:
  - `돌 3개 캐`, `철광석 두 개 캐`, and `저 블록 세 개 깨` no longer risk sitting in a danger-pause loop forever after partial progress,
  - if one or more requested blocks were already broken but drops were not yet recovered, interruption paths now preserve that verified progress for truthful partial stop/cleanup,
  - multi-count mining now aborts sooner after partial verified progress than it does before any progress exists, which keeps bounded mining closer to what the player actually sees in-world.
- Wired the loop through runtime progress accounting instead of widening dialogue:
  - `DigController` now computes a failure-side progress value that takes the max of inventory delta and verified block removal,
  - danger-pause abort thresholds now distinguish single-target mining, bounded mining with no progress yet, and bounded mining that already has verified progress or pending drop recovery,
  - failure cleanup/storage follow-up now keys off verified failure progress rather than raw inventory delta only.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification before the desktop lane can rotate, especially for bounded mining that gets interrupted after partial verified removal.

## 2026-03-15 Mining Heuristic Dig Routing Milestone

- Re-centered the desktop cycle on the same mining slice again: explicit targets, deictic anchors, and bounded count recovery were stronger already, but the heuristic dialogue fallback still failed to route several real mining utterances into `DIG_TERRAIN`.
- This changes live behavior in a player-testable way:
  - `돌 3개 캐`, `철광석 두 개 캐`, and `저 블록 세 개 깨` now resolve to real mining intents on fallback instead of dropping to generic chat behavior,
  - `break four blocks there` now keeps its bounded mining request on the fallback path as well as the action/model path,
  - fallback mining now shares the same terrain-task normalization entry point as `ActionRegistry`, so explicit target families do not drift between dialogue parsing and runtime digging.
- Wired the loop through heuristic parsing and shared mining normalization:
  - `KoreanIntentHeuristics` now detects explicit mining requests, extracts bounded count from digits/Korean words/English words, and emits `DIG_TERRAIN` with mining-family metadata,
  - deictic mining utterances stay on `dig_here`, while named terrain utterances reuse `ActionRegistry.inferDigTaskFromGatherTarget(...)` for the actual runtime task string,
  - `ActionRegistry.inferDigTaskFromGatherTarget(...)` is now public so the fallback path and runtime path stay aligned instead of duplicating mapping logic.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification before the desktop lane can rotate, especially for bounded fallback utterances that mix explicit target/count/deictic cues.

## 2026-03-15 Mining Requested Count Recovery Milestone

- Re-centered the desktop cycle on the same mining slice again: explicit targets and deictic anchors were already improved, but bounded mining requests still degraded to a single-block runtime when planner slots omitted `item_count`.
- This changes live behavior in a player-testable way:
  - `돌 3개 캐`, `철광석 두 개 캐`, and `저 블록 세 개 깨` no longer default to `1` just because count was missing from planner params,
  - `break four blocks there` now keeps the same bounded amount through the dig runtime instead of behaving like a one-block anchored dig,
  - square-area utterances still recover their footprint count, but now generic bounded-count mining requests and area requests share one count-recovery path.
- Wired the loop through action-time grounding instead of adding a separate planner path:
  - `ActionRegistry` now resolves requested dig amount from explicit `item_count` first, then from original utterance digits, Korean count words, English count words, or square-area text,
  - the recovered count is applied to both direct `DIG_TERRAIN` actions and `GATHER_RESOURCE` dig reroutes,
  - `DigController` continues to use the same verified progress / truthful stop helpers, but now it receives the player's real bounded count more often.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for the new bounded-count utterances before the desktop lane can rotate away from mining.

## 2026-03-15 Mining Deictic Terrain Anchor Milestone

- Re-centered the desktop cycle on the same mining slice: explicit target-family matching was improved already, but the runtime still lost deictic location cues and fell back to generic nearby scanning.
- This changes live behavior in a player-testable way:
  - `거기 블록 하나만 캐`, `이 앞에 있는 블록 깨`, and `저 블록 하나 캐` now preserve a live terrain anchor from the player's look direction instead of searching any nearby matching block,
  - `break that block` style commands now share the same anchored mining path as Korean deictic utterances,
  - terrain anchor state now survives task carryover because it is stored in behavior state and entity NBT instead of being dropped after queue sync.
- Wired the loop through command-time grounding and runtime execution:
  - `ActionRegistry` now resolves a deictic terrain anchor from explicit params, player look raycast, or a short forward fallback before arming `DIG_TERRAIN`,
  - `CompanionBehaviorSettings` and `CompanionEntity` now keep `requestedTerrainAnchor` alive across runtime task state and serialization,
  - `DigController` now prioritizes anchored target selection before generic vein/frontier search for non-area mining tasks.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - Single-target mining now retains deictic location, but the next visible mining gap is still requested-count progress / truthful stop plus manual `runClient` verification.

## 2026-03-15 Mining Explicit Target Runtime Gate Milestone

- Re-centered the desktop cycle on `mining.single_target.break_collect_verify.v1`: explicit mining requests for dedicated blocks were already parsed and routed, but the runtime dig gate still only admitted a narrow generic terrain whitelist.
- This changes live behavior in a player-testable way:
  - `dig blackstone near player`, `dig basalt near player`, and `dig end stone near player` style requests can now reach the real dig target selection and verified break path instead of aborting early with no valid target,
  - generic `mine stone near player` now stays on actual stone/cobble/deepslate blocks instead of accidentally matching `redstone_ore` through naive substring overlap,
  - dedicated terrain blocks that were already exposed through task resolution now share the same verified single-target mining loop rather than being stranded behind a generic dig-only gate.
- Wired the loop through the existing mining runtime instead of adding a parallel path:
  - `DigController.isDiggableForTask(...)` now treats explicit terrain tasks as runtime-eligible when their normalized block path matches the requested terrain target,
  - `DigController.matchesTerrainKeyForTask(...)` now compares normalized block paths and narrows generic stone/sand/dirt matching so explicit mining requests pick the intended family more reliably,
  - `DigControllerProgressTest` now covers explicit non-ore mining targets and the stone-vs-redstone regression.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - Explicit non-ore single-target mining now reaches runtime selection, but `runClient` manual verification is still pending and high-tier tool truthfulness for blocks like obsidian remains a later mining follow-up.

## 2026-03-14 Role Reasoning Summary Family Group Competition Milestone

- Re-centered the cycle on the next blocker after planner-visible exact `role reasoning summary family-group/trend` citation: the companion now aggregates repeated exact family-group outcomes into a higher-level `family-group competition` layer instead of letting long-run role reasoning depend only on exact group ids.
- This changes live behavior in a player-testable way:
  - if repeated play keeps confirming the same `target` reasoning style while exact family-group ids churn underneath, those exact groups now feed a shared competition object, so the companion should keep target habits stable longer across family-group variation,
  - if several `method` family-groups fail in the same broad action stem, that failure now converges into a shared method-side competition caution, so similar future loops should replace brittle execution style faster than relearning each exact group independently,
  - because planner retrieval now sees `role reasoning family-group competition` objects in addition to exact groups and trends, repeated play should make long-run target/method/stop role styles feel more durable than exact family-group reinforcement alone.
- Wired the loop through retrieval and runtime reinforcement:
  - `CompanionMemoryStore` now derives persistent `role_reasoning_summary_family_group_competition_*` strategy values from exact family-group outcomes,
  - exact family-group citation reinforcement now also records higher-level competition values before flowing into family-trend memory,
  - semantic planning context now summarizes positive and cautionary role-reasoning family-group competitions directly from strategy memory,
  - retrieval bundles now emit `cluster_role_reasoning_summary_family_group_competition` components and group ranking now includes competition bias, so planner ranking changes before exact citation churn would otherwise relearn from scratch.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Role-reasoning family-group competition now exists in retrieval and direct reinforcement, but planner/runtime still cite mainly exact family-group/trend ids rather than exact competition ids. The next gap is making planner-visible citations and runtime attribution available for exact role-reasoning family-group competition ids so those higher-level role styles can be reinforced as first-class objects.

## 2026-03-14 Planner-Visible Role Reasoning Summary Family Group/Trend Citation Milestone

- Re-centered the cycle on the next blocker after persistent `role reasoning summary family-group/trend` memory: the companion now carries exact family-group and family-trend ids through planner-visible structured output, runtime task params, episode memory, and direct outcome attribution instead of leaving those longer-lived role styles as retrieval-only background context.
- This changes live behavior in a player-testable way:
  - if repeated play keeps showing that the same `target` reasoning style works even while exact summary-family ids churn underneath, those exact target-side family-group/trend ids now get runtime credit directly and should keep stable target habits longer across summary-family churn,
  - if the `method` reasoning style keeps failing while the target remains right, the exact method-side family-group/trend ids now lose trust directly, so similar future loops should replace brittle execution style faster without discarding the good target-side reasoning,
  - because planner action bindings and step-role citations can now name exact `role reasoning summary family-group/trend` ids and runtime result attribution feeds those same ids back into strategy memory, repeated play should make target/method/stop role styles feel more durable than exact family-id reinforcement alone.
- Wired the loop end-to-end:
  - `PlannerLoop` now exposes exact `cluster_role_reasoning_summary_family_group[_trend]` fields for action bindings in planner-visible context,
  - `output_schema.json`, `companion_system_prompt.txt`, `DialoguePlanStep`, `ActionClusterBinding`, and `OpenAiDialogueModelClient` now carry exact family-group/trend ids for top-level action bindings and step-role citations,
  - `LearningEpisodeTracker` and `LearningEpisodeOutcome` now preserve the last step's family-group/trend citations through task recording, episode finishing, and NBT persistence,
  - `CompanionMemoryStore` now parses, records, and reinforces exact role-reasoning-summary family-group/trend ids from task outcomes, episode outcomes, satisfaction signals, and planner action-binding attribution.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Exact role-reasoning-summary family-group/trend ids are now planner-visible and runtime-attributed, but long-run adaptation still happens mostly at exact id scope. The next gap is aggregating repeated exact group/trend outcomes into higher-level role reasoning competition/trend objects that planner can cite directly so role styles survive exact family-group churn more gracefully.

## 2026-03-14 Persistent Role Reasoning Summary Family Group/Trend Milestone

- Re-centered the cycle on the next blocker after planner-visible exact `role reasoning summary family` citation: the companion now aggregates repeated exact family outcomes into longer-lived `family-group` and `family-trend` memory instead of leaving long-run role reasoning at exact family-id scope.
- This changes live behavior in a player-testable way:
  - if repeated play keeps confirming the same `target` reasoning family across nearby exact family churn, those exact families now feed a shared role/action-group family-group, so the companion should keep stable target habits longer even when exact cited family ids shift,
  - if several exact `method` families fail in the same action group, that failure now converges into a shared method-side caution group and then a broader role trend, so similar future loops should replace brittle execution style faster than relearning each exact family separately,
  - because semantic planning context and retrieval now expose `role reasoning family groups` and `role reasoning family trends`, repeated play should make target/method/stop role styles feel more durable than exact family-id reinforcement alone.
- Wired the loop through planner-visible memory:
  - exact role-reasoning-summary family reinforcement in `CompanionMemoryStore` now also records higher-level family-group and family-trend strategy values,
  - semantic planning context now summarizes positive and cautionary role-reasoning family groups/trends directly from strategy memory,
  - retrieval bundles now emit `cluster_role_reasoning_summary_family_group` and `cluster_role_reasoning_summary_family_trend` components so those long-run role styles can compete above exact family ids.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Role-reasoning family groups/trends now compete in retrieval, but planner/runtime still cite and reinforce mostly exact family ids. The next gap is making planner-visible citations and runtime attribution available for exact family-group/trend ids too so those longer-lived role styles can be reinforced as first-class objects.

## 2026-03-14 Planner-Visible Role Reasoning Summary Family Citation Milestone

- Re-centered the cycle on the next blocker after persistent `role reasoning summary family` memory: the companion can now carry exact summary-family ids through planner-visible structured output and reinforce those same family objects directly from runtime task, episode, satisfaction, and action-binding outcomes.
- This changes live behavior in a player-testable way:
  - if repeated play keeps confirming the same `target` reasoning family for gather-like or inventory-like actions, that exact family id now gets runtime credit directly and should keep the target habit stable longer even when nearby exact summary ids churn,
  - if the target stays right but the `method` reasoning family keeps failing, that exact method-family id now loses trust directly, so similar future loops should swap brittle execution style faster without discarding the good target family,
  - because planner steps, top-level action bindings, episode closure, and satisfaction updates now all feed exact `role reasoning summary family` ids, repeated play should make action-scoped target/method/stop reasoning feel more durable than exact summary-id reinforcement alone.
- Wired the loop end-to-end:
  - `output_schema.json`, `companion_system_prompt.txt`, `DialoguePlanStep`, `ActionClusterBinding`, and `OpenAiDialogueModelClient` now expose exact `*_cluster_role_reasoning_summary_family_citation` ids for steps and action bindings,
  - `ActionRegistry` already persists those citations into runtime task params and `PlannerLoop` already serializes them in planner-visible binding summaries,
  - `LearningEpisodeTracker` and `LearningEpisodeOutcome` now preserve the last step's family citations through task recording, episode finishing, and NBT persistence,
  - `CompanionMemoryStore` now parses, records, and reinforces exact role-reasoning-summary family ids from task outcomes, episode outcomes, satisfaction signals, and planner action-binding attribution.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Exact role-reasoning-summary families are now planner-visible and runtime-attributed, but the longer-run adaptation still happens mostly at exact family-id scope. The next gap is aggregating repeated exact family outcomes into more durable planner-visible family-group/trend competition so role reasoning styles survive exact family-id churn more gracefully.

## 2026-03-14 Persistent Role-History Family Group Milestone

- Re-centered the cycle on the next blocker after adaptive role-history family citation weighting: the companion now aggregates repeated exact role-history family outcomes into longer-lived `role-history family groups` instead of leaving long-run role reasoning at individual family-id competition.
- This changes live behavior in a player-testable way:
  - if repeated play keeps confirming the same `target` reasoning style while exact family ids churn underneath, those exact families now feed a shared target-role family-group, so the companion should keep stable target habits longer across family variation,
  - if several exact `method` families fail in the same action/context, that now converges into a shared method-family-group caution, so similar future loops should replace brittle methods faster than relearning each exact family separately,
  - because planner context and retrieval now expose `role-history family groups`, repeated play should make role-level reasoning styles feel more durable than exact family-id reinforcement alone.
- Wired the loop through planner-visible memory:
  - `CompanionMemoryStore` now derives persistent `role_history_family_group_*` strategy values from exact role-history family citation outcomes,
  - semantic planning context now summarizes positive and cautionary role-history family groups directly from strategy memory,
  - retrieval bundles now emit `cluster_evidence_role_history_family_group` components so long-run target/method/stop family styles can compete above individual family ids.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Role-history family groups now compete in retrieval, but planner/runtime still reinforce mostly exact family citations and infer the group secondarily. The next gap is letting planner cite and runtime attribute exact role-history family-group ids directly so long-run role reasoning groups can be reinforced as first-class objects.

## 2026-03-14 Adaptive Role-History Family Citation Weighting Milestone

- Re-centered the cycle on the next blocker after planner-visible `role-history family` citation: the companion no longer reinforces every cited role-history family with a fixed delta, and now adapts family reuse/caution pressure from repeated runtime outcomes.
- This changes live behavior in a player-testable way:
  - if repeated play keeps showing that the same `target`-role family works, that family now gains extra action/target-scoped pressure and should stay stable longer even when nearby exact citations churn,
  - if the same `method`-role family keeps failing, that family now loses pressure faster than before instead of decaying at the same fixed rate as a newly failing family,
  - because retrieval now ranks `cluster_evidence_role_history_family` components with family-specific citation bias, repeated play should make long-run target/method/stop reasoning styles diverge more clearly than before.
- Wired the loop through runtime attribution and retrieval:
  - `CompanionMemoryStore` now derives adaptive `role_history_family_citation_*` weights from exact family citation outcomes,
  - exact role-history family reinforcement now scales from prior family history instead of using only fixed deltas,
  - role-history family retrieval components now include family citation bias so repeated runtime success/failure changes future planner ranking directly.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Role-history family citations now adapt by repeated action/target outcome, but the learning still happens per exact family object. The next gap is aggregating repeated exact family outcomes into longer-lived planner-visible role-history family groups so role reasoning styles can compete above individual family ids.

## 2026-03-14 Persistent Role-History Family Milestone

- Re-centered the cycle on the next blocker after exact role-history cluster citation: the companion now aggregates repeated role-history cluster outcomes into longer-lived `role-history families` instead of leaving long-run role reasoning at isolated cluster-id competition.
- This changes live behavior in a player-testable way:
  - if repeated play keeps showing that the same `target` reasoning style works even while exact target-role cluster ids churn, those exact citations now accumulate into a reusable target-role family, so the companion should keep stable target habits longer across citation variation,
  - if the execution `method` reasoning keeps failing across several exact role-history clusters, that now converges into a shared method-family caution, so similar future loops should replace brittle methods faster instead of relearning each exact cluster separately,
  - if `stop/replan` role-history clusters repeatedly succeed in danger, those caution clusters now contribute to a shared stop-role family that competes in retrieval, so repeated play should make risk-aware stopping styles feel more durable than single-cluster reinforcement alone.
- Wired the loop through planner-visible retrieval and runtime reinforcement:
  - `CompanionMemoryStore` now derives persistent `role_history_family_*` strategy values from exact role-history cluster reinforcement,
  - semantic planning context now summarizes positive and cautionary role-history families directly from strategy memory,
  - retrieval bundles now emit `cluster_evidence_role_history_family` components so long-run target/method/stop reasoning styles can compete above single exact role-history cluster ids.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Role-history families now exist and compete in retrieval, but planner/runtime still cite mostly exact role-history cluster ids rather than family ids. The next gap is letting planner rely on exact role-history family citations directly so repeated execution results can reinforce or penalize the family object itself, not only the underlying cluster members.

## 2026-03-14 Role-History Cluster Citation Milestone

- Re-centered the cycle on the next blocker after persistent role-history clusters: the companion now carries exact `role-history cluster` ids through planner output, task params, episode memory, and runtime attribution instead of leaving long-run role reasoning as retrieval-only background context.
- This changes live behavior in a player-testable way:
  - if repeated play shows the `target` reasoning style is still right while the `method` reasoning style is wrong, those exact role-history cluster ids now diverge directly under runtime success/failure, so the companion should keep the target habit while replacing the method habit faster,
  - if a `stop/replan` role-history cluster repeatedly protects the companion in danger, that exact caution cluster now gets reinforced at task, episode, satisfaction, and action-binding paths and should reappear more decisively in future similar loops,
  - because planner output now carries exact role-history cluster citations at both action-binding and step-role scope, repeated play should make role-specific long-run reasoning styles feel more stable and less dependent on nearby exact motif churn.
- Wired the loop end-to-end:
  - `DialoguePlanStep`, `ActionClusterBinding`, parser, prompt, and schema now carry exact `*_cluster_role_history_citation` ids,
  - `ActionRegistry` now persists those role-history citations into runtime task params,
  - `LearningEpisodeTracker` and `LearningEpisodeOutcome` now preserve the last step's role-history citations through episode closure and NBT persistence,
  - `CompanionMemoryStore` now reinforces exact role-history cluster citations directly from task, episode, satisfaction, and action-binding runtime outcomes.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Exact role-history cluster ids now flow through planning and runtime attribution, but reinforcement still happens per exact citation more than per higher-level role-history family competition. The next gap is aggregating repeated role-history citation outcomes into persistent role-history families so long-run target/method/stop reasoning styles can compete above single cluster ids.

## 2026-03-14 Persistent Role-History Cluster Milestone

- Re-centered the cycle on the next blocker after role-specific evidence motif family memory: the companion now promotes repeated `target`, `method`, and `stop` motif-family outcomes into longer-lived persistent role-history clusters instead of leaving them as flat weight summaries.
- This changes live behavior in a player-testable way:
  - if repeated play keeps showing that the same `target` reasoning style picks the right resource, crop, or destination, that target-role history now survives as its own persistent cluster and should keep the target stable across later method churn,
  - if the target stays good but the execution `method` reasoning style keeps failing, the method-role history now decays separately as its own caution cluster, so similar future loops should swap methods sooner without discarding the good target habit,
  - if a `stop/replan` reasoning style repeatedly protects the companion in dangerous loops, that stop-role history now reappears as a first-class retrieval unit and should surface earlier than before in similar danger situations.
- Wired the loop through planner-visible retrieval:
  - `CompanionMemoryStore` now writes persistent `role_history_cluster_*` strategy values whenever role-level motif citations are reinforced,
  - semantic planning context now summarizes positive and cautionary role-history clusters directly from strategy memory,
  - retrieval bundles now emit `cluster_evidence_role_history` components so planner ranking can prefer long-run role-specific reasoning histories, not just exact motif ids or shallow family weights.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Role-history clusters now persist and compete in retrieval, but they are still derived from memory-store aggregation and planner consumes them as generic retrieval units. The next gap is making planner/runtime cite exact role-history cluster ids so selected target/method/stop reasoning styles can be reinforced or penalized directly at execution outcome time.

## 2026-03-14 Evidence Motif Memory Milestone

- Re-centered the cycle on the next blocker after adaptive evidence-unit weighting: the companion now groups repeated evidence-unit outcomes into higher-level evidence motifs instead of leaving long-run justification learning at isolated citation-id granularity.
- This changes live behavior in a player-testable way:
  - if several exact evidence reasons repeatedly support the same kind of good storage or gather behavior, they now collapse into a reusable `evidence motif`, so similar future situations should keep the good reasoning pattern even if the exact cited evidence id changes,
  - if several exact evidence reasons repeatedly fail in the same risky or player-resisted way, that now becomes an avoid motif, so the companion should stop reusing that style of reasoning faster across repeated play,
  - because persistent retrieval now includes `cluster_evidence_motif` components and structured clusters expose `evidence_motif`, repeated play should make long-run reasoning style shifts feel more stable than single-citation updates.
- Wired the loop through retrieval:
  - `CompanionMemoryStore` now aggregates persistent-cluster evidence into motif-level retrieval components,
  - structured persistent cluster context now includes the top evidence motif summary for each cluster,
  - retrieval bundles now let those motif-level justifications compete directly with exact evidence units and ordinary memories.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest`
- Remaining blocker:
  - Evidence motifs now exist as retrieval units, but planner/runtime still reinforce mostly exact evidence ids and action-local outcomes. The next gap is letting repeated outcomes reinforce the motif objects themselves more directly so long-run reasoning-style memory competes independently of the underlying exact citations.

## 2026-03-14 Adaptive Evidence-Unit Weighting Milestone

- Re-centered the cycle on the next blocker after evidence-backed cluster citation: the companion now adapts reinforcement strength for exact cluster-evidence units instead of updating every cited evidence reason with fixed deltas.
- This changes live behavior in a player-testable way:
  - if a `factor` evidence reason repeatedly explains successful action outcomes, that exact evidence unit now accumulates stronger reuse pressure and should reappear faster in future similar plans,
  - if a `bundle` or `cause` evidence reason keeps being attached to actions that fail or get resisted, that exact evidence unit now loses pressure faster than before, so repeated play should replace bad justifications sooner without deleting the entire parent cluster,
  - because cluster-evidence retrieval now reads adaptive evidence-unit bias, the companion should feel more selective about *which reason* inside a long-run cluster it trusts after many repetitions.
- Wired the loop through retrieval and reinforcement:
  - `CompanionMemoryStore` now tracks adaptive weights for exact evidence citation ids plus action/action-target and evidence-kind scopes,
  - exact evidence-citation reinforcement now scales from prior evidence history instead of using only fixed deltas,
  - `cluster_evidence` retrieval components now include evidence-unit bias in prior score so repeated success/failure of specific reasons can directly change future planner ranking.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
- Remaining blocker:
  - Evidence units now adapt by exact id and kind, but they still learn from single-step/task/task-family attribution. The next gap is aggregating repeated action-evidence outcomes into more durable evidence motifs so planner-visible reasons can compete at a higher semantic level than isolated citation ids.

## 2026-03-14 Evidence-Backed Cluster Citation Milestone

- Re-centered the cycle on the next blocker after factor-evidence-grounded cluster context: the companion can now cite and learn from exact evidence-backed persistent-cluster reasons instead of only citing cluster ids or prompt-visible summaries.
- This changes live behavior in a player-testable way:
  - if a `GATHER_RESOURCE` or `STORE_ITEMS_IN_CONTAINER` step keeps succeeding because one exact evidence-backed cluster reason was used, that exact evidence unit now gets reinforced directly and should reappear more consistently in future similar plans,
  - if a long-run cluster keeps being cited but the specific evidence-backed reason attached to it repeatedly leads to bad execution, that exact evidence unit now gets weakened directly, so repeated play should replace the bad justification sooner without throwing away every part of the cluster,
  - because `cluster_evidence` retrieval components now exist and planner output can bind them to actions/steps, repeated play should make "the right reason for using this cluster" persist more clearly than before.
- Wired the loop end-to-end:
  - `CompanionMemoryStore` now emits `cluster_evidence` retrieval components from persistent clusters and attaches factor/bundle/cause evidence metadata to them,
  - planner schema, prompt, parser, action registry, and episode tracking now carry exact evidence-backed cluster citations at step/action scope,
  - runtime task/episode/satisfaction attribution now directly reinforces or penalizes those exact evidence citation keys instead of only the parent cluster id.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
- Remaining blocker:
  - Exact evidence-backed cluster reasons are now cited and reinforced, but cluster-evidence attribution still follows fixed reinforcement weights. The next gap is learning which evidence kinds deserve stronger or weaker reinforcement from repeated runtime consequence patterns instead of keeping those evidence-unit deltas hand-tuned.

## 2026-03-14 Factor-Evidence Grounded Persistent Cluster Context Milestone

- Re-centered the cycle on the next blocker after factorized action-cluster weighting: the companion now exposes why a long-run cluster is being reused or avoided by attaching factor evidence and repeated bundle traces to planner-visible persistent cluster context.
- This changes live behavior in a player-testable way:
  - if a storage cluster keeps winning mainly because `destination secured` repeats, the planner now sees that destination-weighted reason next to the cluster instead of only a score, so similar storage situations should reuse that cluster more decisively,
  - if a gather or carry cluster keeps failing because `risk` or `player resistance` dominates, that factor evidence now appears with the cluster, so repeated play should make the companion back away from that long-run family faster instead of over-trusting generic success history,
  - because structured persistent cluster context now includes `factor_evidence`, `episode_bundle`, and `cause_evidence`, long-run learning should feel less like opaque bias and more like stable case-based behavior differences after repeated play.
- Wired the loop through planner-facing memory:
  - `CompanionMemoryStore` now augments planner-visible persistent cluster context with factorized evidence summaries,
  - persistent cluster retrieval metadata now carries repeated episode-bundle and cause-evidence traces for each cluster,
  - planner-facing structured cluster context is now grounded in repeated motif bundles rather than only compact cluster summaries.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest`
- Remaining blocker:
  - Persistent clusters now carry factor evidence and repeated bundle traces, but the evidence still hangs off prompt-visible summaries. The next gap is letting planner output cite those cluster evidence units more explicitly so runtime result attribution can reinforce or weaken specific factor-evidence-backed cluster choices directly.

## 2026-03-14 Factorized Action-Cluster Consequence Weighting Milestone

- Re-centered the cycle on the next blocker after adaptive action-cluster attribution weighting: the companion now learns action-cluster pairings from separated consequence factors instead of collapsing repeated runtime outcomes into a single adaptive scalar.
- This changes live behavior in a player-testable way:
  - if the same `STORE_ITEMS_IN_CONTAINER` cluster keeps succeeding mainly because items really arrive at a secure destination, destination factor pressure now rises faster than generic success pressure, so similar future storage situations should converge on that cluster sooner,
  - if a `GATHER_RESOURCE` cluster succeeds in raw task completion but repeatedly draws resistant player feedback or high danger cost, those factor weights now push against blind reuse, so the companion should stop over-reusing brittle gather loops sooner,
  - because persistent cluster retrieval now reads separate `resource`, `destination`, `feedback`, and `risk` weights, repeated play should make the companion distinguish "worked because it was profitable" from "worked because the player accepted it" from "worked only in low-risk conditions."
- Wired the factorized learning loop through runtime memory:
  - `CompanionMemoryStore` now records per-factor adaptive weights for action-cluster bindings at exact action, target, and action-family scopes,
  - action-cluster adaptive scaling now incorporates those factor weights instead of only generic action/target reinforcement,
  - persistent cluster citation bias now reads the factorized weights so future planning is influenced by what kind of consequence repeatedly made a cluster useful or harmful.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest`
- Remaining blocker:
  - Action-cluster weighting is now factorized, but the factors are still hand-shaped from compact runtime summaries. The next gap is grounding those factor weights in richer repeated evidence bundles so planner-visible long-run clusters can point back to concrete consequence traces rather than only aggregated factor pressure.

## 2026-03-14 Adaptive Action-Cluster Attribution Weighting Milestone

- Re-centered the cycle on the next blocker after direct runtime action-cluster attribution: the companion now adapts action-cluster reward strength from repeated outcomes instead of relying only on fixed reinforcement coefficients.
- This changes live behavior in a player-testable way:
  - if a specific action-cluster pairing keeps succeeding, that pairing now not only gains direct reinforcement but also accumulates adaptive action/target weights, so the same long-run family rises faster the next time the action is considered,
  - if a cluster-action pairing becomes overconfident and then starts failing, the penalty now scales up faster instead of shrinking that pairing with the same fixed amount every time,
  - because persistent cluster ranking now reads those adaptive action/target weights, repeated play should make successful action families converge faster and brittle overfit pairings collapse faster.
- Wired the loop through attribution and retrieval:
  - `CompanionMemoryStore` now records adaptive action-cluster weights keyed by exact cluster id plus action/action-target binding,
  - runtime action-cluster attribution now computes an adaptive reinforcement scale from prior action-binding evidence instead of only using fixed deltas,
  - persistent cluster ranking now reads those adaptive action/target weights in addition to the older citation bias, so learned long-run families influence future planning more strongly when repeated evidence supports them.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Adaptive weighting now exists for action-cluster pairings, but it still learns from compact scalar outcome signals rather than richer factorized consequence traces. The next gap is letting resource gain/loss, destination security, danger cost, and player reaction each shape action-cluster weighting separately instead of collapsing them into one adaptive scalar.

## 2026-03-14 Runtime Result Attribution For Action-Cluster Bindings Milestone

- Re-centered the cycle on the next blocker after top-level action-to-cluster binding: the companion now updates exact persistent cluster ids directly from runtime action outcome attribution instead of depending only on step-param projection.
- This changes live behavior in a player-testable way:
  - if the planner repeatedly binds the same long-run cluster to the same selected action and runtime confirms success, that exact action-bound cluster now gains direct reinforcement even before step-level citation parsing is considered,
  - if the same action keeps being paired with a bad cluster and runtime fails, that exact binding now loses pressure directly and should stop reappearing sooner in future similar situations,
  - because planner action-cluster bindings are now preserved in behavior state and consumed by task, episode, and satisfaction attribution, repeated play should make successful long-run action families feel more durable and failed action-cluster pairings decay faster.
- Wired the loop through runtime state and learning:
  - `CompanionBehaviorSettings` now stores current and completed planner action-cluster bindings alongside relied memory components,
  - `PlannerLoop` now persists the planner’s top-level `actionClusterBindings` into behavior settings,
  - `CompanionMemoryStore` now parses those bindings directly and applies exact cluster-id reinforcement/penalty for task, episode, and satisfaction outcomes using action-bound attribution instead of only step-param projection.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Action-bound runtime attribution is now direct, but the reward shaping is still mostly hand-weighted at the memory store layer. The next gap is learning stronger action-cluster attribution weights from repeated outcomes and action families instead of relying mainly on fixed reward coefficients.

## 2026-03-14 Action-To-Cluster Binding Milestone

- Re-centered the cycle on the next blocker after selected step cluster binding: the companion now accepts planner-visible top-level bindings from selected actions to exact persistent cluster ids instead of relying only on embedded step citation arrays.
- This changes live behavior in a player-testable way:
  - if the planner repeatedly chooses a specific long-run cluster as the main basis for a specific selected action, that exact action-to-cluster link now survives more cleanly into execution and future learning,
  - if an action keeps being paired with the wrong cluster, that explicit binding now flows into the same step-bound learning path and should lose pressure faster across repeated play,
  - because `action_cluster_bindings` now exist at the planner boundary and are merged into task params, repeated play should make the companion’s long-run action preferences feel less noisy and less dependent on only per-step embedded citations.
- Wired the loop through planner parsing and runtime:
  - added `ActionClusterBinding` as a first-class structured object,
  - `DialogueIntent` now carries top-level `actionClusterBindings`,
  - `OpenAiDialogueModelClient` now parses `action_cluster_bindings` from model output,
  - `ActionRegistry` now merges matching top-level action-cluster bindings into step params so executor/result learning can still consume a single runtime path,
  - `output_schema.json` and `companion_system_prompt.txt` now require/describe top-level `action_cluster_bindings`.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Action-to-cluster bindings now exist at the planner boundary, but executor/result telemetry still reads them only after they are merged into step params. The next gap is preserving that top-level binding more explicitly through runtime result attribution so one action’s outcome can update its exact cluster binding without depending on step param projection alone.

## 2026-03-14 Selected Step Cluster Binding Milestone

- Re-centered the cycle on the next blocker after step-bound persistent cluster citation: the companion now distinguishes the main cluster chosen for a step from other co-cited clusters and learns from that explicit binding.
- This changes live behavior in a player-testable way:
  - if a multi-step loop repeatedly succeeds because one exact persistent cluster was the main choice for a specific step, that selected cluster now gets a stronger update than the other co-cited clusters,
  - if the planner keeps citing several clusters but repeatedly chooses the wrong main one for a step, that selected cluster now loses pressure faster while the merely co-cited clusters are penalized less,
  - because step outcomes now preserve `selected_*_cluster_citation` through task execution and episode completion, repeated play should make the companion keep the right learned cluster for a good step while dropping the wrong main cluster faster on a bad step.
- Wired the loop through schema, execution, and learning:
  - `DialoguePlanStep`, `OpenAiDialogueModelClient`, `output_schema.json`, and `companion_system_prompt.txt` now support `selected_cluster_citation`, `selected_target_cluster_citation`, `selected_method_cluster_citation`, and `selected_stop_condition_cluster_citation`,
  - `ActionRegistry` now writes those explicit selected-cluster bindings into task params,
  - `LearningEpisodeTracker` and `LearningEpisodeOutcome` now persist those selected step-cluster bindings across episode serialization,
  - `CompanionMemoryStore` now weights step-bound cluster learning asymmetrically: the explicitly selected cluster gets stronger reward/penalty while non-selected co-cited clusters receive reduced influence.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Step learning now knows the selected main cluster, but planner output still does not expose a dedicated structured mapping from selected action ids to selected cluster ids at the top level. The next gap is returning an explicit action-to-cluster binding object so executor/result telemetry can update long-run cluster learning without relying only on per-step embedded fields.

## 2026-03-14 Step-Bound Persistent Cluster Citation Milestone

- Re-centered the cycle on the next blocker after cluster-aware planner citation: the companion now binds exact persistent cluster ids to individual plan steps instead of only citing them at whole-plan scope.
- This changes live behavior in a player-testable way:
  - if the planner repeatedly uses the same long-run cluster for a specific step such as `gather wood` or `store bulk items`, that exact cluster now receives stronger step-scoped reinforcement when the step succeeds,
  - if a step-bound cluster keeps being cited for the wrong target or the wrong method, that exact cluster now gets step-scoped penalty and should lose pressure faster in future similar steps,
  - because step tasks now carry explicit cluster-citation bindings through execution, repeated play should make the companion keep the good parts of a multi-step loop while replacing the bad step-specific cluster guidance sooner.
- Wired the loop through schema, planning, task execution, and learning:
  - `DialoguePlanStep`, `OpenAiDialogueModelClient`, `output_schema.json`, and `companion_system_prompt.txt` now support explicit `cluster_citations`, `target_cluster_citations`, `method_cluster_citations`, and `stop_condition_cluster_citations`,
  - `ActionRegistry` now writes those bindings into task params so runtime execution knows which persistent cluster ids were attached to each step,
  - `LearningEpisodeTracker` and `LearningEpisodeOutcome` now persist those step-bound cluster ids across episode completion,
  - `CompanionMemoryStore` now records stronger exact-cluster influence for step-bound task, episode, and satisfaction outcomes, feeding back into persistent cluster ranking.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Step-bound persistent clusters now survive planning and execution, but planner output still does not explicitly say which selected action relied on which cluster id as a structured action-to-cluster mapping. The next gap is returning that binding directly from the planner output instead of inferring it from citation arrays alone.

## 2026-03-14 Cluster-Aware Planner Citation Milestone

- Re-centered the cycle on the next blocker after planner-facing structured cluster context: the companion now reinforces or weakens persistent long-run experience clusters by exact cited cluster identity instead of only by generic component summary text.
- This changes live behavior in a player-testable way:
  - if the planner repeatedly cites the same persistent cluster in a matching `action + target` situation and that plan succeeds, that exact cluster family now gains direct citation bias and should reappear more aggressively in future similar situations,
  - if the planner cites a persistent caution cluster and the resulting plan still fails, that exact cited cluster now loses pressure more directly instead of hiding inside generic summary-level influence,
  - because persistent cluster retrieval now reads cluster-id-specific base/action/target citation bias, repeated play should make long-run learned families feel more stable and more explicitly tied to what the planner actually relied on.
- Wired the loop through actual learning:
  - `CompanionMemoryStore` now records `persistent_cluster_citation_*` strategy values keyed by exact cluster id plus optional action/target scope whenever relied `cluster` components are reinforced or penalized,
  - persistent cluster retrieval now adds cluster-id citation bias during ranking, so cited long-run families can directly outrank loosely related memories in future similar situations,
  - cluster retrieval components now also carry their cluster-id citation bias in prior score so planner-visible bundle ordering reflects repeated successful reliance on the same persistent family.
- Planner prompt grounding was tightened:
  - `PlannerLoop` now explicitly tells the planner to return exact retrieval-component ids for persistent clusters in `memory_citations`,
  - cluster reliance telemetry now records the retrieval-component key alongside the structured cluster description, making it clearer which long-run family the planner actually used.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The planner now cites and reinforces persistent cluster ids more directly, but the LLM boundary still mostly sees those clusters through prompt text sections. The next gap is making cluster citation and reliance more explicitly structured end-to-end so planning output can bind selected actions to exact persistent cluster ids with less string mediation.

## 2026-03-14 Planner-Facing Structured Cluster Context Milestone

- Re-centered the cycle on the next blocker after native structured cluster state: the companion now exposes persistent cluster learning to the planner as a dedicated structured context section instead of only hiding it inside semantic summary strings.
- This changes live behavior in a player-testable way:
  - if a long-run learned cluster strongly matches the current situation, the planner now sees its structured fields explicitly and should reuse that long-run family more consistently,
  - if a persistent caution cluster matches the current danger/support context, the planner now sees that structured caution directly and should move away from that family sooner,
  - because the planner prompt now includes `Structured persistent clusters`, repeated play should make long-term learned behavior differences more visible and more stable at the LLM decision boundary.
- Wired the loop through retrieval and planning:
  - `CompanionMemoryStore.summarizeStructuredPersistentClusterContext(...)` now emits compact structured cluster entries from native cluster objects,
  - `PlannerLoop.buildPlannerPrompt(...)` now includes that structured cluster block in the prompt,
  - `formatPlannerPromptForTest(...)` was extended so planner prompt regression coverage continues through the new structured-cluster section.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The planner now sees structured cluster context, but cluster selection still flows through bundle summaries and plain string prompt sections. The next gap is making planner-side cluster selection and telemetry more explicitly structured so the LLM can cite and rely on cluster ids with less string reformatting.

## 2026-03-14 Native Structured Cluster State Milestone

- Re-centered the cycle on the next blocker after typed persistent cluster components: the companion now builds persistent cluster retrieval from native structured cluster objects instead of reconstructing cluster metadata from serialized summary text.
- This changes live behavior in a player-testable way:
  - if a long-run learned cluster matches the current task family and embodied context, that cluster is now ranked from its native fields and should reappear more consistently across repeated play,
  - if a cluster only loosely matches the current situation, it now loses pressure based on direct field mismatch rather than fragile summary parsing,
  - because cluster metadata now comes from the original structured cluster object, repeated play should make long-run learned families feel more stable and less sensitive to prompt-text formatting drift.
- Wired the loop through retrieval:
  - `collectPersistentClusterObjects(...)` now produces native structured cluster objects that are reused by persistent-cluster planning context and retrieval bundle construction,
  - `buildPersistentClusterComponents(...)` now populates `RetrievalComponent` metadata directly from `PersistentMotifClusterSummary.metadata()` instead of parsing summary strings,
  - `rankPersistentClusterObjects(...)` now scores cluster objects directly with `clusterFeatureScore(PersistentMotifClusterSummary, ...)` before they are serialized for planner context.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
  - note: the first `build` attempt hit the existing transient Gradle daemon/cache lock symptom and produced broad symbol errors; immediate rerun succeeded without code changes.
- Remaining blocker:
  - Cluster state is now native and structured, but retrieval ranking still ultimately serializes cluster objects back into summaries for planner-visible context. The next gap is carrying richer cluster objects deeper into planner-side selection and telemetry so less of the learning loop depends on string serialization at the LLM boundary.

## 2026-03-14 Typed Persistent Cluster Object Retrieval Milestone

- Re-centered the cycle on the next blocker after structured cluster feature ranking: the companion now carries persistent clusters through retrieval as typed components with attached metadata instead of only as metadata-bearing strings.
- This changes live behavior in a player-testable way:
  - if a long-lived learned cluster matches the current task family and embodied context, that cluster now enters retrieval with explicit metadata fields and can be matched more reliably than before,
  - if a persistent cluster is only loosely related, it no longer depends entirely on summary text parsing and is less likely to over-influence planning in the wrong context,
  - because cluster memories now travel with typed metadata inside `RetrievalComponent`, repeated play should make long-run learned families influence planning more stably and more accurately.
- Wired the loop through retrieval:
  - `RetrievalComponent` now carries a `JsonObject metadata` field while preserving the old 4-argument constructor for compatibility,
  - `buildRetrievalComponents` now populates cluster metadata via `clusterMetadataFromSummary(...)`,
  - cluster-aware rationale matching now reads that typed metadata directly before falling back to plain summary parsing.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Persistent clusters now travel as typed components, but the metadata is still populated by parsing serialized summaries. The next gap is generating those cluster objects directly from structured cluster state so retrieval no longer has to reconstruct metadata from text.

## 2026-03-14 Structured Cluster Feature Ranking Milestone

- Re-centered the cycle on the next blocker after metadata-rich cluster retrieval: the companion now ranks persistent clusters with explicit feature-aware scoring instead of relying mainly on summary text similarity.
- This changes live behavior in a player-testable way:
  - if a long-run learned cluster matches the current action, target, inventory class, support context, and danger level, it now outranks loosely related memories more decisively,
  - if a cluster only has a high historical score but does not match the current embodied context, it now loses retrieval pressure instead of over-generalizing into unrelated situations,
  - because cluster ranking now uses structured feature scoring plus cluster-aware rationale matching, repeated play should make long-term learned families feel more situationally precise and less noisy.
- Wired the loop through retrieval:
  - `PersistentMotifClusterSummary.summary()` already exposes structured metadata, and now `clusterFeatureScore(...)` reads those fields directly during retrieval ranking,
  - `clusterRationaleScore(...)` adds cluster-specific matching during rationale-linked component selection,
  - `rankTypedSummariesWithLearnedBias(...)` now gives `cluster` memories a dedicated feature score on top of learned bias so they can compete with recent/relevant memories on structured context, not only text overlap.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Cluster ranking is now structured, but clusters still travel as metadata-bearing strings and share the generic retrieval component type. The next gap is turning persistent clusters into richer typed retrieval objects with direct feature weights and lifecycle metadata rather than deriving everything from serialized summaries.

## 2026-03-14 Metadata-Rich Cluster Retrieval Milestone

- Re-centered the cycle on the next blocker after first-class persistent cluster retrieval: the companion now exposes persistent clusters with structured metadata and scores them directly against current planning focus instead of treating them as thin summary strings.
- This changes live behavior in a player-testable way:
  - if a persistent success cluster matches the current action, target, inventory class, support context, and danger level, it now rises more aggressively in retrieval and should influence planning sooner than a loosely related recent memory,
  - if a persistent caution cluster mismatches the current embodied context, it now loses ranking pressure instead of being over-applied just because it has a high long-run score,
  - because persistent clusters now include explicit `action`, `target`, `inventory`, `support`, `danger`, and `result` metadata, repeated play should make learned long-run families feel more context-sensitive and less like blunt global bias.
- Wired the loop through retrieval:
  - `PersistentMotifClusterSummary.summary()` now emits structured cluster metadata instead of only cluster id plus score,
  - `relevanceScore(...)` now reads that metadata from `Persistent cluster:` summaries and boosts clusters that match the current planning focus,
  - `buildRetrievalBundle` continues to carry `cluster` components, but those components now have much richer matching evidence when competing with recent/relevant memories.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Cluster retrieval is now metadata-rich, but clusters still compete via summary text scoring rather than richer typed objects with explicit feature weights. The next gap is adding direct cluster feature weighting inside retrieval ranking so clusters can compete with recent episodic memory on structured fields rather than only metadata-bearing strings.

## 2026-03-14 First-Class Persistent Cluster Retrieval Milestone

- Re-centered the cycle on the next blocker after persistent cluster identity: the companion now treats stable motif clusters as their own retrieval units instead of only exposing them as semantic score summaries.
- This changes live behavior in a player-testable way:
  - if a long-lived successful loop family has accumulated a strong persistent cluster score, that cluster now enters the retrieval bundle directly and can compete with recent episodic memory for planner attention,
  - if a long-lived failing loop family has accumulated a caution cluster score, that cluster now also competes directly as a retrieval object and can keep steering planning away from brittle loops across long sessions,
  - because persistent cluster memories now travel through the same retrieval bundle path as semantic/relevant/demo memories, repeated play should make long-run learned families influence planning more directly and more consistently.
- Wired the loop through retrieval:
  - `retrievePlanningContext` now includes `retrievePersistentClusterPlanningContext`,
  - `buildRetrievalBundle` now adds `cluster` retrieval components built from persistent cluster summaries,
  - retrieval bundle summaries now carry a `cluster=` field so planner-visible memory bundles can explicitly include stable learned families.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Persistent clusters are now first-class retrieval units, but they still enter retrieval as summarized strings. The next gap is giving them richer component metadata and direct competition/ranking against recent episodic memories at selection time rather than only through summary-level bundle inclusion.

## 2026-03-14 Persistent Cluster Identity Memory Milestone

- Re-centered the cycle on the next blocker after grouped episode bundles: the companion now gives repeated experience families stable motif-cluster identities with long-lived scores instead of rebuilding them only from recent event summaries.
- This changes live behavior in a player-testable way:
  - if the same loop family keeps succeeding in the same embodied context, that family now accumulates a persistent cluster score and remains a strong planning option even after individual event details age out,
  - if the same loop family keeps failing, the caution cluster now persists as its own long-lived competitor and should keep pushing the planner away from that family across longer play sessions,
  - because semantic planning context now includes `Persistent motif clusters`, repeated play should make behavior feel more steadily biased by long-run learned families rather than only recent memory compression.
- Wired the loop through actual learning:
  - `CompanionMemoryStore.recordSituationReflection` now records a stable `motif_cluster_*` strategy value keyed by `action + target + context + result`,
  - `persistentMotifClusterDelta` updates that long-lived score using outcome, destination stability, feedback acceptance/resistance, and danger pressure,
  - `retrieveSemanticPlanningContext` now surfaces `Persistent motif clusters` and `Persistent motif cluster cautions` from strategy memory so older learned families remain planner-visible.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Persistent cluster identities now exist, but they still surface as score summaries rather than explicit reusable cluster objects with richer retrieval metadata. The next gap is making those stable clusters first-class retrieval units that can compete directly with each other and with recent episodic memories.

## 2026-03-14 Grouped Episode Bundle Memory Milestone

- Re-centered the cycle on the next blocker after episode-cluster examples: the companion now surfaces planner-visible grouped episode bundle memories for repeated cause patterns instead of only showing compressed examples.
- This changes live behavior in a player-testable way:
  - if a repeated loop family keeps succeeding for the same reason, the planner now sees that family as a bounded bundle of repeated episodes and should commit to it faster in the next similar situation,
  - if a repeated loop family keeps failing under the same cause pattern, the planner now sees a caution bundle and should back away from that family sooner,
  - because semantic planning context now includes `Motif episode bundles`, repeated play should feel more like the companion is reusing remembered bundles of experience rather than isolated summaries.
- Wired the loop through retrieval:
  - `CompanionMemoryStore.retrieveSemanticPlanningContext` now injects `Motif episode bundles` and `Motif episode bundle cautions`,
  - `MotifConsequenceAggregate.bundleSummary()` now emits bounded bundle summaries using dominant outcome, dominant cause, repeated trace history, and latest loop detail,
  - this means planner retrieval now sees a grouped experience unit for each repeated cause family, not only its cause/evidence/example summaries.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Episode bundle memories are now planner-visible, but they are still summarized inside the memory store rather than retrieved as explicit reusable cluster objects. The next gap is attaching stable cluster identities and long-lived cluster scoring so repeated families can persist and compete more explicitly over time.

## 2026-03-14 Episode-Cluster Example Memory Milestone

- Re-centered the cycle on the next blocker after evidence-grounded cause memory: the companion now exposes planner-visible repeated example summaries for each learned cause pattern instead of only naming the cause and its trace chain.
- This changes live behavior in a player-testable way:
  - if a repeated loop keeps being reused because destination security or player acceptance dominates, the planner now sees an example-style memory showing what those repeated cases looked like,
  - if a repeated loop keeps being avoided because player resistance or risk pressure dominates, the planner now sees bounded caution examples for that same cause family and should switch away faster,
  - because semantic planning context now includes `Motif cause examples`, repeated play should make future planning feel more like reusing remembered cases than following hidden aggregate scores.
- Wired the loop through retrieval:
  - `CompanionMemoryStore.retrieveSemanticPlanningContext` now injects `Motif cause examples` and `Motif cause example cautions`,
  - `MotifConsequenceAggregate.causeExampleSummary()` now emits bounded example summaries using the dominant cause label, repeated trace history, latest inventory delta, destination delta, and latest detail,
  - this means planner retrieval now sees concrete repeated examples for why a cause pattern was learned, not only the abstract cause label.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Cause examples are now planner-visible, but they still summarize repeated cases inside the memory store. The next gap is tying those examples back to more explicit grouped episode bundles so the planner can inspect which concrete episode family produced each example memory.

## 2026-03-14 Evidence-Grounded Cause Memory Milestone

- Re-centered the cycle on the next blocker after cause-weighted consequence memory: the companion now exposes planner-visible cause evidence that ties each dominant cause back to repeated trace history instead of only showing weighted scores.
- This changes live behavior in a player-testable way:
  - if a loop is reused mainly because destination security kept recurring across repeated traces, the planner now sees not just `destination secured` as a score but also the repeated trace pattern that produced that judgment,
  - if a loop is avoided mainly because player resistance or risk pressure kept recurring, the planner now sees that causal explanation together with the supporting repeated trace chain and should back away faster,
  - because semantic planning context now includes `Motif cause evidence`, repeated play should make similar future behavior shift based on grounded repeated evidence instead of opaque aggregate scoring alone.
- Wired the loop through retrieval:
  - `CompanionMemoryStore.retrieveSemanticPlanningContext` now injects `Motif cause evidence` and `Motif cause evidence cautions`,
  - `MotifConsequenceAggregate.causeEvidenceSummary()` now combines the dominant cause label with bounded repeated trace history plus dominant destination/feedback/risk fields,
  - this means planner retrieval now sees not only what factor dominated the learning signal, but which repeated loop history supported that factor.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Cause evidence is now planner-visible, but it still points to compressed trace chains rather than richer grouped episode evidence. The next gap is surfacing bounded episode-cluster examples that show which concrete repeated loops produced the same cause judgment.

## 2026-03-14 Cause-Weighted Consequence Memory Milestone

- Re-centered the cycle on the next blocker after episode-cluster trace memory: the companion now surfaces planner-visible cause weighting for repeated consequence clusters instead of only showing that a loop family repeated.
- This changes live behavior in a player-testable way:
  - if a repeated loop keeps working mainly because the destination is secured and the player consistently accepts it, the planner now sees that those are the main reasons to reuse it,
  - if a repeated loop keeps failing mainly under risk pressure or player resistance, the planner now sees that those factors dominate the caution memory and should move away from that loop faster,
  - because the semantic planning context now exposes `inventory`, `destination`, `feedback`, and `risk` cause scores, repeated play should change behavior for the right reason rather than only because a pattern recurred.
- Wired the loop through retrieval:
  - `CompanionMemoryStore.retrieveSemanticPlanningContext` now injects `Motif cause memory` and `Motif cause cautions`,
  - `MotifConsequenceAggregate` now accumulates cause scores for resource gain/loss, destination stability, player acceptance/resistance, and risk pressure,
  - each repeated consequence family now exposes a `learns via ...` summary that tells the planner which factor dominated that learned tendency.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The planner now sees dominant cause weighting, but those cause scores are still heuristic accumulation over trace fields. The next gap is grounding that cause weighting in richer episode-cluster evidence so the planner can inspect which concrete repeated loops produced each cause judgment.

## 2026-03-14 Episode-Cluster Evidence Trace Milestone

- Re-centered the cycle on the next blocker after consequence-family memory: the companion now surfaces planner-visible loop-history traces for each repeated consequence cluster instead of only showing compressed dominant fields.
- This changes live behavior in a player-testable way:
  - if repeated `wood` storage loops in the same embodied context keep ending as `container_secured(queue_idle)` with accepted feedback, the planner now sees that trace chain directly and should lock onto that family faster,
  - if repeated field carry loops keep showing risky interrupted patterns with resisted feedback, the planner now sees that repeated caution trace and should abandon that family sooner,
  - because each consequence cluster now carries a short history of repeated trace outcomes, repeated play should make planning respond to actual loop history rather than just a single averaged family summary.
- Wired the loop through retrieval:
  - `MotifConsequenceAggregate` now retains a bounded `traceHistory` built from repeated `destination/finish/feedback/risk` snippets,
  - `retrieveSemanticPlanningContext` continues to surface `Motif consequence memory` and `Motif consequence cautions`, but those entries now include compact episode-cluster trace evidence,
  - this means planner retrieval now sees not just that a situation family worked or failed, but what repeated loop pattern produced that judgment.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Consequence clusters now include short repeated trace history, but they still do not expose more explicit cause weighting over inventory/destination/risk/player-feedback factors. The next gap is making those cause contributions planner-visible so similar situations can be reused or avoided for the right reason, not just because the trace pattern recurred.

## 2026-03-14 Episode-Clustered Consequence Trace Milestone

- Re-centered the cycle on the next blocker after consequence-rich motif traces: the companion now surfaces planner-visible consequence clusters built from repeated motif traces instead of only exposing each trace independently.
- This changes live behavior in a player-testable way:
  - if repeated `wood` storage loops in the same embodied context keep ending with container-secured outcomes plus accepted player feedback, the planner now sees that family-level repeated consequence memory and should commit to that loop faster,
  - if repeated field loops keep collapsing with risky carry outcomes and resisted feedback, the planner now sees that caution cluster directly and should move away from the same family sooner,
  - because cluster memory compresses repeated outcome family, feedback, risk, inventory delta, and destination delta together, repeated play should make autonomous behavior converge faster than single-trace retrieval alone.
- Wired the loop through retrieval:
  - `CompanionMemoryStore.retrieveSemanticPlanningContext` now injects `Motif consequence memory` and `Motif consequence cautions`,
  - `summarizeMotifConsequenceClusters` groups repeated `Motif trace` events by action/target/context/result family and exposes dominant destination/finish/feedback/risk plus latest concrete resource movement,
  - this means planner retrieval now sees not just one remembered loop trace, but the repeated consequence family behind that trace.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Consequence clusters are now planner-visible, but they still summarize repeated family patterns into compressed fields. The next gap is attaching richer episode-cluster evidence traces that show which repeated loops produced the same satisfaction/cost pattern and why.

## 2026-03-14 Consequence-Rich Motif Trace Milestone

- Re-centered the cycle on the next blocker after episode-clustered motif traces: the companion now carries player feedback consequences inside motif trace memory instead of only loop shape plus inventory/destination/risk deltas.
- This changes live behavior in a player-testable way:
  - if a repeated `wood` storage loop not only secures items in a container but also keeps getting affirmed by the player, future similar situations now surface that loop as a more trustworthy motif trace,
  - if a repeated loop keeps ending with resistance signals such as cancel/reinstruct-heavy feedback, the trace now exposes that dissatisfaction directly and similar future plans should back away faster,
  - because motif traces now carry inventory delta, destination delta, risk label, and player feedback together, repeated play should make planner-visible loop memory reflect actual satisfaction as well as operational outcome.
- Wired the loop through actual experience and retrieval:
  - `CompanionMemoryStore.recordSituationReflection` now adds `feedback=` to every `Motif trace` reflection using the learned `player_feedback_*` outcome stats plus the most recent matching player signal,
  - `MotifTraceSummary` and `MotifTraceAggregate` now preserve that feedback consequence and surface it through `Motif trace memory` and `Motif trace cautions`,
  - this means planner retrieval now sees whether a repeated loop was merely successful or also accepted/resisted by the player.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Motif traces now include player feedback consequences, but they still compress episode history into field summaries. The next gap is attaching richer clustered evidence about which repeated episode families produced those satisfaction/cost patterns so planner retrieval can reason over loop history with less deterministic compression.

## 2026-03-14 Episode-Clustered Motif Trace Milestone

- Re-centered the cycle on the next blocker after evidence-traced motifs: the companion now surfaces planner-visible motif traces built from actual repeated episode reflections instead of relying only on aggregated motif statistics.
- This changes live behavior in a player-testable way:
  - if repeated storage loops keep producing the same successful trace in `bulk/container_supported/stable`, the planner now sees that repeated trace pattern and should commit to the same loop more quickly,
  - if repeated field loops keep breaking in `bulk/field/danger` with interrupted or unknown finishes, the planner now sees that clustered caution trace and should bail out of similar loops sooner,
  - because motif trace memory includes repeated count plus latest concrete detail, repeated play should make planning respond more strongly to real loop histories rather than just abstract averages.
- Wired the loop through retrieval:
  - `CompanionMemoryStore.recordSituationReflection` now also records `Motif trace` reflection events from episode outcome data,
  - `retrieveSemanticPlanningContext` now injects `Motif trace memory` and `Motif trace cautions`,
  - these summaries cluster repeated trace events by action/target/context/destination/finish and expose recent concrete detail back to the planner.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Motif traces are now planner-visible, but they still summarize repeated episodes with deterministic field extraction. The next gap is capturing richer per-trace evidence snippets from actual loop outcomes, including player feedback and resource/risk deltas, so motif traces distinguish not just repeated shape but repeated consequence.

## 2026-03-14 Evidence-Traced Situation Motif Milestone

- Re-centered the cycle on the next blocker after motif memory: the companion now surfaces planner-visible evidence traces for reusable and risky motifs instead of only naming the motif.
- This changes live behavior in a player-testable way:
  - if repeated storage loops are reused because `bulk/container_supported/stable` consistently led to `container_secured(queue_idle)`, the planner now sees that evidence trace directly and should trust that motif more aggressively,
  - if repeated field loops are avoided because `bulk/field/danger` kept leading to interrupted or unknown carry outcomes, the planner now sees that caution trace directly and should abandon the same loop sooner,
  - because motif evidence now includes sample count and average value, repeated play should make high-level planning shift faster toward strongly evidenced loops and away from strongly evidenced failures.
- Wired the loop through retrieval:
  - `CompanionMemoryStore.retrieveSemanticPlanningContext` now injects `Motif evidence memory` and `Motif evidence cautions`,
  - those summaries preserve `inventory/support/danger`, dominant destination/finish, sample count, and averaged value for each recurring motif,
  - this makes repeated experience more inspectable and more directly usable by the planner without breaking runtime grounding.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Motif evidence is now planner-visible, but it is still assembled from deterministic aggregates. The next gap is attaching richer per-motif evidence snippets from actual episode clusters so the planner can reason over more specific loop histories instead of only compressed statistics.

## 2026-03-14 Situation Motif Memory Milestone

- Re-centered the cycle on the next blocker after cause-aware situation memory: the companion now compresses repeated cause-patterns into higher-level reusable/risky situation motifs instead of only surfacing individual cause summaries.
- This changes live behavior in a player-testable way:
  - if repeated storage loops keep succeeding because container-supported stable contexts consistently secure inventory, the planner now sees a reusable motif rather than just separate supporting memories,
  - if repeated field loops under danger keep collapsing into interrupted carry behavior, the planner now sees a risk motif for that class of situation and should move away from reusing that loop faster,
  - because motif memory includes evidence traces such as `inventory/support/danger -> destination(finish) x samples`, repeated play should change top-level planning more decisively for recurring situation families.
- Wired the loop through retrieval:
  - `CompanionMemoryStore.retrieveSemanticPlanningContext` now injects `Situation motifs` and `Situation motif cautions`,
  - those motifs are aggregated from repeated cause-aware situation concepts and preserve evidence traces for why the motif was considered reusable or risky,
  - this makes long-run experience more compressible and more planner-visible without disconnecting from real runtime episode data.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Motif memory is now planner-visible, but it is still inferred from deterministic aggregation over repeated traces. The next gap is attaching richer evidence traces and runtime-grounded explanatory snippets so motifs can distinguish deeper loop families with less hand-authored logic.

## 2026-03-14 Cause-Aware Situation Memory Milestone

- Re-centered the cycle on the next blocker after planner-readable semantic situation reflections: the companion now surfaces repeated situation learning with explicit cause hints such as `owner-handoff friendly`, `storage-supported`, or `field-risk fragile`.
- This changes live behavior in a player-testable way:
  - if repeated inventory loops work mainly because a nearby container consistently supports secure storage, the planner now sees that as a storage-supported situation memory rather than only a generic success trend,
  - if repeated field loops under danger keep collapsing before they can finish cleanly, the planner now sees a field-risk caution and should shift away from reusing the same loop faster,
  - because semantic planning context now includes cause-aware situation memory, repeated play should change not just what pattern the planner remembers, but why it chooses to reuse or avoid that pattern.
- Wired the loop through retrieval:
  - `CompanionMemoryStore.retrieveSemanticPlanningContext` now injects `Cause-aware situation memory` and `Cause-aware situation cautions`,
  - these summaries are derived from repeated situation concepts and infer high-level causes from embodied support context, danger, destination, and finish tendency,
  - this keeps the learning grounded in actual runtime episode data while making the planner context more explanatory and more selective.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Cause hints are now planner-visible, but they are still inferred from deterministic rules over repeated aggregates. The next gap is clustering repeated episodes into richer semantic cause memories that can distinguish deeper motifs such as safe-base loops, owner-proximity loops, and unsupported carry loops with more explicit evidence traces.

## 2026-03-14 Semantic Situation Reflection Milestone

- Re-centered the cycle on the next blocker after raw situation concepts: the companion now surfaces repeated situation learning as planner-readable semantic reflections instead of only mechanical concept labels.
- This changes live behavior in a player-testable way:
  - if repeated `wood` handling in `bulk + container_supported + stable` contexts keeps ending well with secured storage, the planner now receives a compact semantic reflection that this context usually works best with that pattern,
  - if repeated `wood` gathering in `bulk + field + danger` contexts keeps collapsing, the planner now receives a caution-style semantic reflection for that situation rather than only raw negative concept scores,
  - because these reflections are injected into semantic planning context, repeated play should make top-level planning shift faster based on the remembered kind of situation, not just the remembered last outcome.
- Wired the loop through retrieval:
  - `CompanionMemoryStore.retrieveSemanticPlanningContext` now injects `Semantic situation reflections` and `Semantic situation cautions`,
  - those summaries are derived from repeated `situation_reflection_*` aggregates and compress dominant destination/finish tendencies into planner-readable guidance,
  - this keeps the learning loop grounded in actual runtime episode data while making the retrieved memory more useful to LLM planning.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Situation reflections are now more planner-friendly, but they are still deterministic summaries over aggregated runtime labels. The next gap is clustering repeated episodes into richer semantic situation memories with more explicit cause signals such as why a loop was safe, brittle, owner-friendly, or storage-friendly.

## 2026-03-14 Multi-Episode Situation Concept Milestone

- Re-centered the cycle on the next blocker after single-episode situation reflections: the companion now compresses repeated situation reflections into higher-level situation concepts instead of only surfacing raw per-episode situation keys.
- This changes live behavior in a player-testable way:
  - if repeated `wood` inventory loops in `bulk + container_supported + stable` contexts keep ending with container-secured outcomes, the planner now sees a higher-level reusable situation concept for that context rather than only isolated episode traces,
  - if repeated `wood` gather loops in `bulk + field + danger` contexts keep degrading into failed or interrupted finishes, the planner now sees a context-level risk concept and should move away from reusing the same loop there faster,
  - because the semantic planning context now includes both detailed situation reflections and compressed concept summaries, repeated play should make planning converge not just on a remembered event, but on a remembered situation type.
- Wired the loop through retrieval:
  - `CompanionMemoryStore.retrieveSemanticPlanningContext` now injects `Situation concepts` and `Situation risks`,
  - those summaries are aggregated from repeated `situation_reflection_*` strategy values by `action + target + embodied context`,
  - the dominant destination/finish pattern in that context is surfaced back to the planner as semantic guidance.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Situation concepts are now compressed across repeated episodes, but they are still deterministic aggregates over runtime labels. The next gap is generating richer semantic situation reflections from repeated episode clusters so the planner can retrieve a more human-like, compact explanation of why a situation is reusable or risky.

## 2026-03-14 Episode-Derived Situation Reflection Milestone

- Re-centered the cycle on the next blocker after embodied context buckets: the companion now compresses repeated episode outcomes into situation-level reflection memory instead of relying only on hand-authored context axes.
- This changes live behavior in a player-testable way:
  - if `wood` loops keep ending well in `bulk + container_supported + stable` situations, that situation now accumulates its own reusable reflection and rises in semantic planning context,
  - if the same `wood` loop keeps collapsing in `bulk + field + danger` situations, the planner now sees an avoid-style situation reflection rather than only hidden negative scores,
  - because these situation reflections are recorded from actual episode outcome, destination, finish reason, and embodied context, repeated play should make similar future loops converge faster toward previously successful situations and away from previously brittle ones.
- Wired the loop through actual experience and retrieval:
  - `CompanionMemoryStore.recordEpisodeOutcome` now records a `Situation reflection` memory event plus a learned `situation_reflection_*` strategy value keyed by `action + target + embodied context + destination + finish`,
  - `retrieveSemanticPlanningContext` now surfaces positive and negative situation reflections as semantic memory before planning,
  - this means episode-derived context learning now changes top-level planner memory selection, not just hidden bookkeeping.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Situation memory is now episode-derived, but it is still generated by deterministic summarization at episode end. The next gap is adding richer semantic situation reflections that are compressed from repeated episodes and optionally LLM-authored reflection summaries rather than only structured runtime labels.

## 2026-03-14 Embodied Context Bucket Expansion Milestone

- Re-centered the cycle on the next blocker after basic context bucketing: the companion now separates role-memory learning not just by `inventory hint x danger`, but also by embodied support context such as `owner nearby`, `container supported`, and `field`.
- This changes live behavior in a player-testable way:
  - if `store wood` near the owner keeps succeeding as direct handoff while `store wood` near a chest keeps succeeding as container storage, those two situations now stop sharing one stable-context memory and the planner can favor different role memories in each,
  - if a method memory only works when a nearby chest actually exists, repeated play now makes it rise in `container_supported` contexts while staying weaker in unsupported field contexts,
  - because contextual verification bias now uses `inventory hint x support context x danger`, repeated autonomous behavior should diverge more clearly between `owner nearby`, `base storage`, and `field carry` versions of the same task.
- Wired the loop through runtime and retrieval:
  - `CompanionMemoryStore` now derives support context from perception (`ownerVisible/ownerDistance`, `nearbyContainerBlocks`) for both planning focus and runtime role evidence,
  - contextual role-verification keys now encode support context as well as danger and inventory class,
  - retrieval bias now reads those richer context buckets back when ranking memories for the next plan.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.memory.MemorySystemTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The buckets are now more embodied, but they still rely on coarse hand-built axes. The next gap is learning and retrieving compact contextual reflections from actual repeated episodes so bucket labels are complemented by episode-derived semantic situation summaries.

## 2026-03-14 Context-Bucketed Role Memory Milestone

- Re-centered the cycle on the next learning blocker after role winner/loser summaries: the companion now separates role-memory reuse by situation bucket instead of sharing one role summary across all nearby contexts.
- This changes live behavior in a player-testable way:
  - if `store wood` near a safe base keeps succeeding while `store wood` during danger keeps failing, those two contexts now stop sharing one method-memory preference and the planner can reuse different memories in each case,
  - if a target memory wins in `bulk + stable` gather loops but loses in `bulk + danger` loops, repeated play now makes the companion favor that memory only in the safer context instead of overgeneralizing it,
  - because context-bucketed verification scores now affect both retrieval bias and planner-visible role summaries, repeated autonomous behavior should diverge more clearly between stable and risky versions of the same task family.
- Wired the loop through actual runtime and planning:
  - `CompanionMemoryStore` now records contextual role-verification updates using an `inventory-hint x danger` bucket,
  - context-bucketed role winner/loser summaries are now what `summarizeStepRoleWinningComponents` and `summarizeStepRoleLosingComponents` surface to the planner,
  - retrieval bias now also reads context-bucketed role-verification scores, so matching memories rise faster only in the contexts where they actually worked.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.memory.MemorySystemTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The planner now sees context-bucketed winner/loser memories, but the buckets still only use `inventory hint x danger`. The next gap is extending them with more embodied context such as nearby container availability and owner distance so inventory decisions split more accurately between `safe base`, `owner nearby`, and `unsupported field` situations.

## 2026-03-14 Role Avoid Memory Summary Milestone

- Re-centered the cycle on the next planner-facing blocker after winner-memory summaries: the companion now surfaces losing role memories as explicit avoid-context instead of keeping them only as hidden negative verification scores.
- This changes live behavior in a player-testable way:
  - if the same method memory keeps losing verified runtime checks for `wood -> chest` while another one wins, the planner now sees that losing memory in `Step-method avoid memories` and should stop reusing it as aggressively,
  - if a target memory keeps getting disproved in similar gather situations, repeated play now makes that target memory show up as a role-specific memory to avoid rather than merely dropping in hidden retrieval bias,
  - because the planner now receives both winner and loser role summaries, repeated autonomous behavior should diverge faster away from previously co-cited but repeatedly disproven memories.
- Wired the loop through actual planning context:
  - `CompanionMemoryStore` now summarizes negative verified role memories by collapsing the most-negative rationale-verification keys back to cited memory labels,
  - `PlannerLoop` now injects `Step-target avoid memories` and `Step-method avoid memories` into the planner prompt,
  - this means role-specific failure memory now changes both retrieval ordering and planner-visible context.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.MemorySystemTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The planner now sees both winning and losing role memories, but those summaries are still aggregated across nearby similar contexts. The next gap is adding finer context buckets so avoid/winner memory summaries separate `gather wood near base` from `gather wood under danger`, rather than sharing one role summary.

## 2026-03-14 Role Winner Memory Summary Milestone

- Re-centered the cycle on the next planner-facing blocker after verified rationale disambiguation: the companion now exposes the winning cited memory for each step role back into planner-visible retrieval context instead of keeping that attribution hidden inside numeric scores only.
- This changes live behavior in a player-testable way:
  - if repeated `wood -> chest` loops keep showing that one method memory is the best verified match for `container-secured bulk storage`, the planner now sees that winner summary directly and will tend to reuse it faster in the next similar loop,
  - if a different target memory keeps winning verified target attribution for a gather step, that winner now shows up in prompt context as a role-specific reusable memory rather than only nudging hidden retrieval bias,
  - because the planner now reads `Step-target winner memories` and `Step-method winner memories`, repeated play should make high-level autonomous planning converge faster toward the memories that actually won runtime validation.
- Wired the loop through actual planning context:
  - `CompanionMemoryStore` now summarizes positive verified role winners by collapsing rationale-verification keys back to the best cited memory label per role,
  - `PlannerLoop` now injects those winner summaries into the planner prompt as explicit role-memory context,
  - this means verified winner attribution now changes both retrieval ordering and planner-visible memory context.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest`
- Remaining blocker:
  - The planner now sees winner memory summaries, but the runtime still does not compress losing co-citations into an explicit `avoid for this role` summary. The next gap is surfacing losing role-memory summaries so the planner can avoid not just weak strategies, but weak role-specific memories.

## 2026-03-13 Verified Rationale Memory Disambiguation Milestone

- Re-centered the cycle on the next blocker after rationale grounding: when several cited memories support the same step role, the companion no longer gives every one of them the same verified-rationale reward.
- This changes live behavior in a player-testable way:
  - if two method memories are cited for `store wood`, repeated play now pushes the memory whose summary actually matches `nearby chest / container-secured / bulk wood storage` evidence more strongly than an unrelated owner-handoff memory,
  - if several target memories are cited for the same gather step, the one whose summary best matches the verified target and runtime evidence now accumulates more of the positive verified-rationale score, so future similar plans should retrieve it earlier,
  - because mismatched cited memories now receive a much smaller share of verified-rationale reinforcement, repeated play should stop dragging unrelated memories upward just because they happened to be co-cited in the same role.
- Wired the loop through actual runtime learning:
  - `CompanionMemoryStore` now computes a component-level match weight between each cited memory summary and the normalized verified rationale evidence for that role,
  - role verification updates are now scaled per cited memory instead of applied uniformly across the whole cited set,
  - retrieval ranking therefore changes faster toward the cited memory that truly matched the verified rationale evidence.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.MemorySystemTest`
- Remaining blocker:
  - The runtime now disambiguates verified rationale reward across cited memories, but it still does not feed back explicit `which cited memory won for this role` metadata into planner-visible summaries. The next gap is surfacing that winning role-memory attribution directly into retrieval summaries and prompt context.

## 2026-03-13 Rationale Verification Learning Milestone

- Re-centered the cycle on the biggest remaining learning blocker after rationale capture: the companion now checks whether a step-role rationale was actually supported by verified runtime evidence instead of only remembering that a rationale string existed.
- This changes live behavior in a player-testable way:
  - if the planner keeps using a memory with a target rationale that matches real evidence such as the current target, bulk-vs-rare inventory state, or verified local context, that memory now gains extra verified-rationale score and rises faster in similar future plans,
  - if a method rationale keeps claiming container storage, owner delivery, or safety conditions that the runtime did not actually observe, that cited memory now loses verified-rationale score for that role even if the broader task sometimes still succeeds,
  - because retrieval bias and planner prompt now include verified rationale priors, repeated play should start preserving good target reasoning while actively suppressing memories whose justifications were repeatedly ungrounded.
- Wired the loop through real runtime signals:
  - `CompanionMemoryStore` now builds role-runtime evidence from verified runtime result, work-cycle summary, inventory delta, destination delta, and perception snapshot,
  - role-scoped cited memories now receive additional `..._role_<role>_verified` and rationale-specific verification updates based on whether the rationale matched actual runtime evidence,
  - retrieval ranking now reads those verification priors back in, and `PlannerLoop` now injects `Step-target verified rationale priors` and `Step-method verified rationale priors` into the planner prompt.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.MemorySystemTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.learning.DemonstrationStoreTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.memory.InventoryDeltaAnalyzerTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.PostTaskSatisfactionTrackerTest --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The runtime now verifies whether a rationale was grounded, but it still scores the whole role rationale as one unit. The next gap is checking which specific cited memory best matched the verified rationale evidence when multiple citations support the same role.

## 2026-03-13 Step-Role Rationale Learning Milestone

- Re-centered the cycle on the remaining blocker after role-scoped step citations: the companion now records not only which memory id supported a step role, but also the short rationale text for why that memory supported the step's `target`, `method`, or `stop/replan` choice.
- This changes live behavior in a player-testable way:
  - if the same memory id keeps working because it helps choose the right target but not because it suggests a good method, repeated play can now preserve that difference in explicit rationale form rather than only in raw citation counts,
  - when a target-choice rationale such as “choose nearby wood because current inventory is bulk-oriented” keeps working, that rationale now gets its own positive prior and is surfaced back to the planner, making similar future plans more likely to reuse the same reasoning pattern,
  - when a method rationale repeatedly fails, the companion can now keep the target memory but de-prioritize the failed execution rationale, so repeated autonomous behavior should diverge more cleanly between “what to do” and “how to do it”.
- Wired the loop through actual runtime and planner context:
  - `DialoguePlanStep`, `OpenAiDialogueModelClient`, `ActionRegistry`, `LearningEpisodeTracker`, and `LearningEpisodeOutcome` now preserve `target_selection_rationale`, `method_selection_rationale`, and `stop_condition_rationale`,
  - `CompanionMemoryStore` now records role-rationale strategy keys in addition to role-citation keys,
  - `PlannerLoop` now injects `Step-target rationale priors` and `Step-method rationale priors` into the planner prompt so those learned justifications change future LLM planning rather than staying hidden bookkeeping.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.learning.DemonstrationStoreTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.memory.InventoryDeltaAnalyzerTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.PostTaskSatisfactionTrackerTest --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The runtime now stores step-role rationale text, but it still does not evaluate whether the rationale itself was accurate or hallucinated relative to the verified world state. The next gap is rationale-verification against actual executor/perception results.

## 2026-03-13 Role-Scoped Step Citation Learning Milestone

- Re-centered the cycle on the next attribution blocker after step-bound memory citations: the planner/runtime loop now distinguishes whether a cited memory helped a step's `target choice`, `execution method`, or `stop/replan caution`, instead of treating every step citation as one undifferentiated signal.
- This changes live behavior in a player-testable way:
  - if a memory repeatedly helps choose the right target for wood gathering but is poor at choosing the cleanup method, repeated play should now make that memory surface more strongly for target selection than for storage-method selection,
  - if a memory mainly helps with safe stop/replan caution and not with the base action choice, it can now gain role-specific score without over-promoting it for the whole action,
  - because retrieval bias now includes role-scoped priors and the planner prompt sees `Step-target citation priors` and `Step-method citation priors`, repeated autonomous plans should start separating “which memory helps pick what to do” from “which memory helps pick how to do it”.
- Wired the loop through actual structured-output and runtime memory:
  - `DialoguePlanStep` and `output_schema.json` now support `target_memory_citations`, `method_memory_citations`, and `stop_condition_memory_citations`,
  - `OpenAiDialogueModelClient`, `ActionRegistry`, `LearningEpisodeTracker`, and `LearningEpisodeOutcome` now preserve those role-specific step citations through execution and episode completion,
  - `CompanionMemoryStore` now records role-scoped strategy keys like step-target and step-method citation influence, and retrieval ranking now reads those role-specific scores back into future memory ordering.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.learning.DemonstrationStoreTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.memory.InventoryDeltaAnalyzerTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.PostTaskSatisfactionTrackerTest --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The runtime now knows whether a memory helped the target, method, or stop caution of a step, but it still does not receive an explicit structured rationale fragment for each role. The next gap is capturing short step-role rationales so learning can distinguish a good memory from a good citation label.

## 2026-03-13 Step-Bound Memory Citation Milestone

- Re-centered the cycle on the next attribution blocker after step-executor citation filtering: the planner/runtime loop now supports explicit `memory_citations` per plan step instead of only one flat citation list for the whole plan.
- This changes live behavior in a player-testable way:
  - if the planner binds a gather-demo memory to `step 1 gather wood` and a storage-policy memory to `step 2 store wood`, the companion now learns those two citations separately from the actual executor results of each step,
  - repeated play should therefore make opening gather steps keep reusing the cited gather memory even when the later storage step changes, instead of flattening both memories into one shared outcome signal,
  - when a later step fails, the penalty can now land on the exact cited memory that was attached to that step, so future similar plans should stop pulling that same step-bound citation as aggressively.
- Wired the loop through the real structured-output/runtime path:
  - `output_schema.json` and `companion_system_prompt.txt` now allow and request per-step `memory_citations`,
  - `DialoguePlanStep`, `OpenAiDialogueModelClient`, and `ActionRegistry` now preserve step-level citations from LLM output into executor task params,
  - `LearningEpisodeTracker` and `LearningEpisodeOutcome` now carry step-bound citation ids through episode completion,
  - `CompanionMemoryStore` now prefers exact step-bound citation ids when attributing task, episode, and delayed-satisfaction reward to relied memories.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.learning.DemonstrationStoreTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.memory.InventoryDeltaAnalyzerTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.PostTaskSatisfactionTrackerTest --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The planner can now bind citation ids to plan steps, but it still does not return which part of the step arguments or stop/replan rationale each citation supported. The next gap is binding citations to structured step rationale/step args so retrieval learning can tell whether a memory helped choose the target, the method, or the fallback condition.

## 2026-03-13 Step-Executor Citation Attribution Milestone

- Re-centered the cycle on the remaining blocker after step-scoped citation learning: the companion no longer rewards every cited memory equally for a step outcome, and instead narrows attribution to the cited components that best match the current executor step evidence.
- This changes live behavior in a player-testable way:
  - if a `demo` memory about gathering wood and a `semantic` storage policy are both cited in the same multi-step plan, a successful `step 1 gather wood` now reinforces the gather-shaped demo more strongly than the storage policy,
  - if the follow-up `step 2 store wood in chest` fails, that same failure now lands more heavily on the storage-shaped cited memory instead of flattening both memories equally,
  - because step-tested priors are now fed by filtered citation attribution instead of all-citations-at-once updates, repeated play should make multi-step plans reuse different memories for different stages of the same loop rather than dragging the whole bundle up or down together.
- Wired the loop through actual runtime execution:
  - `CompanionMemoryStore` now derives step evidence from `action + target + planner_step_arg_signature`,
  - task completion, episode completion, and delayed satisfaction all first select the cited components that best match the current executor step, then apply step-scoped strategy updates only to those components,
  - `LearningEpisodeOutcome` and `LearningEpisodeTracker` now carry planner step metadata through episode completion so later chain-level reward still lands on the matching cited memory for the final step.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.learning.DemonstrationStoreTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.memory.InventoryDeltaAnalyzerTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.PostTaskSatisfactionTrackerTest --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The runtime now narrows cited-memory reward by executor step, but it still cannot see which cited memory the planner explicitly associated with which selected action before execution. The next gap is step-level explicit citation binding in structured planner output, not only runtime post-selection.

## 2026-03-13 Step-Scoped Citation Learning Milestone

- Re-centered the cycle on the next attribution gap after target-scoped citation learning: the companion now learns cited memories at the `action + target + planner step + arg-signature` level instead of stopping at broad target matching.
- This changes live behavior in a player-testable way:
  - if a cited memory repeatedly helps `step 1 gather:wood`, that same memory now rises faster when the planner is about to start a similar wood-gather opening step, even if the same memory is weak for later cleanup steps,
  - if a cited memory keeps leading to brittle `step 2 inventory:wood -> chest` cleanup, it now loses score for that specific follow-up step without poisoning the same memory for the earlier gather step,
  - because retrieval ranking now mixes global, action-scoped, target-scoped, and matching step-signature bias, repeated play should make multi-step autonomous plans split more clearly by where a memory actually helped: the companion can trust one memory for opening gather steps while avoiding it for later storage steps.
- Wired the loop through actual runtime outcomes:
  - `LearningEpisodeTracker` now carries the final planner step index and arg signature into `LearningEpisodeOutcome`,
  - `CompanionMemoryStore` now records cited-memory step deltas on task completion, episode completion, and delayed satisfaction using keys like `..._action_gather_target_wood_step_1_args_gather_resource_resource...`,
  - retrieval ranking now reads an expected first-step signature derived from the current planning focus, and the planner prompt now receives `Step-tested citation priors`, so prior multi-step experience changes memory ordering before the planner runs.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.learning.DemonstrationStoreTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.memory.InventoryDeltaAnalyzerTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.PostTaskSatisfactionTrackerTest --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The runtime now attributes cited memories by exact planner step signature, but it still does not know which cited memory helped which executor outcome when multiple retrieved memories support the same step. The next gap is per-step citation-to-executor attribution rather than only step-key aggregation.

## 2026-03-13 Target-Scoped Citation Learning Milestone

- Re-centered the cycle on the next attribution gap after action-scoped citation learning: the companion now learns cited memories at the `action + target` level instead of only by broad action family.
- This changes live behavior in a player-testable way:
  - if a cited memory repeatedly helps `gather:wood`, that same memory now gains a stronger target-scoped bias for wood gathering and will surface earlier in later wood loops than in stone or generic gather situations,
  - if a cited memory keeps leading to bad outcomes for a specific target such as `inventory:diamond` handoff or `gather:stone`, it now loses score for that specific target path without necessarily poisoning the same memory for other targets,
  - because retrieval ranking now mixes global memory score, action-family score, and matching target score, repeated play should make autonomous behavior split more clearly by concrete situation: the companion can reuse the same memory for one target while avoiding it for another.
- Wired the loop through actual runtime outcomes:
  - `CompanionMemoryStore` now records cited-memory target deltas on task completion, episode completion, and delayed satisfaction,
  - cited component keys now get strategy updates like `..._action_gather_target_wood` or `..._action_inventory_target_diamond`,
  - retrieval ranking now reads the current planning target hint in addition to action hint, so target-specific learned value changes future memory ordering before the planner runs.
- Added regression coverage in `CompanionMemoryStoreTest` for stable target-scoped citation keys.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.learning.DemonstrationStoreTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.memory.InventoryDeltaAnalyzerTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.PostTaskSatisfactionTrackerTest --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest`
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The runtime now attributes cited memories by concrete target, but it still does not attribute them by individual plan-step arguments beyond the primary target field or by step order inside multi-step plans. The next gap is step-index and argument-map-aware citation attribution.

## 2026-03-13 Action-Scoped Citation Learning Milestone

- Re-centered the cycle on the next blocker after explicit planner citations: the companion now learns not only which memory id was cited, but which cited memory repeatedly helps or hurts specific action families like `gather` versus `inventory`.
- This changes live behavior in a player-testable way:
  - if the planner keeps citing the same memory id before successful gather loops, that cited component now accumulates an extra `action-scoped` gather bias, so the same memory rises more strongly in future gather situations than in unrelated inventory or explore situations,
  - if a cited memory repeatedly leads into bad cleanup or handoff behavior, it now loses score specifically for the `inventory` action family, so repeated play should make the companion stop overusing that memory during storage decisions even if it is still useful elsewhere,
  - because retrieval ranking now reads both the global cited-memory score and the matching action-family score, repeated autonomous behavior should diverge more clearly by context: the same remembered rule can become trusted for one kind of action and distrusted for another.
- Wired the loop through actual runtime outcomes instead of dummy tags:
  - `CompanionMemoryStore` now records action-scoped citation deltas on task completion, episode completion, and delayed satisfaction,
  - cited component keys now get companion-memory strategy updates like `..._action_gather` or `..._action_inventory`,
  - retrieval ranking now mixes global citation bias with the current planning focus action hint, so the learned action-specific citation history changes future memory ordering before planning happens.
- Added regression coverage in `CompanionMemoryStoreTest` for stable action-scoped citation keys.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.learning.DemonstrationStoreTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.memory.InventoryDeltaAnalyzerTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.PostTaskSatisfactionTrackerTest --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest`
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The runtime now attributes cited memories by action family, but it still does not attribute them by exact plan step arguments or by which cited memory influenced which selected action inside a multi-step plan. The next gap is step-argument-aware citation attribution.

## 2026-03-13 Explicit Memory Citation Planner Milestone

- Re-centered the cycle on the remaining attribution blocker after rationale-linked component learning: the companion can now receive explicit `memory_citations` from the LLM planner output instead of relying only on post-hoc text overlap.
- This changes live behavior in a player-testable way:
  - when the planner repeatedly cites the same semantic or demo memory id before successful gather/cleanup plans, that exact memory component now gets reinforced directly, so future similar autonomous plans surface the same cited memory earlier without needing fuzzy rationale matching,
  - when the planner cites the wrong memory id before brittle or interrupted plans, that cited component loses score directly, so repeated play should make the companion stop pulling that specific memory fragment into similar future plans,
  - because the planner now sees a `Memory citation catalog` and returns exact ids in `memory_citations`, the loop is tighter: `retrieval component -> cited by planner -> task/episode/satisfaction outcome -> future retrieval order`, which should make repeated autonomous behavior converge faster than the previous rationale-overlap approximation.
- Wired the loop through the real LLM/runtime path:
  - `DialogueIntent` now carries parsed `memory_citations`,
  - `output_schema.json`, `companion_system_prompt.txt`, and `OpenAiDialogueModelClient` now require and parse explicit citation ids,
  - `PlannerLoop` now shows a memory citation catalog in the planner prompt and prefers exact cited component ids before falling back to rationale matching,
  - `CompanionMemoryStore` now resolves cited bundle components directly, so planner-provided memory ids change future retrieval bias without an extra heuristic inference step.
- Added regression coverage in `OpenAiDialogueModelClientTest`, `PromptSchemaTaskControlRegressionTest`, `CompanionMemoryStoreTest`, and `PlannerLoopRegressionTest` for citation parsing, schema/prompt exposure, exact component selection, and planner prompt cataloging.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest`
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.learning.DemonstrationStoreTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.memory.InventoryDeltaAnalyzerTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.PostTaskSatisfactionTrackerTest --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest`
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The planner can now cite exact memory ids, but the retrieval catalog still uses compact text snippets rather than richer structured memory descriptors or argument-level evidence. The next gap is feeding back not only which memory id was cited, but which cited memory led to which selected action or step-level executor success.

## 2026-03-13 Rationale-Linked Retrieval Attribution Milestone

- Re-centered the cycle on the attribution-granularity blocker after structured retrieval bundles: the companion now learns from which memory components the planner rationale actually leaned on, not only from the whole bundle score.
- This changes live behavior in a player-testable way:
  - if the planner repeatedly cites rare-item owner handoff reasoning and those plans finish cleanly, the linked `semantic` storage-policy component now gains its own persistent score, so future similar plans surface that semantic memory earlier and show it back to the planner as a positive rationale prior,
  - if a `demo` or `relevant` memory keeps getting selected in the rationale before brittle or interrupted plans, that specific component now loses score without dragging the whole bundle equally, so repeated play should make the companion stop over-trusting the wrong memory fragment in similar situations,
  - because active and completed rationale-linked components now survive task completion, episode completion, delayed silent approval, and NBT persistence, plans that the player leaves alone reinforce the exact memory fragment that drove the good decision rather than only a broad bundle label.
- Wired the loop through actual planner/output state instead of fake bookkeeping:
  - `PlannerLoop` now asks `CompanionMemoryStore` to infer which semantic/relevant/recent/demo bundle components match the accepted LLM rationale and plan summary,
  - `CompanionBehaviorSettings` and `CompanionEntity` now persist active/completed rationale-linked component keys and summaries across task chains and save/load boundaries,
  - `CompanionMemoryStore` now applies separate rationale-linked task, episode, and satisfaction rewards to those component keys,
  - semantic/relevant/demo retrieval ranking now mixes prior summary bias with rationale-linked component bias, and the planner prompt now receives a `Rationale-linked memory priors` section so those learned signals alter future top-level planning, not just hidden scores.
- Added regression coverage in `CompanionMemoryStoreTest`, `CompanionBehaviorSettingsTest`, and `PlannerLoopRegressionTest` for rationale-match scoring, component-key stability, active/completed component rollover, and planner prompt sectioning.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.learning.DemonstrationStoreTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.memory.InventoryDeltaAnalyzerTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.PostTaskSatisfactionTrackerTest --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The runtime can now attribute reward to planner-relied memory components, but it still infers reliance from rationale text overlap after the plan is produced. The next gap is making the LLM return explicit memory-citation identifiers in structured planner output so attribution does not depend on post-hoc string matching.

## 2026-03-13 Structured Retrieval Bundle Milestone

- Re-centered the cycle on the remaining attribution-granularity blocker after plan-chain retrieval learning: the companion now tracks and learns from a structured retrieval bundle instead of treating planning context as only flat memory strings.
- This changes live behavior in a player-testable way:
  - if a particular `semantic + relevant + recent + demo` bundle repeatedly leads to good gather/cleanup plans, that bundle now gains a persistent prior score and is shown back to the planner as `Retrieval bundle memory`, so similar future plans start with stronger confidence in the bundle shape that actually worked before,
  - if a bundle keeps preceding bad outcomes or brittle plans, its bundle score drops, so repeated play should make the planner see a negative prior for that same memory combination and become less likely to keep leaning on it,
  - because completed bundles now survive into delayed satisfaction and save/load persistence, bundles that lead to plans the player leaves alone become stickier than bundles that only happened to match one successful task.
- Wired the loop through actual bundle state and runtime feedback:
  - `CompanionMemoryStore` now builds a structured retrieval bundle key/summary from planning focus plus semantic/relevant/demo sections,
  - `PlannerLoop` now sends that bundle summary to the LLM planner prompt and stores the accepted bundle on the companion behavior state,
  - `CompanionBehaviorSettings` and `CompanionEntity` now carry active/completed bundle state across task chains and NBT persistence,
  - task, episode, and delayed-satisfaction learning now all update both per-memory attribution and bundle-level attribution, closing the loop from `bundle -> plan -> outcome -> future bundle prior`.
- Added regression coverage in `CompanionMemoryStoreTest`, `CompanionBehaviorSettingsTest`, and `PlannerLoopRegressionTest` for bundle key stability, bundle delta scoring, bundle state rollover, and prompt sectioning.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.learning.DemonstrationStoreTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.memory.InventoryDeltaAnalyzerTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.PostTaskSatisfactionTrackerTest --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The runtime now tracks bundle priors, but it still cannot tell which part of the bundle the LLM explicitly relied on. The next gap is rationale-linked attribution: connecting the planner's own structured rationale/selected steps back to specific semantic, relevant, or demo bundle components.

## 2026-03-13 Plan-Chain Retrieval Attribution Milestone

- Re-centered the cycle on the next learning blocker after per-task retrieval attribution: the companion now learns from whether a retrieved memory helped the whole planned chain finish cleanly, not just whether the first task happened to succeed.
- This changes live behavior in a player-testable way:
  - if a retrieved wood-gather memory repeatedly leads to a full `gather -> cleanup` chain that finishes idle and is later accepted without correction, that memory now earns extra chain-level and delayed-satisfaction reward, so it will surface earlier than memories that only helped a single step,
  - if a retrieved memory tends to precede chains that break mid-way, switch episodes badly, or fail before cleanup finishes, it now accumulates a stronger episode penalty than before, so repeated partial-plan mistakes are less likely to dominate later autonomous planning,
  - because completed-chain retrieved memories survive long enough to receive delayed silent-approval reward, memories that lead to plans the player simply leaves alone should now become noticeably stickier in future retrieval order than memories tied to brittle one-step wins.
- Wired the loop through actual runtime chain state rather than fake counters:
  - `CompanionBehaviorSettings` now separates active planner-retrieved memories from completed-chain retrieved memories,
  - `CompanionEntity` now persists completed-chain retrieved memories through NBT so delayed satisfaction can still reinforce them after saves/reloads,
  - `CompanionMemoryStore` now applies three layers of retrieval learning: per-task influence, episode-chain influence, and post-completion satisfaction influence,
  - `PlannerLoop` now rewards completed-chain retrieved memories again when silent approval fires, closing the longer loop from `retrieval -> plan chain -> delayed player acceptance -> future retrieval order`.
- Added regression coverage in `CompanionMemoryStoreTest`, `CompanionBehaviorSettingsTest`, and `LearningEpisodeTrackerTest` for chain-level retrieval deltas, completed retrieved-memory state handling, and queue-idle episode completion.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.learning.DemonstrationStoreTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.memory.InventoryDeltaAnalyzerTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.PostTaskSatisfactionTrackerTest --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Retrieval attribution is now chain-aware, but it still attributes reward to flat retrieved summaries rather than to a structured `memory bundle` or explicit planner rationale. The runtime still does not know which retrieved item the LLM actually relied on most inside a multi-memory prompt.

## 2026-03-13 Retrieval Attribution Learning Milestone

- Re-centered the cycle on the next learning blocker after situation-matched retrieval: the companion now learns whether the memories it retrieved for planning were actually helpful or misleading, instead of treating retrieval order as a fixed heuristic.
- This changes live behavior in a player-testable way:
  - if the planner repeatedly pulls in wood-gather memories before successful wood loops, those retrieved summaries now gain positive retrieval influence and will surface even earlier next time, so the companion converges faster toward the memories that actually lead to good plans in similar situations,
  - if the planner keeps surfacing misleading cave or storage memories before failed outcomes, those retrieved summaries now accumulate negative influence and are pushed down in later similar retrievals, so repeated bad planning context becomes less likely to dominate future autonomous choices,
  - retrieved demonstrations are also part of this loop, so rare-item handoff demonstrations or bulk-storage demonstrations that actually precede good results become more likely to reappear as `Relevant past experience` in later autonomous planning passes.
- Wired the loop through actual runtime attribution:
  - `PlannerLoop` now tracks which relevant memories were actually attached to an accepted LLM planner pass,
  - `CompanionBehaviorSettings` stores that active retrieved-memory set until the resulting task resolves,
  - `CompanionMemoryStore.recordEvaluation(...)` now converts task success/failure into retrieval influence updates keyed by the retrieved summaries themselves,
  - relevant-memory ranking now mixes similarity score with this learned retrieval influence, closing the loop from `retrieval -> action result -> future retrieval order`.
- Added regression coverage in `CompanionMemoryStoreTest` and `CompanionBehaviorSettingsTest` for retrieval influence scoring, stable retrieval keys, and active retrieved-memory state handling.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.learning.DemonstrationStoreTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.memory.InventoryDeltaAnalyzerTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.PostTaskSatisfactionTrackerTest --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Retrieval now learns from plan outcomes, but the runtime still does not explicitly attribute influence at the `multi-step plan` level. It learns per completed task, not yet whether a retrieved memory helped or hurt the whole planned chain across interruption, follow-up cleanup, and delayed player satisfaction.

## 2026-03-13 Situation-Matched Retrieval Milestone

- Re-centered the cycle on the next learning blocker after semantic planner retrieval: the companion now pulls in memories and demonstrations that match the current situation instead of showing the planner mostly flat recent logs.
- This changes live behavior in a player-testable way:
  - when the companion is effectively in a gather-wood style situation, `Evaluation/Reflection` memories about wood gathering and bulk inventory loops now rise to the top of planner context before unrelated cave or trade memories, so repeated gather success becomes more likely to reappear in later autonomous plans,
  - when the carried inventory or target implies a rare-item cleanup situation, relevant owner-handoff demonstrations now surface ahead of bulk-storage demonstrations, so repeated rare handoff success should more often turn into the next autonomous cleanup choice,
  - when danger is high, combat- and threat-related memories gain extra retrieval weight, so repeated dangerous experiences can shift autonomous planning away from peacetime resource loops and toward safer or threat-aware choices.
- Wired the loop through actual retrieval reuse instead of parallel fake state:
  - `CompanionMemoryStore` now derives a planning focus from requested/active action family, target hints, carried inventory composition, and danger score,
  - the memory store now ranks stored summaries by relevance to that focus and exposes a new `retrieveRelevantPlanningContext(...)` path,
  - `DemonstrationStore` now ranks successful demonstrations against the same kind of situational hints instead of only counting global top patterns,
  - `PlannerLoop` now sends a separate `Relevant past experience` section to the LLM planner prompt, so similar prior episodes are surfaced before planning rather than only being buried inside generic memory text.
- Added regression coverage in `CompanionMemoryStoreTest`, `DemonstrationStoreTest`, and `PlannerLoopRegressionTest` for situation-matched retrieval ordering and prompt sectioning.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.learning.DemonstrationStoreTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.memory.InventoryDeltaAnalyzerTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.PostTaskSatisfactionTrackerTest --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Retrieval is now situation-matched, but the planner still does not feed back whether a retrieved memory actually helped. There is no closed-loop attribution yet for `which retrieved memory influenced a good or bad next plan`, so retrieval weighting still improves only indirectly from later strategy outcomes.

## 2026-03-13 Semantic Planner Retrieval Milestone

- Re-centered the cycle on the top remaining learning blocker after resource-class storage memory: the companion now retrieves learned semantic policies as explicit planner context instead of burying them inside coarse preference text.
- This changes live behavior in a player-testable way:
  - repeated rare-item owner handoff success now surfaces to the LLM planner as an explicit `storage_policy.rare=deliver_to_owner` rule, so autonomous cleanup planning can intentionally keep choosing direct delivery for rare carried loot,
  - repeated bulk-material container success now surfaces as `storage_policy.bulk=store_in_container`, so top-level autonomous planning can converge toward chest/barrel cleanup for logs, stone, dirt, and similar bulk inventory instead of only the fallback scorer knowing that pattern,
  - learned positive and negative strategy values are now exposed as `Reusable strategies` and `Avoid strategies`, so repeated play should make the planner itself prefer historically effective gather/explore/inventory loops and avoid strategies the player or runtime kept rejecting.
- Wired the loop through actual retrieval changes instead of fake planner hints:
  - `PlayerPreferenceModel` now exports structured semantic planning hints for default, rare, bulk, and standard storage policies plus learned gather/farm/explore preferences,
  - `MemorySystem` now summarizes top positive and negative strategy values by actionable prefixes,
  - `CompanionMemoryStore` now splits semantic planning context from recent episodic context and prioritizes semantic retrieval before truncation,
  - `PlannerLoop` now sends separate `Semantic memory` and `Recent memory` sections to the LLM planner prompt, so the learned meaning layer is visible to top-level autonomous reasoning instead of only behavior-specific fallback scoring.
- Added regression coverage in `PlayerPreferenceModelTest`, `MemorySystemTest`, and `PlannerLoopRegressionTest` for semantic hint export, reusable/avoid strategy summaries, and planner prompt sectioning.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.memory.InventoryDeltaAnalyzerTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.PostTaskSatisfactionTrackerTest --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The planner now sees semantic policies, but retrieval is still mostly flat text. It still lacks stronger similarity-based retrieval of which full episode reflections or demonstration summaries best match the current world state, task family, and carried inventory composition.

## 2026-03-13 Resource-Class Storage Preference Milestone

- Re-centered the cycle on the semantic-memory blocker after destination-side transfer deltas: the companion now compresses repeated storage outcomes into resource-class preferences instead of only keeping raw owner/container success traces.
- This changes live behavior in a player-testable way:
  - if rare-material transfers repeatedly succeed through direct owner handoff, the companion now learns a `rare_storage=deliver_to_owner` preference and will increasingly bias rare carried items toward player delivery during later cleanup,
  - if bulk-material transfers repeatedly succeed through nearby containers, the companion now learns a `bulk_storage=store_in_container` preference and will increasingly bias logs/stone/dirt/sand style cleanup toward chests or barrels,
  - because the storage scorer now mixes current carried-inventory composition with these semantic class biases, repeated play should produce visibly different cleanup choices for rare vs bulk materials instead of one global storage preference for everything.
- Wired the loop through actual experience reuse rather than static heuristics:
  - `CompanionMemoryStore` now classifies successful or failed storage transfers by resource class using real transfer deltas and records them into `PlayerPreferenceModel`,
  - `PlayerPreferenceModel` persists per-class owner/container preferences for at least `rare`, `bulk`, and `standard`,
  - `InventoryController` now reads those class-specific preferences based on the companion's current carried inventory mix when deciding owner handoff vs nearby-container storage.
- Added regression coverage in `PlayerPreferenceModelTest` for rare-vs-bulk storage preference learning and persistence.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.memory.InventoryDeltaAnalyzerTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.PostTaskSatisfactionTrackerTest --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Semantic storage memory now exists, but the planner prompt still only sees coarse text summaries. The LLM planner does not yet retrieve structured semantic rules such as rare/bulk cleanup policies as explicit planning context fields, so top-level autonomous reasoning still underuses the new learned semantics.

## 2026-03-13 Destination Inventory Delta Learning Milestone

- Re-centered the cycle on the remaining cross-entity learning gap after destination-aware episode labels: the companion now measures concrete destination-side inventory deltas for owner handoff, owner take, container storage, and container retrieval instead of inferring destination value only from outcome type strings.
- This changes live behavior in a player-testable way:
  - repeated delivery patterns that actually increase the owner's matching inventory now add stronger value to `inventory_deliver_to_owner`, so after several successful loops the companion should hand items to the player more readily when that route has produced real owner gain,
  - repeated chest/barrel storage patterns that actually increase stored matching items now add stronger value to `inventory_store_in_container`, so autonomous cleanup should shift toward nearby storage when that destination has been measurably effective instead of merely labeled as success,
  - retrieval/take actions now learn from the destination losing items while the companion gains them, which makes future supply-recovery behavior better distinguish between real successful transfers and empty or blocked destinations.
- Wired the loop through real runtime transfer state:
  - `InventoryTaskController` now snapshots owner/container inventories immediately before and after transfer actions,
  - `InventoryDeltaAnalyzer` can summarize arbitrary destination inventories into the same comparable format used by the carried-inventory learner,
  - `CompanionBehaviorSettings` persists the active destination baseline and last destination delta summary,
  - `PlannerLoop` and `CompanionMemoryStore` now feed destination delta summaries into task evaluation so strategy value updates reflect actual destination-side material change.
- Kept behavior-facing impact direct: the storage decision scorer in `InventoryController` already reads strategy values for owner vs container cleanup, so the new destination delta reward changes future cleanup choices instead of only enriching logs.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.InventoryDeltaAnalyzerTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.PostTaskSatisfactionTrackerTest --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Destination-side deltas are now concrete for transfer tasks, but the planner still does not retrieve or score long-horizon semantic summaries such as ?player prefers owner handoff for rare materials but container storage for bulk materials.? The reward traces exist, but the semantic compression layer is still weak.

## 2026-03-13 Destination-Aware Episode Value Milestone

- Re-centered the cycle on the next economic-learning blocker after raw inventory deltas: the companion now scores where resources or world changes ended up, not just whether its own carried inventory went up or down.
- This changes live behavior in a player-testable way:
  - repeated handoff strategies that actually end in `owner_secured` now build more durable value, so autonomous post-gather cleanup should increasingly favor direct delivery when that destination kept working well for the same player,
  - repeated nearby-container strategies that end in `container_secured` now gain explicit destination reward, so the companion can converge toward chest/barrel storage when that has been the safer successful pattern instead of treating all inventory reduction the same,
  - verified build/dig/utility completions now earn stronger strategy reward than vague success, while unverified world changes are penalized harder, so repeated play should make the companion trust verified world-changing strategies more than superficially completed ones.
- Wired the loop through the real runtime result path:
  - `PlannerLoop` now passes each task's `outcomeKind` into evaluation and episode tracking,
  - `LearningEpisodeTracker` persists the final task `outcomeKind` so episode reflections know whether the chain ended in owner delivery, container storage, verified structure placement, verified terrain clearing, or an unverified/blocking outcome,
  - `CompanionMemoryStore` now writes destination labels into evaluation and episode memories and folds destination-aware reward into strategy values,
  - `InventoryController` storage-choice scoring now reads the learned strategy value for `inventory_deliver_to_owner` and `inventory_store_in_container`, so the new reward changes actual cleanup behavior instead of only logging richer memories.
- Added regression coverage by extending `LearningEpisodeTrackerTest` with persisted `lastOutcomeKind` expectations while keeping the inventory and planner regression suite green.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.InventoryDeltaAnalyzerTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.PostTaskSatisfactionTrackerTest --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The companion now learns destination-aware value for task endings, but it still does not attribute cross-entity resource value precisely enough across whole chains. Owner inventory gain and container-secured value are inferred from runtime outcome type, not yet measured as concrete destination-side inventory deltas over time.

## 2026-03-13 Inventory Profit Learning Milestone

- Re-centered the cycle on the remaining economic-learning gap after integrating strategy values: the companion now measures real carried-inventory deltas across runtime tasks instead of estimating material gain/loss only from action family and success/failure.
- This changes live behavior in a player-testable way:
  - repeated gather and harvest strategies that actually increase the companion's carried target items now earn extra strategy value, so autonomous resource choice should converge faster toward targets that produced real inventory profit rather than merely reporting success,
  - repeated delivery or storage strategies that successfully reduce carried load now stop looking like false negatives in the learning loop, so the companion can learn that handing items to the player or putting them in containers was economically correct instead of treating every carried-item decrease as failure,
  - failed strategies that burn carried items now accumulate a clearer penalty, so repeated wasteful loops should become less likely over time even if their action family previously had a generic positive bias.
- Wired the loop through real runtime state instead of parallel fake counters:
  - `CompanionBehaviorSettings` now tracks the active task's inventory baseline and the last computed inventory-delta summary,
  - `CompanionBrain` captures the carried inventory snapshot when a runtime task becomes active,
  - `PlannerLoop` passes task-start and task-end inventory summaries into `CompanionMemoryStore.recordEvaluation`,
  - the new `InventoryDeltaAnalyzer` computes target-aware and net inventory deltas which now appear in evaluation memories and directly adjust per-strategy value updates.
- Added focused regression coverage in `InventoryDeltaAnalyzerTest` and extended `CompanionBehaviorSettingsTest` for runtime inventory baseline capture.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.InventoryDeltaAnalyzerTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.PostTaskSatisfactionTrackerTest --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Economic learning is now grounded in real carried-inventory deltas, but episode valuation still focuses on the companion's own inventory only. It does not yet attribute world-state change, owner inventory gain, or container transfer destination value strongly enough when judging whether a multi-step strategy truly paid off.

## 2026-03-13 Strategy Value Integration Milestone

- Re-centered the cycle on the next major learning blocker after collecting many separate signals: the companion now compresses task results, episode outcomes, danger cost, and player feedback into a persistent per-strategy value instead of relying only on disconnected success-rate memories.
- This changes live behavior in a player-testable way:
  - repeated strategies that succeed, finish without correction, and earn positive player feedback now build a higher `strategy value`, so autonomous gather/explore/farm selection becomes much more likely to reuse them,
  - repeated strategies that technically succeed but happen under high danger or keep drawing negative player correction now accumulate a lower or negative `strategy value`, so the companion becomes less eager to pick them even if raw success-rate memory alone looks acceptable,
  - because nearby resource selection, exploration target reuse, and farming target preference now all read the integrated strategy value, repeated play should produce a clearer shift toward strategies that were both effective and well-received overall.
- Kept the loop grounded in explicit runtime traces: `CompanionMemoryStore` now writes strategy-value deltas from task evaluation, episode completion, and player-feedback events, and `MemorySystem` persists and summarizes those values for both the fallback autonomous scorer and the LLM planning context.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.PostTaskSatisfactionTrackerTest --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Strategy values are now integrated and behavior-facing, but the runtime still estimates resource gain/loss coarsely from action family and result class. It does not yet measure concrete inventory deltas or material profit per episode, so economic learning remains approximate.

## 2026-03-13 Silent Satisfaction Reward Milestone

- Re-centered the cycle on the next missing approval signal after explicit reuse: the companion now converts quiet post-task acceptance into a real positive learning signal instead of only learning when the player explicitly reissues the same strategy.
- This changes live behavior in a player-testable way:
  - if the companion finishes a strategy successfully and the player leaves it alone for a while without redirecting or issuing another command, that completed strategy now receives a one-time delayed `AFFIRMED` reward,
  - repeated play therefore starts favoring strategies that not only succeed and get reused, but also finish cleanly without provoking immediate correction,
  - because autonomous gather/explore/farm scoring already reads `player_feedback_*` success rates, this quiet-acceptance reward directly increases future autonomous selection odds for strategies the player tends to leave alone.
- Kept the loop grounded in explicit runtime traces rather than hidden mood variables: `PlannerLoop` records successful completions into `PostTaskSatisfactionTracker`, `DialogueIntentExecutor` stamps the latest player-command time, and the planner only emits a silent approval reward when the queue is empty, enough time has passed, no newer player command arrived after completion, and that completed task has not already consumed its one-time silent reward.
- Added regression coverage in `PostTaskSatisfactionTrackerTest` for no-new-command gating and one-shot silent approval behavior.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.PostTaskSatisfactionTrackerTest --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The companion now learns from interruption, redirection, explicit reaffirmation, delayed reuse, and quiet acceptance, but it still lacks a richer multi-factor reward model that combines these player signals with resource profit/loss and danger exposure into a single long-horizon strategy value per episode family.

## 2026-03-13 Post-Completion Reuse Reward Milestone

- Re-centered the cycle on the next learning gap after in-progress affirmation: the companion now records delayed positive reward when the player comes back after a successful task and requests the same strategy again.
- This changes live behavior in a player-testable way:
  - if the companion successfully gathers wood, finishes, and later the player asks for wood again, that earlier completed `gather_wood` strategy now receives a delayed `AFFIRMED` reward instead of being forgotten once the queue empties,
  - the same delayed reward path works for completed exploration and farming strategies, so repeated reuse across separate play moments now pushes those strategy keys upward in future autonomous selection,
  - because gather/explore/farm autonomous scoring already reads `player_feedback_*` outcomes, this delayed reuse reward directly increases future selection odds without adding fake parallel state.
- Kept the loop grounded in explicit runtime traces: `PlannerLoop` now records completed tasks into a persisted `PostTaskSatisfactionTracker`, and `DialogueIntentExecutor` only emits delayed affirmation when a later actionable player request resolves to the same family/target key as a recently successful completed task within a bounded time window.
- Added regression coverage in `PostTaskSatisfactionTrackerTest` for recent successful-task lookup and persistence, alongside the updated player-feedback regression suite.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.PostTaskSatisfactionTrackerTest --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The companion now learns from delayed strategy reuse after success, but it still does not score passive satisfaction strongly enough, such as when the player leaves a completed result alone for a while without correction. Approval is now captured on explicit reuse, but not yet on quiet acceptance.

## 2026-03-13 Positive Strategy Affirmation Milestone

- Re-centered the cycle on the next missing half of the reward loop: the companion now records explicit positive reward when the player reaffirms the same active strategy instead of only learning from cancellations and redirections.
- This changes live behavior in a player-testable way:
  - if the companion is already gathering wood and the player keeps confirming or repeating the same wood-gathering intent, that active strategy now records durable positive `player_feedback_gather_wood` outcomes via `AFFIRMED`, so later autonomous passes become more willing to choose wood again,
  - the same positive reinforcement path applies to exploration and farming targets, so repeated `?? cave`, `??? wheat ?` style play can now push those targets upward instead of learning only from negative correction,
  - because autonomous gather/explore/farm scoring already reads `player_feedback_*` success rates, the new affirmation signal directly raises future strategy scores without adding a fake parallel preference variable.
- Kept the loop grounded in the real runtime task state: `DialogueIntentExecutor` only emits `AFFIRMED` when there is an active task and the new actionable intent resolves to the same family/target feedback key as the currently running task. Different requested keys still produce `REINSTRUCTED` negative feedback, so the approval and correction paths stay symmetric.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The companion now learns from both positive reaffirmation and negative correction during active strategies, but it still does not learn enough from delayed approval after a task finishes, such as the player leaving the outcome alone, requesting the same completed strategy later, or praising/accepting the result in normal conversation.

## 2026-03-13 Dialogue Reinstruction Learning Milestone

- Re-centered the cycle on the next missing reward signal after cancel/pause feedback: the companion now treats mid-task player re-instruction as explicit dissatisfaction instead of only learning when the player uses hard task-control commands.
- This changes live behavior in a player-testable way:
  - if the companion is currently biased toward `gather_wood` and the player repeatedly redirects it to `gather_stone`, the active `gather_wood` strategy now records a durable `player_feedback_gather_wood` failure via `REINSTRUCTED`, so later autonomous passes become less eager to choose wood again,
  - the same correction path works for exploration and farming targets, so repeated `cave ?? village`, `wheat ?? carrot` style play will gradually change what the companion picks on its own,
  - clarification/unsupported dialogue friction is now also summarized into planning context, so the LLM planner sees recent communication breakdown patterns instead of only task outcomes.
- Kept the learning loop grounded in real runtime state rather than fake preference toggles: `DialogueIntentExecutor` compares the currently active task with the newly requested actionable intent, writes negative feedback only when the requested strategy key actually changes, and also records an explicit evaluation summary for the redirect event.
- `PlayerFeedbackLearning` now derives the same family/target feedback keys from both runtime tasks and new LLM dialogue intents, which keeps correction learning aligned across player-command and autonomous-execution paths.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The companion now learns from redirection as well as task-control interruption, but it still does not turn successful player approval/acceptance after a strategy into an explicit positive reward signal. Satisfaction is still tracked more strongly through negative corrections than positive confirmations.

## 2026-03-13 Player Feedback Learning Milestone

- Re-centered the cycle on the next missing learning signal after episode success/failure: the companion now treats player interruption itself as a real reward signal instead of ignoring cancellations once a task had already started.
- This changes live behavior in a player-testable way:
  - repeatedly cancelling or pausing the same autonomous gather/explore/farm strategy now writes durable `player_feedback_*` outcomes that lower its future fallback score,
  - repeated resume/allow behavior records the opposite signal, so a strategy the player keeps letting continue remains eligible instead of being suppressed forever,
  - inventory cleanup preferences now blend task success, episode outcomes, explicit player preference learning, and player interruption feedback before choosing owner handoff vs nearby container storage.
- Closed the loop in both planner paths instead of only one:
  - `DialogueStateUpdater` now records cancel/pause/resume feedback against the active task,
  - `AutonomousActivityController` subtracts feedback penalties from gather/explore/farm reuse,
  - `CompanionMemoryStore` and `MemorySystem` now expose recent feedback summaries and aggregated feedback trends to the LLM planning context so the planner can also see strategies the player keeps rejecting.
- Added regression coverage in `PlayerFeedbackLearningTest` for stable feedback-key derivation and player-feedback trend summarization, and fixed the missing relationship-state interruption/resume hooks required by the new task-control path.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.PlayerFeedbackLearningTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - The companion now learns from player interruption and reuse signals, but player satisfaction is still inferred only from task control. It still lacks richer reward signals from approval, rejection, clarification frequency, and post-action re-instruction after normal dialogue turns.

## 2026-03-13 Chain Episode Learning Milestone

- Re-centered the cycle on the next biggest learning blocker after single-task preference accumulation: the companion now learns from multi-step task episodes, not just isolated task completions. A real LearningEpisodeTracker groups related task chains such as EXPLORE_AREA -> GATHER_RESOURCE -> STORE_ITEMS_IN_CONTAINER into one experience episode and finalizes that episode only when the chain actually ends or switches.
- This changes live behavior in a player-testable way:
  - repeated successful explore target -> gather target chains now raise episode_explore_* / episode_gather_* confidence and make the fallback autonomous planner more willing to pick those same targets again,
  - repeated chain failures such as ound resource -> storage follow-up failed now count against the same gather episode, so the companion can become less eager to repeat that resource loop under similar inventory conditions,
  - repeated successful or failed owner/container cleanup chains now bias post-gather storage selection beyond one-off task success memory.
- Kept the loop grounded in real runtime verification instead of fake learning: episode outcomes are produced only from actual task result callbacks in PlannerLoop, then written back into memory as explicit evaluation summaries plus durable episode_* action-outcome stats that later planning code reads.
- Planning context now includes recent episode trends, so the LLM planner sees chain-level learning summaries alongside task-level reflections and player preference summaries.
- Added regression coverage for episode grouping and persistence in LearningEpisodeTrackerTest, including the important gather-escalation case where an explore step and a gather-followup storage step are learned as one chain.
- Validation passed on 2026-03-13:
  - $env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest
  - $env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build
- Remaining blocker:
  - Episode learning now covers multi-step chains and feeds back into autonomous target choice, but the runtime still does not explicitly score player reaction/satisfaction from dialogue acceptance, interruption frequency, or confirmation behavior when judging whether a strategy should be repeated.
## 2026-03-13 Experience Preference Learning Milestone

- Re-centered the cycle on the user-requested learning core rather than more surface features: repeated player-issued inventory/gather/farming/exploration requests now accumulate in a persisted PlayerPreferenceModel, and task completion now writes explicit EVALUATION memories before reflection/demonstration capture.
- This creates a real behavior-change loop in live play instead of dialogue-only memory: player repeatedly asks for direct handoff vs nearby container storage -> preference scores persist on the companion -> post-gather storage selection now blends runtime success history with learned player preference -> repeated play can shift the companion toward owner delivery or container storage even before a fresh command.
- The same learned preference path now affects autonomous choices beyond storage cleanup:
  - gather scoring gets a learned target bias,
  - nearby resource auto-selection prefers player-favored resources when several are available,
  - farming target selection now includes learned crop preference,
  - exploration target selection can reuse a learned preferred target before falling back to generic heuristics.
- Added explicit evaluation logging to the planning memory context so the planner sees recent success/failure impact summaries instead of only raw reflections and failure snippets.
- Validation passed on 2026-03-13:
  - $env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.PlayerPreferenceModelTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest
  - $env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build
- Remaining blocker:
  - Player preference learning now changes several autonomous target choices, but there is still no richer long-horizon episodic summary that estimates resource profit/loss, danger cost, and player satisfaction per strategy across multiple-step task chains.
## 2026-03-13 Dig NxN Area-Intent Recovery Milestone

- Re-centered the cycle on the same highest-priority user-verified visible failure `7x7` area digging that still looked like a generic rough dig loop in live play: when the LLM already selected canonical `DIG_TERRAIN` but omitted both explicit `terrain_task` and `item_count`, the runtime could collapse into generic `dig near player` / `dig area near player` behavior instead of preserving the requested square excavation size.
- Kept the normal natural-language path LLM-first and did not expand Korean heuristics: the fix is a post-selection dig-argument recovery path only after `DIG_TERRAIN` is already chosen. `OpenAiDialogueModelClient` now infers a square `item_count` from `NxN` text in the original player utterance for dig-family outputs, and `ActionRegistry` / `DialogueStateUpdater` now reuse the same original utterance to synthesize a concrete area dig task when structured dig arguments arrive incomplete.
- This closes the visible live path the user reported: player natural language like `7x7` dig request -> LLM structured interpretation chooses `DIG_TERRAIN` -> missing dig args are recovered into `item_count=49` / `dig 7x7 area` instead of generic dig fallback -> `DigController` enters the fixed-footprint area excavation loop rather than roughly digging a few nearby blocks and stopping.
- Added focused regression coverage for both runtime arg recovery layers:
  - `ActionRegistryDigFallbackTest` now verifies square area task synthesis from the original dig utterance even when count is missing.
  - `OpenAiDialogueModelClientRegressionTest` now verifies dig-family structured output gets `item_count=49` from an original `7x7` player message when the provider omitted the slot.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.action.ActionRegistryDigFallbackTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - `DIG_TERRAIN` now preserves `NxN` area intent much more reliably into the real dig executor, but if the user still sees `7x7` completion fail in live play after this fix, the next pass should stay on the actual anchored excavation-completion loop rather than returning to dialogue-argument recovery.
## 2026-03-13 Dig Missing-Task Fallback Milestone

- Re-centered the cycle on the same highest-priority user-verified visible failure `7x7 ??? ??? ??? ???` and stayed off unrelated gather/reporting work: `DIG_TERRAIN` no longer silently no-ops just because the LLM already selected the canonical dig action but omitted the explicit terrain-task string.
- Reused the existing LLM-first action/directive pipeline rather than adding heuristics: `ActionRegistry.applyDig(...)` now synthesizes a real dig task from validated structured arguments (`item_count` -> `dig 7x7 area` / `dig area near player` / `dig near player`), and `DialogueStateUpdater` applies the same fallback for directive-only dig intents so the `DigController` always receives a non-blank terrain task when top-level intent is already `DIG_TERRAIN`.
- This closes the visible live path the user actually hit: player natural language -> LLM structured interpretation -> canonical `DIG_TERRAIN` -> fallback dig task synthesis when terrain arg is missing -> `DigController` tick enters instead of immediately resetting on blank task -> real block breaking / runtime verification can now start.
- Added focused regression coverage in `ActionRegistryDigFallbackTest` for square-area and generic dig fallback synthesis without expanding Korean heuristics or canned commands.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.action.ActionRegistryDigFallbackTest --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - `DIG_TERRAIN` now enters the real dig controller even when the structured output omitted a terrain-task string, but live 7x7 completion can still fail later inside the excavation loop on rough terrain. If real play still fails after this fix, the next pass should continue on the actual excavation-completion path rather than returning to intent heuristics.

## 2026-03-13 Dig Area-Column Frontier Milestone

- Re-centered the cycle on the same highest-priority user-verified visible failure `7x7 ??? ?? ??` and stayed off unrelated gather/reporting work: fixed-area dig no longer falls directly from one exhausted active column back to a full footprint rescan with no local excavation order.
- Reused the existing `DigController` and canonical `DIG_TERRAIN` path rather than adding a parallel excavation framework: when an anchored area dig verifies progress in one footprint column, it now enqueues orthogonally adjacent valid columns as a small area-column frontier, consumes that frontier before generic footprint rescans, and keeps excavation moving column-by-column in a local neighborhood.
- This tightens the live embodied loop for real play: player/debug `DIG_TERRAIN` -> fixed area anchor captured at task start -> active column is excavated with real block-breaking and runtime removal verification -> neighboring valid columns are queued as the next frontier -> controller consumes those frontier columns before widening back to the whole footprint -> truthful completion only when no verified diggable targets remain in the anchored area.
- Added focused regression coverage in `DigControllerToolSelectionTest` for area-column neighborhood recognition while preserving the same-column and reopened-column continuation checks.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Area dig now advances through a small neighboring-column frontier instead of fully resetting search after every column, but it still does not preserve a richer ordered worklist for more distant partially opened columns across the entire footprint. If live play still shows 7x7 requests failing, the next pass should preserve this anchored excavation model and strengthen broader multi-column ordering rather than widening search heuristics.

## 2026-03-13 Dig Active-Column Commitment Milestone

- Re-centered the cycle on the same highest-priority user-verified visible failure `7x7 ??? ?? ??` and stayed off unrelated gather/reporting work: fixed-area dig no longer re-evaluates every footprint column from scratch on every step after it already found a valid excavation column inside the anchored area.
- Reused the existing `DigController` and canonical `DIG_TERRAIN` path rather than adding a parallel excavation framework: area dig now commits to an active footprint column, keeps selecting diggable targets from that same column while it remains valid, and only falls back to wider footprint search when that active column is actually exhausted or blocked.
- This tightens the live embodied loop for real play: player/debug `DIG_TERRAIN` -> fixed area anchor captured at task start -> real diggable target chosen in one footprint column -> repeated real block breaking and runtime removal verification continue down that same column -> only after that column is no longer valid does the controller widen to the rest of the anchored footprint -> truthful completion only when no verified diggable targets remain.
- Added focused regression coverage in `DigControllerToolSelectionTest` for active area-column recognition while preserving the reopened-column continuation tests.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Area dig now commits to the current column until it is no longer valid, but it still does not keep a richer ordered worklist for multiple partially opened columns across the whole footprint. If live play still shows 7x7 requests failing, the next pass should preserve this anchored area model and add stronger multi-column excavation ordering rather than widening search heuristics.

## 2026-03-13 Dig Neighboring-Column Continuation Milestone

- Re-centered the cycle on the same highest-priority user-verified visible failure `7x7 ??? ?? ??` and stayed off unrelated gather/reporting work: fixed-area dig no longer treats rough-ground continuation as only the exact reopened footprint column when a nearby neighboring column becomes the more natural continuation after chained local stance changes.
- Reused the existing `DigController` and canonical `DIG_TERRAIN` path rather than adding a parallel excavation framework: reopened area-column persistence still strongly prefers the exact released column, but now gives a smaller bias to orthogonally adjacent footprint columns so area target selection can keep following a real neighboring continuation inside the same anchored 7x7-style footprint instead of falling straight back to generic area search.
- This tightens the live embodied loop for real play: player/debug `DIG_TERRAIN` -> fixed area anchor captured at task start -> blocked face cooldown and short reposition -> same rough-ground neighborhood reopens -> exact same column stays strongest while adjacent newly valid continuation columns remain locally preferred -> real block breaking and runtime removal verification continue inside the anchored footprint until no verified diggable targets remain.
- Added focused regression coverage in `DigControllerToolSelectionTest` for adjacent reopened area-column bias while preserving same-column stronger-priority checks.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Area dig now keeps same-column and neighboring-column continuation local to the anchored footprint after chained short stance changes, but it still does not persist a richer multi-column completion history across more than immediate neighbors. If live play still shows 7x7 requests failing, the next pass should preserve this anchored area model and strengthen multi-column completion persistence rather than widening search heuristics.

## 2026-03-13 Dig Reopened-Column Depth Refresh Milestone

- Re-centered the cycle on the same highest-priority user-verified visible failure `7x7 ??? ?? ??` and stayed off unrelated gather/reporting work: fixed-area dig no longer waits for a later generic target-selection pass before persisting deeper same-column continuation that becomes visible right when a blocked column is locally reopened.
- Reused the existing `DigController` and canonical `DIG_TERRAIN` path rather than adding a parallel excavation framework: when a blocked face is released after short repositioning, area dig now refreshes that reopened footprint column's stored completion min-Y immediately from the currently exposed same-column surface, while still reinforcing repeated reopened-column bias.
- This tightens the live embodied loop for real play: player/debug `DIG_TERRAIN` -> fixed area anchor captured at task start -> blocked face cooldown and short reposition -> same footprint column reopens -> reopened column immediately refreshes its persisted completion depth from real exposed continuation -> real block breaking and runtime removal verification continue in that column until the anchored footprint has no verified diggable targets left.
- Kept regression coverage focused on the same visible dig loop by updating `DigControllerToolSelectionTest` for repeated reopened-column persistence while preserving the existing area-column completion regression suite.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Area dig now refreshes same-column completion depth immediately when a reopened column exposes deeper continuation, but it still only reacts to the currently released column itself. If live play still shows 7x7 requests failing on rough ground, the next pass should preserve this anchored area model and strengthen completion persistence across neighboring columns whose valid continuation appears only after chained local stance changes rather than widening search heuristics.

## 2026-03-13 Dig Repeated Reopened-Column Persistence Milestone

- Re-centered the cycle on the same highest-priority user-verified visible failure `7x7 ??? ?? ??` and stayed off unrelated gather/reporting work: fixed-area dig no longer treats repeated short local releases of the same footprint column as a one-shot hint that quickly collapses back to generic area search.
- Reused the existing `DigController` and canonical `DIG_TERRAIN` path rather than adding a parallel excavation framework: repeated releases of the same reopened footprint column now accumulate a short reopen count, extend that column's persistence window, and strengthen same-column target bias so rough-ground excavation keeps returning to the same vertical continuation after multiple small stance changes.
- This tightens the live embodied loop for real play: player/debug `DIG_TERRAIN` -> fixed area anchor captured at task start -> blocked face cooldown and short reposition -> same footprint column reopens again -> repeated reopenings strengthen same-column continuation bias -> real block breaking and runtime removal verification continue in that column until the anchored footprint has no verified diggable targets left.
- Added focused regression coverage in `DigControllerToolSelectionTest` for repeated reopened area-column bias so multiple local releases now reinforce same-column continuation without widening the task heuristically.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Area dig now reinforces reopened same-column continuation across repeated short local releases, but it still does not persist a richer per-column completion history for columns whose deeper continuation appears only after multiple different local stance changes. If live play still shows 7x7 requests failing, the next pass should preserve this anchored area model and strengthen per-column completion persistence rather than widening search heuristics.

## 2026-03-13 Dig Reopened-Area-Column Bias Milestone

- Re-centered the cycle on the same highest-priority user-verified visible failure `7x7 ??? ?? ??` and stayed off unrelated gather/reporting work: fixed-area dig no longer loses same-column continuation just because a short local stance change reveals a different block in that same footprint column.
- Reused the existing `DigController` and canonical `DIG_TERRAIN` path rather than adding a parallel excavation framework: when a blocked nearby dig face is released after repositioning, area dig now remembers the reopened footprint column itself and gives later target selection a small same-column bias even if the exact reopened block changed.
- This tightens the live embodied loop for real play: player/debug `DIG_TERRAIN` -> fixed area anchor captured at task start -> blocked face cooldown and short reposition -> reopened same-column continuation remembered at the footprint-column level -> real block breaking and runtime removal verification continue in that reopened column instead of drifting away -> truthful completion only when the anchored footprint has no verified diggable targets left.
- Added focused regression coverage in `DigControllerToolSelectionTest` for the new reopened area-column bias so short repositioning now preserves same-column continuation without widening the task heuristically.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Area dig now remembers reopened footprint columns after short repositioning, but it still does not persist a richer stance history for rough-ground columns whose deeper continuation only appears after repeated local stance changes. If live play still shows 7x7 requests failing, the next pass should preserve this anchored area model and strengthen column completion persistence across repeated short local stance changes rather than widening the search heuristically.

## 2026-03-13 Dig Target-Selection Column Refresh Milestone

- Re-centered the cycle on the same highest-priority user-verified visible failure `7x7 ??? ?? ??` and stayed off unrelated gather/reporting work: fixed-area dig no longer waits for only the just-broken block's immediate below-face to deepen a column's completion goal.
- Reused the existing `DigController` and canonical `DIG_TERRAIN` path rather than adding a parallel excavation framework: area target selection now refreshes each stored column completion min-Y from the currently visible same-column exposed surface before picking the next block, so short repositioning or newly opened same-column exposure can deepen that column's persisted completion target.
- This tightens the live embodied loop for real play: player/debug `DIG_TERRAIN` -> fixed area anchor captured at task start -> per-column completion depth derived from real exposed surfaces -> repeated real block breaking and runtime removal verification -> later same-column exposed continuation discovered during target selection refreshes the stored column goal -> truthful completion only when the anchored footprint has no verified diggable targets left.
- Added focused regression coverage in `DigControllerToolSelectionTest` for `refreshedAreaColumnTargetMinY(...)` so column completion persistence now updates from later same-column scans without heuristically widening the task.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Area dig now refreshes column completion depth from later same-column exposed scans during target selection, but it still only persists per-column goals inside the same anchored footprint model. If live play still shows 7x7 requests failing on rough ground, the next pass should preserve this grounded footprint model and add stronger completion carry for columns whose diggable continuation is revealed only after a short local stance change.

## 2026-03-13 Dig Same-Column Continuation Scan Milestone

- Re-centered the cycle on the same highest-priority user-verified visible failure `7x7 ??? ?? ??` and stayed off unrelated gather/reporting work: fixed-area dig no longer updates a column's completion depth only from the immediately lower block beneath the last verified removal.
- Reused the existing `DigController` and canonical `DIG_TERRAIN` path rather than adding a parallel excavation system: after a verified removal in an anchored area footprint, dig now scans downward through the same column to find the next newly exposed diggable continuation and lowers that column's stored completion min-Y to include it.
- This tightens the live embodied loop for real play: player/debug `DIG_TERRAIN` -> fixed area anchor captured at task start -> per-column completion depth derived from real surface -> repeated real block breaking and runtime removal verification -> short same-column continuation scan catches deeper newly exposed blocks after excavation -> truthful completion only when the anchored footprint has no verified diggable targets left.
- Added focused regression coverage in `DigControllerToolSelectionTest` for repeated `updatedAreaColumnTargetMinY(...)` lowering so the column completion depth keeps moving downward only when newly revealed same-column continuation warrants it.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Area dig now scans farther down the same column when excavation reveals new continuation, but it still only updates the column goal from same-column discovery. If live play still shows 7x7 requests failing on rougher terrain, the next pass should keep this anchored per-column model and add per-column completion updates after short repositioning exposes continuation from a nearby stance rather than widening the target search heuristically.

## 2026-03-13 Dig Surface-Change Column Persistence Milestone

- Re-centered the cycle on the same highest-priority user-verified visible failure `7x7 ??? ?? ??` and stayed off unrelated gather/reporting work: fixed-area dig no longer keeps each footprint column stuck to only the first exposed surface it saw.
- Reused the existing `DigController` and canonical `DIG_TERRAIN` path rather than adding a parallel excavation system: after a verified block removal inside an anchored area footprint, dig now checks whether the block below in that same column became a real exposed diggable continuation and, if so, lowers that column's stored completion min-Y accordingly.
- This tightens the live embodied loop for real play: player/debug `DIG_TERRAIN` -> fixed area anchor captured at task start -> per-column shallow completion target derived from real surface -> repeated real block breaking and runtime removal verification -> newly exposed lower continuation in the same column updates the stored column target depth -> truthful completion only when the anchored footprint has no verified diggable targets left.
- Added focused regression coverage in `DigControllerToolSelectionTest` for `updatedAreaColumnTargetMinY(...)` so the per-column completion depth now explicitly deepens only when excavation reveals a lower valid continuation.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Area dig now updates each column's completion depth when excavation reveals a lower exposed continuation, but it still only reacts to the immediate same-column block below the last verified removal. If live play still shows 7x7 requests failing on rougher terrain, the next pass should keep this anchored per-column model and broaden completion-depth updates to newly exposed same-column continuations that appear after short repositioning rather than widening the search heuristically.

## 2026-03-13 Dig Per-Column Completion-Depth Milestone

- Re-centered the cycle on the same highest-priority user-verified visible failure `7x7 ??? ?? ??` and stayed off unrelated gather/reporting work: fixed-area dig no longer treats every footprint column as sharing only one global shallow completion depth.
- Reused the existing `DigController` and canonical `DIG_TERRAIN` path rather than adding a parallel excavation planner: area dig now tracks a per-column completion min-Y derived from the first real diggable surface discovered in that column, scans a slightly taller local surface window, and keeps clearing that column down to its own stored completion depth instead of stopping at the same global band for every column.
- This tightens the live embodied loop for real play: player/debug `DIG_TERRAIN` -> fixed area anchor captured at task start -> per-column surface discovery inside the anchored footprint -> repeated real block breaking and runtime removal verification down each column's own shallow target depth -> truthful completion only when no verified diggable targets remain inside the anchored 7x7-style footprint.
- Added focused regression coverage in `DigControllerToolSelectionTest` for the new `areaDigMaxY(...)` and `areaColumnCompletionMinY(...)` behavior while keeping dig/planner/compiler regression coverage in place.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Area dig now keeps a per-column shallow completion depth, but it still derives that depth from the first discovered exposed surface in each column. If live play still shows 7x7 requests failing on rougher ground, the next pass should keep this anchored per-column model and add stronger per-column completion persistence for columns whose exposed surface changes during excavation.

## 2026-03-13 Dig Column-Depth Carry Milestone

- Re-centered the cycle on the same user-verified visible failure `7x7 ??? ?? ??` and stayed off unrelated controller-local tuning: fixed-area dig now carries progress down the same footprint column instead of treating every exposed block in the area as equally fresh.
- Reused the existing `DigController` and canonical `DIG_TERRAIN` path rather than adding a parallel excavation planner: area dig now records the deepest verified block removed per footprint column and biases target selection toward the next lower block in that same column when it stays within the anchored depth budget.
- This tightens the live embodied loop for real play: player/debug `DIG_TERRAIN` -> fixed area anchor captured at task start -> repeated real block breaking and runtime removal verification inside the same footprint -> same-column depth carry keeps the companion digging downward through uneven shallow terrain instead of skimming the top of many columns and stopping early.
- Added focused regression coverage in `DigControllerToolSelectionTest` for area-column depth carry bias while keeping dig/planner/compiler regression coverage in place.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Area dig now has a fixed anchor, shallow depth budget, and same-column depth carry, but it still does not persist a per-column target depth goal across the whole footprint. If live testing still shows 7x7 requests failing in rough ground, the next pass should keep this anchored model and add per-column completion depth state rather than reverting to broad search heuristics.

## 2026-03-13 Dig Footprint Depth-Carry Milestone

- Re-centered the cycle on the same user-verified visible failure `7x7 ??? ?? ??` instead of drifting back into gather/internal work: fixed-area dig no longer assumes only a single shallow surface layer inside the anchored footprint.
- Reused the existing `DigController` and canonical `DIG_TERRAIN` path rather than adding a parallel excavation planner: owner-centered area dig now scans each footprint column downward through a small depth budget, so a 7x7-style task can keep selecting verified diggable blocks below the initial surface when uneven terrain or shallow drop-offs exist inside the same anchored area.
- This tightens the real embodied loop for live play: player/debug `DIG_TERRAIN` -> fixed area anchor captured at task start -> repeated real target selection inside the same footprint with shallow depth carry -> real block breaking and runtime removal verification -> truthful completion when the anchored area is actually cleared instead of stopping after only the first visible surface layer.
- Added focused regression coverage in `DigControllerToolSelectionTest` for the new area-dig depth budget/min-Y logic while keeping dig/planner/compiler regression coverage in place.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Area dig now has a fixed anchor and shallow depth carry, but it still uses one small shared depth budget across the whole footprint. If live testing still shows 7x7 tasks failing on more uneven ground, the next pass should keep this anchored model and carry per-column depth state rather than widening controller-local scoring again.

## 2026-03-13 Dig Fixed-Area Anchor Milestone

- Re-centered the cycle on the user-verified visible failure `7x7 ??? ?? ??` instead of more gathering/internal contract work: wide `DIG_TERRAIN` area tasks no longer keep drifting with the owner's current position after the task starts.
- Reused the existing `DigController` and canonical `DIG_TERRAIN` path rather than adding a parallel excavation system: area dig now captures a fixed owner-centered footprint anchor when the task begins, keeps selecting dig targets from that anchored footprint even if the owner walks away, and evaluates footprint completion against the same frozen area.
- This tightens the real embodied loop for live play: player/debug `DIG_TERRAIN` -> canonical dig task -> fixed 7x7-like footprint anchor captured at task start -> repeated real block breaking and runtime removal verification inside that same footprint -> truthful completion when the original area is actually cleared instead of chasing a moving owner and never finishing.
- Added focused regression coverage in `DigControllerToolSelectionTest` for preserving the area dig anchor and for the owner-support-column exception while keeping dig/planner/compiler regression coverage in place.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Area dig now freezes the target footprint instead of following owner drift, but it still assumes a shallow surface footprint. If live testing still shows 7x7 requests failing on uneven terrain, the next pass should keep this fixed-area model and add depth carry across the footprint rather than reverting to moving-anchor cleanup.

## 2026-03-13 Dig Area-Footprint Completion Milestone

- Re-centered the cycle on the highest-priority user-verified failure instead of more internal gathering work: `DIG_TERRAIN` now treats wide untargeted ground-dig requests as a real area-footprint task instead of a loose one-block-at-a-time cleanup.
- Reused the existing `DigController`, canonical `DIG_TERRAIN` path, and runtime block verification instead of adding a parallel excavation framework: area dig now derives a square footprint from either `item_count` or an `NxN` task string like `7x7`, searches the owner-centered footprint for real diggable surface blocks, skips the owner support column, and treats the footprint as complete when no verified diggable targets remain in that area.
- This closes a more visible embodied loop for real play: player/debug `DIG_TERRAIN` -> canonical dig task -> area-footprint target selection around the owner -> real block breaking and runtime removal verification -> repeated progression across the requested footprint -> truthful completion once the footprint is actually cleared, instead of stalling on a partial local cleanup that never finishes a 7x7-style dig request.
- Added focused regression coverage in `DigControllerToolSelectionTest` for deriving area dig footprint counts/radius from `item_count` or `NxN` task text and for protecting the owner support column during area completion checks.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Area dig now has a real owner-centered footprint and completion rule, but it still assumes a shallow one-layer surface excavation around the owner. If live testing still shows 7x7 requests failing in uneven terrain, the next pass should preserve this footprint model while teaching the controller to carry depth across the footprint rather than falling back to local target exhaustion.

## 2026-03-13 Gather Verified Carry-Signal Refresh Milestone

- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path and avoided another same-face/local-score tuning pass: queued post-gather cleanup refresh no longer depends only on requested-resource count growth.
- Reused the existing `GatherController`, `InventoryController`, queued gather follow-up chain, and runtime inventory verification instead of adding a parallel partial-completion framework: active gather now tracks both verified requested-resource progress and verified total carried gather inventory growth, and either signal can explicitly refresh queued `DELIVER_ITEMS_TO_PLAYER` / `STORE_ITEMS_IN_CONTAINER` follow-up tasks.
- This closes a broader grounded chain in real play: player/debug `GATHER_RESOURCE` -> actual search/harvest/drop pickup/inventory verification -> local gather or explore-resume path accumulates carried resources -> any verified gather-side carry growth refreshes queued cleanup from current runtime state -> truthful delivery/storage cleanup follows the refreshed chain instead of a stale requested-count-only guess.
- Added focused regression coverage in `GatherControllerProgressTest` for refreshing queued storage from both requested-resource growth and broader verified gather carry growth while keeping gather/exploration/task/planner regression coverage in place.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest --tests dev.aicompanion.mod.task.CompanionTaskQueueTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Gather now refreshes queued cleanup from both verified requested-resource growth and broader verified gather carry growth, but the explicit trigger still treats all gather-side carry growth the same. The next pass should distinguish stronger partial-completion edges from incidental carry changes without adding a parallel framework.

## 2026-03-13 Gather Partial-Completion Cleanup Milestone

- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path and avoided another local scoring-only pass: when a gather task now fails after verifying that some requested resources were already collected, it no longer collapses into an undifferentiated full failure.
- Reused the existing `GatherController` and queued storage follow-up path rather than adding a parallel partial-result framework: gather failure now computes a truthful partial-completion summary from the verified requested-resource count, records that partial failure outcome, and reuses the existing post-gather cleanup queue so the carried resources can still be handed to the owner or stored in a nearby container.
- This closes a larger visible chain in real play: player/debug `GATHER_RESOURCE` -> actual harvest/drop pickup/inventory verification -> target exhaustion or blocked failure before requested amount is met -> truthful "partially collected X before stopping" summary -> existing `DELIVER_ITEMS_TO_PLAYER` / `STORE_ITEMS_IN_CONTAINER` follow-up path closes the carried-resource side instead of leaving the partial gather as a bare failure with no explicit cleanup chain.
- Added focused regression coverage in `GatherControllerProgressTest` for truthful partial-gather failure summaries while keeping gather/exploration/task/planner regression coverage in place.
- Validation passed on 2026-03-13:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest --tests dev.aicompanion.mod.task.CompanionTaskQueueTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Gather now has a truthful partial-completion cleanup path, but the partial result still rides on the same boolean runtime task result as full failure. The next pass should preserve this visible closure while tightening how partial verified gather outcomes are represented across the existing queue/controller path without introducing a parallel framework.

## 2026-03-13 Gather Requested-Carry Progress Trigger Milestone



- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path and avoided another controller-local score pass: queued delivery/storage refresh no longer relies only on the drop-pickup helper that first introduced an explicit carry-growth trigger.

- Reused the existing `GatherController` inventory verification path rather than introducing a parallel event framework: active gather now tracks the verified carried count for the requested resource across ticks, so any real requested-resource growth in the resumed gather loop can trigger the same queued post-gather storage refresh path, while still refreshing immediately on verified drop pickup.

- This broadens the grounded gather loop without leaving the existing architecture: player/debug `GATHER_RESOURCE` -> local gather or explore-resume chain -> actual requested-resource inventory growth is verified from runtime state -> queued pending/committed `DELIVER_ITEMS_TO_PLAYER` / `STORE_ITEMS_IN_CONTAINER` follower is refreshed from the new carry state -> later truthful cleanup follows the updated chain instead of a stale handoff guess.

- Added focused regression coverage in `GatherControllerProgressTest` for refreshing queued storage only when verified carry actually grows, while keeping gather/exploration/task/planner regression coverage in place.

- Validation passed on 2026-03-13:

  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest --tests dev.aicompanion.mod.task.CompanionTaskQueueTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`

  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`

- Remaining blocker:

  - Gather now tracks verified requested-resource carry growth across the active loop and uses it to refresh queued storage follow-up, but the explicit refresh trigger still keys off requested-resource count only. The next pass should extend the same truthful partial-completion trigger to other gather-side verified carry signals without inventing a parallel framework.



## 2026-03-13 Gather Verified Carry-Growth Trigger Milestone





- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path and avoided another controller-local score-only pass: queued delivery/storage refresh is no longer only a passive tick-time re-evaluation.


- Reused the existing `GatherController`, `InventoryController`, and queued gather follow-up chain rather than introducing a parallel event bus: when verified nearby drop pickup produces real carried-resource growth, `GatherController` now explicitly triggers queued post-gather storage refresh from that verified carry-growth edge.


- This tightens the broader grounded gather chain in real play: player/debug `GATHER_RESOURCE` -> local gather or explore-resume chain -> actual drop pickup and inventory increase verification -> explicit carry-growth refresh trigger -> pending or committed `DELIVER_ITEMS_TO_PLAYER` / `STORE_ITEMS_IN_CONTAINER` follow-up rewritten from the current runtime carry state before the chain continues.


- Added focused regression coverage in `GatherControllerProgressTest` for only triggering the storage refresh path when verified carry actually grows, while keeping gather/exploration/task/planner regression coverage in place.


- Validation passed on 2026-03-13:


  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest --tests dev.aicompanion.mod.task.CompanionTaskQueueTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`


  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`


- Remaining blocker:


  - Gather now has an explicit verified carry-growth trigger for queued storage refresh, but that trigger currently fires from nearby drop pickup verification only. The next pass should tighten the same explicit partial-completion trigger around other verified carry-growth edges in the resumed gather loop without building a parallel framework.





## 2026-03-13 Gather Committed Storage Refresh Milestone







- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path and avoided falling back into same-target score tuning: after the previous pass promoted empty-handed pending delivery/storage intent into a committed cleanup task once real carry appeared, the queued gather follow-up can now keep adapting when the best delivery-vs-storage choice changes again while resumed gathering continues.



- Reused the existing `GatherController`, `ExplorationController`, `InventoryController`, and `CompanionTaskQueue` rather than adding a parallel chain manager: the queued follow-up refresh path now rewrites both `gather-followup-pending` and committed `gather-followup` storage followers from the current runtime inventory state, while still leaving unrelated external inventory tasks alone.



- This closes a larger end-to-end grounded loop in broader real situations: player/debug `GATHER_RESOURCE` -> local gather exhaustion -> queued `EXPLORE_AREA -> GATHER_RESOURCE -> DELIVER/STORE` carry-over -> exploration lead resumes gather -> actual harvest/drop pickup/inventory gain can first promote a pending follower into a committed cleanup task and then later refresh that same committed cleanup if the carried-material growth changes whether owner handoff or nearby container storage is the more truthful next action.



- Added focused regression coverage in `GatherControllerProgressTest` for refreshing an already committed gather follow-up when carried inventory changes the post-gather storage decision, while keeping gather/exploration/task/planner regression coverage in place.



- Validation passed on 2026-03-13:



  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest --tests dev.aicompanion.mod.task.CompanionTaskQueueTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`



  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`



- Remaining blocker:



  - Gather now refreshes both pending and committed gather-managed storage followers from the current carried inventory state, but that refresh still runs from the current controller tick rather than from a more explicit chain-level partial-completion contract. The next pass should tighten how partial verified carry growth emits that refresh trigger without introducing a parallel framework.







## 2026-03-13 Gather Pending-to-Committed Storage Promotion Milestone









- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path and avoided falling back into local face-score tuning: once a resumed gather chain starts producing real carried resources, its queued storage follow-up is no longer left as a hypothetical pending follower.




- Reused the existing `GatherController`, `ExplorationController`, `CompanionTaskQueue`, and inventory follow-up actions rather than adding a parallel carry framework: the pending follower refresh path now promotes `gather-followup-pending` into a committed `gather-followup` task as soon as real carried inventory exists, while still keeping empty-handed explore carry-over pending until actual material gain is verified.




- This closes a more truthful larger chain in broader real situations: player/debug `GATHER_RESOURCE` -> local gather exhaustion -> queued `EXPLORE_AREA -> GATHER_RESOURCE -> pending DELIVER/STORE` handoff -> exploration lead resumes gather -> actual harvest/drop pickup/inventory increase happens -> pending delivery/storage follower is promoted into a real committed cleanup task -> later gather completion or another exploration interruption preserves the now-real carried-resource cleanup instead of treating it like an empty-handed hypothetical.




- Added focused regression coverage in both `GatherControllerProgressTest` and `ExplorationControllerProgressTest` for promoting a pending storage follower into a committed follow-up once real carried inventory exists, while keeping planner/task/exploration regression coverage in place.




- Validation passed on 2026-03-13:




  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest --tests dev.aicompanion.mod.task.CompanionTaskQueueTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`




  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`




- Remaining blocker:




  - Gather now promotes pending storage follow-up into a committed cleanup task once real carry appears, but the committed follow-up still reflects a single refreshed decision at that moment. If continued resumed gathering materially changes the best delivery-vs-storage choice afterward, the chain still depends on later refresh points rather than a fuller rolling carry-over policy.









## 2026-03-13 Gather Explore-Resume Storage Refresh Milestone











- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path and stayed off another local face-scoring-only pass: when a gather escalation reaches a real exploration lead and is about to resume `GATHER_RESOURCE`, the queued pending post-gather delivery/storage follower can now be refreshed immediately against the newly changed runtime context instead of waiting for the resumed gather tick.





- Reused the existing shared `InventoryController`, `GatherController`, `ExplorationController`, and `CompanionTaskQueue` rather than adding a parallel carry-over framework: `CompanionBrain` now injects the shared inventory state into `ExplorationController`, and exploration success reuses `GatherController`'s pending-follow-up refresh helper to rewrite only `gather-followup-pending` followers before the chain flips back into `GATHER_RESOURCE`.





- This closes a larger truthful chain in broader real situations: player/debug `GATHER_RESOURCE` -> grounded local anchor pursuit -> exploration handoff after real exhaustion -> exploration arrival changes nearby owner/container context -> pending `DELIVER_ITEMS_TO_PLAYER` / `STORE_ITEMS_IN_CONTAINER` follower is refreshed before gather resume -> actual harvest/drop pickup/inventory verification completes the gather -> refreshed inventory follow-up closes the carried-resource side without stale storage intent from the older pre-exploration context.





- Added focused regression coverage in `ExplorationControllerProgressTest` for refreshing a pending storage follower when exploration finds a better storage context, while keeping gather/task/planner/exploration regression coverage in place.





- Validation passed on 2026-03-13:





  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest --tests dev.aicompanion.mod.task.CompanionTaskQueueTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`





  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`





- Remaining blocker:





  - Gather now refreshes pending delivery/storage intent at the exploration-to-gather resume boundary, but the refreshed pending follower still reflects a single expected decision at resume time. If later verified harvest makes the carried inventory materially different from that expectation, the chain still relies on post-gather completion logic to adapt. The next pass should preserve this larger closure while tightening how the resumed chain refreshes delivery/storage intent after verified carried-material growth.











## 2026-03-13 Gather Pending Storage Carry-Over Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path and stayed on the broader gather closure instead of another local scoring pass: the explore-resume gather chain can now carry an anticipated post-gather delivery/storage intent even when the companion is still empty-handed at the moment of exploration escalation.






- Reused the existing `InventoryController`, `GatherController`, `ExplorationController`, `CompanionTaskQueue`, and inventory follow-up actions rather than adding a parallel framework: `InventoryController` now exposes an expected post-gather storage decision for empty-handed gather escalations, and `GatherController` can build a queued `EXPLORE_AREA -> GATHER_RESOURCE -> pending DELIVER/STORE` chain when the surrounding runtime state strongly suggests that collected items should be handed off or stored afterward.






- Kept failure truthful across the same boundary: the carried-over follower uses a distinct pending follow-up source, and `ExplorationController` now drops those pending storage followers on gather-escalation exploration failure while still preserving already-real storage cleanup followers that came from genuinely carried items.






- Kept completion truthful across the same boundary: if a pending storage follower was already queued behind the resumed gather, verified gather completion reuses that queued action instead of enqueueing a duplicate, so the same chain can close as `gather -> deliver/store` once actual harvest/drop pickup/inventory gain is verified.






- This closes a larger end-to-end loop in broader real situations: player/debug `GATHER_RESOURCE` -> grounded local search anchors -> exploration handoff after real exhaustion -> explore success resumes original gather amount -> actual harvest/drop pickup/inventory increase verification -> pre-carried or anticipated queued delivery/storage follow-up closes the carried-resource side; explore failure truthfully removes the phantom resumed gather and pending empty-handed storage follower.






- Added focused regression coverage for empty-handed explore-resume-storage chain construction and for dropping `gather-followup-pending` followers during gather-escalation exploration failure, while keeping planner/gather/exploration regression coverage in place.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest --tests dev.aicompanion.mod.task.CompanionTaskQueueTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`






- Remaining blocker:






  - Gather now carries pending storage intent across empty-handed exploration escalation, but that expected storage decision is still chosen from a compact environmental heuristic inside `InventoryController` rather than being refreshed after exploration finds a more specific anchor or lead. The next pass should let the resumed gather refresh that carry-over storage intent once exploration materially changes the context, without adding a duplicate framework.













## 2026-03-13 Gather Explore-Queue Carry-Over Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path and avoided another local face-scoring-only pass: when grounded gather search now escalates into exploration, the handoff can preserve a real queued chain instead of relying only on controller-local resume state.






- Reused the existing `CompanionTaskQueue`, `GatherController`, `ExplorationController`, and inventory follow-up actions rather than creating a parallel framework: gather exhaustion now builds a canonical queue chain of `EXPLORE_AREA -> GATHER_RESOURCE` and, when there are already carried items that need cleanup, appends the existing `DELIVER_ITEMS_TO_PLAYER` or `STORE_ITEMS_IN_CONTAINER` follow-up task behind the resumed gather.






- Tightened failure truthfulness across the explore boundary: if the active exploration head was a `gather-escalation` task and exploration aborts, the queue now drops the phantom resumed gather follower while preserving only an existing storage follow-up, so the planner can fail the exploration head truthfully without blindly auto-running a stale resumed gather.






- Tightened completion truthfulness across the same boundary: if a post-gather storage action was already pre-queued behind the resumed gather, verified gather completion now reuses that queued storage follow-up instead of enqueueing a duplicate.






- This closes a broader in-game grounded loop in one chain: player/debug `GATHER_RESOURCE` -> local anchor pursuit -> local exhaustion -> canonical queued `EXPLORE_AREA` handoff -> exploration lead success resumes queued `GATHER_RESOURCE` with the original requested count -> actual harvest/drop pickup/inventory verification -> existing queued delivery/storage follow-up closes the carried-item side; or exploration failure truthfully fails the gather escalation and only optional storage cleanup remains.






- Added focused regression coverage for the new chain construction, follower trimming after gather-escalation exploration failure, and queue follower replacement while keeping planner/exploration/gather regression coverage in place.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest --tests dev.aicompanion.mod.task.CompanionTaskQueueTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`






- Remaining blocker:






  - Gather now carries the queued explore-resume-storage chain across exploration boundaries, but the storage intent is only pre-queued when there are already carried items before the exploration handoff. The next pass should preserve explicit post-gather delivery/storage intent across the handoff even when the carried inventory is initially empty, without duplicating queue entries or inventing a parallel framework.













## 2026-03-13 Gather Explore-Resume-Store Closure Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path and avoided another controller-local face-scoring pass: when grounded gather search now exhausts nearby anchors for supported resource families, the companion escalates into a real `EXPLORE_AREA` task instead of only stalling or failing locally.






- Reused the existing `TaskQueue`, `ExplorationController`, `GatherController`, and post-gather inventory follow-up path rather than adding a parallel framework: gather exhaustion now replaces the active head with an exploration task for a real sector target (`forest` for wood, resource-specific sectors for coal/stone/dirt/sand/food/utility), and exploration success resumes `GATHER_RESOURCE` while preserving any outstanding requested amount for the same resource.






- This closes a larger end-to-end grounded loop in broader real situations: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit chooses real local anchors -> local anchors fail to produce a reachable target -> controller hands off to canonical `EXPLORE_AREA` -> exploration runtime verifies a useful lead -> controller resumes `GATHER_RESOURCE` with the original requested count -> actual harvest/drop pickup/inventory gain verification completes the gather -> existing queued `DELIVER_ITEMS_TO_PLAYER` or `STORE_ITEMS_IN_CONTAINER` follow-up can still close the inventory side truthfully.






- Added focused regression coverage in `GatherControllerProgressTest` for exploration-handoff eligibility and in `ExplorationControllerProgressTest` for preserving outstanding gather amount across the explore-to-gather resume path, while keeping planner and exploration regression coverage in place.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`






- Remaining blocker:






  - Gathering now escalates into real exploration and resumes the original gather count when a useful lead is found, but the storage follow-up still becomes explicit only after gather completion. The next pass should carry explicit post-gather delivery/storage intent cleanly across the explore-resume boundary without introducing a duplicate framework.













## 2026-03-13 Gather Same-Face Material-Gain Reinforcement Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after same-target local scoring started reinforcing recent-progress direction from repeated same-face verified harvests, that reinforcement still ignored whether those same-face successes had actually produced repeated material gain.






- Reused the existing `GatherController` rather than adding a new planner or memory layer: same-face verified drop pickup now accumulates a short same-face material-gain signal, and the recent-progress refresh helper uses that signal to tighten the refresh cap further when repeated same-face continuation is not only harvesting blocks but also converting that continuation into real collected items.






- This keeps the grounded in-game gather loop tighter: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit chooses/maintains a real search anchor -> same-target multi-face resource reopens a face -> verified same-face harvest + nearby drop pickup produces real inventory gain -> controller reinforces the same-face direction signal with that material gain before comparing nearby continuations -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for material-gain-aware same-face progress refresh while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now reinforces same-face direction with repeated verified material gain, but that reinforcement still keys off a short bounded accumulator rather than a richer rolling material-gain history for the same face. The next pass should let same-face material gain decay over time instead of behaving as a short capped bucket.













## 2026-03-13 Gather Repeated Same-Face Harvest Reinforcement Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after same-target local scoring started refreshing decayed recent-progress direction from verified same-face harvest depth, that refresh still treated isolated same-face success and repeated same-face success the same way.






- Reused the existing `GatherController` rather than adding a new memory system: verified same-face harvest now keeps a short same-face success streak, and the recent-progress refresh helper uses that streak to tighten the refresh cap further when the same face keeps paying off across repeated verified harvests.






- This keeps the grounded in-game gather loop tighter: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit chooses/maintains a real search anchor -> same-target multi-face resource reopens a face -> repeated verified same-face harvests accumulate a short streak -> local scoring refreshes recent progress direction more aggressively for that same face before comparing nearby continuations -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for repeated same-face harvest reinforcement while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now reinforces recent-progress direction with repeated same-face verified harvests, but the reinforcement still keys off a short streak only and not off the actual inventory/collection gain across those repeated successes. The next pass should let repeated verified same-face material gain strengthen the same-face direction signal more directly.













## 2026-03-13 Gather Same-Face Harvest-Depth Refresh Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after same-target multi-face local scoring started refreshing decayed recent-progress direction on verified same-face continuation, that refresh still used a fixed cap instead of scaling with how meaningfully the same face had actually reopened.






- Reused the existing `GatherController` rather than adding a new planner: verified same-face harvest now records a small local harvest-depth signal from the active same-face continuation geometry, and the recent-progress refresh helper uses that depth to refresh the direction signal more strongly for deeper same-face recovery than for shallow recovery.






- This keeps the grounded in-game gather loop tighter: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit chooses/maintains a real search anchor -> same-target multi-face resource reopens a face -> verified same-face harvest succeeds -> controller records small same-face harvest depth -> local scoring refreshes recent progress direction by that verified depth before comparing nearby continuations -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for depth-aware same-face progress refresh while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now refreshes recent-progress direction by verified same-face harvest depth, but the depth still comes from a small local geometry heuristic rather than from a richer repeated-harvest continuation history on that same face. The next pass should let repeated same-face verified harvests reinforce that direction signal cumulatively.













## 2026-03-13 Gather Same-Face Progress Refresh Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after same-target multi-face local scoring started using smoothly decayed recent progress direction, that signal still recovered only from search-progress recency and not from newly verified same-face harvest success.






- Reused the existing `GatherController` rather than adding a new recovery path: when the same local face direction that already carries recent progress also lines up with the currently verified same-face continuation, the progress-age signal is refreshed before scoring, so a face that has actually started harvesting again can quickly regain local momentum.






- This keeps the grounded in-game gather loop tighter: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit chooses/maintains a real search anchor -> same-target multi-face resource cools one face and reopens another -> controller compares reopened-face freshness, anchor coherence, owner coherence, height-band continuity, stand quality, and refreshed recent local progress direction in one scoring pass -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for same-face progress-age refresh while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now refreshes decayed recent-progress direction on same-face verified continuation, but that refresh still uses a fixed refresh cap rather than scaling with how much verified same-face harvest progress was recovered. The next pass should let verified same-face harvest depth influence how strongly the progress-direction age is refreshed.













## 2026-03-13 Gather Continuous Progress-Direction Decay Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after same-target multi-face local scoring started using recent local progress direction, that signal still decayed in two coarse steps instead of fading more smoothly as the last productive direction aged.






- Reused the existing `GatherController` rather than adding a new recovery subsystem: recent local progress direction now uses a small continuous decay curve across the short validity window, so the controller keeps a stronger preference for the direction that was productive just now and gradually relaxes that preference instead of dropping it in one abrupt step.






- This keeps the grounded in-game gather loop tighter: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit chooses/maintains a real search anchor -> same-target multi-face resource cools one face and reopens another -> controller compares reopened-face freshness, anchor coherence, owner coherence, height-band continuity, stand quality, and smoothly age-decayed local progress direction in one scoring pass -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for continuous recent-progress decay while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now decays recent local progress-direction influence smoothly with age, but that influence is still refreshed only by search-progress recency rather than explicitly by newly verified same-face harvest success. The next pass should let verified same-face harvest progress reinforce the decayed direction signal more directly.













## 2026-03-13 Gather Progress-Direction Decay Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after same-target multi-face local scoring started using recent local progress direction, that signal still stayed at a fixed strength instead of fading as the last productive direction became older.






- Reused the existing `GatherController` rather than adding a new recovery layer: recent local progress direction now contributes a stronger bonus only when it is very fresh and a weaker bonus across the rest of the short window, so the controller prefers the direction that was productive just now without letting an older direction outweigh fresher same-target evidence for too long.






- This keeps the grounded in-game gather loop tighter: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit chooses/maintains a real search anchor -> same-target multi-face resource cools one face and reopens another -> controller compares reopened-face freshness, anchor coherence, owner coherence, height-band continuity, stand quality, and age-decayed recent local progress direction in one scoring pass -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for age-decayed progress-direction bias while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now decays recent local progress-direction influence with age, but the decay is still stepwise rather than sensitive to whether the same-target alternate face also gained new verified harvest progress. The next pass should let verified same-face harvest progress refresh that decayed direction influence more directly.













## 2026-03-13 Gather Progress-Direction-Aware Alternate-Face Balancing Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after same-target multi-face local scoring started blending anchor coherence, owner coherence, height-band continuity, and stand-option quality for freshly reopened alternate faces, that balance still ignored whether the reopened continuation also preserved the most recent real local progress direction.






- Reused the existing `GatherController` rather than adding a new recovery system: the same alternate-face scoring term now adds a small bonus when the reopened continuation matches the recent local progress direction derived from the actual in-world search-progress position, so the companion keeps following the same productive local flow more often instead of flipping to a merely fresh side face.






- This keeps the grounded in-game gather loop tighter: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit chooses/maintains a real search anchor -> same-target multi-face resource cools one face and reopens another -> controller compares reopened-face freshness, anchor coherence, owner coherence, height-band continuity, stand quality, and recent local progress direction in one scoring pass -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for progress-direction-aware alternate-face priority while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now balances same-target alternate faces with freshness, anchor coherence, owner coherence, height-band continuity, stand quality, and recent local progress direction, but it still does not distinguish whether that progress direction is itself recent enough to outweigh a stronger newly reopened face under pressure. The next pass should let progress-direction influence decay more explicitly with age.













## 2026-03-13 Gather Stand-Quality-Aware Alternate-Face Balancing Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after same-target multi-face local scoring started blending anchor coherence, owner coherence, and height-band continuity for freshly reopened alternate faces, that balance still ignored whether the reopened continuation also had the stronger local stand-option quality on that same edge.






- Reused the existing `GatherController` rather than adding a new recovery framework: the same alternate-face scoring term now also adds a small bonus for stronger local stand-option quality and same-band stand quality on the reopened continuation, so same-target alternate faces with better nearby footing win more often than equally fresh but shakier alternatives.






- This keeps the grounded in-game gather loop tighter: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit chooses/maintains a real search anchor -> same-target multi-face resource cools one face and reopens another -> controller compares reopened-face freshness, anchor coherence, owner coherence, height-band continuity, and local stand-option quality in one scoring pass -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for stand-quality-aware alternate-face priority while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now balances same-target alternate faces with anchor coherence, owner coherence, height-band continuity, and stand-option quality, but it still does not distinguish whether the better-footed reopened continuation also preserves the more recent local progress direction better than an alternative on the same target. The next pass should blend recent local progress-direction continuity into the same alternate-face balance.













## 2026-03-13 Gather Height-Band-Aware Alternate-Face Balancing Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after same-target multi-face local scoring started blending anchor coherence and owner coherence for freshly reopened alternate faces, that same decision still ignored whether the reopened continuation also preserved the current stable height-band edge that had recently been working.






- Reused the existing `GatherController` rather than adding a new recovery layer: the same anchor/owner-aware alternate-face scoring term now also adds a small bonus when the reopened face direction keeps the same recent height-band continuity edge stable over the short continuity window, so reopened continuations that are coherent in direction and in vertical band recover more strongly than awkward same-target alternatives.






- This keeps the grounded in-game gather loop tighter: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit chooses/maintains a real search anchor -> same-target multi-face resource cools one face and reopens another -> controller compares reopened-face freshness, anchor coherence, owner coherence, and recent height-band continuity in one local scoring pass -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for height-band-aware alternate-face priority while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now balances reopened alternate faces with anchor coherence, owner coherence, and height-band continuity, but it still does not distinguish whether that reopened continuation also preserves the stronger local stand-option quality that had recently been paying off on the same edge. The next pass should blend stand-option quality into the same alternate-face balance.













## 2026-03-13 Gather Owner-and-Anchor Alternate-Face Balancing Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after same-target local continuation started balancing freshly reopened alternate faces against anchor-coherent stable continuation, that balancing still treated owner coherence as a separate weak term instead of part of the same reopened-face decision.






- Reused the existing `GatherController` rather than adding a new planner: the same local alternate-face scoring term now directly blends anchor coherence and owner coherence, so a freshly reopened face gets the strongest push when it aligns with both the current search anchor and the owner-facing side, and gets a softer penalty when it only matches the owner but pulls away from the active anchor.






- This keeps the grounded in-game gather loop tighter: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit chooses/maintains a real search anchor -> same-target multi-face resource cools one face and reopens another -> controller compares reopened-face freshness, anchor coherence, and owner coherence together in one local scoring pass -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for owner-and-anchor-aware alternate-face priority while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now balances reopened alternate faces with both anchor and owner coherence, but it still does not distinguish whether the owner-coherent reopened face also preserves the current local height-band continuity better than an anchor-coherent alternative. The next pass should blend height-band continuity into the same owner/anchor alternate-face balance.













## 2026-03-13 Gather Anchor-vs-Reopened Face Balancing Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after stable local continuation started preferring anchor-coherent faces, same-target multi-face recovery still did not directly compare a freshly reopened alternate face against an anchor-coherent stable continuation.






- Reused the existing `GatherController` rather than adding a new planner: local continuation scoring now adds a small anchor-aware alternate-face term, so a freshly reopened alternate face gets extra help when it also matches the current search-anchor side, while a freshly reopened face that pulls away from the active anchor gets a small counterweight.






- This keeps the grounded in-game gather loop tighter: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit chooses/maintains a real search anchor -> same-target multi-face resource cools one face and reopens another -> controller now compares reopened-face freshness and anchor coherence in the same local scoring pass -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for anchor-aware alternate-face priority while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now directly balances reopened alternate faces against anchor-coherent stable continuation, but it still does not distinguish whether the anchor-coherent continuation also preserves owner coherence better than the reopened alternative in the same scoring term. The next pass should blend owner coherence and anchor-aware alternate-face balancing more explicitly.













## 2026-03-13 Gather Anchor-Coherent Continuation Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after stable same-direction continuation started preferring owner-coherent local faces, otherwise-stable candidates still did not distinguish whether they stayed more naturally inside the current grounded search-anchor neighborhood.






- Reused the existing `GatherController` rather than adding a new planner: local frontier reposition scoring now adds a small anchor-coherent bias based on the current search anchor, so when otherwise-similar same-target continuations exist the companion prefers the one that stays more aligned with the active gather anchor.






- This keeps the grounded in-game gather loop tighter: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit chooses/maintains a real search anchor -> same-target local continuation compares nearby stable faces -> controller favors owner-coherent continuation and now also slightly favors the face that keeps motion aligned with the current anchor neighborhood -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for anchor-coherent local continuation bias while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:i-companion-modi_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now prefers anchor-coherent stable local continuation, but it still does not distinguish whether the anchor-coherent continuation is also the one whose horizontal face direction has just freshly reopened on the same target. The next pass should weight same-target anchor-coherent continuation against freshly reopened alternate-face direction more explicitly.













## 2026-03-13 Gather Owner-Coherent Continuation Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after alternate-face confidence recovery started requiring short-window same-direction height-band stability, local continuation still treated equally stable faces the same even when one continuation stayed more naturally on the owner-facing side of the resource cluster.






- Reused the existing `GatherController` rather than adding a new planner: local frontier reposition scoring now adds a small bias for stable same-direction continuation candidates that align with the owner-facing side of the target, so when otherwise-similar local continuations exist the companion prefers the more owner-coherent one.






- This keeps the grounded in-game gather loop tighter: player/debug `GATHER_RESOURCE` -> same-target multi-face resource maintains stable local continuation on multiple faces -> controller compares those same stable candidates -> owner-coherent face gets a small priority boost -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for owner-coherent local continuation bias while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now prefers owner-coherent stable same-direction continuation, but it still does not distinguish whether that owner-coherent continuation also keeps the companion inside the current search-anchor neighborhood better than a less coherent alternative. The next pass should bias stable local continuation toward anchor-coherent continuation as well.













## 2026-03-13 Gather Height-Band Stability Window Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after alternate-face confidence started restoring with same-direction height-band continuity, that continuity still counted even when it appeared for only a single brief tick instead of staying stable across a short recent window.






- Reused the existing `GatherController` rather than adding a new recovery framework: the controller now tracks a short same-direction height-band continuity streak for the active local continuation and only grants the extra height-band stability bonus when that continuity has remained aligned for a short recent window.






- This keeps the grounded in-game gather loop tighter: player/debug `GATHER_RESOURCE` -> same-target multi-face resource cools one face -> alternate face decays on repeated failures -> same-direction continuation and same-band footing return -> controller waits for that continuity to persist briefly before adding the extra recovery bonus -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for same-direction height-band stability while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now requires short-window height-band stability before giving the extra recovery bonus, but it still does not distinguish whether the stable continuation is also directionally closer to the owner-facing side versus a less useful far side. The next pass should bias stable same-direction recovery toward owner-coherent local continuation when both are available.













## 2026-03-13 Gather Height-Band Stability Window Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after alternate-face confidence started restoring with same-direction height-band continuity, that continuity still counted even when it appeared for only a single brief tick instead of staying stable across a short recent window.






- Reused the existing `GatherController` rather than adding a new recovery framework: the controller now tracks a short same-direction height-band continuity streak for the active local continuation and only grants the extra height-band stability bonus when that continuity has remained aligned for a short recent window.






- This keeps the grounded in-game gather loop tighter: player/debug `GATHER_RESOURCE` -> same-target multi-face resource cools one face -> alternate face decays on repeated failures -> same-direction continuation and same-band footing return -> controller waits for that continuity to persist briefly before adding the extra recovery bonus -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for same-direction height-band stability while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now requires short-window height-band stability before giving the extra recovery bonus, but it still does not distinguish whether the stable continuation is also directionally closer to the owner-facing side versus a less useful far side. The next pass should bias stable same-direction recovery toward owner-coherent local continuation when both are available.













## 2026-03-13 Gather Height-Band Stability Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after alternate-face confidence started restoring with same-direction stand-option quality, that recovery still treated every same-direction stand option as equally useful even when some options drifted off the height band that had actually been working.






- Reused the existing `GatherController` rather than adding a new planner: alternate-face confidence restoration now adds a small same-direction height-band continuity bonus when the currently usable stand options on that face stay aligned with the active local vertical edge side, so smoother same-band continuations recover more quickly than awkward height transitions.






- This tightens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> same-target multi-face resource cools one face -> alternate face decays on repeated failures -> the same alternate face direction reopens and real progress returns -> controller restores alternate-face confidence using progress depth + face renewal + stand quality + same-height-band continuity -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for same-direction height-band continuity recovery while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now restores alternate-face confidence with same-direction height-band continuity, but it still does not distinguish whether that same-band continuity remained stable across a short recent window versus appearing for a single tick. The next pass should let short-window continuity stability affect confidence recovery.













## 2026-03-13 Gather Alternate Height-Band Continuity Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after alternate-face confidence started restoring with same-direction stand-option quality, that recovery still did not distinguish whether those stand options stayed on the same height band that had actually been paying off.






- Reused the existing `GatherController` rather than adding a new planner: alternate-face confidence restoration now adds a small same-direction height-band continuity bonus when the currently usable stand options on that face stay aligned with the active local vertical edge side, so smoother same-band continuations recover faster than awkward height transitions.






- This keeps the grounded in-game gather loop tighter: player/debug `GATHER_RESOURCE` -> same-target multi-face resource cools one face -> alternate face decays on repeated failures -> the same alternate face direction reopens and real progress returns -> controller restores alternate-face confidence using progress depth + face renewal + stand quality + same-height-band continuity -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for same-direction height-band continuity recovery while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now restores alternate-face confidence with same-direction height-band continuity, but it still does not distinguish whether the renewed same-band continuation is path-stable over a few ticks versus only briefly available in one frame. The next pass should favor same-direction continuity that remains stable across a short recent window.













## 2026-03-13 Gather Alternate Height-Band Quality Milestone













- Re-audited the repo against the current code and kept the cycle on `resource gathering`, which is still the highest-value visible capability remaining in bucket 2. `dig` is already in bucket 1 territory, while `gather` still benefits from stronger local continuation in real mixed-height resource situations.






- Reused the existing `GatherController` rather than adding a new planner or recovery framework: alternate-face confidence restoration now incorporates same-direction local stand-option quality, so a reopened alternate face with multiple viable nearby stand points recovers confidence more strongly than a weaker same-direction continuation.






- This tightens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit -> same-target multi-face resource cools one face -> alternate face decays on repeated failures -> the same alternate face direction reopens and the companion makes real progress again -> controller restores alternate-face confidence using progress depth + face renewal + same-direction stand quality -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for same-direction stand-option quality recovery while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now restores alternate-face confidence with same-direction stand quality, but it still does not distinguish whether those stand options lie on the same height band that has recently been paying off versus a more awkward height transition. The next pass should weight alternate-face confidence recovery by same-direction height-band continuity.













## 2026-03-13 Gather Alternate Stand-Quality Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after alternate-face confidence started restoring with same-direction face renewal, that recovery still treated every reopened same-direction continuation as if it had the same nearby footing quality.






- Reused the existing `GatherController` rather than adding a new recovery planner: alternate-face confidence restoration now adds a small bonus when the same face direction has multiple nearby walkable stand options, so stronger same-direction local continuation geometry helps confidence recover faster.






- This keeps the grounded in-game gather loop tighter: player/debug `GATHER_RESOURCE` -> same-target multi-face resource cools one face -> alternate face decays on repeated failures -> the same alternate face direction reopens and the companion makes real progress again -> controller checks same-direction face renewal plus nearby stand-option quality -> alternate-face confidence restores more when that continuation has better local footing -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for same-direction stand-option quality recovery while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now restores alternate-face confidence with same-direction stand quality, but it still does not distinguish whether those stand options lie on the same height band that has recently been paying off versus a more awkward height transition. The next pass should weight alternate-face confidence recovery by same-direction height-band continuity.













## 2026-03-13 Gather Same-Direction Face-Renewal Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after alternate-face confidence started restoring on real resumed progress, that recovery still used only generic exposed-face quality and did not distinguish whether the same alternate face direction itself had actually reopened more cleanly.






- Reused the existing `GatherController` rather than adding a new perception layer: alternate-face confidence restoration now adds a small bonus when the same alternate face direction that is trying to recover is itself currently exposed again, so same-direction face-quality renewal directly helps that local continuation recover.






- This keeps the grounded in-game gather loop tighter: player/debug `GATHER_RESOURCE` -> same-target multi-face resource cools one face -> alternate face gets boosted and then decays on repeated failures -> the same alternate face direction opens up more clearly and the companion makes real progress again -> controller restores alternate-face confidence with same-direction face renewal before the next full harvest -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for same-direction face-renewal bonus while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now restores alternate-face confidence with same-direction face renewal, but it still does not distinguish between a weak single-face reopen and a stronger same-direction continuation where nearby local geometry has opened multiple usable stand options. The next pass should weight alternate-face confidence recovery by local continuation quality around that same face direction.













## 2026-03-13 Gather Alternate-Face Confidence Restore Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after repeated immediate alternate-face failures started decaying the alternate-face boost, the controller still had no way to recover that confidence before a full harvest success when the same alternate face clearly started paying off again.






- Reused the existing `GatherController` rather than adding a new confidence layer: real resumed search progress on the same recently boosted alternate face now partially restores its local confidence using the same grounded progress-depth and face-quality signals already used elsewhere in gather recovery.






- This keeps the grounded in-game gather loop tighter: player/debug `GATHER_RESOURCE` -> same-target multi-face resource cools one failed face -> alternate face is boosted -> repeated immediate alternate-face failures decay that boost -> the companion makes real progress on that same alternate face again -> controller partially restores alternate-face confidence before the next full harvest -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for alternate-face confidence restoration while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now restores alternate-face confidence on real resumed progress, but the restore still uses generic exposed-face quality rather than whether that same face direction itself reopened more cleanly. The next pass should tie alternate-face confidence recovery more tightly to same-direction face-quality renewal.













## 2026-03-13 Gather Alternate-Face Decay Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after the controller started preferring a freshly reopened alternate face over a cooled failed face on the same target, that alternate-face boost could still linger too long when the alternate face itself immediately failed again.






- Reused the existing `GatherController` rather than adding a parallel recovery layer: repeated immediate failures on the same boosted alternate face now accumulate a short local failure count, and the alternate-face priority boost decays inside the same local continuation scoring path until it naturally drops away.






- This keeps the grounded in-game gather loop tighter: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit -> same-target multi-face resource cools one failed face -> a different face freshly reopens and is preferred -> that alternate face fails again immediately -> controller increments short alternate-face failure pressure -> alternate-face boost decays before the next local continuation choice -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for alternate-face priority decay while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now decays repeated immediate alternate-face failures, but it still only resets that decay when a new reopened face direction appears or the target changes. The next pass should also let verified same-face progress recover alternate-face confidence before a full harvest succeeds.













## 2026-03-13 Gather Alternate Reopened Face Priority Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after the controller started cooling only the failed horizontal face direction on a same-target multi-face resource, local continuation still did not explicitly prefer a different face that had just reopened after that failure.






- Reused the existing `GatherController` rather than adding a new gather planner: when the same target still has a short cooled failed face direction and a different horizontal face has freshly reopened, local continuation scoring now adds a small explicit priority bias for that freshly reopened alternate face so it outranks the cooled failed face more clearly.






- This tightens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit -> mixed-height local target exposes multiple side faces -> one same-target face continuation fails and cools -> another face on that same target reopens -> controller prefers the fresh alternate face before broader retargeting -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for freshly reopened alternate-face priority while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now prefers a freshly reopened alternate face over a cooled failed face on the same target, but it still does not taper that alternate-face boost when the alternate face itself immediately fails without verified progress. The next pass should decay that alternate-face boost on repeated immediate failures.













## 2026-03-13 Gather Same-Target Face Cooldown Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after reopened side-face freshness became direction-aware, local continuation still had no way to cool only the failed face direction when the same target block exposed multiple horizontal faces at once.






- Reused the existing `GatherController` rather than adding a new planner: when a local frontier retry fails on a multi-face target, the controller now remembers that failed horizontal face direction on the same target for a short cooldown and subtracts a small score only from continuation candidates that reuse that same face direction.






- This tightens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit -> mixed-height local target exposes multiple side faces -> one same-target face continuation fails -> controller cools only that failed face direction -> nearby continuation can pivot to another still-open face on the same target before broader retargeting -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for same-target failed horizontal-face direction cooldown while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now cools a failed horizontal face direction on the same target, but it still does not distinguish whether a different face on that same target has just reopened after the failed retry. The next pass should let newly reopened alternate faces outrank the cooled failed face more explicitly.













## 2026-03-13 Gather Horizontal Face Direction Locality Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after fresh side-face reopen bias was added and immediate failed retries could burn it down, local continuation still treated all horizontal faces on the same target as if they had reopened together.






- Reused the existing `GatherController` rather than adding a new recovery layer: the controller now exposes direction-aware test hooks for reopened horizontal-face bias and clears stale reopened-face freshness whenever the local target changes or disappears, so the short bias remains attached to the actually reopened side instead of leaking across targets.






- This keeps the grounded in-game gather loop tighter: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit -> mixed-height local target partially reopens on a side face -> controller tracks that face-local freshness for local continuation -> if the target clears or the gather focus shifts, stale side-face freshness is dropped before the next local continuation choice -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for direction-aware reopened-face bias while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now keeps reopened side-face freshness tied to direction and clears stale cross-target freshness, but it still does not remember which same-target face direction specifically failed after reopening when multiple horizontal faces are open at once. The next pass should cool that failed face direction more selectively than the rest of the target.













## 2026-03-13 Gather Fresh Side-Face Burn Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after freshly reopened side faces gained a short continuation bias, that freshness could still linger too long when the same reopened face failed immediately and the controller should have moved on faster.






- Reused the existing `GatherController` rather than adding a parallel recovery layer: when a blocked local candidate matches the same current target that had just gained fresh horizontal face exposure, the controller now burns that freshness window immediately so the short side-face bias drops away before the next local continuation choice.






- This strengthens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> mixed-height local target gains a fresh side face -> controller briefly biases side-face continuation -> same fresh face fails immediately and falls into blocked-candidate recovery -> freshness window is burned -> nearby local continuation re-mixes sooner -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for burned fresh-side-face bias while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now burns fresh side-face bias when an immediate retry fails, but it still does not track which specific horizontal face reopened. The next pass should preserve face-direction locality so only the failed reopened face loses freshness.













## 2026-03-13 Gather Reopened Side-Face Freshness Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after same-edge confidence started restoring with movement depth and face quality, local continuation still treated a freshly reopened side face too similarly to a target that only had an old top face exposed.






- Reused the existing `GatherController` rather than adding a new perception framework: the controller now tracks when horizontal gather faces on the current target increase, treats that as a freshly reopened side-face moment, and gives vertical side-candidate continuation a short bias window before it falls back to the normal local frontier mix.






- This strengthens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit -> mixed-height local target partially reopens -> controller detects fresh horizontal face exposure -> vertical side continuation gets a short freshness bias -> actual harvest/pickup/inventory verification still decides truthful completion or failure before broader retargeting.






- Added focused regression coverage in `GatherControllerProgressTest` for reopened side-face freshness bias while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now prefers freshly reopened side faces over stale top-only recovery, but it still does not discount that freshness when the reopened side face fails immediately without any matching progress. The next pass should let failed fresh side-face attempts burn down that freshness faster.













## 2026-03-13 Gather Face-Quality Confidence Restore Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after same-edge confidence started restoring by resumed movement depth, the controller still ignored whether the candidate face had actually opened up again, so a shallow shuffle and a truly improved exposed gather face could restore confidence too similarly.






- Reused the existing `GatherController` rather than adding a new perception layer: resumed same-edge progress now blends movement-depth recovery with a small exposed-face-quality bonus based on how many gather faces are open on the current target block, while staying inside the same local frontier confidence loop.






- This strengthens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit -> recent same-edge preference decays on repeated failures -> same-edge progress resumes -> controller measures movement depth and renewed exposed-face quality -> edge confidence partially restores by the blended amount -> nearby local continuation remains grounded in the edge that is reopening before actual harvest/pickup/inventory verification decides completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for face-quality-based recent-edge confidence restoration while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now restores same-edge confidence with movement depth plus renewed face quality, but it still does not distinguish between newly reopened side faces and already-open top faces when choosing the next local continuation. The next pass should bias toward the face that actually reopened most recently.













## 2026-03-13 Gather Progress-Depth Confidence Restore Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after same-edge confidence started restoring on resumed progress, that restore was still flat and treated a tiny reposition the same as a more meaningful approach improvement on the same mixed-height edge.






- Reused the existing `GatherController` rather than adding a new confidence layer: local frontier progress now measures resumed movement depth and restores more same-edge confidence when the companion has made a more substantial nearby approach improvement, while still staying inside the existing grounded search-progress tracker.






- This strengthens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit -> recent edge preference decays after repeated same-edge failures -> companion resumes actual progress on that same edge -> controller restores confidence by a depth-weighted amount -> local continuation stays grounded in the edge that is truly reopening before harvest/pickup/inventory verification decides completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for progress-depth-based recent-edge confidence restoration while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now restores same-edge confidence by resumed progress depth, but that restore still uses only movement depth and not renewed line quality around the candidate face. The next pass should blend progress depth with renewed face quality before lifting edge confidence.













## 2026-03-13 Gather Edge-Confidence Progress Restore Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after recent mixed-height edge preference started decaying on repeated same-edge failures, that preference still only recovered on a full verified harvest success and could stay too pessimistic even when the companion had clearly resumed real movement progress on the same edge.






- Reused the existing `GatherController` rather than adding a parallel confidence system: when local frontier pursuit resumes real search progress on the same recently verified edge neighborhood, the controller now partially restores that edge confidence by reducing the accumulated same-edge failure count before the next full harvest completes.






- This strengthens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit -> verified edge harvest -> same-edge continuation stalls and decays preference -> companion resumes actual nearby progress on that same edge -> controller partially restores edge confidence -> nearby local continuation remains grounded in the edge that is paying off again before actual harvest/pickup/inventory verification decides completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for progress-based recent-edge confidence restoration while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now restores same-edge confidence on real resumed progress, but the restoration is still generic and does not distinguish whether that progress was shallow repositioning or a more substantial approach improvement. The next pass should weight restored confidence by progress depth.













## 2026-03-13 Gather Edge-Preference Decay Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after the controller started preferring the last verified mixed-height edge neighborhood, that preference still stayed too sticky when follow-up attempts on the same edge kept failing.






- Reused the existing `GatherController` rather than adding a new gather planner: the controller now increments a short failure count when blocked local continuation keeps happening on the same recently verified edge neighborhood, and the local edge preference decays inside the same frontier-scoring path until it naturally drops away if that edge stops paying off.






- This strengthens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit -> verified local harvest on an edge neighborhood -> same-edge continuation initially preferred -> repeated same-edge blocked follow-ups increment failure count -> edge preference decays -> other nearby local continuation gets selected before broader retargeting -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for decaying recent-edge preference while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now decays recent edge preference after repeated same-edge failures, but that decay is still count-based rather than progress-based. The next pass should let real resumed progress on the same edge restore confidence before a full new harvest success happens.













## 2026-03-13 Gather Recent Edge-Continuation Bias Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after failed vertical retries started preserving edge locality, local `GATHER_RESOURCE` continuation still did not remember which mixed-height edge neighborhood had just succeeded, so the controller could re-mix nearby edge options too eagerly instead of staying on the edge that was already yielding verified harvests.






- Reused the existing `GatherController` rather than adding a parallel planner: after a verified harvest the controller now records the high-side or low-side edge neighborhood of that success and temporarily biases local vertical continuation candidates on the same edge, while keeping all completion and failure decisions grounded in the existing harvest/pickup/inventory verification path.






- This strengthens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit -> verified local harvest on a mixed-height edge -> controller records the successful edge neighborhood -> next nearby vertical local continuation on that same edge gets a small preference -> actual harvest/pickup/inventory verification still decides truthful completion or failure before broader retargeting.






- Added focused regression coverage in `GatherControllerProgressTest` for recent verified edge-neighborhood bias while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now prefers the last verified mixed-height edge neighborhood, but it still does not decay that preference based on repeated failed follow-up attempts from the same edge after the initial success. The next pass should taper that edge preference when the continuation stops paying off.













## 2026-03-13 Gather Vertical Edge-Locality Cooldown Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after vertical retry failure causes were split, local `GATHER_RESOURCE` still cooled the whole retry style too broadly and did not remember whether the failed retry came from the high side or low side of the same mixed-height cluster edge.






- Reused the existing `GatherController` rather than adding a new recovery framework: the controller now records the edge locality of the active vertical retry, carries that high-side or low-side locality into the same short retry cooldown window, and only penalizes the matching edge side when the same vertical retry style would otherwise be reused immediately.






- This strengthens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit -> verified local frontier candidate selected -> mixed-height local retry attempted -> runtime failure records style + failure cause + high/low edge locality -> nearby local continuation scoring only cools the matching failed edge -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for vertical retry edge-locality separation while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now preserves high-side versus low-side edge locality for failed vertical retries, but local frontier recovery still does not remember how recently the companion actually harvested from that same edge neighborhood. The next pass should lightly prefer the last verified edge neighborhood before broader local mixing.













## 2026-03-13 Gather Vertical Failure-Cause Split Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after vertical retry-style cooldown was added, local `GATHER_RESOURCE` recovery still treated all failed upward/downward retries as the same kind of failure even though some retries died from awkward body angle while others died from an actually blocked short path.






- Reused the existing `GatherController` rather than adding a new recovery framework: when a local vertical retry falls through to blocked-candidate recovery, the controller now records whether that retry failed under active movement pressure or idle path obstruction and carries that failure cause into the same short retry-style cooldown window.






- This strengthens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit -> verified local frontier candidate selected -> short vertical retry attempted -> runtime stall resolves into body-space awkwardness vs short path obstruction -> controller cools the failed vertical retry style with the matching failure cause -> nearby local continuation is scored more accurately before truthful harvest/pickup/inventory verification decides completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for vertical retry failure-cause classification and cooldown separation while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now distinguishes vertical retry failures caused by awkward body angle versus short path obstruction, but it still does not track whether the failed retry happened on the high side or low side of the same mixed-height cluster edge. The next pass should preserve that side-specific locality so repeated retries stay even more grounded.













## 2026-03-13 Gather Vertical Retry Cooldown Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after upward and downward vertical recovery were scored differently, local `GATHER_RESOURCE` continuation could still repeat the same just-failed vertical retry mode immediately when another nearby continuation existed.






- Reused the existing `GatherController` rather than adding a new recovery framework: the controller now records the most recent failed vertical retry style inside the same local frontier loop and temporarily penalizes that same upward or downward retry mode, so other nearby continuation candidates get a chance before the identical failed vertical re-approach is reused.






- This strengthens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit -> verified local frontier candidate selected -> short vertical retry attempted -> retry style fails and local candidate cools -> controller keeps local frontier continuation but penalizes the same failed vertical retry style for a short window -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` for vertical retry style cooldown while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now cools the most recent failed upward/downward vertical retry style, but it still does not distinguish whether that failure came from body-space awkwardness or short path obstruction near the local stand point. The next pass should separate those two local failure causes before retry-style reuse.













## 2026-03-13 Gather Vertical Recovery Bias Split Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after short vertical local recovery was added, upward short-ledge retries and downward drop-edge retries still shared the same score, so mixed-height `GATHER_RESOURCE` clusters could resume from a less natural nearby stand point.






- Reused the existing `GatherController` rather than adding a new movement layer: short vertical local reposition now applies different score bias depending on whether the companion is trying to step up to the resource or settle down toward a lower exposed resource edge, while staying inside the same grounded local frontier recovery path.






- This strengthens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit -> verified local frontier candidate selected -> nearby mixed-height cluster causes approach stall -> controller scores upward ledge recovery and downward drop-edge recovery differently -> real walkable local stand point is chosen -> actual harvest/pickup/inventory verification still decides truthful completion or failure before wider retarget takes over.






- Added focused regression coverage in `GatherControllerProgressTest` for upward/downward vertical recovery bias separation while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now scores upward short-ledge and downward drop-edge recovery differently, but local frontier recovery still does not remember which vertical retry style just failed. The next pass should avoid immediately reusing the same failed vertical retry mode when another nearby continuation exists.













## 2026-03-13 Gather Short-Vertical Frontier Recovery Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after exposed-face gating was added, nearby `GATHER_RESOURCE` candidates on short ledges or one-block height offsets still shared the same local recovery path as flat awkward candidates, so clustered resources at small vertical steps could fall out of local continuation too early.






- Reused the existing `GatherController` rather than adding a parallel movement framework: local frontier reposition now recognizes short vertical height differences, appends nearby vertical stand candidates around the target block, and lightly prefers those candidates when the blocked resource is only one block above or below the companion.






- This strengthens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit -> verified local frontier candidate selected -> nearby one-block ledge or short drop causes approach stall -> controller computes a real short-vertical stand point and retries locally -> actual harvest/pickup/inventory verification still decides truthful completion or failure before any wider retarget path takes over.






- Added focused regression coverage in `GatherControllerProgressTest` for short vertical local reposition gating while preserving planner and exploration regression coverage.






- Validation passed on 2026-03-13:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now distinguishes short vertical local reach from flat awkward local candidates, but it still does not separate upward short-ledge recovery from downward drop-edge recovery in target scoring. The next pass should bias those two cases differently so the most natural nearby continuation is chosen first.













## 2026-03-12 Gather Exposed-Face Reposition Gating Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after tiny local side-step recovery was added, `GATHER_RESOURCE` could still spend that recovery on genuinely buried or occluded nearby candidates instead of reserving it for candidates that only needed a better body angle.






- Reused the existing `GatherController` rather than adding a parallel visibility subsystem: local frontier reposition now requires a real exposed gather face on the target block before the controller attempts a tiny side-step stand point, so buried/occluded nearby candidates fall through to the existing blocked-candidate cooldown and requeue path instead of repeating the same awkward local retry.






- This strengthens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> grounded anchor pursuit -> verified local frontier candidate selected -> nearby approach stall -> controller checks for an exposed face -> only exposed-face candidates get one tiny side-step re-approach -> otherwise blocked/requeue recovery takes over -> actual harvest/pickup/inventory verification still decides truthful completion or failure.






- Added focused regression coverage in `GatherControllerProgressTest` so tiny local reposition now requires both nearby-stalled timing and an exposed-face-eligible target shape.






- Validation passed on 2026-03-12:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now distinguishes exposed-face local candidates from buried or occluded ones before tiny side-step recovery, but it still does not distinguish horizontal face awkwardness from short vertical reach awkwardness inside the same local frontier recovery loop.













## 2026-03-12 Gather Local Side-Step Recovery Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after continuity bias and blocked-candidate recovery, nearby `GATHER_RESOURCE` candidates with awkward body-space could still jump straight to blocked handling instead of trying one small local re-approach first.






- Reused the existing `GatherController` rather than adding a new movement subsystem: when a local frontier target is nearby, stalled, and the last reposition cooldown has elapsed, the controller now computes a tiny walkable side-step stand point around that target and retries from there before escalating to blocked-candidate cooldown logic.






- This strengthens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> verified local frontier candidate selected -> nearby approach stalls -> controller performs one real local side-step reposition -> harvest loop resumes if the angle opens up -> only then does blocked-candidate cooldown/requeue handling take over if the candidate still fails.






- Added focused regression coverage in `GatherControllerProgressTest` for tiny local reposition gating while preserving exploration and planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now tries a local side-step before marking a nearby candidate blocked, but it still does not keep a tiny notion of candidate visibility or face quality. The next pass should distinguish between local candidates that are merely body-space awkward and those that are genuinely occluded or buried.













## 2026-03-12 Gather Fresh-Frontier Continuity Bias Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after blocked local candidates could re-enter the frontier, reopened candidates still needed a small continuity bias so the controller would keep harvesting the freshest nearby cluster first instead of treating every reopened point as equally current.






- Reused the existing `GatherController` rather than adding a new gather ranking layer: reopened local candidates are now staged separately and merged back behind freshly discovered frontier candidates, preserving the newest verified local continuation while still letting reopened candidates naturally rejoin the same clustered gather loop after meaningful reposition.






- This strengthens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> verified local harvest -> fresh nearby frontier discovered -> some older local candidate reopens after cooldown/reposition -> controller merges fresh candidates first and reopened candidates second -> clustered resource gathering stays visually steadier before broader anchor search resumes.






- Added focused regression coverage in `GatherControllerProgressTest` for fresh-frontier-first merge ordering while preserving exploration and planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now gives fresh local continuation a weak priority over reopened candidates, but nearby candidates with awkward body-space still escalate directly toward blocked-candidate handling. The next pass should add a tiny local side-step recovery before a local candidate is marked blocked.













## 2026-03-12 Gather Reopened Continuity Bias Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after blocked local candidates could re-enter the frontier, reopened candidates still competed with freshly discovered nearby frontier blocks at the same priority, so clustered `GATHER_RESOURCE` could feel jumpy instead of continuing naturally from the newest verified harvest.






- Reused the existing `GatherController` rather than adding a new gather ranking framework: reopened local candidates are now staged separately and merged back into the local frontier behind freshly discovered frontier candidates, so immediate continuation from the newest verified local cluster stays slightly preferred while reopened candidates still return naturally after meaningful reposition.






- This strengthens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> verified local harvest -> fresh frontier candidates discovered -> blocked candidate cools and later reopens -> controller merges fresh local continuation first and reopened candidates second -> clustered gathering stays smoother before broader anchor search resumes.






- Added focused regression coverage in `GatherControllerProgressTest` for fresh-frontier-first merge ordering while preserving exploration and planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now applies a weak continuity bias between fresh and reopened local candidates, but local continuation still has no explicit short side-step recovery when a nearby candidate is visible yet body-space awkward. The next pass should add a tiny local reposition helper before escalating to blocked-candidate cooldown.













## 2026-03-12 Gather Blocked Candidate Requeue Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after blocked local candidates started cooling down, clustered `GATHER_RESOURCE` still dropped those candidates permanently instead of letting them rejoin local continuation after the companion had actually repositioned.






- Reused the existing `GatherController` rather than adding a parallel recovery framework: blocked local candidates now remember the position from which they stalled, and once their cooldown expires they are requeued into the same local frontier only if the companion has made a meaningful local reposition and the candidate block still matches the requested resource.






- This strengthens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> verified clustered harvest -> one local candidate stalls -> controller cools it briefly -> companion repositions while continuing nearby work -> expired candidate is reintroduced into the same frontier and can be retried before wider anchor search takes over.






- Added focused regression coverage in `GatherControllerProgressTest` for reposition-gated blocked-candidate requeue while preserving exploration and planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now requeues blocked local candidates after meaningful reposition, but it still does not bias those reopened candidates against the newest local frontier alternatives. The next pass should weakly prefer frontier continuity while still letting reopened candidates re-enter naturally.













## 2026-03-12 Gather Local Blocked-Candidate Recovery Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after local frontier continuation was added, clustered `GATHER_RESOURCE` still fell back to wider anchor search too quickly when one nearby frontier candidate became awkward or briefly blocked during real movement.






- Reused the existing `GatherController` rather than adding a parallel gather recovery system: local frontier targets now carry a short blocked-candidate cooldown, stalled local candidates are remembered and skipped temporarily, and the controller keeps consuming other nearby frontier candidates before dropping back to broad anchor re-scan.






- This strengthens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> verified local harvest -> nearby matching frontier candidates retained -> one local candidate stalls during actual movement -> controller cools that candidate briefly and resumes with other nearby candidates -> only after local continuation is exhausted does wider anchor search resume.






- Added focused regression coverage in `GatherControllerProgressTest` for blocked local-candidate cooldown while preserving exploration and planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now cools blocked local candidates briefly, but it still drops those cooled candidates entirely out of the frontier instead of reconsidering them after a short local reposition. The next pass should let expired blocked local candidates re-enter local continuation after meaningful movement.













## 2026-03-12 Gather Local Frontier Continuation Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after anchor pursuit recovery, `GATHER_RESOURCE` still fell back to broad anchor re-scan immediately after each successful harvest, so clustered resources could look stop-start instead of being gathered through in one visible local continuation.






- Reused the existing `GatherController` rather than adding a parallel gather planner: when a gather block is actually broken and verified, the controller now records a short local frontier of nearby matching blocks around that verified origin, prefers that frontier before broader anchor scans, and keeps completion/failure grounded in the same harvest/pickup/inventory verification path.






- This strengthens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> real gather anchor pursuit -> verified block break -> nearby same-resource frontier retained -> controller consumes that local frontier first -> clustered resources are harvested more steadily before the broader search/retarget loop resumes.






- Added focused regression coverage in `GatherControllerProgressTest` for local frontier candidate ordering while preserving exploration and planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now keeps a local frontier after verified harvest, but that frontier does not yet remember short blocked local faces separately from anchor-level stall recovery. The next pass should let local clustered gather candidates cool down briefly instead of immediately dropping back to wide anchor re-scan.













## 2026-03-12 Gather Anchor Pursuit Recovery Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: after multi-anchor search was added, `GATHER_RESOURCE` could still scan too widely every tick and give up too bluntly when a chosen resource anchor or distant target temporarily stalled during real movement.






- Reused the existing `GatherController` rather than adding a new planner: the controller now retains a grounded search anchor, physically approaches that owner/POI-backed anchor before scanning it, tracks real movement progress while approaching the anchor or a chosen gather target, and retargets to the next grounded anchor when the current path stalls instead of immediately collapsing the whole gather request.






- This strengthens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> canonical gather request -> controller selects a real search anchor -> actual movement toward that anchor or target -> real harvest/pickup/inventory verification -> stalled search/approach triggers runtime retarget/resume across remaining anchors before truthful failure.






- Added focused regression coverage in `GatherControllerProgressTest` for search-anchor pursuit and idle-sensitive retarget thresholds while preserving exploration and planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now retains and retargets grounded anchors, but it still scans the entire anchor search radius immediately once it arrives. The next pass should keep a short local continuation around a recently verified gather block so clustered resources are harvested more steadily before broader re-scan.













## 2026-03-12 Gather Multi-Anchor Search Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible gathering path: `GATHER_RESOURCE` still searched too narrowly around the companion alone, so explicit gather requests could fail visibly when the player or a freshly explored POI was near the resource but the companion had drifted a few blocks away.






- Reused the existing `GatherController` rather than adding a parallel gather planner: runtime target search now considers multiple grounded anchors in order, starting from the owner and companion, then relevant remembered POIs for the requested resource family (`farm` for food, `workstation/container` for utility, `hazard_edge` for ore/terrain resources).






- This strengthens the grounded in-game gather loop: player/debug `GATHER_RESOURCE` -> canonical gather request stays the same -> controller searches real nearby blocks around owner/companion/relevant POIs -> runtime block break and pickup verification still decide success/failure -> truthful gather completion or failure remains unchanged.






- Added focused regression coverage in `GatherControllerProgressTest` for gather-to-POI-family mapping while preserving exploration and planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest`






- Remaining blocker:






  - Gathering now searches from better grounded anchors, but once a distant anchor wins it still does not keep a short explicit pursuit state toward that search anchor. The next pass should retain a chosen gather anchor briefly so the companion does not re-scan too widely every tick while approaching it.













## 2026-03-12 Combat Hostile-Specific Pressure Decay Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible combat path: after verified hits started clearing stale spacing pressure faster, the same recovery window still applied to every hostile, so creepers and ranged enemies normalized exactly like simpler fights.






- Reused the existing `CombatController` rather than adding a new tactics layer: verified-hit pressure suppression now uses hostile-type-aware recovery windows, so creepers stay cautious for longer while skeletons and witches return to normal standoff sooner once a real hit reconnects the fight.






- This strengthens the grounded in-game combat loop: player/debug `COMBAT_SUPPORT` -> swing/pathing pressure accumulates -> a real hit is verified from target health loss -> controller checks the hostile family before suppressing stale pressure -> the next real spacing decision recovers at a threat-appropriate rate instead of using one generic decay for every enemy.






- Added focused regression coverage in `CombatControllerTargetRegressionTest` for hostile-specific verified-hit decay while preserving planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.combat.CombatControllerTargetRegressionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






- Remaining blocker:






  - Combat now decays pressure differently by hostile type, but spacing still only reacts to the current target. The next pass should let nearby multi-hostile pressure slightly bias spacing when a creeper or ranged hostile is not the only threat in view.













## 2026-03-12 Combat Verified Hit Pressure Reset Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible combat path: after separating navigation pressure from swing pressure, `COMBAT_SUPPORT` still carried stale spacing caution for too long even after a real hit had already reconnected the fight.






- Reused the existing `CombatController` rather than adding a new tactics layer: verified target-health drops now immediately stamp a recent verified-hit window, clear stale swing/navigation pressure ticks, and the same threat-aware distance calculation suppresses those old pressures for a short reset window so spacing normalizes faster once combat is flowing again.






- This strengthens the grounded in-game combat loop: player/debug `COMBAT_SUPPORT` -> close obstruction or failed melee pressure accumulates -> a real hit is later verified from target health loss -> controller clears/suppresses stale pressure -> the next real spacing decision returns toward normal engagement distance instead of over-buffering from already-resolved failures.






- Added focused regression coverage in `CombatControllerTargetRegressionTest` for verified-hit pressure reset while preserving planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.combat.CombatControllerTargetRegressionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






- Remaining blocker:






  - Combat now drops stale spacing pressure faster after a verified hit, but it still uses the same decay shape for every hostile. The next pass should let pressure normalize at different rates for sticky melee enemies versus spacing-sensitive threats like creepers and ranged hostiles.













## 2026-03-12 Combat Pressure Separation Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible combat path: after recent failed close re-engage pressure was added, the controller still treated pathing misses and actual swing failures as the same pressure source, so spacing could react too strongly to simple cornering or too weakly to repeated close whiffs.






- Reused the existing `CombatController` rather than adding a new combat state machine: close-range navigation reposition now records navigation pressure, failed melee attempts record swing pressure, and the same threat-aware spacing calculation distinguishes the two so swing pressure pushes distance more than pathing pressure.






- This strengthens the grounded in-game combat loop: player/debug `COMBAT_SUPPORT` -> close obstruction or failed melee attempt -> runtime pressure source recorded separately -> controller computes the next desired spacing from hostile type + context + pressure kind -> navigation resumes from a more appropriate range before the same verified attack loop continues.






- Added focused regression coverage in `CombatControllerTargetRegressionTest` for separating swing-failure pressure from navigation pressure while preserving planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.combat.CombatControllerTargetRegressionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






- Remaining blocker:






  - Combat now distinguishes navigation pressure from swing pressure, but it still does not explicitly decay or clear one pressure source faster after a verified hit reconnects the fight. The next pass should let verified hits collapse stale pressure more aggressively.













## 2026-03-12 Combat Recent Reengage Pressure Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible combat path: after dynamic spacing by hostile type, shield state, and owner fragility, the companion still reused the same distance immediately after a failed close re-engage, so it could lunge back into the same bad range without adapting.






- Reused the existing `CombatController` rather than adding a new state machine: failed close melee attempts now create a short recent re-engage pressure window, and that live pressure is fed back into the same threat-aware desired engagement distance calculation for creepers and ranged hostiles.






- This strengthens the grounded in-game combat loop: player/debug `COMBAT_SUPPORT` -> close re-engage attempt -> real server-side attack fails to connect -> short recent-failure pressure is remembered -> controller picks a slightly safer spacing distance on the next verified reposition decision -> pursuit/attack loop resumes from a less reckless range.






- Added focused regression coverage in `CombatControllerTargetRegressionTest` for recent failed re-engage pressure affecting desired engagement distance while preserving planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.combat.CombatControllerTargetRegressionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






- Remaining blocker:






  - Combat now adapts spacing after recent failed close re-engage, but it still does not distinguish between repeated pathing misses and genuine swing failures against highly mobile targets. The next pass should separate navigation pressure from attack pressure inside the same combat loop.













## 2026-03-12 Combat Dynamic Spacing Context Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible combat path: after adding hostile-type-aware spacing, `COMBAT_SUPPORT` still used the same standoff distance regardless of whether the companion had a shield ready or the owner was already fragile and needed a more conservative buffer.






- Reused the existing `CombatController` instead of adding a new tactics framework: desired engagement distance for creepers and ranged hostiles now adjusts at runtime using the current offhand shield state and owner health pressure before feeding the same verified spacing reposition path.






- This strengthens the grounded in-game combat loop: player/debug `COMBAT_SUPPORT` -> target pursuit -> runtime check of hostile type + companion shield + owner fragility -> controller computes a more aggressive or more conservative real spacing point -> navigation repositions accordingly -> existing verified pursuit/attack loop resumes.






- Added focused regression coverage in `CombatControllerTargetRegressionTest` for context-sensitive desired engagement distance while preserving planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.combat.CombatControllerTargetRegressionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






- Remaining blocker:






  - Combat spacing now reacts to hostile type, shield state, and owner fragility, but it still does not distinguish whether the companion is already committed mid-swing or has just come out of a failed close re-engage. The next pass should make spacing adapt to immediate attack-state pressure instead of only static context.













## 2026-03-12 Combat Threat-Aware Spacing Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible combat path: after short obstruction and ledge recovery, `COMBAT_SUPPORT` still reused the same close re-entry shape for creepers and ranged hostiles, so the companion could press too close instead of holding a safer standoff distance.






- Reused the existing `CombatController` rather than adding a parallel tactics layer: creepers, skeletons, and witches now get a threat-aware desired engagement distance, and when the companion is visibly too close it chooses a real walkable spacing point and re-enters the existing pursuit/attack loop from that safer range.






- This strengthens the grounded in-game combat loop: player/debug `COMBAT_SUPPORT` -> target pursuit -> target-type-aware spacing check -> controller computes a real nearby stand point at safer range for creepers/ranged hostiles -> navigation repositions before resuming the normal verified combat path -> kill/abort still come from runtime state.






- Added focused regression coverage in `CombatControllerTargetRegressionTest` for threat-aware spacing gating and desired engagement distance while preserving planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.combat.CombatControllerTargetRegressionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






- Remaining blocker:






  - Combat now distinguishes generic melee enemies from creepers and ranged hostiles, but it still does not vary spacing by shield state or owner fragility during active approach. The next pass should make threat-aware spacing react to current loadout and owner danger instead of using only hostile type.













## 2026-03-12 Combat Vertical Reposition Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible combat path: after close obstruction side-stepping, `COMBAT_SUPPORT` could still stall against nearby targets standing one block above or below the companion on short ledges or cave lips.






- Reused the existing `CombatController` rather than adding a new chase subsystem: when a commanded target stays nearby but line-of-sight is blocked and the vertical gap is small enough to be recoverable, the controller now chooses a walkable nearby stand point around the target's ledge level and re-enters the existing attack loop from there.






- This strengthens the grounded in-game combat loop: player/debug `COMBAT_SUPPORT` -> target pursuit -> short vertical separation on a nearby ledge -> controller computes a real walkable vertical reposition point -> navigation climbs or drops into a better attack plane -> existing close-range melee attempt resumes -> kill/abort still come from runtime verification.






- Added focused regression coverage in `CombatControllerTargetRegressionTest` for vertical reposition gating while preserving planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.combat.CombatControllerTargetRegressionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






- Remaining blocker:






  - Combat now handles brief scan loss, close re-engage, corner obstruction, and small ledge gaps, but it still treats all hostile types with roughly the same vertical recovery shape. Creepers and ranged enemies likely need tighter threat-aware spacing rather than generic repositioning.













## 2026-03-12 Combat Close Obstruction Reposition Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible combat path: after close-range re-engage cadence improved, `COMBAT_SUPPORT` could still shuffle in place near corners and cave lips when the target was close but briefly out of sight.






- Reused the existing `CombatController` rather than adding a new combat navigator: when a combat target is still nearby but line-of-sight is briefly blocked and short unreachable pressure accumulates, the controller now chooses a small walkable side-step/reposition point around the target and resumes the existing attack loop from there.






- This strengthens the grounded in-game combat loop: player/debug `COMBAT_SUPPORT` -> target pursuit -> short close-range obstruction -> controller picks a real nearby stand point with body/head clearance and solid footing -> navigation repositions around the corner -> existing close-range melee attempt resumes -> kill/abort still come from runtime verification.






- Added focused regression coverage in `CombatControllerTargetRegressionTest` for close obstruction reposition gating while preserving planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.combat.CombatControllerTargetRegressionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






- Remaining blocker:






  - Combat now handles brief close obstructions better, but it still does not distinguish between a target that rounded a corner and one that climbed to a height-advantaged ledge. Very short vertical chase recovery is the next visible gap.













## 2026-03-12 Combat Close-Range Reengage Milestone













- Kept the cycle on the highest-priority incomplete gameplay-visible combat path instead of drifting into reporting or metadata: after explicit pursuit recovery, `COMBAT_SUPPORT` could still look hesitant once the companion had re-closed distance because melee pressure still depended almost entirely on the vanilla goal cadence.






- Reused the existing `CombatController` rather than adding a parallel combat framework: once a commanded target is visible and inside a short close-range re-engage window, the controller now applies a small manual melee cadence on top of the existing pathing/goal flow, with a strict cooldown and real server-side attack attempt.






- This strengthens the grounded in-game combat loop: player/debug `COMBAT_SUPPORT` -> target pursuit -> close visible re-engage window -> controller performs a real server-side melee attempt instead of waiting passively for goal cadence alone -> hit verification still comes from runtime health change and combat aborts remain truthful.






- Added focused regression coverage in `CombatControllerTargetRegressionTest` for close-range re-engage gating while preserving planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.combat.CombatControllerTargetRegressionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






- Remaining blocker:






  - Combat now re-engages more assertively at close range, but short path obstructions in caves or around corners can still make it shuffle before landing hits. The next pass should improve very short obstruction recovery instead of more combat metadata.













## 2026-03-12 Combat Explicit Pursuit Recovery Milestone













- Returned to the highest-priority incomplete gameplay-visible capability after mining: explicit `COMBAT_SUPPORT` still dropped into `combat:search` and often aborted after a brief scan loss even when the commanded hostile was still alive and reachable just outside the immediate scan bubble.






- Reused the existing `CombatController` instead of adding a parallel pursuit planner: when an explicit combat task temporarily loses its active scan target, the controller now keeps pursuing the still-alive requested hostile via the current target or last verified target UUID, as long as it remains a safe nearby combat threat.






- This strengthens the grounded in-game combat loop: player/debug `COMBAT_SUPPORT` -> target selected through the existing action path -> temporary scan loss no longer immediately collapses into generic search -> controller continues real entity pursuit and only aborts truthfully after sustained lost pursuit, unreachable pressure, or the target moving too far from the player.






- Added focused regression coverage in `CombatControllerTargetRegressionTest` for explicit combat pursuit continuation and the longer lost-pursuit abort window while preserving planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.combat.CombatControllerTargetRegressionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






- Remaining blocker:






  - Explicit combat now survives brief scan loss, but it still relies on the vanilla melee goal once it closes distance. If combat still looks hesitant in-game, the next pass should tighten close-range re-engage cadence and path obstruction recovery rather than add more metadata.













## 2026-03-12 Mining Reopened Face Bias Milestone













- Kept the cycle on the highest-priority gameplay-visible mining path instead of drifting into reporting or metadata: after early blocked-target release on reposition, `DIG_TERRAIN` still treated a newly reopened original vein face almost the same as any fresh nearby candidate, so return-to-vein behavior could still look arbitrary.






- Reused the existing `DigController` target-selection loop without adding a new mining planner: when a blocked face is released early due to meaningful reposition, the controller now keeps a short reopened-target memory and applies a small score bonus so that reopened local vein faces edge out equally viable fresh nearby candidates.






- This strengthens the grounded in-game mining loop after local detours: player/debug `DIG_TERRAIN` -> blocked face cooldown -> meaningful reposition reopens that face -> reopened local face gets a small target-selection bias -> mining more naturally returns to the original vein continuation before wandering to unrelated equivalent nearby faces.






- Added focused regression coverage in `DigControllerToolSelectionTest` for reopened-face bias while preserving planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Mining now slightly prefers reopened original vein faces, but the reopened memory is still short-lived and score-only. If multiple reopened faces compete, the controller still has no explicit notion of which one continues the original vein most cleanly.






## 2026-03-12 Mining Blocked Target Reposition Release Milestone













- Kept the cycle on the highest-priority gameplay-visible mining path instead of drifting into reporting or metadata: after adding blocked-face cooldowns, `DIG_TERRAIN` still released those nearby blocked targets only on time, so the companion could keep avoiding a face even after it had meaningfully repositioned and the same vein side had become viable again.






- Reused the existing `DigController` blocked-target handling without adding a new path memory system: blocked dig targets now remember the position from which the approach stalled, and the cooldown is released early once the companion has moved enough and materially improved its approach angle toward that blocked target.






- This strengthens the grounded in-game mining loop after short local detours: player/debug `DIG_TERRAIN` -> nearby dig face stalls -> target gets short blocked cooldown with recorded blocked-from position -> companion repositions through local continuation/fallback motion -> blocked target is re-evaluated early when the new approach is meaningfully better -> verified mining can naturally return to the original vein face instead of waiting only for time expiry.






- Added focused regression coverage in `DigControllerToolSelectionTest` for blocked-target release after meaningful reposition while preserving planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Mining now re-releases blocked nearby faces after meaningful reposition, but target scoring still does not explicitly prefer newly reopened faces over equally close fresh candidates. The next pass can bias reopened local vein faces slightly higher so return-to-vein behavior looks more intentional.






## 2026-03-12 Mining Blocked Face Cooldown Milestone













- Kept the cycle on the highest-priority gameplay-visible mining path instead of drifting into reporting or metadata: after resume approach filtering, `DIG_TERRAIN` could still keep retrying the same nearby dig face when navigation made no real approach progress, causing sticky local retarget loops.






- Reused the existing `DigController` mining loop without adding a new navigation subsystem: the controller now tracks stalled approach progress toward the current dig target, marks repeatedly blocked nearby dig faces with a short cooldown, and excludes those temporarily blocked targets from subsequent local mining target selection.






- This strengthens the grounded in-game mining loop for tight cave faces and awkward local geometry: player/debug `DIG_TERRAIN` -> local target chosen -> real approach progress monitored -> repeatedly blocked face gets short cooldown -> next dig target selection skips that blocked face and prefers another retained/local/fallback continuation -> verified mining continues or fails truthfully when targets really run out.






- Added focused regression coverage in `DigControllerToolSelectionTest` for blocked-approach tick accumulation and cooldown triggering while preserving planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Mining now avoids repeatedly blocked nearby faces, but blocked-target cooldowns are still purely time-based. The controller does not yet shorten or clear those cooldowns when the companion meaningfully repositions and a previously blocked face becomes newly viable.






## 2026-03-12 Mining Resume Approach Filter Milestone













- Kept the cycle on the highest-priority gameplay-visible mining path instead of drifting into reporting or metadata: after danger-aware resume scoring, `DIG_TERRAIN` could still prefer a nearby saved resume point even when that block no longer had a simple approach face the companion could actually stand next to after the interruption.






- Reused the existing `DigController` resume path without adding a new navigation framework: saved resume targets now pass an approach-face filter that checks for a real adjacent open body space, head space, and stable non-fluid footing before they can be reused after danger clears.






- This strengthens the grounded in-game mining loop after interruptions: player/debug `DIG_TERRAIN` -> verified break and drop recovery -> danger pause -> saved resume target must remain a valid local mining continuation and have a walkable adjacent approach face -> danger clears -> mining resumes from an actually approachable nearby point or falls back truthfully to other retained/fallback targets.






- Added focused regression coverage in `DigControllerToolSelectionTest` for the walkable approach-space helper while preserving planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Mining resume now filters out locally blocked approach faces, but the broader mining target search still does not explicitly remember or downrank repeatedly blocked nearby dig faces across multiple retries. A tiny blocked-face cooldown for dig targets is still missing.






## 2026-03-12 Mining Danger-Aware Resume Milestone













- Kept the cycle on the highest-priority gameplay-visible mining path instead of drifting into reporting or metadata: after preserving a preferred resume target, `DIG_TERRAIN` still chose that point using only local vein geometry, so short danger interruptions could send the companion straight back toward the hostile side of the dig area.






- Reused the existing `DigController` mining loop without adding a parallel danger system: when mining pauses for danger, the controller now samples a nearby hostile centroid from the real world, scores resume candidates against both the retained local vein continuation and the hostile approach direction, and prefers a safer nearby resume point when the previous target would pull the companion back toward danger.






- This strengthens the grounded in-game mining loop under short hostile interruptions: player/debug `DIG_TERRAIN` -> verified break and drop recovery -> danger pause -> real nearby hostile direction biases the saved resume candidate -> danger clears -> mining resumes from the safer nearby continuation point before generic frontier/fallback search -> continued verified mining or truthful failure.






- Added focused regression coverage in `DigControllerToolSelectionTest` for danger-aware resume scoring and danger-axis detection while preserving planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Mining resume is now danger-direction aware, but it still does not factor whether the preferred nearby candidate has become awkward to approach after the interruption. Short blocked-approach filtering around the resume point is still missing.






## 2026-03-12 Mining Preferred Resume Target Milestone













- Kept the cycle on the highest-priority gameplay-visible mining path instead of drifting into reporting or metadata: after frontier reprioritization, `DIG_TERRAIN` still resumed from generic retained local candidates after danger pauses rather than explicitly preserving the best pre-interruption mining point.






- Reused the existing `DigController` mining loop without adding a new interruption system: when mining pauses for danger, the controller now remembers a preferred resume target from either the active dig target or the best currently retained local frontier candidate, and reuses that verified-local target before broader local/fallback search once the interruption clears.






- This strengthens the grounded in-game mining loop under short combat or danger interruptions: player/debug `DIG_TERRAIN` -> verified break and drop recovery -> danger pause preserves preferred resume target -> danger clears -> same nearby mining point is retried before generic frontier/fallback search -> continued verified mining -> bounded completion or truthful failure when targets run out.






- Added focused regression coverage in `DigControllerToolSelectionTest` for the preferred resume-target reuse guard while preserving planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Mining now preserves a preferred resume point across danger pauses, but the preferred point is still selected from local geometry only. It does not yet account for whether the pause happened because of a specific hostile approach direction or blocked path around that point.






## 2026-03-12 Mining Frontier Reprioritization Milestone













- Kept the cycle on the highest-priority gameplay-visible mining path instead of drifting into reporting or metadata: after retaining a short local frontier, `DIG_TERRAIN` still consumed frontier candidates in insertion order, which made short danger detours or position shifts send the companion back toward stale farther vein points.






- Reused the existing `DigController` mining loop without adding a new planner: retained local vein candidates are now rescored against the companion's current position when the next dig target is chosen, while still keeping a small continuation bias toward the last verified mined block.






- This strengthens the grounded in-game mining loop after short interruptions or movement drift: player/debug `DIG_TERRAIN` -> verified break and drop recovery -> short local frontier retained -> next target chosen from that frontier using current-position reprioritization -> continued verified mining -> bounded completion or truthful failure when retained and fallback targets run out.






- Added focused regression coverage in `DigControllerToolSelectionTest` for current-position frontier reprioritization and continuation bias while preserving planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Mining now reprioritizes retained local candidates by current position, but interruption handling still only preserves the frontier generically. It does not yet explicitly preserve a preferred resume candidate across a danger pause so resumed mining can restart from the best pre-interruption point immediately.






## 2026-03-12 Mining Frontier Retention Milestone













- Kept the cycle on the highest-priority gameplay-visible mining path instead of drifting into metadata or reporting: after adjacent chaining and short local fan-out, `DIG_TERRAIN` still rediscovered local vein candidates from scratch after each verified break, which made short continuation paths less stable in-game.






- Reused the existing `DigController` loop without adding a new mining subsystem: the controller now records a short frontier of exposed same-material candidates around each runtime-verified dig block and consumes that frontier before falling back to adjacent chaining, local cluster fan-out, or broad anchor scans.






- This strengthens the grounded mining loop for visible vein continuation: player/debug `DIG_TERRAIN` -> verified break and drop recovery -> enqueue short local continuation frontier around the verified block -> next target comes from the retained frontier if still valid -> continued verified mining -> bounded completion or truthful failure when frontier and fallback targets are exhausted.






- Added focused regression coverage in `DigControllerToolSelectionTest` for frontier-candidate retention gating and frontier size capping while preserving planner regression coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Mining now keeps a short continuation frontier, but it still treats every retained candidate equally. It does not yet reprioritize the frontier based on the companion's current position or temporary danger-driven detours.






## 2026-03-12 Mining Cluster Fan-Out Milestone













- Kept the cycle on the highest-priority gameplay-visible mining path instead of drifting into reporting or metadata: after adjacent vein chaining, `DIG_TERRAIN` still fell back to broad anchor scans as soon as the first neighboring continuation was exhausted, making short exposed ore clusters feel stop-start in-game.






- Reused the existing `DigController` target-selection loop without adding a new mining planner: after checking immediate adjacent continuation from the last verified mined block, the controller now scans a short exposed local cluster around that same verified origin before falling back to the wider owner/companion search.






- This improves the grounded mining loop for visible short veins and exposed stone faces: player/debug `DIG_TERRAIN` -> verified block break and drop recovery -> adjacent continuation if present -> short local cluster fan-out around the same verified dig origin -> next verified break -> bounded completion or truthful failure when no reachable local or fallback target remains.






- Added focused regression coverage in `DigControllerToolSelectionTest` for short exposed cluster preference gating and cluster scoring so the local continuation stays biased toward low vertical drift.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Mining now prefers adjacent continuations and short exposed local clusters, but it still treats local chaining as a target-by-target search. It does not yet explicitly retain a tiny frontier of remaining same-material exposed candidates after each verified break.






## 2026-03-12 Mining Vein Chaining Milestone













- Kept the cycle on the highest-priority gameplay-visible mining path instead of drifting into runtime-result metadata: after danger-aware recovery, `DIG_TERRAIN` still resumed mining one block at a time from broad anchor scans, which made ore veins and stone faces look hesitant in-game.






- Reused the existing `DigController` target-selection loop without adding a new mining planner: the controller now remembers the last runtime-verified mined block and, for non-flatten dig tasks, checks exposed adjacent matching blocks first before falling back to the broader owner/companion area search.






- This makes the grounded mining loop visibly more continuous in-game: player/debug `DIG_TERRAIN` -> verified break and drop recovery -> adjacent same-material vein continuation target -> next verified break -> bounded completion or truthful failure if no reachable continuation or fallback target remains.






- Added focused regression coverage in `DigControllerToolSelectionTest` for adjacent-vein preference gating and horizontal-vs-vertical continuation scoring while keeping planner regression coverage intact.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Mining now continues more naturally across adjacent blocks, but it still chains purely from the last verified block. It does not yet proactively fan out across short exposed clusters when the first adjacent continuation is exhausted.






## 2026-03-12 Mining Danger Pause Resume Milestone













- Continued the highest-priority gameplay-visible mining capability instead of drifting into reporting/internal metadata: after short-range recovery resume, `DIG_TERRAIN` still kept accumulating recovery failure pressure even when nearby danger or low health should have temporarily interrupted mining.






- Reused the existing dig executor rather than introducing a new interruption system: `DigController` now pauses active target pursuit / pending drop recovery when nearby hostiles appear or the companion becomes low health, preserving the queued mining recovery state so the same dig task can resume once the interruption passes.






- This strengthens the grounded mining loop under real survival pressure: player/debug `DIG_TERRAIN` -> verified mining progress -> danger/combat interruption pauses dig without clearing queued recovery -> danger clears -> existing target/recovery logic resumes -> bounded completion or truthful failure only when mining truly stalls.






- Added focused regression coverage in `DigControllerToolSelectionTest` for danger-triggered dig pause conditions while preserving the mining/planner regressions.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






## 2026-03-12 Mining Recovery Resume Milestone













- Continued the highest-priority gameplay-visible mining work instead of drifting into reporting or metadata: after queued drop recovery, `DIG_TERRAIN` still accumulated failure ticks immediately when the companion had briefly moved away from a pending drop origin.






- Reused the existing `DigController` recovery loop without introducing any new framework: when a queued mined-drop entry has no currently visible matching `ItemEntity`, the controller now checks whether the companion is still within a short resume window and, if so, actively navigates back toward the pending drop origin instead of immediately treating the recovery as stalled.






- This strengthens the grounded in-game mining loop for short detours: player/debug `DIG_TERRAIN` -> verified block break -> queued nearby drop recovery -> short-range resume navigation back to the drop origin -> real drop pickup verification -> bounded completion or truthful failure only after recovery really stalls.






- Added focused regression coverage in `DigControllerToolSelectionTest` for the short-range pending recovery resume window while preserving the mining/planner regressions.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






## 2026-03-12 Queued Mining Drop Recovery Milestone













- Continued the highest-priority visible mining capability instead of moving sideways into metadata or reporting work: after multi-drop recovery, `DIG_TERRAIN` still held only one pending drop origin at a time, so consecutive nearby block breaks could overwrite short-range recovery state.






- Reused the same `DigController` rather than introducing a parallel mining manager: pending mined-drop recovery is now tracked as a short bounded queue of nearby recovery entries, allowing consecutive block breaks to preserve multiple real drop origins/keys/remaining units for follow-up pickup.






- This improves the grounded in-game loop for short consecutive mining bursts: player/debug `DIG_TERRAIN` -> repeated verified block breaks -> queued nearby drop recovery entries -> repeated real item pickup verification across multiple origins -> bounded completion or truthful failure if recovery stalls.






- Added focused regression coverage in `DigControllerToolSelectionTest` for the short-range pending recovery queue cap while preserving the existing mining/planner regressions.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






## 2026-03-12 Multi-Drop Mining Recovery Milestone













- Continued the highest-priority visible mining work instead of drifting into metadata: after single-drop recovery landed, `DIG_TERRAIN` still treated every mined block as if it only needed one recovered item, which made multi-drop ores like redstone/lapis easy to under-verify in real play.






- Reused the same grounded mining executor rather than introducing another mining subsystem: `DigController` now tracks pending mined-drop units in addition to the pending drop key/origin, keeps the pending recovery state alive across multiple recovered item entities, and only clears the pending drop expectation once the expected recovered units are satisfied.






- This makes the in-game loop more complete for mined ores that can spill more than one drop stack: player/debug `DIG_TERRAIN` -> target selection -> real block break verification -> repeated nearby drop recovery until expected mined units are recovered -> bounded completion or truthful failure if the drop recovery stalls.






- Added focused regression coverage in `DigControllerToolSelectionTest` for multi-drop expected unit derivation while keeping the existing mining/planner regressions intact.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






## 2026-03-12 Mining Drop Recovery Verification Milestone













- Kept the work on the highest-priority gameplay-visible mining path and removed another non-grounded shortcut: bounded `DIG_TERRAIN` progress had still been using synthetic carried-item increments immediately after block removal instead of recovering real drops from the world.






- Reused existing runtime pieces instead of adding a second mining system: `DigController` now keeps a pending mined-drop expectation after verified block removal, searches actual nearby `ItemEntity` drops around the broken block, paths to them when needed, and only advances targeted mining progress when a matching real drop is recovered into the shared `InventoryController`.






- This closes more of the grounded mining loop end-to-end: player/debug `DIG_TERRAIN` task -> target block selection -> real block break verification -> real dropped item recovery verification -> bounded amount completion or truthful failure if the drop cannot be recovered.






- Added focused regression coverage in `DigControllerToolSelectionTest` for expected mined-drop key mapping and drop-key matching while preserving planner completion coverage.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






## 2026-03-12 Bounded Mining Completion Milestone













- Continued the highest-priority visible capability work on mining instead of drifting back into reporting metadata: after the previous target-selection pass, `DIG_TERRAIN` still lacked a real bounded completion condition for requests like mining a concrete amount.






- Reused existing systems instead of adding a parallel mining framework: `ActionRegistry` now forwards dig `item_count` into the shared request state, and `DigController` reuses `requestedResourceAmount` plus the existing `InventoryController` carried-count model to track verified mining progress for stone/dirt/sand/gravel/ore targets.






- Strengthened the grounded mining loop so a dig task now closes on verified progress instead of only eventual target exhaustion: the controller snapshots carried matching-item baseline when a new dig task starts, adds expected drop equivalents to the shared carried inventory only after verified block removal, completes immediately once the requested amount is reached, and fails truthfully when reachable targets run out before hitting the requested amount.






- Added focused regression coverage in `DigControllerToolSelectionTest` for bounded mining progress, inventory target mapping, and expected drop mapping, while keeping planner completion regression coverage in place.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






## 2026-03-12 Mining Target Selection Grounding Milestone













- Reprioritized back to gameplay-visible mining instead of more runtime-result metadata: `DIG_TERRAIN` was still effectively a weak terrain-clear executor that often ignored the requested material and only searched a small area around the owner.






- Strengthened the existing grounded mining loop without adding heuristic command parsing: `ActionRegistry` now preserves `terrain_target`/`block_target` dig slots into `requestedTerrainTask`, and `DigController` now distinguishes flattening from targeted digging, searches around both the companion and owner for non-flatten tasks, prefers exposed reachable blocks, and supports ore/stone/gravel/sand/dirt target matching instead of treating every dig request like generic flattening.






- Kept the same end-to-end path: player natural language or debug canonical task -> LLM structured interpretation -> canonical `DIG_TERRAIN` -> `ActionRegistry` request wiring -> `DigController` target selection, auto-tool equip, real block break, runtime removal verification -> truthful success/failure memory and reply path.






- Added focused unit coverage in `DigControllerToolSelectionTest` for ore-aware tool choice plus task-to-block matching so targeted mining requests stay grounded in executor behavior.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






## 2026-03-12 Animal Action Synthesis From Structured Intent Milestone













- Reprioritized the next gameplay-visible gap to speech-only degradation in animal interactions after combat/gather/build/inventory/utility/trade/farming synthesis: the provider could already identify `animals_husbandry` subactions but still return `CHAT`-only actions, leaving the companion verbally acknowledging feeding/breeding/shearing/milking requests without starting the animal executor.






- Extended the existing `OpenAiDialogueModelClient` structured-intent repair path so chat-only outputs that already commit to `animals_husbandry` plus a concrete supported subaction now synthesize the matching executable canonical action (`FEED_ANIMALS`, `BREED_ANIMALS`, `SHEAR_SHEEP`, `MILK_COW`).






- Kept the same grounded runtime loop: player natural language -> LLM structured interpretation -> synthesized animal canonical action when provider action fields are underspecified -> `ActionRegistry` queue -> the existing animal runtime path verifies actual state/inventory changes before truthful outcome/result reporting.






- Added focused regression coverage in `OpenAiDialogueModelClientRegressionTest` for the weak-provider animal shape: `animals_husbandry/milk_cow` plus chat-only plan/canonical actions still becomes a real `MILK_COW` task with the requested cow target.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:i-companion-modi_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.gather.AnimalTaskControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `GRADLE_USER_HOME=C:i-companion-modi_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - The major gameplay-visible executor families now recover from underspecified structured outputs, but some lower-priority families and reporting/control paths still rely on the provider returning explicit executable action fields instead of family/subaction-only commitments.













## 2026-03-12 Farming Action Synthesis From Structured Intent Milestone













- Reprioritized the next gameplay-visible gap to speech-only degradation in farming interactions after combat/gather/build/inventory/utility/trade synthesis: the provider could already identify `farming_crops` subactions but still return `CHAT`-only actions, leaving the companion verbally acknowledging planting/harvesting/tilling requests without starting the farming executor.






- Extended the existing `OpenAiDialogueModelClient` structured-intent repair path so chat-only outputs that already commit to `farming_crops` plus a concrete supported subaction now synthesize the matching executable canonical action (`PREPARE_FARMLAND`, `PLANT_CROPS`, `HARVEST_RIPE_CROPS`).






- Kept the same grounded runtime loop: player natural language -> LLM structured interpretation -> synthesized farming canonical action when provider action fields are underspecified -> `ActionRegistry` queue -> the existing farming runtime path verifies world-state changes before truthful outcome/result reporting.






- Added focused regression coverage in `OpenAiDialogueModelClientRegressionTest` for the weak-provider farming shape: `farming_crops/plant_crops` plus chat-only plan/canonical actions still becomes a real `PLANT_CROPS` task with the requested wheat target.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:i-companion-modi_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.AutonomyLoopRegressionTest`






  - `GRADLE_USER_HOME=C:i-companion-modi_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - The major gameplay-visible executor families now recover from underspecified structured outputs, but several lower-priority families still rely on the provider returning explicit executable action fields instead of family/subaction-only commitments.













## 2026-03-12 Trade Action Synthesis From Structured Intent Milestone













- Reprioritized the next gameplay-visible gap to speech-only degradation in villager trade interactions after combat/gather/build/inventory/utility synthesis: the provider could already identify `villagers_trade/open_trade` but still return `CHAT`-only actions, leaving the companion verbally acknowledging trade checks without starting the trade executor.






- Extended the existing `OpenAiDialogueModelClient` structured-intent repair path so chat-only outputs that already commit to `villagers_trade/open_trade` now synthesize `OPEN_VILLAGER_TRADE` and an executable trade plan.






- Kept the same grounded runtime loop: player natural language -> LLM structured interpretation -> synthesized trade canonical action when provider action fields are underspecified -> `ActionRegistry` queue -> `TradeTaskController` runtime verification -> truthful trade outcome/result reporting.






- Added focused regression coverage in `OpenAiDialogueModelClientRegressionTest` for the weak-provider trade shape: `villagers_trade/open_trade` plus chat-only plan/canonical actions still becomes a real `OPEN_VILLAGER_TRADE` task with the requested farmer target.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:i-companion-modi_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.gather.TradeTaskControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `GRADLE_USER_HOME=C:i-companion-modi_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - The major gameplay-visible executor families now recover from underspecified structured outputs, but several lower-priority families still rely on the provider returning explicit executable action fields instead of family/subaction-only commitments.













## 2026-03-12 Utility Action Synthesis From Structured Intent Milestone













- Reprioritized the next gameplay-visible gap to speech-only degradation in utility interactions after combat/gather/build/inventory synthesis: the provider could already identify `redstone_utility` subactions but still return `CHAT`-only actions, leaving the companion verbally acknowledging toggle/bell/jukebox requests without starting the executor.






- Extended the existing `OpenAiDialogueModelClient` structured-intent repair path so chat-only outputs that already commit to `redstone_utility` plus a concrete supported subaction now synthesize the matching executable canonical action (`TOGGLE_BLOCK`, `RING_BELL`, `PLAY_JUKEBOX`).






- Kept the same grounded runtime loop: player natural language -> LLM structured interpretation -> synthesized utility canonical action when provider action fields are underspecified -> `ActionRegistry` queue -> `UtilityTaskController` runtime verification -> truthful utility outcome/result reporting.






- Added focused regression coverage in `OpenAiDialogueModelClientRegressionTest` for the weak-provider utility shape: `redstone_utility/ring_bell` plus chat-only plan/canonical actions still becomes a real `RING_BELL` task with the requested bell target.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:i-companion-modi_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.gather.UtilityTaskControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `GRADLE_USER_HOME=C:i-companion-modi_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - The highest-visibility executor families now recover from underspecified structured outputs, but several lower-priority families still rely on the provider returning explicit executable action fields instead of family/subaction-only commitments.













## 2026-03-12 Inventory Action Synthesis From Structured Intent Milestone













- Reprioritized the next gameplay-visible gap to speech-only degradation in high-visibility inventory requests after combat/gather/build synthesis: the provider could already identify `inventory_storage` subactions but still return `CHAT`-only actions, leaving the companion verbally acknowledging retrieve/store/deliver/equip requests without starting the executor.






- Extended the existing `OpenAiDialogueModelClient` structured-intent repair path so chat-only outputs that already commit to `inventory_storage` plus a concrete supported subaction now synthesize the matching executable canonical action (`DELIVER_ITEMS_TO_PLAYER`, `TAKE_ITEMS_FROM_PLAYER`, `STORE_ITEMS_IN_CONTAINER`, `RETRIEVE_ITEMS_FROM_CONTAINER`, `EQUIP_ITEM`, `DROP_ITEMS`, `SORT_INVENTORY`).






- Kept the same grounded runtime loop: player natural language -> LLM structured interpretation -> synthesized inventory canonical action when provider action fields are underspecified -> `ActionRegistry` queue -> `InventoryTaskController` runtime verification -> truthful inventory outcome/result reporting.






- Added focused regression coverage in `OpenAiDialogueModelClientRegressionTest` for the weak-provider inventory shape: `inventory_storage/retrieve_items` plus chat-only plan/canonical actions still becomes a real `RETRIEVE_ITEMS_FROM_CONTAINER` task with the requested iron count.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:i-companion-modi_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `GRADLE_USER_HOME=C:i-companion-modi_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - The highest-visibility executor families now recover from underspecified structured outputs, but several lower-priority family paths still rely on the provider returning explicit executable action fields instead of family/subaction-only commitments.













## 2026-03-12 Build Action Synthesis From Structured Intent Milestone













- Reprioritized the next gameplay-visible gap to speech-only degradation in building after combat/gather synthesis: the provider could already identify `building_placing/build_structure` but still return `CHAT`-only actions, leaving the companion verbally acknowledging build commands without starting the build executor.






- Extended the existing `OpenAiDialogueModelClient` structured-intent repair path so chat-only outputs that already commit to the build family/subaction now synthesize `BUILD_STRUCTURE` canonical actions and an executable build plan instead of stopping at dialogue.






- Kept the same grounded runtime loop: player natural language -> LLM structured interpretation -> synthesized `BUILD_STRUCTURE` when provider action fields are underspecified -> `ActionRegistry` queue -> `BuildController` runtime verification -> truthful build outcome/result reporting.






- Added focused regression coverage in `OpenAiDialogueModelClientRegressionTest` for the weak-provider build shape: build family + build subaction + chat-only plan/canonical actions still becomes a real build task with the requested small shelter target.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:i-companion-modi_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.build.BuildControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `GRADLE_USER_HOME=C:i-companion-modi_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Combat, gather, and build now recover from underspecified structured outputs, but high-visibility inventory families can still degrade into chat-only replies if the provider omits executable action fields while keeping actionable family/subaction metadata.













## 2026-03-12 Gather Action Synthesis From Structured Intent Milestone













- Reprioritized the next gameplay-visible gap to speech-only degradation in resource collection after combat synthesis: the provider could already identify `gathering_resources/gather_resource` but still return `CHAT`-only actions, leaving the companion verbally acknowledging gather commands without starting the executor.






- Extended the existing `OpenAiDialogueModelClient` structured-intent repair path so chat-only outputs that already commit to the gather family/subaction now synthesize `GATHER_RESOURCE` canonical actions and an executable gather plan instead of stopping at dialogue.






- Kept the same grounded runtime loop: player natural language -> LLM structured interpretation -> synthesized `GATHER_RESOURCE` when provider action fields are underspecified -> `ActionRegistry` queue -> `GatherController` runtime verification -> truthful gather outcome/result reporting.






- Added focused regression coverage in `OpenAiDialogueModelClientRegressionTest` for the weak-provider gather shape: gather family + gather subaction + chat-only plan/canonical actions still becomes a real gather task with the requested coal target.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:i-companion-modi_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `GRADLE_USER_HOME=C:i-companion-modi_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Combat and gather now recover from underspecified structured outputs, but build and inventory families can still degrade into chat-only replies if the provider omits executable action fields while keeping actionable family/subaction metadata.













## 2026-03-12 Combat Action Synthesis From Structured Intent Milestone













- Reprioritized from generic outcome cleanup to the gameplay-visible regression where actionable combat commands could degrade into speech-only replies if the provider returned `protection_combat` metadata but omitted executable canonical actions.






- Hardened `OpenAiDialogueModelClient` so parsed structured outputs now synthesize `COMBAT_SUPPORT` canonical actions and a matching executable plan when the response already commits to the combat family/subaction but only provides `CHAT` actions. This preserves the LLM-first path while keeping fallback heuristics unchanged and isolated.






- Kept the existing grounded runtime path intact: player natural language -> LLM structured interpretation -> synthesized canonical `COMBAT_SUPPORT` when provider action fields are underspecified -> `ActionRegistry` queue -> `CombatController` runtime verification -> truthful combat outcome/result reporting.






- Added focused regression coverage in `OpenAiDialogueModelClientRegressionTest` for the exact weak-provider shape: combat family + attack subaction + chat-only plan/canonical actions still becomes a real combat task with a slime target.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:i-companion-modi_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.combat.CombatControllerTargetRegressionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `GRADLE_USER_HOME=C:i-companion-modi_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - This closes the underspecified structured-intent gap for combat, but other families can still suffer the same provider weakness if they arrive with actionable family/subaction metadata and chat-only actions. The next pass should expand the same synthesis rule to the next most gameplay-visible families without broadening heuristics.













## 2026-03-12 Independent Default Behavior Milestone













- Reprioritized the immediate gameplay-visible UX issue from follow-centric defaults to independent-by-default behavior so newly created companions no longer start from a follow-first idle state.






- Changed `CompanionBehaviorSettings` defaults from `FOLLOW_PLAYER` / `BALANCED` / preferred idle `FOLLOW_PLAYER` to `OBSERVE_WORLD` / `INDEPENDENT` / preferred idle `OBSERVE_WORLD`, preserving the existing LLM-first planner and executor architecture instead of adding a parallel startup mode.






- This makes the baseline in-game state autonomous: unless the player explicitly asks for following, the companion now starts from an observe-and-act posture and the planner loop can drive independent grounded activity from that idle state.






- Added focused regression coverage in `CompanionBehaviorSettingsTest` so the default directive, autonomy level, and preferred idle directive stay aligned with the new independent default.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:i-companion-modi_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `GRADLE_USER_HOME=C:i-companion-modi_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - The default stance is now independent, but if a specific command still degrades into speech-only output, that remains an upstream intent/queue grounding issue rather than a default-follow setting issue.













## 2026-03-12 Player Command Hold And Idle Directive Milestone













- Reprioritized from richer outcome metadata propagation to the gameplay-visible regression where explicit in-game player commands were getting overwritten and the companion kept snapping back to follow instead of executing or idling truthfully.






- Added a minimal player-command hold window inside `CompanionBehaviorSettings`, plus a persistent preferred idle directive, so the existing LLM-first dialogue -> canonical task -> action registry pipeline can preserve explicit player intent without adding heuristic parsing.






- Wired `DialogueStateUpdater` and dialogue-sourced `ActionRegistry` queue replacement to mark recent player-command ownership, then blocked `PlannerLoop` autonomous replanning while that hold is active or while the task queue is still non-empty. This keeps player-issued combat/inventory/utility tasks from being immediately replaced by fallback follow/regroup decisions.






- Reused the same settings object across existing executors so post-task cleanup now returns to the preferred idle directive instead of hardcoded `FOLLOW_PLAYER` / `OBSERVE_WORLD` in inventory, utility, trade, crafting, farming, animals, gather, and combat completion paths.






- This specifically addresses the in-game pattern where "stop following" was lost after another command, utility actions forced an immediate follow reset, and recent explicit commands could be overtaken before execution completed.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:i-companion-modi_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest --tests dev.aicompanion.mod.gather.UtilityTaskControllerProgressTest --tests dev.aicompanion.mod.combat.CombatControllerTargetRegressionTest`






  - `GRADLE_USER_HOME=C:i-companion-modi_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - This hardens command ownership and post-task idle recovery, but it does not by itself fix any upstream LLM interpretation miss where the model emits speech-only output instead of a canonical action. If a command still only produces dialogue, the next debugging pass needs to inspect the structured intent and queue creation for that exact utterance.













?# 2026-03-12 Inventory Equip Outcome Kind Milestone













- Reprioritized the next gameplay-visible gap to remaining inventory interaction grounding and strengthened the existing `InventoryTaskController` / shared runtime-result path instead of adding a parallel equipment framework.






- Hardened `EQUIP_ITEM` so verified equip terminal results now record richer executor-specific outcome kinds at runtime: successful slot application maps to `equipment_applied`, while truthful failures now distinguish `equipment_not_found` and `equipment_unverified` after checking the equipped slot state.






- The existing in-game natural-language/debug-triggerable equip path still runs through the same controller, but status/task-queue reporting can now surface more precise grounded equipment outcomes because the shared runtime result keeps those equip-specific outcome kinds plus recorded ticks.






- Added focused regression coverage in `InventoryTaskControllerProgressTest` for equip verification/outcome-kind mapping and extended `CompanionBehaviorSettingsTest` for explicit equip outcome-kind/tick recording through the shared runtime-result helper.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






- Remaining blocker:






  - More visible inventory actions and downstream planner/reflection/reporting consumers still rely on generic defaults or controller-local detail strings. The next step is spreading the same richer outcome treatment to the remaining visible actions and shared consumers.






## 2026-03-12 Inventory Take Outcome Kind Milestone













- Reprioritized the next gameplay-visible gap to remaining inventory interaction grounding and strengthened the existing `InventoryTaskController` / shared runtime-result path instead of adding a parallel owner-transfer framework.






- Hardened `TAKE_ITEMS_FROM_PLAYER` so verified owner-transfer terminal results now record richer executor-specific outcome kinds at runtime: successful owner handoff into the companion maps to `owner_transfer_received`, while truthful failures now distinguish `owner_transfer_no_matching_items` and apply the existing cooldown path.






- The existing in-game natural-language/debug-triggerable owner-transfer path still runs through the same controller, but status/task-queue reporting can now surface more precise grounded take-from-player outcomes because the shared runtime result keeps those owner-transfer outcome kinds plus recorded ticks.






- Added focused regression coverage in `InventoryTaskControllerProgressTest` for owner-transfer outcome-kind mapping and extended `CompanionBehaviorSettingsTest` for explicit owner-transfer outcome-kind/tick recording through the shared runtime-result helper.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






- Remaining blocker:






  - Major visible executor families now emit richer executor-specific outcome kinds more consistently, but some remaining visible inventory actions and downstream planner/reflection/reporting paths still rely on generic defaults and controller-local detail strings. The next step is spreading the same richer outcome treatment to the remaining visible actions and shared consumers.






## 2026-03-12 Trade Outcome Kind Milestone













- Reprioritized the next gameplay-visible gap to richer executor-specific verified outcome kinds and strengthened the existing `TradeTaskController` / shared runtime-result path instead of adding a parallel trade reporting layer.






- Hardened `OPEN_VILLAGER_TRADE` so verified trade terminal results now record richer executor-specific outcome kinds at runtime: successful merchant inspection maps to `offers_visible`, while truthful failures now distinguish `merchant_not_found` and `offers_not_visible` before falling back to `trade_failed`.






- The existing in-game natural-language/debug-triggerable trade path still runs through the same controller, but status/task-queue reporting can now surface more precise grounded trade outcomes because the shared runtime result keeps those trade-specific outcome kinds plus recorded ticks.






- Added focused regression coverage in `TradeTaskControllerProgressTest` for trade outcome-kind mapping and extended `CompanionBehaviorSettingsTest` for explicit trade outcome-kind/tick recording through the shared runtime-result helper.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.gather.TradeTaskControllerProgressTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






- Remaining blocker:






  - The major visible executor families now emit richer executor-specific outcome kinds, but some visible paths still rely on generic `completed` / `failed` defaults and controller-local string detail. The next step is consolidating richer shared outcome metadata across the remaining executor families and downstream consumers.






## 2026-03-12 Utility Outcome Kind Milestone













- Reprioritized the next gameplay-visible gap to richer executor-specific verified outcome kinds and strengthened the existing `UtilityTaskController` / shared runtime-result path instead of adding a parallel utility reporting layer.






- Hardened `TOGGLE_BLOCK`, `RING_BELL`, and `PLAY_JUKEBOX` so verified utility terminal results now record richer executor-specific outcome kinds at runtime: toggles map to `toggle_verified` or failures like `toggle_target_not_found` / `toggle_not_supported` / `toggle_unverified`, bells distinguish `bell_rung` and `bell_state_invalid`, and jukebox playback now distinguishes `jukebox_started`, `jukebox_not_found`, `jukebox_disc_missing`, and `jukebox_playback_rejected`.






- The existing in-game natural-language/debug-triggerable utility path still runs through the same controller, but status/task-queue reporting can now surface more precise grounded utility outcomes because the shared runtime result keeps those utility-specific outcome kinds plus recorded ticks.






- Added focused regression coverage in `UtilityTaskControllerProgressTest` for utility outcome-kind mapping and extended `CompanionBehaviorSettingsTest` for explicit utility outcome-kind/tick recording through the shared runtime-result helper.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.gather.UtilityTaskControllerProgressTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






- Remaining blocker:






  - Utility now emits richer executor-specific outcome kinds, but villager trade and several other visible executor families still rely mostly on generic `completed` / `failed` defaults. The same richer direct outcome-kind recording needs to spread further.






## 2026-03-12 Inventory Retrieve Outcome Kind Milestone













- Reprioritized the next gameplay-visible gap to richer executor-specific verified outcome kinds and strengthened the existing `InventoryTaskController` / shared runtime-result path instead of adding a parallel retrieval reporting layer.






- Hardened `RETRIEVE_ITEMS_FROM_CONTAINER` so verified retrieve terminal results now record richer executor-specific outcome kinds at runtime: successful retrieval maps to `container_retrieval_completed`, and truthful failures now distinguish `container_not_found`, `container_state_invalid`, and `container_no_matching_items` before falling back to `container_retrieval_failed`.






- The existing in-game natural-language/debug-triggerable retrieval path still runs through the same controller, but status/task-queue reporting can now surface more precise grounded retrieval outcomes because the shared runtime result keeps those retrieve-specific outcome kinds plus recorded ticks.






- Added focused regression coverage in `InventoryTaskControllerProgressTest` for retrieve outcome-kind mapping and extended `CompanionBehaviorSettingsTest` for explicit retrieve outcome-kind/tick recording through the shared runtime-result helper.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






- Remaining blocker:






  - Inventory retrieve now emits richer executor-specific outcome kinds, but utility, trade, and several other visible executor families still rely mostly on generic `completed` / `failed` defaults. The same richer direct outcome-kind recording needs to spread further.






## 2026-03-12 Inventory Outcome Kind Milestone













- Reprioritized the next gameplay-visible gap to richer executor-specific verified outcome kinds and strengthened the existing `InventoryTaskController` / shared runtime-result path instead of adding a parallel inventory reporting layer.






- Hardened `DELIVER_ITEMS_TO_PLAYER` and `STORE_ITEMS_IN_CONTAINER` so verified inventory terminal results now record richer executor-specific outcome kinds at runtime: owner handoff maps to `owner_delivery_completed` or `owner_delivery_no_matching_items`, and container storage now distinguishes `container_storage_completed`, `container_not_found`, `container_state_invalid`, and `container_rejected_items` before falling back to `container_storage_failed`.






- The existing in-game natural-language/debug-triggerable inventory/storage path still runs through the same controller, but status/task-queue reporting can now surface more precise grounded inventory outcomes because the shared runtime result keeps those inventory-specific outcome kinds plus recorded ticks.






- Added focused regression coverage in `InventoryTaskControllerProgressTest` for deliver/store outcome-kind mapping and extended `CompanionBehaviorSettingsTest` for explicit inventory outcome-kind/tick recording through the shared runtime-result helper.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.gather.InventoryTaskControllerProgressTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






- Remaining blocker:






  - Deliver/store now emit richer executor-specific outcome kinds, but retrieve, utility, trade, and several other visible executor families still rely mostly on generic `completed` / `failed` defaults. The same richer direct outcome-kind recording needs to spread further.






## 2026-03-12 Gather Outcome Kind Milestone













- Reprioritized the next gameplay-visible gap to richer executor-specific verified outcome kinds and strengthened the existing `GatherController` / shared runtime-result path instead of adding a parallel gather reporting layer.






- Hardened `GATHER_RESOURCE` so verified gather terminal results now record richer executor-specific outcome kinds at runtime: completed gathers map to `resource_collected`, and truthful failures now distinguish `inventory_full_preserving_budget` and `target_not_found` before falling back to `gather_failed`.






- The existing in-game natural-language/debug-triggerable gather path still runs through the same controller, but status/task-queue reporting can now surface more precise grounded gather outcomes because the shared runtime result keeps those gather-specific outcome kinds plus recorded ticks.






- Added focused regression coverage in `GatherControllerProgressTest` for gather outcome-kind mapping and extended `CompanionBehaviorSettingsTest` for explicit gather outcome-kind/tick recording through the shared runtime-result helper.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






- Remaining blocker:






  - Gather now emits richer executor-specific outcome kinds, but inventory/storage, utility, trade, and other visible executor families still rely mostly on generic `completed` / `failed` defaults. The same richer direct outcome-kind recording needs to spread further.






## 2026-03-12 Build Outcome Kind Milestone













- Reprioritized the next gameplay-visible gap to richer executor-specific verified outcome kinds and strengthened the existing `BuildController` / shared runtime-result path instead of adding a parallel build reporting layer.






- Hardened `BUILD_STRUCTURE` so verified build terminal results now record richer executor-specific outcome kinds at runtime: completed structures map to `structure_verified`, and truthful failures now distinguish `materials_unavailable`, `site_blocked`, `placement_unverified`, `no_verified_progress`, and `site_not_found`.






- The existing in-game natural-language/debug-triggerable build path still runs through the same controller, but status/task-queue reporting can now surface more precise grounded build outcomes because the shared runtime result keeps those build-specific outcome kinds plus recorded ticks.






- Added focused regression coverage in `BuildControllerProgressTest` for build outcome-kind mapping and extended `CompanionBehaviorSettingsTest` for explicit build outcome-kind/tick recording through the shared runtime-result helper.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.build.BuildControllerProgressTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






- Remaining blocker:






  - Build now emits richer executor-specific outcome kinds, but gather, utility, trade, and other visible executor families still rely mostly on generic `completed` / `failed` defaults. The same richer direct outcome-kind recording needs to spread further.






## 2026-03-12 Combat Outcome Kind Milestone













- Reprioritized the next gameplay-visible gap to executor-specific verified outcome kinds and strengthened the existing `CombatController` / shared runtime-result path instead of adding a parallel combat result framework.






- Hardened `COMBAT_SUPPORT` so verified combat terminal results now record richer executor-specific outcome kinds at runtime: target kills map to `target_eliminated`, pressure retreats map to `retreated_pressure`, and explicit aborts now distinguish `target_unreachable`, `no_target_remaining`, and `target_not_found`.






- The existing in-game natural-language/debug-triggerable combat path still runs through the same controller, but status/task-queue reporting now surfaces more precise verified combat outcomes because the shared runtime result keeps those combat-specific outcome kinds plus recorded ticks.






- Added focused regression coverage in `CombatControllerTargetRegressionTest` for combat outcome-kind mapping and extended `CompanionBehaviorSettingsTest` for explicit outcome-kind/tick recording through the shared runtime-result helper.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.combat.CombatControllerTargetRegressionTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.dialogue.DynamicResponseGenerationAdapterTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Combat now emits richer executor-specific outcome kinds, but most other executor families still rely on generic `completed` / `failed` defaults. The same richer direct outcome-kind recording needs to spread to more visible executors.






## 2026-03-12 Outcome Kind And Timing Milestone













- Reprioritized the next gameplay-visible gap to richer verified outcome timing and strengthened the existing `RuntimeTaskResult` / reporting / LLM-context path instead of introducing a parallel result timeline system.






- Expanded the shared runtime result contract with explicit `outcome_kind` and `recorded_at_tick` metadata, so visible reports can now surface not just what grounded action succeeded or failed, but also the result kind and captured runtime tick when that verified outcome was recorded.






- Existing `REPORT_STATUS` / task-queue reporting now formats that richer outcome metadata, and `CompanionEntity` persistence plus `OpenAiDialogueModelClient` behavior snapshots now carry the same richer verified runtime result fields through save/load and future LLM-first context.






- Added focused regression coverage in `CompanionBehaviorSettingsTest` and `DynamicResponseGenerationAdapterTest` for explicit outcome kind/tick handling while keeping structured dialogue-context tests green.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.dialogue.DynamicResponseGenerationAdapterTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Verified outcome reporting now includes explicit kind and timing metadata, but most executors still populate those fields through default success/failure mapping. Richer executor-specific outcome kinds and direct planner/reflection consumption remain unfinished.






## 2026-03-12 Richer Verified Outcome Context Milestone













- Reprioritized the next gameplay-visible gap to richer truthful outcome context and strengthened the existing `RuntimeTaskResult` / reporting / LLM-context path instead of introducing a parallel result model.






- Expanded the shared runtime result object with derived action family and action label metadata, so visible reports can now say which grounded executor actually succeeded or failed instead of only echoing a bare detail string.






- Existing `REPORT_STATUS` / task-queue reporting now uses that richer verified outcome metadata, and `OpenAiDialogueModelClient` now includes `latest_verified_runtime_result` in the structured behavior snapshot so the LLM-first dialogue/planner path can see the same grounded outcome context.






- Added focused regression coverage in `CompanionBehaviorSettingsTest` and `DynamicResponseGenerationAdapterTest` for richer runtime-result metadata and kept structured dialogue context tests green.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.dialogue.DynamicResponseGenerationAdapterTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Verified outcome context is now richer and visible, but the contract is still derived mostly from action ids plus free-form detail strings. Explicit outcome kinds, timestamps, and wider direct planner/reflection consumption remain incomplete.






## 2026-03-12 Verified Outcome Reporting Milestone













- Reprioritized the next gameplay-visible gap to truthful post-action reporting and strengthened the existing `CompanionBehaviorSettings` / `DynamicResponseGenerationAdapter` path instead of adding a parallel reporting layer.






- Split the active runtime result from the latest verified runtime result, so queued task gating can still clear terminal results while the companion retains the most recent verified success/failure outcome for visible reporting.






- `DynamicResponseGenerationAdapter` now surfaces that latest verified runtime result in existing `REPORT_STATUS` and task-queue reporting paths, which means in-game status/debug reports can now speak from a verified executor outcome rather than only coarse planner summaries or stale dialogue text.






- Persisted the latest verified runtime result in `CompanionEntity` NBT and added focused regression coverage in `CompanionBehaviorSettingsTest` and `DynamicResponseGenerationAdapterTest` for retained verified outcome reporting.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.dialogue.DynamicResponseGenerationAdapterTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Verified outcome reporting is now visible through existing status/report commands, but the structured contract still carries only free-form detail text. Richer typed outcome kinds and broader direct use in reflection/planner prompts remain unfinished.






## 2026-03-12 Structured Trade Runtime Result Milestone













- Reprioritized the next gameplay-visible gap to villager-trade observation reliability and strengthened the existing `TradeTaskController` executor instead of adding a parallel trading framework.






- Hardened `OPEN_VILLAGER_TRADE` so nearby merchant interaction now verifies a real runtime outcome before claiming success: the controller must reach a live nearby merchant and observe at least one visible trade offer, otherwise it records a truthful failure for missing merchant or empty offers.






- `TradeTaskController` now records structured runtime success/failure results and truthful `trade:*` work-cycle summaries, so the existing in-game natural-language/debug-triggerable trade path closes back into planner/task completion from verified runtime state instead of request clearing alone.






- Added focused regression coverage in `TradeTaskControllerProgressTest` for visible-offer verification and extended `PlannerLoopRegressionTest` for structured trade success/failure matching.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.gather.TradeTaskControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - The major visible executor families now close through structured runtime results, but the contract is still controller-local. The next step is consolidating richer common outcome kinds and persistence rather than relying on free-form detail strings.






## 2026-03-12 Structured Utility Runtime Result Milestone













- Reprioritized the next gameplay-visible gap to nearby utility interaction reliability and strengthened the existing `UtilityTaskController` executor instead of adding a parallel utility framework.






- Hardened `TOGGLE_BLOCK`, `RING_BELL`, and `PLAY_JUKEBOX` so nearby utility interactions now verify real runtime state before claiming success: toggle tasks verify the observed block state actually changed, jukebox tasks verify the play call was accepted against a live nearby jukebox, and bell tasks verify the target is still a real bell when the interaction fires.






- `UtilityTaskController` now records structured runtime success/failure results and truthful utility work-cycle summaries, so the existing in-game natural-language/debug-triggerable utility path closes back into planner/task completion from verified runtime state instead of request clearing alone.






- Added focused regression coverage in `UtilityTaskControllerProgressTest` for utility verification guards, extended `PlannerLoopRegressionTest` for structured utility success/failure matching, and added planner fallback recognition for `craft:failed`, `trade:failed`, and `utility:failed` summaries.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.gather.UtilityTaskControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Utility interactions now close through structured runtime results, but `OPEN_VILLAGER_TRADE` still lacks the same typed runtime verification path and remains the main visible executor still leaning on request clearing.






## 2026-03-12 Structured Crafting Runtime Result Milestone













- Reprioritized the next gameplay-visible gap to crafting/processing reliability and strengthened the existing `CraftingTaskController` executor instead of adding a parallel crafting framework.






- Hardened `CRAFT_RECIPE` and `SMELT_ITEMS` so each action now verifies a real runtime outcome before claiming success: furnace processing checks that input/fuel were actually queued into the nearby furnace state, and table crafting checks that the crafted output really appeared in carried inventory.






- `CraftingTaskController` now records structured runtime success/failure results plus truthful work-cycle summaries for those canonical tasks, so the existing in-game natural-language/debug-triggerable crafting path closes back into planner/task completion from verified runtime state.






- Added focused regression coverage in `CraftingTaskControllerProgressTest` for furnace-slot and inventory-delta verification, and extended `PlannerLoopRegressionTest` for structured crafting success/failure matching.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.gather.CraftingTaskControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Crafting and smelting now close through verified structured runtime results, but trade and utility executors still rely on request clearing without the same level of typed runtime verification.






## 2026-03-12 Typed Runtime Result Contract Milestone













- Reprioritized the next gameplay-visible reliability gap to the shared planner/executor result contract and strengthened the existing `CompanionBehaviorSettings` / `PlannerLoop` path instead of adding a parallel result framework.






- Added a shared typed `RuntimeTaskResult` object for active queued task outcomes, and `CompanionBehaviorSettings` now stores terminal runtime success/failure through that object rather than scattered ad hoc string fields.






- `PlannerLoop` now consumes the typed runtime result object directly when deciding queued task completion or failure, so existing in-game and debug-triggerable executor paths close more consistently from verified runtime state before falling back to legacy summary strings.






- Added focused regression coverage in `CompanionBehaviorSettingsTest` for typed runtime result storage while preserving the existing structured runtime completion tests in `PlannerLoopRegressionTest`.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.gather.AnimalTaskControllerProgressTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Runtime task completion now uses a shared typed result object, but the contract is still minimal. It does not yet carry richer outcome kinds, timestamps, persistence metadata, or replace summary fallback across every executor family.






## 2026-03-12 Structured Animal Runtime Result Milestone













- Reprioritized the next gameplay-visible gap to animal-interaction runtime reliability and strengthened the existing `AnimalTaskController` executor instead of adding a parallel husbandry result layer.






- Hardened `feed_animals`, `breed_animals`, `shear_sheep`, and `milk_cow` so each action now checks a concrete runtime state change before claiming success, and terminal animal success/failure now records structured runtime details for the active queued task.






- This preserves the existing in-game husbandry loop: player or planner issued animal actions still go through the same canonical executor path, but planner completion now receives verified terminal results rather than depending only on `animal:*` summary strings.






- Added regression coverage in `PlannerLoopRegressionTest` for structured animal success/failure matching and a focused `AnimalTaskControllerProgressTest` for verified milk-result detection.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.gather.AnimalTaskControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - The visible executor families now close through structured runtime terminal results, but the shared contract is still ad hoc across controllers rather than a single typed runtime-result object reused everywhere.






## 2026-03-12 Structured Farming Runtime Result Milestone













- Reprioritized the next gameplay-visible gap to farming runtime reliability and strengthened the existing `FarmingTaskController` executor instead of adding a parallel farming result layer.






- Hardened `prepare_farmland`, `plant_crops`, and `harvest_ripe` so each action now verifies its world-state result before claiming success, and terminal farming success/failure now records structured runtime details for the active queued task.






- This preserves the existing in-game farming loop: player or planner issued farming actions still go through the same canonical `PREPARE_FARMLAND` / `PLANT_CROPS` / `HARVEST_RIPE_CROPS` path, but planner completion now receives verified terminal results rather than depending only on `farm:*` summary strings.






- Added regression coverage in `PlannerLoopRegressionTest` for structured farming success/failure matching while keeping canonical planner/compiler regressions green.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest --tests dev.aicompanion.mod.dialogue.AutonomyLoopRegressionTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Farming now closes through verified structured runtime terminal results, but animal executor families still rely on summary fallback for planner completion.






## 2026-03-12 Structured Build Runtime Result Milestone













- Reprioritized the next gameplay-visible gap to building runtime reliability and strengthened the existing `BUILD_STRUCTURE` executor instead of adding a parallel build result layer.






- Hardened `BuildController` so verified build completion and truthful build failure now record structured runtime success/failure details for the active queued task, which lets planner completion consume terminal build state directly.






- This preserves the existing in-game build loop: player or planner issued build requests still select a site, verify material budget, place blocks, and verify placed state from the world, but queued build completion no longer depends only on `build:*` summary strings.






- Added regression coverage in `PlannerLoopRegressionTest` for structured build success/failure matching while keeping `BuildControllerProgressTest` and canonical task coverage green.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.build.BuildControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Build now closes through structured runtime terminal results, but farming and animal executor families still rely on summary fallback for planner completion.






## 2026-03-12 Structured Combat Runtime Result Milestone













- Reprioritized the next gameplay-visible gap to combat runtime reliability and strengthened the existing `COMBAT_SUPPORT` executor instead of adding a parallel combat result layer.






- Hardened `CombatController` so explicit combat kill, abort, and retreat outcomes now record structured runtime success/failure details for the active queued task, which lets planner completion consume verified combat terminal state directly.






- This keeps the existing real combat path intact: player or planner issued combat still selects a target, paths, fights, and verifies kill/abort/retreat from runtime state, but queued task completion no longer depends only on `combat:*` summary strings.






- Added regression coverage in `PlannerLoopRegressionTest` for structured combat success/failure matching while keeping `CombatControllerTargetRegressionTest` and canonical task coverage green.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.combat.CombatControllerTargetRegressionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Combat now closes through structured runtime terminal results, but build/farming/animal executors still rely on summary fallback for planner completion.






## 2026-03-12 Structured Dig Runtime Result Milestone













- Reprioritized the next gameplay-visible gap to mining reliability and strengthened the existing `DIG_TERRAIN` runtime instead of adding a parallel mining result system.






- Hardened `DigController` so terminal dig success and failure now record structured runtime results for the active queued task, which lets the planner consume verified mining outcomes directly instead of relying only on `dig:*` summary strings.






- Failed terrain-removal verification is now treated as a truthful terminal dig failure with cooldown and request cleanup, rather than lingering as a partial summary while the queued task remains ambiguous.






- This keeps the visible in-game mining loop grounded: player or planner issued dig actions still run through the existing executor path, but completion and failure now close from verified runtime state all the way back to the task queue.






- Added regression coverage in `PlannerLoopRegressionTest` for structured dig success/failure matching while keeping `DigControllerToolSelectionTest` and canonical task coverage green.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Mining now reports structured terminal results, but combat/build and other executor families still need the same contract before planner completion can stop depending on summary fallbacks project-wide.






## 2026-03-12 Structured Runtime Result Gating Milestone













- Reprioritized the next gameplay-visible gap to structured runtime result gating and strengthened the existing `ActionRegistry` / controller / `PlannerLoop` path instead of introducing a parallel result framework.






- Added minimal per-task runtime result state to `CompanionBehaviorSettings`, and `ActionRegistry.syncFromQueue(...)` now seeds the active queued task id/action id before the registered executor applies the request.






- `ExplorationController`, `GatherController`, and the queued post-gather `InventoryTaskController` delivery/storage path now record structured success or failure details from verified runtime state, so the visible scout -> gather -> deliver/store loop no longer depends only on coarse `lastWorkCycleSummary` strings.






- `PlannerLoop` now prefers those structured runtime results for queued task satisfaction/failure, while retaining summary-based fallback for older executors that have not yet been upgraded.






- Added regression coverage in `PlannerLoopRegressionTest` for structured runtime success/failure matching and kept gather/exploration/autonomy regressions green.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest --tests dev.aicompanion.mod.ai.AutonomousActivityControllerProgressTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Runtime result gating is now structured for the visible explore/gather/inventory recovery loop, but most other executors still report completion through summary strings rather than a shared typed result contract persisted across saves.






## 2026-03-12 Explicit Queued Post-Gather Recovery Milestone













- Reprioritized the next gameplay-visible gap to explicit queued recovery and strengthened the existing `CompanionTaskQueue` / `GatherController` / `InventoryTaskController` path instead of adding a separate recovery planner.






- Hardened post-gather chaining so verified `GATHER_RESOURCE` success now enqueues explicit canonical follow-up tasks like `DELIVER_ITEMS_TO_PLAYER` or `STORE_ITEMS_IN_CONTAINER` rather than relying only on an implicit directive handoff.






- Updated `PlannerLoop` inventory completion/failure gating so queued inventory actions now stay active until the inventory request actually clears and fail truthfully when `InventoryTaskController` records runtime summaries such as `inventory:failed-owner-handoff`, `inventory:failed-no-container`, `inventory:failed-stale-container`, or `inventory:failed-container-store`.






- This makes the recovery chain more visible and honest in game: after scout -> gather, the companion can queue a real storage step the planner can track, and failed delivery/storage no longer disappears as if it had succeeded.






- Added regression coverage in `GatherControllerProgressTest` for queued follow-up action mapping and in `PlannerLoopRegressionTest` for inventory task completion/failure gating.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest --tests dev.aicompanion.mod.ai.AutonomousActivityControllerProgressTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Recovery is now queued and truthful through storage handoff, but controller-to-planner completion still depends on coarse `lastWorkCycleSummary` strings rather than structured runtime result objects shared across all executors.






## 2026-03-12 Grounded Gather-To-Storage Chaining Milestone













- Reprioritized the next gameplay-visible gap to post-gather recovery chaining and strengthened the existing `GatherController` -> `InventoryTaskController` path instead of adding a separate recovery framework.






- Hardened `GATHER_RESOURCE` completion so verified gather success can now immediately hand off to the real inventory executor path when the carried result should be delivered to the owner or stored in a nearby container.






- `GatherController` now uses the existing `InventoryController.chooseStorageDecision(...)` result at gather completion, maps it into canonical runtime inventory actions, and switches the companion into `INVENTORY_ASSIST` with truthful chained summaries such as `gather:chain-deliver-to-player` or `gather:chain-store-in-container`.






- This closes the visible loop further in game: after scouting and gathering, the companion can now move directly into actual owner handoff or container storage without requiring a new player command, while the final storage outcome is still verified by `InventoryTaskController` against real owner/container runtime state.






- Added regression coverage in `GatherControllerProgressTest` for post-gather storage-action mapping and kept gather/exploration/autonomy/planner regressions green.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest --tests dev.aicompanion.mod.ai.AutonomousActivityControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - The gather loop now chains into real storage or delivery, but planner/task metadata still treats that storage step as an implicit follow-up rather than an explicit structured child task with its own queued runtime result object.






## 2026-03-12 Memory-Aware Scout-To-Gather Chaining Milestone













- Reprioritized the next gameplay-visible gap to memory-aware recovery chaining and strengthened the existing exploration/gather loop instead of introducing a parallel recovery planner.






- Hardened `ExplorationController` so directed or memory-driven resource scouting now treats semantic sector matches as verified exploration leads for `wood`, `coal`, `stone`, `dirt`, `sand`, `food`, and `utility` instead of only POI-style leads.






- When a non-lead exploration pass finds one of those gatherable resource families, the controller now closes `EXPLORE_AREA` truthfully and immediately hands off to the existing `GATHER_RESOURCE` runtime in the same grounded path by switching the active runtime request to the discovered resource family.






- This makes the new memory-driven adaptation visibly chain end-to-end in game: a failed gather can trigger a scout for that resource family, and a successful scout now turns into real gathering without waiting for another player command.






- Added regression coverage in `ExplorationControllerProgressTest` for scout-to-gather follow-up mapping while keeping exploration/autonomy/gather/planner regressions green.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest --tests dev.aicompanion.mod.ai.AutonomousActivityControllerProgressTest --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Resource recovery now chains scout into gather, but it still does not insert explicit post-gather delivery/store steps or expose structured runtime result objects that would let the planner build richer multi-step recovery policies.






## 2026-03-12 Memory-Driven Resource Scouting Milestone













- Reprioritized the next gameplay-visible gap to memory-driven adaptation and strengthened the existing autonomy/planner path instead of introducing a parallel memory policy layer.






- Hardened the grounded loop from verified gather failure into the next autonomous action: `GatherController` now records resource-specific failed outcomes when a gather task is abandoned, so the memory system retains truthful per-resource failure evidence instead of only a generic `gather_resource` miss.






- `AutonomousActivityController` now converts those verified resource-specific gather failures into exploration targets for the same resource family when storage is available and exploration is allowed, which makes the companion visibly scout for coal/stone/food/utility/wood after failing to find them nearby instead of repeatedly idling or retrying the same local gather.






- `CompanionMemoryStore` now feeds recent failures plus exploration/gather/farming trend summaries back into planner retrieval, keeping the LLM-first planner context aligned with the same runtime-verified memory used by the autonomy fallback.






- Added regression coverage in `AutonomousActivityControllerProgressTest` for resource-scout adaptation and kept gather/planner/memory regressions green.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.ai.AutonomousActivityControllerProgressTest --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Memory now changes the next visible resource-search behavior, but recovery is still coarse: the companion can scout for a missing resource family after failure, yet it does not insert richer multi-step recovery chains like scout -> gather -> deliver with structured runtime result objects.






## 2026-03-12 Grounded Task Chaining Failure Honesty Milestone













- Reprioritized the next gameplay-visible gap to reliable task chaining and strengthened the existing `CompanionTaskQueue` / `PlannerLoop` path instead of introducing a parallel queue system.






- Hardened `PlannerLoop` so active queued actions no longer collapse every cleared runtime request into success: runtime-cleared success and runtime-failed abort are now separated using existing controller summaries such as `explore:failed:*`, `lead:failed:*`, `build:failed`, `gather:failed*`, `dig:failed`, `farm:failed`, `animal:failed`, and `combat:abort`.






- Failed queued heads are now marked `FAILED` and reflected as failed outcomes before the queue advances, which keeps follow-up tasks honest instead of letting a broken first step silently count as successful chaining.






- Preserved the existing LLM-first plan path: structured multi-step plans still flow through `ActionRegistry` into the shared task queue, but runtime verification now determines whether the head completed successfully or failed before the next visible action begins.






- Added regression coverage in `PlannerLoopRegressionTest` for exploration/build/gather/combat failure summaries while keeping exploration/build canonical regressions green.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest --tests dev.aicompanion.mod.build.BuildControllerProgressTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Task chaining is now honest about failed heads, but it still depends on relatively coarse per-controller summary tokens rather than richer structured runtime result objects or explicit recovery-step insertion between failed and follow-up tasks.






## 2026-03-12 Grounded Exploration Recovery Milestone













- Reprioritized the next gameplay-visible gap to autonomous exploration and strengthened the existing `EXPLORE_AREA` runtime instead of introducing a parallel exploration stack.






- Hardened `ExplorationController` so explicit or autonomous exploration now treats unreachable sectors and anchor drift as verified runtime failures: the controller retries new sectors after confirmed stall, aborts truthfully after repeated unreachable targets, clears the exploration request state so planner/task completion can close, and records failure memory instead of silently hanging in exploration mode.






- Added retry/abort telemetry through `lastWorkCycleSummary`, `recordActionOutcome`, and `failed_explore_target` POIs, so later status/reporting and planner context are grounded to verified exploration progress rather than assumed success.






- Preserved the existing LLM-first command path: natural-language exploration requests still compile into canonical `EXPLORE_AREA`, but runtime completion is now driven by world movement progress and verified arrival/failure state.






- Added regression coverage in `ExplorationControllerProgressTest`, extended `PlannerLoopRegressionTest` for exploration completion gating, and kept structured explore compilation pinned in `AutonomyLoopRegressionTest` and `SupportedCanonicalTaskCompilerTest`.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.ai.ExplorationControllerProgressTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.AutonomyLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Exploration now recovers truthfully from stalled or out-of-anchor targets, but it still uses coarse sector scoring and does not yet surface richer discovered landmarks or chained follow-up goals from a successful scout pass.






## 2026-03-12 Grounded Build Verification Milestone













- Reprioritized the next gameplay-visible gap to end-to-end building from instruction and strengthened the existing `BUILD_STRUCTURE` runtime instead of introducing a parallel builder.






- Hardened `BuildController` so explicit build requests now preflight the full structure material budget against carried inventory, consume tracked materials one placement at a time, verify each placed block from runtime world state, and fail truthfully when materials are missing, the site becomes blocked, or placement verification fails.






- `CompanionBrain` now wires the shared `InventoryController` into `BuildController`, keeping building on the same grounded inventory path already used by gathering/crafting/runtime storage.






- Exposed `BUILD_STRUCTURE` in `SupportedCanonicalTaskCompiler` so build instructions stay visible as canonical supported tasks, and kept planner completion grounded to the real request-clearing path.






- Added regression coverage in `BuildControllerProgressTest`, refreshed `SupportedCanonicalTaskCompilerTest`, and extended `PlannerLoopRegressionTest` for build satisfaction.






- Validation passed on 2026-03-12:






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat test --tests dev.aicompanion.mod.build.BuildControllerProgressTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `GRADLE_USER_HOME=C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home ./gradlew.bat build`






- Remaining blocker:






  - Building is now grounded to carried-material budget checks and verified block placement, but it still supports only the existing small shelter generator and does not yet gather missing materials or compare the finished structure against richer player-described layouts.






## 2026-03-12 Grounded Gather Count Verification Milestone













- Reprioritized the next gameplay-visible gap to end-to-end resource gathering and strengthened the existing `GATHER_RESOURCE` runtime instead of introducing a parallel gathering stack.






- Hardened `GatherController` so explicit gather requests now stay active until verified inventory progress reaches the requested count, and gathering fails truthfully when nearby matching targets disappear before that verified count is reached.






- `ActionRegistry` now carries `item_count` into `requestedResourceAmount`, and `CompanionBehaviorSettings` / `CompanionEntity` persist that request state so gather tasks remain grounded across runtime updates.






- Removed the synthetic gather-complete path: block breaking now uses the real world path, progress is verified from matching inventory count and nearby drop recovery, and explicit gather no longer silently completes just because a block was broken once.






- Repaired the Korean gather/runtime heuristic path so in-game Korean commands like `???3?嶺뚮?維곲뇡? map to canonical `GATHER_RESOURCE` with `item_count`, while the restored heuristic coverage keeps existing gameplay-visible movement/farming/utility/task-control regressions green for full builds.






- Added regression coverage in `GatherControllerProgressTest`, refreshed `KoreanIntentHeuristicsTest`, and kept canonical task coverage in `SupportedCanonicalTaskCompilerTest`.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.gather.GatherControllerProgressTest --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest --tests dev.aicompanion.mod.dialogue.NluGoldenSetTest --tests dev.aicompanion.mod.dialogue.SystemTaskControlGoldenSetTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.NaturalLanguageInterpreterTest`






  - `./gradlew.bat build`






- Remaining blocker:






  - Gathering is now grounded to verified carried-count progress and truthful target exhaustion, but it still does not plan multi-stage collection for richer named resources or verify final delivery-to-player counts as part of the same explicit gather loop.






## 2026-03-12 Grounded Combat Loop Verification Milestone













- Reprioritized the next gameplay-visible gap to end-to-end combat and strengthened the existing `COMBAT_SUPPORT` runtime instead of introducing a parallel combat framework.






- Hardened `CombatController` so explicit combat requests now stay active until runtime state closes them: the controller verifies kill completion from entity death, records verified hit progress from target health loss, aborts truthfully when no matching hostile remains, and aborts truthfully when a target cannot be reached for repeated ticks.






- `ActionRegistry` now defaults empty combat requests to `hostile`, keeping the canonical combat task active instead of letting the planner treat it as instantly complete.






- Updated `PlannerLoop` completion checks so `COMBAT_SUPPORT` is no longer satisfied just because the directive was set; it now waits for the combat request to clear or a truthful combat completion summary to land.






- Added canonical exposure for `COMBAT_SUPPORT` in `SupportedCanonicalTaskCompiler` and regression coverage in `CombatControllerTargetRegressionTest`, `SupportedCanonicalTaskCompilerTest`, and `PlannerLoopRegressionTest`.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.combat.CombatControllerTargetRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `./gradlew.bat build`






- Remaining blocker:






  - Combat is now grounded through target acquisition, verified hit/kill/abort state, and truthful cleanup, but it still relies on the vanilla melee AI attack path rather than a richer explicit hit cadence, weapon swap policy, or ranged/disengage tactics per hostile family.






## 2026-03-12 Grounded Mining Loop Verification Milestone













- Reprioritized the repo around gameplay-visible mining and strengthened the existing `DIG_TERRAIN` path instead of adding a parallel system.






- Hardened `DigController` so terrain breaking now uses the real drop-producing world path (`breakBlock(..., true, companion)`), verifies that the target block was actually removed from runtime state, and records truthful success/failure outcomes in memory.






- Added per-task mining completion tracking so "no remaining target" is treated as a successful completion only after at least one verified block removal; otherwise it stays a truthful failure with cooldown.






- Exposed `DIG_TERRAIN` in `SupportedCanonicalTaskCompiler` so the mining request stays visible as a canonical supported task instead of relying only on downstream registry wiring.






- Added regression coverage in `DigControllerToolSelectionTest` and `SupportedCanonicalTaskCompilerTest` for verified mining completion and canonical task compilation.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`






  - `./gradlew.bat build`






- Remaining blocker:






  - Mining now clears blocks truthfully and leaves real drops, but it still selects only coarse nearby terrain around the owner rather than a richer requested ore/resource target with count tracking.






## 2026-03-12 Gameplay Runtime Priority Shift Milestone













- Suspended dialogue-polish work and switched the active priority to visible in-game behavior: stable follow, reliable movement recovery, mining/placing executors, combat engagement, and autonomous gathering.






- Hardened `CompanionFollowOwnerGoal` with faster repathing, follow-specific path failure tracking, and emergency safe teleport near the owner so follow behavior no longer relies only on the slower `StuckRecoveryController` fallback.






- Expanded `StuckRecoveryController` to retry movement sooner and teleport from a wider safe search volume around the owner, improving real follow/pathing recovery when the companion wedges on terrain.






- Added automatic tool equipping for gameplay-visible gathering and digging: `GatherController` now swaps to carried axe/pickaxe/shovel when the requested resource requires it, and `DigController` now does the same for shovel vs. pickaxe terrain tasks.






- Added regression coverage in `CompanionFollowOwnerGoalTest`, `GatherControllerToolSelectionTest`, and `DigControllerToolSelectionTest` so the new follow recovery and tool selection behavior is pinned.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.entity.CompanionFollowOwnerGoalTest --tests dev.aicompanion.mod.gather.GatherControllerToolSelectionTest --tests dev.aicompanion.mod.build.DigControllerToolSelectionTest --tests dev.aicompanion.mod.combat.CombatControllerTargetRegressionTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`






  - `./gradlew.bat build`






- Remaining blocker:






  - The next gameplay-visible gaps are block-placement realism and broader combat/pathfinding live verification; build placement still does not consume carried materials, and combat/gather still need more in-game verification beyond unit/build coverage.













## 2026-03-12 Dialogue Ordering And Duplicate Reply Milestone













- Investigated the user's live report that companion replies were appearing twice and above the player's own utterance in chat. The concrete causes were: subtitle immediate-ack messages being emitted for normal chat input, plus voice transcript/system routing lines adding extra non-natural chat entries before the final companion reply.






- Changed `AsyncDialogueOrchestrator` so immediate acknowledgements are now source-aware: normal `chat` input no longer emits a quick subtitle acknowledgement, while `voice` input can still use the low-latency acknowledgement path.






- Simplified `VoiceNetworking` so transcript routing/STT success no longer echoes transcript/system lines into normal chat, leaving the final companion reply as the primary visible line instead of stacking `audio received` / `transcript routed` / final reply.






- Added regression coverage in `AsyncDialogueOrchestratorLatencyTest` and updated `VoiceNetworkingTest` to pin the new chat-ordering and duplicate-suppression behavior.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest --tests dev.aicompanion.mod.network.VoiceNetworkingTest --tests dev.aicompanion.mod.dialogue.DialogueIntentExecutorVoicePolicyTest`






  - `./gradlew.bat build`






- Remaining blocker:






  - Final reply phrasing is still partly heuristic/canned in some paths, so the next naturalness pass should focus on improving response phrasing without weakening the action/runtime grounding.













## 2026-03-12 Slime Combat Preview Arbitration Milestone













- Investigated the live `run/logs/latest.log` and `run/logs/debug.log` failure where the heuristic path correctly parsed `COMBAT_SUPPORT(entity_target=slime)`, but the later OpenAI fallback response downgraded the request into `FOLLOW_PLAYER`, which matched the user's in-game report that the companion did not actually attack slimes and sounded unnatural.






- Hardened `AsyncDialogueOrchestrator` so the actionable heuristic preview now survives when an async OpenAI result is weaker than the preview, especially when a targeted combat/world-action preview would otherwise be overwritten by a generic follow/chat result.






- Added `shouldPreferPreviewIntent(...)` arbitration coverage in `AsyncDialogueOrchestratorLatencyTest` so a slime-combat preview beats a generic follow model result, while matching combat results still pass through normally.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest --tests dev.aicompanion.mod.combat.CombatControllerTargetRegressionTest`






  - `./gradlew.bat build`






- Remaining blocker:






  - The combat executor path should now survive the async overwrite, but the next live verification still needs to confirm whether any remaining slime miss is pathing/range-related rather than dialogue arbitration.













## 2026-03-12 Jukebox Runtime And Regression Hardening Milestone













- Added a real `PLAY_JUKEBOX` runtime path across `ActionRegistry`, `UtilityTaskController`, `InventoryController`, `CompanionBrain`, `SupportedCanonicalTaskCompiler`, `OpenAiDialogueModelClient`, prompt/schema exposure, task labels, and Korean utility heuristics.






- Repaired the damaged local source/test state that had accumulated UTF-8 BOM issues and broken string literals, then revalidated the `PLAY_JUKEBOX` flow through targeted parser/runtime regressions.






- Added `InventoryControllerTest` coverage so jukebox disc extraction and failed-playback return paths are pinned at the item-runtime layer.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.dialogue.NluGoldenSetTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.DynamicResponseGenerationAdapterTest`






  - `./gradlew.bat build`






- Remaining blocker:






  - The repo-local omni golden asset under `.agents/skills/.../nlu_golden_set_kr.json` still advertises old jukebox executor candidates (`USE_BLOCK` / `INSERT_ITEM` / `EXTRACT_ITEM`), but that asset path is currently write-blocked in this sandbox, so the source/runtime side is honest while the mirrored skill asset remains stale.






## 2026-03-12 Unsupported Utility LLM Parser Parity Milestone













- Hardened `OpenAiDialogueModelClient` so structured outputs that carry `unsupported_reason` but omit `intent_family` / `subaction` no longer collapse back to generic conversation for utility requests.






- Added unsupported-family inference for `redstone_utility/sign_text` and `redstone_utility/jukebox` using the original utterance plus structured `goal` / `speech` / `brief_reason` hints, and pinned it with new regression coverage.






- Added a legacy fallback guidance regression so `/chat/completions` compatibility text keeps the unsupported utility honesty rules visible.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest --tests dev.aicompanion.mod.dialogue.NluGoldenSetTest`






  - `./gradlew.bat build`






- Note: one parallel `test` + `build` attempt hit the known repo-local Loom cache / test-results file-handle race; rerunning `build` sequentially succeeded.













## 2026-03-12 Utility Unsupported Parseability Milestone













- Expanded `KoreanIntentHeuristics` utility detection so nearby bell requests stay supported while `sign_text` and `jukebox` requests reliably remain on the explicit `redstone_utility` unsupported branch instead of collapsing to generic chat.






- Added regression coverage in `KoreanIntentHeuristicsRegressionTest` and widened `NluGoldenSetTest` to pin `ring_bell`, `sign_text`, and `jukebox` utility-family routing against the omni golden set.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest --tests dev.aicompanion.mod.dialogue.NluGoldenSetTest`






  - `./gradlew.bat build`













## 2026-03-12 Ring-Bell Runtime And Planner Completion Milestone













- Restored deterministic Korean `ring_bell` detection using ASCII-safe unicode escapes so real Korean requests like `? ??` route into the supported `redstone_utility/ring_bell` path instead of collapsing to chat.






- Closed a planner/runtime completion gap by teaching `PlannerLoop` to recognize recently added action families when their request state clears or directive settles, including `RING_BELL`, `PREPARE_FARMLAND`, `GUARD_AREA`, `PATROL_AREA`, and `LEAD_WAY`.






- Added regression coverage in `KoreanIntentHeuristicsTest` and `PlannerLoopRegressionTest` to lock in both the runtime utility path and the planner completion gate.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest --tests dev.aicompanion.mod.dialogue.NluGoldenSetTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`






  - `./gradlew.bat build`













## 2026-03-12 Prepare-Farmland Legacy Exposure Milestone













- Closed the remaining `PREPARE_FARMLAND` exposure gap on the legacy `/chat/completions` fallback path by adding the farming label to `LEGACY_JSON_GUIDANCE` and pinning it with a regression test.






- Added test helpers so `OpenAiDialogueModelClientRegressionTest` now verifies both the fallback guidance text and the exposed `available_actions` list contain `PREPARE_FARMLAND`.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest`













## 2026-03-12 Prepare-Farmland Runtime Milestone













- Replaced the old `prepare_farmland` clarification-only branch with a real farming runtime path.






- Wired `PREPARE_FARMLAND` through `ActionRegistry`, `FarmingTaskController`, `KoreanIntentHeuristics`, `SupportedCanonicalTaskCompiler`, `OpenAiDialogueModelClient`, task labels, prompt/schema exposure, and structured-response/autonomy regressions.






- `OpenAiDialogueModelClient` now exposes `PREPARE_FARMLAND` in `available_actions` and promotes freeform farming plans into the structured farming family instead of collapsing back to generic conversation.






- Added and updated regression coverage in `KoreanIntentHeuristicsTest`, `NluGoldenSetTest`, `SupportedCanonicalTaskCompilerTest`, `OpenAiDialogueModelClientRegressionTest`, `AutonomyLoopRegressionTest`, and `PromptSchemaTaskControlRegressionTest`.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest --tests dev.aicompanion.mod.dialogue.NluGoldenSetTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.AutonomyLoopRegressionTest`






  - `./gradlew.bat build`













## 2026-03-12 Lead-Way Runtime Milestone













- Replaced the explicit `lead_way` unsupported branch with a real movement runtime by introducing a dedicated `LEAD_WAY` action that reuses the existing exploration executor in lead mode.






- Wired `LEAD_WAY` through `ActionRegistry`, `SupportedCanonicalTaskCompiler`, `OpenAiDialogueModelClient`, `KoreanIntentHeuristics`, prompt/schema exposure, task labels, and status formatting so `follow_positioning/lead_way` now stays supported end-to-end.






- Added `requestedLeadMode` state persistence and updated `ExplorationController` so lead mode keeps the companion ahead of the player, regroups if it gets too far, and continues selecting nearby forward targets instead of immediately dropping back to observe mode.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest --tests dev.aicompanion.mod.dialogue.NluGoldenSetTest --tests dev.aicompanion.mod.dialogue.DynamicResponseGenerationAdapterTest --tests dev.aicompanion.mod.dialogue.CompanionStatusFormatterTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest`






  - `./gradlew.bat build`






- Remaining major blockers are now live runtime tuning and the broader reduction of heuristic fallback surface in `KoreanIntentHeuristics` rather than missing movement-family executor wiring.













## 2026-03-12 Patrol-Area Runtime Milestone













- Added a real `PATROL_AREA` movement runtime instead of leaving `patrol_area` explicitly unsupported.






- Reused the existing guard anchor/radius state for a low-risk local patrol controller, and wired `PATROL_AREA` through `CompanionDirective`, `ActionRegistry`, `CompanionBrain`, combat anchor filtering, task compilation, prompt/schema exposure, status formatting, task-queue labels, and OpenAI structured follow promotion.






- Updated Korean heuristic coverage and the omni golden slice so nearby patrol requests now map to `follow_positioning/patrol_area` with a validated executor path.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest --tests dev.aicompanion.mod.dialogue.NluGoldenSetTest --tests dev.aicompanion.mod.dialogue.DynamicResponseGenerationAdapterTest --tests dev.aicompanion.mod.dialogue.CompanionStatusFormatterTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest`






  - `./gradlew.bat build`













## 2026-03-12 Guard-Area Runtime And Heuristic Recovery Milestone













- Added a real `GUARD_AREA` runtime path across directive persistence, action registry wiring, task compilation, status formatting, prompt/schema exposure, and OpenAI structured follow promotion.






- Restored `KoreanIntentHeuristics` after the damaged edit state and re-aligned it with the repo's current Korean normalizer/test corpus so movement, task-control, farming, gathering, trade, utility, crafting, portal-unsupported, and animal-runtime branches all route back to supported or explicitly unsupported paths.






- Fixed the `guard_area` structured-response regression fixture in `OpenAiDialogueModelClientRegressionTest` so the legacy `choices[].message.content` parser path stays covered.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.NluGoldenSetTest --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.DynamicResponseGenerationAdapterTest --tests dev.aicompanion.mod.dialogue.CompanionStatusFormatterTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest`






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest --tests dev.aicompanion.mod.dialogue.NaturalLanguageInterpreterTest`






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.SystemTaskControlGoldenSetTest`






  - `./gradlew.bat build`






 - Remaining movement-family runtime gaps are now `lead_way`, which stays explicitly unsupported instead of being silently treated as supported.






## 2026-03-12 Keep-Distance Structured Inference Milestone













- Extended `OpenAiDialogueModelClient` subaction inference so structured outputs that omit `subaction` but include `FOLLOW_PLAYER` plus `distance_policy` / `distance_blocks` still resolve to `follow_positioning/keep_distance`.






- Added regression coverage in `OpenAiDialogueModelClientRegressionTest` for canonical follow outputs that only carry spacing hints.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.DynamicResponseGenerationAdapterTest --tests dev.aicompanion.mod.dialogue.CompanionStatusFormatterTest`






  - `./gradlew.bat build`






- Note: one parallel `build` attempt again hit the existing repo-local Loom cache lock race and produced false missing-symbol errors; rerunning the same build sequentially succeeded.






## 2026-03-12 Keep-Distance Reply And Status Visibility Milestone













- Made user-visible runtime summaries distinguish `keep_distance` from generic follow.






- `DynamicResponseGenerationAdapter` now labels queued `FOLLOW_PLAYER` tasks with `distance_policy` / `distance_blocks` as `?꾧?????????????`.






- `CompanionStatusFormatter` now reports a concrete spacing objective when a follow-distance override is active, so status replies reflect the new behavior instead of generic follow wording.






- Added regression coverage in `DynamicResponseGenerationAdapterTest` and `CompanionStatusFormatterTest`.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.DynamicResponseGenerationAdapterTest --tests dev.aicompanion.mod.dialogue.CompanionStatusFormatterTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest --tests dev.aicompanion.mod.dialogue.NaturalLanguageInterpreterTest --tests dev.aicompanion.mod.dialogue.NluGoldenSetTest`






  - `./gradlew.bat build`






## 2026-03-12 Keep-Distance LLM Promotion Milestone













- Preserved `follow_positioning/keep_distance` through the structured OpenAI plan promotion path in `OpenAiDialogueModelClient` instead of collapsing all `FOLLOW_PLAYER` plans back to `follow_player`.






- Added regression coverage in `OpenAiDialogueModelClientTest` so `distance_policy` / `distance_blocks` follow plans keep the `keep_distance` subaction and slots after parsing.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest --tests dev.aicompanion.mod.dialogue.NaturalLanguageInterpreterTest --tests dev.aicompanion.mod.dialogue.NluGoldenSetTest`






  - `./gradlew.bat build`






- Note: one parallel `build` attempt hit the existing repo-local Loom cache lock race and produced false missing-symbol errors; rerunning the same build sequentially succeeded.






## 2026-03-12 Keep-Distance Follow Runtime Milestone













- Exposed `follow_positioning/keep_distance` as a real supported runtime path instead of an unsupported heuristic-only branch.






- Added a persistent follow-distance override to `CompanionBehaviorSettings` and `CompanionEntity`, wired through `ActionRegistry` so `FOLLOW_PLAYER` can carry `distance_policy` / `distance_blocks` slots into the actual follow goal.






- Updated Korean heuristics and the companion prompt so Korean requests like keeping some distance while following now stay on the supported follow path.






- Added regression coverage in `CompanionBehaviorSettingsTest`, `KoreanIntentHeuristicsRegressionTest`, `NaturalLanguageInterpreterTest`, and `NluGoldenSetTest`.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest --tests dev.aicompanion.mod.dialogue.NaturalLanguageInterpreterTest --tests dev.aicompanion.mod.dialogue.NluGoldenSetTest`






  - `./gradlew.bat build`






## 2026-03-12 In-Flight Reject Telemetry Milestone













- Added explicit LLM in-flight rejection telemetry to `LlmRuntimeDiagnostics`, including `last_inflight_reject` timestamp and cumulative `inflight_rejects` count.






- Wired the new metric into `AsyncDialogueOrchestrator`, `/aicompanion debug llm`, and companion-generated diagnostics replies so live tuning can distinguish slow model calls from overlapping-input suppression.






- Added `LlmRuntimeDiagnosticsTest` and updated diagnostics summary regression coverage to lock in the new telemetry fields.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.LlmRuntimeDiagnosticsTest --tests dev.aicompanion.mod.dialogue.DynamicResponseGenerationAdapterTest --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest --tests dev.aicompanion.mod.voice.VoiceRuntimeDiagnosticsTest`






  - `./gradlew.bat build`## 2026-03-12 Longer Conversation Heuristic Fallback Milestone













- Reduced rule-based fallback further in `NaturalLanguageInterpreter` by allowing confident heuristic `conversation_social` results to stay on the heuristic conversation path even when the message is longer than the old short-command threshold.






- This keeps long ordinary Korean small talk from collapsing into the minimal `fallback-freeform` rule-based path when the LLM request is unavailable, while still preserving the action-oriented widening added earlier.






- Updated `NaturalLanguageInterpreterTest` to lock in long combat, long task-control, and long conversation requests all staying on the richer heuristic path when the model path is unavailable.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.NaturalLanguageInterpreterTest --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest --tests dev.aicompanion.mod.dialogue.NluGoldenSetTest --tests dev.aicompanion.mod.dialogue.SystemTaskControlGoldenSetTest --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest`






  - `./gradlew.bat build`## 2026-03-12 In-Flight Request Dispatch Guard Milestone













- Fixed a concrete async runtime inefficiency in `AsyncDialogueOrchestrator`: overlapping requests are now rejected before a new `interpretAsync` HTTP dispatch is created when an active in-flight request already exists for the player.






- Added a second safety net for the rare race where a stale read misses a just-inserted in-flight future: the newly created future is immediately cancelled and removed if `putIfAbsent` still discovers an active existing request.






- Added `shouldRejectWhileInFlight(...)` regression coverage in `AsyncDialogueOrchestratorLatencyTest` so only active unfinished requests block a new dispatch.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest --tests dev.aicompanion.mod.voice.VoiceRuntimeDiagnosticsTest --tests dev.aicompanion.mod.network.VoiceNetworkingTest --tests dev.aicompanion.mod.dialogue.DynamicResponseGenerationAdapterTest`






  - `./gradlew.bat build`## 2026-03-12 Transcript Echo Gating And Route-First Milestone













- Reordered `VoiceNetworking` so transcript text is routed into the dialogue runtime before any optional transcript-echo chat message is sent back to the player.






- Added subtitle-aware transcript echo gating: transcript echoes are now shown only when subtitle replies are enabled, which removes unnecessary mid-path chat spam for `voice_only` mode and keeps `route_ms` closer to real action start.






- Added `VoiceNetworkingTest` to lock in the transcript-echo policy.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.network.VoiceNetworkingTest --tests dev.aicompanion.mod.voice.VoiceTranscriptDeduplicatorTest --tests dev.aicompanion.mod.voice.VoiceRuntimeDiagnosticsTest --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest --tests dev.aicompanion.mod.dialogue.DynamicResponseGenerationAdapterTest`






  - `./gradlew.bat build`## 2026-03-12 Diagnostics Reply Latency Parity Milestone













- Brought the spoken/text `REPORT_DIAGNOSTICS` reply up to parity with `/aicompanion debug llm` by adding the missing voice-path fields `route_ms`, `voice_total_ms`, and `dup_transcripts` to the companion-generated diagnostics summary.






- Refactored diagnostics string assembly in `DynamicResponseGenerationAdapter` into a shared helper so the regression can be tested directly without needing a full companion runtime fixture.






- Added `DynamicResponseGenerationAdapterTest` to lock in the expanded diagnostics summary format.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.DynamicResponseGenerationAdapterTest --tests dev.aicompanion.mod.voice.VoiceRuntimeDiagnosticsTest --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest --tests dev.aicompanion.mod.dialogue.DialogueIntentExecutorVoicePolicyTest`






  - `./gradlew.bat build`## 2026-03-12 Longer Actionable Heuristic Fallback Milestone













- Reduced unnecessary rule-based fallback in `NaturalLanguageInterpreter` by widening the heuristic-action handoff rule: when the LLM path is unavailable and heuristics already produced a concrete non-chat action, long natural-language requests no longer need to be extremely short to stay on the action path.






- This keeps long Korean requests like extended combat or task-control commands on the richer heuristic action path instead of collapsing to the minimal rule-based wait/follow/freeform fallback.






- Added `NaturalLanguageInterpreterTest` to lock in long combat/task-control requests staying on the heuristic action path, while ordinary small talk remains on the heuristic conversation path instead of escalating into a fake action.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.NaturalLanguageInterpreterTest --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest --tests dev.aicompanion.mod.dialogue.NluGoldenSetTest --tests dev.aicompanion.mod.dialogue.SystemTaskControlGoldenSetTest --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest`






  - `./gradlew.bat build`## 2026-03-12 In-Flight Ack Low-Latency Promotion Milestone













- Promoted the overlapping-request `already in flight` acknowledgement onto the same low-latency quick-ack path used by the normal async preview acknowledgement.






- This removes one remaining edge case where rapid repeated voice requests in `voice_only` mode could still get a slower acknowledgement path than the primary quick-ack flow.






- The in-flight acknowledgement now also records immediate-ack telemetry, so `ack_ms` continues to represent player-visible reaction time even under overlapping requests.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest --tests dev.aicompanion.mod.voice.VoiceRuntimeDiagnosticsTest --tests dev.aicompanion.mod.dialogue.DialogueIntentExecutorVoicePolicyTest --tests dev.aicompanion.mod.voice.RoutedVoiceSystemSpeechShorteningTest`






  - `./gradlew.bat build`## 2026-03-12 Voice-Only In-Flight Ack And Telemetry Visibility Milestone













- Unified async quick-ack routing in `AsyncDialogueOrchestrator` so both the normal immediate preview ack and the `already in flight` wait notice now use the same subtitle-or-voice channel policy.






- This fixes a remaining runtime gap where `voice_only` mode could lose the immediate preview fix but still fall back to a text-only in-flight message during overlapping requests.






- Restored live debug visibility for the full voice round-trip by expanding `/aicompanion debug llm` voice latency output to include `route_ms` and `voice_total_ms` alongside `ack_ms`, `stt_ms`, `tts_ms`, and duplicate transcript counts.






- Extended `AsyncDialogueOrchestratorLatencyTest` to lock in voice-only handling for the in-flight acknowledgement path.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest --tests dev.aicompanion.mod.voice.VoiceTranscriptDeduplicatorTest --tests dev.aicompanion.mod.voice.VoiceRuntimeDiagnosticsTest --tests dev.aicompanion.mod.dialogue.DialogueIntentExecutorVoicePolicyTest --tests dev.aicompanion.mod.voice.RoutedVoiceSystemSpeechShorteningTest --tests dev.aicompanion.mod.voice.OpenAiTextToSpeechProviderLowLatencyPolicyTest`






  - `./gradlew.bat build`## 2026-03-12 Voice-Only Immediate Ack Recovery Milestone













- Fixed a runtime UX gap where async immediate acknowledgements were subtitle-only, so `voice_only` reply policy silently lost the near-instant feedback path even though the user had explicitly requested voice replies.






- `AsyncDialogueOrchestrator` now routes immediate acknowledgement through low-latency voice when subtitles are disabled but voice replies remain enabled, while still preferring subtitle ack when subtitles are available.






- Extended `AsyncDialogueOrchestratorLatencyTest` to lock in the channel policy for subtitle-enabled and voice-only modes.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest --tests dev.aicompanion.mod.voice.VoiceTranscriptDeduplicatorTest --tests dev.aicompanion.mod.voice.VoiceRuntimeDiagnosticsTest --tests dev.aicompanion.mod.dialogue.DialogueIntentExecutorVoicePolicyTest --tests dev.aicompanion.mod.voice.RoutedVoiceSystemSpeechShorteningTest --tests dev.aicompanion.mod.voice.OpenAiTextToSpeechProviderLowLatencyPolicyTest`






  - `./gradlew.bat build`## 2026-03-12 Voice Transcript Deduplication Telemetry Milestone













- Added player-scoped duplicate transcript suppression in `VoiceNetworking` so the same sanitized voice transcript is not routed into STT/LLM/action execution again within a short `2s` cooldown window.






- Added `VoiceTranscriptDeduplicator` and regression coverage to normalize whitespace/case/punctuation before duplicate matching, so repeated `?????????` variants collapse into one runtime action.






- Extended `VoiceRuntimeDiagnostics` and `/aicompanion debug llm` with duplicate transcript telemetry (`dup_transcripts`, `last_suppressed`) so live runtime tuning can distinguish actual slow inference from repeated transcript spam.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.voice.VoiceTranscriptDeduplicatorTest --tests dev.aicompanion.mod.voice.VoiceRuntimeDiagnosticsTest --tests dev.aicompanion.mod.voice.VoiceTranscriptSanitizerTest --tests dev.aicompanion.mod.dialogue.CompanionInteractionRuntimeTest --tests dev.aicompanion.mod.dialogue.KoreanTextNormalizerTest --tests dev.aicompanion.mod.dialogue.DialogueIntentExecutorVoicePolicyTest --tests dev.aicompanion.mod.voice.RoutedVoiceSystemSpeechShorteningTest --tests dev.aicompanion.mod.voice.OpenAiTextToSpeechProviderLowLatencyPolicyTest --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest`






  - `./gradlew.bat build`## 2026-03-12 Korean Addressing And Normalization Recovery Milestone













- Rewrote `CompanionInteractionRuntime` companion-address detection into clean Korean/English matching so no-companion prompts and direct-address detection no longer depend on encoding-damaged literals.






- Restored `KoreanTextNormalizer` with explicit Korean spacing and colloquial normalization for phrases such as `??? ??, `?????`, `????, `???ル????????쀪퐨`, `?嶺뚮??, and `????濚욌꼬釉???.






- Added `CompanionInteractionRuntimeTest` and `KoreanTextNormalizerTest` to lock in Korean addressing detection and colloquial normalization behavior.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.CompanionInteractionRuntimeTest --tests dev.aicompanion.mod.dialogue.KoreanTextNormalizerTest --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest --tests dev.aicompanion.mod.dialogue.NluGoldenSetTest --tests dev.aicompanion.mod.dialogue.SystemTaskControlGoldenSetTest --tests dev.aicompanion.mod.dialogue.DialogueIntentExecutorVoicePolicyTest --tests dev.aicompanion.mod.voice.RoutedVoiceSystemSpeechShorteningTest`






  - `./gradlew.bat build`






## 2026-03-12 Intent-Aware Low-Latency Voice Routing Milestone













- Stopped treating all spoken replies as equally latency-sensitive. `DialogueIntentExecutor` now marks low-latency voice only for short actionable replies, while conversation-only replies keep voice without forcing the low-latency path.






- `RoutedVoiceSystem` now uses a tighter spoken budget for low-latency replies (`40` ideal / `56` hard) so actionable acknowledgements synthesize and play back faster than ordinary voice responses.






- Added regression coverage so actionable freeform combat replies stay low-latency while conversation-only chat does not, and so the low-latency speech budget remains stricter than the normal TTS budget.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.DialogueIntentExecutorVoicePolicyTest --tests dev.aicompanion.mod.voice.OpenAiTextToSpeechProviderLowLatencyPolicyTest --tests dev.aicompanion.mod.voice.RoutedVoiceSystemReplyDedupTest --tests dev.aicompanion.mod.voice.ServerVoicePlaybackAdapterTest --tests dev.aicompanion.mod.voice.RoutedVoiceSystemSpeechShorteningTest --tests dev.aicompanion.mod.voice.VoiceRuntimeDiagnosticsTest --tests dev.aicompanion.mod.dialogue.OpenAiRuntimeConfigTest --tests dev.aicompanion.mod.voice.VoiceRuntimeConfigTest --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiResponsesPayloadRegressionTest`






  - `./gradlew.bat build`## 2026-03-12 Adaptive Low-Latency TTS Skip Milestone













- Connected `VoiceReplyRequest.lowLatencyPreferred` to real runtime behavior in `OpenAiTextToSpeechProvider`.






- When recent voice telemetry shows slow TTS or a slow overall voice round-trip, low-latency voice replies now temporarily skip new TTS synthesis and fall back to subtitle-only delivery instead of piling more speech delay onto the interaction.






- This keeps voice-enabled UX responsive under degraded network/provider conditions while preserving the existing subtitle path.






- Added `OpenAiTextToSpeechProviderLowLatencyPolicyTest` to lock in the adaptive skip policy.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.voice.OpenAiTextToSpeechProviderLowLatencyPolicyTest --tests dev.aicompanion.mod.voice.RoutedVoiceSystemReplyDedupTest --tests dev.aicompanion.mod.voice.ServerVoicePlaybackAdapterTest --tests dev.aicompanion.mod.voice.RoutedVoiceSystemSpeechShorteningTest --tests dev.aicompanion.mod.dialogue.DialogueIntentExecutorVoicePolicyTest --tests dev.aicompanion.mod.voice.VoiceRuntimeDiagnosticsTest --tests dev.aicompanion.mod.dialogue.OpenAiRuntimeConfigTest --tests dev.aicompanion.mod.voice.VoiceRuntimeConfigTest --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiResponsesPayloadRegressionTest`






  - `./gradlew.bat build`






## 2026-03-12 Duplicate Voice Reply Suppression Milestone













- Added player-scoped duplicate voice reply suppression in `RoutedVoiceSystem` so the same short spoken reply is not re-synthesized repeatedly inside a short cooldown window.






- This reduces needless TTS churn during rapid-fire follow-up actions where the companion would otherwise keep speaking the same acknowledgement and building latency pressure.






- Rewrote the speech-shortening punctuation handling in `RoutedVoiceSystem` using encoding-safe Unicode escapes for full-width punctuation, keeping the TTS shortening path stable.






- Added `RoutedVoiceSystemReplyDedupTest` to lock in duplicate-reply suppression behavior.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.voice.RoutedVoiceSystemReplyDedupTest --tests dev.aicompanion.mod.voice.ServerVoicePlaybackAdapterTest --tests dev.aicompanion.mod.voice.RoutedVoiceSystemSpeechShorteningTest --tests dev.aicompanion.mod.dialogue.DialogueIntentExecutorVoicePolicyTest --tests dev.aicompanion.mod.voice.VoiceRuntimeDiagnosticsTest --tests dev.aicompanion.mod.dialogue.OpenAiRuntimeConfigTest --tests dev.aicompanion.mod.voice.VoiceRuntimeConfigTest --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiResponsesPayloadRegressionTest`






  - `./gradlew.bat build`






## 2026-03-12 Stale TTS Cancellation Milestone













- Added player-bound handle tracking to `GeneratedSpeechHandle` and `ServerVoicePlaybackAdapter` so new voice replies can cancel older in-flight TTS work for the same player instead of letting stale synthesis continue in the background.






- `ServerVoicePlaybackAdapter` now keeps only the latest active speech handle per player and refuses to send playback for handles that are no longer current.






- This reduces latency buildup when multiple replies are generated in quick succession, because superseded speech no longer competes for synthesis/playback time.






- Added `ServerVoicePlaybackAdapterTest` to lock in active-handle replacement and conditional clearing behavior.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.voice.ServerVoicePlaybackAdapterTest --tests dev.aicompanion.mod.voice.RoutedVoiceSystemSpeechShorteningTest --tests dev.aicompanion.mod.dialogue.DialogueIntentExecutorVoicePolicyTest --tests dev.aicompanion.mod.voice.VoiceRuntimeDiagnosticsTest --tests dev.aicompanion.mod.dialogue.OpenAiRuntimeConfigTest --tests dev.aicompanion.mod.voice.VoiceRuntimeConfigTest --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiResponsesPayloadRegressionTest`






  - `./gradlew.bat build`






## 2026-03-12 Speech Shortening Budget Milestone













- Tightened `RoutedVoiceSystem` speech shortening to target a smaller TTS budget (`72` ideal / `96` hard) so spoken replies stay short enough to reduce synthesis and playback delay.






- Fixed the old malformed punctuation handling in sentence-boundary detection and expanded it to recognize both ASCII and full-width sentence punctuation.






- Added clause-boundary fallback before hard truncation so long replies tend to stop at a more natural comma/colon break instead of an abrupt cut.






- Added `RoutedVoiceSystemSpeechShorteningTest` to lock in unchanged short replies, first-sentence preference for long replies, and whitespace fallback for punctuation-free text.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.voice.RoutedVoiceSystemSpeechShorteningTest --tests dev.aicompanion.mod.dialogue.DialogueIntentExecutorVoicePolicyTest --tests dev.aicompanion.mod.voice.VoiceRuntimeDiagnosticsTest --tests dev.aicompanion.mod.dialogue.OpenAiRuntimeConfigTest --tests dev.aicompanion.mod.voice.VoiceRuntimeConfigTest --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiResponsesPayloadRegressionTest`






  - `./gradlew.bat build`






## 2026-03-12 Read-Only Voice Gating Milestone













- Reduced avoidable voice latency by preventing default TTS playback for read-only reporting replies such as diagnostics, task-queue summaries, and observation/status reports.






- `DialogueIntentExecutor` now gates voice playback through `shouldQueueVoiceReply(...)`, keeping subtitles for all replies while reserving TTS primarily for actionable or conversational responses.






- This change is intended to shrink perceived voice delay by avoiding long synthesized readouts that do not improve control responsiveness.






- Added `DialogueIntentExecutorVoicePolicyTest` to lock in that diagnostics and observation-report replies stay subtitle-only while combat/actionable replies still use voice.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.DialogueIntentExecutorVoicePolicyTest --tests dev.aicompanion.mod.voice.VoiceRuntimeDiagnosticsTest --tests dev.aicompanion.mod.dialogue.OpenAiRuntimeConfigTest --tests dev.aicompanion.mod.voice.VoiceRuntimeConfigTest --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiResponsesPayloadRegressionTest`






  - `./gradlew.bat build`






## 2026-03-12 Voice End-to-End Metric Milestone













- Extended `VoiceRuntimeDiagnostics` so voice telemetry now includes `route_ms` (`audio -> transcript routed`) and `voice_total_ms` (`audio -> TTS completed`) in addition to the existing `voice_ack_ms`, `stt_ms`, and `tts_ms` metrics.






- This makes the in-game diagnostics output actionable for the original latency complaint: the player can now see whether the perceived delay is dominated by transcription, routing into dialogue, or final speech synthesis.






- Updated `VoiceRuntimeDiagnosticsTest` to lock in the new end-to-end metrics and reset behavior.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.voice.VoiceRuntimeDiagnosticsTest --tests dev.aicompanion.mod.dialogue.OpenAiRuntimeConfigTest --tests dev.aicompanion.mod.voice.VoiceRuntimeConfigTest --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiResponsesPayloadRegressionTest`






  - `./gradlew.bat build`






## 2026-03-12 Voice Diagnostics Regression Milestone













- Refactored `VoiceRuntimeDiagnostics` to expose a stable `summary()` and `timelineSummary()` API so debug output and task-control diagnostics replies share one source of truth for voice latency reporting.






- Added `VoiceRuntimeDiagnosticsTest` to lock in voice latency summary formatting, timeline reporting, and state reset behavior.






- Simplified `/aicompanion debug llm` voice output and runtime diagnostics replies to consume the shared summary API instead of duplicating string assembly logic in multiple places.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.voice.VoiceRuntimeDiagnosticsTest --tests dev.aicompanion.mod.dialogue.OpenAiRuntimeConfigTest --tests dev.aicompanion.mod.voice.VoiceRuntimeConfigTest --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiResponsesPayloadRegressionTest`






  - `./gradlew.bat build`






## 2026-03-12 Voice Latency Telemetry Milestone













- Added dedicated voice-path telemetry in `VoiceRuntimeDiagnostics` so the mod now records audio receipt, immediate audio acknowledgement, STT completion, transcript routing, TTS queue time, and TTS completion time separately from the dialogue LLM metrics.






- `VoiceNetworking` now sends an immediate in-game acknowledgement as soon as raw voice audio arrives, instead of waiting silently for STT to finish before the player sees any response.






- Moved raw audio transcription off the default common pool onto a dedicated `ai-companion-voice-io` executor to reduce latency spikes caused by unrelated async work sharing the common pool.






- Moved TTS synthesis onto a dedicated `ai-companion-tts` executor and wired queue/completion timing into diagnostics so TTS delay is visible separately from STT and LLM delay.






- Extended task-control diagnostics replies and `/aicompanion debug llm` output with `voice_ack_ms`, `stt_ms`, and `tts_ms` so live runtime tuning can now distinguish voice-path bottlenecks from LLM-path bottlenecks.






- Cleaned the player-facing voice-network status messages into stable Korean strings while preserving the existing transcript-routing behavior.






- Validation passed on 2026-03-12:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiRuntimeConfigTest --tests dev.aicompanion.mod.voice.VoiceRuntimeConfigTest --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiResponsesPayloadRegressionTest`






  - `./gradlew.bat build`






## 2026-03-11 Timeout Config Regression Milestone













- Added regression coverage for the new latency-budget configuration so dialogue and voice timeout overrides do not silently regress.






- `OpenAiRuntimeConfigTest` now locks in `openai.request_timeout_ms` override handling and default fallback to `8000ms` on invalid values.






- `VoiceRuntimeConfigTest` now locks in `openai.stt.timeout_ms` / `openai.tts.timeout_ms` override handling and default fallback to `12000ms` on invalid values.






- Tightened the tests so they validate timeout behavior without assuming control over externally configured API keys or base URLs, which may legitimately be present in the live development environment.






- Validation passed on 2026-03-11:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiRuntimeConfigTest --tests dev.aicompanion.mod.voice.VoiceRuntimeConfigTest --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiResponsesPayloadRegressionTest`






  - `./gradlew.bat build`






## 2026-03-11 Latency Budget Configuration Milestone













- Made the dialogue and voice runtime timeouts explicitly configurable instead of being fixed high constants in code.






- `OpenAiRuntimeConfig` now exposes `OPENAI_REQUEST_TIMEOUT_MS` / `openai.request_timeout_ms`, with a tighter default budget of `8000ms` for dialogue requests.






- `VoiceRuntimeConfig` now exposes `OPENAI_STT_TIMEOUT_MS` and `OPENAI_TTS_TIMEOUT_MS` (plus matching property keys), both defaulting to `12000ms` so slow providers fail faster instead of stalling the in-game voice path for an excessive amount of time.






- Wired the new timeout config through `OpenAiDialogueModelClient`, `OpenAiSpeechToTextProvider`, and `OpenAiTextToSpeechProvider` so live tuning can happen without code edits.






- While applying the timeout wiring, repaired an encoding-damaged combat-slot enrichment block in `OpenAiDialogueModelClient` so mixed Korean/English target recovery for `slime` / `hostile` stays syntactically valid.






- Validation passed on 2026-03-11:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiResponsesPayloadRegressionTest`






  - `./gradlew.bat build`






## 2026-03-11 Async Latency Instrumentation Milestone













- Tightened the async dialogue path to improve perceived responsiveness without replacing the LLM primary path: actionable preview intents can now send an immediate subtitle acknowledgement while the full model result is still in flight.






- Isolated acknowledgement eligibility so only actionable, mutating intents qualify; freeform chat, status/inventory reports, task-queue reports, and diagnostics reads do not produce speculative immediate replies.






- Replaced the garbled placeholder async messages with stable Korean player-facing acknowledgements for follow, wait, combat, gather, build, dig, inventory, and task-control mutations.






- Extended `LlmRuntimeDiagnostics` with `ack_ms`, `total_ms`, and non-model `overhead_ms` telemetry so live latency can be measured from the debug command and task-control diagnostics reply.






- Updated `/aicompanion debug llm` and runtime diagnostics replies to expose async dispatch/completion timestamps plus acknowledgement/model/total latency numbers for live tuning.






- Added regression coverage in `AsyncDialogueOrchestratorLatencyTest` so actionable preview intents keep their immediate acknowledgement behavior and freeform chat stays quiet.






- Validation passed on 2026-03-11:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.AsyncDialogueOrchestratorLatencyTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiResponsesPayloadRegressionTest`






  - `./gradlew.bat build`






## 2026-03-11 Runtime Latency Priority Update













- Promoted end-to-end dialogue/voice latency reduction to a top-priority blocker based on live runtime feedback: current voice transcript or chat-triggered response handling can take roughly 3-5 seconds, which is too slow for an embodied companion.






- Added explicit product requirement: player-visible reaction latency for voice/chat interpretation and reply dispatch should feel near-immediate, with aggressive reduction of avoidable delay in transcript routing, LLM call setup, response generation, and TTS/subtitle dispatch.






- This is now a primary follow-up track alongside live provider/runtime validation, not an optional polish item.






- Upcoming work should prioritize:






  - measuring where time is spent across transcript receive -> normalize -> interpret -> execute -> reply






  - reducing avoidable synchronous waits and redundant work in dialogue orchestration






  - making fast local/fallback acknowledgement possible when the full model path is slow






  - improving perceived latency for in-game voice interaction, not just raw test pass rate













## 2026-03-11 Slime Combat Runtime Fix Milestone













- Fixed a live combat runtime gap where targeted requests like `slime` could parse correctly but still never execute because `CombatController` only scanned `HostileEntity` targets.






- `CombatController` now treats slime mobs as valid combat threats in the same runtime target-selection, threat-detection, and crowd-pressure paths used for nearby hostile combat support.






- This keeps the existing typed-target filter logic intact while widening the actual executor-side scan to include slime entities that are hostile in practice but not covered by the old class-only scan.






- Added regression coverage in `CombatControllerTargetRegressionTest` so slime-class targets stay in the combat threat set.






- Validation passed on 2026-03-11:






  - `./gradlew.bat test --tests dev.aicompanion.mod.combat.CombatControllerTargetRegressionTest --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest`






  - `./gradlew.bat build`













## 2026-03-11 Task-Control Runtime Completion Milestone













- Added real standby runtime support for `despawn_or_standby`: `KoreanIntentHeuristics`, `DialogueStateUpdater`, `CompanionBrain`, `CompanionBehaviorSettings`, and `CompanionEntity` now let the companion enter a paused standby state that suppresses autonomous work until another active command resumes it.






- Added persisted reply-channel policy state in `CompanionBehaviorSettings` / `CompanionEntity` so spoken voice replies and subtitle chat replies can now be toggled independently and survive normal entity serialization.






- Wired `system_voice_task_control.voice_policy` into runtime execution: `KoreanIntentHeuristics` now parses `voice only`, `subtitle only`, and `voice + subtitle` requests into `SET_VOICE_POLICY` + `SET_SUBTITLE_POLICY`, `DialogueStateUpdater` applies the toggles immediately, and `DialogueIntentExecutor` now gates TTS playback and chat subtitles against the live policy flags.






- Extended `DynamicResponseGenerationAdapter`, `prompts/output_schema.json`, and `prompts/companion_system_prompt.txt` so the LLM/schema path can legally emit the new standby and voice-policy actions instead of drifting from runtime support.






- Added/updated regression coverage:






  - `CompanionBehaviorSettingsTest`






  - `KoreanIntentHeuristicsRegressionTest`






  - `SystemTaskControlGoldenSetTest`






  - `PromptSchemaTaskControlRegressionTest`






  - `SupportedCanonicalTaskCompilerTest`






- Validation passed on 2026-03-11:






  - `./gradlew.bat test --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest --tests dev.aicompanion.mod.dialogue.SystemTaskControlGoldenSetTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest`






  - `./gradlew.bat build`













## 2026-03-11 Task-Control LLM/Runtime Milestone













- Promoted `system_voice_task_control` from heuristic unsupported stubs into real runtime-supported task control for `show_task_queue`, `cancel_task`, `pause_resume`, and read-only `diagnostics`.






- `KoreanIntentHeuristics` now routes explicit Korean task-control phrases onto canonical actions instead of collapsing them into unsupported chat or unrelated families.






- `SupportedCanonicalTaskCompiler` and `DialogueStateUpdater` now recognize immediate task-control actions: `REPORT_TASK_QUEUE`, `REPORT_DIAGNOSTICS`, `CANCEL_TASK`, `PAUSE_TASK`, and `RESUME_TASK`.






- `DynamicResponseGenerationAdapter` now returns grounded queue summaries and diagnostics summaries using live task-queue state plus `LlmRuntimeDiagnostics` / planner telemetry.






- Updated `prompts/output_schema.json` and `prompts/companion_system_prompt.txt` so the OpenAI structured-output path can now legally emit the new task-control actions instead of being prompt/schema-misaligned with runtime support.






- Added/updated regression coverage:






  - `PlannerLoopRegressionTest`






  - `KoreanIntentHeuristicsRegressionTest`






  - `SystemTaskControlGoldenSetTest`






  - `SupportedCanonicalTaskCompilerTest`






  - `PromptSchemaTaskControlRegressionTest`






- Validation passed on 2026-03-11:






  - `./gradlew.bat test --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest --tests dev.aicompanion.mod.dialogue.SystemTaskControlGoldenSetTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest`






  - `./gradlew.bat build`






# STATUS.md













## 2026-03-11 Responses Compatibility Fallback Milestone













- Broadened `OpenAiDialogueModelClient` legacy-retry detection so `/responses` 400s caused by structured-output compatibility mismatches now fall back to `chat/completions` JSON mode instead of dying as generic empty failures.






- The retry classifier now handles not only `invalid_json_schema`, but also provider-side `unknown parameter: text.format`, `unsupported parameter: text.format`, and analogous `response_format` compatibility errors.






- Kept the retry scope bounded to structured-output compatibility signals; generic errors like rate limits still do not silently route through the legacy JSON fallback.






- Updated `OpenAiDialogueModelClientRegressionTest` to lock in the widened compatibility-trigger behavior.






- Validation passed on 2026-03-11:






  - `.\gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiResponsesPayloadRegressionTest`






  - `.\gradlew.bat build`













## 2026-03-11 Idle Close-Support Planner Milestone













- Removed the remaining `PlannerLoop` early-return that completely suppressed autonomous planning whenever autonomy was `CLOSE_SUPPORT` and the task queue was empty.






- This means close-support mode can now still attempt low-frequency planning/replanning when no owner/first-contact/combat-target blocker is active, instead of idling indefinitely behind a queue-empty gate.






- Added `PlannerLoopRegressionTest` to lock in that idle close-support mode still allows planner attempts.






- Validation passed on 2026-03-11:






  - `.\gradlew.bat test --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.ai.DangerAnalyzerTest`






  - `.\gradlew.bat compileJava`






  - `.\gradlew.bat build`






- Execution note:






  - a parallel `test` + `build` run briefly produced a false compile failure because both Gradle invocations contended on the same repo-local Loom cache lock. Re-running the same checks sequentially passed cleanly.













## 2026-03-11 Combat Target Runtime Milestone













- Added `requestedCombatTarget` to `CompanionBehaviorSettings` so combat requests can carry typed hostile targets through the runtime state instead of collapsing into generic `COMBAT_SUPPORT`.






- Wired `ActionRegistry.applyCombat(...)` to persist `entity_target` / `entity_filter` into `requestedCombatTarget`, and reset that state alongside the other per-action request slots.






- Persisted `requestedCombatTarget` through `CompanionEntity` NBT save/load so targeted combat requests survive normal entity serialization.






- Updated `CombatController` target selection to honor requested combat targets like `slime` while still treating blank or `hostile` requests as generic broad combat support.






- Added regression coverage for requested combat target storage and hostile-type matching:






  - `CompanionBehaviorSettingsTest`






  - `CombatControllerTargetRegressionTest`






- Validation passed on 2026-03-11:






  - `.\gradlew.bat test --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.combat.CombatControllerTargetRegressionTest --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest`






  - `.\gradlew.bat compileJava`






  - `.\gradlew.bat build`













## 2026-03-11 Combat Parse Recovery Milestone













- Added a combat-slot enrichment pass in `OpenAiDialogueModelClient` so structured responses that select `COMBAT_SUPPORT` but omit `entity_target` can still recover `slime` / `hostile` and nearby-scope hints from the original player utterance.






- The recovery path now also recognizes English `slime` in addition to Korean `?????, making regression tests and mixed-language prompts more stable.






- Rebuilt `OpenAiDialogueModelClientTest` into a stable UTF-8 regression set after the previous file had become encoding-corrupted; the new suite keeps core parser coverage for build, wait, combat promotion, inventory quantity, and equipment-slot preservation.






- Validation passed on 2026-03-11:






  - `.\gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.combat.CombatControllerTargetRegressionTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest`






  - `.\gradlew.bat build`













## 2026-03-11 Responses Payload Milestone













- Removed the legacy-style `response_format` field from the primary `/responses` dialogue request body and kept structured output enforcement on the official `text.format` path.






- Refactored the `/responses` request builder so the envelope is assembled from a dedicated helper, making the primary payload shape explicit and easier to regression-check.






- Kept the legacy `chat/completions` JSON fallback path intact for providers that still reject schema-constrained `/responses` calls.






- Added a test-only payload-envelope helper in `OpenAiDialogueModelClient` so future regressions can directly assert that `/responses` stays off the legacy `response_format` field.






- Added `OpenAiResponsesPayloadRegressionTest` to lock in the new payload contract: `/responses` must use `text.format` with the mirrored schema and must not send the legacy `response_format` field.






- Validation passed on 2026-03-11:






  - `.\gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiResponsesPayloadRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest`






  - `.\gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest`






  - `.\gradlew.bat compileJava`













## 2026-03-11 Documentation Milestone













- Added `AUTONOMOUS_LOOP.md` as the explicit operating contract for long-running autonomous execution in this repository.






- The loop policy now defines bounded autonomy rather than literal infinite execution: each cycle must end with audit, implementation, verification, and `STATUS.md` update.






- Added concrete stop conditions so autonomous sessions terminate on validated completion, explicit blockers, or cycle-budget exhaustion instead of drifting indefinitely.






- Preserved `STATUS.md` as the handoff source of truth; the new loop document explicitly requires updating this file after every major milestone.






- No gameplay/runtime capability claims changed in this milestone. This is a documentation-only control update.













## 2026-03-11 Autonomous Agent Roadmap













1. Expand `CompanionPerceptionSnapshot` with passive animals, villagers, dropped items, crop/farmland, container/workstation counts. `[done]`






2. Add nearest POI positions for crops, containers, workstations, hazards, and passive animals. `[done]`






3. Persist POI memory in `MemorySystem`. `[done]`






4. Persist per-action success/failure outcome stats in `MemorySystem`. `[done]`






5. Feed discovered POIs from `CompanionBrain` into long-term memory every tick. `[done]`






6. Add autonomous exploration directive and runtime controller. `[done]`






7. Upgrade autonomous decision logic from fixed priority branches to scored candidate selection. `[done]`






8. Add regroup scoring based on owner distance and autonomy mode. `[done]`






9. Add shelter-build scoring for dusk/night and low-safety states. `[done]`






10. Add farm-work scoring from nearby crop/farmland perception. `[done]`






11. Add exploration scoring biased by success history and POI sparsity. `[done]`






12. Add gather scoring biased by success history and survival state. `[done]`






13. Improve combat target scoring with owner-distance pressure and ranged/explosive penalties. `[done]`






14. Add combat disengage cooldown to avoid instant re-engage loops. `[done]`






15. Record combat success/failure into outcome memory. `[done]`






16. Add food-oriented gather path using nearby crop memory. `[done]`






17. Record gather success/failure into outcome memory. `[done]`






18. Expand player habit analysis with combat ratio and base-affinity signals. `[done]`






19. Surface richer perception and habit context to the OpenAI runtime payload. `[done]`






20. Add unit tests for POI/action-outcome memory persistence. `[done]`






21. Add unit tests for expanded habit-profile persistence and inference. `[done]`






22. Add explicit survival recovery controller using shelter memory. `[done]`






23. Record shelter POIs from finished builds for later recovery/planning. `[done]`






24. Reuse remembered farm POIs for planting and harvesting. `[done]`






25. Expose `EXPLORE_AREA` through heuristic parsing, canonical compilation, and schema. `[done]`






26. Persist planner diagnostics such as last autonomous decision and score. `[done]`






27. Introduce a shared danger analyzer for planner and survival systems. `[done]`






28. Add memory helper queries for nearest POI and family success-rate aggregation. `[done]`






29. Make exploration avoid immediately repeating the same target. `[done]`






30. Persist last danger score into behavior state for planner/reporting use. `[done]`






31. Add day/night shelter return bias that prefers remembered shelters over ad-hoc follow. `[done]`






32. Add exploration frontier memory so scouting can cover multiple sectors before repeating. `[done]`






33. Add autonomous gather handoff policy that chooses between owner, shelter, and nearby container. `[done]`






34. Add richer build-outcome learning so failed sites are deprioritized later. `[done]`






35. Add villager/workstation POI labels and typed trade-memory summaries. `[done]`






36. Add planner summary reporting into status dialogue replies. `[done]`






37. Add combat style adaptation from player habit profile. `[done]`






38. Add autonomous retreat destination scoring using shelter, owner, and open-safe-area choices. `[done]`






39. Add exploration request slot support for nearby goals like village, cave, forest, and resources. `[done]`






40. Validate targeted tests and full build after each major autonomy milestone. `[ongoing]`






41. Track exploration frontier sectors so scouting rotates through nearby directions. `[done]`






42. Add night-time shelter return bias even without immediate combat pressure. `[done]`






43. Record failed build-site areas and avoid them in later autonomous build selection. `[done]`






44. Add owner-base anchoring so exploration can orbit either player or remembered shelter. `[done]`






45. Add container storage heuristics that prefer shelter-adjacent storage for bulk resources. `[done]`






46. Add typed POI decay/refresh rules per category instead of one shared prune policy. `[done]`






47. Add autonomous crop-type preference from player farming history. `[done]`






48. Add autonomous animal-target preference from available breeding food memory. `[done]`






49. Add richer gather categories like logs, stone, coal, sand, dirt, food, and utility blocks. `[done]`






50. Add planner awareness of carried inventory pressure and free-capacity estimates. `[done]`






51. Add local danger-edge memory from repeated hazard encounters. `[done]`






52. Add safer retreat vector selection that avoids remembered hazard edges. `[done]`






53. Add combat stance adaptation when owner is nearby and healthy versus far and weak. `[done]`






54. Add exploration outcome memory for empty sectors to reduce wasted scouting. `[done]`






55. Add build-site preference memory for successful shelter zones. `[done]`






56. Add explicit task cool-down memory so failed autonomous loops back off cleanly. `[done]`






57. Add planner explanation string generation for status reports. `[done]`






58. Add dialogue-facing planner summary in `REPORT_STATUS`. `[done]`






59. Add support for nearby resource-focused explore slots in heuristics and OpenAI plans. `[done]`






60. Add nearby cave/forest/village search scaffolding with explicit partial-runtime reporting. `[done]`






61. Add passive observation memory for useful dropped items. `[done]`






62. Add auto-pickup consideration for nearby dropped items when safe. `[done]`






63. Add simple resource budget rules for rare materials during autonomous actions. `[done]`






64. Add shield/weapon preference during combat based on prior wins. `[done]`






65. Add learnable work-cycle pattern: gather -> store -> observe -> repeat. `[done]`






66. Add owner-distance-aware follow fallback after completed autonomous work. `[done]`






67. Add danger score smoothing to reduce jitter between competing directives. `[done]`






68. Add planner threshold tuning from autonomy level. `[done]`






69. Add hostile-type win/loss memory summaries. `[done]`






70. Add villager-offer observation memory and ranking summaries. `[done]`






71. Add workstation utilization memory for crafting/smelting routing. `[done]`






72. Add explicit failed-container memory when nearby storage is full or unreachable. `[done]`






73. Add build material scarcity scoring before autonomous shelter attempts. `[done]`






74. Add autonomous cancel/backoff when repeated build attempts fail. `[done]`






75. Add structured planner telemetry test coverage. `[done]`






76. Add explicit survival hunger bias using gathered food and farm memory. `[done]`






77. Add recovery preference for shelter over owner when owner is already in combat. `[done]`






78. Add owner-habit-driven exploration radius tuning. `[done]`






79. Add environment-aware shelter naming and POI labels. `[done]`






80. Add memory snapshots for last autonomous work cycle results. `[done]`






81. Add partial support for `prepare_farmland` clarification and missing-requirement reporting. `[done]`






82. Add partial support for `leash_and_move` as explicit unsupported runtime with concrete requirement output. `[done]`






83. Add partial support for trade offer ranking in dialogue replies. `[done]`






84. Add autop-run container deposit from exploration/gather completion. `[done]`






85. Add hostile crowd-pressure scoring to retreat decisions. `[done]`






86. Add dropped-item rescue behavior for valuable recent combat drops. `[done]`






87. Add remembered home-sector preference when player has settled base habits. `[done]`






88. Add planner mode differentiation for support, balanced, and independent autonomy. `[done]`






89. Add decision history ring buffer for debugging and future reporting. `[done]`






90. Add decision history serialization. `[done]`






91. Add prompt grounding for decision history and danger trends. `[done]`






92. Add combat confidence adaptation from hostile-type history. `[done]`






93. Add farming confidence adaptation from plant/harvest history. `[done]`






94. Add exploration confidence adaptation from empty-sector history. `[done]`






95. Add build confidence adaptation from bad-site history. `[done]`






96. Add inventory behavior adaptation from successful owner/container handoff history. `[done]`






97. Add broader autonomy-loop regression tests covering planner state transitions. `[done]`






98. Add dev command/report to inspect autonomous planner state in-game. `[done]`






99. Compress and refresh `STATUS.md` periodically as long-running handoff state. `[ongoing]`






100. Continue sequential subsystem expansion until a real blocking condition or full completion. `[ongoing]`













## 2026-03-11 Latest Milestone













- Narrow autonomy regression fix: AutonomousActivityController.tick(...) no longer hard-returns for CLOSE_SUPPORT; only owner missing, first-contact, active combat target, and decision-interval throttling still suppress low-frequency fallback replanning. Added focused regression assertions in DangerAnalyzerTest for this exact gate behavior.













- Refactored the fallback autonomy path so `AutonomousActivityController` no longer mutates directives as an out-of-band shortcut; it now emits single-step runtime tasks through `ActionRegistry -> CompanionTaskQueue`, keeping planner fallback on the same execution rail as the LLM/task-queue path.






- Relaxed the fallback autonomy gating that previously returned early whenever the companion was already in `FOLLOW_PLAYER` or carrying a pinned directive request, allowing low-frequency world-state replanning to continue during normal follow-oriented play instead of stalling.






- Expanded `PlannerLoop` task reconciliation so queue heads can now clear against real runtime state for follow/wait/observe/explore/combat/gather/build/dig actions in addition to the earlier inventory/crafting/farming/animal/trade/utility actions.






- Validation passed on 2026-03-11 after the fallback planner/task-queue integration:






  - `.\gradlew.bat compileJava`






  - `.\gradlew.bat test --tests dev.aicompanion.mod.task.CompanionTaskQueueTest --tests dev.aicompanion.mod.dialogue.AutonomyLoopRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest`






  - `.\gradlew.bat build`













- Refactored the command/runtime path toward `LLM -> ActionRegistry -> TaskQueue -> executor/controller` instead of direct heuristic-to-directive mutation.






- Added `DialogueManager` and dialogue-context retrieval so the interpreted dialogue path now carries recent command/reply/planner memory into the LLM-facing state instead of relying only on the raw player utterance.






- Added persisted `CompanionTaskQueue` and `DemonstrationStore` state on `CompanionEntity`, so queued plans and learned successful demonstrations now survive save/load.






- Added `ActionRegistry` as the shared canonical-action application layer for dialogue and planner paths, centralizing runtime-supported action -> directive/request translation.






- Added async `PlannerLoop` that attempts an OpenAI autonomous planning pass first and only falls back to the old scored `AutonomousActivityController` when the LLM path is unavailable or unactionable.






- Added `CompanionMemoryStore` reflection/demonstration wiring so completed queued assist tasks generate explicit reflection memory, and teach/learning mode now records reusable successful action patterns.






- Learned demonstrations are now reused at runtime as target defaults for gather/explore/craft/farm/animal actions when the LLM omits a target but prior successful demonstrations established one.






- `OpenAiDialogueModelClient` prompt payload now includes `task_queue` and `learned_demonstrations`, and the output schema now expects richer planning fields like `goal_summary`, `selected_actions`, `action_args`, `stop_conditions`, `replan_conditions`, and `need_confirmation`.






- Fallback dialogue logic was narrowed: `NaturalLanguageInterpreter` only accepts heuristic fallback for short explicit commands, and `RuleBasedDialogueInterpreter` was reduced to minimal emergency follow/wait coverage instead of broad intent routing.






- Added regression coverage for task-queue persistence/advancement and demonstration persistence/reuse:






  - `CompanionTaskQueueTest`






  - `DemonstrationStoreTest`






- Validation passed on 2026-03-11:






  - `.\gradlew.bat compileJava`






  - `.\gradlew.bat test --tests dev.aicompanion.mod.task.CompanionTaskQueueTest --tests dev.aicompanion.mod.learning.DemonstrationStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.dialogue.AutonomyLoopRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest`






  - `.\gradlew.bat build`













- Dev client manual validation was run with `runClient` using a repo-local `GRADLE_USER_HOME`, and the runtime itself boots successfully: Fabric client launch, integrated server load, companion summon, voice transcript routing, OpenAI calls, and `DIG_TERRAIN` block breaking all worked in-game.






- The most important remaining gap is no longer roadmap coverage but real in-game autonomy quality: short Korean commands and combat requests still misroute too often, and the autonomous loop is too aggressively gated to feel alive during normal play.






- Manual runtime findings to fix first next session:






  - `??????? correctly reached `DIG_TERRAIN` and broke real grass/dirt blocks.






  - `????????????????????? misparsed and fell into `FOLLOW_PLAYER`.






  - `????????????쏅챶留?┼?????????????????????????? produced a `CHAT({"target":"slime"})` plan instead of a real combat executor path.






  - `????????????쏅챶留?┼??????????? ????????????????????????? produced `COMBAT_SUPPORT({})` in the parsed plan but still left the final directive in a follow-oriented close-support state.






  - OpenAI `Responses API` is still returning `400`, so live dialogue is falling back to `chat/completions` JSON mode every time.






- The current autonomy loop exists but is effectively over-gated in `AutonomousActivityController.tick(...)`: it returns early on `CLOSE_SUPPORT`, current `FOLLOW_PLAYER`, pinned task state, active target, and normal command carry-over, so autonomous decisions rarely run during actual gameplay.






- Next session should prioritize player-visible fixes, not more telemetry:






  - remove or relax the hard early-return gates for `FOLLOW_PLAYER` and `CLOSE_SUPPORT`,






  - convert pinned-task locking into a softer/expiring bias instead of a planner kill-switch,






  - fix short-command Korean parsing regressions like `?????????????????????,






  - fix combat request canonicalization so nearby hostile/slime requests always land on a real combat runtime path,






  - diagnose and remove the `Responses API 400` structured-output failure instead of relying on legacy fallback,






  - then repeat `runClient` manual validation with the same concrete phrases before doing more autonomy tuning.






- Architectural lesson from runtime validation: too many hardcoded interpretation/fallback layers are still competing with the structured LLM path, and this is now the main source of misbehavior. The next improvement phase should simplify toward `LLM structured output -> canonical action -> executor`, with heuristics limited to explicit fallback/unsupported handling only.






- Planner telemetry now exposes explicit stability summaries like `focus=explore-cave, streak=2, switches=1`, turning recent autonomy history into a compact signal instead of only a flat trend string.






- `AutonomousActivityController` now uses continuity bias for the currently active directive, so viable gather/farm/explore/build loops are less likely to be abandoned immediately after a near-tied rescore.






- Hysteresis is now dynamic: if recent planner telemetry shows repeated switching with no short streak, the directive switch margin widens to damp autonomy thrash more aggressively.






- Exploration scoring now applies an extra local miss penalty from recent empty-sector failures in addition to the persisted target miss counts, reducing repeated scouting into recently dead nearby sectors.






- Gather scoring now penalizes autonomous collection more strongly when the inventory is already pressured and recent container failures suggest that carrying more items would likely stall the loop again.






- Build and farming scoring now also react to recent family-specific failures, so repeated bad build/farm attempts cool themselves off before the planner keeps forcing the same loop.






- `MemorySystem` now summarizes target-level exploration, resource-level gathering, and crop-level farming trends in compact forms like `cave=2S/1F`, `wood=3S/1F`, and `wheat=2S/0F`.






- Status replies now surface planner stability together with exploration/gather/farming trend summaries, giving `REPORT_STATUS` a short multi-cycle explanation of what the autonomy loop has recently been good or bad at.






- OpenAI `behavior_state` now includes `planner_stability_summary`, `exploration_trend_summary`, `gather_trend_summary`, and `farming_trend_summary`, improving LLM grounding for long-running autonomy tuning without widening runtime claims.






- `/aicompanion status` now prints planner stability plus explore/gather/farm trend summaries, and regression tests were expanded to lock those new memory, status, and prompt-grounding paths in place.






- Added directive hysteresis in `AutonomousActivityController` so the planner keeps the current viable directive unless a competing candidate wins by a meaningful margin, reducing autonomous thrash between near-tied scores.






- Exploration target selection now skips nearby target families that have already accumulated repeated local misses, making `village` / `forest` / `cave` / `wood` scouting loops less likely to hammer the same dead-end target.






- Autonomous farm scoring now uses crop-specific confidence from remembered plant/harvest outcomes instead of one generic farm success bias, keeping farming loops more coherent with actual crop history.






- `MemorySystem` now summarizes recent planner trends like `explore-cavex2, gather-woodx1`, giving both telemetry and prompt grounding a compact view of multi-cycle autonomy behavior instead of only the last decision.






- `MemorySystem` now exposes recent actionable failure summaries from `ACTION_OUTCOME` events, so reporting and prompt grounding can surface the latest local blocker instead of only generic success-rate aggregates.






- Planner telemetry is now surfaced in status replies as both a recent planner trend and a recent failure summary, improving explainability beyond the single latest directive/reason line.






- OpenAI `behavior_state` now includes `planner_trend_summary` and `recent_failure_summary`, extending prompt grounding from one-step planner snapshots to short recent autonomy history.






- OpenAI memory snapshots now also carry planner telemetry observations, so the dialogue/runtime layer can recover recent selected directives and candidate comparisons from memory events instead of only transient behavior fields.






- Added regression coverage for planner trend summaries and recent failure summaries across `MemorySystemTest`, `CompanionStatusFormatterTest`, and `OpenAiDialogueModelClientRegressionTest`.






- Validation now runs successfully under a repo-local `GRADLE_USER_HOME`, avoiding the sandboxed default wrapper-lock path while keeping the actual build/test workflow unchanged.






- Planner selection telemetry is now also written into the long-term memory event stream as `Planner selected: ...`, so recent autonomous choices, reasons, comparisons, and top candidates can be recovered from memory snapshots and prompt grounding instead of only transient behavior fields.






- Planner telemetry now also stores a compact top-3 candidate snapshot like `explore-cave=4.25 | gather-wood=3.10 | observe=2.00`, giving debug/status/prompt layers a clearer picture of the nearby alternatives the autonomy loop considered.






- That candidate snapshot is now persisted through entity NBT and surfaced alongside the chosen reason/comparison in status replies, debug output, and OpenAI `behavior_state`.






- Planner telemetry now persists not only the chosen action reason but also a simple comparison string like `picked explore-cave(4.25) over gather-wood(3.10)`, so the autonomy loop can report what it chose against the nearest alternative.






- That comparison summary now survives save/load, appears in status/debug reporting, and is included in OpenAI `behavior_state` payloads together with the existing focus and reason fields.






- Planner decisions now persist a structured human-readable reason string such as `target=cave, confidence=..., score=...` or `resource=wood, gather_confidence=...`, and that explanation survives save/load through `CompanionBehaviorSettings` and `CompanionEntity` NBT.






- Status replies, debug commands, and OpenAI `behavior_state` payloads now all expose `lastAutonomousDecisionReason`, so the autonomy loop has one shared explanation path instead of separate ad-hoc summaries.






- OpenAI `behavior_state` payload now carries the same planner focus summary used by in-game status replies, exposing target-family confidence like cave scouting, wood gathering, or wheat farming to the dialogue runtime in a structured way.






- Added stable helper-backed regression coverage for that payload path, so exploration-focus context is now locked across status formatting, behavior-state serialization for prompts, and memory-derived confidence math.






- `CompanionStatusFormatter` and `DynamicResponseGenerationAdapter` were cleaned back to stable UTF-8 Korean-first status generation, and status replies now include planner focus details such as exploration target confidence, gather confidence, or crop-specific farm confidence instead of only the raw directive.






- `/aicompanion status` debug output now surfaces the same autonomy-focus summary used in dialogue replies, so in-game inspection can show which target family the planner currently trusts and why.






- Autonomous exploration planning now chooses a concrete nearby target family such as `village`, `forest`, `cave`, or `wood` instead of always issuing a generic `explore-area`, and that target is persisted into `requested_exploration_target` when the planner selects an explore directive.






- `MemorySystem` now exposes target-specific exploration confidence and miss counts derived from `explore_target_*_found` / `explore_target_*_empty` histories, so the planner can reuse real nearby scout outcomes instead of only a single global explore success rate.






- OpenAI prompt grounding now includes recent exploration summaries inside the memory snapshot, giving the dialogue/runtime layer visibility into what nearby scouting recently found or failed to find without claiming any long-range search capability.






- Added `AutonomyLoopRegressionTest` and expanded canonical compiler coverage so structured-response explore/status intents, unsupported clarification-only farming intents, and supported-plan fallback selection are now locked down across the parser -> intent -> compiler transition path.






- Unsupported clarification branches like `prepare_farmland` are now explicitly regression-tested to stay out of runtime directive compilation, reducing the risk of the autonomy loop accidentally promoting chat-only limitations into fake executable tasks.






- Exploration runtime now records typed nearby-scout outcomes like `explore_target_cave_found` / `explore_target_forest_empty` and writes explicit observation summaries about what the companion actually scouted nearby, closing the remaining partial-runtime reporting gap for local cave/forest/village/resource search.






- Status replies now surface the latest exploration result alongside existing planner, danger, shelter, container, and trade memory, so `REPORT_STATUS` can explain nearby scouting progress instead of only exposing the requested exploration target.






- Rare-material preservation is now centralized in `InventoryController` as a reusable budget rule, and autonomous gather scoring plus runtime harvest interruption both use the same low-value-bulk penalty instead of duplicating ad-hoc logic.






- Added regression coverage for recent exploration-observation summaries and planner-facing status formatting that includes typed nearby scout results, broadening the autonomy-loop safety net without claiming a full world-simulation planner harness.






- Autonomous farming now selects a concrete preferred crop target instead of a generic `nearby_crops` placeholder, combining remembered per-crop plant/harvest success with currently carried plantable inventory so farm work loops stay coherent across planning and runtime.






- Gather classification now treats nearby `utility` blocks as a first-class resource family end-to-end, and successful harvests can immediately queue nearby container storage when inventory pressure or rare-material preservation makes continued carrying undesirable.






- Added parser regression coverage for `utility` gather requests alongside the earlier exploration-target and farmland-clarification cases, keeping the cleaned Korean heuristic parser grounded to real nearby executor families.






- Rebuilt `KoreanIntentHeuristics` into a clean, registry-style Korean-first parser so nearby supported actions, explicit unsupported branches, and clarification-only farming cases are no longer hidden behind the previous mojibake-heavy implementation.






- Nearby exploration requests now preserve typed `search_target` slots for `village`, `cave`, `forest`, and nearby resource families like `wood`, `coal`, `stone`, `dirt`, and `sand`, closing the remaining local exploration-slot gap in both heuristics and structured-response parsing.






- `prepare_farmland` is now an explicit `farming_crops` clarification path with concrete limitation text instead of being misclassified as generic building, so the companion stops pretending it can create fresh farmland when only planting/harvesting runtimes exist.






- Added fresh dialogue regression coverage for exploration target extraction, farmland clarification, explicit unsupported animal movement, nearby trade inspection, and OpenAI structured-response parsing of both exploration slots and clarification metadata.






- Batched another 15-step autonomy patch around survival, combat, gather/storage, work-cycle learning, and regression coverage without widening any runtime claim beyond validated nearby executors.






- Inventory handoff selection now learns from remembered owner-vs-container success history, and inventory assist writes explicit owner/container outcome stats plus `failed_container` POIs when nearby storage is stale, full, or unreachable.






- Gather flow now stamps stable work-cycle summaries across gather, pickup, owner handoff, and nearby container storage; a narrow nearby `utility` resource family was also added for crafting tables, furnaces, chests, and barrels.






- Survival recovery now scores shelter, safe-area, farm, and owner fallback targets together, preferring shelters more strongly when the owner is already under combat pressure and avoiding one fixed retreat branch.






- Combat scoring now reacts to hostile crowd pressure, typed hostile win/loss confidence, and simple shield/weapon equipment bias so retreat and close-range pacing use learned combat context instead of one static rule.






- Autonomous planner scoring now incorporates farm/build/explore confidence from remembered outcomes, penalizes nearby bad build sites, and can detect `utility` as a local gather target family.






- Build completion/failure now writes biome-aware shelter labels, reuses better post-build follow-vs-observe fallbacks, and keeps successful shelter zones distinct from failed sites.






- Failure backoff is broader across farming, crafting, trade, animal assist, gather, and inventory store/retrieve loops, reducing autonomous retry thrash after missing stations or bad nearby targets.






- Dynamic status generation now appends ranked nearby trade observations when available, and new dialogue regression tests lock in the explicit unsupported `leash_and_move` path plus nearby trade inspection coverage.






- Memory regression coverage now checks separated owner/container handoff outcome histories, keeping the autonomy loop grounded in persisted storage success bias.






- Added planner-facing status and inventory reply generation so `REPORT_STATUS` and `REPORT_INVENTORY` can summarize current directive, danger, remembered anchors, and tracked carried-resource state instead of returning empty filler.






- Added decision-history ring buffering and serialization in `CompanionBehaviorSettings` / `CompanionEntity`, and surfaced decision history plus inventory summaries into the OpenAI behavior payload for better planner grounding.






- Added typed POI labels for remembered containers/workstations, merchant POI memory, typed trade observation summaries, and richer debug command output for planner inspection in-game.






- Exploration can now orbit a remembered shelter as a home anchor instead of only the player, and bulk resource storage now prefers shelter-adjacent containers before generic handoff routes.






- POI pruning now keeps shelters, farms, containers, workstations, merchants, and empty-sector markers with different retention weights instead of one flat policy.






- Exploration now records empty sectors and skips recently unproductive frontier targets, reducing repeated scouting into dead nearby space.






- Combat target scoring and pursuit speed now adapt to the owner's condition and the observed player combat habit profile instead of using one fixed stance.






- Exploration runtime now accepts a remembered `requested_exploration_target` hint and can bias nearby scouting toward village-like, cave-like, forest/log-rich, or resource-specific sectors without claiming long-range search success.






- Perception now tracks the nearest dropped item anchor, brain memory records dropped-item POIs, and the gather loop can opportunistically recover nearby safe drops.






- Gather failure now writes persisted action cooldowns so repeated autonomous gather misses back off instead of thrashing every decision cycle.






- Survival recovery now uses remembered hazard-edge POIs to bias retreat vectors away from known danger and prefers shelter recovery more strongly when the owner is already under pressure.






- Planner scoring now accounts for estimated carried-capacity pressure, so autonomous exploration, farming, and bulk gathering back off earlier when the companion is already loaded.






- Inventory heuristics now treat rare carried materials as a preservation budget and favor storing or owner handoff before low-value bulk gathering consumes the remaining space.






- Combat memory now records typed hostile outcomes like `combat_zombie` / `combat_skeleton`, exposes hostile-type win-loss summaries, and feeds that history back into target scoring and attack pacing.






- Nearby storage failures now leave `failed_container` POIs behind so the gather loop can avoid recently full or stale containers instead of retrying the same bad handoff immediately.






- Trade observation now records both raw nearby offers and a lightweight ranked offer summary so merchant memory can be reused later without pretending a full trading UI flow exists.






- Crafting and smelting now reuse remembered workstation POIs when available and write explicit workstation success/failure outcomes for later routing bias.






- Several task controllers now fall back to `OBSERVE_WORLD` when the owner is already nearby instead of always snapping back to `FOLLOW_PLAYER` after every completed assist task.






- Exploration completion can now hand off directly into nearby container storage when the companion is carrying items and a remembered container is available, reducing idle loops after scouting.






- Planner danger now uses smoothed scores instead of raw frame-to-frame spikes, and autonomy mode now changes the decision threshold so balanced and independent modes diverge more cleanly.






- Exploration radius now adapts to observed owner exploration/base-settling habits, and remembered shelters are preferred as a home sector more aggressively when the owner behaves like they have settled a base.






- Survival recovery now biases hungry companions toward remembered shelter/farm areas, using farm success memory as a lightweight food-recovery hint instead of treating danger recovery as combat-only.






- Autonomous building now checks for nearby wood/stone supply before starting, remembers successful shelter zones as `good_build_site`, and backs off with a cooldown after repeated failed site/material attempts.






- Farming now records typed crop outcomes and uses them to choose a default crop target when autonomous farm work is requested without a specific crop.






- Animal assist now prefers species that match carried breeding food and records typed animal feed/breed outcomes for later autonomous targeting.






- OpenAI behavior payload now includes nearby resource explore targets and a persisted last work-cycle summary for better autonomy-loop grounding.






- Added persisted `lastWorkCycleSummary` state so recent autonomous work results survive saves and can be surfaced back into future planning.






- Gather/inventory handoff now uses observed success rates for owner-vs-container decisions, so the autonomy loop can favor the handoff route that has been working better nearby instead of one fixed policy.






- Inventory assist now records owner/container handoff outcomes and remembers failed nearby containers directly, allowing later storage routing to skip recently stale or full spots.






- Combat retreat now reacts to hostile crowd pressure, and typed hostile win/loss history now influences both confidence and shield/weapon bias during close combat pacing.






- Build completion now records biome-aware shelter labels like `sandstone shelter` or `spruce winter shelter`, and successful shelter zones are reused as preferred future build sites.






- Recent work-cycle summaries are now updated across gather, inventory, build, farm, and animal controllers, and the planner uses those summaries to bias the loop toward gather -> store -> observe -> repeat instead of disconnected one-off picks.






- Task completion fallbacks are now more consistently owner-distance-aware across build, farm, animal, crafting, trade, and inventory assists.






- Status replies can now surface ranked merchant observations through the dynamic response adapter instead of only repeating the raw last trade check.






- Added lightweight planner telemetry coverage around persisted work-cycle state together with the existing status/memory regression checks.






- Survival recovery now scores shelter, safe-area, and hunger/farm fallback targets instead of picking one fixed branch, completing the retreat-destination logic around remembered hazards and owner combat pressure.






- Failure backoff is now broader: crafting, trade, farming, animal assist, inventory store/retrieve, and gather all write explicit cooldowns after repeated misses or missing nearby stations.






- Gather runtime now has a narrow `utility` resource family for nearby crafting tables, furnaces, chests, and barrels, keeping the action local and survival-grounded.






- Work-cycle summaries are now updated on gather, store, pickup, build, farm, and animal completion/failure paths and persisted as a stable memory snapshot for later planner reuse.






- Farming, exploration, and shelter-build scoring now adapt to their own histories: farm success raises autonomous farm preference, repeated empty scouting reduces explore confidence, and nearby bad-build-site memory lowers shelter-build confidence.






- Dropped-item rescue behavior now always stamps work-cycle state and recent-combat valuable drops keep their recovery bias through the gather loop.






- Added `SurvivalController` for automatic recovery movement toward remembered shelters or the owner under danger/low-health pressure.






- Build completion now records `shelter` POIs and build success/failure outcomes for later survival and exploration use.






- Farming now reuses remembered farm POIs, records plant/harvest outcomes, and contributes stronger long-term resource memory.






- Dialogue/runtime wiring now exposes `EXPLORE_AREA` through heuristics, canonical task compilation, state updates, and output schema.






- Planner diagnostics are now persisted in behavior state via `last_autonomous_decision` and `last_autonomous_decision_score`.






- Added a shared `DangerAnalyzer`, persisted `lastDangerScore`, nearest-POI helper queries, and family success-rate aggregation for planner reuse.






- Exploration now avoids immediately repeating the previous scout target and danger analysis is shared between survival and planning layers.






- Gathered resources can now be auto-stored in remembered nearby containers instead of only forcing owner delivery once inventory pressure rises.






- Added exploration frontier rotation, night-time shelter return bias, and failed build-site avoidance memory.






- Expanded perception to track passive mobs, villagers, dropped items, crop/farmland density, nearby containers/workstations, and nearest useful world anchors.






- Added persistent POI memory and action outcome statistics for exploration, gathering, and combat.






- Added `EXPLORE_AREA` autonomous runtime with nearby scouting targets chosen from remembered POIs or generated perimeter points.






- Reworked `AutonomousActivityController` to score combat, regroup, terrain cleanup, shelter building, farming, exploration, and gathering instead of using a single hardcoded branch chain.






- Improved combat behavior with disengage cooldowns, owner-pressure-aware target scoring, and action outcome recording.






- Extended gathering with crop/food targeting, farm-memory reuse, and action outcome recording.






- Expanded habit analysis with combat confidence and base-affinity signals, and surfaced richer perception/memory context to the OpenAI runtime payload.






- Validation passed on 2026-03-11:






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-user-home'; .\gradlew.bat test --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.dialogue.CompanionStatusFormatterTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest`






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-user-home'; .\gradlew.bat build`






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-user-home'; .\gradlew.bat test --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.dialogue.CompanionStatusFormatterTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest`






  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-user-home'; .\gradlew.bat build`






  - `.\gradlew.bat test --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest`






  - `.\gradlew.bat build`






  - `.\gradlew.bat test --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.dialogue.CompanionStatusFormatterTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest`






  - `.\gradlew.bat build`






  - `.\gradlew.bat test --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.dialogue.CompanionStatusFormatterTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest`






  - `.\gradlew.bat build`






  - `.\gradlew.bat test --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.dialogue.CompanionStatusFormatterTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest`






  - `.\gradlew.bat build`






  - `.\gradlew.bat test --tests dev.aicompanion.mod.dialogue.CompanionStatusFormatterTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.memory.MemorySystemTest`






  - `.\gradlew.bat build`






  - `.\gradlew.bat test --tests dev.aicompanion.mod.dialogue.CompanionStatusFormatterTest --tests dev.aicompanion.mod.memory.MemorySystemTest`






  - `.\gradlew.bat build`






  - `.\gradlew.bat test --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.dialogue.AutonomyLoopRegressionTest --tests dev.aicompanion.mod.dialogue.CompanionStatusFormatterTest`






  - `.\gradlew.bat build`






  - `.\gradlew.bat test --tests dev.aicompanion.mod.dialogue.AutonomyLoopRegressionTest --tests dev.aicompanion.mod.dialogue.SupportedCanonicalTaskCompilerTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.dialogue.CompanionStatusFormatterTest`






  - `.\gradlew.bat build`






  - `.\gradlew.bat test --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.dialogue.CompanionStatusFormatterTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest`






  - `.\gradlew.bat build`






  - `.\gradlew.bat test --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.memory.MemorySystemTest`






  - `.\gradlew.bat test --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientRegressionTest --tests dev.aicompanion.mod.memory.MemorySystemTest`






  - `.\gradlew.bat test --tests dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.dialogue.CompanionStatusFormatterTest`






  - `.\gradlew.bat test --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.MemorySystemCombatSummaryTest`






  - `.\gradlew.bat test --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.MemorySystemCombatSummaryTest`






  - `.\gradlew.bat test --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.MemorySystemCombatSummaryTest`






  - `.\gradlew.bat test --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.MemorySystemCombatSummaryTest --tests dev.aicompanion.mod.dialogue.CompanionStatusFormatterTest`






  - `.\gradlew.bat test --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.memory.MemorySystemCombatSummaryTest --tests dev.aicompanion.mod.dialogue.CompanionStatusFormatterTest`






  - `.\gradlew.bat test --tests dev.aicompanion.mod.dialogue.CompanionStatusFormatterTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.behavior.CompanionBehaviorSettingsTest`






  - `.\gradlew.bat test --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.ai.DangerAnalyzerTest --tests dev.aicompanion.mod.dialogue.CompanionStatusFormatterTest`






  - `.\gradlew.bat build`






  - `.\gradlew.bat test --tests dev.aicompanion.mod.memory.* --tests dev.aicompanion.mod.dialogue.*`






  - `.\gradlew.bat compileJava`






  - `.\gradlew.bat build`






  - `.\gradlew.bat build`













## 2026-03-11 Previous Milestone













- Added real `animals_husbandry` runtime coverage for `shear_sheep` and `milk_cow`.






- Added a narrow `villagers_trade / open_trade` runtime that navigates to a nearby merchant and inspects current offers instead of pretending a UI/session exists.






- Added a narrow `redstone_utility / toggle_block` runtime for nearby toggleable blocks.






- Added optional `replant_after_harvest` farming metadata and runtime replanting when carried seeds/crops are available.






- Updated heuristic parsing, OpenAI prompt/schema/action mapping, and dialogue tests for the new supported runtime actions.






- Validation passed on 2026-03-11:






  - `.\gradlew.bat test --tests dev.aicompanion.mod.dialogue.*`






  - `.\gradlew.bat build`













## ????????????????????????






??????????????????????????????????????"GPT ???????????? ?????????????????????????????????????????????????????????????????????????????????????????????????????????????????????????????????????????붾굝?????筌뤾???????????紐꾧????????????????






???????????袁⑸즴筌????????????????ル???????????????? ??????????????????????????????













- ?????????????????????????????????饔낅?????紐껊???????????????????????? ?????????????????????????????????????????????????????????????????????????????????????????쏅챶留?┼????????????????????????????






- `chat/voice -> interpreter -> intent -> executor -> controller` ??????????????????????brain ??????饔낅?????紐껊?????????????????????黎앸????沃섃??????????????????????????






- ??????????????????????????ル??????UX????????????????????????????






- follow/build/gather/dig/combat ???????????????????????????????????????? ???????????붾굝??????????






- ??????????????? ???????????????????family??`unsupported` ?????`clarification`??????????????????????????????????????













## ???????????袁⑸즴筌????????????????ル?????????????????????????????






???????????袁⑸즴筌????????????????ル???????????????????????????????????饔낅?????紐껊??????????????













- `DialogueChatRouter` / `RoutedVoiceSystem`






- `CompanionInteractionRuntime`






- `OpenAiDialogueModelClient` ?????`KoreanIntentHeuristics`






- `DialogueIntent`






- `DialogueIntentExecutor`






- `DialogueStateUpdater`






- `CompanionBehaviorSettings`






- `CompanionBrain`






- ?????????????controller













???????????袁⑸즴筌????????????????ル????????????????













- intent ?????? [DialogueIntent.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/dialogue/DialogueIntent.java)






- ??????????????????????쏅챶留?┼?????????????筌롈?젔??????????? [DialogueStateUpdater.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/dialogue/DialogueStateUpdater.java)






- brain: [CompanionBrain.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java)






- ???????????????뺤???????????????? [CompanionBehaviorSettings.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/behavior/CompanionBehaviorSettings.java)






- ??????????????????????????????????????????? [CompanionEntity.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/entity/CompanionEntity.java)






- OpenAI ????? [OpenAiDialogueModelClient.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/dialogue/OpenAiDialogueModelClient.java)






- ??????????????????????????ル?????????????????????얘??????????? [KoreanIntentHeuristics.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java)






- ???????????袁⑸즴筌????????????????ル??????????????????????????? [companion_system_prompt.txt](/C:/ai-companion-mod/ai_companion_codex_bundle/prompts/companion_system_prompt.txt)






- ????????????????????????????????????????? [output_schema.json](/C:/ai-companion-mod/ai_companion_codex_bundle/prompts/output_schema.json)













## ???????????????????????????????






?????????????













- `follow_positioning`






  - `follow_player`






  - `hold_position`






- `observation_reporting`






  - `observe_and_learn`






  - `status_report`






  - `inventory_report`






- `protection_combat`






  - ????????`COMBAT_SUPPORT`






- `gathering_resources`






  - `gather_resource`






  - `bring_to_player`






- `building_placing`






  - `build_structure`






- `mining_digging`






  - ????????`DIG_TERRAIN` ??????饔낅?????紐껊??????????????  - flatten/clear ??????????????????????????????????????????






???????????????????????????????













- `inventory_storage / give_item_to_player`






- `inventory_storage / take_item_from_player`






- `inventory_storage / store_items`






- `inventory_storage / retrieve_items`






- `inventory_storage / equip_item`






- `inventory_storage / drop_items`






- `inventory_storage / sort_inventory`













?????????????????????????????????????????????













- `item_count`






  - `give_item_to_player`






  - `take_item_from_player`






  - `store_items`






  - `retrieve_items`






  - `drop_items`






- `container_type`






  - `store_items`






  - `retrieve_items`






  - ???????????袁⑸즴筌????????????????ル????`chest`, `barrel`






- `equipment_slot`






  - `equip_item`






  - ???????????袁⑸즴筌????????????????ル????`head`, `chest`, `legs`, `feet`, `offhand`, `mainhand` ?????????????????????????????????????????






??????????????????????????????????????????













- `crafting_processing / smelt_or_cook`






  - nearby furnace-like block??- `crafting_processing / craft_recipe`






  - nearby crafting table??  - ???????????袁⑸즴筌????????????????ル????whitelist:






    - `torch`






    - `chest`






    - `bread`






    - `stick`






    - `ladder`






    - `planks`






    - `crafting_table`






    - `fence`






    - `slab`













????????????????????????????













- `farming_crops / plant_crops`






- `farming_crops / harvest_ripe`






- ???????????袁⑸즴筌????????????????ル?????????????????????????






  - `wheat`






  - `carrot`






  - `potato`






  - `beetroot`






- ????????






  - nearby farmland / nearby ripe crop??  - ?????????? farmland ???????????筌???????????????????? ?????????????? ?????????????????筌띯????????????????????






?????????













- `animals_husbandry / feed_animals`






- `animals_husbandry / breed_animals`






- ???????????袁⑸즴筌????????????????ル????????????붾굝?????筌뤾?????????????????????????????????????????????unsupported:






  - `shear_sheep`






  - `milk_cow`






  - `leash_and_move`






  - `tame_or_mount`













??????????????????canonical action ????????????????????????????













- `FOLLOW_PLAYER`






- `WAIT`






- `OBSERVE_WORLD`






- `REPORT_STATUS`






- `REPORT_INVENTORY`






- ?????????????????????????????????????????????????????????????????????????????? ???????????袁⑸즴筌????????????????ル????direct runtime action ???????????????????????????????????????諛몃마嶺???????????硫λ젒???????????????????????????






Perception/Prompt:













- nearby interactable blocks






- nearby hostiles






- ??????????????????????????- farmland/crop blocks??interactable perception??????






Voice:













- OpenAI ???????????????STT/TTS ??????饔낅?????紐껊???????????????????? ????????????????????- text/voice ?????????????????brain ??????饔낅?????紐껊???????????????????????????????






- ????????????????????????????????????? ?????omni ??????????????????????????????? ???????????袁⑸즴筌????????????????ル????????????????????






## ???????????????????????????????






????????????????????????????????????? `farming_crops`?? `animals_husbandry`?????????????????? ?????????????????????????????????????????袁⑸즴筌????????????????ル???????????????????????????????????饔낅?????紐껊??????????













???????????????????????????????????????????????????????????????????????????/??????????????????????饔낅?????紐껊????????????????????????쏅챶留?┼?????????????????













- ????????????????:






  - [FarmingTaskController.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java)






  - [AnimalTaskController.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java)






- ??????????????????






  - [CompanionDirective.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/behavior/CompanionDirective.java)






  - [CompanionBehaviorSettings.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/behavior/CompanionBehaviorSettings.java)






  - [CompanionEntity.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/entity/CompanionEntity.java)






  - [CompanionBrain.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java)






  - [DialogueStateUpdater.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/dialogue/DialogueStateUpdater.java)






  - [InventoryController.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/gather/InventoryController.java)






  - [KoreanIntentHeuristics.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristics.java)






  - [OpenAiDialogueModelClient.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/dialogue/OpenAiDialogueModelClient.java)






  - [CompanionPerceptionSystem.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/ai/CompanionPerceptionSystem.java)






  - [companion_system_prompt.txt](/C:/ai-companion-mod/ai_companion_codex_bundle/prompts/companion_system_prompt.txt)






  - [output_schema.json](/C:/ai-companion-mod/ai_companion_codex_bundle/prompts/output_schema.json)






  - [KoreanIntentHeuristicsTest.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/test/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristicsTest.java)






  - [OpenAiDialogueModelClientTest.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/test/java/dev/aicompanion/mod/dialogue/OpenAiDialogueModelClientTest.java)






  - [NluGoldenSetTest.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/test/java/dev/aicompanion/mod/dialogue/NluGoldenSetTest.java)






  - [PLANS.md](/C:/ai-companion-mod/ai_companion_codex_bundle/PLANS.md)






  - [STATUS.md](/C:/ai-companion-mod/ai_companion_codex_bundle/STATUS.md)













## ???????????袁⑸즴筌????????????????ル????????????????붾굝?????筌뤾???????????紐꾧??????????????????????????????????????????????饔낅?????紐껊??????????????????????????????????????????쏅??????






PowerShell ???????:













```powershell






$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-user-home'






.\gradlew.bat test --tests dev.aicompanion.mod.dialogue.*






```













```powershell






$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-user-home'






.\gradlew.bat build






```













?????????????????????????????????????쏅??????? 2026-03-11 ??????? ???????????袁⑸즴筌????????????????ル?????????????????????













## ??? ????????????????????????????






????????????????????????????????????????????????????????????????????













- ????family ?????????????????  - `shear_sheep`






  - `milk_cow`






  - ??????????????????????????뺤?????????`leash_and_move`






- ???????????????????????family ???????????????????  - harvest ???????????????????????筌띯??????  - hoe/farmland ???????????筌??????????????????????? ??????饔낅?????紐껊?????????- ????????????쏅챶留?┼??????????? ???????????????????family ??????????????????????- utility block / redstone family ??????????????????????- task queue / canonical action layer??movement/reporting ???????????쏅챶留?┼?????????????筌롈?젔???????????????????????????????- Responses API structured outputs ??????饔낅?????紐껊??????????????? prompt alignment ??????????????????????????????????






????????????▲?????????????????????????????????????????????????????????????













- wider crafting coverage






- named POI / workstation / container memory






- risk-confirmation policy ??????- voice runtime ??????????????饔낅?????紐껊??????????????????






??????????????????????????????????????????????????????????













- villager, transport, portal, exploration family?????????????????????????????executor??- task queue, cancel/pause/resume, diagnostics






- richer client-side embodied interaction verification













## ????????????????15?????????????????????????????????????????????????????






??????????????????????????????????????????????????













1. `animals_husbandry / shear_sheep`??nearby sheep + shears ?????????????????? ??????????????????????????????????????????????????????????????????2. `animals_husbandry / milk_cow`??nearby cow + bucket ?????????????????? ??????????????????????????????????????????????????????????????????3. `animals_husbandry` ???????????????얘???????????????feed/breed?? shear/milk ???????????????4. `animals_husbandry` OpenAI prompt ????????????????뺤????sheep/cow ???????????????????????????????????






5. `farming_crops`??optional `replant_after_harvest` ??????????????????????????????????????????????????袁⑸즴筌????????????????ル??????????????6. `farming_crops` harvest ??????????????筌띯??????????????????????carried seed ?????????????????? ???????????????????????????????????????????????????????????????????????????7. farmland ???????????筌???????????????????????????????????????????????????????????????`prepare_farmland` ???????????????????????????????????????踰←?????????unsupported/clarification ?????????????????????????????????????????? ???????????????????????????????????????8. `villagers_trade / open_trade`??nearby villager ??????????????????????????????????????????????????????????????????????????饔낅?????紐껊?????????9. `villagers_trade`??buy/sell/price slots??schema/prompt????????????????????????????? ????????????????10. `redstone_utility`?????lever/button/toggle block ????????????nearby block ????????????????????????????????????????????????????????????????????11. `redstone_utility`?????sign text??clarification-only ?????unsupported????????12. `SupportedCanonicalTaskCompiler`??inventory/crafting/farming/animal runtime action???????????? ??????????????????? ???????????????????饔낅?????紐껊?????????13. `CompanionPerceptionSnapshot`??nearby passive animals / nearby crops count????????????????????prompt grounding ?????????????14. golden set ???????????????selected assertions??farming/animal ??????????????????family???????????? ????? ??? ??????????






15. `runClient` ???????????????dev session ??????饔낅?????紐껊???????????????????????????????????????? ?????????????????????????????????????????????????????????????smoke test ???????????????????????













## ???????????袁⑸즴筌????????????????ル????blocker













????????붾굝?????筌뤾????????blocker?????????????????????????????ｋ?????













???????????????????????????????????????????????????????????????????????????













- ??? ??????????????????????????????????????????嶺뚮???????????????????????????????????????????????????????






  - ????????????????????????????????? ????????????????????????????? ???????????????????????????????????????????? ???????????袁⑸즴筌????????????????ル?????????????????饔낅?????紐껊???????? ???????????袁⑸즴筌????????????????ル??????






  - ?????????????????????????????????????????????????뺤?????????PowerShell ????????????????????????????????????????????????????????????????????????????????????? `apply_patch` ????????????????????????????붾굝?????筌뤾???????????紐꾧???????????????饔낅?????紐껊???????????????????????????????????????????붾굝?????筌뤾????????






- Minecraft ?????????????????????????API????????????????????????????????????????????????????????????????????????????????????????????????????????????????????????????????袁⑸즴筌????????????????ル????????????????????? ??family???????????????????????????????????????????????????????????????????????????????????????????? ???????????袁⑸즴筌????????????????ル???????????붾굝?????筌뤾????????






- ???????????袁⑸즴筌????????????????ル????shared inventory ?????????????????????????? pooled storage????????????????????????????????????????????UI ????????? ???????????袁⑸즴筌????????????????ル????????????????????????????????????? ???????????붾굝??????????













## ???????????????????????????????????






- `KoreanIntentHeuristics`?????????????袁⑸즴筌????????????????ル????clean logic ???????????袁⑸즴筌????????????????ル???????????????????????????????????????????? ????????????????????????????????????????????????????紐꾧?????????????????????????????????????????






  - ?????????????????????????????????ル????????????????????????????????????clean Korean phrase??????????????????? ????????????????golden set??????????normalizer ??????饔낅?????紐껊????????????????????????????????????????????????????????????????????????????????????????????






- inventory/farming/animal runtime?? "shared carried pool"?????????????????????????????????????????????????????






  - ???????????????????????????entity ????????????????drop/container UI?? ???????????袁⑸즴筌????????????????ル????????????????????????UX?????????????袁⑸즴筌????????????????ル??????






- `breed_animals`??carried food ???????????????nearby pair ????????????????????????????????紐꾧??????????????????????????????????????????????????????????????






  - pathing, animal state, chunk ??????????????????????????????????????????????????????????????????????????????뺤??????????????????????????????????먮??????????????????????????????????????






- farming runtime?? nearby farmland / nearby ripe crop?????????????????????????????????






  - named farm memory?????????????????????????????????? ???????????袁⑸즴筌????????????????ル????????????????????????????????????????????????ｋ?????






- prompt/schema?????family?????????????????????????????????????????????筌띯?????????????????????????????????????? ?????????????????????????????family??supported????????????????????????????????紐꾧?????????????????????????????????????????????????????????????????????????????????????????????????????????????????






  - ????????? ???????????쏅챶留?┼?????????????筌롈?젔????????????????runtime path?? ??????????????????????????????????????????????????????













## ?????????????






- ???????????????????????????????????????? Windows PowerShell?????






- ???????????袁⑸즴筌????????????????ル??????????? ??????饔낅?????紐껊??????????????????????????????????????????쏅??????? ???????????袁⑸즴筌????????????????ル???????????Gradle ?????????????????????????????????쏅??????????






- `workspace` ?????????????????????????`C:\ai-companion-mod\ai_companion_codex_bundle`?????






- ??Codex ????????????????? ????????????????????????????????????????????????????????????????????????????????????????????????????????????????






- ????????????????????????????????????????????????????????????????????????????????????animal ???????????????????-> farming ???????????????????-> villager/utility ????????????????????????????????????????????????????????













## ????????????????????????????????硫명???????????????????饔낅?????????????????????????????






?????????????????????????????????쏅챶留?┼?????????????筌롈?젔?????????????????????????????????????????????????













1. `AGENTS.md`






2. `OMNI_INTERACTION_MASTER_SPEC_KR.md`






3. [STATUS.md](/C:/ai-companion-mod/ai_companion_codex_bundle/STATUS.md)






4. [PLANS.md](/C:/ai-companion-mod/ai_companion_codex_bundle/PLANS.md)






5. ?????????????????runtime ????????????????






   - [DialogueStateUpdater.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/dialogue/DialogueStateUpdater.java)






   - [CompanionBrain.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/ai/CompanionBrain.java)






   - [InventoryTaskController.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/gather/InventoryTaskController.java)






   - [CraftingTaskController.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/gather/CraftingTaskController.java)






   - [FarmingTaskController.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java)






   - [AnimalTaskController.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java)






6. ????????????????????????






   - [KoreanIntentHeuristicsTest.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/test/java/dev/aicompanion/mod/dialogue/KoreanIntentHeuristicsTest.java)






   - [OpenAiDialogueModelClientTest.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/test/java/dev/aicompanion/mod/dialogue/OpenAiDialogueModelClientTest.java)






   - [NluGoldenSetTest.java](/C:/ai-companion-mod/ai_companion_codex_bundle/src/test/java/dev/aicompanion/mod/dialogue/NluGoldenSetTest.java)
























































































































































































































































































































































## 2026-03-14 Role Reasoning Summary Memory Milestone

- Re-centered the cycle on the next blocker after planner-visible role-level competition trend citation: the companion now aggregates repeated exact role-trend outcomes into higher-level `role reasoning summary` memory instead of leaving long-run role adaptation at exact trend-id scope.
- This changes live behavior in a player-testable way:
  - if exact target-side trend ids churn underneath but repeated play keeps confirming the same target-selection tendency, those exact trends now feed a shared target reasoning summary, so target habits should survive trend-id churn longer,
  - if several method-side trends keep failing, they now converge into a shared method caution summary, so similar future loops should replace brittle execution styles faster than relearning each exact trend independently,
  - if stop/replan trends repeatedly prevent risky failures, that safety tendency now persists as a higher-level role summary and should surface more consistently across similar danger loops.
- Wired the loop through retrieval and runtime reinforcement:
  - exact role-history family-group trend reinforcement in `CompanionMemoryStore` now also records into higher-level role reasoning summary keys,
  - semantic planning context now exposes `Role reasoning summaries` alongside exact trend summaries,
  - retrieval bundles now include `cluster_role_reasoning_summary` components,
  - exact family-group ranking now reads summary bias in addition to competition/trend bias so durable role styles can keep influencing behavior above exact trend ids.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Role reasoning summaries now influence retrieval and ranking, but planner/runtime still cite and reinforce mostly exact trend ids. The next gap is making summary objects themselves planner-visible citation targets so runtime outcomes can strengthen or weaken long-run role reasoning summaries directly.

## 2026-03-14 Planner-Visible Role-Level Competition Trend Citation Milestone

- Re-centered the cycle on the next blocker after persistent role-level competition trend retrieval: the companion can now carry exact `role-history family-group trend` ids through planner-visible structured output and reinforce those same long-run role trend objects directly from runtime task, episode, satisfaction, and action-binding outcomes.
- This changes live behavior in a player-testable way:
  - if repeated play keeps confirming the same target-selection trend even while exact competition ids churn, that exact target trend now gets direct runtime credit and should keep the target habit stable longer,
  - if the planner keeps leaning on the wrong method trend and runtime keeps failing or drawing resistance, that exact method trend now loses pressure directly, so similar future loops should swap brittle execution styles faster,
  - if a stop/replan trend repeatedly prevents dangerous failures, that exact safety trend now gains direct runtime reinforcement and should surface sooner across similar danger loops.
- Wired the loop through structured planning and memory:
  - `ActionClusterBinding`, `DialoguePlanStep`, parser, prompt, and schema now carry exact `*_cluster_role_history_family_group_trend_citation` ids,
  - `ActionRegistry` now persists those trend citations into planner task params,
  - `LearningEpisodeTracker` and `LearningEpisodeOutcome` now carry the last step's trend citations through episode closure,
  - `CompanionMemoryStore` now parses, reads, and reinforces exact role-history family-group trend ids directly from task outcomes, episode outcomes, satisfaction updates, and planner action bindings.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Role-level competition trends are now planner-visible and runtime-attributed, but adaptation still happens mostly at exact trend-id scope. The next gap is compressing repeated exact trend outcomes into higher-level role reasoning summaries so planner behavior stays stable even when trend ids churn too.

## 2026-03-14 Persistent Role-Level Competition Trend Memory Milestone

- Re-centered the cycle on the next blocker after planner-visible role-history family-group competition citation: the companion now aggregates repeated exact role-history competition outcomes into higher-level `trend` memory instead of leaving long-run role adaptation at exact competition-id scope.
- This changes live behavior in a player-testable way:
  - if exact target-side competition ids churn underneath but repeated play keeps confirming the same target-selection style for the same action, those exact competitions now feed a shared target trend, so target habits should survive competition-id churn longer,
  - if several method-side competitions keep failing for the same action, they now converge into a shared method caution trend, so similar future loops should replace brittle execution styles faster than relearning each exact competition independently,
  - if stop/replan competitions repeatedly prevent risky failures, that safety tendency now persists as a higher-level trend and should surface more consistently across similar danger loops.
- Wired the loop through retrieval and runtime reinforcement:
  - exact role-history family-group competition reinforcement in `CompanionMemoryStore` now also records into higher-level trend keys,
  - semantic planning context now exposes `Role history family group trends` summaries alongside exact competition summaries,
  - retrieval bundles now include `cluster_evidence_role_history_family_group_trend` components,
  - exact family-group ranking now reads both competition bias and trend bias so durable role styles can keep influencing behavior above exact competition ids.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Role-level competition trends now influence retrieval, but planner/runtime still cite and reinforce mostly exact competition ids. The next gap is making trend objects themselves planner-visible citation targets so runtime outcomes can strengthen or weaken long-run role reasoning trends directly.

## 2026-03-14 Planner-Visible Role-History Family-Group Competition Citation Milestone

- Re-centered the cycle on the next blocker after persistent role-history family-group competition retrieval: the companion can now carry exact `role-history family-group competition` ids through planner-visible structured output and reinforce those same long-run role competition objects directly from runtime task, episode, satisfaction, and action-binding outcomes.
- This changes live behavior in a player-testable way:
  - if repeated play keeps confirming the same long-run `target` reasoning competition even while exact family-group ids churn underneath, that exact competition id now gets direct runtime credit and should keep the target habit stable longer,
  - if several `method` family-groups fail under the same action/style and the planner keeps leaning on the same bad competition, that exact method-side competition id now loses pressure directly, so similar future loops should replace brittle execution styles faster,
  - if a `stop/replan` competition repeatedly prevents risky failures, that exact caution competition id now gains direct runtime reinforcement and should surface sooner across similar danger loops.
- Wired the loop through structured planning and memory:
  - `ActionClusterBinding`, `DialoguePlanStep`, parser, prompt, and schema now carry exact `*_cluster_role_history_family_group_competition_citation` ids,
  - `ActionRegistry` now persists those competition citations into planner task params,
  - `LearningEpisodeTracker` and `LearningEpisodeOutcome` now carry the last step's competition citations through episode closure,
  - `CompanionMemoryStore` now parses, reads, and reinforces exact role-history family-group competition ids directly from task outcomes, episode outcomes, satisfaction updates, and planner action bindings.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Role-history family-group competitions are now planner-visible and runtime-attributed, but adaptation still happens mostly at exact competition-id scope. The next gap is aggregating repeated exact competition outcomes into even more durable role-level reasoning trends so planner behavior stays stable across competition-id churn too.

## 2026-03-14 Persistent Role-History Family-Group Competition Milestone

- Re-centered the cycle on the next blocker after planner-visible exact role-history family-group citation: the companion now aggregates repeated exact `role-history family-group` outcomes into a higher-level `family-group competition` layer instead of leaving long-run role adaptation at isolated exact group ids.
- This changes live behavior in a player-testable way:
  - if exact `target` family-group ids churn underneath but repeated play keeps confirming the same target-selection style for the same action and situation stem, those exact groups now feed a shared target-side competition memory, so target habits should survive citation churn longer,
  - if several exact `method` family-groups fail in the same action and situation stem, they now converge into a shared caution-side competition memory, so similar future loops should replace brittle methods faster than relearning each exact group independently,
  - if repeated risky loops keep rewarding the same `stop/replan` family-group tendency, that caution competition memory now competes as its own retrieval unit and should surface earlier across similar danger variants.
- Wired the loop through retrieval and runtime reinforcement:
  - exact family-group influence in `CompanionMemoryStore` now also records into a higher-level competition key derived from role, action, shared context stem, and tendency,
  - semantic planning context now exposes `Role history family group competition` summaries alongside exact family-group summaries,
  - retrieval bundles now include `cluster_evidence_role_history_family_group_competition` components,
  - exact family-group ranking now reads competition bias so long-run role styles can keep influencing behavior even when exact group ids vary.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Family-group competition now influences retrieval and exact group ranking, but planner/runtime still cite and reinforce mostly exact family-group ids. The next gap is making competition objects themselves planner-visible citation targets so runtime outcomes can strengthen or weaken long-run role reasoning competition directly.

## 2026-03-14 Planner-Visible Role-History Family Group Citation Milestone

- Re-centered the cycle on the next blocker after persistent role-history family-group retrieval: the companion can now carry exact `role-history family-group` ids through planner-visible structured output and then reinforce those same long-run role groups directly from runtime task, episode, satisfaction, and action-binding outcomes.
- This changes live behavior in a player-testable way:
  - if repeated play keeps showing that the same long-run `target` reasoning family-group chooses the right resource, crop, or destination, that exact target-role group now gets reinforced directly from runtime success and should keep the target habit stable even when exact family ids beneath it shift,
  - if repeated loops keep the target right but blame the chosen `method` family-group for bad execution or player resistance, that exact method-role group now loses pressure directly, so similar future loops should replace the bad method style faster without discarding the good target style,
  - if a `stop/replan` family-group repeatedly prevents dangerous failures, that exact caution group now gains direct runtime credit and should surface sooner in future similar risky loops.
- Wired the loop through structured planning and memory:
  - `ActionClusterBinding`, `DialoguePlanStep`, parser, prompt, and schema now carry exact `*_cluster_role_history_family_group_citation` ids for top-level action bindings and per-step target/method/stop reasoning,
  - `ActionRegistry` now persists those role-history family-group citations into planner task params,
  - `LearningEpisodeTracker` and `LearningEpisodeOutcome` now carry the last step's family-group citations through episode closure,
  - `CompanionMemoryStore` now reinforces exact role-history family-group ids directly from task outcomes, episode outcomes, satisfaction updates, and parsed planner action bindings.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Role-history family-groups are now planner-visible and runtime-attributed, but long-run adaptation still happens mostly at exact group-id scope. The next gap is turning repeated exact group outcomes into higher-level role-history family-group competition so stable role reasoning styles can survive exact citation churn more gracefully.

## 2026-03-14 Role-Specific Evidence Motif Family Milestone

- Re-centered the cycle on the next blocker after step-role evidence motif citation: the companion now aggregates repeated role-level motif outcomes into longer-lived `target`, `method`, and `stop` evidence-motif families instead of leaving role learning at isolated exact motif ids.
- This changes live behavior in a player-testable way:
  - if repeated play keeps showing that the same `target`-selection motif reliably picks the right resource, crop, or destination, that target-role family now accumulates its own long-run pressure and should keep the target stable even when method details shift,
  - if a `method` motif keeps being blamed for bad execution while the target remains correct, the method-role family now loses pressure independently, so similar future loops should change the method faster without discarding the good target habit,
  - if a `stop/replan` motif repeatedly prevents risky failures, that stop-role family now competes as its own retrieval unit and should surface earlier in future similar danger loops.
- Wired the loop through runtime reinforcement and retrieval:
  - `CompanionMemoryStore` now records role-family weights for exact step-role motif citations,
  - persistent evidence-motif scoring now reads role-family pressure in addition to exact motif pressure,
  - retrieval bundles now include `cluster_evidence_role_family` components so planner-visible memory can reflect durable role-specific reasoning styles rather than only exact motif ids.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Role-specific motif families now exist and compete in retrieval, but they are still derived from memory-store weighting rather than from first-class clustered role histories. The next gap is turning repeated role-family outcomes into persistent role-history clusters with their own evidence traces and planner citations.

## 2026-03-14 Step-Role Evidence Motif Citation Milestone

- Re-centered the cycle on the next blocker after top-level evidence-motif citation: the companion can now carry `target`, `method`, and `stop/replan` evidence-motif ids through step-level planning, task params, episode memory, and runtime attribution instead of learning motif reuse only at coarse action-binding scope.
- This changes live behavior in a player-testable way:
  - if repeated plans keep choosing the right `target` for a familiar situation because one long-run motif consistently explains that target choice, that target-role motif now gets reinforced separately and should keep the target stable even when execution method later changes,
  - if the target stays good but the chosen execution `method` repeatedly fails or gets resisted, that method-role motif now loses pressure independently, so repeated play should swap out the bad method without discarding the good target habit,
  - if a specific `stop/replan` caution motif repeatedly prevents bad outcomes, that stop-role motif now persists more clearly and should trigger faster in future similar risky loops.
- Wired the loop through structured planning and memory:
  - `DialoguePlanStep`, parser, schema, and prompt now accept exact `*_cluster_evidence_motif_citation` ids for target/method/stop roles,
  - `ActionRegistry` now persists those role-level motif citations into task params,
  - `LearningEpisodeTracker` and `LearningEpisodeOutcome` now carry the last step's role-level motif citations through episode closure,
  - `CompanionMemoryStore` now reinforces role-level evidence motifs directly from task, episode, and satisfaction outcomes.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Step-role motif ids now flow through planning and runtime attribution, but reinforcement still treats each role citation mostly as an isolated exact id. The next gap is aggregating repeated role-level motif outcomes into longer-lived role-specific motif families so `target`, `method`, and `stop` reasoning styles can each develop their own durable long-run competition.

## 2026-03-14 Evidence Motif Planner Citation Milestone

- Re-centered the cycle on the next blocker after direct evidence-motif reinforcement: the companion can now receive and reuse exact planner-visible evidence motif ids instead of only inferring long-run reasoning styles indirectly from exact evidence citations.
- This changes live behavior in a player-testable way:
  - if the planner repeatedly chooses the same long-run evidence motif for a `GATHER_RESOURCE`, `STORE_ITEMS_IN_CONTAINER`, or `DELIVER_ITEMS_TO_PLAYER` action and runtime confirms the outcome, that exact motif id now gains direct reinforcement and should reappear faster in future similar plans,
  - if a specific action keeps binding to the wrong evidence motif and runtime outcomes fail or draw resistance, that exact motif id now loses pressure directly at action-binding scope, so repeated play should replace the bad reasoning style sooner even when the underlying exact evidence citations differ,
  - because `cluster_evidence_motif` retrieval components now use stable motif retrieval ids instead of summary-derived ids, long-run reasoning-style memory should feel less brittle and more persistent across repeated play.
- Wired the loop through planner parsing and runtime attribution:
  - `ActionClusterBinding`, parser, prompt, schema, and planner serialization now carry exact `*_cluster_evidence_motif_citation` ids,
  - `CompanionMemoryStore` now emits stable motif retrieval ids, parses motif citations from planner bindings, and directly reinforces/penalizes those motif ids from runtime action outcomes,
  - persistent evidence motifs now compete as stable planner-visible ids instead of only as summary strings.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Evidence motifs now have stable planner-visible ids and direct runtime reinforcement, but the planner still cites them mostly at action-binding scope. The next gap is letting step/role-level executor reasoning bind more explicitly to motif ids so target/method/stop reasoning styles can diverge more precisely across repeated outcomes.

## 2026-03-14 Direct Evidence Motif Reinforcement Milestone

- Re-centered the cycle on the next blocker after evidence motif retrieval: the companion now reinforces evidence motifs directly from runtime outcomes instead of only updating exact evidence citation ids and hoping motif retrieval changes indirectly.
- This changes live behavior in a player-testable way:
  - if repeated storage or gather outcomes keep succeeding for the same reasoning style, the shared `evidence motif` now gains direct reinforcement and should reappear faster even when the exact cited evidence id changes,
  - if the same reasoning style keeps failing or drawing resistance, the avoid-side motif now loses trust directly, so repeated play should replace bad long-run justifications faster across similar actions,
  - because `cluster_evidence_motif` retrieval now reads motif-specific reinforcement in addition to evidence-kind/action bias, long-run reasoning-style memory should compete more independently of the underlying exact citations.
- Wired the loop through runtime attribution and retrieval:
  - `CompanionMemoryStore` now derives a context-aware motif key from runtime evidence citations and records motif-level strategy values whenever exact evidence citations are reinforced,
  - persistent evidence-motif ranking now reads direct motif reinforcement via `evidenceMotifWeightKey(...)` instead of relying only on aggregated cluster score plus evidence-kind/action bias,
  - motif scoring stays context-sensitive by using current inventory/support/danger context when evidence is reinforced.
- Validation on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
  - focused `test` initially hit a transient Gradle/Fabric cache lock and emitted broad `cannot find symbol` noise, then the subsequent full build completed successfully after the lock cleared.
- Remaining blocker:
  - Evidence motifs are now directly reinforced, but reinforcement still happens at motif-key granularity derived from the current citation path. The next gap is letting motif objects themselves accumulate more explicit long-run reinforcement/competition metadata and planner-visible citation reliance.
## 2026-03-14 Adaptive Role Reasoning Summary Citation Weighting Milestone

- Re-centered the cycle on the next blocker after direct planner-visible `role reasoning summary` citation: the companion no longer treats exact summary citations as fixed-strength evidence, and now adapts long-run role-summary reuse pressure from repeated runtime outcomes.
- This changes live behavior in a player-testable way:
  - if repeated play keeps confirming the same `target` role reasoning summary, that exact summary now gains extra reuse pressure and should hold target choice stable longer even if nearby trend ids churn,
  - if the same `method` role reasoning summary keeps being chosen and then fails, that exact summary now loses trust faster than before, so similar future loops should replace the bad execution style sooner without discarding the good target habit,
  - because retrieval ranking for `cluster_role_reasoning_summary` now reads summary-specific citation bias, repeated play should make long-run target/method/stop reasoning styles diverge more clearly than plain summary score aggregation alone.
- Wired the loop through runtime attribution and retrieval:
  - `CompanionMemoryStore` now parses and directly reinforces exact `role reasoning summary` citations from task, episode, satisfaction, and action-binding outcomes,
  - exact summary citations now accumulate adaptive citation-weight memory instead of using only fixed reinforcement,
  - role reasoning summary retrieval components now rank by base summary score plus learned citation bias, so repeated success/failure changes future planner retrieval directly.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Exact role reasoning summaries are now planner-visible and adaptively reinforced, but the learning still happens per exact summary id. The next gap is aggregating repeated exact summary outcomes into higher-level planner-visible role reasoning summary families so long-run role styles survive exact summary-id churn more gracefully.

## 2026-03-14 Planner-Visible Role Reasoning Summary Citation Milestone

- Re-centered the cycle on the next blocker after role reasoning summary retrieval: the companion can now carry exact `role reasoning summary` ids through planner-visible structured output and reinforce those same long-run role summaries directly from runtime task, episode, satisfaction, and action-binding outcomes.
- This changes live behavior in a player-testable way:
  - if repeated play shows the same `target` reasoning summary keeps choosing the right thing, that exact summary id now gets direct runtime credit and should keep target habits stable longer,
  - if the target stays good but the chosen `method` reasoning summary keeps failing, that exact method-side summary id now loses pressure directly, so similar future loops should replace brittle execution styles faster without relearning only through lower trend layers,
  - if a `stop/replan` reasoning summary repeatedly protects the companion in danger, that exact caution summary id now gains direct runtime reinforcement and should surface earlier across similar risky loops.
- Wired the loop end-to-end:
  - `ActionClusterBinding`, `DialoguePlanStep`, parser, prompt, and schema now carry exact `*_cluster_role_reasoning_summary_citation` ids,
  - `ActionRegistry` now persists those summary citations into planner task params,
  - `LearningEpisodeTracker` and `LearningEpisodeOutcome` now preserve the last step's role reasoning summary citations through episode closure and NBT persistence,
  - `CompanionMemoryStore` now parses and directly reinforces exact role reasoning summary ids from task, episode, satisfaction, and planner action-binding outcomes.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Exact role reasoning summaries are now planner-visible and runtime-attributed, but reinforcement still used fixed summary-level deltas. The next gap is letting repeated runtime history adapt summary reuse pressure directly so long-run role styles can harden or decay faster from experience.
## 2026-03-14 Persistent Role Reasoning Summary Family Memory Milestone

- Re-centered the cycle on the next blocker after adaptive exact role reasoning summary citation weighting: the companion now aggregates repeated exact summary outcomes into longer-lived `role reasoning summary families` keyed by role plus action style instead of leaving long-run role reasoning at one global summary per role/tendency.
- This changes live behavior in a player-testable way:
  - if repeated play keeps showing that the same `target` reasoning works specifically for gather-like actions, that action-scoped target summary family now accumulates its own pressure and should keep gather target habits stable even when nearby exact summary citations vary,
  - if the same `method` reasoning keeps failing for storage-like actions, that failure now converges into a method-side summary family for that action style, so similar future loops should replace brittle execution methods faster without discarding unrelated role reasoning elsewhere,
  - because planner retrieval now includes `cluster_role_reasoning_summary_family` components, repeated play should make long-run target/method/stop reasoning feel more action-specific and more durable than exact summary-id reinforcement alone.
- Wired the loop through runtime attribution and retrieval:
  - `CompanionMemoryStore` now records `role_reasoning_summary_family_*` strategy values whenever exact summary citations are reinforced,
  - semantic planning context now exposes positive and cautionary role reasoning summary families directly from strategy memory,
  - retrieval bundles now emit `cluster_role_reasoning_summary_family` components so action-scoped long-run role reasoning can compete above exact summary ids.
- Validation passed on 2026-03-14:
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat test --tests dev.aicompanion.mod.dialogue.OpenAiDialogueModelClientTest --tests dev.aicompanion.mod.dialogue.PromptSchemaTaskControlRegressionTest --tests dev.aicompanion.mod.memory.LearningEpisodeTrackerTest --tests dev.aicompanion.mod.memory.CompanionMemoryStoreTest --tests dev.aicompanion.mod.memory.MemorySystemTest --tests dev.aicompanion.mod.planner.PlannerLoopRegressionTest`
  - `$env:GRADLE_USER_HOME='C:\ai-companion-mod\ai_companion_codex_bundle\.gradle-home'; ./gradlew.bat build`
- Remaining blocker:
  - Role reasoning summary families now compete in retrieval, but planner/runtime still directly cite mostly exact summary ids. The next gap is making planner-visible citations and runtime attribution available for exact summary-family ids too so those longer-lived action-scoped role styles can be reinforced as first-class objects.
## 2026-03-15 Mining Tool-Tier Truthfulness Milestone

- Re-centered the desktop cycle on the same mining slice again: explicit target routing, bounded progress, and stop truthfulness were stronger already, but the runtime still treated every pickaxe as equally valid.
- This changes live behavior in a player-testable way:
  - `흑요석 하나 캐`, `울고 있는 흑요석 하나 캐`, and `다이아 블록 하나 캐` no longer start with an underpowered held pickaxe,
  - if a qualifying stronger pickaxe is available in inventory, the companion now auto-equips it before mining instead of failing just because the currently held tool is too weak,
  - if no qualifying pickaxe exists, the failure summary now reports the real tier requirement instead of a generic missing-tool line.
- Wired the loop through runtime tool validation rather than extra dialogue work:
  - `DigController` now derives required pickaxe tier from the requested terrain task, checks held-tool tier, and distinguishes generic tool class from actual harvest capability,
  - `InventoryController` now finds and extracts the weakest qualifying pickaxe tier so runtime auto-equip stays truthful for iron-tier and diamond-tier targets,
  - missing-tool summaries now surface `iron pickaxe or better` and `diamond pickaxe or better` requirements for the relevant mining tasks.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification before the desktop lane can rotate, especially for high-tier utterances that should truthfully reject weak pickaxes or auto-equip stronger inventory pickaxes.
## 2026-03-15 Mining Intermediate Tool-Tier Truthfulness Milestone

- Re-centered the desktop cycle on the same mining slice again: high-tier pickaxe truthfulness was stronger already, but most intermediate mineral targets still fell through the old default tier-1 path.
- This changes live behavior in a player-testable way:
  - `철광석 하나 캐`, `구리광석 하나 캐`, and `금광석 하나 캐` no longer behave as if any pickaxe is good enough,
  - stone-tier and iron-tier mineral targets now auto-equip a sufficient pickaxe from inventory before mining instead of only handling obsidian/diamond-tier edge cases,
  - failure summaries now surface `stone pickaxe or better` and `iron pickaxe or better` requirements for these mineral utterances.
- Wired the loop through broader harvest-tier mapping:
  - `DigController.requiredPickaxeTierForTerrainPreference(...)` now maps iron/copper targets to tier 2 and gold/lapis targets to tier 3 instead of defaulting them to tier 1,
  - the existing tier-aware held-tool check, inventory auto-equip path, and truthful-abort summaries now apply to those intermediate mineral targets without needing a separate controller path,
  - `DigControllerToolSelectionTest` now covers intermediate ore/block tier requirements and regression cases for stone-tier vs iron-tier failures.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification before the desktop lane can rotate, especially for intermediate mineral utterances that should truthfully require stone-tier or iron-tier pickaxes.
## 2026-03-15 Mining Preferred-Vs-Required Tool Truthfulness Milestone

- Re-centered the desktop cycle on the same mining slice again: ore and block harvest tiers were stronger already, but the runtime still treated a preferred `shovel` tool as a hard requirement before it had selected any actual target.
- This changes live behavior in a player-testable way:
  - `흙 하나 캐`, `모래 하나 캐`, and `여기 평탄화해` no longer abort immediately when no shovel is available,
  - shovel-preferred terrain now reaches target selection and actual block breaking instead of failing on task-text assumptions alone,
  - real tool aborts now happen against the chosen target block rather than against the utterance before target resolution.
- Wired the loop through target-state-aware tool validation:
  - `DigController` now delays missing-tool abort checks until after `currentTarget` is selected,
  - actual required tool and required tier now resolve from the selected block state's `isToolRequired()` signal instead of treating every preferred tool as mandatory,
  - the existing tier-aware abort path remains intact for blocks that truly require a tool, while hand-breakable terrain now proceeds without a shovel.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification before the desktop lane can rotate, especially for hand-breakable terrain utterances that should no longer require a shovel.
## 2026-03-15 Mining Target-State Tool Equip Timing Milestone

- Re-centered the desktop cycle on the same mining slice again: preferred-vs-required tool truthfulness was stronger already, but the runtime still auto-equipped a shovel from task text before it had selected a real target block.
- This changes live behavior in a player-testable way:
  - `흙 하나 캐`, `모래 하나 캐`, and `여기 평탄화해` no longer cause an early shovel swap,
  - hand-breakable terrain now reaches target selection first and only equips a tool if the selected target actually requires one,
  - the same target-state gate still preserves truthful equip and abort behavior for blocks that truly need a tool.
- Wired the loop through target-state-aware equip timing:
  - `DigController` now selects `currentTarget` before calling `ensureRequiredToolEquipped(...)`,
  - actual required tool and tier continue to derive from the selected target block's required-tool signal rather than task text alone,
  - `DigControllerToolSelectionTest` now covers block-based required-tool helpers used by the target-state timing path.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification before the desktop lane can rotate, especially for hand-breakable terrain utterances that should no longer force a shovel equip before target selection.
## 2026-03-15 Mining Tool-Aware Target Selection Milestone

- Re-centered the desktop cycle on the same mining slice again: harvest-tier truthfulness and target-state equip timing were stronger already, but target selection could still pick a matching block that the runtime was guaranteed to reject on the next step.
- This changes live behavior in a player-testable way:
  - `철광석 하나 캐`, `구리광석 하나 캐`, and `금광석 하나 캐` no longer pick an impossible target first and then fail immediately on the tool gate,
  - mixed mineral areas now prefer blocks that can actually be mined with the held tool or an available inventory upgrade,
  - the same tier-aware truthfulness path remains intact, but it now triggers less often for avoidable false-start target picks.
- Wired the loop through tool-aware target filtering:
  - `DigController` now applies `canAttemptDigTarget(...)` during anchored, resumed, frontier, adjacent-vein, nearby-cluster, and broad-scan target selection,
  - the new helper reuses actual required-tool and required-tier resolution plus existing inventory/held-tool truthfulness checks instead of duplicating a separate mining rule set,
  - `DigControllerToolSelectionTest` now covers tool-availability filtering directly.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification before the desktop lane can rotate, especially for mixed mineral areas where impossible targets should now be skipped before selection.
## 2026-03-15 Mining Pending Area-Frontier Retry Retention Milestone

- Re-centered the desktop cycle on the same mining slice again: reopened area columns already re-entered the worklist, but blocked pending frontier columns could still disappear from the faster retry queue.
- This changes live behavior in a player-testable way:
  - `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` now keep temporarily blocked frontier columns queued for retry,
  - reopened frontier cells no longer depend only on slower worklist rediscovery to become visible again,
  - mixed area footprints therefore preserve stronger retry continuity when cooldown releases a blocked cell.
- Wired the loop through pending-frontier retention:
  - `DigController.consumePendingAreaColumn(...)` now retains blocked pending columns instead of dropping them,
  - the new retention helper keeps the rule aligned with the runtime queue behavior instead of adding a separate branch elsewhere,
  - `DigControllerToolSelectionTest` now covers blocked pending frontier retention directly.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification before the desktop lane can rotate, especially for area footprints where blocked frontier cells should stay queued and retry after reopen.
## 2026-03-15 Mining Reopened Frontier Retry Priority Milestone

- Re-centered the desktop cycle on the same mining slice again: blocked pending frontier columns now survived queue eviction, but a reopened frontier cell could still wait behind older pending columns before being retried.
- This changes live behavior in a player-testable way:
  - `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` now put a reopened blocked frontier cell at the front of pending retry,
  - reopened frontier cells therefore come back visibly sooner instead of only remaining eligible somewhere later in the queue,
  - mixed area footprints preserve stronger retry immediacy when a blocked cell becomes available again.
- Wired the loop through pending-queue prioritization:
  - `DigController` now routes pending area queue writes through `rememberPendingAreaColumnKey(...)`,
  - reopened area columns call that helper with front-of-queue priority while ordinary frontier discovery keeps tail ordering,
  - `DigControllerToolSelectionTest` now proves a reopened column becomes `pendingAreaColumns.peekFirst()`.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification before the desktop lane can rotate, especially for area footprints where reopened frontier cells should retry immediately after reopen.
## 2026-03-15 Mining Pending Frontier Saturation Retention Milestone

- Re-centered the desktop cycle on the same mining slice again: reopened frontier priority was stronger already, but the shared pending-queue helper could now evict the newest ordinary frontier cell when the queue was full.
- This changes live behavior in a player-testable way:
  - `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` now keep freshly discovered frontier cells alive under pending-queue pressure,
  - wide area footprints no longer stall behind stale pending entries just because the frontier queue reached its cap,
  - reopened-frontier priority still stays intact while ordinary frontier discovery regains its expected retention behavior.
- Wired the loop through queue-specific trimming:
  - `DigController.rememberPendingAreaColumnKey(...)` now trims from the tail only for prioritized reopen inserts and trims from the head for ordinary frontier inserts,
  - this preserves fresh frontier work on normal enqueue while keeping reopened-frontier priority semantics unchanged,
  - `DigControllerToolSelectionTest` now proves the newest ordinary frontier column survives a saturated pending queue.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification before the desktop lane can rotate, especially for area footprints where fresh frontier cells should survive queue saturation.
## 2026-03-15 Mining Reopened Frontier Active-Column Preemption Milestone

- Re-centered the desktop cycle on the same mining slice again: reopened frontier queue ordering was stronger already, but `activeAreaColumnKey` could still keep the runtime on stale area work before the reopened frontier actually got a turn.
- This changes live behavior in a player-testable way:
  - `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` now let a reopened pending frontier cell jump ahead of a different active area column,
  - just-reopened blocked cells therefore get retried with real immediacy instead of only sitting at the front of queue while active-column commitment continues,
  - mixed area footprints preserve stronger visible retry continuity after blocked cells reopen.
- Wired the loop through selection-order preemption:
  - `DigController.findAreaDigTarget(...)` now checks whether the pending queue front is a reopened column that should preempt the current active column,
  - reopened pending detection is now explicit instead of being implied only by queue position,
  - `DigControllerToolSelectionTest` now covers the reopened-pending-vs-active preemption rule directly.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification before the desktop lane can rotate, especially for area footprints where reopened pending frontier cells should preempt stale active columns.
## 2026-03-15 Mining Reopened Worklist Retry Priority Milestone

- Re-centered the desktop cycle on the same mining slice again: reopened pending/frontier retry was stronger already, but a reopened area column that fell through to the worklist path could still sit behind older queued work.
- This changes live behavior in a player-testable way:
  - `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` now place reopened area columns at the front of `areaColumnWorklist`,
  - reopened retry therefore stays immediate even when pending-frontier conditions are no longer the controlling path,
  - mixed area footprints preserve stronger visible retry continuity across both pending and worklist selection paths.
- Wired the loop through worklist prioritization:
  - `DigController.rememberReopenedAreaColumn(...)` now calls a prioritized worklist insert instead of the old tail insert,
  - ordinary worklist inserts and reopened inserts now trim from opposite ends so retry priority does not corrupt normal worklist retention,
  - `DigControllerToolSelectionTest` now proves a reopened area column becomes the first worklist entry.
- Validation passed on 2026-03-15:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification before the desktop lane can rotate, especially for area footprints where reopened worklist retry should also preempt stale queued work.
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
## 2026-03-15 cycle 33

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now carries the exact reopened worklist key into worklist selection, so reopened retry no longer degrades into a generic progressed-column pick when retry falls through the worklist path.
- The same patch improves at least these utterances together:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for reopened worklist selection priority before the desktop lane can rotate.
## 2026-03-15 cycle 34

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now lets a specifically reopened worklist column preempt a different active area column, so reopened retry no longer waits behind stale active-column commitment when worklist retry is the controlling path.
- The same patch improves at least these utterances together:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for reopened worklist active-column preemption before the desktop lane can rotate.
## 2026-03-15 cycle 35

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now requeues displaced active area-column work into the worklist when reopened worklist retry interrupts it, so continuity survives the interruption instead of dropping the older cut out of later retry.
- The same patch improves at least these utterances together:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for displaced-active retention after reopened worklist interruption before the desktop lane can rotate.
## 2026-03-15 cycle 36

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now clears exhausted active area columns without requeueing them, while still preserving true displaced-active continuity when reopened worklist retry interrupts older work.
- The same patch improves at least these utterances together:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for exhausted-active clear behavior after reopened worklist interruption before the desktop lane can rotate.
## 2026-03-15 cycle 45
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now front-loads blocked active continuity into `pendingAreaColumns` as well as `areaColumnWorklist`.
  - This keeps a temporarily blocked current cut ahead of stale pending frontier work instead of only ahead of stale worklist work.
  - Added regression coverage in `DigControllerToolSelectionTest` for pending-frontier frontload of blocked active retry.
- player-visible changes:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now return to a blocked current cut ahead of both stale pending frontier work and stale worklist work once retry opens.
- common bottleneck:
  - blocked active continuity had started to regain priority on the worklist path, but generic pending frontier selection could still outrun it. That meant the current cut was only half-restored in priority and could still lose to stale pending work.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - `runClient` manual verification is still required before rotating away from mining. The next visible checks should focus on blocked active continuity proving that it regains priority over stale pending frontier work in the real client.

## 2026-03-15 cycle 44
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now front-loads a displaced active cut when the active column is released because it is temporarily blocked.
  - Yield-driven requeue still stays on the ordinary path; only blocked-active continuity gets the front-loaded retry treatment.
  - Added regression coverage in `DigControllerToolSelectionTest` for blocked-active retry frontload.
- player-visible changes:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now return to a blocked current cut sooner after it clears instead of letting stale queued work keep running first.
- common bottleneck:
  - retry-worthy active cuts were already retained, but blocked active cuts were being demoted to the worklist tail the same way as ordinary displaced work. That weakened continuity because the currently active cut lost retry priority as soon as it hit a temporary block.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - `runClient` manual verification is still required before rotating away from mining. The next visible checks should focus on blocked-active cuts proving that they regain retry priority in the real client.

## 2026-03-15 cycle 43
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now skips completed/stale worklist columns when scanning for deeper queued progress that could justify active-column yield.
  - This aligns active-yield source selection with the actual worklist consumption rules, so stale completed columns cannot trigger fake takeover intent.
  - Added regression coverage in `DigControllerToolSelectionTest` for stale-worklist source skipping.
- player-visible changes:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now keep a valid active cut instead of trying to yield toward a deeper worklist column that is already stale/completed and therefore cannot really take over.
- common bottleneck:
  - active-yield handoff logic had become exact and no-drift, but its worklist source scan still did not match real worklist eligibility. That let stale completed worklist columns look like valid deeper takeover candidates even though actual worklist consume would skip them.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - `runClient` manual verification is still required before rotating away from mining. The next visible checks should focus on active yield proving that stale completed worklist cuts do not trigger fake takeover in the real client.

## 2026-03-15 cycle 42
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now front-loads an unresolved exact yielded source when it is retained for later retry instead of leaving it behind stale queued work.
  - This applies to both pending and worklist retention paths for the exact prioritized yielded source.
  - Added regression coverage in `DigControllerToolSelectionTest` for front-loading retained exact yielded sources.
- player-visible changes:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now retry the same deferred exact takeover cut sooner instead of preserving it in queue state while older queued work slips ahead.
- common bottleneck:
  - unresolved exact-source retention kept the right cut alive, but queue order could still demote it behind stale entries. That weakened continuity because the most important deferred cut was preserved but not actually retried first.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - `runClient` manual verification is still required before rotating away from mining. The next visible checks should focus on front-loaded retry for deferred exact yielded sources in the real client.

## 2026-03-15 cycle 41
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now retains unresolved exact yielded sources in pending/worklist state instead of dropping them or marking them completed immediately.
  - This applies only to the exact prioritized source used for yielded takeover; ordinary nonprioritized exhausted columns still clear as before.
  - Added regression coverage in `DigControllerToolSelectionTest` for unresolved exact-source retention.
- player-visible changes:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now keep the same deeper queued cut available for later retry when that exact yielded source cannot be taken on the current pass, instead of silently forgetting it.
- common bottleneck:
  - exact yielded-source routing and no-drift behavior were stronger already, but unresolved exact sources could still fall out of queue state during the same handoff pass. That weakened later continuity because the controller lost the very cut it had just decided mattered most.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - `runClient` manual verification is still required before rotating away from mining. The next visible checks should focus on unresolved exact yielded sources proving that they remain queued for later retry in the real client.

## 2026-03-15 cycle 40
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now locks yielded exact queued-source handoff to that specific pending/worklist column for the current selection pass.
  - If the exact yielded source disappears, the controller no longer degrades into generic queue selection on the same pass; it falls through to the existing yielded-active restore path instead.
  - Added regression coverage in `DigControllerToolSelectionTest` for exact-source-only restriction during yielded queue selection.
- player-visible changes:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now either switch to the exact deeper queued cut that triggered active yield or keep the original active continuity, instead of drifting to another queued column after the exact source vanishes.
- common bottleneck:
  - active yield already kept the exact queued-progress winner, but when that exact source failed during real selection the same pass could still pick some other queued column. That broke continuity because the runtime was no longer honoring the evidence that justified yielding the active cut.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - `runClient` manual verification is still required before rotating away from mining. The next visible checks should focus on yielded exact-source handoff proving that same-pass queue drift no longer happens in the real client.

## 2026-03-15 cycle 39
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now preserves the exact queued-progress source that caused active-column yield, including whether that deeper cut lives on the pending queue or the worklist.
  - After yield, area selection now tries that exact deeper queued column first instead of falling back to a generic queued-column scan that may choose a different, weaker cut.
  - Added regression coverage in `DigControllerToolSelectionTest` for exact queued-progress selection across pending/worklist sources.
- player-visible changes:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now yield from a valid active cut to the actual deeper queued column that won the progress comparison, instead of drifting to another queued column after the active cut is cleared.
- common bottleneck:
  - active-column yield already compared exact queued progress depth, but the actual replacement step still re-entered generic pending/worklist selection. That meant the controller could surrender a valid active cut for one deeper queued column and then resume on a different queued cut.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - `runClient` manual verification is still required before rotating away from mining. The next visible checks should focus on active yield proving that the exact deeper queued cut is what actually takes over in the real client.

## 2026-03-15 cycle 38
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now treats active-column yield as provisional until a queued replacement actually produces a target.
  - When queued pending/worklist progress looked better but selection produces nothing, the controller restores the previously valid active column instead of leaving it cleared in the work queues.
  - Added regression coverage in `DigControllerToolSelectionTest` to lock yielded-active restoration in place without leaving the same column duplicated in the worklist.
- player-visible changes:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now keep cutting the current valid column when speculative queued-progress preemption does not turn into a real replacement target, instead of drifting into a weaker fallback path.
- common bottleneck:
  - active-column yield was previously decided from queued progress depth before the replacement path was confirmed. If that queued candidate disappeared or became unusable on the real selection pass, area dig had already surrendered a valid active cut.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - `runClient` manual verification is still required before rotating away from mining. The next visible checks should focus on active-column yield restoring the original cut when queued replacement does not materialize in the real client.

## 2026-03-15 cycle 37

- This desktop cycle stayed inside the mining family again and fixed the next shared bottleneck instead of rotating early.
- `DigController` now preserves blocked or yielded active area-column work for later retry while still clearing truly exhausted active columns without requeue.
- The same patch improves at least these utterances together:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
- Validation:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --no-parallel --offline`
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
- Remaining blocker:
  - mining still needs `runClient` manual verification for active-release semantics after reopened-worklist interruption before the desktop lane can rotate.

## 2026-03-16 cycle 77

- feature family: `mining.exact_mined_drop_inventory_counting.v1`
- implementation result:
  - `DigController` now returns exact mined-drop ids from `inventoryTargetForTask(...)` for iron, copper, gold, and lapis ore tasks instead of broad aliases.
  - This aligns ore mining progress, pending recovery, and truthful stop semantics around the same exact drop identity instead of mixing exact-count helpers with broad runtime target names.
  - Added regression coverage in `DigControllerToolSelectionTest` and `DigControllerProgressTest` for exact ore inventory targets.
- player-visible changes:
  - `mine redstone ore near player`
  - `mine lapis ore near player`
  - `mine iron ore near player`
  no longer let broad ore aliases treat processed/compressed carried variants as if they were the mined drop itself.
- common bottleneck:
  - the previous pass made collected-item counting exact, but ore mining still exposed broad inventory target aliases like `iron` and `lapis`. That left exact mined-drop semantics only partially wired through the runtime path.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for exact mined-drop ore inventory targets. This session does not execute or close that step.
## 2026-03-16 cycle 78

- feature family: `mining.exact_mined_drop_inventory_counting.v1`
- implementation result:
  - `DigController` now verifies expected drops with exact item-id matching instead of substring matching, so runtime drop confirmation uses the same exact mined-drop identity as carried-progress counting and ore inventory targets.
  - `InventoryController.matchesExactTargetId(...)` is now public so DigController and inventory progress share one exact-id matcher instead of drifting into parallel semantics.
  - Added regression coverage in `DigControllerToolSelectionTest` for redstone/lapis/raw-iron exact drop matching and for rejecting compressed or processed variants during drop verification.
- player-visible changes:
  - `mine redstone ore near player`
  - `mine lapis ore near player`
  - `mine iron ore near player`
  no longer let `redstone_block`, `lapis_block`, or `iron_ingot` satisfy ore-drop verification or pending recovery as if they were the actual mined drop.
- common bottleneck:
  - the previous two passes made carried-progress counting and ore inventory targets exact, but drop verification still used substring matching through `matchesExpectedDropKey(...)`. That left pending recovery and verified drop handling able to reintroduce broad alias leaks.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for exact mined-drop drop verification. This session does not execute or close that step, and this subtopic has now reached its three automatic passes.
## 2026-03-16 cycle 100
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now chooses overflow-trim focus from the strongest connected local pending-drop cohort instead of defaulting to the newest pending origin.
  - An isolated newest weak drop can therefore no longer hijack retention focus away from nearby burst-mining recovery or other stronger local pending cohorts.
  - Added regression coverage in `DigControllerToolSelectionTest` for cohort-first focus priority and for dropping an isolated newest weak entry while keeping the six local pending clusters.
- player-visible changes:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
  now keep local burst-mining recovery alive through queue overflow even when a newer isolated weak pending drop arrives later.
- common bottleneck:
  - the second pass made queue trimming bounds-aware, but focus could still be anchored on the newest isolated pending origin. That let a weak distant arrival distort trimming decisions away from the strongest local recovery cohort.
- tests:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
- full build:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for cohort-first pending-queue focus. This session does not execute or close that step, and this subtopic has now reached its three automatic passes.

## 2026-03-16 cycle 99
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now scores pending-drop queue retention against the full bounds of a merged recovery cluster instead of only the cluster's representative origin.
  - Queue overflow therefore still treats edge-adjacent recovery as local even after earlier merges moved the remembered origin toward the cluster center.
  - Added regression coverage in `DigControllerToolSelectionTest` for bounds-based retention distance and for treating a cluster edge as local during retention scoring.
- player-visible changes:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
  now keep local burst-mining recovery alive during queue overflow even when the next relevant break is near the edge of a merged local cluster rather than near its representative origin.
- common bottleneck:
  - the first pass made queue trimming value-aware, but locality was still measured from one remembered origin point. That let a real local cluster be undervalued after merges shifted its representative origin inward.
- tests:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
- full build:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for cluster-bounds queue retention. This session does not execute or close that step, and this subtopic is currently on pass 2.

## 2026-03-16 cycle 98
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now trims pending-drop queue overflow by a retention score instead of removing the oldest entry unconditionally.
  - Queue retention now favors nearby burst-mining recovery and higher-unit pending drops when six-entry overflow happens.
  - Added regression coverage in `DigControllerToolSelectionTest` for keeping nearby local recovery over distant weak entries, keeping high-unit pending recovery through queue overflow, and the new retention scoring semantics.
- player-visible changes:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
  now keep local burst-mining pickup work and valuable multi-drop recovery alive longer instead of losing them just because an older pending entry happened to be first in the queue.
- common bottleneck:
  - pending-drop recovery queue overflow still used blind FIFO after the earlier cluster-merging work. That meant local or high-value recovery could still be discarded too early just because some weaker entry happened to be older.
- tests:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
- full build:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for value-aware pending-drop queue trimming. This session does not execute or close that step, and this subtopic is currently on pass 1.

## 2026-03-16 cycle 97
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now stores bounds for merged pending-drop clusters, so a later same-drop break can extend the cluster from its edge even when it is no longer adjacent to the cluster's representative origin.
  - Pending pickup recovery therefore keeps one local cluster alive across short vein-like extensions instead of fragmenting again after the representative origin drifts toward the center.
  - Added regression coverage in `DigControllerToolSelectionTest` for extending a merged pending-drop cluster from its edge after earlier bridge merges.
- player-visible changes:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
  now keep burst-mining pickup recovery on one local cluster through repeated short-vein extensions instead of splitting back into separate clusters once the next break is only adjacent to the cluster edge.
- common bottleneck:
  - the second pass let one bridge drop collapse neighboring pending clusters, but the merged cluster still remembered only one representative origin. That meant later edge-adjacent drops could fail to merge back into the same local cluster.
- tests:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
- full build:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for edge-extending pending-drop cluster bounds. This session does not execute or close that step, and this subtopic has now reached its three automatic passes.

## 2026-03-16 cycle 96
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now merges all adjacent same-drop pending recovery clusters touched by a new bridge drop instead of only merging with the newest matching queue entry.
  - Burst mining therefore collapses fragmented nearby pickup clusters back into one local recovery cluster when a connecting break appears between them.
  - Added regression coverage in `DigControllerToolSelectionTest` for bridge-drop cluster collapse across two neighboring pending recovery clusters.
- player-visible changes:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
  now keep short burst-mining recovery on one local cluster even when a new break connects two previously separate nearby pending-drop clusters.
- common bottleneck:
  - the first pass coalesced one new break with one nearby matching pending entry, but a bridge drop still left two adjacent same-drop clusters fragmented because recovery only merged with the first matching queue entry it found.
- tests:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
- full build:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for bridged pending-drop cluster merge. This session does not execute or close that step, and this subtopic is currently on pass 2.

## 2026-03-16 cycle 95
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now merges adjacent pending-drop recoveries with the same drop key into one local cluster instead of always spending one queue slot per break.
  - New local-cluster retention keeps nearby repeated drops on the pending recovery queue longer before six-entry trimming starts to discard work.
  - Added regression coverage in `DigControllerToolSelectionTest` for same-drop adjacent cluster merge, non-merge cases, and preserving older clusters when a new drop folds into an existing cluster instead of consuming another queue slot.
- player-visible changes:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
  now keep local pickup recovery alive longer during burst mining instead of forgetting nearby earlier drops just because several adjacent breaks filled the pending recovery queue.
- common bottleneck:
  - pending-drop recovery tracked one queue entry per break and only hard-capped the deque at six entries. Burst mining therefore spent queue capacity on nearby equivalent drops that should have been one local recovery cluster.
- tests:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
- full build:
  - `$env:GRADLE_USER_HOME='C:\aipz\ai\.gradle-user-home'; .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for burst pending-drop cluster retention. This session does not execute or close that step, and this subtopic is currently on pass 1.

## 2026-03-16 cycle 94
- feature family: `mining.single_target.break_collect_verify.v1`
- implementation result:
  - `DigController` now prefers pending-drop candidates closest to the original break origin when several matching item entities are available for the same pending recovery.
  - Companion distance is now only a tie-breaker, so pending pickup recovery no longer depends on entity iteration order.
  - Added regression coverage in `DigControllerToolSelectionTest` for preferring the origin-nearest pending-drop candidate and using companion distance only when origin distance ties.
- player-visible changes:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
  now keep origin-anchored pending-drop recovery from drifting to a worse matching candidate when several matching drops sit near the same broken block.
- common bottleneck:
  - origin-based sensing and bounded remote chase were already in place, but final candidate selection still depended on arbitrary entity ordering instead of preferring the drop that best matched the original break location.
- tests:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat test --tests "dev.aicompanion.mod.build.DigControllerToolSelectionTest" --tests "dev.aicompanion.mod.build.DigControllerProgressTest" --tests "dev.aicompanion.mod.action.ActionRegistryDigFallbackTest" --tests "dev.aicompanion.mod.action.ActionRegistryDeicticDigAnchorTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsTest" --tests "dev.aicompanion.mod.dialogue.KoreanIntentHeuristicsRegressionTest" --tests "dev.aicompanion.mod.gather.InventoryControllerTargetMatchingTest" --no-parallel --offline`
- full build:
  - `GRADLE_USER_HOME=C:\aipz\ai\.gradle-user-home .\gradlew.bat build --no-parallel --offline`
  - result: passed
- docs updated:
  - `coordination/DESKTOP_RESULT.md`
  - `PROJECT_STATE.md`
  - `PLANS.md`
  - `STATUS.md`
  - `REMAINING_FIXES.md`
  - `FINAL_REPORT.md`
  - `coordination/BLOCKER.md`
  - `coordination/MANUAL_TEST_CHECKLIST.md`
- blocker:
  - deferred manual client verification is still pending for origin-anchored pending-drop candidate priority. This session does not execute or close that step, and this subtopic has now reached its three automatic passes.
