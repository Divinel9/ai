package dev.aicompanion.mod.skill.intent.source;

import dev.aicompanion.mod.memory.runtime.MemoryFacade;
import dev.aicompanion.mod.skill.ControlArbiter;
import dev.aicompanion.mod.skill.intent.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 월드 상태/기억/시간/위험/인벤토리/POI 기반 자율 목표를 생성하는 소스.
 * <p>
 * 목표를 코드에 박지 않고, 상태에서 조합/추론하여 생성한다.
 * 후보 생성 근거는 trace로 남긴다.
 * <p>
 * 범주: SURVIVAL, PROMISE, SUPPLY, ORGANIZE, LIGHT_SAFETY,
 *       REGROUP, BUILD_RESUME, EXPLORE, ASSIST_PLAYER, RECOVER
 */
public final class AutonomousIntentSource implements IntentSource {

    private static final int MAX_CANDIDATES = 5;

    private boolean active = true;
    private long lastExploreIntentTick = -2400;
    private long lastOrganizeIntentTick = -2400;
    private long lastSupplyIntentTick = -2400;

    // Idle tracking: how many consecutive ticks this source generated zero candidates
    private long idleSinceTick = -1;

    @Override
    public IntentType type() { return IntentType.AUTONOMOUS; }

    @Override
    public String name() { return "AutonomousIntentSource"; }

    @Override
    public boolean isActive() { return active; }

    @Override
    public int cooldownTicks() { return 40; } // 2초마다

    @Override
    public List<IntentCandidate> generateCandidates(IntentSourceContext context) {
        List<IntentCandidate> candidates = new ArrayList<>();
        long tick = context.tick();
        MemoryFacade memory = context.memoryFacade();

        // ── 1. 생존 범주 ──────────────────────────────────────────────
        // 체력/허기가 낮으면 먹기 (ReactiveIntentSource와 보완적 — 여기는 덜 긴급한 경우)
        if (context.companionHealth() < context.companionMaxHealth() * 0.6f
                && context.companionHealth() > context.companionMaxHealth() * 0.3f) {
            candidates.add(buildCandidate(
                    "eat", GoalCategory.SURVIVAL,
                    "체력 60% 이하, 여유 있게 먹기",
                    0.4f, 0.5f, 0.9f, ControlArbiter.Priority.TASK,
                    tick, List.of("health=" + context.companionHealth())));
        }

        // 허기가 중간이면 먹기
        if (context.foodLevel() > 4 && context.foodLevel() < 12) {
            candidates.add(buildCandidate(
                    "eat", GoalCategory.SURVIVAL,
                    "허기 보충 (중간 수준)",
                    0.25f, 0.4f, 0.8f, ControlArbiter.Priority.IDLE,
                    tick, List.of("hunger=" + context.foodLevel())));
        }

        // ── 2. 정리/수납 범주 ────────────────────────────────────────
        if (context.inventoryEmptySlots() < 5 && tick - lastOrganizeIntentTick > 1200) {
            candidates.add(buildCandidate(
                    "store", GoalCategory.ORGANIZE,
                    "인벤토리 빈 슬롯 부족, 상자에 정리",
                    0.3f, 0.5f, 0.7f, ControlArbiter.Priority.IDLE,
                    tick, List.of("emptySlots=" + context.inventoryEmptySlots())));
            lastOrganizeIntentTick = tick;
        }

        // ── 3. 조명/안전 범주 ────────────────────────────────────────
        if (!context.isDaytime() && context.playerNearby() && context.playerDistance() < 20) {
            candidates.add(buildCandidate(
                    "light_area", GoalCategory.LIGHT_SAFETY,
                    "밤 + 플레이어 근처, 조명 설치",
                    0.35f, 0.5f, 0.6f, ControlArbiter.Priority.IDLE,
                    tick, List.of("daytime=false", "playerDist=" + String.format("%.1f", context.playerDistance()))));
        }

        // ── 4. 보급 범주 ─────────────────────────────────────────────
        // 식량이 적으면 보급 (memory의 skill stats 기반)
        if (context.foodLevel() < 10 && tick - lastSupplyIntentTick > 2400) {
            float feasibility = 0.6f;
            if (memory != null) {
                feasibility = Math.max(0.3f, memory.skillSuccessRate("harvest_crops"));
            }
            candidates.add(buildCandidate(
                    "harvest_crops", GoalCategory.SUPPLY,
                    "식량 보급 필요, 농사 수확",
                    0.3f, 0.5f, feasibility, ControlArbiter.Priority.IDLE,
                    tick, List.of("hunger=" + context.foodLevel())));
            lastSupplyIntentTick = tick;
        }

        // ── 5. 탐색 범주 ─────────────────────────────────────────────
        if (!context.playerNearby() && tick - lastExploreIntentTick > 2400
                && !context.hasHostilesNearby()) {
            candidates.add(buildCandidate(
                    "explore", GoalCategory.EXPLORE,
                    "플레이어 부재, 주변 탐색",
                    0.2f, 0.4f, 0.8f, ControlArbiter.Priority.IDLE,
                    tick, List.of("playerNearby=false")));
            lastExploreIntentTick = tick;
        }

        // ── 6. 플레이어 보조 범주 ────────────────────────────────────
        if (context.playerNearby() && !context.hasHostilesNearby()
                && context.playerDistance() > 8 && context.playerDistance() < 30) {
            candidates.add(buildCandidate(
                    "follow", GoalCategory.ASSIST_PLAYER,
                    "플레이어가 멀어짐, 따라가기",
                    0.2f, 0.35f, 1.0f, ControlArbiter.Priority.IDLE,
                    tick, List.of("playerDist=" + String.format("%.1f", context.playerDistance()))));
        }

        // ── 7. 복귀 범주 ─────────────────────────────────────────────
        if (!context.isDaytime() && context.hasHostilesNearby() && context.hostileCount() >= 2) {
            candidates.add(buildCandidate(
                    "goto", GoalCategory.REGROUP,
                    "밤 + 적 다수, 안전한 곳으로 복귀",
                    0.5f, 0.6f, 0.5f, ControlArbiter.Priority.TASK,
                    tick, List.of("daytime=false", "hostiles=" + context.hostileCount())));
        }

        // ── POI 기반 후보 추가 ─────────────────────────────────────────
        if (memory != null) {
            candidates.addAll(poiBasedCandidates(context, memory));
        }

        // ── 8. 실패 지역 회피 (MemoryFacade failure atlas 기반) ──────
        if (memory != null) {
            MemoryFacade.AutonomyMemory autonomyMem = memory.getForAutonomy();
            List<MemoryFacade.FailureEntry> recentFails = autonomyMem.recentFailures();
            // 최근 같은 장소에서 3회 이상 실패했으면 그 스킬 억제
            Map<String, Long> failCounts = new java.util.HashMap<>();
            for (MemoryFacade.FailureEntry f : recentFails) {
                failCounts.merge(f.skill(), 1L, Long::sum);
            }
            // 실패가 많은 스킬의 후보를 제거
            for (Map.Entry<String, Long> entry : failCounts.entrySet()) {
                if (entry.getValue() >= 3) {
                    candidates.removeIf(c -> entry.getKey().equals(c.intent().skillName()));
                }
            }
        }

        // ── 9. Preference 기반 보정 (MemoryFacade preference 기반) ───
        if (memory != null) {
            MemoryFacade.AutonomyMemory autonomyMem = memory.getForAutonomy();
            String preferredActivity = autonomyMem.preferences().get("preferred_idle_activity");
            if (preferredActivity != null) {
                // 선호 활동에 약간의 bonus
                for (int i = 0; i < candidates.size(); i++) {
                    IntentCandidate c = candidates.get(i);
                    if (preferredActivity.equals(c.intent().skillName())) {
                        IntentScore boosted = new IntentScore(
                                Math.min(1f, c.score().urgency() + 0.05f),
                                Math.min(1f, c.score().utility() + 0.1f),
                                c.score().feasibility(), c.score().risk(),
                                c.score().commitmentPressure(), c.score().noveltyPenalty(),
                                c.score().repetitionPenalty(),
                                Math.min(1f, c.score().memorySupport() + 0.2f),
                                c.score().playerPriorityModifier());
                        candidates.set(i, new IntentCandidate(c.intent(), boosted,
                                new ArrayList<>(c.evidence()) {{ add("preferred_activity"); }}));
                    }
                }
            }
        }

        // ── 10. Skill stats 기반 feasibility 보정 ─────────────────────
        if (memory != null) {
            for (int i = 0; i < candidates.size(); i++) {
                IntentCandidate c = candidates.get(i);
                if (c.intent().skillName() != null) {
                    float successRate = memory.skillSuccessRate(c.intent().skillName());
                    IntentScore adjusted = c.score().withMemoryAdjustedFeasibility(successRate);
                    if (memory.isHighFailureArea(c.intent().skillName(),
                            new net.minecraft.util.math.BlockPos(
                                    context.hotState() != null ? context.hotState().x() : 0,
                                    context.hotState() != null ? context.hotState().y() : 64,
                                    context.hotState() != null ? context.hotState().z() : 0),
                            tick)) {
                        adjusted = adjusted.withHighFailureAreaRisk();
                    }
                    candidates.set(i, new IntentCandidate(c.intent(), adjusted,
                            new ArrayList<>(c.evidence()) {{ add("skillSuccessRate=" + String.format("%.2f", successRate)); }}));
                }
            }
        }

        // ── 11. Idle baseline: 아무 후보도 없으면 follow/explore 최저 우선순위로 생성 ──
        if (candidates.isEmpty()) {
            if (idleSinceTick < 0) {
                idleSinceTick = tick;
            }
            long idleDuration = tick - idleSinceTick;

            if (context.playerNearby() && context.playerDistance() > 8) {
                // Owner가 8블록 밖 → follow (즉시)
                candidates.add(buildCandidate(
                        "follow", GoalCategory.ASSIST_PLAYER,
                        "idle 상태, 오너에게 이동",
                        0.1f, 0.2f, 1.0f, ControlArbiter.Priority.IDLE,
                        tick, List.of("idle_follow", "playerDist=" + String.format("%.1f", context.playerDistance()))));
            } else if (idleDuration > 200 && !context.hasHostilesNearby()) {
                // Owner 가까이 있고 200틱(10초) 이상 idle → 근처 탐색
                candidates.add(buildCandidate(
                        "explore", GoalCategory.EXPLORE,
                        "idle 상태 " + idleDuration + "틱, 주변 탐색",
                        0.05f, 0.15f, 0.9f, ControlArbiter.Priority.IDLE,
                        tick, List.of("idle_explore", "idleTicks=" + idleDuration)));
            }
        } else {
            // 후보가 생기면 idle 타이머 리셋
            idleSinceTick = -1;
        }

        // 최대 후보 수 제한
        if (candidates.size() > MAX_CANDIDATES) {
            candidates.sort((a, b) -> Float.compare(b.aggregateScore(), a.aggregateScore()));
            candidates = new ArrayList<>(candidates.subList(0, MAX_CANDIDATES));
        }

        return candidates;
    }

    private IntentCandidate buildCandidate(String skillName, GoalCategory category,
                                           String description, float urgency, float utility,
                                           float feasibility, ControlArbiter.Priority priority,
                                           long tick, List<String> evidence) {
        Intent intent = Intent.builder(IntentType.AUTONOMOUS)
                .skillName(skillName)
                .description(description)
                .goalCategory(category)
                .generationReason(description)
                .priority(priority)
                .score(new IntentScore(
                        urgency, utility, feasibility, 0.1f,
                        0, 0, 0, 0, 0))
                .createdTick(tick)
                .expirationTick(tick + 2400) // 2분
                .build();
        return new IntentCandidate(intent, intent.score(), evidence);
    }

    // ── POI 기반 자율 후보 생성 ───────────────────────────────────────
    private List<IntentCandidate> poiBasedCandidates(IntentSourceContext context, MemoryFacade memory) {
        List<IntentCandidate> poiCandidates = new ArrayList<>();
        List<MemoryFacade.PoiEntry> reliablePois = memory.getReliablePois(0.3f);
        long tick = context.tick();

        MemoryFacade.PoiEntry homePoi = null;
        MemoryFacade.PoiEntry storagePoi = null;
        MemoryFacade.PoiEntry farmPoi = null;
        boolean hasExploredNearby = false;

        for (MemoryFacade.PoiEntry poi : reliablePois) {
            switch (poi.kind()) {
                case "home" -> { if (homePoi == null) homePoi = poi; }
                case "storage", "chest" -> { if (storagePoi == null) storagePoi = poi; }
                case "farm" -> { if (farmPoi == null) farmPoi = poi; }
                case "explored" -> hasExploredNearby = true;
            }
        }

        // (a) 밤 + 적 있음 + home POI → goto_home 부스트
        if (homePoi != null && !context.isDaytime() && context.hasHostilesNearby()) {
            float conf = memory.poiConfidence(homePoi.label());
            float boostedFeasibility = Math.min(1.0f, 0.5f + conf * 0.4f);
            String args = String.format("x=%d,y=%d,z=%d",
                    homePoi.pos().getX(), homePoi.pos().getY(), homePoi.pos().getZ());
            poiCandidates.add(buildCandidateWithArgs(
                    "goto", GoalCategory.REGROUP, args,
                    "밤 + 적 감지, 기억된 집으로 복귀 (POI 기반)",
                    0.6f, 0.7f, boostedFeasibility, ControlArbiter.Priority.TASK,
                    tick, List.of("poi_home=" + homePoi.label(),
                            "poi_conf=" + String.format("%.2f", conf),
                            "daytime=false", "hostiles=" + context.hostileCount())));
        }

        // (b) storage POI + 인벤토리 거의 가득 참 → store_items
        if (storagePoi != null && context.inventoryEmptySlots() < 4) {
            String args = String.format("x=%d,y=%d,z=%d",
                    storagePoi.pos().getX(), storagePoi.pos().getY(), storagePoi.pos().getZ());
            poiCandidates.add(buildCandidateWithArgs(
                    "store", GoalCategory.ORGANIZE, args,
                    "인벤토리 부족 + 기억된 저장소로 정리 (POI 기반)",
                    0.4f, 0.6f, 0.8f, ControlArbiter.Priority.TASK,
                    tick, List.of("poi_storage=" + storagePoi.label(),
                            "emptySlots=" + context.inventoryEmptySlots())));
        }

        // (c) farm POI + 식량 부족 → harvest_crops
        if (farmPoi != null && context.foodLevel() < 10) {
            String args = String.format("x=%d,y=%d,z=%d",
                    farmPoi.pos().getX(), farmPoi.pos().getY(), farmPoi.pos().getZ());
            poiCandidates.add(buildCandidateWithArgs(
                    "harvest_crops", GoalCategory.SUPPLY, args,
                    "식량 부족 + 기억된 농장에서 수확 (POI 기반)",
                    0.4f, 0.6f, 0.75f, ControlArbiter.Priority.TASK,
                    tick, List.of("poi_farm=" + farmPoi.label(),
                            "hunger=" + context.foodLevel())));
        }

        // (d) 주변에 explored POI 없음 → explore 후보
        // 플레이어 근처에서는 urgency/utility를 낮춤 (follow가 우선되도록)
        if (!hasExploredNearby && !context.hasHostilesNearby()) {
            float exploreUrgency = context.playerNearby() ? 0.1f : 0.3f;
            float exploreUtility = context.playerNearby() ? 0.25f : 0.5f;
            poiCandidates.add(buildCandidate(
                    "explore", GoalCategory.EXPLORE,
                    "미탐색 지역 발견, 탐색 권장 (POI 기반)",
                    exploreUrgency, exploreUtility, 0.85f, ControlArbiter.Priority.IDLE,
                    tick, List.of("no_explored_poi_nearby")));
        }

        return poiCandidates;
    }

    private IntentCandidate buildCandidateWithArgs(String skillName, GoalCategory category,
                                                    String args, String description,
                                                    float urgency, float utility,
                                                    float feasibility, ControlArbiter.Priority priority,
                                                    long tick, List<String> evidence) {
        Intent intent = Intent.builder(IntentType.AUTONOMOUS)
                .skillName(skillName)
                .args(args)
                .description(description)
                .goalCategory(category)
                .generationReason(description)
                .priority(priority)
                .score(new IntentScore(
                        urgency, utility, feasibility, 0.1f,
                        0, 0, 0, 0, 0))
                .createdTick(tick)
                .expirationTick(tick + 2400)
                .build();
        return new IntentCandidate(intent, intent.score(), evidence);
    }

    public void setActive(boolean active) { this.active = active; }
}
