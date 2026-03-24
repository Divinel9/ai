# CODEX4 메가 지시서 V3 — 품질 완성 (001-300)

## 절대 규칙
1. 질문하지 마라. 판단이 안 되면 가장 안전한 방향으로 구현하라.
2. RegistryLexicon에 키워드 추가 금지. coordination/RULE_REGISTRY_LEXICON.md 참고.
3. 자연어 문자열 직접 삽입 금지. status code만.
4. 빌드 확인 불가 (sandbox 제한). 컴파일 에러 방지에 집중: import 확인, 타입 일치, 존재하는 메서드만 호출.
5. **float 금지 — double만 사용.** float 리터럴(1.0f) 절대 금지.
6. **toShortString() 호출 금지.** toString() 또는 직접 포맷팅 사용.
7. **Box.from() 호출 금지.** new Box() 생성자 사용.
8. **스텁 금지 — 모든 메서드에 실제 로직 구현.** "// TODO" 남기고 넘어가기 금지. 최소한 동작하는 기본 구현 필수.
9. 소유권: gather/Farming*, gather/Animal*, gather/Trade*, gather/Utility*
10. 하드코딩 금지 — 한국어 문자열을 코드에 직접 쓰지 마라. 구체적 금지: ❌ contains("빨리") ❌ has(text, "그거") ❌ static final String[] = {"아니", "싫어"} ❌ map.put("옵시", "흑요석"). 모든 한국어 키워드는 반드시 RegistryLexicon에 등록하고 RegistryLexicon.matchesX(text) 형태로 호출하라. 새 빈 파일 생성 금지 — 기존 스텁 채우기와 배선에 집중.

---

## V3 핵심 원칙
- **새 파일 생성 금지.** 기존 파일의 스텁/빈 메서드를 실체화한다.
- **배선 우선.** 호출되지 않는 헬퍼를 컨트롤러에 연결한다.
- **성능 우선.** 불필요한 계산 제거, 캐싱 적용.
- **안전 우선.** null 가드, try-catch, 범위 검증을 모든 공개 메서드에 추가한다.

---

## 메가 체크리스트
- [x] A-001 ~ A-030: Farming 스텁 실체화
- [x] B-031 ~ B-060: Animal 스텁 실체화
- [x] C-061 ~ C-120: Trade 스텁 실체화
- [ ] D-121 ~ D-180: Utility 스텁 실체화
- [ ] E-181 ~ E-240: 생존 자동화 완전체
- [x] F-241 ~ F-280: 시스템 통합 & 배선
- [x] G-281 ~ G-300: 데이터 검증 & 안전성

> 진행 메모 (2026-03-18): `A-001~A-030` farming V3 스텁/배선 반영 완료. 공통 병목은 field/growth/security/resource helper가 서로 상태를 공유하지 못하고 write-only로 남던 점이었고, 그 surface를 `FarmingTaskController`/`FarmingIntegratorTick`까지 연결했다. `B-031~B-060` animal V3도 census/feed/security/routine helper를 `AnimalTaskController`/`AnimalIntegratorTick` runtime에 연결했고, `C-061~C-120`은 profession/route/calendar/offer/price + decision/watchlist/profit-loss/skill/workstation/wandering-trader/integrator surface까지 `TradeTaskController` summary에 연결했다. `D-121~D-160`은 chest/enchant/brewing/furnace/interaction/map/safe-return/anvil/crafting/grindstone/smithing/light/xp/food storage/auto-eat + emergency/hopper/dispenser/redstone/routine/budget/report/event/history/learning/settings/block interaction/batch/cartography/exploration helper를 실제 계산 로직으로 확장했고, `E-181~E-190`은 survival manager/potion stock/golden apple/totem/creeper/skeleton/warden/end/nether/raid helper의 임계값과 준비 상태 계산을 실제화했다. 이번 사이클에서는 `F-241~F-280`, `G-281~G-300`을 마무리하면서 `CompanionBrain`에 4개 gather 컨트롤러 배선/스태거 틱을 연결하고, farming-animal-trade-utility 간 자원/수요/보고/이벤트/NBT/설정/건강 상태를 통합했으며, 좌표/UUID/NBT/null/try-catch/에러 카운터/자가 복구 surface를 각 컨트롤러와 integrator에 연결했다. 이어서 `D-161~D-180`, `E-191~E-240`에서는 `UtilityTaskController` planning/survival surface에 grindstone/smithing/stonecutter/lighting/cartography/boat/minecart/bed-color/respawn-anchor/campfire/maintenance/resource-budget/batch/achievement helper와 drowning/fall/lava/fire-resist/poison/ender-pearl/evacuation-route/supply-chain/perimeter/storm-shelter/freezing/suffocation/void/swarm + warden/ravager/pillager/cave-spider/elder-guardian/piglin/wither response helper를 실제 분기와 status surface에 추가 배선했고, 남아 있던 owned utility/survival float surface도 `double` 기반 시그니처와 상수로 치환했다. build/test는 V3 지시서 규칙에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가): 이번 배치에서는 선언만 남아 있던 `FarmingFieldCreator`와 `AnimalCensus`를 실제 컨트롤러 런타임에 연결했다. `FarmingTaskController`는 `prepare_farmland`, `plant_crops`의 farmland fallback, managed field가 비어 있는 기본 farming summary에서 동일한 field creation plan surface를 재사용하도록 바뀌었고, `AnimalTaskController`는 census snapshot cache를 추가해 idle summary, integration status, preferred animal target, breeding population count가 같은 census state를 읽도록 정리했다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 2): 이번 배치에서는 `TradeTaskController`에 남아 있던 merchant attempt/success state를 실제 runtime에 연결했다. trade offer 가시성 실패와 best-offer 성공/실패에서 merchant trust 카운터를 기록하도록 바꾸고, idle integration status에 trust를 포함했으며, requested target이 비어 있는 일반 거래에서는 저신뢰 merchant보다 고신뢰 merchant를 우선 고르도록 정렬을 보강했다. `trade:trust:*` status helper가 더 이상 dead code가 아니며 `거래해`, `거래 상태 봐`, `다음 거래 추천해`가 같은 신뢰 surface를 공유한다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 3): 이번 배치에서는 farming/animal/trade 소유 helper의 남은 `float` surface를 `double`로 정리했다. `FarmingCropDiversifier`, `FarmingFieldComparator`, `AnimalHealthTracker`, `AnimalVetCheck`, `TradeReliabilityTracker`의 상수/시그니처/계산식을 `double` 기반으로 바꿔 컨트롤러와 helper 사이 타입 일관성을 맞췄고, 농업 다양성 판단, 밭 비교, 동물 건강 점수, vet 판정, 거래 신뢰도 계산이 더 이상 `float`에 묶이지 않게 했다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 4): 이번 배치에서는 선언만 남아 있던 `HarvestCalendar`와 `NightRoutine`를 실제 컨트롤러 런타임에 연결했다. `FarmingTaskController`는 planting summary, ripe crop 부재 시 대기 summary, 기본 farming summary가 같은 harvest ETA surface를 읽도록 바뀌었고, `UtilityTaskController`는 `use_bed`와 `survival_check`/survival urgent path가 같은 night routine status를 읽도록 정리했다. 이 시점 기준으로 4개 gather 컨트롤러에서는 선언만 있고 호출되지 않는 `private final ... = new ...` helper가 남지 않도록 배선이 정리되었다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 5): 이번 배치에서는 `UtilityTaskController.fail(...)` 공통 실패 경로를 보강했다. `ring_bell`, `play_jukebox`, `toggle_block`, `use_bed`, `fuel_furnace` 실패가 이제 action 단위 learning history, utility event bus, failure report, unified error count/latest report surface를 함께 갱신하며, `utility:failure:*`/`utility:fix:*`/health 상태가 같은 공통 실패 surface에서 이어진다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 6): 이번 배치에서는 `UtilityTaskController`의 bell/jukebox/toggle block 실패 상세를 영어 문장 기반에서 status code 기반으로 정리했다. `utilityOutcomeKind(...)`도 같은 status code를 읽도록 바꿔 `ring_bell`, `play_jukebox`, `toggle_block` 실패 분류가 더 이상 자연어 문장 파싱에 의존하지 않으며, utility block interaction 실패 surface가 코드 기반으로 일관되게 연결된다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 7): 이번 배치에서는 `UtilityTaskController`의 bell/jukebox/toggle/bed/furnace 성공 경로를 공통 success + runtime result surface로 다시 묶었다. `ring_bell`, `play_jukebox`, `toggle_block`, `use_bed`, `fuel_furnace`, 그리고 `completeUtilityAction(...)` 기반 utility action이 더 이상 `latest report`와 `recordRuntimeActionResultForActiveTask(...)`에 서로 다른 문자열을 쓰지 않고, 컨트롤러가 계산한 동일한 status summary를 runtime outcome에도 재사용한다. 그 결과 utility success 분류가 report/history/learning/runtime result 전부에서 같은 status code surface를 공유한다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 8): 이번 배치에서는 `UtilityTaskController.fail(...)`의 survival event bus를 generic `fail`에서 action-aware failure key로 바꿨다. `ring_bell`, `play_jukebox`, `toggle_block`, `use_bed`, `fuel_furnace` 실패가 이제 summary/report/history뿐 아니라 survival recovery event surface에서도 `*_fail` 단위로 분리되어 기록되며, utility failure 후속 학습/복구 경로가 같은 액션 축을 공유한다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 9): 이번 배치에서는 `UtilityTaskController.utilityOutcomeKind(...)`를 code-first prefix matcher로 정리했다. `ring_bell`, `play_jukebox`, `toggle_block`, `use_bed`, `fuel_furnace` outcome 분류가 더 이상 느슨한 substring이나 영어 문장 조각에 기대지 않고, 컨트롤러가 실제로 기록하는 `utility:*`/`furnace:*` status code prefix를 직접 읽는다. bed/furnace는 `bed_not_found`, `sleep_unsafe`, `furnace_not_found`, `furnace_output_retrieved` 같은 세부 outcome도 code 기반으로 나뉜다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 10): 이번 배치에서는 `UtilityTaskController.fail(...)`의 runtime result surface를 공통 failure summary와 정렬했다. 이제 `ring_bell`, `play_jukebox`, `toggle_block`, `use_bed`, `fuel_furnace` 실패는 `lastWorkCycleSummary`/failure report/runtime result가 같은 summary status를 공유하고, outcome 분류만 원래의 detail code를 별도로 읽는다. 그 결과 utility 실패 후 보고 surface와 active task runtime surface가 서로 다른 문자열로 갈라지지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 11): 이번 배치에서는 `UtilityTaskController.normalizeFurnaceFuelTarget(...)`를 shared lexicon resolver에 연결했다. test-visible fuel helper가 더 이상 한국어 literal switch에 기대지 않고 `RegistryLexicon.resolveItem(...)`/`resolveBlock(...)`로 canonical fuel ID를 정규화하며, `coal`/`wood` 계열은 shared vocabulary와 같은 해석 축을 공유한다. 이 시점 기준 `UtilityTaskController` 내부의 직접 한국어 문자열은 제거되었다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 12): 이번 배치에서는 `UtilityTaskController.updateSystemReports()`가 방금 수행한 utility action report를 generic shared-resource status로 덮어쓰지 않도록 정리했다. `recordUtilitySuccessSurface(...)`, `fail(...)`, tick exception 경로가 `lastUtilityReport`를 갱신하고, unified system report는 이 remembered utility report를 우선 재사용한다. 그 결과 `ring_bell`, `play_jukebox`, `toggle_block`, `use_bed`, `fuel_furnace`의 직전 결과가 integration refresh 뒤에도 utility report surface에 남는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 13): 이번 배치에서는 `UtilityTaskController`의 manual action summary 우선순위를 action-first로 재정렬했다. `ring_bell`, `play_jukebox`, `toggle_block`, `use_bed`, `fuel_furnace`가 더 이상 generic automation/routine summary를 먼저 잡지 않고, 각 action helper의 직접 status code(`emitCode(...)`, POI register, wake-up/furnace detail)를 앞세운 뒤 automation/survival/planning status를 fallback으로 읽는다. 그 결과 실제로 수행한 상호작용 결과가 summary surface에 더 직접 남는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 14): 이번 배치에서는 `UtilityReportGenerator`의 degraded detector를 code-first status surface에 맞게 보강했다. unified/system report 생성이 더 이상 `failed/watch/degraded` 같은 영어 조각만 보지 않고 `error`, `invalid`, `missing`, `no_target`, `unsafe`, `low`, `:safe=false`, nested `:status=utility.report.watch`까지 읽는다. 그 결과 `ring_bell`, `play_jukebox`, `toggle_block`, `use_bed`, `fuel_furnace` 실패나 blocked state가 unified utility report에서도 더 정확히 watch 상태로 집계된다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 15): 이번 배치에서는 `UtilitySystemManager`의 compressed system summary를 실제 unified status 형식에 맞게 보강했다. `emitCode(...)`가 이제 priority/health/history/events/report/current utility report를 각각 robust하게 추출하고, `UtilityTaskController`는 여기에 `lastUtilityReport`를 직접 연결한다. 그 결과 `ring_bell`, `play_jukebox`, `toggle_block`, `use_bed`, `fuel_furnace` 직후의 utility system summary도 current action/report 맥락을 잃지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 16): 이번 배치에서는 `UtilitySystemHealthCheck.emitUnifiedCode(...)`의 degraded detector도 code-first status surface에 맞췄다. 이제 unified health summary는 `watch/critical/degraded`뿐 아니라 `error`, `failure`, `invalid`, `missing`, `no_target`, `unsafe`, `blocked`, `low`, `:safe=false` 상태를 함께 읽어 `stabilize`/`recover` action을 계산한다. 그 결과 `ring_bell`, `play_jukebox`, `toggle_block`, `use_bed`, `fuel_furnace`가 code-first 실패로 끝났을 때 health surface도 report surface와 같은 축으로 경고를 낸다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 17): 이번 배치에서는 `UtilityEventBus`, `UtilityHistory`, `UtilitySystemManager`의 recent-context surface를 보강했다. event/history detailed code가 `latest_tick`, `event_count`/`action_count`를 함께 내보내고, `UtilitySystemManager.emitCode(...)`는 이를 실제로 요약한다. 이 과정에서 6-arg system summary 호출과 manager 시그니처도 정렬해 컴파일 위험을 같이 제거했다. 그 결과 `ring_bell`, `play_jukebox`, `toggle_block`, `use_bed`, `fuel_furnace` 직후 시스템 요약이 무엇이 언제 몇 번 일어났는지를 더 직접 유지한다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 18): 이번 배치에서는 `UtilitySurvivalEventBus`와 `UtilitySurvivalManager`의 recent-context surface도 같은 방식으로 보강했다. survival event bus가 `latest_tick`와 `event_count`를 추적하고, survival manager summary는 이를 `events`, `event_tick`, `event_count`로 직접 싣는다. 그 결과 익사/낙사/용암/워든/약탈자/피글린 같은 연속 위협 대응이 survival summary에서도 최신 event 맥락을 더 직접 유지한다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 19): 이번 배치에서는 `UtilitySurvivalEventBus.publish(String)` 경로를 실제 recorded event surface로 정리했다. simple publish도 이제 recent event list와 count map에 남고, `UtilityTaskController`는 utility success/failure survival event를 world tick과 함께 발행한다. 그 결과 survival recent-event summary가 synthetic counter가 아니라 실제 runtime publish 시각과 retained event history를 기준으로 동작한다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 20): 이번 배치에서는 `UtilityLearningTracker`와 `UtilityTaskController`의 learning surface를 action-aware하게 연결했다. learning tracker가 이제 current action 기준 `attempts/success/rate/top/level` summary를 직접 만들고, utility automation surface는 전체 학습률 대신 현재 action의 학습 상태를 읽는다. 그 결과 `ring_bell`, `play_jukebox`, `toggle_block`, `use_bed`, `fuel_furnace`가 각각의 성공/실패 축에서 학습 효율을 더 직접 드러낸다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 21): 이번 배치에서는 `UtilitySystemCodec.emitUnifiedCode(...)`를 current utility report 맥락까지 드러내는 snapshot surface로 보강했다. unified codec summary가 이제 usage/shared/systems/errors count만 보여 주지 않고 latest event와 encoded utility report status를 함께 싣는다. 그 결과 utility snapshot/serialization surface도 `ring_bell`, `play_jukebox`, `toggle_block`, `use_bed`, `fuel_furnace` 직후의 current utility 상태를 덜 잃는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 22): 이번 배치에서는 `UtilityAlertSystem`, `UtilityFailureReport`, `UtilityTaskController`의 generic alert/failure surface를 current utility context에 연결했다. alert helper는 이제 count만이 아니라 priority/cooldown/active/detail을 함께 계산하고, failure helper는 current detail에서 `missing_resource`/`blocked`/`unsafe`/`low_supply`를 분기해 fix까지 포함한다. `UtilityTaskController`는 이 둘에 `lastUtilityReport` 기반 current context를 직접 넘긴다. 그 결과 `ring_bell`, `play_jukebox`, `toggle_block`, `use_bed`, `fuel_furnace`의 alert/failure summary가 generic count surface에 머물지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 23): 이번 배치에서는 `UtilitySettings`, `UtilitySurvivalConfig`, `UtilityTaskController`의 settings/config surface를 current-action/current-event-aware하게 연결했다. utility settings summary는 active system/enabled/mode를 current action과 current utility context에서 계산하고, survival config summary는 latest survival event를 바탕으로 현재 focus threshold를 직접 드러낸다. 그 결과 `use_bed`, `fuel_furnace`, `toggle_block`와 `lava`, `fall`, `warden`, `sleep` 계열 위협 대응이 같은 generic 설정 문자열에 묻히지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 24): 이번 배치에서는 `UtilityPriorityManager`와 `UtilityTaskController`의 priority surface를 current utility context와 failure pressure에 연결했다. priority helper는 이제 current action의 기본 위험도, 누적 failure 압력, current utility report의 `unsafe`/`missing`/`fuel`/`night`/`redstone`/`jukebox` 계열 신호를 함께 읽어 `score`, `pressure`, `focus`, `next`, `mode`를 계산한다. `UtilityTaskController`는 `lastUtilityReport` 기반 current context를 먼저 만든 뒤 priority helper에 직접 넘긴다. 그 결과 `ring_bell`, `play_jukebox`, `toggle_block`, `use_bed`, `fuel_furnace`의 우선순위 summary도 더 이상 단순 `top/score` 포장에 머물지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 25): 이번 배치에서는 `UtilityRoutinePlanner`와 `UtilityTaskController`의 routine surface를 current utility context와 failure pressure에 연결했다. routine helper는 이제 morning/evening/inventory/equipment/base-patrol/resource/building/farm/animal/daily-report 경로에서 `mode`, `focus`, `pressure`, `context`를 계산하고, `UtilityTaskController`는 `currentUtilityContext`와 `utilityFailureCount`를 모든 routine call에 직접 넘긴다. 그 결과 `use_bed`, `fuel_furnace`, `toggle_block`, `ring_bell`, `play_jukebox`가 routine summary에서도 generic resource count 문자열에 묻히지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 26): 이번 배치에서는 `UtilityResourceBudget`, `UtilityBatchProcessor`, `UtilityMaintenanceSchedule`, `UtilityTaskController`의 planning surface를 current action/context/failure pressure에 연결했다. budget helper는 reserve risk와 required budget을 action/context별로 계산하고, batch helper는 degraded context에서 concurrency/mode/focus를 조정하며, maintenance helper는 pressure에 따라 다음 maintenance tick과 focus를 앞당긴다. `UtilityTaskController`는 planning 단계에서 `requestedAction`, `planningContext`, `utilityFailureCount`를 이 세 helper에 직접 넘기고, budget 계산 중복도 제거했다. 그 결과 `use_bed`, `fuel_furnace`, `toggle_block`, `ring_bell`, `play_jukebox`의 planning summary도 같은 degraded pressure surface를 공유한다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 27): 이번 배치에서는 `UtilityFallbackFinder`와 `UtilityTaskController`의 fallback surface를 current report/failure pressure에 연결했다. fallback helper는 이제 `retreat`/`shelter`/`refuel`/`nearest`/`craft`/`reset_route`를 current action과 context에서 고르고, fallback summary에 `pressure`, `focus`, `reason`까지 포함한다. `UtilityTaskController`는 `ring_bell`, `play_jukebox`, `toggle_block`, `fuel_furnace`의 no-target/no-fuel 경로에서 `lastUtilityReport` 기반 context와 `utilityFailureCount`를 fallback helper에 직접 넘긴다. 그 결과 interaction/furnace 복구 요약도 generic fallback 문자열에 머물지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 28): 이번 배치에서는 `UtilityInteractionMemory`, `UtilityReturnNavigator`, `UtilityChainExecutor`, `UtilityTaskController`의 post-action continuity surface를 current action/context/failure pressure에 연결했다. interaction memory helper는 `focus`/`memory`/`pressure`를 같이 싣고, return helper는 `direction`/`eta`/`mode`/`track`까지 담으며, chain helper는 `mode`/`focus`/`pressure`를 current context에서 계산한다. `UtilityTaskController`는 `ring_bell`, `play_jukebox`, `toggle_block`, `use_bed`, `fuel_furnace`의 interaction/return/chain 경로에 `lastUtilityReport` 기반 context와 `utilityFailureCount`를 직접 넘긴다. 그 결과 상호작용 직후 후속 복귀/연쇄 요약도 generic continuation code에 머물지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 29): 이번 배치에서는 `UtilityPoiAutoRegister`, `UtilityRedstoneRegistry`, `UtilityFurnaceManager`, `UtilityJukeboxManager`, `UtilityTaskController`의 registration/device-state surface를 current action/context/failure pressure에 연결했다. poi helper는 `focus`/`mode`/`pressure`를 싣고, redstone registry는 `mode`/`focus`를 current utility context에서 계산하며, furnace/jukebox helper도 current context에 맞는 `mode`와 `focus`를 함께 내보낸다. `UtilityTaskController`는 `ring_bell`, `play_jukebox`, `toggle_block`, `use_bed`, `fuel_furnace`의 poi/device/furnace/jukebox 요약 경로에 `lastUtilityReport` 기반 context와 `utilityFailureCount`를 직접 넘긴다. 그 결과 POI 등록과 device state 요약도 더 이상 flat registry code에 머물지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 30): 이번 배치에서는 `UtilityBlockInteractor`, `UtilityWeatherResponse`, `AutoSleepController`, `NightRoutineController`, `UtilityTaskController`의 sleep/environment/interact surface를 current context/failure pressure에 연결했다. block helper는 `mode`/`focus`/`pressure`를 current interaction context에서 계산하고, weather helper는 `shelter`/`night`/`steady` mode를, auto-sleep/night-routine helper는 각각 `mode`/`focus`를 current sleep context에서 계산한다. `UtilityTaskController`는 `toggle_block`과 `use_bed` 경로에서 `lastUtilityReport` 기반 context와 `utilityFailureCount`를 이 helper들에 직접 넘긴다. 그 결과 블록 상호작용과 수면/날씨 요약도 얇은 단일 code surface에 머물지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 31): 이번 배치에서는 `UtilityMapManager`, `UtilityCompassManager`, `UtilityClockManager`, `UtilitySignManager`, `UtilityTaskController`의 planning navigation/time surface를 current planning context와 failure pressure에 연결했다. map/compass/clock/sign helper는 이제 각각 `mode`/`focus`/`pressure`를 current planning context에서 계산하고, `UtilityTaskController`는 planning status에서 `planningContext`와 `utilityFailureCount`를 이 helper들에 직접 넘긴다. 그 결과 `use_bed`, `fuel_furnace`, `toggle_block`, `ring_bell`, `play_jukebox`의 planning support summary도 generic navigation/time code에 머물지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 32): 이번 배치에서는 `UtilityRepairAdvisor`, `UtilityXpManager`, `UtilityEnderChestManager`, `UtilityTaskController`의 maintenance/resource-ready surface를 current context와 failure pressure에 연결했다. repair helper는 `mode`/`focus`/`pressure`를 current repair context에서 계산하고, xp helper는 `prepare`/`reserve`/`rebuild` mode를, ender chest helper는 `store`/`secure`/`restock` mode를 current planning context에서 계산한다. `UtilityTaskController`는 `tickRepair()`와 planning status에서 `repairContext` 또는 `planningContext`와 `utilityFailureCount`를 이 helper들에 직접 넘긴다. 그 결과 유지보수와 자원 준비 요약도 generic maintenance code에 머물지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 33): 이번 배치에서는 `UtilityAchievements`, `UtilityBedColorManager`, `UtilityCartographyManager`, `UtilityTaskController`의 planning support surface를 current planning context와 failure pressure에 연결했다. achievement/bed-color/cartography helper는 이제 각각 `mode`/`focus`/`pressure`를 current planning context에서 계산하고, `UtilityTaskController`는 planning status에서 `planningContext`와 `utilityFailureCount`를 이 helper들에 직접 넘긴다. 그 결과 `use_bed`, `fuel_furnace`, `toggle_block`, `ring_bell`, `play_jukebox`의 support summary도 generic achievement/bed/cartography code에 머물지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 34): 이번 배치에서는 `UtilityAnvilController`, `UtilityBrewingController`, `UtilityCraftingOptimizer`, `UtilityChestOrganizer`, `UtilityTaskController`의 workshop surface를 current context와 failure pressure에 연결했다. anvil/brewing/crafting/chest helper는 이제 각각 `mode`/`focus`/`pressure`를 current workshop context에서 계산하고, `UtilityTaskController`는 `tickOrganizeInventory()`, `tickBrew()`, planning status에서 local context나 `planningContext`와 `utilityFailureCount`를 이 helper들에 직접 넘긴다. 그 결과 `organize_inventory`, `brew_potion`, `use_bed`, `fuel_furnace`의 workshop summary도 generic workshop code에 머물지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 35): 이번 배치에서는 `UtilityLightingPlanner`, `UtilityMinecartTransport`, `UtilityBoatNavigation`, `UtilityCampfireCooking`, `UtilityRespawnAnchorManager`, `UtilityTaskController`의 planning environment/travel surface를 current planning context와 failure pressure에 연결했다. lighting/transport/campfire/respawn-anchor helper는 이제 각각 `mode`/`focus`/`pressure`를 current planning context에서 계산하고, `UtilityTaskController`는 planning status에서 `planningContext`와 `utilityFailureCount`를 이 helper들에 직접 넘긴다. 그 결과 `use_bed`, `fuel_furnace`, `toggle_block`, `ring_bell`, `play_jukebox`의 environment/travel support summary도 generic travel code에 머물지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 36): 이번 배치에서는 `UtilitySmithingPlanner`, `UtilityStonecutterOptimizer`, `UtilityGrindstoneEvaluator`, `UtilitySurvivalBriefing`, `UtilityTaskController`의 tool/prep surface를 current context와 failure pressure에 연결했다. smithing/stonecutter/grindstone helper는 이제 각각 `mode`/`focus`/`pressure`를 current planning context에서 계산하고, survival briefing helper도 `mode`/`focus`를 survival context에서 계산한다. `UtilityTaskController`는 planning status와 survival review에서 각각 `planningContext` 또는 `lastUtilityReport` 기반 context와 `utilityFailureCount`를 이 helper들에 직접 넘긴다. 그 결과 tool/prep summary도 generic smithing/stonecut/grindstone/briefing code에 머물지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 37): 이번 배치에서는 `UtilityEnchantController`, `UtilityFoodStorageManager`, `UtilityFoodSharingController`, `UtilityFoodQualityRanker`, `UtilityTaskController`의 enchant/food-support surface를 current context와 failure pressure에 연결했다. enchant helper는 이제 `mode`/`focus`/`pressure`를 current enchant/planning context에서 계산하고, food storage/share/quality helper도 survival context에서 각각 `mode`/`focus`를 계산한다. `UtilityTaskController`는 `tickEnchant()`, planning status, survival support 경로에서 `lastUtilityReport` 또는 action/score 기반 context와 `utilityFailureCount`를 이 helper들에 직접 넘긴다. 그 결과 enchant/food support summary도 generic enchant/food code에 머물지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 38): 이번 배치에서는 `UtilityXpController`, `UtilitySurvivalPhantomResponse`, `UtilityNightSurvival`, `UtilitySafeReturn`, `UtilityTaskController`의 survival action-status surface를 current survival context와 failure pressure에 연결했다. xp helper는 이제 `pressure`/`mode`/`focus`를 current survival context에서 계산하고, phantom/night/return helper도 각각 같은 context 기반 `mode`/`focus`를 함께 내보낸다. `UtilityTaskController`는 survival review에서 `survivalContext`를 만들고 `sleep_or_cover`, `return_home`, phantom 대응, xp reserve 경로에 `lastUtilityReport` 기반 context와 `utilityFailureCount`를 이 helper들에 직접 넘긴다. 그 결과 밤 대응, 팬텀 대응, 안전 귀환, XP 준비 요약도 generic survival code에 머물지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-18 추가 39): 이번 배치에서는 `UtilityAutoEat`, `UtilityResourceAlert`, `UtilityThirstSimulator`, `UtilityTemperatureSimulator`, `UtilityDeathPrevention`, `UtilityRespawnPrep`, `UtilityTaskController`의 survival prevention/resource-prep surface를 current survival context와 failure pressure에 연결했다. auto-eat/resource/thirst/temperature helper는 이제 각각 `mode`/`focus`/`pressure`를 current survival context에서 계산하고, death-prevention/respawn helper도 같은 context 기반 `state`/`mode`/`focus`를 함께 내보낸다. `UtilityTaskController`는 survival review 초반에 `survivalBaseContext`를 만들고 supply/threat/urgent/recovery 경로에서 이 context와 `utilityFailureCount`를 helper들에 직접 넘긴다. 그 결과 먹을 것 보충, 자원 부족 경고, 갈증/온도 대응, 죽음 방지, 리스폰 준비 요약도 generic survival code에 머물지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-19 추가 40): 이번 배치에서는 `UtilityExplorationChecklist`, `UtilityBrewingAutoController`, `UtilityDailyRoutine`, `UtilityWeeklyPlanner`, `UtilitySeasonAdapter`, `UtilityMultiBaseManager`, `UtilitySurvivalIntegratorTick`, `UtilityTaskController`의 survival continuity/recovery surface를 current recovery context와 failure pressure에 연결했다. exploration/brewing/routine/weekly/season/base/integrator helper는 이제 각각 `mode`/`focus`/`pressure`를 current recovery context에서 계산하고, `UtilityTaskController`는 action/recovery 경로에서 `survivalContext` 또는 `recoveryContext`와 `utilityFailureCount`를 이 helper들에 직접 넘긴다. 그 결과 탐험 준비, 자동 양조, 일일 루틴, 주간 계획, 시즌 적응, 귀환 base 추천, integrator tick 요약도 generic survival continuation code에 머물지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-19 추가 41): 이번 배치에서는 `UtilityFoodEmergencySourcing`, `UtilityFoodStockTarget`, `FoodSecurityReporter`, `UtilitySurvivalManager`, `UtilityTaskController`의 survival supply/status surface를 current survival context와 failure pressure에 연결했다. emergency sourcing, stock target, reserve monitor, food security, survival system manager helper는 이제 각각 `mode`/`focus`/`pressure`를 current supply/recovery context에서 계산하고, `UtilityTaskController`는 `survivalBaseContext`와 `recoveryContext`, 그리고 `utilityFailureCount`를 이 helper들에 직접 넘긴다. 그 결과 비상 식량 확보, 식량 목표, reserve 경고, food security, survival system summary도 generic supply code에 머물지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-19 추가 42): 이번 배치에서는 `UtilitySurvivalLearner`, `UtilitySurvivalEventBus`, `UtilitySurvivalConfig`, `UtilitySurvivalSkillTracker`, `SelfSufficiencyReport`, `UtilityTaskController`의 survival telemetry/report surface를 current context와 failure pressure에 연결했다. learner/event/config/skill/self-sufficiency helper는 이제 각각 `mode`/`focus`/`pressure`를 current telemetry/recovery context에서 계산하고, `UtilityTaskController`는 `survivalTelemetryContext`와 `recoveryContext`, 그리고 `utilityFailureCount`를 이 helper들에 직접 넘긴다. 그 결과 학습 상태, 이벤트 요약, 생존 설정, 생존 스킬, 자급자족 리포트도 generic telemetry code에 머물지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-19 추가 43): 이번 배치에서는 `AutoEvacuation`, `EmergencyKit`, `UtilityEmergencyResponse`, `UtilityShelterUrgencyScorer`, `UtilityTaskController`의 survival urgent-response surface를 current survival context와 failure pressure에 연결했다. evacuation/kit/emergency/shelter helper는 이제 각각 `mode`/`focus`/`pressure`를 current urgent context에서 계산하고, `UtilityTaskController`는 `use_bed` runtime과 survival review의 urgent path에서 `lastUtilityReport` 또는 `survivalContext`, 그리고 `utilityFailureCount`를 이 helper들에 직접 넘긴다. 그 결과 자동 대피, 응급키트 부족, 화재/폭발 대응, 잠자리 확보 우선순위도 generic urgent code에 머물지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-19 추가 44): 이번 배치에서는 `UtilitySurvivalHungerResponse`, `UtilityFoodSlaughterDecider`, `UtilitySurvivalWaterBucket`, `UtilitySurvivalHostileProtocol`, `UtilitySurvivalTotemPriority`, `UtilitySurvivalGoldenApple`, `UtilitySurvivalArmorAlert`, `UtilityTaskController`의 survival combat-sustain surface를 current survival context와 failure pressure에 연결했다. hunger/slaughter/water/hostile/totem/apple/armor helper는 이제 각각 `mode`/`focus`/`pressure`를 current combat-sustain context에서 계산하고, `UtilityTaskController`는 supply/threat/preparedness/action 경로에서 `survivalBaseContext` 또는 `survivalContext`, 그리고 `utilityFailureCount`를 이 helper들에 직접 넘긴다. 그 결과 굶주림 대응, 가축 도축 판단, 물양동이 준비, 적대몹 대응, 토템 장착, 황금사과 비축, 방어구 경고도 generic combat/sustain code에 머물지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-19 추가 45): 이번 배치에서는 `UtilitySurvivalFireResistance`, `UtilitySurvivalPiglinManagement`, `UtilitySurvivalWitherPrep`, `UtilitySurvivalEnderPearl`, `UtilitySurvivalSupplyChain`, `UtilitySurvivalPerimeterTorch`, `UtilitySurvivalEvacuationRoute`, `UtilityTaskController`의 survival readiness/network surface를 current survival context와 failure pressure에 연결했다. fire/piglin/wither/ender-pearl/supply-chain/perimeter/evacuation helper는 이제 각각 `mode`/`focus`/`pressure`를 current readiness-network context에서 계산하고, `UtilityTaskController`는 preparedness 경로에서 `survivalBaseContext`와 `utilityFailureCount`를 이 helper들에 직접 넘긴다. 그 결과 화염 저항 준비, 피글린 대응, 위더 준비, 엔더진주 탈출, 식량 보급선, perimeter lighting, 대피 경로 요약도 generic survival code에 머물지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-19 추가 46): 이번 배치에서는 `UtilitySurvivalStormShelter`, `UtilitySurvivalFreezingResponse`, `UtilitySurvivalSuffocationEscape`, `UtilitySurvivalVoidPrevention`, `UtilitySurvivalDrowningPrevention`, `UtilitySurvivalFallDamagePrevention`, `UtilitySurvivalLavaResponse`, `UtilitySurvivalPoisonResponse`, `UtilityTaskController`의 survival environment-hazard surface를 current survival context와 failure pressure에 연결했다. storm/freezing/suffocation/void/drowning/fall/lava/poison helper는 이제 각각 `mode`/`focus`/`pressure`를 current hazard context에서 계산하고, `UtilityTaskController`는 environment hazard 경로에서 `survivalBaseContext`와 `utilityFailureCount`를 이 helper들에 직접 넘긴다. 그 결과 폭풍 대피, 한랭 대응, 질식 탈출, void 방지, 익사 방지, 낙하 대응, 용암 대응, 독 대응도 generic hazard code에 머물지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.
> 진행 메모 (2026-03-19 추가 47): 이번 배치에서는 `UtilitySurvivalCreeperDistance`, `UtilitySurvivalSkeletonDodge`, `UtilitySurvivalBlazeDodge`, `UtilitySurvivalGhastDeflect`, `UtilitySurvivalGuardianDodge`, `UtilitySurvivalWitchDodge`, `UtilitySurvivalVindicatorResponse`, `UtilitySurvivalRavagerResponse`, `UtilityTaskController`의 survival specialized-threat surface를 current survival context와 failure pressure에 연결했다. creeper/skeleton/blaze/ghast/guardian/witch/vindicator/ravager helper는 이제 각각 `mode`/`focus`/`pressure`를 current threat context에서 계산하고, `UtilityTaskController`는 specialized threat 경로에서 `survivalBaseContext`와 `utilityFailureCount`를 이 helper들에 직접 넘긴다. 그 결과 폭발 회피, 화살 회피, blaze 대응, ghast 반사, guardian 시야 차단, witch 거리 유지, vindicator 대응, ravager 회피도 generic threat code에 머물지 않는다. build/test는 현재 세션 사용자 지시에 따라 시도하지 않음.

---

## A. Farming 스텁 실체화 (001-030)

### 001. FarmingBoneMealController 뼛가루 자동 사용
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingBoneMealController.java
- **작업**: 인벤토리에서 뼛가루(Items.BONE_MEAL) 탐색. 성장 중인 작물 중 가장 성숙도가 낮은 것에 사용. 뼛가루 부족 시 뼈→뼛가루 제작 제안
- **상수**: BONE_MEAL_RESERVE_MIN = 8, MATURITY_THRESHOLD_FOR_BOOST = 3, BONE_MEAL_USE_INTERVAL_TICKS = 10
- **의존**: FarmingGrowthMonitor

### 002. FarmingSecuritySystem 농장 보안 시스템
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingSecuritySystem.java
- **작업**: 울타리 완전성 검사(FarmingFenceChecker 연동), 몹 침입 감지(반경 내 적대몹/동물 스캔), 횃불 배치 상태 확인. 보안 점수(0.0~1.0) 반환
- **상수**: FENCE_CHECK_INTERVAL = 200, MOB_SCAN_RADIUS = 24.0, MIN_LIGHT_LEVEL = 8, SECURITY_GOOD_THRESHOLD = 0.8
- **의존**: FarmingFenceChecker, FarmingLightManager

### 003. FarmingFieldCreator 밭 생성 로직
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingFieldCreator.java
- **작업**: 평탄한 지역 탐색, 흙 블록 확인, 괭이로 경작, 수원 배치(4블록마다 물), 씨앗 심기 순서 실행. 밭 크기는 9x9 기본
- **상수**: DEFAULT_FIELD_SIZE = 9, WATER_SPACING = 4, TILL_RANGE = 4.0, MIN_FLAT_AREA = 81
- **의존**: FarmingSoilAnalyzer

### 004. FarmingFieldManager 밭 관리 허브
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingFieldManager.java
- **작업**: 등록된 밭 목록 관리(추가/제거/조회). 밭별 상태(활성/휴경/파손) 추적. 가장 가까운 밭 찾기, 밭별 작물 종류 기록
- **상수**: MAX_FIELDS = 20, FIELD_STATUS_CHECK_INTERVAL = 400, FIELD_ABANDONMENT_TICKS = 72000
- **의존**: FarmingFieldCreator

### 005. FarmingGrowthMonitor 작물 성장 모니터
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingGrowthMonitor.java
- **작업**: 등록된 밭의 작물 성장 단계를 주기적으로 스캔. BlockState의 age 프로퍼티 읽기. 성숙 작물 수, 평균 성장도, 예상 수확 시각 계산
- **상수**: GROWTH_SCAN_INTERVAL = 100, WHEAT_MAX_AGE = 7, CARROT_MAX_AGE = 7, POTATO_MAX_AGE = 7
- **의존**: 없음

### 006. FarmingGrowthPredictor 성장 시간 예측
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingGrowthPredictor.java
- **작업**: 작물별 평균 성장 시간 기록. 현재 성장 단계에서 완전 성숙까지 남은 틱 수 예측. 바이옴/조명/수분 보정
- **상수**: BASE_GROWTH_TICKS = 1200.0, LIGHT_BONUS_FACTOR = 0.1, HYDRATION_BONUS_FACTOR = 0.15, PREDICTION_HISTORY_SIZE = 20
- **의존**: FarmingGrowthMonitor

### 007. FarmingIrrigationChecker 관개 상태 검사
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingIrrigationChecker.java
- **작업**: 밭의 각 경작 블록이 4블록 이내에 수원이 있는지 확인. 건조 블록(습한 상태 아닌 farmland) 리스트 반환. 관개율(습윤/전체) 계산
- **상수**: HYDRATION_RANGE = 4, DRY_FARMLAND_PENALTY = 0.5, FULL_HYDRATION_BONUS = 0.2
- **의존**: 없음

### 008. FarmingCropRotationPlanner 작물 순환 계획
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingCropRotationPlanner.java
- **작업**: 연속 재배 시 수확량 감소를 방지하는 작물 순환 계획 생성. 밀→당근→감자→비트루트 등 순환 패턴 추천
- **상수**: ROTATION_CYCLE_LENGTH = 4, SAME_CROP_PENALTY = 0.1, ROTATION_BONUS = 0.15
- **의존**: FarmingFieldManager

### 009. FarmingHarvestTimingOptimizer 수확 시기 최적화
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingHarvestTimingOptimizer.java
- **작업**: 전체 밭에서 성숙 작물 비율이 임계값 이상일 때 수확 시작 추천. 부분 수확 vs 전체 수확 판단
- **상수**: HARVEST_THRESHOLD_RATIO = 0.8, PARTIAL_HARVEST_MIN = 0.5, HARVEST_PRIORITY_SCORE = 0.7
- **의존**: FarmingGrowthMonitor

### 010. FarmingSeedBank 종자 은행
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingSeedBank.java
- **작업**: 수확 후 종자 자동 비축. 종류별 최소 보유량 유지. 부족 시 수확물에서 종자 추출(밀→밀 종자). 잉여 종자 거래 추천
- **상수**: MIN_SEED_RESERVE = 32, SEED_FROM_HARVEST_RATIO = 0.3, SURPLUS_TRADE_THRESHOLD = 128
- **의존**: 없음

### 011. FarmingSoilAnalyzer 토양 분석기
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingSoilAnalyzer.java
- **작업**: 지역의 블록 타입 분석(흙/모래/점토/돌). 경작 가능 블록 비율 계산. 최적 밭 위치 추천
- **상수**: SOIL_SCAN_RADIUS = 32.0, FARMABLE_BLOCK_SCORE = 1.0, SAND_PENALTY = 0.3, STONE_PENALTY = 0.0
- **의존**: 없음

### 012. FarmingSoilQualityTracker 토양 품질 추적
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingSoilQualityTracker.java
- **작업**: 밭별 토양 품질 점수 유지. 연속 재배 시 품질 감소, 휴경 시 회복. 퇴비 사용 시 즉시 개선
- **상수**: QUALITY_DECAY_PER_HARVEST = 0.02, FALLOW_RECOVERY_PER_DAY = 0.05, COMPOST_BOOST = 0.15, MAX_QUALITY = 1.0
- **의존**: FarmingFieldManager

### 013. FarmingFenceChecker 울타리 검사
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingFenceChecker.java
- **작업**: 밭 경계의 울타리/벽 블록 완전성 검사. 끊긴 구간(2블록 이상 연속 누락) 감지. 수리 필요 위치 리스트 반환
- **상수**: FENCE_GAP_THRESHOLD = 2, FENCE_CHECK_HEIGHT = 2, GATE_IS_VALID_FENCE = true
- **의존**: 없음

### 014. FarmingFenceAutoRepair 울타리 자동 수리
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingFenceAutoRepair.java
- **작업**: FarmingFenceChecker가 감지한 끊긴 구간에 인벤토리의 울타리 블록 자동 배치. 재료 부족 시 제작 또는 알림
- **상수**: REPAIR_PRIORITY = 0.6, MAX_REPAIR_PER_TICK = 3, FENCE_CRAFT_THRESHOLD = 4
- **의존**: FarmingFenceChecker

### 015. FarmingLightManager 밭 조명 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingLightManager.java
- **작업**: 밭 내 조명 부족 지점(레벨 < 8) 감지. 횃불/랜턴 배치 최적 위치 계산(4블록 간격). 자동 배치 실행
- **상수**: MIN_LIGHT_FOR_GROWTH = 8, TORCH_SPACING = 4, MAX_TORCHES_PER_FIELD = 12
- **의존**: 없음

### 016. FarmingWeatherImpact 날씨 영향 분석
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingWeatherImpact.java
- **작업**: 비(성장 가속), 천둥(낙뢰 위험), 맑음(기본 성장)별 농업 영향 계산. 날씨에 따른 행동 추천(비 올 때 야외 작업)
- **상수**: RAIN_GROWTH_BONUS = 0.2, THUNDER_RISK_PENALTY = 0.3, CLEAR_WEATHER_BASELINE = 1.0
- **의존**: 없음

### 017. FarmingCompostManager 퇴비 관리자
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingCompostManager.java
- **작업**: 컴포스터(Blocks.COMPOSTER) 위치 추적. 유기물(종자, 잡초, 작물 부산물) 투입 로직. 뼛가루 수확 로직
- **상수**: COMPOST_SCAN_RADIUS = 16.0, COMPOSTABLE_ITEM_CHANCE = 0.65, BONE_MEAL_OUTPUT_LEVEL = 7
- **의존**: 없음

### 018. FarmingCropValueRanker 작물 가치 순위
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingCropValueRanker.java
- **작업**: 작물별 가치(식량 회복, 거래 가격, 성장 속도, 수확량) 종합 순위 산출. 현재 상황에 최적 작물 추천
- **상수**: FOOD_VALUE_WEIGHT = 0.3, TRADE_VALUE_WEIGHT = 0.3, GROWTH_SPEED_WEIGHT = 0.2, YIELD_WEIGHT = 0.2
- **의존**: 없음

### 019. FarmingHarvestBasket 수확 바구니 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingHarvestBasket.java
- **작업**: 수확한 작물을 종류별로 분류. 종자/식량/거래용으로 자동 분배. 인벤토리 슬롯 최적화
- **상수**: SEED_RESERVE_RATIO = 0.3, FOOD_RESERVE_RATIO = 0.4, TRADE_RATIO = 0.3, SORT_INTERVAL = 50
- **의존**: 없음

### 020. FarmingPathOptimizer 농작업 경로 최적화
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingPathOptimizer.java
- **작업**: 밭 내 심기/수확 시 이동 경로 최적화. 지그재그 패턴(행별 방향 교대)으로 최소 이동 거리 경로 생성
- **상수**: ROW_DIRECTION_ALTERNATE = true, PATH_RECALC_INTERVAL = 50, SKIP_EMPTY_ROWS = true
- **의존**: 없음

### 021. FarmingReplantPrioritizer 재심기 우선순위
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingReplantPrioritizer.java
- **작업**: 수확 후 빈 경작지의 재심기 우선순위 결정. 수원 근처 우선, 중앙 우선, 작물 순환 고려
- **상수**: WATER_PROXIMITY_BOOST = 0.3, CENTER_BOOST = 0.1, ROTATION_COMPLIANCE_BOOST = 0.2
- **의존**: FarmingCropRotationPlanner

### 022. FarmingStatsCollector 농업 통계 수집
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingStatsCollector.java
- **작업**: 총 수확량, 작물별 수확량, 평균 성장 시간, 밭 이용률, 시간당 수확량 등 통계 수집 및 기록
- **상수**: STATS_UPDATE_INTERVAL = 600, HISTORY_SIZE = 100, YIELD_MOVING_AVERAGE_WINDOW = 10
- **의존**: 없음

### 023. FarmingResourceBudget 농업 자원 예산
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingResourceBudget.java
- **작업**: 농업에 필요한 자원(종자, 뼛가루, 횃불, 울타리, 도구) 예산 계산. 현재 보유량 대비 부족분 산출
- **상수**: TOOL_DURABILITY_RESERVE = 50, SEED_BUDGET_PER_FIELD = 81, TORCH_BUDGET_PER_FIELD = 12
- **의존**: 없음

### 024. FarmingReportGenerator 농업 보고서 생성
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingReportGenerator.java
- **작업**: 밭 현황, 수확 예상 시기, 자원 상태, 보안 상태를 종합한 보고서 생성. 상태 코드 기반 요약
- **상수**: REPORT_MAX_FIELDS = 10, REPORT_REFRESH_INTERVAL = 1200, SUMMARY_MAX_ITEMS = 8
- **의존**: FarmingFieldManager, FarmingStatsCollector

### 025. FarmingToolManager 농기구 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingToolManager.java
- **작업**: 괭이 내구도 추적, 교체 시기 알림, 인벤토리에서 최적 괭이 선택(재질별 효율). 괭이 없으면 제작 태스크 생성
- **상수**: HOE_DURABILITY_WARNING = 20, WOOD_HOE_EFFICIENCY = 0.5, IRON_HOE_EFFICIENCY = 0.8, DIAMOND_HOE_EFFICIENCY = 1.0
- **의존**: 없음

### 026. FarmingModeSelector 농업 모드 선택
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingModeSelector.java
- **작업**: 자동/반자동/수동 농업 모드 선택. 자동=완전 자율, 반자동=수확만 자율, 수동=명령만. 자율 레벨 연동
- **상수**: MODE_AUTO = 2, MODE_SEMI = 1, MODE_MANUAL = 0, MODE_CHANGE_COOLDOWN = 200
- **의존**: 없음

### 027. FarmingSeasonAdvisor 계절 어드바이저
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingSeasonAdvisor.java
- **작업**: 게임 일수 기반 가상 계절 시스템. 계절별 추천 작물, 성장 보정, 활동 추천. 바이옴별 계절 효과 차별화
- **상수**: SEASON_LENGTH_DAYS = 30, SPRING_GROWTH_BONUS = 0.2, WINTER_GROWTH_PENALTY = 0.3, SEASON_COUNT = 4
- **의존**: 없음

### 028. FarmingOverviewStatus 농업 현황 총괄
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingOverviewStatus.java
- **작업**: 전체 농업 시스템의 건강 상태 한눈에 표시. 밭 수, 총 작물 수, 성숙 비율, 자원 상태, 다음 행동 추천
- **상수**: OVERVIEW_UPDATE_INTERVAL = 200, STATUS_CATEGORIES = 6, HEALTH_GOOD_THRESHOLD = 0.7
- **의존**: FarmingFieldManager, FarmingStatsCollector, FarmingResourceBudget

### 029. FarmingEmeraldCycle 에메랄드 순환 농업
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingEmeraldCycle.java
- **작업**: 농부 주민과의 거래를 위한 특화 농업. 가장 에메랄드 효율이 좋은 작물(밀 20개=에메랄드 1개 등) 추천 및 대량 재배
- **상수**: WHEAT_PER_EMERALD = 20.0, CARROT_PER_EMERALD = 22.0, POTATO_PER_EMERALD = 26.0, MIN_TRADE_BATCH = 64
- **의존**: FarmingCropValueRanker

### 030. FarmingIntegratorTick 농업 시스템 틱 통합
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingIntegratorTick.java
- **작업**: 모든 Farming* 서브시스템의 틱 로직을 통합 관리. 스태거링 적용(서브시스템별 다른 틱 오프셋), 에러 격리
- **상수**: SUBSYSTEM_COUNT = 30, STAGGER_OFFSET = 3, TICK_BUDGET_MS = 2.0, ERROR_ISOLATE = true
- **의존**: 모든 Farming* 클래스

---

## B. Animal 스텁 실체화 (031-060)

### 031. AnimalAutoFeeder 자동 먹이 주기
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalAutoFeeder.java
- **작업**: 동물 종류별 먹이 아이템 매핑(소=밀, 돼지=당근, 닭=종자). 인벤토리에서 먹이 탐색, 가장 가까운 배고픈 동물에게 이동 후 먹이 주기
- **상수**: FEED_SCAN_RADIUS = 24.0, FEED_INTERVAL_TICKS = 200, FEED_COOLDOWN_PER_ANIMAL = 6000
- **의존**: AnimalFoodPreference

### 032. AnimalPenDetector 우리 감지
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalPenDetector.java
- **작업**: 울타리/벽으로 둘러싸인 밀폐 영역 감지. 플러드필로 영역 범위 계산. 내부 동물 수, 게이트 위치, 면적 반환
- **상수**: PEN_SCAN_RADIUS = 48.0, MIN_PEN_AREA = 16, MAX_PEN_AREA = 256, FLOOD_FILL_LIMIT = 512
- **의존**: 없음

### 033. AnimalAlertSystem 동물 위험 경보
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalAlertSystem.java
- **작업**: 우리 근처 적대 몹(늑대→양, 여우→닭) 감지 시 경보. 동물 수 감소 감지(죽음/탈출). 우리 파손 감지
- **상수**: ALERT_SCAN_RADIUS = 32.0, PREDATOR_ALERT_RANGE = 16.0, POPULATION_CHECK_INTERVAL = 200
- **의존**: AnimalPenDetector, AnimalCensus

### 034. AnimalCensus 동물 인구 조사
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalCensus.java
- **작업**: 관리 영역 내 동물 종류별 수량 집계. 성체/새끼 구분. 우리별 밀도 계산. 과밀/과소 경고
- **상수**: CENSUS_INTERVAL = 400, OVERCROWDING_THRESHOLD = 0.8, UNDERPOPULATED_THRESHOLD = 2, CENSUS_RADIUS = 64.0
- **의존**: AnimalPenDetector

### 035. AnimalBreedingScheduler 번식 스케줄러
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalBreedingScheduler.java
- **작업**: 종류별 목표 개체수 설정. 현재 수가 목표 미만이면 번식 태스크 예약. 번식 쿨다운(5분) 추적. 먹이 가용성 확인
- **상수**: DEFAULT_TARGET_PER_TYPE = 8, BREEDING_COOLDOWN_TICKS = 6000, MIN_FOOD_FOR_BREEDING = 4
- **의존**: AnimalCensus, AnimalBreedCooldownTracker

### 036. AnimalBreedCooldownTracker 번식 쿨다운 추적
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalBreedCooldownTracker.java
- **작업**: 각 동물 엔티티의 마지막 번식 시각을 Map<UUID, Long>으로 추적. 쿨다운 완료 여부 확인
- **상수**: VANILLA_BREED_COOLDOWN = 6000, TRACKER_CLEANUP_INTERVAL = 12000, MAX_TRACKED_ANIMALS = 100
- **의존**: 없음

### 037. AnimalFoodPreference 동물 먹이 선호도
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalFoodPreference.java
- **작업**: 동물 종류별 먹이 아이템 매핑 테이블 구현. 소=밀, 돼지=당근/감자/비트루트, 닭=종자, 양=밀, 말=금당근/금사과
- **상수**: FOOD_MAP_SIZE = 15, SECONDARY_FOOD_EFFICIENCY = 0.7, UNKNOWN_ANIMAL_DEFAULT = false
- **의존**: 없음

### 038. AnimalProductHarvester 동물 생산물 수확
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalProductHarvester.java
- **작업**: 소=양동이로 우유, 양=가위로 양털, 닭=달걀 줍기, 벌집=벌꿀 수확. 도구 확인, 수확 쿨다운 관리
- **상수**: MILK_COOLDOWN_TICKS = 6000, SHEAR_COOLDOWN_TICKS = 6000, EGG_PICKUP_RANGE = 8.0
- **의존**: 없음

### 039. AnimalHealthMonitor 동물 건강 모니터
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalHealthMonitor.java
- **작업**: 관리 동물의 체력 추적. 체력 낮은 동물 경보. 피해 원인(몹 공격, 낙하, 불) 추적
- **상수**: HEALTH_CHECK_INTERVAL = 100, LOW_HEALTH_THRESHOLD = 0.3, DAMAGE_SOURCE_TRACK = true
- **의존**: 없음

### 040. AnimalPenExpander 우리 확장
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalPenExpander.java
- **작업**: 우리 밀도가 높을 때(동물 수/면적 > 임계값) 확장 계획 생성. 확장 방향(가장 평탄한 방향), 필요 울타리 수 계산
- **상수**: DENSITY_EXPANSION_THRESHOLD = 0.5, EXPANSION_INCREMENT = 4, MAX_PEN_SIZE = 400
- **의존**: AnimalPenDetector, AnimalCensus

### 041. AnimalPenSecurityChecker 우리 보안 검사
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalPenSecurityChecker.java
- **작업**: 울타리 끊김, 문 열림, 조명 부족 검사. 탈출 위험도, 몹 스폰 위험도 산출. 수리 위치 리스트 반환
- **상수**: FENCE_GAP_CHECK_HEIGHT = 2, LIGHT_CHECK_INTERVAL = 400, GATE_OPEN_WARNING = true
- **의존**: 없음

### 042. AnimalLocationTracker 동물 위치 추적
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalLocationTracker.java
- **작업**: 관리 동물의 현재 위치를 Map<UUID, BlockPos>로 추적. 우리 밖으로 나간 동물 감지. 마지막 위치 기록
- **상수**: TRACKING_INTERVAL = 60, OUT_OF_PEN_ALERT = true, MAX_TRACKED_ANIMALS = 100, POSITION_HISTORY = 5
- **의존**: AnimalPenDetector

### 043. AnimalEscapeDetector 동물 탈출 감지
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalEscapeDetector.java
- **작업**: 이전 인구 조사 대비 우리 내 동물 수 감소 감지. 탈출 경로(울타리 끊김/문 열림) 추적. 복귀 태스크 생성
- **상수**: ESCAPE_CHECK_INTERVAL = 200, POPULATION_DROP_THRESHOLD = 1, RECAPTURE_PRIORITY = 0.6
- **의존**: AnimalCensus, AnimalPenSecurityChecker

### 044. AnimalSlaughterDecider 도축 결정
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalSlaughterDecider.java
- **작업**: 개체 수가 목표 초과 시 도축 대상 선택. 성체 우선, 번식 쌍 보존(종류별 최소 2마리), 식량 부족 시 우선도 상향
- **상수**: MIN_BREEDING_PAIR = 2, OVERPOPULATION_BUFFER = 4, FOOD_SHORTAGE_PRIORITY_BOOST = 0.5
- **의존**: AnimalCensus

### 045. AnimalLureSystem 동물 유인 시스템
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalLureSystem.java
- **작업**: 야생 동물을 우리로 유인. 먹이 아이템을 손에 들고 천천히 이동. 동물이 따라오는지 확인. 목적지 도달 시 우리 안으로 유도
- **상수**: LURE_RANGE = 8.0, LURE_SPEED_MULTIPLIER = 0.5, LURE_TIMEOUT_TICKS = 600, MAX_LURE_DISTANCE = 64.0
- **의존**: AnimalFoodPreference, AnimalPenDetector

### 046. AnimalBreedingPairOptimizer 번식 쌍 최적화
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalBreedingPairOptimizer.java
- **작업**: 가장 가까운 성체 쌍 선택하여 번식 효율 최대화. 쿨다운 완료된 동물 우선. 같은 우리 내 쌍 우선
- **상수**: PAIR_SEARCH_RADIUS = 16.0, MAX_PAIRS_PER_CYCLE = 3, SAME_PEN_PREFERENCE = 0.3
- **의존**: AnimalBreedCooldownTracker

### 047. AnimalGrowthTracker 새끼 성장 추적
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalGrowthTracker.java
- **작업**: 새끼 동물의 탄생 시각, 성체 전환 예상 시각(20분=24000틱) 추적. 성장 완료 알림
- **상수**: BABY_GROWTH_TICKS = 24000, GROWTH_CHECK_INTERVAL = 200, GROWTH_NOTIFICATION_ENABLED = true
- **의존**: 없음

### 048. AnimalPredatorDefense 포식자 방어
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalPredatorDefense.java
- **작업**: 우리 근처 포식자(늑대→양/토끼, 여우→닭, 오셀롯→닭) 감지 시 동반자가 포식자를 쫓아냄. 공격하지 않고 밀어내기
- **상수**: PREDATOR_DETECT_RANGE = 24.0, CHASE_RANGE = 32.0, PUSH_FORCE = 0.5, CHASE_TIMEOUT_TICKS = 200
- **의존**: AnimalClassifier

### 049. AnimalClassifier 동물 분류기
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalClassifier.java
- **작업**: AnimalEntity를 가축(소/양/돼지/닭/말), 포식자(늑대/여우/오셀롯), 중립(벌/거북이), 장식(앵무새/고양이)으로 분류
- **상수**: LIVESTOCK_TYPES = 6, PREDATOR_TYPES = 3, NEUTRAL_TYPES = 3, DECORATIVE_TYPES = 3
- **의존**: 없음

### 050. AnimalNightShelter 동물 야간 대피
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalNightShelter.java
- **작업**: 밤(일몰 시) 야외 동물을 우리/축사로 이동. 조명 있는 우리 우선. 충분한 공간 확인
- **상수**: NIGHTFALL_TRIGGER_TICK = 13000, SHELTER_LIGHT_MIN = 7, SHELTER_PRIORITY = 0.5
- **의존**: AnimalPenDetector, AnimalLocationTracker

### 051. AnimalHoneyTracker 꿀벌/꿀 추적
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalHoneyTracker.java
- **작업**: 벌통/벌집 위치 추적. 꿀 레벨(0~5) 확인. 레벨 5일 때 수확(유리병+모닥불 연기 확인). 벌 공격 방지
- **상수**: HONEY_FULL_LEVEL = 5, CAMPFIRE_CHECK_BELOW = 5, HARVEST_SCAN_RADIUS = 32.0
- **의존**: 없음

### 052. AnimalMilkScheduler 우유 짜기 스케줄러
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalMilkScheduler.java
- **작업**: 소 목록 유지. 양동이 보유 확인. 주기적으로 우유 짜기 실행. 우유 양동이 저장 위치 관리
- **상수**: MILK_INTERVAL_TICKS = 6000, BUCKET_CHECK_ENABLED = true, MILK_STORAGE_SEARCH_RADIUS = 16.0
- **의존**: AnimalCensus

### 053. AnimalWoolScheduler 양털 깎기 스케줄러
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalWoolScheduler.java
- **작업**: 양 목록 유지. 가위 보유 확인. 양털 자란 양 감지(양의 isSheared 상태). 색상별 양털 분류 저장
- **상수**: SHEAR_CHECK_INTERVAL = 200, SHEARS_DURABILITY_CHECK = true, COLOR_SORT_ENABLED = true
- **의존**: AnimalCensus

### 054. AnimalEggCollectionRoute 달걀 수집 경로
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalEggCollectionRoute.java
- **작업**: 닭 우리 내 떨어진 달걀(EggEntity/ItemEntity) 감지. 최적 수집 경로(최근접 이웃) 생성. 주기적 수집 실행
- **상수**: EGG_SCAN_RADIUS = 16.0, COLLECTION_INTERVAL = 200, EGG_DESPAWN_TICKS = 6000
- **의존**: AnimalPenDetector

### 055. AnimalFlockManager 무리 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalFlockManager.java
- **작업**: 같은 종류 동물을 같은 우리에 그룹핑. 잘못된 우리에 있는 동물 재배치. 무리별 상태(건강, 수, 먹이) 관리
- **상수**: FLOCK_REGROUP_INTERVAL = 1200, MISPLACED_ANIMAL_CHECK = true, MAX_FLOCKS = 10
- **의존**: AnimalPenDetector, AnimalClassifier

### 056. AnimalEmergencyEvacuation 동물 긴급 대피
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalEmergencyEvacuation.java
- **작업**: 화재/크리퍼 폭발/레이드 시 동물을 안전 구역으로 대피. 가장 가까운 안전한 울타리 영역으로 유도
- **상수**: EMERGENCY_DETECT_RADIUS = 32.0, EVACUATION_SPEED = 1.5, SAFE_ZONE_MIN_DISTANCE = 48.0
- **의존**: AnimalPenDetector

### 057. AnimalDailyRoutine 동물 관리 일과
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalDailyRoutine.java
- **작업**: 아침=인구 조사+먹이, 낮=생산물 수확+번식, 저녁=대피+보안 점검 순서의 자동 일과 스케줄
- **상수**: MORNING_TICK = 0, NOON_TICK = 6000, EVENING_TICK = 12000, ROUTINE_ENABLED_DEFAULT = true
- **의존**: 모든 Animal* 클래스

### 058. AnimalReportGenerator 동물 관리 보고서
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalReportGenerator.java
- **작업**: 동물 현황(종류별 수, 건강, 생산물, 번식 상태, 우리 상태) 종합 보고서 생성
- **상수**: REPORT_INTERVAL = 1200, MAX_REPORT_ITEMS = 15, REPORT_PRIORITY_THRESHOLD = 0.3
- **의존**: AnimalCensus, AnimalHealthMonitor

### 059. AnimalTaskController 동물 태스크 컨트롤러 핵심 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: 동물 관련 명령 수신 시 적절한 Animal* 헬퍼 호출. "먹이줘"→AnimalAutoFeeder, "번식시켜"→AnimalBreedingScheduler, "우리 만들어"→AnimalPenExpander
- **상수**: COMMAND_ROUTING_MAP_SIZE = 10, DEFAULT_TASK_TIMEOUT = 6000, TASK_QUEUE_SIZE = 5
- **의존**: 모든 Animal* 클래스

### 060. AnimalIntegratorTick 동물 시스템 틱 통합
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalIntegratorTick.java
- **작업**: 모든 Animal* 서브시스템의 틱 로직을 통합 관리. 스태거링 적용, 에러 격리, 성능 모니터링
- **상수**: SUBSYSTEM_COUNT = 30, STAGGER_OFFSET = 3, TICK_BUDGET_MS = 2.0, ERROR_ISOLATE = true
- **의존**: 모든 Animal* 클래스

---

## C. Trade 스텁 실체화 (061-120)

### 061. TradeStrategyFarmer 농부 직업 거래 전략
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeStrategyFarmer.java
- **작업**: 농부 주민의 레벨별 거래 목록 파악. 밀/감자/당근/비트루트→에메랄드 교환. 호박파이/케이크 구매 전략
- **상수**: WHEAT_TRADE_AMOUNT = 20, CARROT_TRADE_AMOUNT = 22, POTATO_TRADE_AMOUNT = 26, BEETROOT_TRADE_AMOUNT = 15
- **의존**: TradeProfessionCatalog

### 062. TradeStrategyLibrarian 사서 직업 거래 전략
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeStrategyLibrarian.java
- **작업**: 인챈트 책 거래 최적화. 원하는 인챈트(효율/날카로움/보호 등) 우선 구매. 좀비 치유 할인 활용
- **상수**: ENCHANT_BOOK_PRIORITY_TOP = 5, MAX_PRICE_FOR_GOOD_ENCHANT = 30, CURE_DISCOUNT_FACTOR = 0.5
- **의존**: TradeProfessionCatalog, TradeZombieCureBonus

### 063. TradeStrategyArmorer 갑옷장인 거래 전략
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeStrategyArmorer.java
- **작업**: 다이아/네더라이트 갑옷 구매 전략. 철 납품(석탄→철 인골 교환 루프 활용). 레벨업 최적 경로
- **상수**: IRON_TRADE_AMOUNT = 4, DIAMOND_ARMOR_PRIORITY = 0.9, LEVELUP_TRADE_MIN = 3
- **의존**: TradeProfessionCatalog

### 064. TradeStrategyToolsmith 도구장인 거래 전략
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeStrategyToolsmith.java
- **작업**: 다이아 도구(곡괭이/도끼/삽) 구매 전략. 인챈트 도구 우선. 수리 비용 대비 구매 비용 비교
- **상수**: DIAMOND_PICKAXE_PRIORITY = 1.0, ENCHANTED_PREMIUM = 0.3, REPAIR_VS_BUY_THRESHOLD = 0.6
- **의존**: TradeProfessionCatalog

### 065. TradeStrategyWeaponsmith 무기장인 거래 전략
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeStrategyWeaponsmith.java
- **작업**: 다이아 검/도끼 구매 전략. 날카로움/밀치기/내구성 인챈트 우선. 전투 스타일에 맞는 무기 추천
- **상수**: DIAMOND_SWORD_PRIORITY = 0.9, SHARPNESS_PRIORITY = 1.0, KNOCKBACK_PRIORITY = 0.5
- **의존**: TradeProfessionCatalog

### 066. TradeStrategyFletcher 화살장인 거래 전략
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeStrategyFletcher.java
- **작업**: 화살/활/석궁 구매 전략. 막대기/깃털→에메랄드 납품. 팁 화살(독/느림 등) 구매 우선순위
- **상수**: STICK_TRADE_AMOUNT = 32, ARROW_BUY_BATCH = 16, TIPPED_ARROW_PRIORITY = 0.7
- **의존**: TradeProfessionCatalog

### 067. TradeStrategyCleric 성직자 거래 전략
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeStrategyCleric.java
- **작업**: 엔더 진주/레드스톤/글로우스톤 구매 전략. 썩은 살 납품(언데드 팜 연계). 경험의 병 구매
- **상수**: ROTTEN_FLESH_TRADE_AMOUNT = 32, ENDER_PEARL_PRIORITY = 0.9, XP_BOTTLE_PRIORITY = 0.6
- **의존**: TradeProfessionCatalog

### 068. TradeStrategyButcher 정육점 거래 전략
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeStrategyButcher.java
- **작업**: 생고기(돼지/소/닭/양) 납품 전략. 동물 농장 연계. 익힌 고기 구매(비상 식량). 에메랄드 효율 비교
- **상수**: RAW_CHICKEN_TRADE = 14, RAW_PORK_TRADE = 7, RAW_BEEF_TRADE = 10, COOKED_FOOD_PRIORITY = 0.5
- **의존**: TradeProfessionCatalog

### 069. TradeStrategyLeatherworker 가죽세공인 거래 전략
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeStrategyLeatherworker.java
- **작업**: 가죽 납품, 가죽 갑옷 구매. 초반 방어구 확보용. 안장 구매(말 활용)
- **상수**: LEATHER_TRADE_AMOUNT = 6, SADDLE_PRIORITY = 0.8, LEATHER_ARMOR_EARLY_GAME_PRIORITY = 0.7
- **의존**: TradeProfessionCatalog

### 070. TradeStrategyShepherd 양치기 거래 전략
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeStrategyShepherd.java
- **작업**: 양털 납품(색상별), 침대 구매, 카펫/배너 구매. 양털 농장 연계
- **상수**: WOOL_TRADE_AMOUNT = 18, WHITE_WOOL_PRIORITY = 0.3, BED_PRIORITY = 0.6, BANNER_PRIORITY = 0.2
- **의존**: TradeProfessionCatalog

### 071. TradeStrategySelector 거래 전략 선택기
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeStrategySelector.java
- **작업**: 주민 직업에 따라 올바른 TradeStrategy* 선택. 직업 미확인 시 범용 전략 적용. 직업 변경 감지
- **상수**: STRATEGY_MAP_SIZE = 11, GENERIC_STRATEGY_ENABLED = true, PROFESSION_CHECK_INTERVAL = 100
- **의존**: 모든 TradeStrategy* 클래스

### 072. TradeProfessionCatalog 직업별 거래 카탈로그
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeProfessionCatalog.java
- **작업**: 바닐라 주민 13개 직업의 레벨별(1~5) 거래 목록을 데이터 테이블로 구현. 거래 아이템, 수량, 가격 참조
- **상수**: PROFESSION_COUNT = 13, MAX_LEVEL = 5, TRADES_PER_LEVEL = 2
- **의존**: 없음

### 073. TradeRoutePlanner 거래 경로 계획
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeRoutePlanner.java
- **작업**: 여러 주민 마을 간 최적 거래 경로(외판원 문제 근사). 방문 순서, 이동 거리, 예상 이익 계산
- **상수**: MAX_ROUTE_STOPS = 5, ROUTE_RECALC_INTERVAL = 6000, TRAVEL_COST_PER_BLOCK = 0.01
- **의존**: TradeLocationRegistry

### 074. TradeLocationRegistry 거래 위치 등록부
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeLocationRegistry.java
- **작업**: 발견된 주민/마을 위치를 Map<BlockPos, VillagerInfo>로 등록. 주민별 직업/레벨/거래 상태 기록
- **상수**: MAX_REGISTERED_LOCATIONS = 50, LOCATION_EXPIRY_TICKS = 144000, UPDATE_ON_VISIT = true
- **의존**: 없음

### 075. TradeCalendar 거래 일정 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeCalendar.java
- **작업**: 주민 거래 리스톡 시간(2회/일, 마지막 작업대 사용 기준) 추적. 최적 방문 시간 추천
- **상수**: RESTOCK_PER_DAY = 2, RESTOCK_AFTER_WORK_TICKS = 2000, VISIT_BEFORE_RESTOCK_BUFFER = 200
- **의존**: 없음

### 076. TradeProfitCalculator 거래 이익 계산
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeProfitCalculator.java
- **작업**: 거래별 순이익(얻는 에메랄드 - 투입 자원 가치) 계산. 자원 수집 비용(시간+위험) 포함 실질 이익 산출
- **상수**: EMERALD_BASE_VALUE = 1.0, TIME_COST_PER_MINUTE = 0.1, RISK_COST_MULTIPLIER = 0.2
- **의존**: 없음

### 077. TradeOfferScanner 거래 제안 스캐너
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeOfferScanner.java
- **작업**: 주민의 현재 거래 제안 목록 스캔. 가격, 재고, 할인 상태 수집. 최고 이익 거래 식별
- **상수**: SCAN_RANGE = 5.0, OFFER_CACHE_TTL = 200, MAX_OFFERS_PER_VILLAGER = 8
- **의존**: 없음

### 078. TradeOfferCache 거래 제안 캐시
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeOfferCache.java
- **작업**: 스캔한 거래 제안을 캐시. 주민 UUID별 거래 목록 저장. TTL 기반 만료. 빠른 조회 지원
- **상수**: CACHE_MAX_SIZE = 200, CACHE_TTL_TICKS = 6000, CLEANUP_INTERVAL = 1200
- **의존**: 없음

### 079. TradeMarketPriceMemory 시장 가격 기억
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeMarketPriceMemory.java
- **작업**: 아이템별 관찰된 거래 가격 이력 저장. 평균 가격, 최저/최고 가격, 가격 추세(상승/하락) 추적
- **상수**: PRICE_HISTORY_SIZE = 50, PRICE_UPDATE_ON_TRADE = true, TREND_WINDOW = 10
- **의존**: 없음

### 080. TradePriceTrendAnalyzer 가격 추세 분석
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradePriceTrendAnalyzer.java
- **작업**: 가격 이력에서 추세(상승/하락/안정) 분석. 이동 평균 기반 판단. 급등/급락 경보
- **상수**: MOVING_AVERAGE_WINDOW = 5, TREND_UP_THRESHOLD = 0.1, TREND_DOWN_THRESHOLD = -0.1, SPIKE_THRESHOLD = 0.3
- **의존**: TradeMarketPriceMemory

### 081. TradeDecisionEngine 거래 결정 엔진
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeDecisionEngine.java
- **작업**: 현재 인벤토리, 필요 아이템, 가격, 이익률을 종합하여 최적 거래 결정. 매수/매도/보류 판단
- **상수**: MIN_PROFIT_MARGIN = 0.1, NEED_PRIORITY_BOOST = 0.5, BULK_DISCOUNT_THRESHOLD = 3
- **의존**: TradeProfitCalculator, TradeMarketPriceMemory

### 082. TradeInventoryTracker 거래용 인벤토리 추적
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeInventoryTracker.java
- **작업**: 거래에 사용할 아이템의 인벤토리 수량 추적. 거래 예약(이 아이템은 거래용으로 비축) 기능. 잔여 수량 계산
- **상수**: RESERVE_ENABLED = true, INVENTORY_SCAN_INTERVAL = 100, MAX_RESERVED_TYPES = 10
- **의존**: 없음

### 083. TradeEmeraldBalanceTracker 에메랄드 잔고 추적
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeEmeraldBalanceTracker.java
- **작업**: 현재 에메랄드 보유량 추적. 수입/지출 이력 기록. 일일/주간 에메랄드 수지 계산
- **상수**: BALANCE_UPDATE_INTERVAL = 100, HISTORY_SIZE = 100, LOW_BALANCE_WARNING = 10
- **의존**: 없음

### 084. TradeCooldownTracker 거래 쿨다운 추적
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeCooldownTracker.java
- **작업**: 주민별 거래 쿨다운(재고 소진→리스톡 대기) 추적. 거래 가능 시점 예측. 쿨다운 중인 주민 스킵
- **상수**: RESTOCK_COOLDOWN_TICKS = 24000, COOLDOWN_CHECK_INTERVAL = 200, MAX_TRACKED_VILLAGERS = 30
- **의존**: 없음

### 085. TradeZombieCureBonus 좀비 치유 할인 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeZombieCureBonus.java
- **작업**: 좀비 주민 치유 후 할인 상태 추적. 치유된 주민의 UUID 기록. 할인 만료 시점 추적
- **상수**: CURE_DISCOUNT_LEVEL = 5, DISCOUNT_DURATION_TICKS = 144000, MAX_CURED_VILLAGERS = 20
- **의존**: 없음

### 086. TradeHeroDiscountTracker 마을 영웅 할인 추적
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeHeroDiscountTracker.java
- **작업**: 습격 방어 후 "마을의 영웅" 상태 효과에 의한 할인 추적. 효과 지속 시간, 할인율 계산
- **상수**: HERO_EFFECT_DURATION_TICKS = 48000, HERO_DISCOUNT_RATIO = 0.3, EFFECT_CHECK_INTERVAL = 200
- **의존**: 없음

### 087. TradePiglinBartering 피글린 물물교환
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradePiglinBartering.java
- **작업**: 네더에서 피글린에게 금 인골 던져서 물물교환. 기대 수익 계산(확률 기반). 안전한 교환 위치 확보
- **상수**: GOLD_INGOT_THROW_RANGE = 8.0, BARTER_WAIT_TICKS = 120, SAFE_DISTANCE = 6.0, EXPECTED_VALUE_PER_GOLD = 0.7
- **의존**: 없음

### 088. TradeWanderingTraderDetector 떠돌이 상인 감지
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeWanderingTraderDetector.java
- **작업**: WanderingTraderEntity 존재 감지. 위치, 남은 시간(거래 가능 시간), 제안 목록 스캔
- **상수**: TRADER_DETECT_RADIUS = 64.0, TRADER_DESPAWN_TICKS = 48000, SCAN_INTERVAL = 200
- **의존**: 없음

### 089. TradeWanderingTraderValuer 떠돌이 상인 가치 평가
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeWanderingTraderValuer.java
- **작업**: 떠돌이 상인의 거래 제안 가치 평가. 희귀 아이템(산호, 슬라임볼, 나비) 우선. 가격 대비 가치 비교
- **상수**: RARE_ITEM_BONUS = 0.5, PRICE_VALUE_RATIO_MIN = 0.5, UNIQUE_ITEM_PRIORITY = 0.8
- **의존**: TradeWanderingTraderDetector

### 090. TradeNetworkManager 거래 네트워크 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeNetworkManager.java
- **작업**: 여러 마을의 주민 거래망을 네트워크로 관리. 주민 A→에메랄드→주민 B→아이템 같은 체인 거래 탐색
- **상수**: MAX_CHAIN_LENGTH = 4, NETWORK_REBUILD_INTERVAL = 12000, MIN_CHAIN_PROFIT = 0.2
- **의존**: TradeLocationRegistry

### 091. TradeChainPlanner 체인 거래 계획
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeChainPlanner.java
- **작업**: 다단계 거래 체인(밀→농부=에메랄드→사서=인챈트북) 최적 계획. 이동 비용 포함 총 이익 최대화
- **상수**: MAX_CHAIN_STEPS = 5, CHAIN_EVAL_TIMEOUT_MS = 50.0, MIN_NET_PROFIT = 0.3
- **의존**: TradeProfitCalculator, TradeRoutePlanner

### 092. TradeBulkStrategy 대량 거래 전략
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeBulkStrategy.java
- **작업**: 대량 납품 시 효율 최적화. 한 종류 아이템을 최대한 모아서 한번에 거래. 인벤토리 공간 관리
- **상수**: BULK_MIN_AMOUNT = 64, BULK_EFFICIENCY_BONUS = 0.1, INVENTORY_RESERVE_SLOTS = 5
- **의존**: TradeInventoryTracker

### 093. TradeRiskManager 거래 위험 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeRiskManager.java
- **작업**: 거래 위험 요소(주민 사망, 좀비화, 마을 파괴, 이동 중 사망) 평가. 위험 완화 전략(에스코트, 야간 이동 금지)
- **상수**: DEATH_RISK_WEIGHT = 0.4, TRAVEL_RISK_WEIGHT = 0.3, MARKET_RISK_WEIGHT = 0.3, HIGH_RISK_THRESHOLD = 0.7
- **의존**: 없음

### 094. TradeStatsCollector 거래 통계 수집
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeStatsCollector.java
- **작업**: 총 거래 횟수, 총 에메랄드 수입/지출, 직업별 거래량, 최고 이익 거래 등 통계 수집
- **상수**: STATS_UPDATE_INTERVAL = 600, HISTORY_SIZE = 200, TOP_TRADES_COUNT = 10
- **의존**: 없음

### 095. TradeHistoryRecorder 거래 이력 기록
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeHistoryRecorder.java
- **작업**: 모든 거래를 타임스탬프, 주민 UUID, 아이템, 수량, 가격과 함께 기록. 최근 N건 유지
- **상수**: HISTORY_MAX_SIZE = 200, RECORD_DETAIL_LEVEL = 2, CLEANUP_INTERVAL = 6000
- **의존**: 없음

### 096. TradeJournal 거래 일지
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeJournal.java
- **작업**: 거래 활동의 일일 요약 생성. 수입/지출, 거래 횟수, 방문 마을, 특이사항 기록
- **상수**: JOURNAL_DAY_LENGTH_TICKS = 24000, MAX_JOURNAL_ENTRIES = 30, SUMMARY_MAX_ITEMS = 5
- **의존**: TradeHistoryRecorder

### 097. TradeGoalSetter 거래 목표 설정
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeGoalSetter.java
- **작업**: 거래 목표 설정(에메랄드 N개 모으기, 특정 인챈트 책 구매, 풀 다이아 세트). 목표 진행률 추적
- **상수**: MAX_GOALS = 5, GOAL_UPDATE_INTERVAL = 600, GOAL_PRIORITY_DECAY = 0.01
- **의존**: 없음

### 098. TradeGoalManager 거래 목표 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeGoalManager.java
- **작업**: 설정된 목표에 따라 거래 전략 자동 조정. 목표 달성 시 알림, 다음 목표 전환
- **상수**: GOAL_CHECK_INTERVAL = 400, COMPLETION_NOTIFY = true, AUTO_NEXT_GOAL = true
- **의존**: TradeGoalSetter, TradeDecisionEngine

### 099. TradeMerchantRelationship 주민 관계 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeMerchantRelationship.java
- **작업**: 주민별 관계 점수(거래 횟수, 치유 여부, 보호 여부) 관리. 높은 관계=우선 거래, 할인 기대
- **상수**: TRADE_RELATIONSHIP_BOOST = 0.05, CURE_RELATIONSHIP_BOOST = 0.5, PROTECT_RELATIONSHIP_BOOST = 0.3, MAX_RELATIONSHIP = 1.0
- **의존**: 없음

### 100. TradeMerchantProtector 주민 보호 시스템
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeMerchantProtector.java
- **작업**: 거래 중요 주민 근처에서 적대 몹 감지 시 동반자가 보호. 좀비/일리저 우선 처리. 밤 주민 실내 유도
- **상수**: PROTECT_RADIUS = 16.0, COMBAT_PRIORITY_ZOMBIE = 0.9, INDOOR_GUIDE_NIGHTFALL = 12500
- **의존**: 없음

### 101. TradeRestockPredictor 리스톡 예측
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeRestockPredictor.java
- **작업**: 주민의 작업대 접근 시간, 마지막 거래 시간 기반 리스톡 시점 예측. 방문 최적 시간 추천
- **상수**: WORKSTATION_CHECK_RANGE = 3.0, RESTOCK_PREDICTION_ACCURACY = 0.8, VISIT_BUFFER_TICKS = 200
- **의존**: TradeCalendar

### 102. TradeItemPrioritizer 거래 아이템 우선순위
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeItemPrioritizer.java
- **작업**: 구매 우선순위 결정. 현재 필요(무기/방어구/식량/인챈트) 기반. 긴급도+가치+가격 종합 점수
- **상수**: WEAPON_PRIORITY = 0.9, ARMOR_PRIORITY = 0.8, FOOD_PRIORITY = 0.7, ENCHANT_PRIORITY = 0.85
- **의존**: 없음

### 103. TradeSurplusIdentifier 잉여 자원 식별
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeSurplusIdentifier.java
- **작업**: 인벤토리에서 필요 이상으로 보유한 아이템 식별. 잉여 아이템을 거래 후보로 분류
- **상수**: SURPLUS_THRESHOLD_RATIO = 1.5, MIN_KEEP_AMOUNT = 16, MAX_SURPLUS_TYPES = 10
- **의존**: 없음

### 104. TradeSupplyDemandTracker 수요공급 추적
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeSupplyDemandTracker.java
- **작업**: 바닐라 수요/공급 시스템(거래 빈도에 따른 가격 변동) 추적. 가격이 오른 거래 회피, 내린 거래 활용
- **상수**: DEMAND_CHECK_INTERVAL = 200, HIGH_DEMAND_PENALTY = 0.2, LOW_DEMAND_BONUS = 0.1
- **의존**: 없음

### 105. TradeSpecialOfferDetector 특별 거래 감지
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeSpecialOfferDetector.java
- **작업**: 평소보다 저렴한 거래(할인, 치유 보너스), 희귀 인챈트 책, 특수 아이템 감지 시 즉시 알림
- **상수**: DISCOUNT_THRESHOLD = 0.2, RARE_ENCHANT_ALERT = true, ALERT_COOLDOWN_TICKS = 1200
- **의존**: TradeMarketPriceMemory

### 106. TradeRareItemWatchlist 희귀 아이템 관심 목록
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeRareItemWatchlist.java
- **작업**: 원하는 희귀 아이템(멘딩 책, 실크터치, 경험 수선) 목록 관리. 감지 시 즉시 구매 시도
- **상수**: MAX_WATCHLIST_SIZE = 10, AUTO_BUY_ENABLED = true, WATCHLIST_CHECK_INTERVAL = 200
- **의존**: TradeOfferScanner

### 107. TradeEnchantedBookPriority 인챈트 책 우선순위
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeEnchantedBookPriority.java
- **작업**: 인챈트 종류별 우선순위 테이블. 멘딩>효율V>보호IV>날카로움V>실크터치 등. 현재 장비 상태 기반 동적 조정
- **상수**: MENDING_PRIORITY = 1.0, EFFICIENCY_V_PRIORITY = 0.95, PROTECTION_IV_PRIORITY = 0.9, SHARPNESS_V_PRIORITY = 0.85
- **의존**: 없음

### 108. TradeFailureAnalyzer 거래 실패 분석
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeFailureAnalyzer.java
- **작업**: 거래 실패 원인(재고 없음, 에메랄드 부족, 주민 사망, 경로 차단) 분석. 원인별 대응 전략 추천
- **상수**: FAILURE_HISTORY_SIZE = 30, STOCK_OUT_WAIT_TICKS = 24000, EMERALD_SHORTAGE_THRESHOLD = 5
- **의존**: 없음

### 109. TradeFailureRecovery 거래 실패 복구
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeFailureRecovery.java
- **작업**: 거래 실패 후 복구 전략 실행. 재고 대기, 대체 주민 탐색, 에메랄드 수집, 경로 재계산
- **상수**: RECOVERY_TIMEOUT_TICKS = 6000, ALTERNATIVE_SEARCH_RADIUS = 128.0, MAX_RECOVERY_ATTEMPTS = 3
- **의존**: TradeFailureAnalyzer

### 110. TradeProfitLossTracker 손익 추적
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeProfitLossTracker.java
- **작업**: 거래별 실제 손익 계산 및 누적. 자원 수집 비용 포함 실질 이익 추적. 적자 거래 경고
- **상수**: LOSS_WARNING_THRESHOLD = -5.0, PROFIT_HISTORY_SIZE = 100, RUNNING_TOTAL_ENABLED = true
- **의존**: 없음

### 111. TradeAutomationLoop 거래 자동화 루프
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeAutomationLoop.java
- **작업**: 자동 거래 모드: 자원 수집→이동→거래→반복. 이익률 임계값 이하 시 자동 중단. 자원 고갈 시 수집 모드 전환
- **상수**: AUTO_TRADE_ENABLED = false, MIN_AUTO_PROFIT = 0.15, RESOURCE_CHECK_INTERVAL = 200
- **의존**: TradeDecisionEngine, TradeRoutePlanner

### 112. TradeEconomicReport 경제 보고서
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeEconomicReport.java
- **작업**: 거래 활동 종합 보고서. 총 수입/지출, 이익률, 최고 거래, 가격 추세, 목표 진행률 포함
- **상수**: REPORT_INTERVAL = 6000, MAX_REPORT_ITEMS = 15, TREND_ANALYSIS_WINDOW = 10
- **의존**: TradeStatsCollector, TradePriceTrendAnalyzer

### 113. TradeReservationSystem 거래 예약 시스템
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeReservationSystem.java
- **작업**: 특정 주민과의 거래를 예약. 리스톡 예상 시간에 맞춰 방문 태스크 자동 생성
- **상수**: MAX_RESERVATIONS = 10, RESERVATION_EXPIRY_TICKS = 48000, ADVANCE_BOOKING_TICKS = 2000
- **의존**: TradeCalendar, TradeRestockPredictor

### 114. TradeCompetitionAnalyzer 거래 경쟁 분석
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeCompetitionAnalyzer.java
- **작업**: 같은 직업 주민 간 가격 비교. 최저가 주민 식별. 주민 레벨 차이에 따른 품질 비교
- **상수**: COMPARISON_MIN_VILLAGERS = 2, PRICE_DIFFERENCE_THRESHOLD = 0.1, QUALITY_WEIGHT = 0.3
- **의존**: TradeOfferCache

### 115. TradeMerchantLevelTracker 주민 레벨 추적
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeMerchantLevelTracker.java
- **작업**: 주민 레벨(견습~달인) 추적. 레벨업에 필요한 거래 횟수 추정. 레벨업 대상 주민 추천
- **상수**: NOVICE_LEVEL = 1, APPRENTICE_LEVEL = 2, JOURNEYMAN_LEVEL = 3, EXPERT_LEVEL = 4, MASTER_LEVEL = 5
- **의존**: 없음

### 116. TradeWorkstationAdvisor 작업대 어드바이저
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeWorkstationAdvisor.java
- **작업**: 주민 직업 변경을 위한 작업대 배치/제거 조언. 원하는 직업에 맞는 작업대 종류 추천
- **상수**: WORKSTATION_RANGE = 48.0, PROFESSION_CHANGE_TIMEOUT = 6000, WORKSTATION_TYPES = 13
- **의존**: TradeProfessionCatalog

### 117. TradeEmeraldPlanner 에메랄드 계획
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeEmeraldPlanner.java
- **작업**: 목표 아이템 구매에 필요한 에메랄드 양 계산. 에메랄드 수집 계획(어떤 아이템을 팔아서 모을지) 생성
- **상수**: EMERALD_BUFFER_RATIO = 1.2, MAX_EARNING_SOURCES = 5, PLAN_RECALC_INTERVAL = 6000
- **의존**: TradeProfitCalculator

### 118. TradeSkillTracker 거래 스킬 추적
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeSkillTracker.java
- **작업**: 거래 효율성(이익/거래, 이동 효율, 가격 판단 정확도) 추적. 경험치 기반 거래 스킬 레벨링
- **상수**: SKILL_XP_PER_TRADE = 5.0, PROFIT_XP_BONUS = 0.1, SKILL_LEVEL_MAX = 50
- **의존**: 없음

### 119. TradeTaskController 거래 태스크 컨트롤러 핵심 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: 거래 관련 명령 수신 시 적절한 Trade* 헬퍼 호출. "거래해"→TradeDecisionEngine, "주민 찾아"→TradeLocationRegistry, "가격 확인"→TradeOfferScanner
- **상수**: COMMAND_ROUTING_MAP_SIZE = 15, DEFAULT_TASK_TIMEOUT = 12000, TASK_QUEUE_SIZE = 5
- **의존**: 모든 Trade* 클래스

### 120. TradeIntegratorTick 거래 시스템 틱 통합
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeIntegratorTick.java
- **작업**: 모든 Trade* 서브시스템의 틱 로직을 통합 관리. 스태거링 적용, 에러 격리, 성능 모니터링
- **상수**: SUBSYSTEM_COUNT = 60, STAGGER_OFFSET = 2, TICK_BUDGET_MS = 2.0, ERROR_ISOLATE = true
- **의존**: 모든 Trade* 클래스

---

## D. Utility 스텁 실체화 (121-180)

### 121. UtilityChestOrganizer 상자 정리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityChestOrganizer.java
- **작업**: 상자 내용물을 카테고리별(무기/도구/건축/식량/자원/기타) 분류. 같은 아이템 스택 병합. 카테고리별 전용 상자 지정
- **상수**: CATEGORY_COUNT = 6, STACK_MERGE_PRIORITY = true, MAX_CHESTS_MANAGED = 20, ORGANIZE_INTERVAL = 1200
- **의존**: 없음

### 122. UtilityEnchantController 인챈트 최적화
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityEnchantController.java
- **작업**: 인챈트 테이블 위치 탐색. 책장 수 확인(최대 레벨 인챈트에 15개 필요). 최적 인챈트 레벨(경험치 대비) 추천. 인챈트 실행
- **상수**: MAX_BOOKSHELVES = 15, ENCHANT_TABLE_SCAN_RADIUS = 32.0, MIN_XP_FOR_ENCHANT = 30, BOOKSHELF_CHECK_RANGE = 2
- **의존**: 없음

### 123. UtilityBrewingController 양조 자동화
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityBrewingController.java
- **작업**: 양조 스탠드 위치 추적. 포션 레시피(네더 와트→어색한 포션→재료→포션) 자동 실행. 블레이즈 파우더 연료 관리
- **상수**: BREWING_SCAN_RADIUS = 16.0, BREW_TIME_TICKS = 400, FUEL_PER_POWDER = 20, MAX_MANAGED_STANDS = 5
- **의존**: 없음

### 124. UtilityFurnaceManager 화로 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityFurnaceManager.java
- **작업**: 화로/용광로/훈연기 위치 추적. 연료 자동 보충. 제련 큐 관리(무엇을 제련할지). 완료된 아이템 회수
- **상수**: FURNACE_SCAN_RADIUS = 16.0, FUEL_REFILL_THRESHOLD = 2, OUTPUT_CHECK_INTERVAL = 100
- **의존**: 없음

### 125. UtilityAnvilController 모루 컨트롤러
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityAnvilController.java
- **작업**: 모루 위치 탐색. 수리 비용(경험치) 대비 효과 계산. 이름 짓기, 인챈트 결합 최적 순서 추천
- **상수**: ANVIL_SCAN_RADIUS = 16.0, MAX_REPAIR_COST = 39, COMBINE_ORDER_OPTIMIZE = true
- **의존**: 없음

### 126. UtilityCraftingOptimizer 제작 최적화
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityCraftingOptimizer.java
- **작업**: 제작 레시피의 재료 최적 사용 계산. 한번에 최대 제작 수량 산출. 대체 레시피 탐색
- **상수**: MAX_CRAFT_BATCH = 64, RECIPE_SEARCH_DEPTH = 3, MATERIAL_BUFFER = 1.1
- **의존**: 없음

### 127. UtilityGrindstoneEvaluator 숫돌 평가
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityGrindstoneEvaluator.java
- **작업**: 숫돌로 제거할 인챈트의 가치 평가. 저주 제거 우선. 경험치 회수량 추정. 가치 있는 인챈트 제거 경고
- **상수**: CURSE_REMOVE_PRIORITY = 1.0, XP_RETURN_ESTIMATE = 0.5, VALUABLE_ENCHANT_WARNING = true
- **의존**: 없음

### 128. UtilitySmithingPlanner 대장장이 작업 계획
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySmithingPlanner.java
- **작업**: 네더라이트 업그레이드 계획. 필요 재료(네더라이트 인골+다이아 장비+대장장이 주형) 확인. 우선순위(검>흉갑>곡괭이)
- **상수**: NETHERITE_INGOT_PRIORITY = 0.9, SWORD_UPGRADE_PRIORITY = 1.0, CHESTPLATE_PRIORITY = 0.9, PICKAXE_PRIORITY = 0.8
- **의존**: 없음

### 129. UtilityStonecutterOptimizer 석재 절단기 최적화
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityStonecutterOptimizer.java
- **작업**: 석재 절단기로 가공할 때 vs 작업대로 제작할 때 재료 효율 비교. 더 효율적인 방법 추천
- **상수**: STONECUTTER_EFFICIENCY_BONUS = 0.5, SLAB_RATIO = 2.0, STAIR_RATIO = 1.0
- **의존**: 없음

### 130. UtilityLightPlacer 조명 배치
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityLightPlacer.java
- **작업**: 어두운 지점(밝기 < 7) 감지. 횃불/랜턴 최적 배치 위치 계산(7블록 간격). 인벤토리에서 조명 블록 사용
- **상수**: DARK_THRESHOLD = 7, TORCH_SPACING = 7, LANTERN_SPACING = 8, SCAN_RADIUS = 32.0
- **의존**: 없음

### 131. UtilityLightingPlanner 조명 계획
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityLightingPlanner.java
- **작업**: 넓은 영역의 조명 계획 생성. 몹 스폰 방지를 위한 최소 조명 배치 맵. 필요 횃불 수 계산
- **상수**: PLAN_AREA_MAX = 2048, MOB_SPAWN_LIGHT_THRESHOLD = 0, PLAN_CACHE_TTL = 6000
- **의존**: UtilityLightPlacer

### 132. UtilityMapManager 지도 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityMapManager.java
- **작업**: 빈 지도 제작, 지도 확장(종이+나침반), 탐사 영역 지도화, 지도 복제. 탐사율 추적
- **상수**: MAP_CRAFT_PAPER = 8, MAP_EXPAND_PAPER = 8, EXPLORATION_CHECK_INTERVAL = 600
- **의존**: 없음

### 133. UtilityCompassManager 나침반 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityCompassManager.java
- **작업**: 나침반으로 스폰 포인트/로드스톤 방향 안내. 로드스톤 나침반 제작 및 설정. 방향 데이터 제공
- **상수**: LODESTONE_LINK_RANGE = 5.0, COMPASS_UPDATE_INTERVAL = 20, DIRECTION_PRECISION = 5.0
- **의존**: 없음

### 134. UtilityRepairAdvisor 수리 어드바이저
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityRepairAdvisor.java
- **작업**: 장비 내구도 추적. 수리 방법(모루/숫돌/제작) 비교. 수리 비용 대비 효과 산출. 수리 시기 추천
- **상수**: REPAIR_URGENCY_THRESHOLD = 0.2, ANVIL_VS_CRAFT_THRESHOLD = 0.5, REPAIR_NOTIFICATION_ENABLED = true
- **의존**: 없음

### 135. UtilityEnderChestManager 엔더 상자 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityEnderChestManager.java
- **작업**: 엔더 상자 위치 기억. 귀중품(다이아, 네더라이트, 인챈트 장비) 자동 보관. 엔더 상자 내용 인덱싱
- **상수**: ENDER_CHEST_SCAN_RADIUS = 32.0, VALUABLE_ITEM_AUTO_STORE = true, MAX_TRACKED_ITEMS = 27
- **의존**: 없음

### 136. UtilityXpManager 경험치 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityXpManager.java
- **작업**: 현재 경험치/레벨 추적. 인챈트/수리에 필요한 레벨 계산. 경험치 수집(몹/광석/제련) 효율 추적
- **상수**: XP_BOTTLE_VALUE = 7.0, ENCHANT_MIN_LEVEL = 1, REPAIR_XP_COST_ESTIMATE = 0.5
- **의존**: 없음

### 137. UtilityFoodQualityRanker 음식 품질 순위
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityFoodQualityRanker.java
- **작업**: 보유 음식을 영양/포화도/효과로 순위화. 금사과>스테이크>구운감자>빵>사과 등. 최적 식사 추천
- **상수**: GOLDEN_APPLE_SCORE = 1.0, STEAK_SCORE = 0.8, BREAD_SCORE = 0.4, ROTTEN_FLESH_SCORE = 0.05
- **의존**: 없음

### 138. UtilityFoodStorageManager 식량 저장 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityFoodStorageManager.java
- **작업**: 식량 전용 상자 지정. 유형별(고기/곡물/과일/포션) 분류 저장. 비축량 모니터링. 부족 경고
- **상수**: MIN_FOOD_RESERVE = 64, FOOD_TYPES = 4, STORAGE_CHECK_INTERVAL = 600, LOW_FOOD_WARNING = 16
- **의존**: UtilityChestOrganizer

### 139. UtilityAutoEat 자동 식사
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityAutoEat.java
- **작업**: 배고픔 게이지 임계값 이하 시 인벤토리에서 최적 음식 선택 후 자동 섭취. 전투 중에는 즉시 효과 음식 우선
- **상수**: HUNGER_EAT_THRESHOLD = 14.0, COMBAT_EAT_THRESHOLD = 8.0, GOLDEN_APPLE_EMERGENCY_HEALTH = 6.0
- **의존**: UtilityFoodQualityRanker

### 140. UtilityDeathPrevention 죽음 방지 시스템
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityDeathPrevention.java
- **작업**: 체력 위험 시(4HP 이하) 비상 조치 자동 실행. 불사의 토템 장착 확인, 금사과 즉시 섭취, 회피 기동
- **상수**: CRITICAL_HEALTH = 4.0, TOTEM_CHECK_ENABLED = true, GOLDEN_APPLE_EMERGENCY = true, FLEE_ON_CRITICAL = true
- **의존**: 없음

### 141. UtilityEmergencyResponse 비상 대응
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityEmergencyResponse.java
- **작업**: 비상 상황(화재/폭발/다수 적) 시 대응 프로토콜 실행. 물 양동이 사용, 도주 경로 계산, 구조 요청
- **상수**: FIRE_RESPONSE_RANGE = 5.0, EXPLOSION_FLEE_RANGE = 10.0, SOS_ENABLED = true
- **의존**: UtilityDeathPrevention

### 142. UtilityHopperManager 호퍼 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityHopperManager.java
- **작업**: 호퍼 체인 추적. 막힌 호퍼 감지(출력 차단). 자동 분류 시스템(호퍼+상자) 설계 제안
- **상수**: HOPPER_SCAN_RADIUS = 16.0, BLOCKED_CHECK_INTERVAL = 200, MAX_CHAIN_LENGTH = 10
- **의존**: 없음

### 143. UtilityDispenserController 디스펜서 컨트롤러
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityDispenserController.java
- **작업**: 디스펜서/드로퍼 위치 추적. 내용물 확인. 자동 재충전(화살, 물 양동이 등). 레드스톤 신호 관리
- **상수**: DISPENSER_SCAN_RADIUS = 16.0, REFILL_CHECK_INTERVAL = 400, MIN_AMMO_RESERVE = 16
- **의존**: 없음

### 144. UtilityRedstoneBuilder 레드스톤 기본 회로 건설
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityRedstoneBuilder.java
- **작업**: 기본 레드스톤 회로(버튼→문, 레버→피스톤, 압력판→램프) 건설. 설계도 기반 배치
- **상수**: REDSTONE_PLACE_RANGE = 5.0, MAX_CIRCUIT_BLOCKS = 64, SIGNAL_TEST_DELAY_TICKS = 20
- **의존**: 없음

### 145. UtilityBoatNavigation 보트 항해
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityBoatNavigation.java
- **작업**: 넓은 수역 발견 시 보트 제작/탑승. 수상 경로 탐색. 목적지 도달 시 하선. 보트 보관
- **상수**: WATER_BODY_MIN_SIZE = 100, BOAT_CRAFT_ENABLED = true, SHORE_DETECTION_RANGE = 8.0
- **의존**: 없음

### 146. UtilityMinecartTransport 마인카트 운송
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityMinecartTransport.java
- **작업**: 레일 네트워크 감지. 마인카트 탑승/하차. 목적지 역(표지판 기반) 인식. 상자 마인카트 하역
- **상수**: RAIL_DETECT_RADIUS = 32.0, STATION_SIGN_CHECK = true, MINECART_SPEED_ESTIMATE = 8.0
- **의존**: 없음

### 147. UtilitySignManager 표지판 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySignManager.java
- **작업**: 표지판 읽기(텍스트 추출), 웨이포인트 표지판 배치, 방향 안내 표지판 해석. 표지판 네트워크 기반 내비게이션
- **상수**: SIGN_READ_RANGE = 5.0, WAYPOINT_PREFIX = "[WP]", DIRECTION_PREFIX = "[DIR]"
- **의존**: 없음

### 148. UtilityBedColorManager 침대 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityBedColorManager.java
- **작업**: 침대 위치 추적. 수면 시간(밤) 감지. 자동 수면 실행. 침대 파괴 감지 시 새 침대 배치
- **상수**: SLEEP_TRIGGER_TICK = 12542, BED_SCAN_RADIUS = 32.0, BED_DESTROYED_RECHECK = 200
- **의존**: 없음

### 149. UtilityRespawnAnchorManager 리스폰 앵커 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityRespawnAnchorManager.java
- **작업**: 네더에서 리스폰 앵커 위치 추적. 글로우스톤 충전 관리(최대 4충전). 충전 부족 경고
- **상수**: MAX_CHARGES = 4, CHARGE_WARNING_THRESHOLD = 1, ANCHOR_SCAN_RADIUS = 32.0
- **의존**: 없음

### 150. UtilityCampfireCooking 캠프파이어 요리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityCampfireCooking.java
- **작업**: 캠프파이어 위치 추적. 생고기 자동 배치(최대 4개 동시 조리). 완료된 음식 회수. 연료(원목) 없이 사용 가능 활용
- **상수**: MAX_ITEMS_PER_CAMPFIRE = 4, COOK_TIME_TICKS = 600, CAMPFIRE_SCAN_RADIUS = 16.0
- **의존**: 없음

### 151. UtilityWeatherResponse 날씨 대응
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityWeatherResponse.java
- **작업**: 비=실내 작업 전환, 천둥=피뢰침 확인+피난, 맑음=야외 탐험. 날씨 변화 감지 시 행동 조정
- **상수**: RAIN_INDOOR_PRIORITY = 0.6, THUNDER_SHELTER_PRIORITY = 0.9, CLEAR_OUTDOOR_PRIORITY = 0.4
- **의존**: 없음

### 152. UtilityNightSurvival 야간 생존
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityNightSurvival.java
- **작업**: 밤(13000틱~) 시 행동 모드 전환. 침대 가능=수면, 불가능=거점 방어. 야간 순찰 모드 지원
- **상수**: NIGHT_START_TICK = 13000, SLEEP_PRIORITY = 0.8, DEFENSE_PRIORITY = 0.7, PATROL_ENABLED = false
- **의존**: UtilityBedColorManager

### 153. UtilityDailyRoutine 일일 루틴 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityDailyRoutine.java
- **작업**: 하루 일과(아침=자원 정리, 오전=채굴/탐험, 오후=건축/농업, 저녁=수리/정리, 밤=수면) 자동 스케줄링
- **상수**: MORNING_TICK = 0, FORENOON_TICK = 3000, AFTERNOON_TICK = 6000, EVENING_TICK = 10000, NIGHT_TICK = 13000
- **의존**: 없음

### 154. UtilityMaintenanceSchedule 유지보수 스케줄
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityMaintenanceSchedule.java
- **작업**: 주기적 유지보수 태스크(도구 수리, 상자 정리, 조명 보충, 울타리 검사) 자동 예약
- **상수**: MAINTENANCE_INTERVAL_TICKS = 24000, REPAIR_CHECK = true, ORGANIZE_CHECK = true, LIGHTING_CHECK = true
- **의존**: UtilityRepairAdvisor, UtilityChestOrganizer

### 155. UtilityResourceBudget 자원 예산 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityResourceBudget.java
- **작업**: 주요 자원(철/금/다이아/에메랄드/목재/석재) 보유량 추적. 최소 비축량 설정. 부족 시 수집 태스크 생성
- **상수**: IRON_MIN_RESERVE = 32, GOLD_MIN_RESERVE = 16, DIAMOND_MIN_RESERVE = 8, WOOD_MIN_RESERVE = 64
- **의존**: 없음

### 156. UtilityResourceAlert 자원 경보
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityResourceAlert.java
- **작업**: 핵심 자원(식량, 도구, 무기, 건축 자재) 부족 시 경보. 긴급도 순위화. 수집 태스크 자동 제안
- **상수**: FOOD_ALERT_THRESHOLD = 16, TOOL_ALERT_DURABILITY = 50, WEAPON_ALERT_DURABILITY = 30
- **의존**: UtilityResourceBudget

### 157. UtilityFallbackFinder 대체 수단 탐색
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityFallbackFinder.java
- **작업**: 원하는 도구/재료가 없을 때 대체 수단 탐색. 돌 곡괭이 없으면→나무 곡괭이 사용, 철 없으면→돌 대체
- **상수**: FALLBACK_SEARCH_DEPTH = 3, DOWNGRADE_EFFICIENCY_PENALTY = 0.3, NO_FALLBACK_ALERT = true
- **의존**: 없음

### 158. UtilityPriorityManager 유틸리티 우선순위 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityPriorityManager.java
- **작업**: 여러 유틸리티 태스크의 우선순위 결정. 긴급도(식량<체력<무기)+중요도+편의성 가중합
- **상수**: URGENCY_WEIGHT = 0.5, IMPORTANCE_WEIGHT = 0.3, CONVENIENCE_WEIGHT = 0.2
- **의존**: 없음

### 159. UtilityReportGenerator 유틸리티 보고서 생성
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityReportGenerator.java
- **작업**: 유틸리티 시스템 현황 보고서. 자원 상태, 장비 내구도, 식량 비축, 조명 상태, 보안 상태 종합
- **상수**: REPORT_INTERVAL = 6000, MAX_REPORT_ITEMS = 20, REPORT_CATEGORIES = 8
- **의존**: 모든 핵심 Utility* 클래스

### 160. UtilityEventBus 유틸리티 이벤트 버스
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityEventBus.java
- **작업**: 유틸리티 서브시스템 간 이벤트 전달. "상자 가득참"→정리 트리거, "도구 파손"→수리 트리거, "식량 부족"→수집 트리거
- **상수**: MAX_EVENT_QUEUE = 50, EVENT_TTL_TICKS = 100, EVENT_PRIORITY_LEVELS = 3
- **의존**: 없음

### 161. UtilityLearningTracker 유틸리티 학습 추적
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityLearningTracker.java
- **작업**: 유틸리티 태스크(제작/인챈트/양조/정리) 효율성 학습. 자주 사용하는 레시피, 최적 경로, 시간대별 효율 추적
- **상수**: LEARNING_HISTORY_SIZE = 50, EFFICIENCY_IMPROVEMENT_TARGET = 0.1, SKILL_CATEGORIES = 8
- **의존**: 없음

### 162. UtilityHistory 유틸리티 이력 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityHistory.java
- **작업**: 모든 유틸리티 행동 이력 기록. 타임스탬프, 행동 종류, 결과, 소요 시간 저장. 최근 N건 유지
- **상수**: HISTORY_MAX_SIZE = 200, CLEANUP_INTERVAL = 6000, RECORD_DETAIL_LEVEL = 2
- **의존**: 없음

### 163. UtilitySafeReturn 안전 복귀
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySafeReturn.java
- **작업**: 위험 시/인벤토리 풀 시/밤 시 거점으로 안전 복귀. 최단 안전 경로 계산. 복귀 후 정리 작업
- **상수**: RETURN_TRIGGER_INVENTORY_FULL = 0.9, RETURN_TRIGGER_HEALTH_LOW = 6.0, RETURN_SPEED_BOOST = 1.2
- **의존**: 없음

### 164. UtilitySettings 유틸리티 설정
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySettings.java
- **작업**: 유틸리티 시스템 전역 설정 관리. 자동 정리 on/off, 자동 식사 on/off, 야간 수면 on/off 등 토글
- **상수**: AUTO_ORGANIZE_DEFAULT = true, AUTO_EAT_DEFAULT = true, AUTO_SLEEP_DEFAULT = true
- **의존**: 없음

### 165. UtilityBlockInteractor 블록 상호작용
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityBlockInteractor.java
- **작업**: 문 열기/닫기, 레버 당기기, 버튼 누르기, 트랩도어 조작 등 블록 상호작용 로직 구현
- **상수**: INTERACTION_RANGE = 4.0, DOOR_AUTO_CLOSE_TICKS = 60, LEVER_TOGGLE_COOLDOWN = 20
- **의존**: 없음

### 166. UtilityBatchProcessor 일괄 처리기
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityBatchProcessor.java
- **작업**: 반복 유틸리티 작업(다수 아이템 제련, 다수 블록 배치, 다수 아이템 정리)을 배치로 묶어 효율 실행
- **상수**: BATCH_MAX_SIZE = 64, BATCH_TICK_BUDGET = 5, BATCH_PRIORITY = 0.4
- **의존**: 없음

### 167. UtilityChainExecutor 체인 실행기
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityChainExecutor.java
- **작업**: 연쇄 유틸리티 작업(채굴→제련→제작→인챈트) 순서 실행. 선행 태스크 완료 후 자동 후행 태스크 시작
- **상수**: MAX_CHAIN_LENGTH = 5, CHAIN_STEP_TIMEOUT = 6000, AUTO_CONTINUE_ENABLED = true
- **의존**: 없음

### 168. UtilityAchievements 유틸리티 업적
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityAchievements.java
- **작업**: 유틸리티 관련 업적 추적(100번 제작, 1000블록 정리, 첫 네더라이트 업그레이드 등). 달성 시 알림
- **상수**: CRAFT_100_THRESHOLD = 100, ORGANIZE_1000_THRESHOLD = 1000, ACHIEVEMENT_NOTIFY = true
- **의존**: 없음

### 169. UtilityAlertSystem 유틸리티 경보 시스템
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityAlertSystem.java
- **작업**: 모든 유틸리티 서브시스템의 경보를 중앙 수집. 우선순위 정렬, 중복 경보 억제, 플레이어 전달
- **상수**: MAX_ALERTS = 10, ALERT_COOLDOWN = 200, CRITICAL_ALERT_BYPASS_COOLDOWN = true
- **의존**: 없음

### 170. UtilityFailureReport 실패 보고
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityFailureReport.java
- **작업**: 유틸리티 태스크 실패 시 원인, 상황, 시도한 행동, 제안 대안을 포함한 보고서 생성
- **상수**: REPORT_MAX_SIZE = 10, FAILURE_HISTORY = 20, ALTERNATIVE_SUGGEST_COUNT = 3
- **의존**: 없음

### 171. UtilitySystemHealthCheck 시스템 건강 검사
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySystemHealthCheck.java
- **작업**: 유틸리티 서브시스템별 정상 동작 확인. 에러율, 응답 시간, 메모리 사용 추적. 이상 시 경고
- **상수**: HEALTH_CHECK_INTERVAL = 6000, ERROR_RATE_THRESHOLD = 0.1, RESPONSE_TIME_THRESHOLD_MS = 5.0
- **의존**: 없음

### 172. UtilitySystemCodec 시스템 직렬화
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySystemCodec.java
- **작업**: 유틸리티 시스템 상태(설정, 위치 캐시, 통계)를 NBT로 직렬화/역직렬화. 서버 재시작 시 복원
- **상수**: NBT_VERSION = 1, SAVE_INTERVAL = 6000, MAX_SERIALIZED_SIZE = 32768
- **의존**: 없음

### 173. UtilityTaskController 유틸리티 태스크 컨트롤러 핵심 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: 유틸리티 관련 명령 수신 시 적절한 Utility* 헬퍼 호출. "상자 정리"→UtilityChestOrganizer, "인챈트"→UtilityEnchantController, "수리"→UtilityRepairAdvisor
- **상수**: COMMAND_ROUTING_MAP_SIZE = 20, DEFAULT_TASK_TIMEOUT = 6000, TASK_QUEUE_SIZE = 10
- **의존**: 모든 Utility* 클래스

### 174. UtilityIntegratorTick 유틸리티 시스템 틱 통합
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityIntegratorTick.java
- **작업**: 모든 Utility* 서브시스템의 틱 로직을 통합 관리. 스태거링 적용, 에러 격리, 성능 모니터링
- **상수**: SUBSYSTEM_COUNT = 50, STAGGER_OFFSET = 2, TICK_BUDGET_MS = 3.0, ERROR_ISOLATE = true
- **의존**: 모든 Utility* 클래스

### 175. UtilitySystemManager 유틸리티 시스템 매니저
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySystemManager.java
- **작업**: 모든 유틸리티 서브시스템 초기화, 라이프사이클 관리, 상태 조회 통합 인터페이스 제공
- **상수**: INIT_ORDER_SIZE = 10, SHUTDOWN_TIMEOUT_TICKS = 100, MANAGER_TICK_INTERVAL = 5
- **의존**: 모든 Utility* 클래스

### 176. UtilityBrewingAutoController 양조 자동 컨트롤러
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityBrewingAutoController.java
- **작업**: 포션 재고 목표 설정(치유 포션 3개, 힘 포션 2개 등). 부족 시 자동 양조. 재료 확인 및 수집 연동
- **상수**: HEALING_POTION_TARGET = 3, STRENGTH_POTION_TARGET = 2, FIRE_RESISTANCE_TARGET = 2, AUTO_BREW_INTERVAL = 6000
- **의존**: UtilityBrewingController

### 177. UtilityFurnaceSelector 화로 선택기
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityFurnaceSelector.java
- **작업**: 제련 대상에 따라 최적 화로 선택. 음식→훈연기, 광석→용광로, 기타→일반 화로. 빈 화로 우선
- **상수**: SMOKER_FOOD_SPEED = 2.0, BLAST_FURNACE_ORE_SPEED = 2.0, FURNACE_DEFAULT_SPEED = 1.0
- **의존**: UtilityFurnaceManager

### 178. UtilityCartographyManager 지도제작 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityCartographyManager.java
- **작업**: 지도제작대 위치 추적. 지도 복제, 확대, 잠금 기능 실행. 탐험 기록 보존
- **상수**: CARTOGRAPHY_TABLE_RANGE = 16.0, MAP_CLONE_PAPER_COST = 1, MAP_LOCK_GLASS_PANE_COST = 1
- **의존**: UtilityMapManager

### 179. UtilityExplorationChecklist 탐험 체크리스트
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityExplorationChecklist.java
- **작업**: 탐험 전 체크리스트(식량/무기/도구/횃불/침대) 자동 확인. 부족 아이템 알림. 출발 준비 상태 판정
- **상수**: MIN_FOOD_FOR_EXPEDITION = 32, MIN_TORCHES = 32, TOOL_DURABILITY_MIN = 0.5, CHECKLIST_ITEMS = 8
- **의존**: 없음

### 180. UtilityRoutinePlanner 루틴 계획
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityRoutinePlanner.java
- **작업**: 반복 유틸리티 작업을 루틴으로 등록. 아침 정리, 저녁 수리, 주기적 순찰 등. 루틴 실행/건너뛰기/수정
- **상수**: MAX_ROUTINES = 10, ROUTINE_CHECK_INTERVAL = 100, SKIP_IF_BUSY = true
- **의존**: UtilityDailyRoutine

---

## E. 생존 자동화 완전체 (181-240)

### 181. UtilitySurvivalManager 생존 시스템 매니저
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalManager.java
- **작업**: 모든 생존 서브시스템(식량/체력/몹대응/환경대응)을 통합 관리. 우선순위 기반 대응. 상태 모니터링
- **상수**: SURVIVAL_TICK_INTERVAL = 10, SUBSYSTEM_COUNT = 30, CRITICAL_PRIORITY = 1.0
- **의존**: 모든 UtilitySurvival* 클래스

### 182. UtilitySurvivalPotionStock 포션 비축 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalPotionStock.java
- **작업**: 생존 포션(치유/재생/화염저항/힘) 비축량 추적. 최소 비축량 미달 시 양조 태스크 생성
- **상수**: HEALING_MIN = 3, REGEN_MIN = 2, FIRE_RESIST_MIN = 2, STRENGTH_MIN = 1
- **의존**: UtilityBrewingController

### 183. UtilitySurvivalGoldenApple 금사과 비상 재고
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalGoldenApple.java
- **작업**: 금사과(일반/인챈트) 보유량 추적. 비상시만 사용(체력 4 이하). 금 8개+사과 1개 제작 자동화
- **상수**: GOLDEN_APPLE_RESERVE = 2, EMERGENCY_HEALTH_THRESHOLD = 4.0, CRAFT_GOLD_COST = 8
- **의존**: 없음

### 184. UtilitySurvivalTotemPriority 불사의 토템 우선 장착
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalTotemPriority.java
- **작업**: 불사의 토템 보유 시 오프핸드에 자동 장착. 위험 상황(전투/네더/보스) 시 토템 우선. 토템 소진 경고
- **상수**: TOTEM_AUTO_EQUIP = true, DANGER_ZONE_DETECTION = true, TOTEM_USED_ALERT = true
- **의존**: 없음

### 185. UtilitySurvivalCreeperDistance 크리퍼 거리유지
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalCreeperDistance.java
- **작업**: 크리퍼 감지 시 안전 거리(7블록+) 유지. 충전 크리퍼는 10블록+. 폭발 반경 밖으로 이동 후 원거리 공격 또는 도주
- **상수**: CREEPER_SAFE_DISTANCE = 7.0, CHARGED_CREEPER_SAFE_DISTANCE = 10.0, EXPLOSION_RADIUS = 3.0
- **의존**: 없음

### 186. UtilitySurvivalSkeletonDodge 스켈레톤 회피
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalSkeletonDodge.java
- **작업**: 스켈레톤 화살 회피 기동. 방패 올리기, 엄폐물 뒤로 이동, 지그재그 접근. 화살 소리 감지
- **상수**: SKELETON_DETECT_RANGE = 24.0, SHIELD_BLOCK_ANGLE = 60.0, COVER_SEARCH_RADIUS = 8.0
- **의존**: 없음

### 187. UtilitySurvivalWardenStealth 워든 스텔스
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalWardenStealth.java
- **작업**: 워든 감지 시 즉시 정지. 웅크리기(shift) 이동. 소음 최소화(블록 파괴/배치 금지). sculk sensor 우회 경로
- **상수**: WARDEN_STEALTH_RANGE = 24.0, SNEAK_SPEED = 0.3, NOISE_ACTIONS_BLOCKED = true
- **의존**: 없음

### 188. UtilitySurvivalEndPrep 엔드 차원 준비
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalEndPrep.java
- **작업**: 엔드 포탈 진입 전 체크리스트. 엔더 진주 충분, 호박 머리(엔더맨 방지), 물 양동이, 침대(리스폰), 블록(발판)
- **상수**: ENDER_PEARL_MIN = 16, PUMPKIN_HEAD_REQUIRED = true, WATER_BUCKET_MIN = 1, BLOCKS_MIN = 64
- **의존**: 없음

### 189. UtilitySurvivalNetherKit 네더 장비 키트
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalNetherKit.java
- **작업**: 네더 포탈 진입 전 체크리스트. 화염 저항 포션, 금 방어구(피글린), 내화 블록, 식량, 흑요석(복귀 포탈)
- **상수**: FIRE_RESIST_POTION_MIN = 2, GOLD_ARMOR_REQUIRED = true, OBSIDIAN_MIN = 10, FOOD_MIN = 32
- **의존**: 없음

### 190. UtilitySurvivalRaidDefense 레이드 방어
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalRaidDefense.java
- **작업**: 레이드 감지 시 방어 모드 활성화. 마을 중심으로 이동, 주민 보호, 적 우선순위(레이더>에보커>빈디케이터) 설정
- **상수**: RAID_RESPONSE_PRIORITY = 0.95, VILLAGE_CENTER_RANGE = 32.0, RAIDER_KILL_PRIORITY = 0.8
- **의존**: 없음

### 191. UtilitySurvivalHostileProtocol 적대 몹 대응 프로토콜
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalHostileProtocol.java
- **작업**: 몹 타입별 대응 프로토콜 매핑. 크리퍼=거리유지, 스켈레톤=엄폐, 워든=스텔스, 위더스켈레톤=방패+후퇴
- **상수**: PROTOCOL_MAP_SIZE = 20, DEFAULT_PROTOCOL = 0, PROTOCOL_SWITCH_COOLDOWN = 20
- **의존**: 모든 UtilitySurvival*Response 클래스

### 192. UtilitySurvivalDrowningPrevention 익사 방지
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalDrowningPrevention.java
- **작업**: 수중 체류 시 공기 게이지 추적. 임계값 이하 시 수면으로 상승. 수중 호흡 인챈트/포션 확인
- **상수**: AIR_WARNING_THRESHOLD = 60, SURFACE_PRIORITY = 0.95, RESPIRATION_CHECK = true
- **의존**: 없음

### 193. UtilitySurvivalFallDamagePrevention 낙하 피해 방지
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalFallDamagePrevention.java
- **작업**: 높은 곳에서 떨어질 때 물 양동이 사용 또는 건초 더미 위 착지. 절벽 감지 시 경고
- **상수**: FALL_WARNING_HEIGHT = 4.0, WATER_BUCKET_TRIGGER_HEIGHT = 8.0, CLIFF_DETECT_RANGE = 3.0
- **의존**: 없음

### 194. UtilitySurvivalLavaResponse 용암 대응
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalLavaResponse.java
- **작업**: 용암 근접/접촉 시 즉시 후퇴. 화염 저항 포션 자동 사용. 물 양동이로 흑요석 생성 경로 확보
- **상수**: LAVA_DETECT_RANGE = 3.0, FIRE_RESIST_AUTO_USE = true, WATER_BUCKET_BRIDGE = true
- **의존**: 없음

### 195. UtilitySurvivalFireResistance 화염 저항 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalFireResistance.java
- **작업**: 네더/용암 지역에서 화염 저항 포션 효과 유지. 효과 만료 전 경고. 자동 재사용
- **상수**: FIRE_RESIST_WARNING_TICKS = 200, AUTO_REAPPLY = true, NETHER_AUTO_USE = true
- **의존**: UtilitySurvivalPotionStock

### 196. UtilitySurvivalPoisonResponse 독 대응
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalPoisonResponse.java
- **작업**: 독 효과 감지 시 우유 양동이 사용으로 해제. 꿀로 대체 가능. 독 원인(동굴거미/마녀/복어) 회피
- **상수**: POISON_MILK_CURE = true, HONEY_ALTERNATIVE = true, CAVE_SPIDER_AVOID_RANGE = 4.0
- **의존**: 없음

### 197. UtilitySurvivalHungerResponse 배고픔 대응
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalHungerResponse.java
- **작업**: 배고픔 0(기아) 방지. 식량 부족 시 비상 수집(가까운 작물 수확, 동물 도축). 포화도 관리
- **상수**: STARVATION_THRESHOLD = 2, EMERGENCY_HARVEST_RANGE = 32.0, EMERGENCY_KILL_ENABLED = true
- **의존**: 없음

### 198. UtilitySurvivalEndermanPrevention 엔더맨 적대화 방지
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalEndermanPrevention.java
- **작업**: 엔더맨 시선 회피(머리 방향 제한). 호박 머리 착용 추천. 적대화 시 물 근처로 도주
- **상수**: ENDERMAN_AVOID_GAZE = true, PUMPKIN_EQUIP_SUGGEST = true, WATER_FLEE_RANGE = 16.0
- **의존**: 없음

### 199. UtilitySurvivalPhantomResponse 팬텀 대응
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalPhantomResponse.java
- **작업**: 팬텀 감지 시 지붕 아래로 이동. 수면 추천(팬텀 스폰 방지). 공중 회피 기동
- **상수**: PHANTOM_DETECT_RANGE = 48.0, ROOF_SEEK_PRIORITY = 0.8, SLEEP_RECOMMEND_INSOMNIA_DAYS = 3
- **의존**: 없음

### 200. UtilitySurvivalPillagerResponse 약탈자 대응
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalPillagerResponse.java
- **작업**: 약탈자 전초기지/순찰대 감지 시 회피 또는 교전 판단. 불길한 징조(Bad Omen) 획득 경고. 마을 접근 금지 조언
- **상수**: OUTPOST_AVOID_RANGE = 64.0, PATROL_ENGAGE_THRESHOLD = 0.7, BAD_OMEN_WARNING = true
- **의존**: 없음

### 201. UtilitySurvivalGhastDeflect 가스트 화염구 반사
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalGhastDeflect.java
- **작업**: 가스트 화염구 접근 감지. 타이밍 맞춰 반사(공격) 또는 회피. 엄폐물 뒤로 이동
- **상수**: FIREBALL_DETECT_RANGE = 32.0, DEFLECT_TIMING_TICKS = 5, COVER_SEEK_RANGE = 8.0
- **의존**: 없음

### 202. UtilitySurvivalBlazeDodge 블레이즈 회피
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalBlazeDodge.java
- **작업**: 블레이즈 화염구 연사 회피. 방패 활용. 눈덩이 공격(3데미지) 추천. 안전 거리 유지
- **상수**: BLAZE_SAFE_RANGE = 12.0, SNOWBALL_DAMAGE = 3.0, SHIELD_BLOCK_ENABLED = true
- **의존**: 없음

### 203. UtilitySurvivalZombieSiege 좀비 포위 대응
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalZombieSiege.java
- **작업**: 다수 좀비 포위 시 대응. 높은 곳으로 이동(2블록 이상), 좁은 통로에서 1:1 교전, 주민 보호
- **상수**: SIEGE_ZOMBIE_COUNT = 5, HIGH_GROUND_ADVANTAGE = 2.0, FUNNEL_FIGHT_ENABLED = true
- **의존**: 없음

### 204. UtilitySurvivalSpiderAmbush 거미 매복 대응
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalSpiderAmbush.java
- **작업**: 거미(천장/벽 타기) 매복 감지. 벽/천장 거미 경고. 동굴거미 독 대비 우유 준비
- **상수**: SPIDER_DETECT_RANGE = 12.0, CEILING_CHECK_ENABLED = true, MILK_FOR_CAVE_SPIDER = true
- **의존**: 없음

### 205. UtilitySurvivalWitchDodge 마녀 회피
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalWitchDodge.java
- **작업**: 마녀의 투척 포션(독/느림/약화) 회피. 포션 궤적 예측 후 옆으로 이동. 빠른 접근 후 근접 공격
- **상수**: WITCH_DETECT_RANGE = 16.0, POTION_DODGE_RANGE = 3.0, RUSH_ATTACK_RANGE = 4.0
- **의존**: 없음

### 206. UtilitySurvivalShulkerDodge 셜커 회피
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalShulkerDodge.java
- **작업**: 셜커 유도탄 감지 및 회피. 공중 부양 효과 시 블록 위에 착지 준비. 방패로 유도탄 차단
- **상수**: SHULKER_BULLET_DETECT = 16.0, LEVITATION_COUNTER_BLOCKS = true, SHIELD_BLOCK_BULLET = true
- **의존**: 없음

### 207. UtilitySurvivalVindicatorResponse 빈디케이터 대응
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalVindicatorResponse.java
- **작업**: 빈디케이터의 높은 공격력 대비. 방패 필수. 1:1 교전 유도. 다수 시 후퇴
- **상수**: VINDICATOR_DAMAGE = 13.0, SHIELD_ESSENTIAL = true, FLEE_IF_OUTNUMBERED = 3
- **의존**: 없음

### 208. UtilitySurvivalEvokerResponse 에보커 대응
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalEvokerResponse.java
- **작업**: 에보커의 소환 이빨 회피(측면 이동). 뱅 소환 시 뱅 우선 처리. 불사의 토템 드랍 우선 회수
- **상수**: FANG_DODGE_RANGE = 3.0, VEX_PRIORITY = 0.8, TOTEM_PICKUP_PRIORITY = 1.0
- **의존**: 없음

### 209. UtilitySurvivalHoglinResponse 호글린 대응
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalHoglinResponse.java
- **작업**: 호글린의 돌진 공격 회피. 뒤집힌 곰팡이로 도주(호글린 기피). 가까운 워프드 버섯 활용
- **상수**: HOGLIN_CHARGE_RANGE = 10.0, WARPED_FUNGUS_REPEL_RANGE = 8.0, FLEE_PRIORITY = 0.7
- **의존**: 없음

### 210. UtilitySurvivalPiglinManagement 피글린 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalPiglinManagement.java
- **작업**: 금 방어구 착용 상태 관리. 금 블록/상자 열기 금지(적대화 방지). 적대화 시 금 인골 투척으로 진정
- **상수**: GOLD_ARMOR_SLOT_CHECK = true, CHEST_OPEN_BLOCK = true, GOLD_INGOT_CALM_RANGE = 8.0
- **의존**: 없음

### 211. UtilitySurvivalFoodStockTarget 식량 비축 목표
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityFoodStockTarget.java
- **작업**: 상황별 식량 비축 목표 설정. 탐험=64개, 전투=32개, 거점=128개. 목표 미달 시 수집 태스크
- **상수**: EXPLORE_FOOD_TARGET = 64, COMBAT_FOOD_TARGET = 32, BASE_FOOD_TARGET = 128
- **의존**: 없음

### 212. UtilitySurvivalArmorAlert 방어구 경보
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalArmorAlert.java
- **작업**: 방어구 내구도 20% 이하 경보. 미착용 슬롯 경보. 더 좋은 방어구 보유 시 교체 추천
- **상수**: DURABILITY_WARNING_RATIO = 0.2, EMPTY_SLOT_ALERT = true, UPGRADE_SUGGEST_ENABLED = true
- **의존**: 없음

### 213. UtilitySurvivalWaterBucket 물 양동이 비상용
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalWaterBucket.java
- **작업**: 물 양동이 보유 확인(낙하 방지, 용암 대응, 화재 진압). 미보유 시 수원 탐색 후 확보 태스크
- **상수**: WATER_BUCKET_MIN = 1, WATER_SOURCE_SEARCH_RANGE = 32.0, BUCKET_PRIORITY = 0.7
- **의존**: 없음

### 214. UtilitySurvivalEnderPearl 엔더 진주 비상 텔레포트
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalEnderPearl.java
- **작업**: 위험 탈출용 엔더 진주 보유 확인. 낙하/포위/용암 비상 시 안전 위치로 텔레포트 사용
- **상수**: PEARL_RESERVE = 2, EMERGENCY_USE_HEALTH = 6.0, SAFE_TARGET_RANGE = 16.0
- **의존**: 없음

### 215. UtilitySurvivalEvacuationRoute 대피 경로
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalEvacuationRoute.java
- **작업**: 현재 위치에서 가장 가까운 안전 지점까지의 대피 경로 사전 계산. 위험 발생 시 즉시 사용
- **상수**: ROUTE_PRECALC_INTERVAL = 200, MAX_ROUTES_CACHED = 3, ROUTE_MAX_LENGTH = 64.0
- **의존**: 없음

### 216. UtilitySurvivalSupplyChain 보급 체인
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalSupplyChain.java
- **작업**: 탐험/전투 중 소모품(식량/화살/포션/블록) 자동 보충 체인. 거점 왕복 또는 현지 조달 판단
- **상수**: RESUPPLY_THRESHOLD = 0.3, BASE_RETURN_MAX_DISTANCE = 128.0, LOCAL_SOURCING_RANGE = 32.0
- **의존**: 없음

### 217. UtilitySurvivalPerimeterTorch 경계 횃불 배치
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalPerimeterTorch.java
- **작업**: 캠프/거점 주변 경계선에 횃불 자동 배치. 몹 스폰 방지 밝기 보장. 균등 간격 배치
- **상수**: PERIMETER_RADIUS = 24.0, TORCH_INTERVAL = 6, MIN_LIGHT_LEVEL = 8
- **의존**: 없음

### 218. UtilitySurvivalStormShelter 폭풍 대피
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalStormShelter.java
- **작업**: 천둥번개 시 피뢰침 있는 건물/지하로 대피. 노출된 위치(산 정상, 평원) 회피. 피뢰침 없으면 급조 대피소
- **상수**: THUNDER_SHELTER_PRIORITY = 0.9, LIGHTNING_ROD_SEEK_RANGE = 32.0, EXPOSED_POSITION_FLEE = true
- **의존**: 없음

### 219. UtilitySurvivalFreezingResponse 동결 대응
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalFreezingResponse.java
- **작업**: 가루눈에 빠졌을 때 즉시 탈출. 가죽 부츠 착용 확인(가루눈 방지). 모닥불/용암 근처로 이동하여 해동
- **상수**: FREEZE_DAMAGE_TICK = 40, LEATHER_BOOTS_CHECK = true, HEAT_SOURCE_SEEK_RANGE = 16.0
- **의존**: 없음

### 220. UtilitySurvivalSuffocationEscape 질식 탈출
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalSuffocationEscape.java
- **작업**: 블록 내부에 끼인(질식 피해) 경우 감지. 가장 가까운 공기 블록 방향으로 이동/채굴
- **상수**: SUFFOCATION_DETECT = true, MINE_ESCAPE_ENABLED = true, ESCAPE_DIRECTION_CHECK_RANGE = 3
- **의존**: 없음

### 221. UtilitySurvivalVoidPrevention 보이드 방지
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalVoidPrevention.java
- **작업**: 엔드 가장자리 감지. 보이드(y<-64 또는 엔드 외곽) 근접 시 경고 + 후퇴. 엔더 진주 비상 사용
- **상수**: VOID_WARNING_Y = -50.0, END_EDGE_WARNING_RANGE = 5.0, RETREAT_PRIORITY = 1.0
- **의존**: 없음

### 222. UtilitySurvivalScorer 생존 상태 점수
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalScorer.java
- **작업**: 현재 생존 상태를 종합 점수(0.0~1.0)로 산출. 체력+방어력+식량+포션+장비 가중합. 위험 구역 보정
- **상수**: HEALTH_WEIGHT = 0.3, ARMOR_WEIGHT = 0.2, FOOD_WEIGHT = 0.2, POTION_WEIGHT = 0.15, GEAR_WEIGHT = 0.15
- **의존**: 없음

### 223. UtilitySurvivalLearner 생존 학습
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalLearner.java
- **작업**: 생존 상황(위험 조우, 피해, 회복)의 결과를 학습. 효과적이었던 대응 전략 기억. 실패한 전략 회피
- **상수**: LEARNING_HISTORY_SIZE = 30, STRATEGY_CONFIDENCE_DECAY = 0.01, POSITIVE_OUTCOME_BOOST = 0.2
- **의존**: 없음

### 224. UtilitySurvivalBriefing 생존 브리핑
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalBriefing.java
- **작업**: 새 바이옴/차원 진입 시 해당 지역 생존 정보 브리핑. 위험 요소, 유용 자원, 추천 장비 안내
- **상수**: BRIEFING_COOLDOWN_TICKS = 6000, BRIEFING_MAX_ITEMS = 5, BIOME_CHANGE_DETECT_RANGE = 16.0
- **의존**: 없음

### 225. UtilitySurvivalConfig 생존 설정
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalConfig.java
- **작업**: 생존 시스템 설정 관리. 자동 대응 on/off, 위험 임계값 조정, 비상 자원 사용 허용 여부
- **상수**: AUTO_RESPONSE_DEFAULT = true, DANGER_THRESHOLD_DEFAULT = 0.7, EMERGENCY_RESOURCE_USE_DEFAULT = true
- **의존**: 없음

### 226. UtilitySurvivalIntegratorTick 생존 시스템 틱 통합
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalIntegratorTick.java
- **작업**: 모든 UtilitySurvival* 서브시스템의 틱 로직 통합. 위험 감지=매 5틱, 대응 실행=매 10틱, 보고=매 100틱
- **상수**: DETECT_INTERVAL = 5, RESPONSE_INTERVAL = 10, REPORT_INTERVAL = 100, ERROR_ISOLATE = true
- **의존**: 모든 UtilitySurvival* 클래스

### 227. UtilitySurvivalEventBus 생존 이벤트 버스
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalEventBus.java
- **작업**: 생존 이벤트(위험감지/피해/회복/대응완료) 전달. 서브시스템 간 느슨한 결합. 이벤트 우선순위
- **상수**: MAX_EVENT_QUEUE = 30, EVENT_TTL_TICKS = 50, CRITICAL_EVENT_IMMEDIATE = true
- **의존**: 없음

### 228. UtilitySurvivalSkillTracker 생존 스킬 추적
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalSkillTracker.java
- **작업**: 생존 스킬(회피/전투/응급처치/탐험/건축방어) 레벨 추적. 경험치 기반 레벨업. 스킬에 따른 대응 효율 향상
- **상수**: DODGE_SKILL_XP_PER_DODGE = 5.0, COMBAT_XP_PER_KILL = 10.0, MAX_SKILL_LEVEL = 50
- **의존**: 없음

### 229. UtilitySurvivalStatusSurface 생존 상태 표면
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalStatusSurface.java
- **작업**: 생존 상태(체력/식량/방어/위험도)를 요약하여 다른 시스템에 제공. 상태 코드 기반 간결한 표현
- **상수**: STATUS_UPDATE_INTERVAL = 20, STATUS_CATEGORIES = 5, STATUS_CACHE_TTL = 20
- **의존**: UtilitySurvivalScorer

### 230. UtilitySurvivalPlanningSurface 생존 계획 표면
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalPlanningSurface.java
- **작업**: 생존 계획(다음 행동, 자원 수집 계획, 대피 계획)을 다른 시스템에 제공. 태스크 시스템과 연동
- **상수**: PLAN_UPDATE_INTERVAL = 100, MAX_PLANNED_ACTIONS = 5, PLAN_PRIORITY = 0.7
- **의존**: UtilitySurvivalManager

### 231. UtilitySurvivalPreparationSelector 생존 준비 선택
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalPreparationSelector.java
- **작업**: 다음 활동(탐험/전투/네더/엔드)에 맞는 생존 준비 세트 선택. 체크리스트 자동 생성
- **상수**: PREPARATION_SETS = 5, CHECKLIST_MAX_ITEMS = 10, PREPARATION_TIME_ESTIMATE = 2400
- **의존**: 없음

### 232. UtilitySurvivalThreatSelector 위협 우선순위 선택
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalThreatSelector.java
- **작업**: 다수 위협 동시 존재 시 우선 대응 대상 선택. 거리+데미지+특수효과 가중 점수 기반
- **상수**: DISTANCE_WEIGHT = 0.3, DAMAGE_WEIGHT = 0.4, EFFECT_WEIGHT = 0.3, MAX_TRACKED_THREATS = 10
- **의존**: 없음

### 233. UtilitySurvivalSwarmResponse 군집 몹 대응
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalSwarmResponse.java
- **작업**: 5마리 이상 적대 몹 동시 접근 시 군집 대응. 좁은 통로 유인, 높은 지형 활용, 폭발물 사용
- **상수**: SWARM_THRESHOLD = 5, FUNNEL_SEEK_RANGE = 16.0, HIGH_GROUND_SEEK_RANGE = 12.0
- **의존**: 없음

### 234. UtilitySurvivalDrownedTrident 드라운드 삼지창 회피
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalDrownedTrident.java
- **작업**: 드라운드의 삼지창 투척 회피. 수중/해안가에서 드라운드 우선 감지. 방패 사용 또는 측면 이동
- **상수**: DROWNED_DETECT_RANGE = 24.0, TRIDENT_DODGE_RANGE = 4.0, WATER_COMBAT_PENALTY = 0.3
- **의존**: 없음

### 235. UtilitySurvivalGuardianDodge 가디언 레이저 회피
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalGuardianDodge.java
- **작업**: 가디언/엘더 가디언 레이저 빔 회피. 시선 차단(블록 뒤로), 채광 피로 효과 대비 우유
- **상수**: GUARDIAN_DETECT_RANGE = 16.0, LASER_CHARGE_TICKS = 60, COVER_BLOCK_BREAK_RANGE = 3.0
- **의존**: 없음

### 236. UtilitySurvivalMagmaCubeResponse 마그마 큐브 대응
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalMagmaCubeResponse.java
- **작업**: 마그마 큐브 분열 대비. 큰→중→소 순서 처리. 용암 지대에서의 전투 위치 선정(고체 블록 위)
- **상수**: LARGE_CUBE_PRIORITY = 0.6, SOLID_GROUND_SEEK = true, FIRE_RESIST_RECOMMENDED = true
- **의존**: 없음

### 237. UtilitySurvivalHuskHunger 허스크 배고픔 대응
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalHuskHunger.java
- **작업**: 허스크 공격 시 배고픔 효과 대비. 우유로 해제. 사막 바이옴에서 허스크 특별 주의
- **상수**: HUSK_HUNGER_DURATION_TICKS = 140, MILK_CURE_PRIORITY = 0.7, DESERT_BIOME_ALERT = true
- **의존**: 없음

### 238. UtilitySurvivalStraySlowness 스트레이 느림 대응
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalStraySlowness.java
- **작업**: 스트레이 화살(느림 효과) 대비. 우유로 해제. 설원/빙하 바이옴에서 스트레이 주의
- **상수**: STRAY_SLOWNESS_DURATION_TICKS = 600, SHIELD_BLOCK_PRIORITY = 0.8, SNOW_BIOME_ALERT = true
- **의존**: 없음

### 239. UtilitySurvivalSilverfishSwarm 좀벌레 군집 대응
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalSilverfishSwarm.java
- **작업**: 좀벌레 감염 블록(요새/산악) 인식. 감염 블록 채굴 금지 경고. 군집 활성화 시 화염 또는 후퇴
- **상수**: INFESTED_BLOCK_WARNING = true, SWARM_FLEE_THRESHOLD = 5, FIRE_RESPONSE_ENABLED = true
- **의존**: 없음

### 240. UtilitySurvivalSlimeResponse 슬라임 대응
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalSlimeResponse.java
- **작업**: 슬라임 청크/늪지에서 대량 스폰 대비. 분열 시 소형 슬라임 우선 처리. 슬라임볼 수집
- **상수**: SLIME_CHUNK_DETECT = true, SMALL_SLIME_PRIORITY = 0.3, SLIMEBALL_COLLECT = true
- **의존**: 없음

---

## F. 시스템 통합 & 배선 (241-280)

### 241. FarmingTaskController → FarmingBoneMealController 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: "뼛가루 사용" 명령/자동 모드에서 FarmingBoneMealController.applyBoneMeal() 호출 연결
- **상수**: BONE_MEAL_COMMAND_ID = 1
- **의존**: FarmingBoneMealController

### 242. FarmingTaskController → FarmingSecuritySystem 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: 밭 보안 점검 명령/자동 순찰에서 FarmingSecuritySystem.checkSecurity() 호출 연결
- **상수**: SECURITY_CHECK_COMMAND_ID = 2
- **의존**: FarmingSecuritySystem

### 243. FarmingTaskController → FarmingFieldCreator 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: "밭 만들어" 명령에서 FarmingFieldCreator.createField() 호출 연결. 위치/크기 파라미터 전달
- **상수**: FIELD_CREATE_COMMAND_ID = 3
- **의존**: FarmingFieldCreator

### 244. FarmingTaskController → FarmingGrowthMonitor 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: "작물 상태" 명령에서 FarmingGrowthMonitor.getGrowthStatus() 호출. 틱에서 주기적 모니터링 연결
- **상수**: GROWTH_CHECK_COMMAND_ID = 4
- **의존**: FarmingGrowthMonitor

### 245. FarmingTaskController → FarmingHarvestTimingOptimizer 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: "수확해" 명령에서 FarmingHarvestTimingOptimizer.shouldHarvest() 확인 후 수확 실행 연결
- **상수**: HARVEST_COMMAND_ID = 5
- **의존**: FarmingHarvestTimingOptimizer

### 246. FarmingTaskController 전체 헬퍼 호출 맵 완성
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: 모든 Farming* 헬퍼(30개)를 명령/자동 동작에 매핑하는 라우팅 맵 완성. tick()에서 FarmingIntegratorTick 호출
- **상수**: HELPER_COUNT = 30, ROUTING_MAP_VERSION = 3
- **의존**: FarmingIntegratorTick, 모든 Farming* 클래스

### 247. AnimalTaskController → AnimalAutoFeeder 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: "먹이 줘" 명령에서 AnimalAutoFeeder.feed() 호출 연결
- **상수**: FEED_COMMAND_ID = 1
- **의존**: AnimalAutoFeeder

### 248. AnimalTaskController → AnimalBreedingScheduler 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: "번식시켜" 명령에서 AnimalBreedingScheduler.scheduleBreeding() 호출 연결
- **상수**: BREED_COMMAND_ID = 2
- **의존**: AnimalBreedingScheduler

### 249. AnimalTaskController → AnimalPenDetector 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: "우리 확인" 명령에서 AnimalPenDetector.detectPens() 호출 연결
- **상수**: PEN_CHECK_COMMAND_ID = 3
- **의존**: AnimalPenDetector

### 250. AnimalTaskController → AnimalProductHarvester 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: "우유 짜줘"/"양털 깎아" 명령에서 AnimalProductHarvester.harvest() 호출 연결
- **상수**: PRODUCT_HARVEST_COMMAND_ID = 4
- **의존**: AnimalProductHarvester

### 251. AnimalTaskController 전체 헬퍼 호출 맵 완성
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: 모든 Animal* 헬퍼(30개)를 명령/자동 동작에 매핑하는 라우팅 맵 완성. tick()에서 AnimalIntegratorTick 호출
- **상수**: HELPER_COUNT = 30, ROUTING_MAP_VERSION = 3
- **의존**: AnimalIntegratorTick, 모든 Animal* 클래스

### 252. TradeTaskController → TradeDecisionEngine 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: "거래해" 명령에서 TradeDecisionEngine.decideTrade() 호출 연결
- **상수**: TRADE_COMMAND_ID = 1
- **의존**: TradeDecisionEngine

### 253. TradeTaskController → TradeOfferScanner 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: "거래 확인" 명령에서 TradeOfferScanner.scanOffers() 호출 연결
- **상수**: SCAN_COMMAND_ID = 2
- **의존**: TradeOfferScanner

### 254. TradeTaskController → TradeRoutePlanner 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: "거래 경로" 명령에서 TradeRoutePlanner.planRoute() 호출 연결
- **상수**: ROUTE_COMMAND_ID = 3
- **의존**: TradeRoutePlanner

### 255. TradeTaskController → TradeStrategySelector 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: 주민 접근 시 TradeStrategySelector.selectStrategy() 호출하여 직업별 전략 자동 선택
- **상수**: STRATEGY_SELECT_COMMAND_ID = 4
- **의존**: TradeStrategySelector

### 256. TradeTaskController 전체 헬퍼 호출 맵 완성
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: 모든 Trade* 헬퍼(60개)를 명령/자동 동작에 매핑하는 라우팅 맵 완성. tick()에서 TradeIntegratorTick 호출
- **상수**: HELPER_COUNT = 60, ROUTING_MAP_VERSION = 3
- **의존**: TradeIntegratorTick, 모든 Trade* 클래스

### 257. UtilityTaskController → UtilityChestOrganizer 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: "상자 정리" 명령에서 UtilityChestOrganizer.organize() 호출 연결
- **상수**: ORGANIZE_COMMAND_ID = 1
- **의존**: UtilityChestOrganizer

### 258. UtilityTaskController → UtilityEnchantController 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: "인챈트" 명령에서 UtilityEnchantController.enchant() 호출 연결
- **상수**: ENCHANT_COMMAND_ID = 2
- **의존**: UtilityEnchantController

### 259. UtilityTaskController → UtilityBrewingController 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: "포션 만들어" 명령에서 UtilityBrewingController.brew() 호출 연결
- **상수**: BREW_COMMAND_ID = 3
- **의존**: UtilityBrewingController

### 260. UtilityTaskController → UtilityFurnaceManager 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: "제련해" 명령에서 UtilityFurnaceManager.smelt() 호출 연결
- **상수**: SMELT_COMMAND_ID = 4
- **의존**: UtilityFurnaceManager

### 261. UtilityTaskController → UtilityRepairAdvisor 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: "수리해" 명령에서 UtilityRepairAdvisor.repair() 호출 연결
- **상수**: REPAIR_COMMAND_ID = 5
- **의존**: UtilityRepairAdvisor

### 262. UtilityTaskController → UtilitySurvivalManager 배선
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: 생존 관련 명령("대피", "치료", "장비 확인")에서 UtilitySurvivalManager 호출 연결
- **상수**: SURVIVAL_COMMAND_ID = 6
- **의존**: UtilitySurvivalManager

### 263. UtilityTaskController 전체 헬퍼 호출 맵 완성
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: 모든 Utility* 헬퍼(50+개)를 명령/자동 동작에 매핑하는 라우팅 맵 완성. tick()에서 UtilityIntegratorTick 호출
- **상수**: HELPER_COUNT = 50, ROUTING_MAP_VERSION = 3
- **의존**: UtilityIntegratorTick, 모든 Utility* 클래스

### 264. FarmingTaskController ↔ AnimalTaskController 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: 동물 사료(밀, 당근) 수확 시 AnimalTaskController에 사료 가용 알림. 동물 분뇨→퇴비 연동
- **상수**: FEED_CROP_NOTIFY_THRESHOLD = 32, COMPOST_INTEGRATION_ENABLED = true
- **의존**: AnimalTaskController

### 265. FarmingTaskController ↔ TradeTaskController 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: 잉여 작물을 TradeTaskController에 거래 후보로 전달. 거래 요청에 따른 작물 대량 재배 모드
- **상수**: SURPLUS_TRADE_NOTIFY = true, BULK_FARM_MODE_TRIGGER = 128
- **의존**: TradeTaskController

### 266. AnimalTaskController ↔ TradeTaskController 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: 잉여 동물 생산물(양털, 가죽)을 TradeTaskController에 거래 후보로 전달
- **상수**: ANIMAL_PRODUCT_TRADE_NOTIFY = true, SURPLUS_ANIMAL_PRODUCT_THRESHOLD = 32
- **의존**: TradeTaskController

### 267. UtilityTaskController ↔ FarmingTaskController 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: 식량 부족 경보 시 FarmingTaskController에 수확 요청. 상자 정리 시 농산물 분류
- **상수**: FOOD_SHORTAGE_FARM_REQUEST = true, CROP_CATEGORY_SORT = true
- **의존**: FarmingTaskController

### 268. UtilityTaskController ↔ AnimalTaskController 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: 식량 비축 시 동물 도축 요청 연동. 가죽 수요 시 AnimalTaskController에 알림
- **상수**: FOOD_EMERGENCY_SLAUGHTER = true, LEATHER_REQUEST_NOTIFY = true
- **의존**: AnimalTaskController

### 269. UtilityTaskController ↔ TradeTaskController 연동
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: 인챈트 책 필요 시 TradeTaskController에 구매 요청. 잉여 자원 거래 추천 연동
- **상수**: ENCHANT_BOOK_TRADE_REQUEST = true, SURPLUS_TRADE_RECOMMEND = true
- **의존**: TradeTaskController

### 270. 4개 컨트롤러 통합 틱 관리
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: 4개 TaskController(Farming/Animal/Trade/Utility)의 tick()을 스태거링으로 분산 실행. 틱 예산 관리
- **상수**: CONTROLLER_TICK_BUDGET_MS = 5.0, STAGGER_CONTROLLERS = true, CONTROLLER_COUNT = 4
- **의존**: 없음

### 271. 4개 컨트롤러 에러 격리
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: 각 컨트롤러의 tick()을 개별 try-catch로 보호. 하나 실패해도 나머지 정상 동작
- **상수**: ERROR_ISOLATE_CONTROLLERS = true, MAX_CONTROLLER_ERRORS = 5, RECOVERY_INTERVAL = 600
- **의존**: 없음

### 272. 자원 공유 테이블
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: 4개 시스템 간 공유 자원(인벤토리, 에메랄드, 식량, 도구) 사용 현황 테이블 유지. 자원 충돌 방지
- **상수**: SHARED_RESOURCE_TYPES = 10, RESOURCE_TABLE_UPDATE_INTERVAL = 100
- **의존**: 없음

### 273. 상태 보고서 통합
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityReportGenerator.java
- **작업**: 4개 시스템(Farming/Animal/Trade/Utility)의 개별 보고서를 통합 요약 보고서로 병합
- **상수**: UNIFIED_REPORT_INTERVAL = 12000, SYSTEM_REPORTS_COUNT = 4, SUMMARY_MAX_ITEMS = 20
- **의존**: FarmingReportGenerator, AnimalReportGenerator, TradeEconomicReport

### 274. 이벤트 버스 통합
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityEventBus.java
- **작업**: Farming/Animal/Trade/Utility 이벤트를 통합 이벤트 버스에서 관리. 크로스 시스템 이벤트 전달
- **상수**: UNIFIED_EVENT_QUEUE_SIZE = 100, CROSS_SYSTEM_EVENTS = true, EVENT_ROUTING_MAP_SIZE = 20
- **의존**: AnimalEventBus, UtilitySurvivalEventBus

### 275. 학습 데이터 통합
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityLearningTracker.java
- **작업**: 4개 시스템의 학습 데이터(효율성, 최적 경로, 시간대 패턴)를 통합 학습 데이터베이스에 저장
- **상수**: UNIFIED_LEARNING_DB_SIZE = 500, CROSS_SYSTEM_TRANSFER = true, LEARNING_SYNC_INTERVAL = 6000
- **의존**: AnimalLearningTracker, TradeSkillTracker, FarmingCompanionSkill

### 276. 성능 프로파일링 통합
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySystemHealthCheck.java
- **작업**: 4개 시스템의 틱당 실행 시간 측정. 느린 서브시스템 식별. 자동 스로틀링 트리거
- **상수**: PROFILE_INTERVAL = 100, SLOW_THRESHOLD_MS = 2.0, AUTO_THROTTLE_ENABLED = true
- **의존**: FarmingSystemHealthCheck, AnimalSystemHealthCheck, TradeSystemHealthCheck

### 277. NBT 직렬화 통합
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySystemCodec.java
- **작업**: 4개 시스템의 상태를 단일 NBT 태그에 저장/로드. 버전 관리, 호환성 체크, 손상 복구
- **상수**: UNIFIED_NBT_KEY = "gather_systems", NBT_VERSION = 3, CORRUPTION_RECOVERY = true
- **의존**: AnimalSystemCodec, TradePriceSnapshotCodec, FarmingJournal

### 278. 설정 통합
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySettings.java
- **작업**: 4개 시스템의 설정을 통합 설정 인터페이스로 제공. 전역 자동화 on/off, 시스템별 개별 설정
- **상수**: GLOBAL_AUTO_ENABLED = true, SYSTEM_SETTINGS_COUNT = 4, SETTINGS_SAVE_INTERVAL = 6000
- **의존**: FarmingModeSelector, AnimalSettings, TradeSettings

### 279. 업적 통합
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityAchievements.java
- **작업**: 4개 시스템의 업적을 통합 관리. 크로스 시스템 업적(농사+거래 콤보, 동물+유틸리티 콤보) 추가
- **상수**: CROSS_SYSTEM_ACHIEVEMENTS = 5, TOTAL_ACHIEVEMENTS = 50, NOTIFY_ON_ACHIEVE = true
- **의존**: FarmingAchievements, AnimalBreedingAchievements, TradeAchievements

### 280. 시스템 건강 체크 통합
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySystemHealthCheck.java
- **작업**: 4개 시스템 + 생존 시스템의 건강 상태를 종합 건강 대시보드로 제공. 이상 시 자가 복구 시도
- **상수**: HEALTH_CHECK_UNIFIED_INTERVAL = 6000, SYSTEM_COUNT = 5, SELF_HEAL_ENABLED = true
- **의존**: 모든 *SystemHealthCheck 클래스

---

## G. 데이터 검증 & 안전성 (281-300)

### 281. 거래 입력 검증 — 수량 범위
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: 거래 수량 파라미터가 1~6400 범위 내인지 검증. 범위 외 값 자동 클램핑. 음수 거부
- **상수**: MIN_TRADE_QUANTITY = 1, MAX_TRADE_QUANTITY = 6400, NEGATIVE_REJECT = true
- **의존**: 없음

### 282. 거래 입력 검증 — 주민 UUID 유효성
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: 거래 대상 주민의 UUID가 유효하고 해당 엔티티가 존재하는지 확인. 사망/언로드된 주민 거래 시도 방지
- **상수**: UUID_VALIDATION_ENABLED = true, ENTITY_EXISTENCE_CHECK = true, DEAD_VILLAGER_CACHE_TTL = 6000
- **의존**: 없음

### 283. 농업 데이터 무결성 — 밭 좌표 검증
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: 밭 좌표가 세계 범위 내이고, 실제 경작 블록이 존재하는지 검증. 유령 밭(파괴된 밭) 자동 제거
- **상수**: WORLD_MIN_Y = -64, WORLD_MAX_Y = 320, GHOST_FIELD_CHECK_INTERVAL = 6000
- **의존**: 없음

### 284. 농업 데이터 무결성 — 작물 상태 동기화
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingGrowthMonitor.java
- **작업**: 캐시된 작물 상태와 실제 월드 상태 주기적 동기화. 불일치(다른 플레이어/몹에 의한 변경) 감지 및 갱신
- **상수**: SYNC_INTERVAL_TICKS = 200, MISMATCH_LOG_ENABLED = true, FULL_RESCAN_INTERVAL = 6000
- **의존**: 없음

### 285. NBT 직렬화 안전성 — 농업 데이터
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingIntegratorTick.java
- **작업**: 농업 데이터 NBT 저장 시 contains() 확인, 타입 검사, 기본값 적용. 손상된 NBT 감지 시 기본 상태 복원
- **상수**: NBT_KEY_FIELDS = "farming_fields", NBT_KEY_STATS = "farming_stats", DEFAULT_ON_CORRUPTION = true
- **의존**: 없음

### 286. NBT 직렬화 안전성 — 동물 데이터
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalIntegratorTick.java
- **작업**: 동물 관리 데이터 NBT 저장 시 안전성 강화. enum 파싱 try-catch, UUID 유효성 검사, 누락 키 기본값
- **상수**: NBT_KEY_CENSUS = "animal_census", NBT_KEY_PENS = "animal_pens", ENUM_PARSE_SAFE = true
- **의존**: 없음

### 287. NBT 직렬화 안전성 — 거래 데이터
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeIntegratorTick.java
- **작업**: 거래 데이터(가격 이력, 주민 정보, 통계) NBT 저장 시 안전성 강화. 배열 범위 검사, null 문자열 대체
- **상수**: NBT_KEY_PRICES = "trade_prices", NBT_KEY_HISTORY = "trade_history", MAX_SERIALIZED_ENTRIES = 200
- **의존**: 없음

### 288. NBT 직렬화 안전성 — 유틸리티 데이터
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityIntegratorTick.java
- **작업**: 유틸리티 데이터(설정, 위치 캐시, 학습) NBT 저장 시 안전성 강화. 크기 제한, 버전 호환성 체크
- **상수**: NBT_KEY_SETTINGS = "utility_settings", NBT_KEY_CACHE = "utility_cache", MAX_NBT_SIZE = 65536
- **의존**: 없음

### 289. null 가드 — 농업 시스템
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: 모든 공개 메서드 진입점에 null 파라미터 체크 추가. null 월드/플레이어/위치 시 안전 반환
- **상수**: NULL_GUARD_ENABLED = true, NULL_LOG_ENABLED = true, SAFE_RETURN_ON_NULL = true
- **의존**: 없음

### 290. null 가드 — 동물 시스템
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: 모든 공개 메서드 진입점에 null 파라미터 체크 추가. null 엔티티/UUID 시 안전 반환
- **상수**: NULL_GUARD_ENABLED = true, NULL_LOG_ENABLED = true, SAFE_RETURN_ON_NULL = true
- **의존**: 없음

### 291. null 가드 — 거래 시스템
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: 모든 공개 메서드 진입점에 null 파라미터 체크 추가. null 주민/거래제안 시 안전 반환
- **상수**: NULL_GUARD_ENABLED = true, NULL_LOG_ENABLED = true, SAFE_RETURN_ON_NULL = true
- **의존**: 없음

### 292. null 가드 — 유틸리티 시스템
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: 모든 공개 메서드 진입점에 null 파라미터 체크 추가. null 블록/아이템 시 안전 반환
- **상수**: NULL_GUARD_ENABLED = true, NULL_LOG_ENABLED = true, SAFE_RETURN_ON_NULL = true
- **의존**: 없음

### 293. 범위 검증 — 좌표 값
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingFieldCreator.java
- **작업**: 밭 생성 좌표가 세계 범위(-30M~30M, -64~320) 내인지 검증. 범위 외 좌표 자동 클램핑
- **상수**: MAX_COORDINATE = 30000000.0, MIN_Y = -64.0, MAX_Y = 320.0
- **의존**: 없음

### 294. 범위 검증 — 스캔 반경
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalPenDetector.java
- **작업**: 스캔 반경이 0~256 범위 내인지 검증. 과도한 반경(성능 영향) 자동 제한
- **상수**: MIN_SCAN_RADIUS = 1.0, MAX_SCAN_RADIUS = 256.0, DEFAULT_SCAN_RADIUS = 48.0
- **의존**: 없음

### 295. 범위 검증 — 인벤토리 인덱스
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityChestOrganizer.java
- **작업**: 인벤토리 슬롯 인덱스가 0~35(플레이어) 또는 0~26(상자) 범위 내인지 검증. ArrayIndexOutOfBoundsException 방지
- **상수**: PLAYER_INVENTORY_SIZE = 36, CHEST_SIZE = 27, DOUBLE_CHEST_SIZE = 54
- **의존**: 없음

### 296. try-catch — 4개 컨트롤러 tick()
- **파일**: src/main/java/dev/aicompanion/mod/gather/FarmingTaskController.java
- **작업**: FarmingTaskController.tick()의 최외곽에 try-catch(Exception) 배치. 에러 로깅 후 다음 틱 계속
- **상수**: TICK_CATCH_ENABLED = true, ERROR_LOG_PREFIX = "[FARMING]", MAX_ERRORS_BEFORE_DISABLE = 10
- **의존**: 없음

### 297. try-catch — 동물 컨트롤러
- **파일**: src/main/java/dev/aicompanion/mod/gather/AnimalTaskController.java
- **작업**: AnimalTaskController.tick()의 최외곽에 try-catch(Exception) 배치
- **상수**: TICK_CATCH_ENABLED = true, ERROR_LOG_PREFIX = "[ANIMAL]", MAX_ERRORS_BEFORE_DISABLE = 10
- **의존**: 없음

### 298. try-catch — 거래 컨트롤러
- **파일**: src/main/java/dev/aicompanion/mod/gather/TradeTaskController.java
- **작업**: TradeTaskController.tick()의 최외곽에 try-catch(Exception) 배치
- **상수**: TICK_CATCH_ENABLED = true, ERROR_LOG_PREFIX = "[TRADE]", MAX_ERRORS_BEFORE_DISABLE = 10
- **의존**: 없음

### 299. try-catch — 유틸리티 컨트롤러
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
- **작업**: UtilityTaskController.tick()의 최외곽에 try-catch(Exception) 배치
- **상수**: TICK_CATCH_ENABLED = true, ERROR_LOG_PREFIX = "[UTILITY]", MAX_ERRORS_BEFORE_DISABLE = 10
- **의존**: 없음

### 300. 통합 에러 카운터 & 자가 복구
- **파일**: src/main/java/dev/aicompanion/mod/gather/UtilitySystemHealthCheck.java
- **작업**: 4개 시스템 + 생존 시스템의 에러 카운터 통합 관리. 에러 급증 시 해당 시스템 일시 비활성화 후 자동 복구 시도
- **상수**: ERROR_SPIKE_THRESHOLD = 10, DISABLE_DURATION_TICKS = 1200, AUTO_RECOVERY_ENABLED = true, RECOVERY_CHECK_INTERVAL = 600
- **의존**: 모든 컨트롤러

## 추가 48
- **파일**:
  - src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
  - src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalSwarmResponse.java
  - src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalWardenStealth.java
  - src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalElderGuardianResponse.java
- **작업**: survival 특수 위협 중 `swarm`, `warden`, `elder_guardian` helper를 context-aware surface로 올리고 메인 컨트롤러의 specialized/preparedness 경로에 동일한 `survivalBaseContext`, `utilityFailureCount`를 전달하도록 배선
- **효과**: `적이 너무 많아`, `워든 피해야 해`, `채굴 피로 풀어`가 더 이상 helper 내부의 고정 요약으로 끝나지 않고 같은 survival report/failure pressure를 공유

## 추가 49
- **파일**:
  - src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
  - src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalRaidDefense.java
  - src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalNetherKit.java
  - src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalEndPrep.java
- **작업**: 컨트롤러에 아직 직접 연결되지 않던 `raid`, `nether`, `end` 준비 helper를 context-aware surface로 확장하고 preparedness summary에 실제로 배선
- **효과**: `레이드 대비해`, `네더 준비해`, `엔드 준비해`가 static selector 바깥의 실제 helper 상태를 공유하면서 같은 survival report/failure pressure를 읽게 됨

## 추가 50
- **파일**:
  - src/main/java/dev/aicompanion/mod/gather/UtilityTaskController.java
  - src/main/java/dev/aicompanion/mod/gather/UtilitySurvivalPreparationSelector.java
- **작업**: `UtilitySurvivalPreparationSelector` 에 `context`, `failureCount` 오버로드를 추가하고 네더/엔드/오버월드 준비 helper 호출이 모두 같은 survival runtime surface를 읽도록 메인 컨트롤러에서 직접 전달
- **효과**: `네더 준비`, `엔드 준비`, `토템 챙겨`, `황금사과 비축 봐`, `마을 방어 준비해`가 selector 단계에서도 같은 `survivalBaseContext` 와 failure pressure를 공유
