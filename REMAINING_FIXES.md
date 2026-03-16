# REMAINING_FIXES.md

## 100b. mining manual verify for cluster-strength pending-drop recovery selection
- why it is still important:
  - the desktop mining lane now scores pending-drop recovery by local cluster strength as well as cluster bounds, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `mine coal ore near player`, `mine iron ore near player`, and `dig glowstone near player` keep recovery attached to the stronger nearby merged drop cluster instead of a slightly closer weak singleton recovery.

## 100a. mining manual verify for cluster-bounds pending-drop recovery selection
- why it is still important:
  - the desktop mining lane now searches and resumes pending-drop recovery from full cluster bounds instead of blindly following the queue head's remembered origin, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `mine coal ore near player`, `mine iron ore near player`, and `dig glowstone near player` keep recovery attached to the strongest nearby merged drop cluster instead of drifting to an older head-of-queue entry or a stale representative origin.

## 0zz. mining manual verify for cohort-first pending-queue focus
- why it is still important:
  - the desktop mining lane now anchors pending queue trimming on the strongest connected local recovery cohort instead of the newest isolated weak drop, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `mine coal ore near player`, `mine iron ore near player`, and `dig glowstone near player` do not let one newly arrived isolated weak pending drop steal queue-trim focus away from stronger nearby burst recovery.

## 0zy. mining manual verify for cluster-bounds queue retention
- why it is still important:
  - the desktop mining lane now scores queue retention against the full bounds of a pending-drop cluster, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `mine coal ore near player`, `mine iron ore near player`, and `dig glowstone near player` keep edge-adjacent local recovery alive through queue overflow even after the cluster's representative origin has shifted inward.

## 0zx. mining manual verify for value-aware pending-drop queue trimming
- why it is still important:
  - the desktop mining lane now trims pending-drop queue overflow by retention value instead of blind FIFO, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `mine coal ore near player`, `mine iron ore near player`, and `dig glowstone near player` drop weak/distant pending recovery before they evict nearby burst recovery or higher-unit multi-drop pickup work.

## 0zw. mining manual verify for edge-extending pending-drop cluster bounds
- why it is still important:
  - the desktop mining lane now stores bounds for merged pending-drop clusters, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `mine coal ore near player`, `mine iron ore near player`, and `dig glowstone near player` keep extending one local pending pickup cluster through short-vein edge breaks instead of fragmenting once the next break is only adjacent to the cluster edge.

## 0zv. mining manual verify for bridged pending-drop cluster merge
- why it is still important:
  - the desktop mining lane now lets one new bridge drop collapse multiple nearby same-drop pending recovery clusters into one local cluster, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `mine coal ore near player`, `mine iron ore near player`, and `dig glowstone near player` collapse two nearby pending pickup clusters into one local recovery cluster when a connecting break appears between them.

## 0zu. mining manual verify for burst pending-drop cluster retention
- why it is still important:
  - the desktop mining lane now merges adjacent same-drop pending recoveries into one local cluster, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `mine coal ore near player`, `mine iron ore near player`, and `dig glowstone near player` keep nearby repeated drops on one local recovery cluster instead of losing earlier local pickup work when burst mining fills the queue.

## 0zt. mining manual verify for origin-anchored pending-drop candidate priority
- why it is still important:
  - the desktop mining lane now prefers the pending pickup candidate closest to the original break origin, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `mine coal ore near player`, `mine iron ore near player`, and `dig glowstone near player` prefer the matching drop closest to the original break point when several same-origin pickup candidates exist.

## 0zs. mining manual verify for exact mined-drop inventory counting
- why it is still important:
  - the desktop mining lane now counts mining progress against exact mined-drop ids, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `mine redstone ore near player`, `mine lapis ore near player`, and `mine coal ore near player` do not treat redstone blocks, lapis blocks, or coal blocks as already satisfying the ore/dust mining request.

## 0zr. mining manual verify for multi-drop pending-recovery resume weighting
- why it is still important:
  - the desktop mining lane now weights pending-drop resume by remaining multi-drop units, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `dig glowstone near player`, `dig sea lantern near player`, and `break that glowing block` keep resume-pickup alive longer for one four-unit pending recovery than they do for a one-item drop.

## 0zq. mining manual verify for multi-drop pending-recovery unit alignment
- why it is still important:
  - the desktop mining lane now aligns glowstone and sea-lantern pending recovery with four-unit multi-drop accounting, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `dig glowstone near player`, `dig sea lantern near player`, and `break that glowing block` enqueue and retry pickup recovery as one four-unit multi-drop event instead of a one-unit drop.

## 0zp. mining manual verify for multi-drop requested-count inventory normalization
- why it is still important:
  - the desktop mining lane now aligns requested-inventory progress with ore-equivalent block count for multi-drop ores, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `??ㅻ뱶?ㅽ넠 2媛?罹?, `泥?툑?깆꽍 2媛?罹?, and `? 鍮④컮 寃?2媛?罹? do not satisfy a two-block request after one multi-drop ore break just because raw item count overshoots the requested count.

## 0zo. mining manual verify for bounded inventory outstanding-retry stale-recovery alignment
- why it is still important:
  - the desktop mining lane now aligns stale pending-drop recovery retry with the requested inventory amount that bounded outstanding-retry already uses everywhere else, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `??釉뚰돦 3??嶺?, `嶺뚳퐣伊???2??嶺?, and `?リ섣??β돦裕????덇퐨 2??嶺? keep stale pickup recovery retry on the same bounded inventory criterion after the last counted block was already consumed but the final requested item is still missing.

## 0zn. mining manual verify for bounded inventory outstanding-retry danger patience
- why it is still important:
  - the desktop mining lane now aligns nearby-danger pause patience with the longer bounded outstanding-retry search timing after requested block-count progress is already satisfied but the requested inventory amount is still missing, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `??브퉪 3揶?筌?, `筌ｌ쥒???2揶?筌?, and `疫꼲嚥≪뮇???쎈꽑 2揶?筌? keep bounded replacement-target retry alive longer under nearby danger after the last counted block was already consumed but the final requested item is still missing.

## 0zm. mining manual verify for bounded inventory outstanding-retry search
- why it is still important:
  - the desktop mining lane now keeps bounded inventory-target mining on the longer replacement-search path even after requested block-count progress is already satisfied, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `?앺깂 3媛?罹?, `泥좉킅??2媛?罹?, and `湲濡쒖슦?ㅽ넠 2媛?罹? keep replacement-target search alive longer after the last counted block was already consumed but the requested final item is still missing.

## 0zl. mining manual verify for bounded inventory-count calm-vs-danger timing
- why it is still important:
  - the desktop mining lane now aligns quiet no-target search patience with nearby-danger pause patience after partial counted progress, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `석탄 3개 캐`, `철광석 2개 캐`, and `글로우스톤 2개 캐` keep next-target acquisition alive equally through quiet no-target gaps and nearby-danger pauses after partial counted progress.

## 0zk. mining manual verify for bounded inventory-count danger patience
- why it is still important:
  - the desktop mining lane now extends danger-pause patience for bounded inventory-target mining after partial counted progress, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `석탄 3개 캐`, `철광석 2개 캐`, and `글로우스톤 2개 캐` stay paused longer under nearby danger after partial counted progress instead of aborting too early between counted blocks and the next target.

## 0zj. mining manual verify for bounded inventory-count search patience
- why it is still important:
  - the desktop mining lane now extends no-target search patience for bounded inventory-target mining after partial counted progress, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `석탄 3개 캐`, `철광석 2개 캐`, and `글로우스톤 2개 캐` keep next-target search alive longer after partial counted progress instead of timing out on the old normal single-target limit between targets.

## 0zi. mining manual verify for initial inventory-search exhaustion patience
- why it is still important:
  - the desktop mining lane now extends no-target search patience for initial inventory-target acquisition before first target lock, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `석탄 하나 캐`, `철광석 하나 캐`, and `글로우스톤 하나 캐` keep first-target search alive longer than the old normal single-target no-target timeout while danger or unsafe acquisition still prevents the first lock.

## 0zh. mining manual verify for initial inventory-search danger patience
- why it is still important:
  - the desktop mining lane now extends danger-pause patience for initial inventory-target search before first target lock, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `석탄 하나 캐`, `철광석 하나 캐`, and `글로우스톤 하나 캐` stay paused longer under nearby danger during the first target-acquisition phase instead of aborting on the old short single-target timer.

## 0zg. mining manual verify for initial inventory-search danger handling
- why it is still important:
  - the desktop mining lane now treats initial inventory-target search as active danger work before the first target lock, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `석탄 하나 캐`, `철광석 하나 캐`, and `글로우스톤 하나 캐` pause under nearby danger during the first target-acquisition phase instead of waiting until the first source block is already locked.

## 0zf. mining manual verify for outstanding-inventory danger-gap handling
- why it is still important:
  - the desktop mining lane now keeps outstanding inventory retry inside danger-pause handling even while replacement-target search temporarily has no current target, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `석탄 하나 캐`, `철광석 하나 캐`, and `글로우스톤 하나 캐` stay in retrying danger-pause handling during the short “searching for another block” gap after the first source block was already consumed and the requested item is still missing.

## 0ze. mining manual verify for outstanding-inventory danger retry patience
- why it is still important:
  - the desktop mining lane now extends danger-pause patience as well as no-target patience while replacement-target retry is trying to recover a still-missing requested item, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `석탄 하나 캐`, `철광석 하나 캐`, and `글로우스톤 하나 캐` stay in replacement-target retry longer under short danger pauses after the first source block was already consumed but the requested item is still missing.

## 0zd. mining manual verify for outstanding-inventory retry patience
- why it is still important:
  - the desktop mining lane now extends search patience while replacement-target retry is trying to recover a still-missing requested item, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `석탄 하나 캐`, `철광석 하나 캐`, and `글로우스톤 하나 캐` keep replacement-target search alive longer than the normal single-target no-target timeout when the first source block was already consumed but the requested item is still missing.

## 0zc. mining manual verify for lost-drop retry completion gating
- why it is still important:
  - the desktop mining lane now keeps replacement-target retry open across ticks after stale pending recovery clears, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `석탄 하나 캐`, `철광석 하나 캐`, and `글로우스톤 하나 캐` do not complete on verified-removal progress alone after stale pickup recovery clears, and instead keep retrying another valid target until the requested item is recovered or truthfully fail.

## 0zb. mining manual verify for lost-drop retry truthfulness
- why it is still important:
  - the desktop mining lane now retries after stale pending recovery and blocks false success when no replacement target exists, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `석탄 하나 캐`, `철광석 하나 캐`, and `글로우스톤 하나 캐` stay on the truthful failure path if the first drop is lost and no replacement target remains after retry search.

## 0za. mining manual verify for lost-drop retry reacquisition
- why it is still important:
  - the desktop mining lane now drops stale pending-recovery entries and reopens target search for inventory-target mining, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `석탄 하나 캐`, `철광석 하나 캐`, and `글로우스톤 하나 캐` reacquire another equivalent block after the first drop is lost or unrecoverable instead of failing on stale pickup recovery.

## 0z. mining manual verify for non-danger deictic exact-anchor recovery
- why it is still important:
  - the desktop mining lane now restores exact pointed-anchor priority inside preferred resume, retained frontier, and short local continuation, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `거기 블록 하나 캐`, `앞에 있는 블록 하나 깨`, and `break that block` recover the original exact pointed block when it becomes valid again after interrupted non-danger retarget, instead of only staying near the pointed spot.

## 0y. mining manual verify for non-danger deictic local continuation
- why it is still important:
  - the desktop mining lane now keeps deictic anchor locality and pointed-material bias inside adjacent-vein and nearby-cluster continuation, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `거기 블록 하나 캐`, `앞에 있는 블록 하나 깨`, and `break that block` keep local continuation near the originally pointed spot and pointed block type when interrupted retarget resumes from the last verified break without a danger-resume flag.

## 0x. mining manual verify for non-danger deictic continuity
- why it is still important:
  - the desktop mining lane now preserves deictic anchor identity on interrupted retarget even without a danger-resume flag, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `거기 블록 하나 캐`, `앞에 있는 블록 하나 깨`, and `break that block` keep the originally pointed block type and pointed area after non-danger interruption or exact-target disappearance.

## 0w. mining manual verify for deictic anchor-material memory final confirmation
- why it is still important:
  - the desktop mining lane now keeps remembered pointed material ahead of later live anchor changes, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `癲꾧퀗???㏓뎨???怨?繞???嚥▲굥猷?癲?`, `??嚥▲꺆諭?????덉툗 ??怨?繞???嚥▲굥猷?嚥?`, and `break that block` keep the first remembered pointed block type even if the live anchor later changes to a different block during the same interrupted deictic task.

## 0v. mining manual verify for deictic anchor-material memory refresh
- why it is still important:
  - the desktop mining lane now backfills remembered anchor material when the first task-start snapshot was blank, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `濾곌쑨?쀧뵳???곕?餓???濡る룎 嶺?`, `??濡ロ뱺 ???덈츎 ??곕?餓???濡る룎 濚?`, and `break that block` still preserve the originally pointed block type when the live anchor block is unreadable on the first tick but becomes readable later during the same interrupted deictic task.

## 0u. mining manual verify for deictic anchor-material memory
- why it is still important:
  - the desktop mining lane now remembers the originally pointed anchor material across the task, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `椰꾧퀗由??됰뗀以???롪돌 筌?`, `??롫퓠 ??덈뮉 ?됰뗀以???롪돌 繹?`, and `break that block` keep preferring safer alternatives of the originally pointed block type even when the exact pointed block is already gone before danger-interrupted retargeting.

## 0t. mining manual verify for deictic material retention final pass
- why it is still important:
  - the desktop mining lane now preserves pointed block material through danger-interrupted anchored retarget, saved resume/frontier, and generic deictic fallback, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `嫄곌린 釉붾줉 ?섎굹 罹?`, `?욎뿉 ?덈뒗 釉붾줉 ?섎굹 源?`, and `break that block` keep preferring safer alternatives of the same block type near the pointed location through anchored retarget, saved resume/frontier, and generic fallback after danger interruption instead of drifting to unrelated nearby terrain.

## 0s. mining manual verify for deictic material retention
- why it is still important:
  - the desktop mining lane now preserves pointed block material during danger-interrupted generic deictic fallback, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `거기 블록 하나 캐`, `앞에 있는 블록 하나 깨`, and `break that block` keep preferring safer alternatives of the same block type near the pointed location after danger interruption instead of drifting to unrelated nearby terrain.

## 0r. mining manual verify for danger-safe deictic locality
- why it is still important:
  - the desktop mining lane now keeps danger-interrupted deictic retargeting centered on the pointed location from resume/frontier through generic fallback, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `거기 블록 하나 캐`, `앞에 있는 철광석 하나 캐`, and `저 레드스톤 두 개 캐` keep their saved resume/frontier and generic fallback all centered on the original pointed spot after danger interruption instead of drifting toward companion-local targets at any stage.

## 0q. mining manual verify for danger-safe deictic anchors
- why it is still important:
  - the desktop mining lane now guards interrupted deictic anchor reuse against nearby danger even across the short gap where target/evidence state may clear, but that visible anchored-resume behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `거기 블록 하나 캐`, `앞에 있는 철광석 하나 캐`, and `저 레드스톤 두 개 캐` do not snap back to a danger-facing anchored target after a danger pause even if target-lock and blocked-target evidence were briefly cleared before the next retarget inside the same task.

## 0p. mining manual verify for danger-safe bounded resume
- why it is still important:
  - the desktop mining lane now rejects danger-facing saved resume/frontier continuations, immediate adjacent/cluster fallback, and broad generic fallback that move back toward the nearby threat, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `돌 3개 캐`, `철광석 2개 캐`, and `레드스톤 2개 캐` do not immediately resume into the same danger-facing vein branch after a danger pause through saved resume reuse, adjacent/cluster continuation, or broad generic fallback.

## 0o. mining manual verify for reopened area-column requeue
- why it is still important:
  - the desktop mining lane now waits through blocked-cell cooldowns and scales that patience by footprint size, and reopened area columns now re-enter the worklist, but the gate is still open until that visible retry behavior is manually verified in the real client.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` visibly return to reopened blocked columns instead of only drifting toward them by score.

## 0n. mining manual verify for footprint-scaled blocked patience
- why it is still important:
  - the desktop mining lane now waits through blocked-cell cooldowns for area digs, and that patience now scales with footprint size, but the gate is still open until wide-footprint reopen behavior is manually verified in the real client.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` wait different lengths according to footprint size before abandoning blocked cells.

## 0m. mining manual verify for area-dig blocked cooldown patience
- why it is still important:
  - the desktop mining lane now clears reachable blocks first, stops truthfully on impossible remainders, and waits longer when footprint cells are only temporarily blocked, but the gate is still open until that reopen behavior is manually verified in the real client.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` do not abandon the area during blocked-cell cooldown if the footprint can continue after reopen.

## 0l. mining manual verify for area-dig tool-blocked remainder stop
- why it is still important:
  - the desktop mining lane now clears reachable blocks first inside mixed footprints and stops on a truthful partial result when only stronger-tool remainder blocks are left, but the gate is still open until that stop behavior is manually verified in the real client.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` stop immediately with partial verified progress once only impossible remainder blocks are left.

## 0k. mining manual verify for area-dig tool-aware target selection
- why it is still important:
  - the desktop mining lane now preserves explicit target matching, deictic anchoring, bounded count recovery, progress truthfulness, and tool-aware single-target selection, and it now extends that tool-aware choice into area dig and flatten, but the gate is still open until mixed-footprint area digs are manually verified in the real client.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` keep clearing reachable blocks inside mixed terrain before impossible blocks trigger a truthful tool failure.

## 0e. mining manual verify for block-count progress
- why it is still important:
  - the desktop mining lane now preserves explicit target matching, deictic anchoring, bounded count recovery, fallback dig routing, failure-side verified progress, requested-count stop alignment, multi-drop ore normalization, and block-count progress alignment, but the gate is still open until block-count utterances are manually verified in the real client.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `돌 3개 캐`, `철광석 두 개 캐`, and `레드스톤 두 개 캐` all stop by broken-block count rather than collected-item count.

## 0d. mining manual verify for multi-drop ore counts
- why it is still important:
  - the desktop mining lane now preserves explicit target matching, deictic anchoring, bounded count recovery, fallback dig routing, failure-side verified progress, requested-count stop alignment, and multi-drop ore count normalization, but the gate is still open until ore-count utterances are manually verified in the real client.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `레드스톤 두 개 캐`, `레드스톤 세 개 캐`, and `청금석 두 개 캐` stop by ore count instead of raw dust/item count.

## 0c. mining manual verify for requested-count stop alignment
- why it is still important:
  - the desktop mining lane now preserves explicit target matching, deictic anchoring, bounded count recovery, fallback dig routing, failure-side verified progress, and requested-count stop alignment, but the gate is still open until bounded digs are manually verified in the real client.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `돌 3개 캐`, `철광석 두 개 캐`, and `저 블록 세 개 깨` stop at the requested count without over-digging while pickup is still pending.

## 0b. mining manual verify for interrupted bounded digs
- why it is still important:
  - the desktop mining lane now preserves explicit target matching, deictic anchoring, bounded count recovery, heuristic fallback routing, and failure-side verified progress, but the gate is still open until interrupted bounded digs are manually verified in the real client.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `돌 3개 캐`, `철광석 두 개 캐`, and `저 블록 세 개 깨` all stop truthfully if danger interrupts after one or more verified block removals.

## 0a. mining manual verify for fallback dig routing
- why it is still important:
  - the desktop mining lane now preserves explicit target matching, deictic location anchoring, bounded count recovery, and heuristic fallback dig routing, but the gate is still open until those utterances are manually verified in the real client.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify at least `돌 3개 캐`, `철광석 두 개 캐`, and `저 블록 세 개 깨` all reach the dig runtime and complete or stop truthfully.

## 0. mining manual verify for bounded dig counts
- why it is still important:
  - the desktop mining lane now preserves explicit target matching, deictic location anchoring, and bounded count recovery from the original utterance, but the gate is still open until those multi-count utterances are manually verified in the real client.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify at least `돌 3개 캐`, `철광석 두 개 캐`, and `저 블록 세 개 깨` all complete or stop truthfully through the same dig runtime path.

## 1. mining requested count / progress / truthful stop edge cases
- why it is still important:
  - the current desktop mining slice now handles explicit targets plus deictic location anchoring, but repeated mining still needs a stronger `requested_count -> verified progress -> truthful stop` loop before the mining lane can rotate.
- category:
  - code-only
- next concrete step:
  - extend `DigController` so multi-block mining keeps count progress from verified removals and inventory delta together, then stops truthfully on no reachable target / danger / missing tool after partial progress.

## 1. 실제 마이크 캡처 + 클라이언트 음성 업로드

- 왜 아직 중요하나:
  - 지금 voice 는 transcript 주입 경로는 있지만 실제 마이크에서 바로 이어지는 실사용 경로가 없다.
- 구분:
  - code-only
- 가장 작은 다음 단계:
  - 클라이언트에서 push-to-talk 또는 녹음 시작/종료 입력을 받고, 녹음된 PCM 또는 임시 전사 payload 를 서버로 보내는 packet 경로를 추가한다.

## 2. 실제 STT 공급자 연결

- 왜 아직 중요하나:
  - `microphone -> STT -> transcript -> same runtime` 조건을 실사용 수준으로 만족시키려면 필요하다.
- 구분:
  - external-blocked
  - 이유: 실제 서비스 키 또는 로컬 STT 엔진 선택이 필요하다.
- 가장 작은 다음 단계:
  - `SpeechToTextProvider` 구현 하나를 추가하고, 환경 변수 기반 설정으로 `RoutedVoiceSystem` 에 주입한다.

## 3. 실제 TTS / 위치 기반 재생 연결

- 왜 아직 중요하나:
  - companion 이 “월드 안에서 말하는 존재”처럼 느껴지려면 음성 출력이 중요하다.
- 구분:
  - external-blocked
  - 이유: 실제 TTS 공급자 또는 로컬 엔진 선택이 필요하다.
- 가장 작은 다음 단계:
  - `TextToSpeechProvider` 구현 하나와 최소 playback adapter 구현을 추가해서 reply 를 실제 재생 가능한 오디오 핸들로 바꾼다.

## 4. 행동 실행기 범위 확장

- 왜 아직 중요하나:
  - 현재 build / gather / combat 는 존재하지만 범위가 좁아서 “진짜 companion intelligence” 체감이 제한된다.
- 구분:
  - code-only
- 가장 작은 다음 단계:
  - gather executor 에 더 많은 자원 종류와 실패/재탐색 로직을 추가한다.

## 5. 구조화 계획을 실행기 판단에 더 깊게 반영

- 왜 아직 중요하나:
  - 지금 plan 은 파싱/로깅은 되지만 실행기 세부 전략까지 폭넓게 바꾸지는 못한다.
- 구분:
  - code-only
- 가장 작은 다음 단계:
  - `DialogueIntentExecutor` 가 첫 plan step action/params 를 읽어서 directive 외 설정과 target 해석을 더 정교하게 매핑하도록 확장한다.

## 6. 겹치는 대화 요청 정책

- 왜 아직 중요하나:
  - 현재는 플레이어당 단순 one-in-flight guard 만 있어서 취소/우선순위/만료 정책이 약하다.
- 구분:
  - code-only
- 가장 작은 다음 단계:
  - 최신 요청만 유지하거나 위험/전투 관련 발화에 우선순위를 주는 간단한 큐 정책을 추가한다.

## 7. 실제 가시 GUI 세션 검증

- 왜 아직 중요하나:
  - 빌드는 통과했지만, 플레이어가 직접 보는 Minecraft 창에서의 상호작용 검증은 아직 자동화되지 않았다.
- 구분:
  - external-blocked
  - 이유: 현재 Codex 가 띄운 Windows GUI 프로세스가 사용자의 보이는 데스크톱 세션에 붙지 않는다.
- 가장 작은 다음 단계:
  - 사용자가 로컬 데스크톱 세션에서 `.\gradlew.bat runClient` 를 실행해 summon -> text -> voice_text -> behavior 흐름을 확인한다.
## 0f. mining manual verify for tool-tier truthfulness
- why it is still important:
  - the desktop mining lane now preserves explicit target matching, deictic anchoring, bounded count recovery, fallback dig routing, progress truthfulness, and tool-tier truthfulness, but the gate is still open until high-tier mining utterances are manually verified in the real client.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `흑요석 하나 캐`, `울고 있는 흑요석 하나 캐`, and `다이아 블록 하나 캐` all reject weak pickaxes truthfully or auto-equip a qualifying stronger pickaxe from inventory before mining.
## 0g. mining manual verify for intermediate tool-tier truthfulness
- why it is still important:
  - the desktop mining lane now preserves explicit target matching, deictic anchoring, bounded count recovery, fallback dig routing, progress truthfulness, and both high-tier and intermediate-tier pickaxe truthfulness, but the gate is still open until intermediate mineral utterances are manually verified in the real client.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `철광석 하나 캐`, `구리광석 하나 캐`, and `금광석 하나 캐` all reject weak pickaxes truthfully or auto-equip a qualifying stone/iron pickaxe from inventory before mining.
## 0h. mining manual verify for preferred-vs-required tool truthfulness
- why it is still important:
  - the desktop mining lane now preserves explicit target matching, deictic anchoring, bounded count recovery, fallback dig routing, progress truthfulness, harvest-tier truthfulness, and preferred-vs-required tool truthfulness, but the gate is still open until hand-breakable terrain utterances are manually verified in the real client.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `흙 하나 캐`, `모래 하나 캐`, and `여기 평탄화해` all continue without a shovel instead of aborting on a preferred-tool requirement.
## 0i. mining manual verify for target-state tool equip timing
- why it is still important:
  - the desktop mining lane now preserves explicit target matching, deictic anchoring, bounded count recovery, fallback dig routing, progress truthfulness, harvest-tier truthfulness, preferred-vs-required tool truthfulness, and target-state tool equip timing, but the gate is still open until hand-breakable terrain equip behavior is manually verified in the real client.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `흙 하나 캐`, `모래 하나 캐`, and `여기 평탄화해` all keep the current hand item through target selection instead of forcing a shovel equip early.
## 0j. mining manual verify for tool-aware target selection
- why it is still important:
  - the desktop mining lane now preserves explicit target matching, deictic anchoring, bounded count recovery, fallback dig routing, progress truthfulness, harvest-tier truthfulness, target-state tool timing, and tool-aware target filtering, but the gate is still open until mixed mineral target choice is manually verified in the real client.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `철광석 하나 캐`, `금광석 하나 캐`, and `다이아 블록 하나 캐` skip impossible nearby targets instead of selecting them and then failing immediately.
## 2026-03-15 mining pending area-frontier retry blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that temporarily blocked frontier columns stay queued for retry:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
## 2026-03-15 mining reopened frontier retry-priority blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that reopened frontier columns jump to the front of retry:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
## 2026-03-15 mining pending frontier saturation blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that fresh frontier columns survive pending-queue saturation:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
## 2026-03-15 mining reopened frontier active-column blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that reopened frontier cells preempt stale active columns:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
## 2026-03-15 mining reopened worklist retry blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that reopened area columns also front-load worklist retry:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
## 2026-03-15 mining area-column progress-resume blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that retried area columns continue below their deepest verified cut before falling back to shallow exposed terrain:
  - `?�기 3x3 ??`
  - `?�기 ?�탄?�해`
  - `dig 7x7 area here`
## 2026-03-15 mining worklist-progress-priority blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that worklist-driven area retries keep already-progressed columns ahead of fresh queued columns:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
## 2026-03-15 mining pending-progress-priority blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that pending-frontier area retries keep already-progressed columns ahead of fresher pending columns:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
## 2026-03-15 mining active-column-progress-preemption blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that area retry lets a fresher active column yield to a deeper queued column:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
## 2026-03-15 mining broad-scan-progress-preemption blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that broad full-scan fallback lets a deeper progressed column beat a fresher nearby column:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
## 2026-03-15 mining broad-scan-reachability-guard blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that broad full-scan fallback keeps reachable fresh columns ahead of deeper impossible ones:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
## 2026-03-15 mining active-column-attemptability-guard blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that deeper impossible queued columns do not override a reachable active column:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
## 2026-03-15 mining reopened-pending-scan-breadth blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that a reopened pending column can still preempt stale queue order even when it is not at the head:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
## 2026-03-15 mining reopened-pending-selection-priority blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that the exact reopened pending column is the one that gets retried:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`

## 0p. mining manual verify for reopened worklist selection priority
- why it is still important:
  - the desktop mining lane now preserves reopened-worklist queue priority as well as exact-key selection, but the gate is still open until the real client shows that worklist retry goes back to the specific reopened cut instead of a different progressed column.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` retry the exact reopened worklist column rather than another progressed worklist column.


## 0q. mining manual verify for reopened worklist active-column preemption
- why it is still important:
  - the desktop mining lane now preserves reopened-worklist queue priority, exact-key selection, and reopened-worklist preemption over stale active-column commitment, but the gate is still open until the real client shows that a reopened worklist cut actually interrupts unrelated active-column work.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` let the reopened worklist column interrupt a different active column instead of waiting for that older cut to finish.


## 0r. mining manual verify for reopened worklist displaced-active retention
- why it is still important:
  - the desktop mining lane now preserves reopened-worklist queue priority, exact-key selection, active-column preemption, and displaced-active retention, but the gate is still open until the real client shows that the interrupted active cut remains queued after reopened worklist retry wins.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` return to a reopened worklist cut while still leaving the interrupted active cut available for later retry.


## 0s. mining manual verify for exhausted active-column clear after reopened-worklist interruption
- why it is still important:
  - the desktop mining lane now preserves displaced-active retention only for true interruption paths, but the gate is still open until the real client shows that exhausted active cuts do not recycle back into retry after reopened-worklist interruption.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` keep interrupted active cuts queued when appropriate without reviving already exhausted cuts.


## 0t. mining manual verify for active-release retry vs exhaustion split
- why it is still important:
  - the desktop mining lane now distinguishes blocked/yielded active cuts from exhausted active cuts, but the gate is still open until the real client shows that retry-worthy active work stays queued while exhausted work clears cleanly after reopened-worklist interruption.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` keep blocked or yielded active cuts available for retry without reviving already exhausted cuts.
## 0u. mining manual verify for active-yield fallback restore
- why it is still important:
  - the desktop mining lane now preserves retry-worthy active release, exhausted-cut clearing, and yielded-active fallback restore, but the gate is still open until the real client shows that a still-valid active cut resumes immediately when queued-progress replacement disappears.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` restore the yielded active cut instead of drifting away when the deeper queued replacement does not materialize.

## 0v. mining manual verify for active-yield exact queued-progress routing
- why it is still important:
  - the desktop mining lane now preserves yielded-active fallback restore and exact queued-progress routing, but the gate is still open until the real client shows that active yield hands off to the same deeper queued cut that actually triggered it.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` switch to the exact deeper queued cut that won active-yield preemption instead of drifting to a different queued column.

## 0w. mining manual verify for active-yield exact-source no-drift guard
- why it is still important:
  - the desktop mining lane now preserves exact yielded-source routing and blocks same-pass generic queue drift, but the gate is still open until the real client shows that active yield either hands off to that exact deeper cut or restores active continuity instead of switching to another queued column.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` do not drift to another queued column when the exact yielded source disappears.

## 0x. mining manual verify for active-yield unresolved exact-source retention
- why it is still important:
  - the desktop mining lane now prevents drift and preserves unresolved exact yielded sources in queue state, but the gate is still open until the real client shows that the same deeper queued cut remains available for later retry when it cannot be taken immediately.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` keep an unresolved exact yielded source queued for later retry instead of silently forgetting it.

## 0y. mining manual verify for active-yield unresolved exact-source frontload
- why it is still important:
  - the desktop mining lane now preserves unresolved exact yielded sources and keeps them front-loaded for retry, but the gate is still open until the real client shows that the deferred exact takeover cut actually stays ahead of older queued work.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` keep the deferred exact yielded source at the front of later retry.

## 0z. mining manual verify for active-yield stale worklist preemption guard
- why it is still important:
  - the desktop mining lane now ignores stale completed worklist columns during active-yield source scanning, but the gate is still open until the real client shows that a deeper stale cut no longer triggers fake takeover away from a valid active cut.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` do not yield toward stale completed worklist cuts.

## 10. mining manual verify for blocked-active retry frontload
- why it is still important:
  - the desktop mining lane now preserves blocked active continuity and front-loads it for retry, but the gate is still open until the real client shows that a temporarily blocked current cut regains priority ahead of stale queued work.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` bring a blocked active cut back ahead of older queued work once retry becomes possible.

## 11. mining manual verify for blocked-active pending-frontier frontload
- why it is still important:
  - the desktop mining lane now front-loads blocked active continuity on both worklist and pending frontier, but the gate is still open until the real client shows that a blocked current cut regains priority over stale pending frontier work as well as stale worklist work.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` bring a blocked current cut back ahead of stale pending frontier work once retry opens.

## 12. mining manual verify for blocked-active exact retry priority
- why it is still important:
  - the desktop mining lane now preserves blocked active continuity on both worklist and pending frontier, and it now carries that continuity as an exact retry key, but the gate is still open until the real client shows that the blocked current cut actually beats stale progressed columns on selection.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` bring a temporarily blocked current cut back ahead of stale progressed columns because the exact retry key is selected first.

## 13. mining manual verify for blocked-active stale-retry release
- why it is still important:
  - the desktop mining lane now preserves blocked active continuity as an exact retry key, but it also clears stale blocked retry state into same-pass generic queue fallback. The gate is still open until the real client shows that dead blocked retry state stops starving progressed queue work.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` fall back to generic progressed queue work as soon as a blocked current cut no longer has a real retry target.

## 14. mining manual verify for blocked-retry miss queue retention
- why it is still important:
  - the desktop mining lane now clears stale blocked-current exact retry priority without dropping the underlying queued column, but the gate is still open until the real client shows that the old blocked cut remains available for later continuity after generic fallback resumes.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` keep a stale blocked current cut in pending/worklist continuity after exact retry priority clears.

## 15. mining manual verify for blocked-retry pending demotion
- why it is still important:
  - the desktop mining lane now keeps stale blocked-current retry misses alive as ordinary queue work while removing their pending-frontier precedence, but the gate is still open until the real client shows that old blocked cuts no longer jump straight back onto the generic pending-first path.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` keep a stale blocked current cut on the worklist without leaving it in pending-frontier precedence after exact retry priority clears.

## 16. mining manual verify for blocked-retry worklist demotion
- why it is still important:
  - the desktop mining lane now clears stale blocked-current retry priority out of exact, pending-frontier, and worklist-head precedence, but the gate is still open until the real client shows that the old blocked cut stays queued without immediately reclaiming the next ordinary retry.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` let newer generic progressed queue work continue before the stale blocked cut, while that old cut still remains queued for later continuity.

## 17. mining deferred manual verify for completed blocked-retry cleanup
- why it is still important:
  - the desktop mining lane now avoids reviving already completed blocked cuts during stale retry demotion, but this session intentionally leaves manual client verification deferred instead of trying to close it.
- category:
  - deferred-manual
- next concrete step:
  - later, verify `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` do not revisit an already exhausted blocked cut after stale retry priority clears.

## 18. mining deferred manual verify for area-dig completion without drop blocking
- why it is still important:
  - the desktop mining lane now lets verified area completion finish even when optional drop recovery remains pending, but this session intentionally leaves manual client verification deferred instead of trying to close it.
- category:
  - deferred-manual
- next concrete step:
  - later, verify `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` finish once the requested footprint is cleared instead of waiting on optional dropped items.

## 19. mining deferred manual verify for area-dig completion timing
- why it is still important:
  - the desktop mining lane now also skips the extra optional pickup detour once verified area completion is already true, but this session intentionally leaves manual client verification deferred instead of trying to close it.
- category:
  - deferred-manual
- next concrete step:
  - later, verify `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` end immediately after the final verified footprint removal instead of taking one more dropped-item recovery step.

## 20. mining deferred manual verify for area-dig completion with no optional recovery queue
- why it is still important:
  - the desktop mining lane now stops queueing optional drop recovery entirely for verified-footprint area tasks, but this session intentionally leaves manual client verification deferred instead of trying to close it.
- category:
  - deferred-manual
- next concrete step:
  - later, verify `dig 3x3 area here`, `flatten here`, and `dig 7x7 area here` finish without any leftover optional drop-recovery movement or pause after the footprint is complete.

## 21. mining deferred manual verify for inventory-satisfied bounded completion
- why it is still important:
  - the desktop mining lane now bypasses pending recovery once requested carried count is already satisfied on bounded explicit mining, but this session intentionally leaves manual client verification deferred instead of trying to close it.
- category:
  - deferred-manual
- next concrete step:
  - later, verify `돌 3개 캐`, `철광석 2개 캐`, and `레드스톤 2개 캐` stop cleanly once the requested carried count is already met instead of continuing through extra recovery work.

## 22. mining deferred manual verify for inventory-satisfied danger bypass
- why it is still important:
  - the desktop mining lane now also removes stale pending recovery from danger pause/abort once requested carried count is already satisfied, but this session intentionally leaves manual client verification deferred instead of trying to close it.
- category:
  - deferred-manual
- next concrete step:
  - later, verify `돌 3개 캐`, `철광석 2개 캐`, and `레드스톤 2개 캐` do not get paused or aborted for danger solely because stale pending recovery remains after the requested carried count is already met.

## 23. mining deferred manual verify for inventory-satisfied recovery queue cleanup
- why it is still important:
  - the desktop mining lane now clears stale pending recovery queue state outright once requested carried count is already satisfied, but this session intentionally leaves manual client verification deferred instead of trying to close it.
- category:
  - deferred-manual
- next concrete step:
  - later, verify `돌 3개 캐`, `철광석 2개 캐`, and `레드스톤 2개 캐` finish with no leftover pending recovery queue state after the requested carried count is already met.
## 24. mining deferred manual verify for exact mined-drop ore-target alignment
- why it is still important:
  - exact counting is now in place and ore mining inventory targets also use exact mined-drop ids, but the real client still needs later confirmation that no broad alias path survives in live progress or truthful stop behavior.
- category:
  - deferred-manual
- next concrete step:
  - later, verify `mine redstone ore near player`, `mine lapis ore near player`, and `mine iron ore near player` keep exact mined-drop ids through progress, pending recovery, and truthful completion without processed/compressed carried variants counting early.
## 27. mining deferred manual verify for bounded origin-drop chase
- why it is still important:
  - the desktop mining lane now keeps origin-based drop sensing while bounding remote chase to the same short resume window, but that visible behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `mine coal ore near player`, `mine iron ore near player`, and `dig glowstone near player` still reacquire drops near the break origin after short drift, but no longer chase those origin drops indefinitely once the bounded resume window should already have expired.

## 26. mining deferred manual verify for origin-anchored pending-drop sensing
- why it is still important:
  - the desktop mining lane now scans for pending drops around the original break point as well as around the companion, but that visible recovery behavior is still deferred until a local client session checks it in-game.
- category:
  - external-blocked
- next concrete step:
  - in a local GUI session, verify `mine coal ore near player`, `mine iron ore near player`, and `dig glowstone near player` still reacquire dropped items near the break origin even after the companion briefly drifts outside the old local 4-block scan bubble.

## 25. mining deferred manual verify for exact mined-drop drop verification
- why it is still important:
  - carried-progress counting, ore inventory targets, and drop verification now all use exact mined-drop ids, but a later live client pass still needs to confirm that pending recovery and truthful stop never fall back to broad alias matching in runtime play.
- category:
  - deferred-manual
- next concrete step:
  - later, verify `mine redstone ore near player`, `mine lapis ore near player`, and `mine iron ore near player` never treat `redstone_block`, `lapis_block`, or `iron_ingot` as the mined drop during recovery or truthful completion.
