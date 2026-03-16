## 2026-03-16 Desktop Plan Update 102

- Desktop stayed on the mining lane and used the same-stage correction pass on the cluster-bounds pending-drop recovery selection subtopic.
- `DigController` now keeps pending-drop recovery selection attached to the stronger nearby merged cluster when several pending clusters are visible or resumable at the same time, instead of letting a slightly closer weak singleton steal selection.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `mine coal ore near player`, `mine iron ore near player`, and `dig glowstone near player` where stronger nearby merged drop clusters should beat slightly closer singleton recovery
  2. at most one final confirmation pass only if one more concrete cluster-strength recovery-selection leak appears inside this subtopic
  3. otherwise continue broader mining review instead of reopening this subtopic again without new runtime evidence

## 2026-03-16 Desktop Plan Update 101

- Desktop stayed on the mining lane and started a new broader mining subtopic after value-aware pending-drop queue trimming reached its three-pass limit.
- `DigController` now searches, prioritizes, and resumes pending-drop recovery from full merged-cluster bounds instead of queue-head representative-origin order.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `mine coal ore near player`, `mine iron ore near player`, and `dig glowstone near player` where nearby merged drop clusters should beat stale head-of-queue recovery and representative-origin drift
  2. at most one same-stage correction pass only if another concrete cluster-bounds recovery-selection leak appears inside this subtopic
  3. otherwise use one final confirmation pass and then continue broader mining review instead of reopening this subtopic again without new runtime evidence

## 2026-03-16 Desktop Plan Update 93

- Desktop stayed on the mining lane and started a new broader mining subtopic after the multi-drop pending-recovery topic reached its three-pass limit.
- `DigController` now routes mining progress/truthful-stop inventory counting through exact mined-drop ids, so ore/dust requests no longer inherit the broad substring matching used by generic gather inventory queries.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `mine redstone ore near player`, `mine lapis ore near player`, and `mine coal ore near player` where compressed block inventory should not satisfy ore/dust mining progress
  2. at most one same-stage correction pass only if another exact mined-drop counting leak appears inside this subtopic
  3. otherwise use one final confirmation pass and then continue broader mining review instead of reopening this subtopic again without new runtime evidence

## 2026-03-16 Desktop Plan Update 92

- Desktop stayed on the mining lane and used the third/final confirmation pass on the multi-drop requested-count inventory normalization subtopic.
- `DigController` now uses multi-drop remaining-unit weight as well as queue presence when deciding whether to resume pending pickup recovery, so one glowstone/sea-lantern recovery no longer inherits the same short resume window as a single-unit drop.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `dig glowstone near player`, `dig sea lantern near player`, and `break that glowing block` where one four-unit pending recovery should keep resume-pickup alive longer than a one-item drop
  2. treat this multi-drop pending-recovery subtopic as complete for automatic passes and move it to deferred review
  3. continue broader mining review on another subtopic next time instead of reopening this one without new runtime evidence

## 2026-03-16 Desktop Plan Update 91

- Desktop stayed on the mining lane and used the same-stage correction pass on the multi-drop requested-count inventory normalization subtopic.
- `DigController` now separates two different multi-drop models cleanly: redstone/lapis requested-count mining still normalizes by ore-equivalent requested progress, while glowstone/sea lantern keep raw requested inventory count but now use four-unit pending-drop recovery accounting.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `dig glowstone near player`, `dig sea lantern near player`, and `break that glowing block` where one broken multi-drop block should enqueue and retry a full four-unit pickup recovery instead of acting like only one unit was dropped
  2. at most one final confirmation pass only if one more concrete pending-recovery accounting leak appears inside this multi-drop subtopic
  3. otherwise continue broader mining review instead of reopening this subtopic again without new runtime evidence

## 2026-03-16 Desktop Plan Update 90

- Desktop stayed on the mining lane and started a new broader mining subtopic after the bounded-inventory-outstanding-retry topic reached its three-pass limit.
- `DigController` now keeps requested-inventory progress for multi-drop ores on ore-equivalent block count instead of raw item count, so pending recovery and inventory-satisfied checks no longer get ahead of requested block-count truthfulness.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `??ㅻ뱶?ㅽ넠 2媛?罹?, `泥?툑?깆꽍 2媛?罹?, and `? 鍮④컮 寃?2媛?罹? where a single multi-drop ore break should not satisfy a two-block request just because raw dust/item count overshoots the requested count
  2. at most one same-stage correction pass only if another concrete multi-drop requested-count leak appears inside this normalization subtopic
  3. otherwise use one final confirmation pass and then continue broader mining review instead of reopening this subtopic again without new runtime evidence

## 2026-03-16 Desktop Plan Update 89

- Desktop stayed on the mining lane and used the third/final confirmation pass on the bounded-inventory-outstanding-retry-search subtopic.
- `DigController` now keeps stale pending-drop recovery retry on the same requested-inventory-amount criterion that bounded outstanding search, danger pause, and completion already use.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `??釉뚰돦 3??嶺?, `嶺뚳퐣伊???2??嶺?, and `?リ섣??β돦裕????덇퐨 2??嶺? where stale pickup recovery should reopen bounded replacement-target retry using the same requested inventory amount criterion as the rest of the request
  2. treat this bounded outstanding-retry subtopic as complete for automatic passes and move it to deferred review
  3. continue broader mining review on another subtopic next time instead of reopening this one without new runtime evidence

## 2026-03-16 Desktop Plan Update 88

- Desktop stayed on the mining lane and used the same-stage correction pass on the bounded-inventory-outstanding-retry-search subtopic.
- `DigController` now keeps bounded inventory-target mining on the longer danger-pause path as well as the longer replacement-search path after requested block-count progress is already satisfied but the requested inventory amount is still missing.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `??브퉪 3揶?筌?, `筌ｌ쥒???2揶?筌?, and `疫꼲嚥≪뮇???쎈꽑 2揶?筌? where the last counted block is already consumed, the final requested item is still missing, and both quiet search gaps and nearby-danger pauses should stay on the same longer bounded retry timing
  2. at most one final confirmation pass only if one more concrete timing leak appears inside this bounded outstanding-retry subtopic
  3. otherwise continue broader mining review instead of reopening this subtopic again without new runtime evidence

# PLANS.md

## 2026-03-16 Desktop Plan Update 87

- Desktop stayed on the mining lane and started a new broader mining subtopic after the bounded-inventory-count-search-patience topic reached its three-pass limit.
- `DigController` now keeps bounded inventory-target mining on the longer replacement-search path even after requested block-count progress is already satisfied, as long as the requested inventory amount is still missing.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `?앺깂 3媛?罹?, `泥좉킅??2媛?罹?, and `湲濡쒖슦?ㅽ넠 2媛?罹? where the last counted block is already consumed but the final requested item is still missing, so replacement-target retry should stay alive longer than the old single-target outstanding timeout
  2. at most one same-stage correction pass only if another concrete timing leak appears inside this bounded outstanding-retry subtopic
  3. otherwise use one final confirmation pass and then continue broader mining review instead of reopening this subtopic again without new runtime evidence

## 2026-03-16 Desktop Plan Update 86

- Desktop stayed on the mining lane and used the third/final confirmation pass on the bounded-inventory-count-search-patience subtopic.
- `DigController` now keeps partial bounded inventory-count mining on the same longer patience path in both quiet no-target gaps and nearby-danger pauses, so next-target acquisition no longer times out earlier in the calm path than in the danger path.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `석탄 3개 캐`, `철광석 2개 캐`, and `글로우스톤 2개 캐` where partial progress should keep next-target acquisition alive equally through quiet gaps and danger pauses
  2. treat this bounded-count search-patience subtopic as complete for automatic passes and move it to deferred review
  3. continue broader mining review on another subtopic next time instead of reopening this one without new runtime evidence

## 2026-03-16 Desktop Plan Update 85

- Desktop stayed on the mining lane and used the same-stage correction pass on the bounded-inventory-count-search-patience subtopic.
- `DigController` now keeps partial bounded inventory-count mining on the longer danger-pause path as well as the longer no-target search path, so multi-count item mining does not drop back to the old shorter abort timing while danger still blocks the next valid target.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `석탄 3개 캐`, `철광석 2개 캐`, and `글로우스톤 2개 캐` where partial progress should keep next-target search alive longer under nearby danger as well as quiet no-target gaps
  2. at most one final confirmation pass on this bounded-count search-patience subtopic only if another concrete timing leak appears
  3. after that, continue broader mining review instead of reopening this subtopic again without new runtime evidence

## 2026-03-16 Desktop Plan Update 84

- Desktop stayed on the mining lane and started a new broader mining subtopic after the initial-danger-safe-inventory-acquisition topic reached its three-pass limit.
- `DigController` now keeps bounded inventory-target mining on a longer no-target search path after partial verified progress, so multi-count item mining does not collapse back to the normal single-target timeout while it is still trying to find the next valid block.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `석탄 3개 캐`, `철광석 2개 캐`, and `글로우스톤 2개 캐` where partial progress should keep next-target search alive longer than the old normal timeout
  2. at most one same-stage correction pass only if another concrete timing leak appears inside this bounded-count search-patience subtopic
  3. otherwise use one final confirmation pass and then continue broader mining review instead of reopening this subtopic again without new runtime evidence

## 2026-03-16 Desktop Plan Update 83

- Desktop stayed on the mining lane and used the third/final confirmation pass on the initial-danger-safe-inventory-acquisition subtopic.
- `DigController` now keeps initial inventory-target acquisition on the longer search-exhaustion path as well as the longer danger-pause path, so first-target item mining does not collapse back to the normal 30-tick no-target abort before the first block is locked.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `석탄 하나 캐`, `철광석 하나 캐`, and `글로우스톤 하나 캐` where nearby danger or unsafe first-target search should stay alive longer than the old normal single-target search timeout
  2. treat this initial-acquisition danger subtopic as complete for automatic passes and move it to deferred review
  3. continue broader mining review on another subtopic next time instead of reopening this one without new runtime evidence

## 2026-03-16 Desktop Plan Update 82

- Desktop stayed on the mining lane and used the same-stage correction pass on the initial-danger-safe-inventory-acquisition subtopic.
- `DigController` now keeps initial inventory-target search on the longer danger-pause patience path, so first-target acquisition does not immediately collapse onto the old 40-tick single-target danger abort just because no block was locked yet.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `석탄 하나 캐`, `철광석 하나 캐`, and `글로우스톤 하나 캐` where nearby danger should keep first-target search paused longer instead of aborting on the old short timer
  2. at most one final confirmation pass on this initial-acquisition danger subtopic only if another concrete timing leak appears
  3. after that, continue broader mining review instead of reopening this subtopic again without new runtime evidence

## 2026-03-16 Desktop Plan Update 81

- Desktop stayed on the mining lane and started a new broader mining subtopic after the outstanding-inventory-retry-patience topic reached its three-pass limit.
- `DigController` now routes initial inventory-target search through active danger handling before the first target lock, so item-target mining does not act idle during the initial acquisition phase while the requested item is still missing.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `석탄 하나 캐`, `철광석 하나 캐`, and `글로우스톤 하나 캐` where nearby danger should pause the task even before the first source block is locked
  2. at most one same-stage correction pass only if another concrete leak appears inside this new initial-acquisition danger subtopic
  3. otherwise use one final confirmation pass and then continue broader mining review instead of reopening this subtopic again without new runtime evidence

## 2026-03-16 Desktop Plan Update 80

- Desktop stayed on the mining lane and used the third/final confirmation pass on the outstanding-inventory-retry-patience subtopic.
- `DigController` now routes outstanding inventory retry through danger pause as active work, so retry search is protected by the longer retry timing instead of slipping through the `currentTarget == null` gap.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `석탄 하나 캐`, `철광석 하나 캐`, and `글로우스톤 하나 캐` where replacement-target retry should stay alive through both search gaps and danger pauses after the first source block was already consumed
  2. treat this outstanding-inventory retry-patience subtopic as complete for automatic passes and move it to deferred review
  3. continue broader mining review on another subtopic next time instead of reopening this one without new runtime evidence

## 2026-03-16 Desktop Plan Update 80

- Desktop stayed on the mining lane and used the same-stage correction pass on the origin-anchored pending-drop sensing subtopic.
- `DigController` now keeps origin-based pending-drop sensing while only allowing remote origin drop chase inside the same bounded resume window that already governed return-to-origin behavior.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `mine coal ore near player`, `mine iron ore near player`, and `dig glowstone near player` where drops near the original break point should still be reacquired after short drift but should not trigger an unlimited long-distance chase
  2. at most one final confirmation pass only if one more concrete origin-drop chase leak appears inside this subtopic
  3. otherwise continue broader mining review instead of reopening this subtopic again without new runtime evidence

## 2026-03-16 Desktop Plan Update 79

- Desktop stayed on the mining lane and used the same-stage correction pass on the outstanding-inventory-retry-patience subtopic.
- `DigController` now extends danger-pause abort patience as well as no-target search patience while an inventory-target retry is still trying to recover the requested item after verified removal already happened.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `석탄 하나 캐`, `철광석 하나 캐`, and `글로우스톤 하나 캐` where outstanding-item retry should survive both no-target delay and short danger pauses longer than the old single-target timeout
  2. at most one final confirmation pass on this outstanding-inventory retry-patience subtopic only if another concrete retry-timing leak appears
  3. after that, continue broader mining review instead of reopening this subtopic again without new runtime evidence

## 2026-03-16 Desktop Plan Update 79

- Desktop stayed on the mining lane and started a new broader mining subtopic after exact mined-drop inventory counting reached its three-pass limit.
- `DigController` now expands pending-drop entity search around the recovery origin as well as the companion, so mining can keep sensing dropped items after short drifts away from the break point.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `mine coal ore near player`, `mine iron ore near player`, and `dig glowstone near player` where dropped items near the original break point should still be reacquired even if the companion is not already standing within the old local scan bubble
  2. at most one same-stage correction pass only if another concrete origin-vs-companion pending-drop sensing leak appears inside this subtopic
  3. otherwise use one final confirmation pass and then continue broader mining review instead of reopening this subtopic again without new runtime evidence

## 2026-03-16 Desktop Plan Update 78

- Desktop stayed on the mining lane and started a new broader mining subtopic after the lost-drop-retry-reacquisition topic reached its three-pass limit.
- `DigController` now extends search exhaustion patience for inventory-target mining when a source block was already verified removed but the requested item is still missing, so replacement-target retry stays alive longer.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `석탄 하나 캐`, `철광석 하나 캐`, and `글로우스톤 하나 캐` where lost first drops should keep replacement-target search alive past the normal single-target search timeout
  2. one same-stage correction pass only if runtime evidence shows another retry-patience leak inside this new subtopic
  3. after that, continue broader mining review instead of reopening the completed lost-drop retry topic

## 2026-03-16 Desktop Plan Update 77

- Desktop stayed on the mining lane and used the third/final confirmation pass on the lost-drop-retry-reacquisition subtopic.
- `DigController` now keeps inventory-target completion gated on actual recovered item progress even after stale pending recovery is cleared, so retry search can continue across ticks instead of being terminated by an empty recovery queue.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `석탄 하나 캐`, `철광석 하나 캐`, and `글로우스톤 하나 캐` where lost-drop retry should stay open across ticks until the requested item is actually recovered or truthfully fail
  2. treat this lost-drop retry subtopic as complete for automatic passes and move it to deferred review
  3. continue broader mining review on another subtopic next time instead of reopening this one without new runtime evidence

## 2026-03-16 Desktop Plan Update 76

- Desktop stayed on the mining lane and used the same-stage correction pass on the lost-drop-retry-reacquisition subtopic.
- `DigController` now keeps single-target inventory mining on the truthful failure path if stale drop recovery and replacement-target search both fail, instead of auto-completing from verified removal alone.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `석탄 하나 캐`, `철광석 하나 캐`, and `글로우스톤 하나 캐` where a lost first drop plus no replacement target should end truthfully, not as a fake success
  2. at most one final confirmation pass on this lost-drop retry subtopic only if another concrete truthfulness leak appears
  3. after that, continue broader mining review instead of reopening this subtopic again without new runtime evidence

## 2026-03-16 Desktop Plan Update 75

- Desktop stayed on the mining lane and started a new broader mining subtopic after the non-danger-deictic-continuity topic reached its three-pass limit.
- `DigController` now converts stale pending drop recovery into renewed target search for inventory-target mining, so the companion can reacquire another equivalent block instead of treating one lost drop as a terminal failure.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `석탄 하나 캐`, `철광석 하나 캐`, and `글로우스톤 하나 캐` where lost first drops should trigger reacquisition of another valid target instead of indefinite pickup waiting or immediate failure
  2. one same-stage correction pass only if runtime evidence shows another stale-pending-recovery leak inside this new subtopic
  3. after that, continue broader mining review instead of reopening the completed non-danger deictic continuity topic

## 2026-03-16 Desktop Plan Update 74

- Desktop stayed on the mining lane and used the third/final confirmation pass on the non-danger-deictic-continuity subtopic.
- `DigController` now extends exact pointed-anchor preference into preferred resume, retained frontier, and local continuation scoring, so deictic mining can reacquire the original exact block when it becomes valid again during interrupted retarget.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `거기 블록 하나 캐`, `앞에 있는 블록 하나 깨`, and `break that block` where interrupted deictic retarget should recover the original exact pointed block, not just a nearby same-material fallback
  2. treat this non-danger deictic continuity subtopic as complete for automatic passes and move it to deferred review
  3. continue broader mining review on another subtopic next time instead of reopening this one without new runtime evidence

## 2026-03-16 Desktop Plan Update 73

- Desktop stayed on the mining lane and used the same-stage correction pass on the non-danger-deictic-continuity subtopic.
- `DigController` now extends pointed-location and pointed-material scoring into adjacent-vein and nearby-cluster continuation, so local post-interruption continuation stays aligned with the original deictic target instead of only the broader fallback stages.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `거기 블록 하나 캐`, `앞에 있는 블록 하나 깨`, and `break that block` where interrupted deictic continuation should stay near the pointed spot and pointed block type through local vein/cluster continuation as well as broader retarget
  2. at most one final confirmation pass on this non-danger deictic continuity subtopic only if another concrete local-continuation leak appears
  3. after that, continue broader mining review instead of reopening this subtopic again without new runtime evidence

## 2026-03-16 Desktop Plan Update 72

- Desktop stayed on the mining lane and started a new broader deictic-mining subtopic after the deictic-anchor-material-memory topic reached its three-pass limit.
- `DigController` now carries deictic anchor identity through generic retarget once remembered anchor material or other resume context exists, even if the interruption was not specifically danger-flagged.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `거기 블록 하나 캐`, `앞에 있는 블록 하나 깨`, and `break that block` where interrupted retarget should stay near the pointed location and pointed block type even without a danger-resume flag
  2. one same-stage correction pass only if runtime evidence shows another non-danger deictic continuity leak inside this new subtopic
  3. after that, continue broader mining review instead of reopening the completed remembered-anchor-memory topic

## 2026-03-16 Desktop Plan Update 71

- Desktop stayed on the mining lane and used the third/final confirmation pass on the deictic-anchor-material-memory subtopic.
- `DigController` now gives remembered pointed material priority over later live anchor changes once that material has been captured, so late snapshot fill and later retarget scoring use one stable material identity.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `癲꾧퀗???㏓뎨???怨?繞???嚥▲굥猷?癲?`, `??嚥▲꺆諭?????덉툗 ??怨?繞???嚥▲굥猷?嚥?`, and `break that block` where danger-safe retarget should keep the first remembered pointed material even if the live anchor later changes
  2. treat this remembered-anchor-memory subtopic as complete for automatic passes and move it to deferred review
  3. continue broader mining review on another subtopic next time instead of reopening this one without new runtime evidence

## 2026-03-16 Desktop Plan Update 70

- Desktop stayed on the mining lane and used the same-stage correction pass on the deictic-anchor-material-memory subtopic.
- `DigController` now refreshes remembered anchor material while the task is alive if the first task-start snapshot was blank, but it keeps the first real pointed material once it has been captured.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `濾곌쑨?쀧뵳???곕?餓???濡る룎 嶺?`, `??濡ロ뱺 ???덈츎 ??곕?餓???濡る룎 濚?`, and `break that block` where danger-safe retarget should preserve pointed material even when the anchor block was unreadable on the first tick and only becomes readable later
  2. at most one final confirmation pass on this remembered-anchor-memory subtopic if another concrete late-snapshot leak appears
  3. after that, continue broader mining review instead of reopening this subtopic again without new runtime evidence

## 2026-03-16 Desktop Plan Update 69

- Desktop stayed on the mining lane and started a new deictic-mining subtopic after the previous deictic-material-retention topic reached its three-pass limit.
- `DigController` now remembers the pointed anchor block key across the task and uses it when danger-interrupted retargeting can no longer read the live anchor block state.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `椰꾧퀗由??됰뗀以???롪돌 筌?`, `??롫퓠 ??덈뮉 ?됰뗀以???롪돌 繹?`, and `break that block` where danger-safe retarget should preserve pointed material even after the exact pointed block is gone
  2. one same-stage correction pass only if runtime evidence later shows another remembered-anchor-material leak inside this new subtopic
  3. after that, continue broader mining review instead of reopening the completed deictic-material-retention topic

## 2026-03-16 Desktop Plan Update 68

- Desktop stayed on the mining lane and used the third/final confirmation pass on the deictic-material-retention subtopic.
- `DigController` now applies pointed-material bias to danger-interrupted anchored retarget selection, so pointed material survives anchored retarget, saved resume/frontier, and generic fallback instead of only the later fallback stages.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `嫄곌린 釉붾줉 ?섎굹 罹?`, `?욎뿉 ?덈뒗 釉붾줉 ?섎굹 源?`, and `break that block` where danger-safe retarget should preserve both pointed location and pointed material through anchored retarget, resume/frontier, and generic fallback
  2. treat this deictic-material-retention topic as complete for automatic passes and move it to deferred review
  3. continue broader mining review on another subtopic next time instead of reopening this one without new runtime evidence

## 2026-03-16 Desktop Plan Update 67

- Desktop stayed on the mining lane and started a new generic-deictic mining subtopic after the previous danger-safe deictic-locality topic reached its three-pass limit.
- `DigController` now carries the pointed block's material into danger-interrupted generic deictic fallback scoring, so safer same-material alternatives beat arbitrary nearby diggable blocks.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `거기 블록 하나 캐`, `앞에 있는 블록 하나 깨`, and `break that block` where danger-safe fallback should preserve both pointed location and pointed material
  2. one same-stage correction pass only if runtime evidence later shows another generic-deictic material-retention leak inside this new subtopic
  3. after that, continue broader mining review instead of reopening the completed deictic-locality topic

## 2026-03-16 Desktop Plan Update 66

- Desktop stayed on the mining lane and used the third/final confirmation pass on the danger-safe deictic-locality subtopic.
- `DigController` now uses the terrain anchor as the scoring reference for danger-interrupted deictic resume/frontier selection, so the whole fallback chain preserves locality instead of only the last generic search stage.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `거기 블록 하나 캐`, `앞에 있는 철광석 하나 캐`, and `저 레드스톤 두 개 캐` where saved resume/frontier plus generic fallback should all stay centered on the pointed spot after danger interruption
  2. treat this danger-safe deictic-locality topic as complete for automatic passes and move it to deferred review
  3. continue broader mining review on another subtopic next time instead of reopening this one without new runtime evidence

## 2026-03-16 Desktop Plan Update 65

- Desktop stayed on the mining lane and used the same-stage correction pass on the danger-safe deictic-locality subtopic.
- `DigController` now strengthens locality scoring around the terrain anchor during danger-interrupted deictic fallback, so anchor-centered alternatives outrank arbitrary companion-local generic targets.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `거기 블록 하나 캐`, `앞에 있는 철광석 하나 캐`, and `저 레드스톤 두 개 캐` where safer alternatives near the pointed spot should beat unrelated nearby terrain after danger interruption
  2. at most one final confirmation pass on this deictic-locality subtopic if another concrete locality leak is found
  3. after that, move on inside broader mining review instead of reopening this subtopic again

## 2026-03-16 Desktop Plan Update 64

- Desktop stayed on the mining lane and started a new deictic-mining subtopic after the previous danger-safe deictic-anchor topic reached its three-pass limit.
- `DigController` now keeps the original terrain anchor as a generic search origin when danger-interrupted deictic mining must abandon the unsafe exact anchored target.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `거기 블록 하나 캐`, `앞에 있는 철광석 하나 캐`, and `저 레드스톤 두 개 캐` where danger-safe fallback should stay near the pointed location instead of drifting to arbitrary nearby terrain
  2. one same-stage correction pass only if runtime evidence later shows another deictic-locality leak inside this new subtopic
  3. after that, continue broader mining review instead of reopening the completed deictic-anchor safety topic

## 2026-03-16 Desktop Plan Update 63

- Desktop stayed on the mining lane and used the third/final confirmation pass on the danger-safe deictic-anchor subtopic.
- `DigController` now carries a short-lived danger-interrupted anchor resume context so deictic anchor safety survives the gap where latched target/evidence may already be gone.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `거기 블록 하나 캐`, `앞에 있는 철광석 하나 캐`, and `저 레드스톤 두 개 캐` where interruption should avoid danger-facing anchor reacquisition even after target/evidence are briefly cleared
  2. treat this danger-safe deictic-anchor topic as complete for automatic passes and move it to deferred review
  3. continue broader mining review on another subtopic next time instead of reopening this one without new runtime evidence

## 2026-03-16 Desktop Plan Update 62

- Desktop stayed on the mining lane and used the same-stage correction pass on the danger-safe deictic-anchor subtopic.
- `DigController` now widens danger-safe deictic resume context beyond `lastVerifiedDigPos`, so an interrupted anchor task still gets guarded when it only has a latched current target or blocked-target evidence.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `거기 블록 하나 캐`, `앞에 있는 철광석 하나 캐`, and `저 레드스톤 두 개 캐` where interruption before the first verified break should still avoid danger-facing anchor reacquisition
  2. at most one final confirmation pass on this deictic-anchor safety subtopic if another concrete leak is found
  3. after that, move on inside broader mining review instead of reopening this subtopic again

## 2026-03-16 Desktop Plan Update 61

- Desktop stayed on the mining lane and started a new deictic-mining subtopic after the previous danger-safe bounded-resume topic reached its three-pass limit.
- `DigController` now applies the same danger-facing hard guard to anchored target reuse, so danger-interrupted deictic mining cannot bypass the new safety rule through the anchor path.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `거기 블록 하나 캐`, `앞에 있는 철광석 하나 캐`, and `저 레드스톤 두 개 캐` where danger interruption should not snap back to a danger-facing anchored target
  2. one same-stage correction pass only if runtime evidence later shows another anchored danger-resume leak inside this new subtopic
  3. after that, continue broader mining review instead of reopening the completed bounded-resume topic

## 2026-03-16 Desktop Plan Update 60

- Desktop stayed on the mining lane and used the third/final confirmation pass on the danger-safe bounded-resume subtopic.
- `DigController` now carries the same danger-facing hard guard through the generic exposed-target fallback search, so the full immediate post-danger resume chain stays aligned on one rule.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `돌 3개 캐`, `철광석 2개 캐`, and `레드스톤 2개 캐` where danger interruption should avoid saved, local, and generic fallback re-entry toward the same threat
  2. treat this danger-safe resume topic as complete for automatic passes and move it to deferred review
  3. continue broader mining review on another subtopic next time instead of reopening this one without new runtime evidence

## 2026-03-16 Desktop Plan Update 59

- Desktop stayed on the mining lane and used the same-stage correction pass on the danger-safe bounded-resume subtopic.
- `DigController` now applies the same danger-facing hard guard to adjacent-vein and nearby-cluster continuation fallback after saved resume/frontier reuse is skipped.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `돌 3개 캐`, `철광석 2개 캐`, and `레드스톤 2개 캐` where danger interruption should avoid both saved and immediate local continuation back toward the same threat
  2. at most one final confirmation pass on this danger-safe resume subtopic if another concrete continuation leak is found
  3. after that, move on inside broader mining review instead of reopening this subtopic again

## 2026-03-16 Desktop Plan Update 58

- Desktop stayed on the mining lane and started a new bounded-mining subtopic after the previous completion topic reached its three-pass limit.
- `DigController` now hard-rejects saved resume/frontier candidates that would send danger-interrupted single-target mining back toward a nearby danger source while also moving closer to it.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `돌 3개 캐`, `철광석 2개 캐`, and `레드스톤 2개 캐` where danger interruption should not immediately resume into the same danger-facing vein branch
  2. one same-stage correction pass only if runtime evidence later shows another safe-resume edge inside this new subtopic
  3. after that, keep the broader mining review moving instead of reopening three-pass-complete completion subtopics

## 2026-03-16 Desktop Plan Update 57

- Desktop stayed on the mining lane for another cycle and used the third/final confirmation pass on bounded explicit mining completion: once requested carried count is already satisfied, stale pending recovery queue state is cleared outright instead of merely being ignored by completion and danger logic.
- Highest-value desktop follow-up remains inside mining while deferred client verification is still pending:
  1. later manual visible verification for `돌 3개 캐`, `철광석 2개 캐`, and `레드스톤 2개 캐` where requested carried count should finish with no leftover pending recovery queue state
  2. move this completed bounded-mining completion subtopic to deferred review and pick the next broader mining bottleneck instead of going deeper into the same loop
  3. only after mining-wide priorities are revisited, rotate to combat / survival / combat-aware movement
- Rotation still should not happen yet because mining keeps accumulating automatic validation, while deferred client-visible verification remains pending.

## 2026-03-16 Desktop Plan Update 56

- Desktop stayed on the mining lane for another cycle and used the same-stage correction pass on bounded explicit mining completion: stale pending recovery no longer feeds danger pause/abort once requested carried count is already satisfied.
- Highest-value desktop follow-up remains inside mining while deferred client verification is still pending:
  1. later manual visible verification for `돌 3개 캐`, `철광석 2개 캐`, and `레드스톤 2개 캐` where requested carried count should finish cleanly without extra danger pause from leftover pending recovery
  2. use the next cycle either for final confirmation on this bounded-mining completion topic or move to another broader mining bottleneck if this lane looks stable
  3. only after mining-wide priorities are revisited, rotate to combat / survival / combat-aware movement
- Rotation still should not happen yet because mining keeps accumulating automatic validation, while deferred client-visible verification remains pending.

## 2026-03-16 Desktop Plan Update 55

- Desktop stayed on the mining lane for another cycle and moved to the next broader subtopic after closing the three-pass area-dig completion loop: bounded explicit mining now bypasses pending recovery once the requested carried count is already satisfied.
- Highest-value desktop follow-up remains inside mining while deferred client verification is still pending:
  1. later manual visible verification for `돌 3개 캐`, `철광석 2개 캐`, and `레드스톤 2개 캐` where requested carried amount should finish cleanly without extra recovery once the count is already met
  2. use the next cycle either for same-stage correction on this new bounded-mining completion topic or move to another broader mining bottleneck if this lane looks stable
  3. only after mining-wide priorities are revisited, rotate to combat / survival / combat-aware movement
- Rotation still should not happen yet because mining keeps accumulating automatic validation, while deferred client-visible verification remains pending.

## 2026-03-16 Desktop Plan Update 54

- Desktop stayed on the mining lane for another cycle and used the third/final confirmation pass on area-dig completion: optional pending drop recovery is no longer queued at all for tasks that finish by verified footprint removal rather than carried-item recovery.
- Highest-value desktop follow-up remains inside mining while deferred client verification is still pending:
  1. later manual visible verification for `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where verified area completion should finish cleanly without any leftover optional drop-recovery queue state
  2. move this completed subtopic to deferred review and pick the next broader mining bottleneck instead of going deeper into the same completion loop
  3. only after mining-wide priorities are revisited, rotate to combat / survival / combat-aware movement
- Rotation still should not happen yet because mining keeps accumulating automatic validation, while deferred client-visible verification remains pending.

## 2026-03-16 Desktop Plan Update 53

- Desktop stayed on the mining lane for another cycle and used the same-stage correction pass on area-dig completion: once verified footprint completion is true, optional pending drop recovery no longer runs first on the next tick or right after the final block break.
- Highest-value desktop follow-up remains inside mining while deferred client verification is still pending:
  1. later manual visible verification for `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where verified area completion should end immediately without one extra optional pickup detour
  2. any runtime truthful-stop edge exposed later around area-dig completion timing, pending drop cleanup, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation still should not happen yet because mining keeps accumulating automatic validation, while deferred client-visible verification remains pending.

## 2026-03-16 Desktop Plan Update 52

- Desktop stayed on the mining lane for another cycle and fixed the next broader completion bottleneck inside the same family: area dig and flatten no longer wait on optional pending drop recovery after verified footprint completion.
- Highest-value desktop follow-up remains inside mining while deferred client verification is still pending:
  1. later manual visible verification for `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where verified area completion should finish even if optional nearby drops were not recovered
  2. any runtime truthful-stop edge exposed later around area-dig completion, pending drop cleanup, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation still should not happen yet because mining keeps accumulating automatic validation, while deferred client-visible verification remains pending.

## 2026-03-16 Desktop Plan Update 51

- Desktop stayed on the mining lane for another cycle and fixed the next continuity bottleneck inside the same slice: stale blocked-current retry cleanup no longer revives already completed columns when that retry state is demoted into ordinary queue handling.
- Highest-value desktop follow-up remains inside mining while deferred client verification is still pending:
  1. later manual visible verification for `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where a stale blocked current cut should be cleaned out if exhausted, but should remain queued only when later continuity is still real
  2. any runtime truthful-stop edge exposed later around completed blocked-retry cleanup, blocked-retry worklist demotion, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation still should not happen yet because mining keeps accumulating automatic validation, while deferred client-visible verification remains pending.

## 2026-03-16 Desktop Plan Update 50

- Desktop stayed on the mining lane for another cycle and fixed the next continuity bottleneck inside the same slice: stale blocked-current retry misses now demote out of worklist-head precedence as well as pending-frontier precedence, while still remaining queued for later continuity.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where a blocked current cut should lose exact retry priority, lose pending/worklist front precedence, and still remain queued as ordinary later continuity
  2. any runtime truthful-stop edge exposed by that manual pass around blocked-retry worklist demotion, blocked-retry pending demotion, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-16 Desktop Plan Update 77

- Desktop stayed on the mining lane and used the second pass on the exact mined-drop inventory counting subtopic.
- Highest-value desktop follow-up inside this subtopic is now:
  1. one final automatic confirmation that ore mining keeps exact mined-drop ids across progress, completion, and any retry handoff
  2. deferred manual client verification for `mine redstone ore near player`, `mine lapis ore near player`, and `mine iron ore near player`
  3. only after that, rotate to the next broader mining bottleneck
- Rotation should not reopen older three-pass mining subtopics without new runtime evidence.

## 2026-03-16 Desktop Plan Update 49

- Desktop stayed on the mining lane for another cycle and fixed the next continuity bottleneck inside the same slice: stale blocked-current retry misses now demote out of pending-frontier precedence instead of immediately reappearing on the generic pending-first path.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where a blocked current cut should lose exact retry priority and remain queued, but should not jump right back to pending-frontier precedence
  2. any runtime truthful-stop edge exposed by that manual pass around blocked-retry pending demotion, blocked-retry miss queue retention, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 48

- Desktop stayed on the mining lane for another cycle and fixed the next continuity bottleneck inside the same slice: blocked-current exact retry miss now degrades into ordinary queued continuity instead of dropping or completing that column out of pending/worklist state.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where a blocked current cut should lose stale exact priority without disappearing from later queued continuity
  2. any runtime truthful-stop edge exposed by that manual pass around blocked-retry miss queue retention, blocked-active stale-retry release, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 47

- Desktop stayed on the mining lane for another cycle and fixed the next continuity bottleneck inside the same slice: stale blocked-active exact retry state now clears into same-pass generic queue fallback instead of leaving pending/worklist selection trapped behind a dead prioritized key.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where a blocked current cut should win exact retry first, but stale blocked retry state should stop blocking generic progressed queue fallback once that cut is gone
  2. any runtime truthful-stop edge exposed by that manual pass around blocked-active stale-retry release, blocked-active exact retry priority, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 46

- Desktop stayed on the mining lane for another cycle and fixed the next continuity bottleneck inside the same slice: blocked active continuity now carries exact retry priority through pending/worklist selection instead of depending only on front-loaded queue order.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where a blocked current cut should beat stale progressed columns because its exact retry key survives selection, not only queue order
  2. any runtime truthful-stop edge exposed by that manual pass around blocked-active exact retry priority, blocked-active pending-frontier priority, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 45

- Desktop stayed on the mining lane for another cycle and fixed the next continuity bottleneck inside the same slice: blocked active continuity is now front-loaded on pending frontier as well as worklist.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where a blocked current cut should regain priority over both stale pending and stale worklist work
  2. any runtime truthful-stop edge exposed by that manual pass around blocked-active pending-frontier priority, blocked-active retry frontload, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 44

- Desktop stayed on the mining lane for another cycle and fixed the next continuity bottleneck inside the same slice: temporarily blocked active cuts now requeue to the front instead of the retry tail.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where a blocked current cut should regain priority as soon as it can retry
  2. any runtime truthful-stop edge exposed by that manual pass around blocked-active retry frontload, stale-worklist guard behavior, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 43

- Desktop stayed on the mining lane for another cycle and fixed the next continuity bottleneck inside the same slice: active-yield source scanning now ignores stale completed worklist columns that cannot actually take over.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where deeper queued progress should not preempt active work if that deeper worklist source is already stale/completed
  2. any runtime truthful-stop edge exposed by that manual pass around stale-worklist guard behavior, deferred exact-source retry, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 42

- Desktop stayed on the mining lane for another cycle and fixed the next continuity bottleneck inside the same slice: unresolved exact yielded sources now stay front-loaded for retry instead of being preserved only to sit behind stale queued work.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where a deferred exact yielded source should remain the next retry priority
  2. any runtime truthful-stop edge exposed by that manual pass around front-loaded exact-source retry, unresolved-source retention, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 41

- Desktop stayed on the mining lane for another cycle and fixed the next continuity bottleneck inside the same slice: unresolved exact yielded sources now stay queued instead of being dropped or marked completed on the same pass.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where an exact yielded source should remain queued for retry if it cannot be taken immediately
  2. any runtime truthful-stop edge exposed by that manual pass around exact-source retention, no-drift active yield, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 40

- Desktop stayed on the mining lane for another cycle and fixed the next continuity bottleneck inside the same slice: once active yield chooses an exact deeper queued source, the same selection pass can no longer drift to a different generic queued column if that exact source vanishes.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where active yield should either hand off to the exact deeper queued cut or restore active continuity, but not drift sideways to another queued column
  2. any runtime truthful-stop edge exposed by that manual pass around exact yielded-source no-drift behavior, active-yield fallback restore, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 39

- Desktop stayed on the mining lane for another cycle and fixed the next continuity bottleneck inside the same slice: active-column yield now routes to the exact deeper queued-progress source instead of degrading into generic pending/worklist selection.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where active yield should switch to the exact deeper queued cut that triggered it
  2. any runtime truthful-stop edge exposed by that manual pass around exact queued-progress routing, active-yield fallback restore, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 38

- Desktop stayed on the mining lane for another cycle and fixed the next reopen/continuity bottleneck inside the same slice: active-column yield now restores the original active cut if queued-progress replacement does not actually materialize.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where a yielded active cut should resume immediately if the deeper queued replacement vanishes
  2. any runtime truthful-stop edge exposed by that manual pass around active-yield fallback restore, reopened-worklist continuity, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 37

- Desktop stayed on the mining lane for another cycle and fixed the next reopen-path bottleneck inside the same slice: active-column release now preserves blocked/yielded retry state while still clearing truly exhausted cuts.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where blocked or preempted active cuts should stay queued but exhausted cuts should disappear cleanly
  2. any runtime truthful-stop edge exposed by that manual pass around active release semantics, reopened worklist continuity, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 36

- Desktop stayed on the mining lane for another cycle and fixed the next reopen-path bottleneck inside the same slice: interrupted active cuts still stay queued, but exhausted active columns now clear cleanly instead of being requeued like displaced work.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where reopened worklist interruption should preserve older active continuity without reviving already exhausted cuts
  2. any runtime truthful-stop edge exposed by that manual pass around exhausted-active clearing, reopened worklist continuity, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 35

- Desktop stayed on the mining lane for another cycle and fixed the next reopen-path bottleneck inside the same slice: reopened worklist preemption now preserves the displaced active column for later retry instead of dropping it out of continuity.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where a reopened blocked cut interrupts older active-column work but that older cut should still remain queued afterward
  2. any runtime truthful-stop edge exposed by that manual pass around reopened worklist interruption, displaced active-column retention, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 34

- Desktop stayed on the mining lane for another cycle and fixed the next reopen-path bottleneck inside the same slice: reopened area columns now preempt stale active-column commitment even when retry falls through the worklist path.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where a reopened blocked cut should interrupt unrelated active-column work
  2. any runtime truthful-stop edge exposed by that manual pass around reopened worklist preemption, active-column commitment, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 33

- Desktop stayed on the mining lane for another cycle and fixed the next reopen-path bottleneck inside the same slice: reopened area columns now keep exact-column priority even when retry falls through the worklist path.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where a reopened blocked cut is retried through the worklist path
  2. any runtime truthful-stop edge exposed by that manual pass around reopened worklist specificity, progressed-column competition, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 17

- Desktop stayed on the mining lane for another cycle and fixed the next reopen-path bottleneck inside the same slice: reopened area columns now re-enter the worklist instead of relying on bias alone.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for area-dig utterances such as `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here`
  2. any runtime truthful-stop edge exposed by that manual pass around reopened blocked cells that should actually be retried, not just scored higher
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.
## 2026-03-15 Desktop Plan Update 24

- Desktop stayed on the mining lane for another cycle and fixed the next runtime bottleneck inside the same slice: area-column retry now resumes below the deepest verified cut instead of restarting top-down inside the same column.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `?ш린 3x3 ??`, `?ш린 ?됲깂?뷀빐`, and `dig 7x7 area here` where an already-opened column is retried after partial progress
  2. any runtime truthful-stop edge exposed by that manual pass around resumed area-column depth continuity, reopened column retry, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 16

- Desktop stayed on the mining lane for another cycle and fixed the next blocked-cooldown bottleneck inside the same slice: area-dig reopen patience now scales with footprint size instead of using a fixed wait window.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for area-dig utterances such as `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here`
  2. any runtime truthful-stop edge exposed by that manual pass around larger footprints that should wait longer than small footprints before abandoning blocked cells
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 15

- Desktop stayed on the mining lane for another cycle and fixed the next search-exhaustion bottleneck inside the same slice: area dig now waits through blocked-target cooldowns instead of aborting on the old 30-tick search timeout.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for area-dig utterances such as `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here`
  2. any runtime truthful-stop edge exposed by that manual pass around temporarily blocked cells that should reopen before the area task gives up
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 14

- Desktop stayed on the mining lane for another cycle and fixed the next stop-condition bottleneck inside the same slice: area dig now stops on a truthful partial result once only tool-blocked remainder blocks are left.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for area-dig utterances such as `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here`
  2. any runtime truthful-stop edge exposed by that manual pass around mixed footprints where reachable blocks are cleared first and impossible remainders are reported as partial progress
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 13

- Desktop stayed on the mining lane for another cycle and fixed the next target-selection bottleneck inside the same slice: area dig and flatten now prefer tool-reachable blocks inside the requested footprint before falling back to impossible targets.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for area-dig utterances such as `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here`
  2. any runtime truthful-stop edge exposed by that manual pass around mixed terrain footprints where some blocks are clearable and some still need a stronger tool
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 7

- Desktop stayed on the mining lane for another cycle and fixed the next requested-count bottleneck inside the same slice: bounded dig progress now measures verified broken blocks instead of collected items.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for block-count utterances such as `돌 3개 캐`, `철광석 두 개 캐`, `레드스톤 두 개 캐`
  2. any runtime truthful-stop edge exposed by that manual pass around pending pickup, danger, or no-target exits after verified block-count completion
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 6

- Desktop stayed on the mining lane for another cycle and fixed the next requested-count bottleneck inside the same slice: multi-drop ore progress now measures requested block count instead of raw collected item count.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for ore-count utterances such as `레드스톤 두 개 캐`, `레드스톤 세 개 캐`, `청금석 두 개 캐`
  2. any runtime truthful-stop edge exposed by that manual pass around multi-drop ore pickup, pending recovery, or no-target exits
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 5

- Desktop stayed on the mining lane for another cycle and fixed the next stop-condition bottleneck inside the same slice: bounded mining now stops selecting new targets once verified progress has already satisfied the requested count.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for bounded mining utterances that should stop at the requested count without over-digging, such as `돌 3개 캐`, `철광석 두 개 캐`, `저 블록 세 개 깨`
  2. any runtime truthful-stop edge exposed by that manual pass around pending drop recovery, no-target exit, or danger after requested-count completion
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 4

- Desktop stayed on the mining lane for another cycle and fixed the next interruption-path bottleneck inside the same slice: verified dig progress now survives danger/pickup gaps instead of relying only on inventory delta.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for bounded mining utterances under interruption such as `돌 3개 캐`, `철광석 두 개 캐`, `저 블록 세 개 깨`
  2. any runtime truthful-stop edge exposed by that manual pass around no-target, danger, or pending-drop recovery after partial progress
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 3

- Desktop stayed on the mining lane for another cycle and fixed the next shared bottleneck inside the same slice: heuristic fallback now routes explicit mining utterances into `DIG_TERRAIN` instead of generic chat fallback.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for heuristic-fallback mining utterances such as `돌 3개 캐`, `철광석 두 개 캐`, `저 블록 세 개 깨`
  2. any runtime truthful-stop edge exposed by that manual pass when bounded count and deictic target combine
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update 2

- Desktop stayed on the mining lane for another cycle and fixed the next bounded-request bottleneck inside the same slice: recovering missing dig count from the original utterance when planner slots do not carry `item_count`.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for bounded mining utterances such as `돌 3개 캐`, `철광석 두 개 캐`, `저 블록 세 개 깨`
  2. any runtime truthful-stop edge exposed by that manual pass
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.

## 2026-03-15 Desktop Plan Update

- Desktop stayed on the mining lane and used this cycle to fix deictic terrain anchoring inside the current single-target mining slice.
- Highest-value desktop follow-up remains:
  1. `mining.requested_count.progress_truthful_stop.v1`
  2. combat single hostile / typed target / disengage truthfulness
  3. survival recovery / retreat / cover / regroup
- Rotation should not happen yet unless the mining gate is clearly closed by manual visible verification as well as test/build success.

## 목표
이 저장소를 **“대화하는 NPC”가 아니라 “마인크래프트 안에서 판단하고 움직이고 행동하는 AI 플레이어”** 에 가깝게 만들기 위해, 두 장비가 서로 다른 기능군을 병렬로 닫습니다.

## 성공 정의
한 cycle 의 success 는 아래를 모두 만족할 때만 인정합니다.
1. 같은 기능군 발화 3개 이상 개선
2. 공통 병목 1개 이상 실제 코드 수정
3. Java 수정 존재
4. 대상 테스트 실행
5. 전체 build 실행
6. 결과 문서 갱신

## 우선순위 로드맵
### 데스크탑 lane
1. mining single-target / count-progress / truthful stop
2. combat single hostile / typed target / disengage truthfulness
3. survival recovery / retreat / cover / regroup
4. combat-aware follow / return / pursuit boundaries

### 노트북 lane
1. build simple wall/line/place verify
2. gather wood/stone/basic resource count verify
3. inventory classify/store/keep-drop truthfulness
4. hunt + loot completion + return loop
5. crafting/farming/utility-block interaction

## merge cadence
- 각 장비는 자기 lane 에서 gate 통과 전까지 같은 domain 세션을 resume 합니다.
- gate 통과 후에만 다음 domain 으로 회전합니다.
- source merge 는 gate 통과 patch 를 커밋한 뒤 Git 으로만 수행합니다.
- shared folder 는 **coordination-only sync** 로 제한합니다.

## 현재 추천 즉시 실행 순서
### 데스크탑
- `coordination/CURRENT_SLICE.md`
- `coordination/ACCEPTANCE_CURRENT.md`
- `.codex/workareas/desktop/DOMAIN_QUEUE.json`

### 노트북
- `.codex/workareas/laptop/DOMAIN_QUEUE.json`
- `coordination/NEXT_SLICE_BUFFER.md`
- `coordination/ACCEPTANCE_NEXT.md`
- `coordination/UTTERANCE_PACK_NEXT_KR.md`

## stop 조건
아래에 걸리면 바로 blocker 로 기록하고 slice 범위를 줄입니다.
- wrapper/build 재현 실패
- GUI runClient 검증이 외부 환경 때문에 막힘
- domain 밖으로 drift 시작
- wording/test/doc only patch 로 흐름
## 2026-03-15 Desktop Plan Update 8

- Desktop stayed on the mining lane for another cycle and fixed the next runtime truthfulness bottleneck inside the same slice: high-tier mining now enforces required pickaxe tier instead of only checking the generic `pickaxe` class.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for tier-aware utterances such as `흑요석 하나 캐`, `울고 있는 흑요석 하나 캐`, and `다이아 블록 하나 캐`
  2. any runtime truthful-stop edge exposed by that manual pass around weak held pickaxes, stronger inventory pickaxes, or impossible obsidian-tier targets
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.
## 2026-03-15 Desktop Plan Update 9

- Desktop stayed on the mining lane for another cycle and fixed the next runtime truthfulness bottleneck inside the same slice: intermediate mineral targets now use stone-tier and iron-tier pickaxe requirements instead of the old tier-1 fallback.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for tier-aware utterances such as `철광석 하나 캐`, `금광석 하나 캐`, and `금 블록 하나 캐`
  2. any runtime truthful-stop edge exposed by that manual pass around weak held pickaxes, stronger inventory pickaxes, or mixed mineral-tier target families
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.
## 2026-03-15 Desktop Plan Update 10

- Desktop stayed on the mining lane for another cycle and fixed the next runtime truthfulness bottleneck inside the same slice: preferred tool hints no longer abort hand-breakable terrain tasks before a real target block is known.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `흙 하나 캐`, `모래 하나 캐`, and `여기 평탄화해`
  2. any runtime truthful-stop edge exposed by that manual pass around shovel-preferred terrain, hand-breakable target state, or mixed nearby target families
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.
## 2026-03-15 Desktop Plan Update 11

- Desktop stayed on the mining lane for another cycle and fixed the next runtime truthfulness bottleneck inside the same slice: tool auto-equip now waits for a selected target block instead of acting on shovel-preferred task text alone.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `흙 하나 캐`, `모래 하나 캐`, and `여기 평탄화해`
  2. any runtime truthful-stop edge exposed by that manual pass around target-state tool equip, hand-breakable terrain, or mixed nearby target families
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.
## 2026-03-15 Desktop Plan Update 12

- Desktop stayed on the mining lane for another cycle and fixed the next runtime truthfulness bottleneck inside the same slice: target selection now filters out blocks that the currently available tools cannot actually mine.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `철광석 하나 캐`, `금광석 하나 캐`, and `다이아 블록 하나 캐` in mixed nearby mineral areas
  2. any runtime truthful-stop edge exposed by that manual pass around tool-aware target filtering, inventory upgrades, or mixed-tier nearby blocks
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.
## 2026-03-15 Desktop Plan Update 19

- Desktop stayed on the mining lane for another cycle and fixed the next runtime bottleneck inside the same slice: blocked pending area-frontier columns now stay queued for retry instead of falling out of the high-priority pending path.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` with temporarily blocked frontier cells
  2. any runtime truthful-stop edge exposed by that manual pass around reopened frontier retries, pending queue retention, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.
## 2026-03-15 Desktop Plan Update 20

- Desktop stayed on the mining lane for another cycle and fixed the next runtime bottleneck inside the same slice: reopened area-frontier columns now jump to the front of the pending retry queue instead of merely surviving somewhere inside it.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` with reopened blocked frontier cells
  2. any runtime truthful-stop edge exposed by that manual pass around pending retry priority, reopened frontier immediacy, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.
## 2026-03-15 Desktop Plan Update 21

- Desktop stayed on the mining lane for another cycle and fixed the next runtime bottleneck inside the same slice: saturated pending area queues now keep new frontier columns instead of evicting the just-discovered work.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` when area-frontier discovery keeps pushing against the pending queue cap
  2. any runtime truthful-stop edge exposed by that manual pass around saturated frontier queues, stale pending work, or reopened area cells
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.
## 2026-03-15 Desktop Plan Update 22

- Desktop stayed on the mining lane for another cycle and fixed the next runtime bottleneck inside the same slice: reopened pending frontier cells can now preempt a different active area column instead of waiting behind stale column commitment.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` when reopened blocked frontier cells compete with older active columns
  2. any runtime truthful-stop edge exposed by that manual pass around active-column preemption, reopened retry immediacy, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.
## 2026-03-15 Desktop Plan Update 23

- Desktop stayed on the mining lane for another cycle and fixed the next runtime bottleneck inside the same slice: reopened area columns now move to the front of the worklist instead of waiting behind older queued work.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` when reopened retry falls through the area worklist path
  2. any runtime truthful-stop edge exposed by that manual pass around reopened worklist priority, queued stale work, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.
## 2026-03-15 Desktop Plan Update 25

- Desktop stayed on the mining lane for another cycle and fixed the next runtime bottleneck inside the same slice: area worklist selection now prefers columns with verified progress over fresh queued columns.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where selection falls through the area worklist after partial progress already exists
  2. any runtime truthful-stop edge exposed by that manual pass around worklist progress priority, resumed column continuity, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.
## 2026-03-15 Desktop Plan Update 26

- Desktop stayed on the mining lane for another cycle and fixed the next runtime bottleneck inside the same slice: pending frontier selection now prefers columns with verified progress over fresher pending columns.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where selection comes back through pending frontier after partial progress already exists
  2. any runtime truthful-stop edge exposed by that manual pass around pending progress priority, resumed column continuity, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.
## 2026-03-15 Desktop Plan Update 27

- Desktop stayed on the mining lane for another cycle and fixed the next runtime bottleneck inside the same slice: stale active-column commitment now yields to deeper queued progress.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where a fresher active column competes with a deeper queued cut
  2. any runtime truthful-stop edge exposed by that manual pass around active-column progress preemption, queued continuity, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.
## 2026-03-15 Desktop Plan Update 28

- Desktop stayed on the mining lane for another cycle and fixed the next runtime bottleneck inside the same slice: broad-scan fallback now prefers columns with deeper verified progress over fresher nearby columns.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where the runtime falls through to broad full-scan selection after queue-driven paths empty out
  2. any runtime truthful-stop edge exposed by that manual pass around broad-scan progress preemption, queued continuity, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.
## 2026-03-15 Desktop Plan Update 29

- Desktop stayed on the mining lane for another cycle and fixed the next runtime bottleneck inside the same slice: broad-scan progress preemption now respects candidate attemptability instead of overriding reachable columns.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where broad full-scan fallback must keep reachable clearing while still preserving deeper-cut continuity
  2. any runtime truthful-stop edge exposed by that manual pass around broad-scan reachability guards, mixed-footprint continuity, or queued progress
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.
## 2026-03-15 Desktop Plan Update 30

- Desktop stayed on the mining lane for another cycle and fixed the next runtime bottleneck inside the same slice: active-column progress preemption now requires the deeper queued column to still be attemptable.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where a reachable active column competes with a deeper but currently impossible queued cut
  2. any runtime truthful-stop edge exposed by that manual pass around active-column attemptability guards, mixed-footprint continuity, or queued progress
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.
## 2026-03-15 Desktop Plan Update 31

- Desktop stayed on the mining lane for another cycle and fixed the next runtime bottleneck inside the same slice: reopened pending detection now scans the full queue instead of only the head entry.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where a reopened pending column sits behind stale non-reopened queue entries
  2. any runtime truthful-stop edge exposed by that manual pass around reopened pending retry breadth, active preemption, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.
## 2026-03-15 Desktop Plan Update 32

- Desktop stayed on the mining lane for another cycle and fixed the next runtime bottleneck inside the same slice: reopened pending detection now carries its exact column into pending selection.
- Highest-value desktop follow-up remains inside mining until the gate actually closes:
  1. manual visible verification for utterances such as `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` where the reopened pending column must be the one that actually gets retried
  2. any runtime truthful-stop edge exposed by that manual pass around reopened pending selection priority, active preemption, or mixed blocked area footprints
  3. only after that, rotate to combat / survival / combat-aware movement
- Rotation should still not happen yet because mining has passed test/build cycles but not the manual visible gate.
## 2026-03-16 Desktop Plan Update 78

- Desktop stayed on the mining lane and used the third/final confirmation pass on the exact mined-drop inventory counting subtopic.
- Highest-value desktop follow-up after this cycle is now:
  1. treat exact mined-drop inventory counting as complete for automatic passes and keep only deferred manual verification for `mine redstone ore near player`, `mine lapis ore near player`, and `mine iron ore near player`
  2. do not reopen this subtopic without new runtime evidence because it has reached the three-pass limit
  3. continue broader mining review on the next desktop-owned bottleneck instead of digging deeper into the same exact-id path
## 2026-03-16 Desktop Plan Update 100

- Desktop stayed on the mining lane and used the third/final confirmation pass on the value-aware pending-drop queue trimming subtopic.
- `DigController` now prefers the strongest connected local pending-drop cohort as the trimming focus, so one isolated newest weak drop can no longer hijack overflow retention away from nearby burst recovery.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `mine coal ore near player`, `mine iron ore near player`, and `dig glowstone near player` where a new isolated weak drop should not steal queue-trim focus from local burst recovery
  2. treat this value-aware pending-drop queue trimming subtopic as complete for automatic passes and move it back to broader mining review
  3. continue broader desktop mining review on another bottleneck next cycle unless new runtime evidence reopens this one

## 2026-03-16 Desktop Plan Update 99

- Desktop stayed on the mining lane and used the same-stage correction pass on the value-aware pending-drop queue trimming subtopic.
- `DigController` now judges pending recovery locality from the full pending cluster bounds, so queue overflow no longer undervalues a local burst cluster just because its representative origin moved toward the center.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `mine coal ore near player`, `mine iron ore near player`, and `dig glowstone near player` where edge-adjacent local recovery should stay alive through queue overflow
  2. at most one final confirmation pass only if one more concrete retention leak appears inside this subtopic
  3. otherwise continue broader mining review instead of reopening this subtopic again without new runtime evidence

## 2026-03-16 Desktop Plan Update 98

- Desktop stayed on the mining lane and started a new broader mining subtopic after the burst pending-drop cluster retention topic reached its three-pass limit.
- `DigController` now trims pending-drop queue overflow by retention value, preferring to keep nearby recovery and higher-unit drop clusters instead of blindly evicting the oldest entry.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `mine coal ore near player`, `mine iron ore near player`, and `dig glowstone near player` where queue overflow should drop weak/distant pickup work before local burst recovery or higher-unit multi-drop recovery
  2. at most one same-stage correction pass only if another concrete queue-trimming leak appears inside this subtopic
  3. otherwise use one final confirmation pass and then continue broader mining review instead of reopening this subtopic again without new runtime evidence

## 2026-03-16 Desktop Plan Update 97

- Desktop stayed on the mining lane and used the third/final confirmation pass on the burst pending-drop cluster retention subtopic.
- `DigController` now gives each merged pending-drop cluster spatial bounds, so later same-drop breaks can keep extending the same local cluster from its edges instead of depending on one remembered representative origin.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `mine coal ore near player`, `mine iron ore near player`, and `dig glowstone near player` where short-vein edge extensions should keep one local pending pickup cluster alive
  2. treat this burst pending-drop cluster retention subtopic as complete for automatic passes and move it back to broader mining review
  3. continue broader desktop mining review on another bottleneck next cycle unless new runtime evidence reopens this one

## 2026-03-16 Desktop Plan Update 96

- Desktop stayed on the mining lane and used the same-stage correction pass on the burst pending-drop cluster retention subtopic.
- `DigController` now lets a new adjacent drop bridge and collapse multiple nearby same-drop pending recovery clusters into one local cluster, instead of only merging with the most recent matching entry.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `mine coal ore near player`, `mine iron ore near player`, and `dig glowstone near player` where a bridging drop should collapse two nearby pending pickup clusters into one local recovery cluster
  2. at most one final confirmation pass only if one more concrete local-cluster merge leak appears inside this subtopic
  3. otherwise continue broader mining review instead of reopening this subtopic again without new runtime evidence

## 2026-03-16 Desktop Plan Update 95

- Desktop stayed on the mining lane and started a new broader mining subtopic after the origin-anchored pending-drop sensing topic reached its three-pass limit.
- `DigController` now coalesces adjacent same-drop pending recovery entries into one local cluster, so burst mining does not spend its six-entry queue on one-drop-per-break bookkeeping.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `mine coal ore near player`, `mine iron ore near player`, and `dig glowstone near player` where nearby repeated drops should stay on one local recovery cluster instead of pushing older local pickup work out of the queue
  2. at most one same-stage correction pass only if another concrete cluster-retention leak appears inside this subtopic
  3. otherwise use one final confirmation pass and then continue broader mining review instead of reopening this subtopic again without new runtime evidence

## 2026-03-16 Desktop Plan Update 94

- Desktop stayed on the mining lane and used the third/final confirmation pass on the origin-anchored pending-drop sensing subtopic.
- `DigController` now ranks same-origin pending-drop candidates by break-origin proximity first and companion proximity second, so matching drop recovery no longer depends on arbitrary entity iteration order.
- Highest-value desktop follow-up remains inside mining:
  1. deferred manual visible verification for `mine coal ore near player`, `mine iron ore near player`, and `dig glowstone near player` where same-origin matching drops should prefer the candidate closest to the original break point
  2. treat this origin-anchored pending-drop sensing subtopic as complete for automatic passes and move it back to broader mining review
  3. continue broader desktop mining review on another bottleneck next cycle unless new runtime evidence reopens this one
