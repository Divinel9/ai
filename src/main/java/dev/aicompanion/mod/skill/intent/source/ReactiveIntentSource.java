package dev.aicompanion.mod.skill.intent.source;

import dev.aicompanion.mod.memory.runtime.MemoryFacade;
import dev.aicompanion.mod.skill.ControlArbiter;
import dev.aicompanion.mod.skill.intent.*;

import java.util.ArrayList;
import java.util.List;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * 위험/생존 반사 의도를 생성하는 소스.
 * <p>
 * 체력/허기 위기, 적 근접, 환경 위험 등을 감지하여
 * 즉각적인 반응 intent를 생성한다.
 * <p>
 * 기존 AutonomousBehaviorController의 DANGER/HEALTH_LOW/HUNGER 트리거 로직을 통합.
 * Safety reflex는 AutonomyLoop.onSafetyReflex()를 통해 즉시 삽입되기도 하고,
 * autonomy cadence에서도 후보를 생성한다.
 */
public final class ReactiveIntentSource implements IntentSource {

    // ── 임계값 (AutonomousBehaviorController 기존 값 통합) ──────────────
    private static final float HEALTH_CRITICAL = 6.0f;   // 3 hearts
    private static final float HEALTH_LOW = 10.0f;        // 5 hearts
    private static final float HEALTH_RATIO_CRITICAL = 0.3f; // 기존 AutonomousBehaviorController 기준
    private static final int HUNGER_CRITICAL = 6;
    private static final int HUNGER_LOW = 10;
    private static final int HOSTILE_FLEE_THRESHOLD = 3;
    private static final int HOSTILE_DEFEND_THRESHOLD = 1;

    // ── 추가 위험 감지 임계값 ──────────────────────────────────────────────
    private static final int INVENTORY_FULL_THRESHOLD = 2;  // freeSlots < 2이면 가득 참 경고
    private static final int TOOL_DURABILITY_WARN_PCT = 10; // 도구 내구도 10% 이하 경고

    // ── Cooldown ──────────────────────────────────────────────────────────
    private boolean active = true;
    private long lastFleeIntentTick = -1000;
    private long lastDefendIntentTick = -1000;
    private long lastEatIntentTick = -1000;
    private long lastNightAlertTick = -1000;
    private long lastPlayerHelpTick = -1000;
    private long lastFallWarnTick = -1000;
    private long lastFluidWarnTick = -1000;
    private long lastToolWarnTick = -1000;
    private long lastInvFullTick = -1000;
    private static final int FLEE_COOLDOWN = 100;    // 5초
    private static final int DEFEND_COOLDOWN = 60;   // 3초
    private static final int EAT_COOLDOWN = 200;     // 10초
    private static final int NIGHT_ALERT_COOLDOWN = 600; // 30초
    private static final int PLAYER_HELP_COOLDOWN = 200; // 10초
    private static final int FALL_WARN_COOLDOWN = 40;    // 2초
    private static final int FLUID_WARN_COOLDOWN = 60;   // 3초
    private static final int TOOL_WARN_COOLDOWN = 400;   // 20초
    private static final int INV_FULL_COOLDOWN = 600;    // 30초

    // ── 낙하 감지용 이전 Y좌표 ──────────────────────────────────────────
    private int previousY = Integer.MIN_VALUE;

    @Override
    public IntentType type() { return IntentType.SURVIVAL_REFLEX; }

    @Override
    public String name() { return "ReactiveIntentSource"; }

    @Override
    public boolean isActive() { return active; }

    @Override
    public int cooldownTicks() { return 10; } // 0.5초마다

    @Override
    public List<IntentCandidate> generateCandidates(IntentSourceContext context) {
        List<IntentCandidate> candidates = new ArrayList<>();
        long tick = context.tick();

        // ── 1. 체력 위기 → 먹기 (SAFETY priority) ────────────────────
        float healthRatio = context.companionMaxHealth() > 0
                ? context.companionHealth() / context.companionMaxHealth() : 1.0f;

        if (context.companionHealth() < HEALTH_CRITICAL || healthRatio < HEALTH_RATIO_CRITICAL) {
            if (tick - lastEatIntentTick > EAT_COOLDOWN) {
                candidates.add(eatIntent(context, 0.95f, ControlArbiter.Priority.SAFETY));
                lastEatIntentTick = tick;
            }
        } else if (context.companionHealth() < HEALTH_LOW) {
            if (tick - lastEatIntentTick > EAT_COOLDOWN) {
                candidates.add(eatIntent(context, 0.6f, ControlArbiter.Priority.REACTIVE));
                lastEatIntentTick = tick;
            }
        }

        // ── 2. 허기 위기 → 먹기 ──────────────────────────────────────
        if (context.foodLevel() < HUNGER_CRITICAL) {
            if (tick - lastEatIntentTick > EAT_COOLDOWN) {
                candidates.add(eatIntent(context, 0.7f, ControlArbiter.Priority.REACTIVE));
                lastEatIntentTick = tick;
            }
        }

        // ── 3. 적 다수 근접 → 도주 (SAFETY) ──────────────────────────
        if (context.hasHostilesNearby() && context.hostileCount() >= HOSTILE_FLEE_THRESHOLD) {
            if (tick - lastFleeIntentTick > FLEE_COOLDOWN) {
                candidates.add(fleeIntent(context));
                lastFleeIntentTick = tick;
            }
        }

        // ── 4. 적 소수 근접 → 방어 (REACTIVE) ────────────────────────
        if (context.hasHostilesNearby()
                && context.hostileCount() >= HOSTILE_DEFEND_THRESHOLD
                && context.hostileCount() < HOSTILE_FLEE_THRESHOLD
                && context.companionHealth() > HEALTH_LOW) {
            if (tick - lastDefendIntentTick > DEFEND_COOLDOWN) {
                candidates.add(defendIntent(context));
                lastDefendIntentTick = tick;
            }
        }

        // ── 5. 체력 매우 낮음 + 적 있음 → 도주 (SAFETY) ──────────────
        if (context.companionHealth() < HEALTH_CRITICAL && context.hasHostilesNearby()) {
            candidates.add(fleeIntent(context));
        }

        // ── 6. 밤 + 적 있음 → 복귀 경고 (REACTIVE) ───────────────────
        if (!context.isDaytime() && context.hasHostilesNearby()
                && tick - lastNightAlertTick > NIGHT_ALERT_COOLDOWN) {
            candidates.add(nightRetreatIntent(context));
            lastNightAlertTick = tick;
        }

        // ── 7. 플레이어 체력 위기 → 도움 (REACTIVE) ──────────────────
        // SharedTruth에서 플레이어 체력 정보를 가져올 수 있으면 사용
        if (context.sharedTruth() != null && context.playerNearby()) {
            try {
                // SharedTruth에 ownerHealth가 있으면 활용
                // 없으면 skip (기존 코드에 의존하지 않음)
                if (context.playerDistance() < 15 && context.hasHostilesNearby()
                        && tick - lastPlayerHelpTick > PLAYER_HELP_COOLDOWN) {
                    candidates.add(playerAssistIntent(context));
                    lastPlayerHelpTick = tick;
                }
            } catch (Exception ignored) {
                AiCompanionMod.LOGGER.debug("[ReactiveIntentSource] Swallowed exception", ignored); // SharedTruth 접근 실패 시 무시
            }
        }

        // ── 8. 낙하 위험: Y좌표 감소 중 감지 → 정지 (SAFETY) ───────────
        // TODO: 발 아래 블록(air) 정보는 HotState에 없으므로 Y좌표 감소로 대체.
        //       향후 HotState에 blockBelowFeet 필드를 추가하면 정확한 낙하 판단 가능.
        if (context.hotState() != null) {
            int currentY = context.hotState().y();
            if (previousY != Integer.MIN_VALUE && currentY < previousY - 1) {
                // Y좌표가 2 이상 감소 = 낙하 중
                if (tick - lastFallWarnTick > FALL_WARN_COOLDOWN) {
                    candidates.add(fallDangerIntent(context, previousY - currentY));
                    lastFallWarnTick = tick;
                }
            }
            previousY = currentY;
        }

        // ── 9. 물/용암 위험: inventorySummary 또는 biome 기반 감지 ──────
        // TODO: 발 아래 블록(water/lava) 정보는 HotState에 없음.
        //       현재는 biome 이름에 "lava"가 포함되는 경우(네더 등)만 감지.
        //       향후 HotState에 fluidAtFeet 필드를 추가하면 정확한 감지 가능.
        if (context.hotState() != null) {
            String biome = context.currentBiome();
            if (biome != null && (biome.contains("lava") || biome.contains("basalt_deltas"))) {
                if (tick - lastFluidWarnTick > FLUID_WARN_COOLDOWN) {
                    candidates.add(fluidDangerIntent(context, "lava_biome"));
                    lastFluidWarnTick = tick;
                }
            }
        }

        // ── 10. 도구 내구도 경고: equipped 항목에서 % 파싱 (REACTIVE) ────
        if (context.hotState() != null) {
            int toolPct = parseEquippedDurabilityPercent(context.hotState().inventorySummary());
            if (toolPct >= 0 && toolPct <= TOOL_DURABILITY_WARN_PCT) {
                if (tick - lastToolWarnTick > TOOL_WARN_COOLDOWN) {
                    candidates.add(toolDurabilityIntent(context, toolPct));
                    lastToolWarnTick = tick;
                }
            }
        }

        // ── 11. 인벤토리 가득 참 경고 → 수납 (IDLE) ────────────────────
        if (context.inventoryEmptySlots() < INVENTORY_FULL_THRESHOLD) {
            if (tick - lastInvFullTick > INV_FULL_COOLDOWN) {
                candidates.add(inventoryFullIntent(context));
                lastInvFullTick = tick;
            }
        }

        return candidates;
    }

    // ── Intent 팩토리 ────────────────────────────────────────────────────

    private IntentCandidate eatIntent(IntentSourceContext context, float urgency,
                                      ControlArbiter.Priority priority) {
        Intent intent = Intent.builder(IntentType.SURVIVAL_REFLEX)
                .skillName("eat")
                .description("체력/허기 회복 필요")
                .goalCategory(GoalCategory.SURVIVAL)
                .priority(priority)
                .score(IntentScore.safetyReflex(urgency, 0.1f))
                .createdTick(context.tick())
                .expirationTick(context.tick() + 200) // 10초
                .build();
        return new IntentCandidate(intent, intent.score(),
                List.of("health=" + context.companionHealth(),
                        "maxHealth=" + context.companionMaxHealth(),
                        "hunger=" + context.foodLevel()));
    }

    private IntentCandidate fleeIntent(IntentSourceContext context) {
        float urgency = Math.min(1.0f, context.hostileCount() * 0.25f);
        Intent intent = Intent.builder(IntentType.SURVIVAL_REFLEX)
                .skillName("flee")
                .description("적 " + context.hostileCount() + "마리 근접으로 도주")
                .goalCategory(GoalCategory.SURVIVAL)
                .priority(ControlArbiter.Priority.SAFETY)
                .score(IntentScore.safetyReflex(urgency, 0.8f))
                .threatType("hostile_group")
                .threatLevel(urgency)
                .createdTick(context.tick())
                .expirationTick(context.tick() + 100) // 5초
                .build();
        return new IntentCandidate(intent, intent.score(),
                List.of("hostiles=" + context.hostileCount(),
                        "health=" + context.companionHealth()));
    }

    private IntentCandidate defendIntent(IntentSourceContext context) {
        float urgency = Math.min(0.8f, context.hostileCount() * 0.3f);
        Intent intent = Intent.builder(IntentType.SURVIVAL_REFLEX)
                .skillName("defend")
                .description("적 " + context.hostileCount() + "마리 근접, 방어")
                .goalCategory(GoalCategory.SURVIVAL)
                .priority(ControlArbiter.Priority.REACTIVE)
                .score(IntentScore.safetyReflex(urgency, 0.4f))
                .threatType("hostile_nearby")
                .threatLevel(urgency)
                .createdTick(context.tick())
                .expirationTick(context.tick() + 200) // 10초
                .build();
        return new IntentCandidate(intent, intent.score(),
                List.of("hostiles=" + context.hostileCount(),
                        "health=" + context.companionHealth()));
    }

    private IntentCandidate nightRetreatIntent(IntentSourceContext context) {
        Intent intent = Intent.builder(IntentType.REACTIVE)
                .skillName("goto")
                .description("밤 + 위험, 안전한 곳으로 복귀")
                .goalCategory(GoalCategory.REGROUP)
                .priority(ControlArbiter.Priority.REACTIVE)
                .score(new IntentScore(
                        0.5f, 0.5f, 0.5f, 0.3f,
                        0, 0, 0, 0, 0))
                .createdTick(context.tick())
                .expirationTick(context.tick() + 600) // 30초
                .build();
        return new IntentCandidate(intent, intent.score(),
                List.of("daytime=false", "hostiles=" + context.hostileCount()));
    }

    private IntentCandidate playerAssistIntent(IntentSourceContext context) {
        Intent intent = Intent.builder(IntentType.REACTIVE)
                .skillName("defend")
                .description("플레이어 근처 전투 지원")
                .goalCategory(GoalCategory.ASSIST_PLAYER)
                .priority(ControlArbiter.Priority.REACTIVE)
                .score(new IntentScore(
                        0.6f, 0.7f, 0.8f, 0.3f,
                        0, 0, 0, 0, 0.3f))
                .createdTick(context.tick())
                .expirationTick(context.tick() + 200) // 10초
                .build();
        return new IntentCandidate(intent, intent.score(),
                List.of("playerDist=" + String.format("%.1f", context.playerDistance()),
                        "hostiles=" + context.hostileCount()));
    }

    // ── 추가 위험 감지 Intent 팩토리 ─────────────────────────────────────

    private IntentCandidate fallDangerIntent(IntentSourceContext context, int deltaY) {
        Intent intent = Intent.builder(IntentType.SURVIVAL_REFLEX)
                .skillName("stay")
                .description("낙하 감지 (Y " + deltaY + " 블록 하강), 즉시 정지")
                .goalCategory(GoalCategory.SURVIVAL)
                .priority(ControlArbiter.Priority.SAFETY)
                .score(IntentScore.safetyReflex(0.9f, 0.7f))
                .threatType("falling")
                .threatLevel(Math.min(1.0f, deltaY * 0.15f))
                .createdTick(context.tick())
                .expirationTick(context.tick() + 40) // 2초
                .build();
        return new IntentCandidate(intent, intent.score(),
                List.of("deltaY=" + deltaY,
                        "y=" + context.hotState().y()));
    }

    private IntentCandidate fluidDangerIntent(IntentSourceContext context, String fluidType) {
        Intent intent = Intent.builder(IntentType.SURVIVAL_REFLEX)
                .skillName("flee")
                .description(fluidType + " 위험 지역, 도주")
                .goalCategory(GoalCategory.SURVIVAL)
                .priority(ControlArbiter.Priority.SAFETY)
                .score(IntentScore.safetyReflex(0.85f, 0.6f))
                .threatType("fluid_hazard")
                .threatLevel(0.8f)
                .createdTick(context.tick())
                .expirationTick(context.tick() + 100) // 5초
                .build();
        return new IntentCandidate(intent, intent.score(),
                List.of("fluidType=" + fluidType,
                        "biome=" + context.currentBiome()));
    }

    private IntentCandidate toolDurabilityIntent(IntentSourceContext context, int durabilityPct) {
        Intent intent = Intent.builder(IntentType.REACTIVE)
                .skillName("equip_best_weapon")
                .description("도구 내구도 " + durabilityPct + "% — 교체 필요")
                .goalCategory(GoalCategory.SUPPLY)
                .priority(ControlArbiter.Priority.REACTIVE)
                .score(new IntentScore(
                        0.5f, 0.6f, 0.7f, 0.1f,
                        0, 0, 0, 0, 0))
                .createdTick(context.tick())
                .expirationTick(context.tick() + 400) // 20초
                .build();
        return new IntentCandidate(intent, intent.score(),
                List.of("durability=" + durabilityPct + "%",
                        "inventory=" + context.hotState().inventorySummary()));
    }

    private IntentCandidate inventoryFullIntent(IntentSourceContext context) {
        Intent intent = Intent.builder(IntentType.REACTIVE)
                .skillName("store")
                .description("인벤토리 거의 가득 참 (빈 슬롯 " + context.inventoryEmptySlots() + ")")
                .goalCategory(GoalCategory.ORGANIZE)
                .priority(ControlArbiter.Priority.IDLE)
                .score(new IntentScore(
                        0.3f, 0.5f, 0.4f, 0.1f,
                        0, 0, 0, 0, 0))
                .createdTick(context.tick())
                .expirationTick(context.tick() + 600) // 30초
                .build();
        return new IntentCandidate(intent, intent.score(),
                List.of("freeSlots=" + context.inventoryEmptySlots()));
    }

    // ── 유틸: inventorySummary에서 장착 도구의 내구도 % 파싱 ────────────

    /**
     * inventorySummary의 [equipped] 섹션에서 hand=item(XX%) 형태의 내구도를 파싱.
     * @return 내구도 퍼센트 (0-100), 파싱 실패 시 -1
     */
    private static int parseEquippedDurabilityPercent(String inventorySummary) {
        if (inventorySummary == null || !inventorySummary.contains("[equipped]")) {
            return -1;
        }
        try {
            // "hand=item(XX%)" 패턴에서 XX 추출
            int handIdx = inventorySummary.indexOf("hand=");
            if (handIdx < 0) return -1;
            int pctEnd = inventorySummary.indexOf("%)", handIdx);
            if (pctEnd < 0) return -1;
            int pctStart = inventorySummary.lastIndexOf('(', pctEnd);
            if (pctStart < 0) return -1;
            String pctStr = inventorySummary.substring(pctStart + 1, pctEnd);
            return Integer.parseInt(pctStr.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public void setActive(boolean active) { this.active = active; }
}
