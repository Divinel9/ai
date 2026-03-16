## 2026-03-16 mining cluster-strength pending-drop recovery selection blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify mining utterances where a stronger nearby merged drop cluster should beat a slightly closer weak singleton recovery:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`

## 2026-03-16 mining cluster-bounds pending-drop recovery selection blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify mining utterances where pending recovery should follow the strongest nearby merged drop cluster instead of the oldest queue head or a stale representative origin:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`

## 2026-03-16 mining exact mined-drop inventory blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify ore/dust mining utterances that should count only exact mined-drop items instead of compressed or processed variants:
  - `mine redstone ore near player`
  - `mine lapis ore near player`
  - `mine coal ore near player`

## 2026-03-16 mining multi-drop pending-recovery resume blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify multi-drop block utterances that should keep resume-pickup alive longer when one queue entry still represents several missing drop units:
  - `dig glowstone near player`
  - `dig sea lantern near player`
  - `break that glowing block`

## 2026-03-16 mining multi-drop pending-recovery blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify multi-drop block utterances that should keep pending recovery and stale retry on four-unit drop accounting for one broken source block:
  - `dig glowstone near player`
  - `dig sea lantern near player`
  - `break that glowing block`

## 2026-03-16 mining multi-drop requested-count inventory blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify item-target mining utterances that should keep pending recovery and truthful stop on ore-equivalent count instead of raw drop count for multi-drop ores:
  - `??ㅻ뱶?ㅽ넠 2媛?罹?
  - `泥?툑?깆꽍 2媛?罹?
  - `? 鍮④컮 寃?2媛?罹?

## 2026-03-16 mining bounded inventory outstanding-retry stale-recovery blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify item-target count mining utterances that should keep stale pickup recovery retry on the same bounded inventory criterion after the last counted block was already consumed but the final requested item is still missing:
  - `??釉뚰돦 3??嶺?
  - `嶺뚳퐣伊???2??嶺?
  - `?リ섣??β돦裕????덇퐨 2??嶺?

## 2026-03-16 mining bounded inventory outstanding-retry danger blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify item-target count mining utterances that should keep bounded replacement-target retry alive longer under nearby danger after requested block-count progress is already satisfied but the final requested item is still missing:
  - `??브퉪 3揶?筌?
  - `筌ｌ쥒???2揶?筌?
  - `疫꼲嚥≪뮇???쎈꽑 2揶?筌?

## 2026-03-16 mining bounded inventory outstanding-retry blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify item-target count mining utterances that should keep replacement-target search alive longer after requested block-count progress is already satisfied but the requested final item is still missing:
  - `?앺깂 3媛?罹?
  - `泥좉킅??2媛?罹?
  - `湲濡쒖슦?ㅽ넠 2媛?罹?

## 2026-03-16 mining bounded inventory-count search-confirmation blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify item-target mining utterances that should keep next-target acquisition alive equally through quiet no-target gaps and nearby-danger pauses after partial counted progress:
  - `석탄 3개 캐`
  - `철광석 2개 캐`
  - `글로우스톤 2개 캐`

## 2026-03-16 mining bounded inventory-count danger blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify item-target mining utterances that should stay paused longer under nearby danger after partial counted progress instead of aborting on the old shorter bounded-mining danger timer:
  - `석탄 3개 캐`
  - `철광석 2개 캐`
  - `글로우스톤 2개 캐`

## 2026-03-16 mining bounded inventory-count search blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify item-target mining utterances that should keep next-target search alive longer after partial counted progress instead of timing out on the old normal single-target search limit:
  - `석탄 3개 캐`
  - `철광석 2개 캐`
  - `글로우스톤 2개 캐`

## 2026-03-16 mining initial inventory-search exhaustion blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify item-target mining utterances that should keep first-target search alive longer than the old normal single-target no-target timeout while danger or unsafe search still blocks the first lock:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`

## 2026-03-16 mining initial inventory-search danger-patience blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify item-target mining utterances that should stay paused longer under nearby danger during first-target acquisition instead of aborting on the old short single-target timer:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`

## 2026-03-16 mining initial inventory-search danger blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify item-target mining utterances that should enter nearby-danger pause even before the first source block is locked:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`

## 2026-03-16 mining outstanding-inventory danger-gap blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify item-target mining utterances that should stay in retrying danger-pause handling even while replacement-target search temporarily has no current target after the first source block was already consumed:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`

## 2026-03-16 mining outstanding-inventory danger-retry blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify item-target mining utterances that should keep replacement-target retry alive longer even when nearby danger interrupts after verified removal already happened and the requested item is still missing:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`

## 2026-03-16 mining outstanding-inventory retry-patience blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify item-target mining utterances that should keep replacement-target search alive longer after verified removal when the requested item is still missing:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`

## 2026-03-16 mining lost-drop retry completion-gate blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify item-target mining utterances that should keep retry search open across ticks after stale pending recovery clears, instead of completing from verified-removal progress alone:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`

## 2026-03-16 mining lost-drop retry truthfulness blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify item-target mining utterances that should fail truthfully, not succeed, when the first drop is lost and no replacement target remains after retry search:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`

## 2026-03-16 mining lost-drop retry blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify item-target mining utterances that should reacquire another equivalent block after the first drop is lost or unrecoverable instead of failing on stale pickup recovery:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`

## 2026-03-16 mining non-danger deictic exact-anchor blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify deictic mining utterances that should recover the original exact pointed block when interrupted retarget resumes through preferred resume, retained frontier, or short local continuation:
  - `거기 블록 하나 캐`
  - `앞에 있는 블록 하나 깨`
  - `break that block`

## 2026-03-16 mining non-danger deictic local-continuation blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify deictic mining utterances that should keep pointed location and pointed block type even when interrupted retarget resumes through adjacent-vein or nearby-cluster continuation instead of the broader fallback chain:
  - `거기 블록 하나 캐`
  - `앞에 있는 블록 하나 깨`
  - `break that block`

## 2026-03-16 mining non-danger deictic continuity blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify deictic mining utterances that should keep pointed location and pointed block type on interrupted retarget even without a danger-resume flag:
  - `거기 블록 하나 캐`
  - `앞에 있는 블록 하나 깨`
  - `break that block`

## 2026-03-16 mining deictic anchor-material memory final-pass blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify deictic mining utterances that should keep the first remembered pointed material even if the live anchor later changes to a different block:
  - `癲꾧퀗???㏓뎨???怨?繞???嚥▲굥猷?癲?`
  - `??嚥▲꺆諭?????덉툗 ??怨?繞???嚥▲굥猷?嚥?`
  - `break that block`

## 2026-03-16 mining deictic anchor-material memory refresh blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify deictic mining utterances that should preserve pointed material even when the live anchor block is unreadable on the first tick but becomes readable later during the same task:
  - `濾곌쑨?쀧뵳???곕?餓???濡る룎 嶺?`
  - `??濡ロ뱺 ???덈츎 ??곕?餓???濡る룎 濚?`
  - `break that block`

## 2026-03-16 mining deictic anchor-material memory blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify deictic mining utterances that should preserve pointed material even after the exact pointed block is gone before danger-interrupted retargeting:
  - `椰꾧퀗由??됰뗀以???롪돌 筌?`
  - `??롫퓠 ??덈뮉 ?됰뗀以???롪돌 繹?`
  - `break that block`

## 2026-03-16 mining deictic-material-retention final-pass blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify deictic mining utterances that should preserve pointed block material through anchored retarget, saved resume/frontier, and generic fallback after danger interruption:
  - `嫄곌린 釉붾줉 ?섎굹 罹?`
  - `?욎뿉 ?덈뒗 釉붾줉 ?섎굹 源?`
  - `break that block`

## 2026-03-16 mining deictic-material-retention blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify generic deictic mining utterances that should preserve pointed block material after danger-interrupted fallback:
  - `거기 블록 하나 캐`
  - `앞에 있는 블록 하나 깨`
  - `break that block`

## 2026-03-16 mining danger-safe deictic-locality blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify deictic mining utterances that should stay near the pointed location after danger-interrupted fallback:
  - `거기 블록 하나 캐`
  - `앞에 있는 철광석 하나 캐`
  - `저 레드스톤 두 개 캐`
  - especially that saved resume/frontier and generic fallback all beat unrelated companion-local terrain

## 2026-03-16 mining danger-safe deictic-anchor blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify deictic mining utterances that should not reacquire a danger-facing anchor target after interruption:
  - `거기 블록 하나 캐`
  - `앞에 있는 철광석 하나 캐`
  - `저 레드스톤 두 개 캐`
  - especially when interruption happens after target lock and the task briefly loses target/evidence state before the next retarget

## 2026-03-16 mining danger-safe bounded resume blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify bounded mining utterances that should not resume into a danger-facing saved, local, or generic fallback continuation:
  - `돌 3개 캐`
  - `철광석 2개 캐`
  - `레드스톤 2개 캐`

## 2026-03-15 mining block-count-progress blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify block-count utterances that should stop by broken-block count:
  - `돌 3개 캐`
  - `철광석 두 개 캐`
  - `레드스톤 두 개 캐`

## 2026-03-15 mining multi-drop-ore blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify multi-drop ore utterances that should stop by ore count:
  - `레드스톤 두 개 캐`
  - `레드스톤 세 개 캐`
  - `청금석 두 개 캐`

## 2026-03-15 mining requested-count-stop blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify bounded mining utterances that should stop at the requested count without over-digging:
  - `돌 3개 캐`
  - `철광석 두 개 캐`
  - `저 블록 세 개 깨`

## 2026-03-15 mining interrupted-bounded blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify bounded mining utterances that get interrupted after partial verified removal:
  - `돌 3개 캐`
  - `철광석 두 개 캐`
  - `저 블록 세 개 깨`

## 2026-03-15 mining fallback-routing blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify heuristic-fallback mining utterances that now route into `DIG_TERRAIN`:
  - `돌 3개 캐`
  - `철광석 두 개 캐`
  - `저 블록 세 개 깨`

## 2026-03-15 mining bounded-count blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify bounded utterances that now recover count from original text:
  - `돌 3개 캐`
  - `철광석 두 개 캐`
  - `저 블록 세 개 깨`

# BLOCKER

## 현재 외부 blocker
- `runClient` 기반 visible verification 은 여전히 로컬 GUI 세션에서 직접 확인해야 합니다.
- API 키 / 음성 공급자 / 로컬 오디오 장치 설정은 각 장비 환경 의존입니다.
- wrapper 가 빠진 clone 이 있으면 먼저 `scripts/Bootstrap-GradleWrapper.ps1` 로 복구해야 합니다.

## 운영상 주의
- 공유 폴더는 source sync 용도가 아닙니다.
- ACL 이 심한 위치의 저장소는 `repo-local .gradle-home` 과 별도 worktree/clone 을 사용하세요.
## 2026-03-15 mining tool-tier blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify high-tier utterances that should respect pickaxe tier:
  - `흑요석 하나 캐`
  - `울고 있는 흑요석 하나 캐`
  - `다이아 블록 하나 캐`
## 2026-03-15 mining intermediate-tool-tier blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify intermediate mineral utterances that should respect stone-tier and iron-tier pickaxe requirements:
  - `철광석 하나 캐`
  - `구리광석 하나 캐`
  - `금광석 하나 캐`
## 2026-03-15 mining preferred-required-tool blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify hand-breakable terrain utterances that should not require a shovel:
  - `흙 하나 캐`
  - `모래 하나 캐`
  - `여기 평탄화해`
## 2026-03-15 mining target-state-tool-equip blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify hand-breakable terrain utterances that should not force an early shovel equip:
  - `흙 하나 캐`
  - `모래 하나 캐`
  - `여기 평탄화해`
## 2026-03-15 mining tool-aware-target blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify mixed mineral areas where impossible targets should be skipped:
  - `철광석 하나 캐`
  - `금광석 하나 캐`
  - `다이아 블록 하나 캐`
## 2026-03-15 mining area-dig tool-aware target blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify mixed area footprints where reachable blocks should be cleared first:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
## 2026-03-15 mining area-dig impossible-remainder blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify mixed area footprints where only stronger-tool remainder blocks are left:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
## 2026-03-15 mining area-dig blocked-cooldown blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify temporarily blocked area cells that should reopen before the task gives up:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
## 2026-03-15 mining area-dig footprint-scaled blocked patience blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that wider footprints wait longer than small ones when blocked cells can still reopen:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
## 2026-03-15 mining reopened area-column retry blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that reopened blocked columns are actually retried:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
## 0k. mining manual verify for pending area-frontier retry retention
- why it is still important:
  - the desktop mining lane now preserves area-dig tool-aware target selection, impossible-remainder partial stop, blocked-cell patience, reopened-column requeue, and pending-frontier retry retention, but the gate is still open until blocked frontier cells are manually verified in the real client.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` keep blocked frontier columns queued and visibly retry them after reopen.
## 0l. mining manual verify for reopened frontier retry priority
- why it is still important:
  - the desktop mining lane now preserves pending-frontier retry retention as well as reopened-frontier priority, but the gate is still open until a real client shows that reopened blocked cells jump to the front of retry instead of merely staying somewhere in queue.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` visibly return to a reopened frontier cell ahead of older pending area work.
## 0m. mining manual verify for pending frontier saturation retention
- why it is still important:
  - the desktop mining lane now preserves reopened-frontier priority, but the gate is still open until a real client shows that ordinary fresh frontier cells are not dropped when the pending area queue is full.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` keep fresh frontier cells alive even when pending area retry is saturated.
## 0n. mining manual verify for reopened frontier active-column preemption
- why it is still important:
  - the desktop mining lane now preserves reopened-frontier queue priority and saturation retention, but the gate is still open until a real client shows that reopened frontier cells actually interrupt stale active-column work.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` visibly return to a reopened frontier cell before finishing unrelated active area-column work.
## 0o. mining manual verify for reopened worklist retry priority
- why it is still important:
  - the desktop mining lane now preserves pending-frontier retry priority and active-column preemption, but the gate is still open until a real client shows that reopened area columns also front-load the worklist path.
- category:
  - external-blocked
- next concrete step:
  - run `.\gradlew.bat runClient` in a local GUI session and verify `여기 3x3 파`, `여기 평탄화해`, and `dig 7x7 area here` revisit reopened columns ahead of stale worklist entries when retry falls through the area worklist path.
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

## 2026-03-15 mining reopened-worklist-selection-priority blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that the exact reopened worklist column is the one that gets retried:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`


## 2026-03-15 mining reopened-worklist-active-column-preemption blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that the exact reopened worklist column interrupts stale active-column work:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`


## 2026-03-15 mining reopened-worklist-displaced-active-retention blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that reopened worklist retry keeps the interrupted active column queued for later retry:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`


## 2026-03-15 mining exhausted-active-clear-after-reopened-worklist blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that exhausted active cuts do not recycle after reopened worklist interruption:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`


## 2026-03-15 mining active-release-retry-vs-exhaustion blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that retry-worthy active cuts stay queued while exhausted cuts clear cleanly:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`

## 2026-03-15 mining active-yield fallback restore blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that a yielded active column is restored if queued replacement does not materialize:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`

## 2026-03-15 mining active-yield exact queued-progress routing blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that active yield switches to the exact deeper queued column that triggered it:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`

## 2026-03-15 mining active-yield exact-source no-drift guard blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that active yield does not drift to another queued column when the exact yielded source disappears:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`

## 2026-03-15 mining active-yield unresolved exact-source retention blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that an unresolved exact yielded source stays queued for later retry:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`

## 2026-03-15 mining active-yield unresolved exact-source frontload blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that a deferred exact yielded source stays ahead of older queued work:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`

## 2026-03-15 mining active-yield stale worklist preemption guard blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that stale completed worklist cuts do not trigger active yield:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`

## 2026-03-15 mining blocked-active retry frontload blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that a blocked active cut regains priority ahead of stale queued work:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`

## 2026-03-15 mining blocked-active pending-frontier frontload blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that a blocked current cut regains priority over stale pending frontier work:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`

## 2026-03-15 mining blocked-active exact retry priority blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that a blocked current cut regains exact retry priority over stale progressed columns:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`

## 2026-03-15 mining blocked-active stale-retry release blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that stale blocked current-cut retry state releases into generic progressed queue fallback:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`

## 2026-03-15 mining blocked-retry miss queue retention blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that a stale blocked current-cut retry miss clears exact priority without dropping the underlying queued column:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`

## 2026-03-16 mining blocked-retry pending demotion blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify that stale blocked current-cut retry misses lose pending-frontier precedence while remaining on the worklist:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`

## 2026-03-16 mining blocked-retry worklist demotion blocker
- `runClient` manual verification is still the active blocker for desktop mining rotation.
- The next visible pass should verify area-dig utterances where a stale blocked current cut should remain queued but should no longer keep worklist-head precedence once exact retry priority and pending-frontier precedence are gone:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`

## 2026-03-16 mining completed blocked-retry cleanup blocker
- Deferred manual client verification remains pending for desktop mining continuity.
- The later visible pass should verify area-dig utterances where an already exhausted blocked current cut should be cleaned out instead of being revived after stale retry priority clears:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`

## 2026-03-16 mining area-dig completion blocker
- Deferred manual client verification remains pending for desktop mining completion behavior.
- The later visible pass should verify area-dig utterances where verified footprint removal should finish even if optional drop recovery entries still exist:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`

## 2026-03-16 mining area-dig completion timing blocker
- Deferred manual client verification remains pending for desktop mining completion timing.
- The later visible pass should verify area-dig utterances where final verified footprint completion should end immediately instead of taking one extra optional pickup detour:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`

## 2026-03-16 mining area-dig optional recovery queue blocker
- Deferred manual client verification remains pending for desktop mining completion cleanup.
- The later visible pass should verify area-dig utterances where no optional drop-recovery queue state remains once the requested footprint is already complete:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`

## 2026-03-16 mining bounded completion blocker
- Deferred manual client verification remains pending for desktop bounded mining completion.
- The later visible pass should verify bounded mining utterances where requested carried count should finish cleanly without extra pending recovery:
  - `돌 3개 캐`
  - `철광석 2개 캐`
  - `레드스톤 2개 캐`

## 2026-03-16 mining bounded danger bypass blocker
- Deferred manual client verification remains pending for desktop bounded mining completion safety handling.
- The later visible pass should verify bounded mining utterances where stale pending recovery does not trigger danger pause/abort after requested carried count is already satisfied:
  - `돌 3개 캐`
  - `철광석 2개 캐`
  - `레드스톤 2개 캐`

## 2026-03-16 mining bounded recovery queue cleanup blocker
- Deferred manual client verification remains pending for desktop bounded mining completion cleanup.
- The later visible pass should verify bounded mining utterances where stale pending recovery queue state disappears once requested carried count is already satisfied:
  - `돌 3개 캐`
  - `철광석 2개 캐`
  - `레드스톤 2개 캐`
## 2026-03-16 mining exact mined-drop ore-target blocker
- Deferred manual client verification remains pending for desktop ore mining progress identity.
- The later visible pass should verify ore mining utterances where exact mined-drop ids stay authoritative for progress and truthful stop instead of broad processed/compressed inventory aliases:
  - `mine redstone ore near player`
  - `mine lapis ore near player`
  - `mine iron ore near player`
## 2026-03-16 mining bounded origin-drop chase blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify mining utterances where pending pickup should still reacquire drops near the original break point after short drift, but should not keep chasing those origin drops once the bounded resume window is already over:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`

## 2026-03-16 mining origin-anchored pending-drop sensing blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify mining utterances where pending pickup should still see drops near the original break point even after the companion drifts outside the old local scan bubble:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`

## 2026-03-16 mining exact mined-drop drop-verification blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify ore mining utterances where drop verification and pending recovery must stay on exact mined-drop ids instead of broad processed/compressed inventory aliases:
  - `mine redstone ore near player`
  - `mine lapis ore near player`
  - `mine iron ore near player`
## 2026-03-16 mining cohort-first pending-queue focus blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify queue-overflow mining utterances where one newly arrived isolated weak drop should not steal trimming focus away from the strongest connected local recovery cohort:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`

## 2026-03-16 mining cluster-bounds queue retention blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify queue-overflow mining utterances where edge-adjacent local recovery should stay alive even after a merged pending-drop cluster's representative origin has shifted inward:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`

## 2026-03-16 mining value-aware pending-drop queue trimming blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify queue-overflow mining utterances where weak or distant pending recovery should be dropped before nearby burst recovery or higher-unit multi-drop pickup work:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`

## 2026-03-16 mining edge-extending pending-drop cluster bounds blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify burst-mining utterances where short-vein edge breaks should keep extending one local pending-drop cluster instead of fragmenting back into separate pickup work:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`

## 2026-03-16 mining bridged pending-drop cluster merge blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify burst-mining utterances where a new connecting break should collapse two nearby pending-drop clusters into one local pickup cluster:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`

## 2026-03-16 mining burst pending-drop cluster retention blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify burst-mining utterances that should keep nearby repeated drops on one local recovery cluster instead of losing earlier local pickup work when the pending queue fills:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`

## 2026-03-16 mining origin-drop candidate priority blocker
- deferred manual client verification is still pending for desktop mining.
- The next visible pass should verify origin-anchored pending-drop pickup utterances that should prefer the matching drop closest to the original break point when several same-origin candidates exist:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
