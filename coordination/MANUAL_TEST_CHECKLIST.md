## 2026-03-16 cluster-strength pending-drop recovery selection additions
- [ ] `mine coal ore near player` keeps pickup recovery on a stronger nearby merged coal-drop cluster even if a slightly closer singleton coal drop is also visible
- [ ] `mine iron ore near player` lets a stronger nearby raw-iron recovery cluster beat a slightly closer isolated raw-iron drop when both are visible at once
- [ ] `dig glowstone near player` prefers the stronger nearby glowstone-dust recovery cluster over a slightly closer weak singleton recovery during pickup resume

## 2026-03-16 cluster-bounds pending-drop recovery selection additions
- [ ] `mine coal ore near player` keeps pickup recovery centered on the nearest merged coal-drop cluster instead of drifting to an older head-of-queue pending origin
- [ ] `mine iron ore near player` searches and resumes raw-iron recovery from merged cluster bounds instead of only the representative origin point
- [ ] `dig glowstone near player` keeps local glowstone-dust pickup continuity attached to the strongest nearby cluster even after the cluster origin has drifted inward

## 2026-03-16 exact mined-drop inventory additions
- [ ] `mine redstone ore near player` does not count carried `redstone_block` inventory as already satisfying redstone ore/dust progress
- [ ] `mine lapis ore near player` does not count carried `lapis_block` inventory as already satisfying lapis ore/dye progress
- [ ] `mine coal ore near player` does not count carried `coal_block` inventory as already satisfying coal mining progress

## 2026-03-16 multi-drop pending-recovery resume additions
- [ ] `dig glowstone near player` keeps resume-pickup alive longer when one pending recovery entry still has four glowstone-dust units outstanding
- [ ] `dig sea lantern near player` keeps resume-pickup alive longer when one pending recovery entry still has four prismarine-crystal units outstanding
- [ ] `break that glowing block` uses the same longer resume window when the selected multi-drop target resolves to glowstone or sea lantern

## 2026-03-16 multi-drop pending-recovery unit additions
- [ ] `dig glowstone near player` enqueues and retries pending pickup recovery as a four-unit glowstone-dust drop instead of a one-unit drop after one glowstone block is broken
- [ ] `dig sea lantern near player` enqueues and retries pending pickup recovery as a four-unit prismarine-crystal drop instead of a one-unit drop after one sea lantern is broken
- [ ] `break that glowing block` keeps the same four-unit pending-recovery accounting when the selected target resolves to glowstone or sea lantern

## 2026-03-16 multi-drop requested-count inventory additions
- [ ] `??ㅻ뱶?ㅽ넠 2媛?罹? does not treat one redstone-ore break as inventory-satisfied for a two-block request just because raw dust count overshoots 2
- [ ] `泥?툑?깆꽍 2媛?罹? keeps pending recovery and truthful stop tied to lapis-ore count instead of raw lapis item count
- [ ] `? 鍮④컮 寃?2媛?罹? keeps the same ore-equivalent requested-count behavior through deictic redstone-ore selection

## 2026-03-16 bounded inventory outstanding-retry stale-recovery additions
- [ ] `??釉뚰돦 3??嶺? keeps stale pickup recovery retry on the same bounded inventory target after the third counted coal ore was already consumed but the final coal item is still missing
- [ ] `嶺뚳퐣伊???2??嶺? does not let stale pickup recovery reopen retry from a mismatched amount source after the second counted iron ore was already broken but raw iron is still missing
- [ ] `?リ섣??β돦裕????덇퐨 2??嶺? keeps stale pickup recovery aligned to the requested glowstone-dust amount instead of falling back to a mismatched retry counter

## 2026-03-16 bounded inventory outstanding-retry danger additions
- [ ] `??브퉪 3揶?筌? keeps bounded replacement-target retry alive longer under nearby danger after the third counted coal ore was already consumed but the final coal item is still missing
- [ ] `筌ｌ쥒???2揶?筌? uses the same longer danger-pause patience as quiet outstanding-retry search after the second counted iron ore was already broken but raw iron is still missing
- [ ] `疫꼲嚥≪뮇???쎈꽑 2揶?筌? stays on the longer bounded retry timing under nearby danger after the second counted glowstone block was consumed but the final glowstone dust is still missing

## 2026-03-16 bounded inventory outstanding-retry additions
- [ ] `?앺깂 3媛?罹? keeps replacement-target search alive longer after the third counted coal ore was already consumed but the final coal item is still missing
- [ ] `泥좉킅??2媛?罹? does not fall back to the shorter single-target outstanding-retry timeout when the second counted iron ore was already broken but raw iron is still missing
- [ ] `湲濡쒖슦?ㅽ넠 2媛?罹? keeps bounded replacement-target acquisition alive longer after the second counted glowstone block was consumed but the final glowstone dust is still missing

## 2026-03-16 bounded inventory-count search-confirmation additions
- [ ] `석탄 3개 캐` keeps next-target acquisition alive equally through quiet no-target gaps and nearby danger after partial counted progress
- [ ] `철광석 2개 캐` no longer times out earlier in calm search gaps than under nearby danger after one counted iron-ore break
- [ ] `글로우스톤 2개 캐` keeps bounded next-target acquisition alive on the same longer timing path in both quiet and danger-blocked gaps

## 2026-03-16 bounded inventory-count danger additions
- [ ] `석탄 3개 캐` stays paused longer under nearby danger after one counted coal-ore break instead of aborting too early between counted blocks and the next target
- [ ] `철광석 2개 캐` uses the longer danger-pause patience after partial iron-ore progress while danger still blocks the next valid target
- [ ] `글로우스톤 2개 캐` keeps bounded glowstone progress alive longer under nearby danger instead of falling back to the shorter bounded-mining danger abort

## 2026-03-16 bounded inventory-count search additions
- [ ] `석탄 3개 캐` keeps searching longer for the next coal ore after one counted break instead of timing out on the old normal single-target search limit
- [ ] `철광석 2개 캐` keeps next-target search alive longer after partial iron-ore progress instead of stopping between counted blocks
- [ ] `글로우스톤 2개 캐` keeps next-target search alive longer after partial glowstone progress instead of falling back to the normal one-block timeout

## 2026-03-16 initial inventory-search exhaustion additions
- [ ] `석탄 하나 캐` keeps first-target search alive longer than the old normal no-target timeout while nearby danger or unsafe search still prevents the first coal ore lock
- [ ] `철광석 하나 캐` uses the longer initial search patience before the first iron ore target is safely acquired
- [ ] `글로우스톤 하나 캐` keeps initial glowstone target acquisition alive longer instead of timing out on the normal single-target search limit before target lock

## 2026-03-16 initial inventory-search danger-patience additions
- [ ] `석탄 하나 캐` stays in the first target-search state longer under nearby danger instead of aborting on the old short single-target timer
- [ ] `철광석 하나 캐` uses the longer danger-pause patience before the first iron ore target is locked
- [ ] `글로우스톤 하나 캐` keeps initial glowstone target acquisition paused longer under nearby danger rather than abandoning the task before target lock

## 2026-03-16 initial inventory-search danger additions
- [ ] `석탄 하나 캐` enters nearby-danger pause during the first target search instead of acting idle until the first coal ore is locked
- [ ] `철광석 하나 캐` respects danger pause before the first iron ore target is acquired
- [ ] `글로우스톤 하나 캐` pauses under nearby danger during initial glowstone target acquisition rather than waiting for a live current target

## 2026-03-16 outstanding-inventory danger-gap additions
- [ ] `석탄 하나 캐` stays inside danger-pause retry handling even while searching for another coal ore after the first lost drop cleared the current target
- [ ] `철광석 하나 캐` does not fall out of retry danger handling during the short no-target gap before another iron ore is reacquired
- [ ] `글로우스톤 하나 캐` keeps the retrying mining state active through danger pauses even when replacement-target search has not yet reacquired another glowstone block

## 2026-03-16 outstanding-inventory danger-retry additions
- [ ] `석탄 하나 캐` keeps replacement-target retry alive longer when danger pauses happen after one verified coal ore break but coal is still missing
- [ ] `철광석 하나 캐` uses the longer retry danger window instead of the old one-block abort while raw iron is still outstanding
- [ ] `글로우스톤 하나 캐` survives short danger interruptions during replacement-target retry while glowstone dust is still missing

## 2026-03-16 outstanding-inventory retry-patience additions
- [ ] `석탄 하나 캐` keeps retry search alive past the normal single-target no-target timeout when the coal item is still missing after one verified ore break
- [ ] `철광석 하나 캐` gets the longer retry search window while raw iron is still outstanding after the first ore was consumed
- [ ] `글로우스톤 하나 캐` keeps replacement-target search alive longer when glowstone dust is still missing after the first glowstone block was broken

## 2026-03-16 lost-drop retry completion-gate additions
- [ ] `석탄 하나 캐` keeps retrying another coal ore after stale pickup recovery clears instead of completing on the next tick from one verified break
- [ ] `철광석 하나 캐` does not treat an empty pending queue as success while raw iron is still missing
- [ ] `글로우스톤 하나 캐` keeps replacement-target search alive across ticks until glowstone dust is actually recovered or the task truthfully fails

## 2026-03-16 lost-drop retry truthfulness additions
- [ ] `석탄 하나 캐` does not report success if one coal ore was broken but the coal item was lost and no replacement target remained
- [ ] `철광석 하나 캐` keeps truthful failure instead of success when raw iron was never recovered and retry search found nothing else
- [ ] `글로우스톤 하나 캐` does not auto-complete from verified glowstone break alone if the requested glowstone dust was never recovered

## 2026-03-16 lost-drop retry additions
- [ ] `석탄 하나 캐` mines another valid coal ore if the first coal drop cannot be recovered during the pickup retry window
- [ ] `철광석 하나 캐` reacquires another iron ore instead of failing on stale `raw_iron` pickup recovery
- [ ] `글로우스톤 하나 캐` retries another glowstone block when the first glowstone dust drop is lost or unreachable

## 2026-03-16 non-danger deictic exact-anchor additions
- [ ] `거기 블록 하나 캐` reacquires the original exact pointed block through preferred resume instead of stopping at a nearby same-material fallback
- [ ] `앞에 있는 블록 하나 깨` lets retained frontier/local continuation recover the exact originally pointed block when it becomes valid again
- [ ] `break that block` preserves pointed location and pointed material all the way through exact-anchor recovery, not just nearby deictic continuity

## 2026-03-16 non-danger deictic local-continuation additions
- [ ] `거기 블록 하나 캐` keeps adjacent-vein continuation near the originally pointed spot after a non-danger interruption
- [ ] `앞에 있는 블록 하나 깨` keeps nearby-cluster continuation biased toward the originally pointed block type instead of drifting to an unrelated short cluster
- [ ] `break that block` preserves both pointed location and pointed material through local continuation from the last verified break as well as broader retarget

## 2026-03-16 non-danger deictic continuity additions
- [ ] `거기 블록 하나 캐` keeps retargeting near the pointed spot even if the exact pointed block disappears without a danger-triggered resume
- [ ] `앞에 있는 블록 하나 깨` keeps the pointed block type on interrupted retarget even when the retarget path was not marked as danger-resume
- [ ] `break that block` preserves both pointed location and pointed material through generic retarget after non-danger interruption

## 2026-03-16 deictic anchor-material memory final-pass additions
- [ ] `癲꾧퀗???㏓뎨???怨?繞???嚥▲굥猷?癲?` keeps the first remembered pointed block type even if the live anchor later becomes a different block
- [ ] `??嚥▲꺆諭?????덉툗 ??怨?繞???嚥▲굥猷?嚥?` uses later live anchor state only to fill an empty memory, not to replace an already remembered pointed material
- [ ] `break that block` finishes retarget scoring with the original remembered material instead of a newer live anchor material

## 2026-03-16 deictic anchor-material memory refresh additions
- [ ] `濾곌쑨?쀧뵳???곕?餓???濡る룎 嶺?` still keeps the originally pointed block type when the anchor block could not be read on the first tick but becomes readable before retarget
- [ ] `??濡ロ뱺 ???덈츎 ??곕?餓???濡る룎 濚?` backfills pointed material from the later live anchor state instead of staying blank for the whole interrupted task
- [ ] `break that block` keeps the first remembered pointed material even if the live anchor block changes to a different block later in the same task

## 2026-03-16 deictic anchor-material memory additions
- [ ] `椰꾧퀗由??됰뗀以???롪돌 筌?` keeps the originally pointed block type even if that exact pointed block is already gone before retarget
- [ ] `??롫퓠 ??덈뮉 ?됰뗀以???롪돌 繹?` keeps the same pointed material after danger interruption even when the live anchor block cannot be read anymore
- [ ] `break that block` preserves pointed material from remembered anchor identity instead of depending only on the current anchor block state

## 2026-03-16 deictic material retention final-pass additions
- [ ] `嫄곌린 釉붾줉 ?섎굹 罹?` keeps preferring the pointed block type even on the first anchored retarget after danger skips the exact anchor
- [ ] `?욎뿉 ?덈뒗 釉붾줉 ?섎굹 源?` keeps the same pointed material through saved resume/frontier as well as later fallback
- [ ] `break that block` preserves both pointed location and pointed block type through anchored retarget, resume/frontier, and generic fallback after danger interruption

## 2026-03-15 block-count progress additions
- [ ] `돌 3개 캐` progresses and stops by broken stone blocks instead of carried cobblestone count
- [ ] `철광석 두 개 캐` progresses and stops by broken iron ore count instead of carried raw iron count
- [ ] `레드스톤 두 개 캐` progresses and stops by broken redstone ore count instead of redstone dust count

## 2026-03-15 multi-drop ore additions
- [ ] `레드스톤 두 개 캐` stops after 2 redstone ores instead of after the first dust drop spike
- [ ] `레드스톤 세 개 캐` keeps counting ore blocks rather than raw redstone dust
- [ ] `청금석 두 개 캐` stops after 2 lapis ores instead of item-count completion

## 2026-03-15 requested-count stop additions
- [ ] `돌 3개 캐` stops at 3 instead of selecting a fourth block while cobblestone pickup is still pending
- [ ] `철광석 두 개 캐` stops at 2 instead of overshooting because ore drop pickup lagged behind verified breaks
- [ ] `저 블록 세 개 깨` keeps bounded count plus deictic target while waiting for final pickup instead of over-digging

## 2026-03-15 interrupted bounded mining additions
- [ ] `돌 3개 캐` stops truthfully instead of hanging if danger interrupts after one verified break
- [ ] `철광석 두 개 캐` preserves verified progress even if ore drop pickup has not caught up yet
- [ ] `저 블록 세 개 깨` keeps bounded count plus deictic target when interruption forces a partial stop

## 2026-03-15 heuristic mining additions
- [ ] `돌 3개 캐` reaches `DIG_TERRAIN` even when the fallback interpreter handles the utterance
- [ ] `철광석 두 개 캐` keeps both explicit ore target and bounded count on the fallback path
- [ ] `저 블록 세 개 깨` keeps deictic target plus bounded count together through fallback -> dig runtime

## 2026-03-15 bounded mining additions
- [ ] `돌 3개 캐` keeps a requested count above 1 through completion or truthful stop
- [ ] `철광석 두 개 캐` no longer degrades to a single-block mining request
- [ ] `저 블록 세 개 깨` keeps both deictic anchor and bounded count together

# MANUAL TEST CHECKLIST

## 2026-03-16 deictic material retention additions
- [ ] `거기 블록 하나 캐` keeps preferring the pointed block type after danger skips the exact anchor
- [ ] `앞에 있는 블록 하나 깨` picks a safer same-material fallback near the pointed spot instead of arbitrary nearby terrain
- [ ] `break that block` preserves both pointed location and pointed block type on danger-interrupted fallback

## 2026-03-16 danger-safe deictic locality additions
- [ ] `거기 블록 하나 캐` keeps retargeting around the pointed location after danger skips the exact anchor
- [ ] `앞에 있는 철광석 하나 캐` prefers safer alternatives near the same deictic spot instead of arbitrary safe terrain near the companion
- [ ] `저 레드스톤 두 개 캐` preserves deictic locality through saved resume/frontier as well as generic fallback after danger interruption

## 2026-03-16 danger-safe deictic anchor additions
- [ ] `거기 블록 하나 캐` does not reacquire a danger-facing anchor target after a danger pause once resume context exists
- [ ] `앞에 있는 철광석 하나 캐` keeps deictic anchor bias for fresh targeting but skips the same anchored branch on interrupted danger resume
- [ ] `저 레드스톤 두 개 캐` does not let anchor reuse bypass the nearby-danger guard even if the interrupted task briefly lost its target/evidence state before retargeting

## 2026-03-16 danger-safe bounded resume additions
- [ ] `돌 3개 캐` does not immediately resume into the same danger-facing vein branch after a danger pause
- [ ] `철광석 2개 캐` skips a saved continuation that would move the companion back toward the nearby threat
- [ ] `레드스톤 2개 캐` resumes only on a non-danger-biased continuation and does not slip into the risky branch through adjacent/cluster or generic fallback

## 기본
- [ ] 게임 실행 가능
- [ ] 월드 진입 가능
- [ ] companion 호출 가능
- [ ] current slice 지시가 한국어로 정상 인식됨
- [ ] 성공 시 truthful success 문구가 나옴
- [ ] 실패 시 truthful failure 문구가 나옴

## current slice 확인
- [ ] current slice 1회 수동 실행
- [ ] 중간 멈춤/루프 없음
- [ ] 완료/실패 이유가 실제 행동과 맞음
- [ ] 플레이어가 눈으로 체감 가능한 변화가 있음

## 이상 징후
- [ ] stuck
- [ ] 거짓 완료 보고
- [ ] 말과 행동 불일치
- [ ] 도구/재료 없는데도 성공 주장
## 2026-03-15 tool-tier truthfulness additions
- [ ] `흑요석 하나 캐` fails truthfully with a weak pickaxe instead of starting an impossible dig
- [ ] `울고 있는 흑요석 하나 캐` only starts after a diamond-tier pickaxe is equipped
- [ ] `다이아 블록 하나 캐` auto-equips an iron-or-better pickaxe from inventory before mining
## 2026-03-15 intermediate tool-tier truthfulness additions
- [ ] `철광석 하나 캐` only starts after a stone-or-better pickaxe is equipped
- [ ] `구리광석 하나 캐` fails truthfully with a wooden/golden pickaxe and upgrades to stone when available
- [ ] `금광석 하나 캐` auto-equips an iron-or-better pickaxe from inventory before mining
## 2026-03-15 preferred-vs-required tool additions
- [ ] `흙 하나 캐` continues without a shovel instead of aborting early
- [ ] `모래 하나 캐` continues without a shovel instead of failing on preferred-tool logic
- [ ] `여기 평탄화해` reaches actual target selection without a shovel requirement
## 2026-03-15 target-state tool-equip additions
- [ ] `흙 하나 캐` keeps the current hand item until a real target is selected
- [ ] `모래 하나 캐` does not force a shovel equip before target selection
- [ ] `여기 평탄화해` reaches target selection before any optional shovel swap
## 2026-03-15 tool-aware target additions
- [ ] `철광석 하나 캐` skips impossible nearby iron targets instead of selecting and failing immediately
- [ ] `금광석 하나 캐` prefers a mineable gold target when only some nearby targets match the available tool tier
- [ ] `다이아 블록 하나 캐` does not latch onto an impossible target when no qualifying pickaxe exists
## 2026-03-15 area-dig tool-aware target additions
- [ ] `여기 3x3 파` clears reachable blocks in the footprint before an impossible block stops the task
- [ ] `여기 평탄화해` prefers hand-breakable or tool-reachable terrain inside mixed nearby ground instead of false-starting on an impossible block
- [ ] `dig 7x7 area here` keeps making area progress while any reachable block remains in the requested footprint
## 2026-03-15 area-dig impossible-remainder additions
- [ ] `여기 3x3 파` stops immediately with partial verified progress once only stronger-tool remainder blocks are left
- [ ] `여기 평탄화해` does not lock onto one last impossible block before reporting a partial mixed-footprint result
- [ ] `dig 7x7 area here` reports a truthful partial finish when reachable cells are exhausted and only tool-blocked remainder cells remain
## 2026-03-15 area-dig blocked-cooldown additions
- [ ] `여기 3x3 파` does not abandon the whole footprint during blocked-cell cooldown if digging can continue after reopen
- [ ] `여기 평탄화해` waits through temporary blocked terrain before reporting no-target failure
- [ ] `dig 7x7 area here` keeps the area task alive long enough for blocked cells to reopen instead of timing out at the old generic search threshold
## 2026-03-15 area-dig footprint-scaled blocked patience additions
- [ ] `여기 3x3 파` uses a shorter blocked reopen patience than a wide `7x7` footprint
- [ ] `여기 평탄화해` still waits through blocked-cell reopen without borrowing the full wide-footprint delay
- [ ] `dig 7x7 area here` waits longer than small footprints before abandoning blocked cells that may reopen
## 2026-03-15 reopened area-column retry additions
- [ ] `여기 3x3 파` visibly returns to a blocked cell after reopen instead of leaving that column behind
- [ ] `여기 평탄화해` re-enters reopened columns through the actual area work queue
- [ ] `dig 7x7 area here` retries reopened blocked columns instead of only drifting toward them by score
## 2026-03-15 pending area-frontier retry additions
- [ ] `여기 3x3 파` keeps a temporarily blocked frontier column queued until it can retry
- [ ] `여기 평탄화해` does not silently drop a blocked frontier column out of the pending area queue
- [ ] `dig 7x7 area here` visibly retries reopened frontier cells through the pending area path, not only the slower worklist path
## 2026-03-15 reopened frontier retry-priority additions
- [ ] `여기 3x3 파` returns to a reopened frontier column before older pending frontier work
- [ ] `여기 평탄화해` moves a reopened blocked cell to the front of pending retry instead of leaving it buried in queue
- [ ] `dig 7x7 area here` visibly favors just-reopened frontier cells over stale pending columns
## 2026-03-15 pending frontier saturation additions
- [ ] `여기 3x3 파` keeps a newly discovered frontier column even when the pending area queue is full
- [ ] `여기 평탄화해` does not drop fresh frontier work while stale pending columns remain queued
- [ ] `dig 7x7 area here` keeps expanding through new frontier cells under queue saturation instead of circling only older pending work
## 2026-03-15 reopened frontier active-column additions
- [ ] `여기 3x3 파` returns to a reopened frontier cell before unrelated active-column work finishes
- [ ] `여기 평탄화해` lets a reopened blocked cell interrupt stale active-column commitment
- [ ] `dig 7x7 area here` visibly prioritizes reopened frontier retry over continuing an older active area column
## 2026-03-15 reopened worklist retry additions
- [ ] `여기 3x3 파` revisits a reopened area column ahead of stale worklist entries
- [ ] `여기 평탄화해` pushes reopened column retry to the front of the worklist path
- [ ] `dig 7x7 area here` keeps reopened worklist retry immediate even after pending-frontier urgency has passed
## 2026-03-15 area-column progress resume additions
- [ ] `?�기 3x3 ??` resumes downward in an already-opened column before jumping back to shallower exposed blocks
- [ ] `?�기 ?�탄?�해` keeps vertical cut continuity when the same area column is retried after partial progress
- [ ] `dig 7x7 area here` continues below the deepest verified block in a retried column before any shallow fallback
## 2026-03-15 worklist progress priority additions
- [ ] `dig 3x3 area here` keeps an already-progressed column ahead of a fresh queued column when area selection falls through the worklist
- [ ] `flatten here` does not drift sideways to untouched columns while a deeper progressed column is still available on the worklist path
- [ ] `dig 7x7 area here` keeps worklist-driven retries focused on the most-progressed available column before exploring fresher queued columns
## 2026-03-15 pending progress priority additions
- [ ] `dig 3x3 area here` keeps an already-progressed pending column ahead of a fresher pending column when area retry comes back through the frontier path
- [ ] `flatten here` does not drift sideways to untouched pending columns while a deeper progressed pending column is still available
- [ ] `dig 7x7 area here` keeps pending-frontier retries focused on the most-progressed available column before exploring fresher pending columns
## 2026-03-15 active-column progress preemption additions
- [ ] `dig 3x3 area here` lets a fresher active column yield when a deeper queued cut is available
- [ ] `flatten here` does not stay glued to a fresher active column while a more-progressed queued column remains available
- [ ] `dig 7x7 area here` swings back to the deeper queued cut before draining a weaker active-column commitment
## 2026-03-15 broad-scan progress preemption additions
- [ ] `dig 3x3 area here` lets broad full-scan fallback return to a deeper progressed column instead of a fresher nearby one
- [ ] `flatten here` does not lose continuity to a slightly closer fresh column when queue-driven paths are empty
- [ ] `dig 7x7 area here` keeps the broad fallback focused on the deeper progressed cut before exploring fresher nearby columns
## 2026-03-15 broad-scan reachability guard additions
- [ ] `dig 3x3 area here` keeps a reachable fresh column ahead of a deeper but impossible broad-fallback column
- [ ] `flatten here` does not snap to a deeper tool-blocked column while a reachable fresh column still exists in the footprint
- [ ] `dig 7x7 area here` preserves deeper-cut continuity only when it does not override reachable mixed-footprint clearing
## 2026-03-15 active-column attemptability guard additions
- [ ] `dig 3x3 area here` keeps a reachable active column ahead of a deeper but impossible queued column
- [ ] `flatten here` does not abandon a reachable active cut for a deeper queued column that is not currently mineable
- [ ] `dig 7x7 area here` only yields active-column commitment when the deeper queued cut is still actually attemptable
## 2026-03-15 reopened-pending scan breadth additions
- [ ] `dig 3x3 area here` lets a reopened pending column matter even when a stale pending entry is still at queue head
- [ ] `flatten here` does not wait for stale non-reopened pending entries to drain before retrying a reopened pending cut
- [ ] `dig 7x7 area here` keeps reopened pending retry breadth wide enough to preempt stale queue order
## 2026-03-15 reopened-pending selection priority additions
- [ ] `dig 3x3 area here` retries the exact reopened pending column instead of a different pending column
- [ ] `flatten here` does not degrade reopened-pending retry into a generic pending-column choice
- [ ] `dig 7x7 area here` keeps reopened pending urgency attached to the specific reopened cut that triggered it


## 2026-03-15 reopened-worklist selection priority additions
- [ ] `dig 3x3 area here` retries the exact reopened worklist column instead of a different progressed worklist column
- [ ] `flatten here` does not degrade reopened-worklist retry into a generic progressed-column choice
- [ ] `dig 7x7 area here` keeps reopened worklist urgency attached to the specific reopened cut that triggered it


## 2026-03-15 reopened-worklist active-column preemption additions
- [ ] `dig 3x3 area here` lets the reopened worklist column interrupt a different active column instead of waiting behind it
- [ ] `flatten here` does not stay glued to stale active-column work after the reopened worklist cut becomes available again
- [ ] `dig 7x7 area here` gives reopened worklist urgency enough priority to break stale active-column commitment


## 2026-03-15 reopened-worklist displaced-active retention additions
- [ ] `dig 3x3 area here` returns to the reopened worklist cut without losing the interrupted active cut from later retry
- [ ] `flatten here` keeps the stale active cut queued after reopened-worklist interruption instead of dropping it entirely
- [ ] `dig 7x7 area here` preserves both reopened-worklist immediacy and displaced-active continuity in the same run


## 2026-03-15 exhausted-active clear after reopened-worklist additions
- [ ] `dig 3x3 area here` keeps interrupted active continuity without reviving an already exhausted active cut
- [ ] `flatten here` does not recycle a finished active column after reopened-worklist interruption wins
- [ ] `dig 7x7 area here` preserves reopened-worklist continuity while keeping exhausted columns cleared out of later retry


## 2026-03-15 active-release retry vs exhaustion additions
- [ ] `dig 3x3 area here` keeps blocked or yielded active continuity without reviving exhausted active work
- [ ] `flatten here` leaves retry-worthy active cuts queued but clears exhausted cuts after reopened-worklist interruption
- [ ] `dig 7x7 area here` preserves both reopened-worklist continuity and exhausted-cut cleanup in the same run

## 2026-03-15 active-yield fallback restore additions
- [ ] `dig 3x3 area here` restores the yielded active cut if deeper queued replacement fails to produce a real target
- [ ] `flatten here` does not drift away after speculative active-column yield when queued replacement disappears
- [ ] `dig 7x7 area here` keeps the current valid cut instead of falling through to weaker fallback selection when queued progress does not materialize

## 2026-03-15 active-yield exact queued-progress routing additions
- [ ] `dig 3x3 area here` yields to the same deeper queued cut that won the progress comparison
- [ ] `flatten here` does not clear an active cut for one deeper queued column and then drift to another queued column
- [ ] `dig 7x7 area here` keeps exact queued-progress takeover attached to the real pending/worklist source that triggered active yield

## 2026-03-15 active-yield exact-source no-drift guard additions
- [ ] `dig 3x3 area here` either hands off to the exact deeper queued cut or restores active continuity instead of drifting to another queued column
- [ ] `flatten here` does not switch to a different queued cut after the exact yielded source disappears
- [ ] `dig 7x7 area here` keeps same-pass yielded-source routing attached to the exact takeover cut without generic queue drift

## 2026-03-15 active-yield unresolved exact-source retention additions
- [ ] `dig 3x3 area here` keeps an unresolved exact yielded source queued for later retry instead of losing it
- [ ] `flatten here` does not mark the exact yielded source finished just because that source could not be taken on the current pass
- [ ] `dig 7x7 area here` preserves the same deeper takeover cut in queue state when exact yielded-source handoff is deferred

## 2026-03-15 active-yield unresolved exact-source frontload additions
- [ ] `dig 3x3 area here` keeps a deferred exact yielded source at the front of later retry
- [ ] `flatten here` does not preserve the right deferred cut only to let older queued work run first
- [ ] `dig 7x7 area here` keeps the same deferred exact takeover cut both alive and high-priority for retry

## 2026-03-15 active-yield stale worklist preemption guard additions
- [ ] `dig 3x3 area here` does not yield toward a deeper stale completed worklist cut
- [ ] `flatten here` keeps the current valid cut when only stale completed worklist progress looks deeper
- [ ] `dig 7x7 area here` ignores stale completed worklist entries during active-yield takeover decisions

## 2026-03-15 blocked-active retry frontload additions
- [ ] `dig 3x3 area here` brings a blocked current cut back ahead of stale queued work when retry opens
- [ ] `flatten here` does not bury a temporarily blocked active cut at the tail of retry
- [ ] `dig 7x7 area here` keeps blocked active continuity both alive and high-priority for the next retry

## 2026-03-15 blocked-active pending-frontier frontload additions
- [ ] `dig 3x3 area here` brings a blocked current cut back ahead of stale pending frontier work
- [ ] `flatten here` does not let stale frontier work outrun a temporarily blocked active cut once retry opens
- [ ] `dig 7x7 area here` keeps blocked active continuity ahead of both stale frontier and stale worklist work

## 2026-03-15 blocked-active exact retry priority additions
- [ ] `dig 3x3 area here` brings a blocked current cut back ahead of stale progressed columns because its exact retry key wins selection
- [ ] `flatten here` does not let deeper generic queued work outrank a temporarily blocked current cut once retry opens
- [ ] `dig 7x7 area here` keeps blocked active continuity as an exact retry target instead of only a front-loaded queue hint

## 2026-03-15 blocked-active stale-retry release additions
- [ ] `dig 3x3 area here` falls back to generic progressed queue work once a blocked current cut no longer has any real retry target
- [ ] `flatten here` does not keep pending/worklist trapped behind a dead blocked-current exact retry key
- [ ] `dig 7x7 area here` clears stale blocked-active retry state without dropping exact-yielded-source retention semantics

## 2026-03-15 blocked-retry miss queue retention additions
- [ ] `dig 3x3 area here` keeps a stale blocked current cut available for later queue continuity after exact retry priority clears
- [ ] `flatten here` does not silently complete or drop the blocked current-cut column when exact retry miss falls back to generic queue work
- [ ] `dig 7x7 area here` preserves deferred exact-yielded-source frontload while keeping blocked-retry misses as ordinary queued continuity

## 2026-03-16 blocked-retry pending demotion additions
- [ ] `dig 3x3 area here` keeps a stale blocked current cut on the worklist without leaving it in pending-frontier precedence after exact retry priority clears
- [ ] `flatten here` does not let an old blocked current cut jump right back to the generic pending-first path once stale exact priority is released
- [ ] `dig 7x7 area here` preserves blocked-retry miss queue retention while demoting pending-frontier precedence for the stale cut

## 2026-03-16 blocked-retry worklist demotion additions
- [ ] `dig 3x3 area here` lets generic progressed queue work continue before a stale blocked current cut once exact retry priority is gone
- [ ] `flatten here` keeps the old blocked cut queued for later continuity without leaving it at worklist head
- [ ] `dig 7x7 area here` resumes ordinary progressed area work before the stale blocked cut while still revisiting that cut later if it becomes relevant again

## 2026-03-16 completed blocked-retry cleanup additions
- [ ] `dig 3x3 area here` does not revisit an already exhausted blocked current cut after stale retry priority clears
- [ ] `flatten here` removes a finished old blocked cut instead of reviving it as ordinary later continuity
- [ ] `dig 7x7 area here` keeps progressing on remaining queued area work without one extra pass on a completed blocked column

## 2026-03-16 area-dig completion without drop blocking additions
- [ ] `dig 3x3 area here` finishes once the requested footprint is cleared instead of waiting on optional dropped items
- [ ] `flatten here` completes from verified terrain removal even if dirt drops were not recovered
- [ ] `dig 7x7 area here` does not sit in an await-pickup finish loop after the area is already cleared

## 2026-03-16 area-dig completion timing additions
- [ ] `dig 3x3 area here` ends immediately after the final verified footprint removal instead of taking one extra optional pickup step
- [ ] `flatten here` does not start a last dropped-item recovery move after the area is already complete
- [ ] `dig 7x7 area here` emits completion timing from verified footprint finish rather than one more optional pickup detour

## 2026-03-16 area-dig no optional recovery queue additions
- [ ] `dig 3x3 area here` leaves no leftover optional drop-recovery queue state after the footprint is complete
- [ ] `flatten here` does not feed one more pickup or danger branch from optional recovery after completion
- [ ] `dig 7x7 area here` finishes cleanly without leftover optional recovery work once the requested area is already done

## 2026-03-16 bounded completion after requested carried count additions
- [ ] `돌 3개 캐` stops once 3 carried units are already satisfied instead of continuing through extra pending recovery
- [ ] `철광석 2개 캐` finishes cleanly once the requested carried amount is already met
- [ ] `레드스톤 2개 캐` does not keep pending recovery alive after requested carried count is already satisfied by recovered drops

## 2026-03-16 bounded danger bypass after requested carried count additions
- [ ] `돌 3개 캐` does not get paused or aborted for danger solely because stale pending recovery remains after count completion
- [ ] `철광석 2개 캐` finishes without one more danger pause caused only by stale recovery state
- [ ] `레드스톤 2개 캐` does not treat inventory-satisfied pending recovery as active danger-sensitive work

## 2026-03-16 bounded recovery queue cleanup after requested carried count additions
- [ ] `돌 3개 캐` leaves no stale pending recovery queue state once the requested carried count is already met
- [ ] `철광석 2개 캐` clears leftover pending recovery queue state after count completion
- [ ] `레드스톤 2개 캐` does not carry dead recovery work past the truthful completion point
## 2026-03-16 exact mined-drop ore-target additions
- [ ] `mine redstone ore near player` counts carried `redstone` progress without letting `redstone_block` satisfy ore mining early
- [ ] `mine lapis ore near player` keeps `lapis_lazuli` as the mining progress/stop item instead of letting `lapis_block` satisfy the request early
- [ ] `mine iron ore near player` keeps `raw_iron` as the mined-drop target instead of treating broad `iron` inventory forms as already collected ore progress
## 2026-03-16 bounded origin-drop chase additions
- [ ] `mine coal ore near player` still reacquires coal near the original break point after short drift, but stops remote origin chase once the bounded resume window is already over
- [ ] `mine iron ore near player` keeps raw iron pickup tied to the break origin without turning late origin sensing into unlimited long-distance pursuit
- [ ] `dig glowstone near player` still sees glowstone dust near the original break point after short drift while respecting the same bounded remote-chase window as other mining recovery

## 2026-03-16 origin-anchored pending-drop sensing additions
- [ ] `mine coal ore near player` still reacquires coal drops near the original break point after the companion briefly moves outside the old local 4-block scan
- [ ] `mine iron ore near player` still sees raw iron drops near the original break origin instead of treating them as lost just because the companion drifted during recovery
- [ ] `dig glowstone near player` still reacquires glowstone dust near the break origin even if the companion is not already standing inside the old local scan bubble

## 2026-03-16 exact mined-drop drop-verification additions
- [ ] `mine redstone ore near player` keeps pending recovery and drop verification on `redstone` without letting `redstone_block` count as the mined drop
- [ ] `mine lapis ore near player` keeps pending recovery and truthful stop on `lapis_lazuli` without letting `lapis_block` satisfy the mined-drop check
- [ ] `mine iron ore near player` keeps drop verification on `raw_iron` without treating `iron_ingot` as if it were the recovered mined drop
## 2026-03-16 cohort-first pending-queue focus additions
- [ ] `mine coal ore near player` does not let one newly arrived isolated weak coal drop steal queue-trim focus away from the strongest nearby local recovery cohort
- [ ] `mine iron ore near player` keeps the strongest connected local raw-iron recovery cohort as the trimming focus instead of the newest isolated weak pending drop
- [ ] `dig glowstone near player` keeps local connected glowstone-dust recovery as the overflow-trim focus instead of a later isolated weak pending entry

## 2026-03-16 cluster-bounds queue retention additions
- [ ] `mine coal ore near player` keeps edge-adjacent local coal recovery alive through queue overflow even after a merged cluster's representative origin has shifted inward
- [ ] `mine iron ore near player` keeps edge-adjacent local raw-iron recovery alive through queue overflow by cluster bounds rather than only origin distance
- [ ] `dig glowstone near player` keeps edge-adjacent local glowstone-dust recovery alive through queue overflow even when the cluster's representative origin is no longer at the active edge

## 2026-03-16 value-aware pending-drop queue trimming additions
- [ ] `mine coal ore near player` drops weak or distant coal pending recovery before it evicts nearby burst-mining local pickup work when the pending queue overflows
- [ ] `mine iron ore near player` keeps nearby raw-iron burst recovery alive through queue overflow instead of blindly evicting it by age
- [ ] `dig glowstone near player` keeps higher-unit glowstone-dust pending recovery alive through queue overflow before weaker distant pickup work

## 2026-03-16 edge-extending pending-drop cluster additions
- [ ] `mine coal ore near player` keeps one local coal pending-recovery cluster alive through short-vein edge extensions instead of fragmenting when the next break is only adjacent to the cluster edge
- [ ] `mine iron ore near player` keeps one local raw-iron pending-recovery cluster alive through edge-adjacent vein extension instead of splitting back into two clusters
- [ ] `dig glowstone near player` keeps one local glowstone-dust pending-recovery cluster alive through short burst edge extensions instead of fragmenting after the representative origin shifts inward

## 2026-03-16 bridged pending-drop cluster merge additions
- [ ] `mine coal ore near player` collapses two nearby coal pending-recovery clusters into one local cluster when a connecting break appears between them
- [ ] `mine iron ore near player` collapses two nearby raw-iron pending-recovery clusters into one local cluster when a bridge drop links them
- [ ] `dig glowstone near player` collapses two nearby glowstone-dust pending-recovery clusters into one local cluster instead of leaving them fragmented

## 2026-03-16 burst pending-drop cluster retention additions
- [ ] `mine coal ore near player` keeps several adjacent coal drops on one local pending-recovery cluster instead of dropping older nearby pickup work when burst mining fills the queue
- [ ] `mine iron ore near player` keeps adjacent raw-iron drops on one local pending-recovery cluster instead of spending one queue slot per nearby break
- [ ] `dig glowstone near player` keeps adjacent glowstone-dust pickup work merged into one local cluster so short burst mining does not evict earlier nearby recovery entries

## 2026-03-16 origin-drop candidate priority additions
- [ ] `mine coal ore near player` prefers the matching coal drop closest to the original broken ore when several same-origin coal pickup candidates exist
- [ ] `mine iron ore near player` prefers the raw-iron drop closest to the original broken ore when several same-origin iron pickup candidates exist
- [ ] `dig glowstone near player` prefers the glowstone-dust pickup candidate closest to the original broken block when several same-origin candidates exist
