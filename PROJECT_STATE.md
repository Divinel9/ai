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
- `DigController` now searches, prioritizes, and resumes pending-drop recovery from full merged-cluster bounds instead of queue-head representative-origin order.
- Player-visible effect:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
  now keep pickup recovery attached to the strongest nearby merged drop cluster instead of drifting toward an older head-of-queue entry or a stale representative origin.
- The remaining mining blocker for this session is deferred manual client verification of cluster-bounds pending-drop recovery selection. This new subtopic is on pass 1 and allows only one same-stage correction plus one final confirmation before it returns to broader review.

## 2026-03-16 Desktop Update: Mining Exact Mined-Drop Inventory Counting

- Desktop stayed on the mining family and moved to the next broader bottleneck after the multi-drop pending-recovery subtopic reached its three-pass limit.
- `DigController` now counts mining progress against exact mined-drop item ids instead of broad substring inventory targets.
- Player-visible effect:
  - `mine redstone ore near player`
  - `mine lapis ore near player`
  - `mine coal ore near player`
  now no longer let compressed or processed inventory forms like redstone blocks, lapis blocks, or coal blocks satisfy ore/dust mining requests too early.
- The remaining mining blocker for this session is deferred manual client verification of exact mined-drop inventory counting. This new subtopic is on pass 1 and allows only one same-stage correction plus one final confirmation before it returns to broader review.

## 2026-03-16 Desktop Update: Mining Multi-Drop Pending-Recovery Resume Weight

- Desktop stayed on the mining family and used the third/final confirmation pass on the multi-drop requested-count inventory normalization subtopic.
- `DigController` now extends pending-drop resume range when a single pending recovery still carries multi-drop remaining units, so one glowstone or sea-lantern break is no longer treated like a one-unit pickup return.
- Player-visible effect:
  - `dig glowstone near player`
  - `dig sea lantern near player`
  - `break that glowing block`
  now keep returning to the same dropped dust/crystal recovery more consistently instead of giving a four-unit pending recovery the same short return window as a one-item drop.
- The remaining mining blocker for this session is deferred manual client verification of multi-drop pending-recovery resume weighting. This subtopic has now reached its three automatic passes and should return to broader mining review unless new runtime evidence reopens it.

## 2026-03-16 Desktop Update: Mining Multi-Drop Pending-Recovery Unit Alignment

- Desktop stayed on the mining family and used the same-stage correction pass on the multi-drop requested-count inventory normalization subtopic.
- `DigController` now keeps raw requested-inventory counting unchanged for glowstone and sea lantern, but aligns their pending-drop recovery accounting to the same four-unit drop model already used by stale-retry logic.
- Player-visible effect:
  - `dig glowstone near player`
  - `dig sea lantern near player`
  - `break that glowing block`
  now keep pickup recovery and retry accounting tied to a whole multi-drop break instead of undercounting glowstone dust or prismarine crystals as if each source block only dropped one unit.
- The remaining mining blocker for this session is deferred manual client verification of multi-drop pending-recovery unit alignment. This subtopic is now on pass 2, so only one final confirmation pass remains before broader mining review resumes.

## 2026-03-16 Desktop Update: Mining Multi-Drop Requested-Count Inventory Normalization

- Desktop stayed on the mining family and moved to the next broader bottleneck after the bounded-inventory-outstanding-retry subtopic reached its three-pass limit.
- `DigController` now normalizes requested-inventory progress for multi-drop ores by ore-equivalent count instead of raw item count, so redstone and lapis inventory-satisfied checks stay aligned with requested block count.
- Player-visible effect:
  - `??ㅻ뱶?ㅽ넠 2媛?罹?
  - `泥?툑?깆꽍 2媛?罹?
  - `? 鍮④컮 寃?2媛?罹?
  now keep pending recovery and truthful stop tied to ore-block count instead of letting one multi-drop break look inventory-complete too early from raw dust/item count alone.
- The remaining mining blocker for this session is deferred manual client verification of multi-drop requested-count inventory normalization. This new subtopic is on pass 1 and allows only one same-stage correction plus one final confirmation before it returns to broader review.

## 2026-03-16 Desktop Update: Mining Bounded Inventory Outstanding-Retry Stale-Recovery Alignment

- Desktop stayed on the mining family and used the third/final confirmation pass on the bounded-inventory-outstanding-retry-search subtopic.
- `DigController` now routes stale pending-drop recovery retry checks through the same requested-inventory-amount criterion that the rest of bounded outstanding-retry already uses.
- Player-visible effect:
  - `??釉뚰돦 3??嶺?
  - `嶺뚳퐣伊???2??嶺?
  - `?リ섣??β돦裕????덇퐨 2??嶺?
  now keep the last missing-item retry on the same bounded inventory target instead of letting stale pickup recovery judge retry state from a mismatched counter when replacement search reopens.
- The remaining mining blocker for this session is deferred manual client verification of bounded inventory outstanding-retry timing. This subtopic has now reached its three automatic passes and should move back to broader mining review unless new runtime evidence reopens it.

## 2026-03-16 Desktop Update: Mining Bounded Inventory Outstanding-Retry Danger Patience

- Desktop stayed on the mining family and used the same-stage correction pass on the bounded-inventory-outstanding-retry-search subtopic.
- `DigController` now keeps bounded inventory-target mining on the same longer danger-pause path after requested block-count progress is already satisfied but the requested inventory amount is still missing.
- Player-visible effect:
  - `??브퉪 3揶?筌?
  - `筌ｌ쥒???2揶?筌?
  - `疫꼲嚥≪뮇???쎈꽑 2揶?筌?
  now stay alive longer under nearby danger as well as quiet no-target search after the last counted block was already consumed but the final requested item is still missing, instead of dropping back to the shorter single-target danger abort.
- The remaining mining blocker for this session is deferred manual client verification of bounded inventory outstanding-retry timing. This subtopic is now on pass 2, so only one final confirmation pass remains before it returns to broader review.

# PROJECT_STATE.md

## 2026-03-16 Desktop Update: Mining Bounded Inventory Outstanding-Retry Search

- Desktop stayed on the mining family and moved to the next broader bottleneck after the bounded-inventory-count-search-patience subtopic reached its three-pass limit.
- `DigController` now keeps bounded inventory-target mining on the longer search-exhaustion path even after verified requested block count is already reached but the requested inventory amount is still missing.
- Player-visible effect:
  - `?앺깂 3媛?罹?
  - `泥좉킅??2媛?罹?
  - `湲濡쒖슦?ㅽ넠 2媛?罹?
  now keep replacement-target search alive longer after the last counted block was already consumed but the final requested item is still missing, instead of falling back to the shorter single-target outstanding-retry timeout.
- The remaining mining blocker for this session is deferred manual client verification of bounded inventory outstanding-retry search timing. This new subtopic is on pass 1 and allows only one same-stage correction plus one final confirmation before it returns to broader review.

## 2026-03-16 Desktop Update: Mining Bounded Inventory-Count Search Confirmation

- Desktop stayed on the mining family and used the third/final confirmation pass on the bounded-inventory-count-search-patience subtopic.
- `DigController` now aligns quiet no-target search patience with nearby-danger pause patience for bounded inventory-target mining after partial counted progress, so next-target acquisition no longer times out sooner in calm gaps than under danger.
- Player-visible effect:
  - `석탄 3개 캐`
  - `철광석 2개 캐`
  - `글로우스톤 2개 캐`
  now keep next-target acquisition alive longer both in quiet no-target gaps and in nearby-danger pauses after partial counted progress, instead of expiring earlier in the quiet search path.
- The remaining mining blocker for this session is deferred manual client verification of bounded inventory-count search patience. This subtopic has now reached its three automatic passes and should move to deferred higher-level review unless new runtime evidence reopens it.

## 2026-03-16 Desktop Update: Mining Bounded Inventory-Count Danger Patience

- Desktop stayed on the mining family and used the same-stage correction pass on the bounded-inventory-count-search-patience subtopic.
- `DigController` now gives bounded inventory-target mining a longer danger-pause abort window once partial counted progress already exists but the requested count is still unfinished.
- Player-visible effect:
  - `석탄 3개 캐`
  - `철광석 2개 캐`
  - `글로우스톤 2개 캐`
  now stay paused longer under nearby danger after partial counted progress instead of falling back to the old shorter bounded-mining danger abort between already-counted blocks and the next target.
- The remaining mining blocker for this session is deferred manual client verification of bounded inventory-count search patience. This subtopic is now on pass 2, so only one final confirmation pass remains before it returns to broader review.

## 2026-03-16 Desktop Update: Mining Bounded Inventory-Count Search Patience

- Desktop stayed on the mining family and moved to the next broader bottleneck after the initial-danger-safe-inventory-acquisition subtopic reached its three-pass limit.
- `DigController` now extends no-target search patience for bounded inventory-target mining once verified partial progress already exists but the requested count is not yet complete.
- Player-visible effect:
  - `석탄 3개 캐`
  - `철광석 2개 캐`
  - `글로우스톤 2개 캐`
  now keep searching longer for the next valid target after partial progress instead of falling back to the normal 30-tick single-target timeout between counted blocks.
- The remaining mining blocker for this session is deferred manual client verification of bounded inventory-count search patience. This new subtopic is on pass 1 and only allows one same-stage correction plus one final confirmation before it moves back to broader review.

## 2026-03-16 Desktop Update: Mining Initial Danger-Safe Inventory Acquisition Search Confirmation

- Desktop stayed on the mining family and used the third/final confirmation pass on the initial-danger-safe-inventory-acquisition subtopic.
- `DigController` now extends initial inventory-target no-target search patience as well as danger-pause patience, so first-target item mining no longer drops back to the normal 30-tick search exhaustion while danger or unsafe targeting still prevents the first lock.
- Player-visible effect:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
  now keep initial target acquisition alive longer even when the first safe target is still not found, instead of aborting on the normal single-target search timeout before the first block is locked.
- The remaining mining blocker for this session is deferred manual client verification of initial danger-safe inventory acquisition. This subtopic has now reached its three automatic passes and should move to deferred higher-level review unless new runtime evidence reopens it.

## 2026-03-16 Desktop Update: Mining Initial Danger-Safe Inventory Acquisition Patience

- Desktop stayed on the mining family and used the same-stage correction pass on the initial-danger-safe-inventory-acquisition subtopic.
- `DigController` now gives initial inventory-target acquisition the same longer danger-pause patience as other active inventory mining states, so nearby danger no longer pushes first-target search through the old 40-tick single-target abort.
- Player-visible effect:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
  now keep the initial acquisition alive longer under nearby danger instead of aborting on the old short single-target danger timer before the first block is even locked.
- The remaining mining blocker for this session is deferred manual client verification of initial danger-safe inventory acquisition. This subtopic is now on pass 2, so only one final confirmation pass remains before it returns to broader review.

## 2026-03-16 Desktop Update: Mining Initial Danger-Safe Inventory Acquisition

- Desktop stayed on the mining family and moved to the next broader bottleneck after the outstanding-inventory-retry-patience subtopic reached its three-pass limit.
- `DigController` now treats inventory-target mining as active danger work even before the first block is locked, as long as the requested item is still outstanding.
- Player-visible effect:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
  now pause under nearby danger during initial target acquisition instead of behaving like idle search until the first `currentTarget` exists.
- The remaining mining blocker for this session is deferred manual client verification of initial danger-safe inventory acquisition. This new subtopic is on pass 1 and only allows one same-stage correction plus one final confirmation before it moves back to broader review.

## 2026-03-16 Desktop Update: Mining Outstanding-Inventory Danger Pause Confirmation

- Desktop stayed on the mining family and used the third/final confirmation pass on the outstanding-inventory-retry-patience subtopic.
- `DigController` now treats outstanding inventory retry as active work for danger pause as well, so replacement-target search that is still trying to recover a missing requested item does not bypass danger handling just because `currentTarget` is temporarily null.
- Player-visible effect:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
  now pause and resume as a retrying mining task under nearby danger, instead of acting like “no active work exists” during the replacement-search gap after the first drop was lost.
- The remaining mining blocker for this session is deferred manual client verification of outstanding-inventory retry patience. This subtopic has now reached its three automatic passes and should move to deferred higher-level review unless new runtime evidence reopens it.

## 2026-03-16 Desktop Update: Mining Outstanding-Inventory Danger Retry Patience

- Desktop stayed on the mining family and used the same-stage correction pass on the outstanding-inventory-retry-patience subtopic.
- `DigController` now extends danger-pause abort thresholds for single-target inventory mining when verified removal already happened but the requested item is still missing. That keeps replacement-target retry alive longer under nearby danger instead of falling back to the old 40-tick single-target abort.
- Player-visible effect:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
  now stay in retry mode longer even if danger briefly interrupts the post-loss replacement search, instead of giving up on the old single-target danger timer while the requested item is still outstanding.
- The remaining mining blocker for this session is deferred manual client verification of outstanding-inventory retry patience, plus at most one final confirmation pass only if another concrete leak appears inside this same subtopic.

## 2026-03-16 Desktop Update: Mining Outstanding-Inventory Retry Patience

- Desktop stayed on the mining family and moved to the next broader mining bottleneck after the lost-drop-retry subtopic reached its three-pass limit.
- `DigController` now gives inventory-target mining more search time when verified removal has already happened but the requested item is still missing. That keeps replacement-target retry open longer instead of hitting the normal 30-tick search exhaustion too early.
- Player-visible effect:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
  now keep searching longer for another valid target after a lost first drop, instead of giving up at the normal single-target search timeout while the requested item is still outstanding.
- The remaining mining blocker for this session is deferred manual client verification of outstanding-inventory retry patience, plus possible same-stage correction only if a new runtime edge appears inside this new subtopic.

## 2026-03-16 Desktop Update: Mining Lost-Drop Retry Completion Gate Confirmation

- Desktop stayed on the mining family and used the third/final confirmation pass on the lost-drop-retry-reacquisition subtopic.
- `DigController` no longer treats an empty pending-drop queue as completion for inventory-target mining. After stale recovery is discarded, completion now still requires the requested item result, so replacement-target mining can continue across ticks instead of being cut off by an old verified-removal shortcut.
- Player-visible effect:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
  now keep retrying another valid target after a lost first drop instead of silently flipping to success on the next tick just because one source block was already broken.
- The remaining mining blocker for this session is deferred manual client verification of lost-drop retry reacquisition. This subtopic has now reached its three automatic passes and should move to deferred higher-level review unless new runtime evidence reopens it.

## 2026-03-16 Desktop Update: Mining Lost-Drop Retry Truthful Completion

- Desktop stayed on the mining family and used the same-stage correction pass on the lost-drop-retry-reacquisition subtopic.
- `DigController` no longer auto-completes single-target inventory mining from verified block removal alone after stale drop recovery. If no replacement target remains and the requested item was never recovered, the task now stays on the failure path instead of being marked successful.
- Player-visible effect:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
  now stop claiming success just because one source block was broken. If the dropped item was lost and no replacement target exists, the result stays truthful instead of ending as a false success.
- The remaining mining blocker for this session is deferred manual client verification of lost-drop retry reacquisition, plus at most one final confirmation pass only if another concrete leak appears inside this same subtopic.

## 2026-03-16 Desktop Update: Mining Lost-Drop Retry Reacquisition

- Desktop stayed on the mining family and moved to the next broader mining bottleneck after the non-danger-deictic-continuity subtopic reached its three-pass limit.
- `DigController` no longer hard-fails immediately when pending drop recovery stalls for an inventory-target mining task. It now drops the stale recovery entry and reopens target search so the companion can satisfy the requested item count by mining another equivalent block.
- Player-visible effect:
  - `석탄 하나 캐`
  - `철광석 하나 캐`
  - `글로우스톤 하나 캐`
  now retry the same item goal by finding another valid target when the first dropped item cannot be recovered, instead of staying stuck in `await-pickup` and then failing immediately.
- The remaining mining blocker for this session is deferred manual client verification of lost-drop retry reacquisition, plus possible same-stage correction only if a new runtime edge appears inside this new subtopic.

## 2026-03-16 Desktop Update: Mining Non-Danger Deictic Continuity Exact Anchor Confirmation

- Desktop stayed on the mining family and used the third/final confirmation pass on the non-danger-deictic-continuity subtopic.
- `DigController` now gives exact pointed-anchor priority inside preferred resume, retained frontier, and local continuation scoring, so queued or resumed deictic continuation can pick the original exact block again when it becomes valid instead of settling for only “nearby same-material” alternatives.
- Player-visible effect:
  - `거기 블록 하나 캐`
  - `앞에 있는 블록 하나 깨`
  - `break that block`
  now return to the exact originally pointed block more consistently when that block becomes valid again through queued resume/frontier or local continuation, instead of merely staying somewhere near the pointed area.
- The remaining mining blocker for this session is deferred manual client verification of non-danger deictic continuity. This subtopic has now reached its three automatic passes and should move to deferred higher-level review unless new runtime evidence reopens it.

## 2026-03-16 Desktop Update: Mining Non-Danger Deictic Continuity Local Continuation

- Desktop stayed on the mining family and used the same-stage correction pass on the non-danger-deictic-continuity subtopic.
- `DigController` now keeps deictic anchor locality and pointed-material bias even when interrupted retarget falls into adjacent-vein or short-cluster continuation from `lastVerifiedDigPos`, instead of preserving that identity only on anchored/resume/frontier and broad generic fallback.
- Player-visible effect:
  - `거기 블록 하나 캐`
  - `앞에 있는 블록 하나 깨`
  - `break that block`
  now keep local continuation near the originally pointed spot and pointed block type when an interrupted deictic target disappears without a danger-resume flag, instead of drifting to whichever adjacent or cluster continuation is easiest from the last verified block.
- The remaining mining blocker for this session is deferred manual client verification of non-danger deictic continuity, plus at most one final confirmation pass only if another concrete leak appears inside this same subtopic.

## 2026-03-16 Desktop Update: Mining Deictic Anchor Identity Continuity

- Desktop stayed on the mining family and moved to the next broader mining bottleneck after the deictic-anchor-material-memory subtopic reached its three-pass limit.
- Generic deictic mining now preserves anchor identity not only for danger interruption but also for other interrupted retarget paths once anchor memory or resume context already exists.
- Player-visible effect:
  - `거기 블록 하나 캐`
  - `앞에 있는 블록 하나 깨`
  - `break that block`
  now keep searching around the originally pointed block type and pointed spot even when the exact deictic target disappears or gets interrupted without a danger-triggered resume flag.
- The remaining mining blocker for this session is deferred manual client verification of non-danger deictic retarget continuity, plus possible same-stage correction only if a new runtime edge appears inside this new subtopic.

## 2026-03-16 Desktop Update: Mining Deictic Anchor Material Memory Final Confirmation

- Desktop stayed on the mining family and used the third/final confirmation pass on the deictic-anchor-material-memory subtopic.
- Danger-interrupted deictic mining now resolves pointed material from the remembered anchor identity once that identity exists, so later live anchor changes no longer override the originally pointed block type during retarget scoring.
- Player-visible effect:
  - `癲꾧퀗???㏓뎨???怨?繞???嚥▲굥猷?癲?`
  - `??嚥▲꺆諭?????덉툗 ??怨?繞???嚥▲굥猷?嚥?`
  - `break that block`
  now keep the originally pointed block type through late-snapshot fill and later retargeting, instead of flipping to a newer live anchor material after that anchor position has already changed.
- The remaining mining blocker for this session is deferred manual client verification of remembered-anchor priority behavior. This subtopic has now reached its three automatic passes and should move to deferred higher-level review unless new runtime evidence reopens it.

## 2026-03-16 Desktop Update: Mining Deictic Anchor Material Memory Refresh

- Desktop stayed on the mining family and used the same-stage correction pass on the new deictic-anchor-material-memory subtopic.
- Danger-interrupted deictic mining now backfills remembered anchor material if the first task-start snapshot was blank, while still keeping the first real pointed material instead of overwriting it with later live anchor changes.
- Player-visible effect:
  - `濾곌쑨?쀧뵳???곕?餓???濡る룎 嶺?`
  - `??濡ロ뱺 ???덈츎 ??곕?餓???濡る룎 濚?`
  - `break that block`
  now keep preferring safer alternatives of the originally pointed block type even when the live anchor block was unreadable at task start and only becomes readable a tick later before danger-interrupted retargeting resumes.
- The remaining mining blocker for this session is deferred manual client verification of remembered-anchor late-snapshot behavior, plus at most one final confirmation pass only if another concrete leak appears inside this same subtopic.

## 2026-03-16 Desktop Update: Mining Deictic Anchor Material Memory

- Desktop stayed on the mining family and moved to the next broader mining bottleneck after the deictic-material-retention subtopic reached its three-pass limit.
- Danger-interrupted deictic mining now remembers the originally pointed block material for the whole task, so material retention survives even when the live anchor block turns into air or changes before retarget selection runs.
- Player-visible effect:
  - `椰꾧퀗由??됰뗀以???롪돌 筌?`
  - `??롫퓠 ??덈뮉 ?됰뗀以???롪돌 繹?`
  - `break that block`
  now keep preferring safer alternatives of the originally pointed block type even if the exact pointed block is gone by the time danger-interrupted retargeting resumes.
- The remaining mining blocker for this session is deferred manual client verification of deictic anchor-material memory behavior, plus possible same-stage correction only if a new runtime edge is later exposed there.

## 2026-03-16 Desktop Update: Mining Deictic Material Retention Anchored Retarget

- Desktop stayed on the mining family and used the third/final confirmation pass on the deictic-material-retention subtopic.
- Danger-interrupted deictic anchored retarget now also preserves the originally pointed block material, so same-material preference survives the first anchor-adjacent retarget step as well as saved resume/frontier and generic fallback.
- Player-visible effect:
  - `嫄곌린 釉붾줉 ?섎굹 罹?`
  - `?욎뿉 ?덈뒗 釉붾줉 ?섎굹 源?`
  - `break that block`
  now keep looking for a safer block of the same pointed type not only on broad fallback, but also on the earliest anchored retarget after danger interruption instead of drifting to any exposed block near the anchor.
- The remaining mining blocker for this session is deferred manual client verification of deictic material-retention behavior. This subtopic has now reached its three automatic passes and should move to deferred higher-level review unless new runtime evidence reopens it.

## 2026-03-16 Desktop Update: Mining Deictic Material Retention Fallback

- Desktop stayed on the mining family and moved to the next broader mining bottleneck after the danger-safe deictic-locality subtopic reached its three-pass limit.
- Generic deictic mining now preserves the originally pointed block material as a fallback preference when danger forces the exact anchor target to be skipped.
- Player-visible effect:
  - `거기 블록 하나 캐`
  - `앞에 있는 블록 하나 깨`
  - `break that block`
  now keep preferring safer alternatives of the same block type near the pointed location after danger interruption, instead of treating every nearby diggable block as equally good once the exact target is abandoned.
- The remaining mining blocker for this session is deferred manual client verification of deictic material-retention behavior, plus possible same-stage correction only if a new runtime edge is later exposed there.

## 2026-03-16 Desktop Update: Mining Danger-Safe Deictic Resume Reference Guard

- Desktop stayed on the mining family and used the third/final confirmation pass on the danger-safe deictic-locality subtopic.
- Danger-interrupted deictic resume/frontier selection now also uses the original terrain anchor as its scoring reference, so locality is preserved before generic fallback rather than only after it.
- Player-visible effect:
  - `거기 블록 하나 캐`
  - `앞에 있는 철광석 하나 캐`
  - `저 레드스톤 두 개 캐`
  now keep their post-danger retargeting centered on the pointed location through saved-resume/frontier choice as well, instead of only recovering locality once selection falls all the way through to generic fallback.
- The remaining mining blocker for this session is deferred manual client verification of danger-safe deictic locality behavior. This subtopic has now reached its three automatic passes and should move to deferred higher-level review unless new runtime evidence reopens it.

## 2026-03-16 Desktop Update: Mining Danger-Safe Deictic Locality Bias

- Desktop stayed on the mining family and used the same-stage correction pass on the new danger-safe deictic-locality subtopic.
- Danger-interrupted deictic fallback now gives a much stronger score bias to candidates near the original terrain anchor, so keeping the anchor as a search origin actually wins against companion-local generic targets.
- Player-visible effect:
  - `거기 블록 하나 캐`
  - `앞에 있는 철광석 하나 캐`
  - `저 레드스톤 두 개 캐`
  now hold to the pointed location more reliably after danger interruption. Safer alternatives near the original deictic spot beat arbitrary easy blocks near the companion instead of only being considered weakly.
- The remaining mining blocker for this session is deferred manual client verification of danger-safe deictic locality behavior, plus one final confirmation pass only if this same subtopic needs it later.

## 2026-03-16 Desktop Update: Mining Danger-Safe Deictic Locality Fallback

- Desktop stayed on the mining family and moved to the next broader mining bottleneck after the danger-safe deictic-anchor subtopic reached its three-pass limit.
- When danger-interrupted deictic mining must skip the unsafe exact anchor, generic fallback search now still uses the original terrain anchor as a search origin instead of forgetting the pointed location entirely.
- Player-visible effect:
  - `거기 블록 하나 캐`
  - `앞에 있는 철광석 하나 캐`
  - `저 레드스톤 두 개 캐`
  now stay focused around the location the player pointed at even after danger interrupts the exact anchored target. Instead of drifting to any safe nearby block around the companion, fallback search keeps looking for safer alternatives around the same deictic spot.
- The remaining mining blocker for this session is deferred manual client verification of danger-safe deictic locality behavior, plus possible same-stage correction only if a new runtime edge is later exposed there.

## 2026-03-16 Desktop Update: Mining Danger-Safe Deictic Interruption Memory Guard

- Desktop stayed on the mining family and used the third/final confirmation pass on the danger-safe deictic-anchor subtopic.
- Interrupted deictic mining now keeps a short-lived “danger interrupted anchor resume” context, so anchor and generic fallback guards still apply even after `currentTarget` and blocked-target evidence have been cleared inside the same task.
- Player-visible effect:
  - `거기 블록 하나 캐`
  - `앞에 있는 철광석 하나 캐`
  - `저 레드스톤 두 개 캐`
  now avoid reacquiring the same danger-facing anchored branch after a danger pause even if the task briefly loses its latched target/evidence before the next safe retarget. The danger-aware anchor guard stays active across that interruption gap.
- The remaining mining blocker for this session is deferred manual client verification of danger-safe deictic anchor behavior. This subtopic has now reached its three automatic passes and should move to deferred higher-level review unless new runtime evidence reopens it.

## 2026-03-16 Desktop Update: Mining Danger-Safe Deictic Resume Context Guard

- Desktop stayed on the mining family and used the same-stage correction pass on the new danger-safe deictic-anchor subtopic.
- Interrupted deictic mining now treats `currentTarget` / blocked-target evidence as real resume context even before a verified break has happened, so the anchor path no longer waits for `lastVerifiedDigPos` before applying the nearby-danger guard.
- Player-visible effect:
  - `거기 블록 하나 캐`
  - `앞에 있는 철광석 하나 캐`
  - `저 레드스톤 두 개 캐`
  now keep the deictic anchor from snapping back toward danger even when interruption happened before the first verified removal. If the target had already been latched or blocked, the resumed anchor path still honors the safety rule.
- The remaining mining blocker for this session is deferred manual client verification of danger-safe deictic anchor behavior, plus one final confirmation pass only if this same subtopic needs it later.

## 2026-03-16 Desktop Update: Mining Danger-Safe Deictic Anchor Guard

- Desktop stayed on the mining family and moved to the next broader mining bottleneck after the danger-safe bounded-resume subtopic reached its three-pass limit.
- Danger-interrupted deictic/anchored mining no longer lets the anchor path bypass the same danger guard. If resuming through the saved terrain anchor would move the companion back toward a nearby threat, that anchored candidate now gets skipped.
- Player-visible effect:
  - `거기 블록 하나 캐`
  - `앞에 있는 철광석 하나 캐`
  - `저 레드스톤 두 개 캐`
  now avoid snapping straight back to a danger-facing anchored target after a danger pause. Fresh deictic mining still keeps exact anchor bias, but interrupted anchor resume no longer ignores nearby danger context.
- The remaining mining blocker for this session is deferred manual client verification of danger-safe deictic anchor behavior, plus possible same-stage correction only if a new runtime edge is later exposed there.

## 2026-03-16 Desktop Update: Mining Danger-Safe Generic Fallback Guard

- Desktop stayed on the mining family and used the third/final confirmation pass on the danger-safe bounded-resume topic.
- Danger-interrupted single-target mining now extends the same hard guard into generic exposed-target fallback after saved resume, frontier, adjacent-vein, and nearby-cluster continuation are all skipped.
- Player-visible effect:
  - `돌 3개 캐`
  - `철광석 2개 캐`
  - `레드스톤 2개 캐`
  now avoid re-entering the same danger-facing mining branch even through the broad generic fallback search right after a danger pause. The controller keeps the first post-danger target off candidates that would move the companion closer to the nearby threat.
- The remaining mining blocker for this session is deferred manual client verification of danger-safe bounded-mining resume behavior. This subtopic has now reached its three automatic passes and should move to deferred higher-level review unless new runtime evidence reopens it.

## 2026-03-16 Desktop Update: Mining Danger-Safe Resume Continuation Guard

- Desktop stayed on the mining family and used the same-stage correction pass on the new danger-safe bounded-resume topic.
- Danger-interrupted single-target mining now extends the same hard guard into adjacent-vein and nearby-cluster continuation search, not just saved resume/frontier reuse.
- Player-visible effect:
  - `돌 3개 캐`
  - `철광석 2개 캐`
  - `레드스톤 2개 캐`
  now avoid sliding right back into a nearby danger-facing continuation even when saved resume/frontier candidates are skipped. The immediate adjacent/cluster fallback also stays off continuations that move the companion closer to the nearby threat.
- The remaining mining blocker for this session is deferred manual client verification of danger-safe bounded-mining resume behavior, plus one final confirmation pass only if this same subtopic needs it later.

## 2026-03-16 Desktop Update: Mining Danger-Safe Resume Guard

- Desktop stayed on the mining family and moved to the next broader bottleneck after bounded mining completion hit its three-pass limit.
- Danger-interrupted single-target mining no longer saves or consumes a resume/frontier candidate that would move the companion back toward the nearby danger axis while also getting closer to that danger source.
- Player-visible effect:
  - `돌 3개 캐`
  - `철광석 2개 캐`
  - `레드스톤 2개 캐`
  now avoid snapping back into the same danger-facing vein continuation right after a danger pause. If the saved continuation would pull the companion closer to danger, it gets skipped instead of being reused as the immediate resume target.
- The remaining mining blocker for this session is deferred manual client verification of danger-safe bounded-mining resume behavior, plus possible same-subtopic correction only if a new runtime edge is later exposed there.

## 2026-03-16 Desktop Update: Mining Inventory-Satisfied Recovery Queue Cleanup

- Desktop stayed on the mining family again and used the third/final confirmation pass on the bounded mining completion topic after requested carried count is already satisfied.
- Explicit inventory-target mining now immediately clears stale pending recovery queue state once the requested carried amount is already met. That removes the last leftover completion-state residue after bounded mining is already truthfully done.
- Player-visible effect:
  - `돌 3개 캐`
  - `철광석 2개 캐`
  - `레드스톤 2개 캐`
  now finish with no leftover pending recovery queue state after the requested carried count is already satisfied, instead of carrying dead recovery work into the end of the task.
- The remaining mining blocker for this session is deferred manual client verification of bounded mining completion behavior, plus later higher-level mining review after this bounded-mining subtopic's three automatic passes.

## 2026-03-16 Desktop Update: Mining Inventory-Satisfied Danger Bypass

- Desktop stayed on the mining family again and used the same-stage correction pass on bounded mining completion after requested carried count is already satisfied.
- Explicit inventory-target mining no longer lets stale pending recovery keep the task in danger pause/abort handling once the requested carried amount is already met. Pending recovery only remains danger-relevant while it still affects truthful completion.
- Player-visible effect:
  - `돌 3개 캐`
  - `철광석 2개 캐`
  - `레드스톤 2개 캐`
  no longer get dragged into danger pause/abort because of leftover pending recovery after the requested carried count is already satisfied.
- The remaining mining blocker for this session is deferred manual client verification of bounded mining completion behavior, plus later higher-level mining review after this new subtopic.

## 2026-03-16 Desktop Update: Mining Inventory-Satisfied Recovery Bypass

- Desktop stayed on the mining family again and moved to the next broader mining bottleneck after finishing the three-pass area-dig completion subtopic.
- Explicit inventory-target mining no longer keeps blocking completion or queueing new pending drop recovery once the requested carried-item amount is already satisfied. The controller now distinguishes “still need pickup to satisfy the request” from “already have enough items; extra recovery is optional”.
- Player-visible effect:
  - `돌 3개 캐`
  - `철광석 2개 캐`
  - `레드스톤 2개 캐`
  no longer stay in pickup/recovery flow after the requested carried amount is already met, even if extra mined drops or stale pending recovery state still exist.
- The remaining mining blocker for this session is deferred manual client verification of bounded mining completion behavior, plus later higher-level mining review after this new subtopic.

## 2026-03-16 Desktop Update: Mining Area-Dig Optional Drop-Recovery Queue Guard

- Desktop stayed on the mining family again and used the third/final confirmation pass on the same broader area-dig completion topic.
- Area dig and flatten no longer enqueue optional pending drop recovery at all for tasks that do not require carried item recovery. That removes the last leftover pickup/danger side path after verified footprint completion.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now finish as verified footprint-clearing tasks instead of also leaving behind optional drop-recovery queue state that could trigger one more pickup or danger-handling detour.
- The remaining mining blocker for this session is deferred manual client verification of area-dig completion behavior, plus later higher-level mining review after this subtopic's three automatic passes.

## 2026-03-16 Desktop Update: Mining Area-Dig Completion Before Optional Pickup

- Desktop stayed on the mining family again and used the second pass on the same broader area-dig completion topic.
- Area dig and flatten now check verified completion before processing optional pending drop recovery on the next tick, and they also skip the immediate pickup detour after the final verified removal if the footprint is already complete.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now finish immediately from verified footprint completion instead of first stepping into one more optional drop-recovery move or `await-pickup` style detour after the area is already done.
- The remaining mining blocker for this session is deferred manual client verification of area-dig completion timing, plus any runtime edge exposed later there.

## 2026-03-16 Desktop Update: Mining Area-Dig Drop-Recovery Completion Guard

- Desktop stayed on the mining family again and moved to the next broader bottleneck inside area dig completion rather than going deeper into the same blocked-retry loop.
- Area dig and flatten no longer stay artificially incomplete just because pending drop recovery entries still exist for tasks that do not depend on carrying a specific mined item. Verified area removal can now finish those tasks without waiting indefinitely on optional drop pickup.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  no longer get stuck in an `await-pickup` style finish path when the footprint is already cleared and the task only needed verified terrain removal, not recovered carried items.
- The remaining mining blocker for this session is deferred manual client verification of area-dig completion behavior, plus any runtime edge exposed later there.

## 2026-03-16 Desktop Update: Mining Completed Blocked-Retry Revival Guard

- Desktop stayed on the mining family again and resumed the same area-dig continuity slice.
- Area dig no longer revives an already completed blocked-current retry column when stale exact retry priority is demoted. If that blocked cut is already exhausted, pending/worklist cleanup still happens, but the controller now refuses to requeue it as ordinary later continuity.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now stop revisiting an already exhausted blocked cut after stale retry priority clears. Ordinary queued work can continue without a finished old column being resurrected for one more pass.
- The remaining mining blocker for this session is deferred manual client verification of blocked-retry cleanup behavior, plus any runtime edge exposed later there.

## 2026-03-16 Desktop Update: Mining Blocked Retry Miss Worklist Demotion

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig no longer lets a stale blocked-current retry miss keep worklist-head precedence after exact retry priority and pending-frontier precedence have already been cleared. The old blocked cut now remains as ordinary queued continuity at the tail of worklist instead of reclaiming first ordinary retry just because it was front-loaded earlier.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now let generic progressed queue work resume before the old blocked current cut once that cut has already lost exact retry priority and pending-frontier precedence, while still preserving that blocked cut for later continuity.
- The remaining mining blocker is no longer blocked-retry miss retaining worklist-head precedence after stale exact priority clears. It is manual `runClient` validation for blocked-retry worklist demotion plus any runtime edge exposed there.

## 2026-03-16 Desktop Update: Mining Blocked Retry Miss Pending Demotion

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig no longer leaves a stale blocked-current retry miss in the high-priority pending frontier after exact retry priority clears. The old blocked cut now degrades into ordinary worklist continuity instead of immediately regaining pending-first precedence on the next generic queue pass.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now let generic progressed queue work resume without the old blocked current cut being re-elevated just because it still sat in `pendingAreaColumns` after exact retry priority was dropped.
- The remaining mining blocker is no longer blocked-retry miss keeping pending-frontier precedence after stale exact priority clears. It is manual `runClient` validation for blocked-retry pending demotion plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Blocked Retry Miss Queue Retention

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig no longer drops or completes a blocked-current retry column just because its exact retry miss is stale for one selection pass. When blocked-active exact retry priority fails to produce a real target, that column now degrades into ordinary queued continuity instead of falling out of pending/worklist state.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now keep the old blocked current cut available as ordinary queue work after its exact retry miss clears, instead of losing that cut entirely while generic progressed work resumes.
- The remaining mining blocker is no longer blocked-retry miss dropping the underlying queue work. It is manual `runClient` validation for blocked-retry miss queue retention plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Blocked Active Stale Retry Fallback Release

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig no longer lets a stale blocked-active exact retry key keep pending/worklist selection stuck in prioritize-only mode after that current cut has no real takeover target anymore. Blocked active continuity still gets exact retry priority first, but same-pass generic queue fallback now reopens once that exact retry miss is proven stale.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now stop getting dragged by a stale blocked current-cut retry key after that cut is exhausted or otherwise unavailable, so generic progressed queue work can resume in the same pass instead of waiting behind dead retry state.
- The remaining mining blocker is no longer stale blocked-active exact retry state starving generic queue fallback. It is manual `runClient` validation for blocked-active stale-retry release plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Blocked Active Exact Retry Priority

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig no longer relies only on queue front-load to preserve a blocked current cut. Blocked active continuity now carries an exact retry key through pending/worklist selection, so generic progressed-column heuristics cannot outrank that current cut before it gets its retry chance.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now let a temporarily blocked current cut regain exact retry priority instead of merely sitting near the front of queue while deeper progressed columns can still beat it on selection heuristics.
- The remaining mining blocker is no longer blocked-active continuity depending only on queue frontload. It is manual `runClient` validation for blocked-active exact retry priority plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Blocked Active Pending-Frontier Frontload

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig no longer front-loads a blocked active cut only on the worklist path while leaving pending frontier priority behind. Blocked active continuity now returns to the front of both retry structures.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now bring a temporarily blocked current cut back ahead of stale pending frontier work as well as stale worklist work once retry becomes possible.
- The remaining mining blocker is no longer blocked-active frontload limited to worklist only. It is manual `runClient` validation for blocked-active pending-frontier priority plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Blocked Active Retry Frontload

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig no longer keeps a temporarily blocked active cut alive only to bury it at the worklist tail. Blocked active continuity now requeues to the front so the same cut gets the first retry chance after the block clears.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now return to a temporarily blocked current cut sooner instead of preserving it somewhere in queue while stale work takes over first.
- The remaining mining blocker is no longer blocked-active demotion to retry tail. It is manual `runClient` validation for blocked-active frontloaded retry plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Active-Yield Stale Worklist Preemption Guard

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig no longer lets active yield target a deeper worklist cut that the controller already considers completed/stale. Active-yield source scanning now matches real worklist eligibility instead of trusting stale completed entries.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now avoid yielding a valid active cut toward stale completed worklist columns that could never actually take over, which reduces fake handoff and restore churn around deeper queued cuts.
- The remaining mining blocker is no longer stale completed worklist preemption during active yield. It is manual `runClient` validation for stale-worklist guard behavior plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Active-Yield Unresolved Exact-Source Frontload

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig no longer keeps an unresolved exact yielded source alive only to bury it behind older queued work. When the exact yielded source is retained for retry, it now stays front-loaded so the next retry still prefers that same cut.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now keep the deferred exact takeover cut near the front of retry instead of preserving it in queue state but letting stale queued work jump ahead first.
- The remaining mining blocker is no longer buried retry priority after unresolved exact-source retention. It is manual `runClient` validation for front-loaded exact-source retry plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Active-Yield Unresolved Exact-Source Retention

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig no longer loses the exact yielded queued source from pending/worklist state just because that source was unresolved for one selection pass. Unresolved exact yielded sources now stay queued for later retry instead of being dropped or marked completed immediately.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now preserve the same deeper queued takeover cut for later retry when that exact source cannot be taken immediately, instead of falling back and silently forgetting it.
- The remaining mining blocker is no longer unresolved exact-source state loss after active yield. It is manual `runClient` validation for exact-source retention plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Active-Yield Exact-Source No-Drift Guard

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig no longer clears a valid active column for one exact deeper queued cut and then drifts to some other queued column in the same pass if that exact source disappears. Exact yielded-source routing is now guarded against same-pass generic queue fallback.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now either hand off to the exact deeper queued cut that triggered the yield or fall back to the preserved active continuity, instead of switching to an unrelated queued column.
- The remaining mining blocker is no longer same-pass queued drift after exact yielded-source loss. It is manual `runClient` validation for no-drift exact-source handoff plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Active-Yield Exact Queued-Progress Routing

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig no longer yields a valid active column based on one deeper queued cut and then drift to some different queued column. Active-yield routing now keeps the exact pending/worklist source that actually triggered the yield.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now yield toward the actual deeper queued cut that won the progress comparison, instead of clearing the active cut and then resuming on an unrelated queued column with weaker continuity.
- The remaining mining blocker is no longer generic queued replacement after active yield. It is manual `runClient` validation for exact queued-progress routing after yield plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Active-Yield Fallback Restore

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig no longer drops a still-valid active column just because queued-progress preemption looked promising for one tick. Yielded active work now restores immediately if the queued replacement path does not actually produce a new target.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now keep cutting the current valid column when deeper queued progress fails to materialize, instead of briefly yielding and then drifting into unrelated fallback selection or no-target behavior.
- The remaining mining blocker is no longer speculative active-yield loss when queued replacement disappears. It is manual `runClient` validation for yielded-active fallback restore plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Active-Release Retry vs Exhaustion Split

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Active area-column release now distinguishes retry-worthy blocked/yielded cuts from truly exhausted cuts, so only the former stay queued while the latter clear out cleanly.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now keep blocked or preempted active cuts available for later retry without reviving already exhausted cuts into the same area loop.
- The remaining mining blocker is no longer mixed active-release semantics. It is manual `runClient` validation for blocked/yielded retention versus exhausted clearing plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Exhausted Active-Column Clear Guard

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area-dig continuity now requeues only truly displaced active columns. Exhausted active columns clear cleanly instead of being recycled back into the worklist like an interrupted cut.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now keep reopened-worklist interruption continuity without revisiting already exhausted active cuts as if they were still pending work.
- The remaining mining blocker is no longer exhausted-active requeue after worklist interruption. It is manual `runClient` validation for reopened-worklist continuity without exhausted-column recycling plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Reopened Worklist Displaced-Active Retention

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- When a reopened worklist column preempts stale active area-column work, the displaced active column is now requeued into the worklist instead of being silently dropped out of later area continuity.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now swing back to a reopened blocked cut without losing the interrupted active cut from later retry, so continuity survives both sides of the preemption.
- The remaining mining blocker is no longer displaced-active retention after reopened worklist preemption. It is manual `runClient` validation for reopened-worklist continuity after interruption plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Reopened Worklist Active-Column Preemption

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Reopened area columns now preempt a different active area column even when retry falls through the worklist path, instead of waiting for stale active-column commitment to drain first.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now swing back to the actual reopened worklist cut sooner instead of staying glued to an unrelated active column until that cut finishes or fails.
- The remaining mining blocker is no longer reopened-worklist active-column preemption. It is manual `runClient` validation for reopened worklist preemption behavior plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Reopened Worklist Exact-Column Priority

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Reopened area columns now carry their exact column key through the worklist selection path instead of only relying on front-loaded queue order or generic progress heuristics.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now snap back to the actual reopened worklist column more reliably instead of noticing reopened work exists and then drifting to a different progressed column.
- The remaining mining blocker is no longer reopened-worklist exact-column priority. It is manual `runClient` validation for reopened worklist retry specificity plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Reopened Area-Column Requeue

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Reopened area columns are now pushed back into the area worklist instead of only receiving a retry bias, so temporarily blocked footprint cells can actually be retried after reopening.
- Player-visible effect:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
  now resume digging reopened columns more reliably instead of only favoring them in scoring if they happen to be seen again.
- The remaining mining blocker is no longer missing area-column requeue after reopen. It is manual `runClient` validation for reopened footprint retry behavior plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Area-Dig Footprint-Scaled Blocked Patience

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig and flatten blocked-cooldown patience now scales with footprint size instead of using one fixed wait window for every area request.
- Player-visible effect:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
  now give wider footprints more time to reopen blocked cells before abandoning the area task.
- The remaining mining blocker is no longer fixed blocked patience for wide footprints. It is manual `runClient` validation for footprint-scaled reopen behavior plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Area-Dig Blocked-Cooldown Patience

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig and flatten now wait through blocked-target cooldowns inside the footprint instead of giving up after the old generic 30-tick no-target window.
- Player-visible effect:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
  now keep the area task alive long enough for temporarily blocked cells to reopen instead of abandoning the whole footprint too early.
- The remaining mining blocker is no longer short blocked-cooldown patience for area digs. It is manual `runClient` validation for mixed-footprint reopen behavior plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Area-Dig Tool-Blocked Remainder Stop

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig and flatten now stop truthfully as soon as only tool-blocked remainder blocks are left in the requested footprint, instead of latching onto one impossible block and failing like a fresh dig start.
- Player-visible effect:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
  now end as partial area-clearing results once reachable blocks are exhausted and only stronger-tool remainder blocks remain.
- The remaining mining blocker is no longer impossible-remainder stop behavior for area digs. It is manual `runClient` validation for mixed-footprint partial-stop behavior plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Area-Dig Tool-Aware Selection

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig and flatten target selection now prefers blocks that the currently held tool or an available inventory upgrade can actually clear, instead of latching onto impossible blocks inside the requested footprint first.
- Player-visible effect:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
  now keep clearing reachable blocks inside the area before falling back to a truthful tool failure when only impossible blocks remain.
- The remaining mining blocker is no longer tool-blind area target choice. It is manual `runClient` validation for mixed-terrain area digs plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Block-Count Progress Alignment

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Bounded dig progress now uses verified broken-block count as its runtime unit instead of collected item count, so `DIG_TERRAIN` stays aligned with what the player actually requested.
- Player-visible effect:
  - `돌 3개 캐`
  - `철광석 두 개 캐`
  - `레드스톤 두 개 캐`
  now behave as block-count commands throughout progress, partial stop, and completion instead of drifting toward item-count semantics.
- The remaining mining blocker is no longer progress-unit drift. It is manual `runClient` validation for block-count mining utterances plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Multi-Drop Ore Count Truthfulness

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Multi-drop ore mining now counts requested progress in broken-ore equivalents rather than raw drop item count, so redstone/lapis requests do not finish early after one ore yields several items.
- Player-visible effect:
  - `레드스톤 두 개 캐`
  - `레드스톤 세 개 캐`
  - `청금석 두 개 캐`
  now behave like ore-count requests instead of item-count requests, which keeps requested-count stop and truthful completion closer to what the player asked for.
- The remaining mining blocker is no longer multi-drop ore undercount/overcount semantics. It is manual `runClient` validation for these ore-count utterances plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Requested-Count Stop Alignment

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Bounded mining now aligns its stop condition with verified in-world removal as well as inventory pickup, so requests do not keep digging extra blocks while pending drop recovery catches up.
- Player-visible effect:
  - `돌 3개 캐`
  - `철광석 두 개 캐`
  - `저 블록 세 개 깨`
  now hold for pickup after the requested count is effectively reached instead of selecting another target and overshooting the count.
- The remaining mining blocker is no longer completion overshoot under pickup lag. It is manual `runClient` validation for bounded-count stop alignment plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Failure Progress Preservation

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Bounded mining interruption paths now preserve verified removal progress even when inventory pickup lags behind, so multi-count dig requests can stop truthfully instead of waiting forever in a danger pause.
- Player-visible effect:
  - `돌 3개 캐`
  - `철광석 두 개 캐`
  - `저 블록 세 개 깨`
  now keep partial mining progress through `danger pause -> truthful stop/cleanup` rather than losing it whenever the drop had not been collected yet.
- The remaining mining blocker is no longer danger-pause truthfulness for partial progress. It is manual `runClient` validation for these interruption cases plus any runtime edge exposed there.

## 2026-03-15 Desktop Update: Mining Heuristic Dig Routing

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Explicit mining utterances now survive the heuristic interpreter path: `KoreanIntentHeuristics` emits real `DIG_TERRAIN` intents with terrain target and bounded count instead of dropping these requests into generic chat when the model output is unavailable.
- Player-visible effect:
  - `돌 3개 캐`
  - `철광석 두 개 캐`
  - `저 블록 세 개 깨`
  now share the same mining loop on fallback as they do on structured action routing: utterance parse -> dig task normalization -> runtime target selection -> verified progress / stop.
- The remaining mining blocker is no longer fallback dig routing. It is manual `runClient` validation for bounded/deictic mining utterances plus any truthful-stop edge exposed there.

## 2026-03-15 Desktop Update: Mining Requested Count Recovery

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Single-target mining now recovers missing requested count from the original player utterance on the `DIG_TERRAIN` path, so bounded mining requests do not silently collapse to the runtime fallback amount of `1` when planner slots omit `item_count`.
- Player-visible effect:
  - `돌 3개 캐`
  - `철광석 두 개 캐`
  - `저 블록 세 개 깨`
  now share the same bounded mining loop: utterance count recovery -> runtime requested amount -> verified progress -> truthful stop/complete.
- The remaining mining blocker is no longer basic count recovery. It is manual `runClient` validation for multi-count bounded mining plus any runtime edge discovered there.

## 2026-03-15 Desktop Update: Mining Deictic Anchor

- Current desktop-visible progress stays on the mining family. Single-target mining now preserves a deictic terrain anchor from the player's live look direction instead of losing location and falling back to generic nearby scanning.
- Player-visible effect:
  - "거기 블록 하나만 캐"
  - "이 앞에 있는 블록 깨"
  - "저 블록 하나 캐"
  now converge on the same anchored mining loop: command -> terrain anchor -> reachable target selection -> break -> verified outcome.
- The remaining mining gap is no longer basic target family matching. It is the next slice already buffered in coordination: requested count / progress / truthful stop after more than one verified block.

## 지금 이 저장소의 실제 상태
이 저장소는 이미 **대화 가능한 동료 NPC** 수준은 넘어서 있습니다. 현재 코드베이스에는 아래 뼈대가 실제로 존재합니다.

### 이미 코드로 존재하는 큰 축
- 동료 엔티티 소환/소유권/동행
- 채팅 입력 -> LLM 해석 -> fallback 해석 -> intent 적용
- `CompanionBrain` 기반 틱 실행 루프
- `CombatController`, `DigController`, `GatherController`, `BuildController`, `InventoryController`, `SurvivalController`
- planner / memory / perception / task queue 계열 뼈대
- STT/TTS/voice playback 인터페이스와 일부 OpenAI provider 경로
- 한국어 휴리스틱 + structured intent schema + prompt 자산

### 플레이어 체감 기준으로 이미 깔린 것
- follow / wait / observe 기본 동작
- 일부 전투 typed target / nearby scope
- 일부 survival recovery command routing
- 일부 dig target/tool truthfulness
- build / gather / combat / digging 의 최소 실행 경로

## 아직 큰 공백
### 1. end-to-end capability 가 slice 단위로 덜 닫혀 있음
컨트롤러는 많은데, 실제 플레이어가 바로 써먹는 작은 capability 가 `trigger -> execute -> verify -> truthful report` 까지 닫힌 경우가 아직 부족합니다.

핵심 부족 영역:
- mining count/progress/drop verify
- gathering count/return/storage verify
- building place-plan verify
- exploration directed move verify
- task chaining pause/resume/truthful stop

### 2. 레지스트리 기반 자연어 일반화가 아직 절반 단계
의도 해석은 있지만, 블록/아이템/엔티티 family 기반 일반화가 아직 충분히 닫히지 않아 한 domain 안에서도 발화 확장이 끊기는 경우가 있습니다.

### 3. 인벤토리/컨테이너/제작/농사/동물/거래 같은 실제 생존 루프가 약함
`InventoryController`, `CraftingTaskController`, `FarmingTaskController`, `AnimalTaskController` 등이 있지만, 모든 것이 플레이어 체감 가능한 end-to-end slice 로 닫힌 것은 아닙니다.

### 4. runClient 눈검증이 아직 병목
빌드/테스트만으로는 ‘진짜 플레이어처럼 보이는가’를 확정할 수 없습니다. `runClient` 수동 검증 체크리스트가 계속 필요합니다.

### 5. 운영 레이어가 혼재되어 있었음
이번 overlay 적용 전에는 아래 충돌이 있었습니다.
- 노트북 감독/지시 vs 실제 구현 cycle 이 동시에 존재
- 비어 있는 handoff 문서
- 레거시 prompt 파일과 새 workarea loop 가 동시 존재
- 공유 폴더 규약 부재
- wrapper 누락으로 재현성 하락

## 지금 당장 중요도가 높은 운영 blocker
1. **wrapper 누락**: 이 압축본에는 `gradle-wrapper.jar` / properties 가 불완전하여 재현성이 떨어집니다.
2. **manual verification 필요**: Minecraft GUI 안 visible verification 은 계속 필요합니다.
3. **역할 혼선 금지**: 노트북은 더 이상 감독 전용이 아닙니다.

## 앞으로의 구현 원칙
- 가장 높은 우선순위는 항상 **gameplay-visible capability** 입니다.
- memory/citation/문구 polish 는 visible slice 를 직접 살릴 때만 만집니다.
- 한 cycle 은 **같은 기능군 안에서 3개 이상 발화가 함께 좋아져야** 합니다.
- shared folder 는 **coordination docs / prompt assets / ledgers** 만 교환합니다.
- 코드 merge 는 shared folder 가 아니라 **Git branch/rebase/merge** 로 합니다.

## 현재 추천 lane
- 데스크탑은 `CURRENT_SLICE.md` 와 desktop domain queue 를 기준으로 채굴/전투/생존 축을 계속 닫습니다.
- 노트북은 building/gathering/hunt/inventory 축에서 visible slice 를 닫고, 필요할 때만 prompt/schema/NLU 자산을 함께 수정합니다.
## 2026-03-15 Desktop Update: Mining Tool-Tier Truthfulness

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- High-tier mining now enforces pickaxe tier truthfulness instead of only checking generic tool class, so impossible obsidian/diamond-tier requests no longer start with an underpowered pickaxe.
- Player-visible effect:
  - `흑요석 하나 캐`
  - `울고 있는 흑요석 하나 캐`
  - `다이아 블록 하나 캐`
  - `에메랄드 블록 하나 캐`
  now either auto-equip a qualifying iron/diamond pickaxe from inventory or fail early with the correct tier requirement instead of pretending any pickaxe is good enough.
- The remaining mining blocker is no longer pickaxe-tier truthfulness for these high-tier targets. It is manual `runClient` validation for tier-aware mining utterances plus any runtime edge exposed there.
## 2026-03-15 Desktop Update: Mining Intermediate Tool-Tier Truthfulness

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Intermediate mineral mining now uses real stone-tier and iron-tier pickaxe requirements instead of falling back to the old tier-1 default for most ores and storage blocks.
- Player-visible effect:
  - `철광석 하나 캐`
  - `구리광석 하나 캐`
  - `금광석 하나 캐`
  - `금 블록 하나 캐`
  now either auto-equip a sufficient stone/iron pickaxe from inventory or fail early with the correct intermediate tier requirement instead of pretending any pickaxe is enough.
- The remaining mining blocker is no longer intermediate harvest-tier mapping for these targets. It is manual `runClient` validation for tier-aware mineral utterances plus any runtime edge exposed there.
## 2026-03-15 Desktop Update: Mining Preferred-Vs-Required Tool Truthfulness

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Hand-breakable terrain mining now distinguishes between preferred tools and actually required tools, so dirt/sand/flatten requests no longer fail early just because a shovel is missing.
- Player-visible effect:
  - `흙 하나 캐`
  - `모래 하나 캐`
  - `잔디 블록 하나 깨`
  - `여기 평탄화해`
  now continue through target selection and break execution without a shovel, instead of aborting before the runtime even knows which block it will dig.
- The remaining mining blocker is no longer early shovel-missing aborts for hand-breakable terrain. It is manual `runClient` validation for these preferred-vs-required tool utterances plus any runtime edge exposed there.
## 2026-03-15 Desktop Update: Mining Target-State Tool Equip Timing

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Shovel-preferred terrain tasks now delay tool equip until a real target block is selected, so hand-breakable terrain no longer swaps tools early just because the utterance suggested a shovel-friendly action.
- Player-visible effect:
  - `흙 하나 캐`
  - `모래 하나 캐`
  - `잔디 블록 하나 깨`
  - `여기 평탄화해`
  now keep the current hand item through target selection unless the chosen block actually requires a tool.
- The remaining mining blocker is no longer premature tool equip timing for hand-breakable terrain. It is manual `runClient` validation for these target-state tool-equip utterances plus any runtime edge exposed there.
## 2026-03-15 Desktop Update: Mining Tool-Aware Target Selection

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Mining target selection now respects currently usable tool capability, so matching blocks that cannot be mined with the held tool or an available inventory upgrade are filtered out before the runtime commits to them.
- Player-visible effect:
  - `철광석 하나 캐`
  - `구리광석 하나 캐`
  - `금광석 하나 캐`
  - `다이아 블록 하나 캐`
  now skip impossible nearby targets instead of selecting them and then failing one tick later on the tool gate.
- The remaining mining blocker is no longer tool-blind target selection in mixed mineral areas. It is manual `runClient` validation for these tool-aware target-choice utterances plus any runtime edge exposed there.
## 2026-03-15 Desktop Update: Mining Pending Area-Frontier Retry Retention

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig now retains blocked pending frontier columns instead of dropping them out of the pending queue, so reopened cells stay on the faster retry path rather than relying only on slower rediscovery.
- Player-visible effect:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
  now keep temporarily blocked frontier columns alive for retry instead of silently losing those columns from the pending area queue.
- The remaining mining blocker is no longer blocked pending frontier columns falling out of retry. It is manual `runClient` validation for these area-footprint retry utterances plus any runtime edge exposed there.
## 2026-03-15 Desktop Update: Mining Reopened Frontier Retry Priority

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig now promotes reopened frontier columns to the front of the pending area queue, so a just-reopened blocked cell retries promptly instead of waiting behind stale pending frontier work.
- Player-visible effect:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
  now swing back to reopened blocked frontier cells sooner instead of merely keeping them somewhere in the pending retry backlog.
- The remaining mining blocker is no longer missing retry priority for reopened frontier cells. It is manual `runClient` validation for these area-footprint retry utterances plus any runtime edge exposed there.
## 2026-03-15 Desktop Update: Mining Pending Frontier Saturation Retention

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig now keeps newly discovered frontier columns even when the pending area queue is full, instead of dropping that fresh frontier work while preserving older stale queue entries.
- Player-visible effect:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
  now keep expanding into fresh frontier cells under queue pressure instead of quietly losing newly found area work.
- The remaining mining blocker is no longer pending-queue saturation dropping fresh frontier columns. It is manual `runClient` validation for these area-footprint frontier utterances plus any runtime edge exposed there.
## 2026-03-15 Desktop Update: Mining Reopened Frontier Active-Column Preemption

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig now lets a reopened pending frontier column preempt a different active area column, so reopened blocked cells are retried immediately instead of waiting for stale active-column commitment to drain.
- Player-visible effect:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
  now return to just-reopened frontier cells sooner even while older area-column work is still technically active.
- The remaining mining blocker is no longer active-column commitment delaying reopened frontier retry. It is manual `runClient` validation for these area-footprint retry utterances plus any runtime edge exposed there.
## 2026-03-15 Desktop Update: Mining Reopened Worklist Retry Priority

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig now pushes reopened area columns to the front of the worklist, so reopen retry stays immediate even when selection falls back to `areaColumnWorklist` rather than the pending frontier queue.
- Player-visible effect:
  - `여기 3x3 파`
  - `여기 평탄화해`
  - `dig 7x7 area here`
  now revisit reopened columns sooner on the worklist path instead of letting them wait behind stale queued work.
- The remaining mining blocker is no longer worklist-tail requeue for reopened columns. It is manual `runClient` validation for these area-footprint retry utterances plus any runtime edge exposed there.
## 2026-03-15 Desktop Update: Mining Area-Column Progress Resume Order

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig now resumes a progressed column below its deepest verified Y before it falls back to shallower exposed blocks, so reopened or retained area columns continue the cut instead of surfacing again first.
- Player-visible effect:
  - `?ш린 3x3 ??`
  - `?ш린 ?됲깂?뷀빐`
  - `dig 7x7 area here`
  now continue downward in already-opened columns instead of visibly hopping back to shallower Y levels whenever the runtime reselects that column.
- The remaining mining blocker is no longer top-down resume order inside progressed area columns. It is manual `runClient` validation for these area-footprint progress-continuity utterances plus any runtime edge exposed there.
## 2026-03-15 Desktop Update: Mining Worklist Progress Priority

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig now prefers already-progressed columns when selection falls through `areaColumnWorklist`, so the runtime keeps cutting where it has verified progress instead of jumping to a fresh column that only happened to be queued earlier.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now stay on already-started columns more consistently when worklist selection is in control instead of visibly sliding sideways to untouched columns.
- The remaining mining blocker is no longer worklist order overriding column progress. It is manual `runClient` validation for these area-footprint continuity utterances plus any runtime edge exposed there.
## 2026-03-15 Desktop Update: Mining Pending Progress Priority

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig now prefers already-progressed columns even when selection comes back through `pendingAreaColumns`, so the runtime keeps cutting where it has verified progress instead of drifting sideways to a fresher pending column.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now hold onto already-started pending columns more consistently instead of visibly shifting sideways on the pending frontier path.
- The remaining mining blocker is no longer pending-queue order overriding column progress. It is manual `runClient` validation for these area-footprint continuity utterances plus any runtime edge exposed there.
## 2026-03-15 Desktop Update: Mining Active-Column Progress Preemption

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig now lets a fresher active column yield when a queued pending/worklist column has deeper verified progress, so active-column commitment no longer overrides stronger continuity evidence from the rest of the queue.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now swing back to the deeper queued cut sooner instead of visibly sticking to a fresher active column.
- The remaining mining blocker is no longer stale active-column commitment overriding queued progress. It is manual `runClient` validation for these area-footprint continuity utterances plus any runtime edge exposed there.
## 2026-03-15 Desktop Update: Mining Broad-Scan Progress Preemption

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig now lets the broad footprint fallback prefer a column with deeper verified progress, so the final full-scan path no longer throws away continuity just because a fresher nearby column is slightly closer.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now return to the deeper progressed cut more reliably even when selection falls through to the broad full scan.
- The remaining mining blocker is no longer broad-scan proximity overriding deeper column progress. It is manual `runClient` validation for these area-footprint continuity utterances plus any runtime edge exposed there.
## 2026-03-15 Desktop Update: Mining Broad-Scan Reachability Guard

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig now keeps the broad fallback continuity win only when both candidate paths are equally attemptable, so a deeper but currently impossible column cannot override a reachable fresh column just because it has more prior progress.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now preserve deeper-cut continuity on broad fallback without losing reachable mixed-footprint clearing to a deeper impossible column.
- The remaining mining blocker is no longer broad-scan progress preference overriding reachability. It is manual `runClient` validation for these area-footprint continuity utterances plus any runtime edge exposed there.
## 2026-03-15 Desktop Update: Mining Active-Column Attemptability Guard

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig now keeps active-column progress preemption behind real attemptability checks, so a deeper queued column can only displace the current active column if it is actually mineable right now.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now preserve deeper-cut continuity from queued progress without falsely dropping a reachable active column for a deeper impossible one.
- The remaining mining blocker is no longer active-column preemption trusting impossible queued progress. It is manual `runClient` validation for these area-footprint continuity utterances plus any runtime edge exposed there.
## 2026-03-15 Desktop Update: Mining Reopened Pending Scan Breadth

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig now scans the full pending queue for reopened columns before deciding whether pending frontier retry should preempt stale active work, so a reopened pending column no longer has to sit at queue head to matter.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now return to reopened pending frontier work more reliably even when stale non-reopened pending entries are still ahead in queue order.
- The remaining mining blocker is no longer queue-head-only reopened pending detection. It is manual `runClient` validation for these area-footprint retry utterances plus any runtime edge exposed there.
## 2026-03-15 Desktop Update: Mining Reopened Pending Selection Priority

- Desktop stayed on the mining family again because the gate is still open and manual visible verification has not closed the slice yet.
- Area dig now carries the exact reopened pending column into the real pending selection step, so reopened retry no longer degrades into a generic 'some pending column' choice.
- Player-visible effect:
  - `dig 3x3 area here`
  - `flatten here`
  - `dig 7x7 area here`
  now return to the actual reopened pending cut more reliably instead of drifting to a different pending column after reopened detection succeeds.
- The remaining mining blocker is no longer reopened pending detection without reopened pending selection. It is manual `runClient` validation for these area-footprint retry utterances plus any runtime edge exposed there.

## 2026-03-16 Desktop Update: Mining Exact Ore Inventory Targets

- Desktop stayed on the mining family and used the same-subtopic correction pass on exact mined-drop inventory counting.
- Ore mining tasks now expose exact mined-drop inventory targets end-to-end, so iron/copper/gold/lapis no longer advertise broad aliases that can match processed or compressed inventory forms.
- Player-visible effect:
  - `mine redstone ore near player`
  - `mine lapis ore near player`
  - `mine iron ore near player`
  now keep progress and stop logic aligned to the actual mined drop instead of broad target names that could overmatch carried variants.
- The remaining mining blocker for this subtopic is deferred manual client verification for exact mined-drop progress/stop semantics in real runtime play.
## 2026-03-16 Desktop Update: Mining Bounded Origin-Drop Chase

- Desktop stayed on the mining family and used the same-stage correction pass on the origin-anchored pending-drop sensing subtopic.
- Pending-drop recovery now distinguishes local visible pickups from remote origin-anchored pickups, so mining only chases far-away origin drops while the bounded resume window is still valid.
- Player-visible effect:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
  now keep seeing drops near the original break point after short drift, but no longer turn that wider sensing into an unbounded long-distance pickup chase.
- The remaining mining blocker for this subtopic is deferred manual client verification of bounded origin-drop chase. This subtopic is now on pass 2, so only one final confirmation pass remains before broader mining review resumes.

## 2026-03-16 Desktop Update: Mining Origin-Anchored Pending-Drop Sensing

- Desktop stayed on the mining family and moved to the next broader bottleneck after the exact mined-drop inventory counting subtopic reached its three-pass limit.
- `DigController` now searches pending-drop entities around the recovery origin as well as around the companion, so pending pickup no longer depends on the companion already standing inside a tiny local scan bubble.
- Player-visible effect:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
  now reacquire dropped items near the original break point more reliably after the companion drifts or pauses, instead of falling into stale-retry or lost-drop failure just because the item was outside the local 4-block scan around the companion.
- The remaining mining blocker for this subtopic is deferred manual client verification of origin-anchored pending-drop sensing. This new subtopic is on pass 1 and allows only one same-stage correction plus one final confirmation before it returns to broader review.

## 2026-03-16 Desktop Update: Mining Exact Ore Drop Verification

- Desktop stayed on the mining family and used the third/final confirmation pass on the exact mined-drop inventory counting subtopic.
- Ore mining now verifies dropped items against exact mined-drop ids as well as exact carried-progress ids, so drop confirmation, pending recovery, and truthful stop all stay on the same item identity.
- Player-visible effect:
  - `mine redstone ore near player`
  - `mine lapis ore near player`
  - `mine iron ore near player`
  no longer let compressed or processed variants like redstone blocks, lapis blocks, or iron ingots masquerade as the mined drop during drop verification and recovery.
- The remaining mining blocker for this subtopic is deferred manual client verification of exact mined-drop verification in real runtime play. This subtopic has now reached its three automatic passes and should return to broader mining review unless new runtime evidence reopens it.
## 2026-03-16 Desktop Update: Mining Cohort-First Pending-Queue Focus

- Desktop stayed on the mining family and used the third/final confirmation pass on the value-aware pending-drop queue trimming subtopic.
- `DigController` now anchors overflow trimming on the strongest local pending-drop cohort instead of letting one newly added isolated weak drop become the retention focus.
- Player-visible effect:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
  now keep local burst-mining recovery alive even when a new isolated weak pending drop arrives later and would previously have hijacked queue trimming focus.
- The remaining mining blocker for this session is deferred manual client verification of cohort-first pending-queue focus. This subtopic has now reached its three automatic passes and should return to broader mining review unless new runtime evidence reopens it.

## 2026-03-16 Desktop Update: Mining Cluster-Bounds Queue Retention

- Desktop stayed on the mining family and used the same-stage correction pass on the value-aware pending-drop queue trimming subtopic.
- `DigController` now scores pending-drop retention against a cluster's full bounds instead of only its representative origin.
- Player-visible effect:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
  now keep edge-adjacent local recovery alive during queue overflow even after a merged pending cluster's remembered origin has drifted inward.
- The remaining mining blocker for this session is deferred manual client verification of cluster-bounds queue retention. This subtopic is now on pass 2, so only one final confirmation pass remains before broader mining review resumes.

## 2026-03-16 Desktop Update: Mining Value-Aware Pending-Drop Queue Trimming

- Desktop stayed on the mining family and moved to the next broader bottleneck after the burst pending-drop cluster retention subtopic reached its three-pass limit.
- `DigController` now trims pending-drop recovery by value instead of blind FIFO when the queue grows past six entries.
- Player-visible effect:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
  now keep nearby burst-mining recovery and higher-unit multi-drop recovery alive longer instead of always dropping the oldest pending pickup work first.
- The remaining mining blocker for this session is deferred manual client verification of value-aware pending-drop queue trimming. This new subtopic is on pass 1 and allows only one same-stage correction plus one final confirmation before it returns to broader review.

## 2026-03-16 Desktop Update: Mining Edge-Extending Pending-Drop Cluster Bounds

- Desktop stayed on the mining family and used the third/final confirmation pass on the burst pending-drop cluster retention subtopic.
- `DigController` now keeps bounds for a merged pending-drop cluster, so later same-drop breaks can extend that cluster from its edge even when they are no longer adjacent to the cluster's representative origin.
- Player-visible effect:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
  now keep burst-mining pickup work on one local recovery cluster even after repeated short-vein extensions, instead of fragmenting again once the next break sits beside the cluster edge rather than its remembered origin.
- The remaining mining blocker for this session is deferred manual client verification of edge-extending pending-drop cluster bounds. This subtopic has now reached its three automatic passes and should return to broader mining review unless new runtime evidence reopens it.

## 2026-03-16 Desktop Update: Mining Bridged Pending-Drop Cluster Merge

- Desktop stayed on the mining family and used the same-stage correction pass on the burst pending-drop cluster retention subtopic.
- `DigController` now merges all adjacent same-drop pending recovery entries touched by a new bridge drop, instead of only folding the newest matching cluster.
- Player-visible effect:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
  now keep short burst-mining pickup work on one local recovery cluster even when a new break connects two nearby pending clusters that used to stay fragmented.
- The remaining mining blocker for this session is deferred manual client verification of bridged pending-drop cluster merge. This subtopic is now on pass 2, so only one final confirmation pass remains before broader mining review resumes.

## 2026-03-16 Desktop Update: Mining Burst Pending-Drop Cluster Retention

- Desktop stayed on the mining family and moved to the next broader bottleneck after the origin-anchored pending-drop sensing subtopic reached its three-pass limit.
- `DigController` now merges adjacent pending-drop recoveries with the same drop key into one local cluster instead of treating each break as a separate queue entry.
- Player-visible effect:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
  now keep nearby repeated drop recovery alive longer during burst mining instead of forgetting older local pickup work as soon as the six-entry pending queue fills.
- The remaining mining blocker for this session is deferred manual client verification of burst pending-drop cluster retention. This new subtopic is on pass 1 and allows only one same-stage correction plus one final confirmation before it returns to broader review.

## 2026-03-16 Desktop Update: Mining Origin-Anchored Pending-Drop Candidate Priority

- Desktop stayed on the mining family and used the third/final confirmation pass on the origin-anchored pending-drop sensing subtopic.
- `DigController` now resolves competing pending-drop pickup candidates by preferring the item entity closest to the original break origin, with companion distance only breaking ties.
- Player-visible effect:
  - `mine coal ore near player`
  - `mine iron ore near player`
  - `dig glowstone near player`
  now keep origin-anchored drop recovery from drifting to a worse matching pickup candidate when several matching drops sit near the same broken block.
- The remaining mining blocker for this session is deferred manual client verification of origin-anchored pending-drop candidate priority. This subtopic has now reached its three automatic passes and should return to broader mining review unless new runtime evidence reopens it.
