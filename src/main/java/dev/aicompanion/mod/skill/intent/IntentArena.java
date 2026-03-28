package dev.aicompanion.mod.skill.intent;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.skill.intent.source.IntentSource;
import dev.aicompanion.mod.skill.intent.source.IntentSourceContext;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Collectors;

/**
 * 자율판단의 중심 경쟁장.
 * <p>
 * 여러 IntentSource에서 후보를 수집하고, 점수 기반으로 경쟁시켜
 * 최선의 의도를 선택한다.
 * <p>
 * <b>핵심 규칙:</b>
 * <ul>
 *   <li>Player hot path의 일반 전처리기가 아님 — autonomy loop 전용</li>
 *   <li>Player/Reactive intent는 즉시 삽입 가능 (full competition 없이)</li>
 *   <li>Full competition은 autonomy cadence에서만 실행</li>
 * </ul>
 */
public final class IntentArena {

    private static final int MAX_ACTIVE_INTENTS = 20;
    private static final int MAX_HISTORY = 50;
    private static final float HYSTERESIS_BONUS = 0.08f;

    private final List<IntentSource> sources = new ArrayList<>();
    private final List<Intent> activeIntents = new ArrayList<>();
    private final Deque<IntentTrace> traceHistory = new ArrayDeque<>();
    private Intent currentlySelected;

    // Player/Reactive intent 즉시 삽입용 큐 (thread-safe)
    private final ConcurrentLinkedQueue<Intent> instantInsertQueue = new ConcurrentLinkedQueue<>();

    private boolean enabled = true;

    // ── Source 관리 ──────────────────────────────────────────────────────

    public void registerSource(IntentSource source) {
        sources.add(source);
        AiCompanionMod.LOGGER.info("[IntentArena] Registered source: {}", source.name());
    }

    public void unregisterSource(IntentSource source) {
        sources.remove(source);
    }

    // ── 즉시 삽입 (Player/Reactive — hot path에서 호출 가능) ─────────────

    /**
     * Player command나 Safety reflex를 즉시 삽입한다.
     * Full competition을 돌리지 않고 큐에 넣는다.
     * 다음 evaluate() 시 우선 처리된다.
     */
    public void insertImmediate(Intent intent) {
        instantInsertQueue.add(intent);
    }

    // ── 메인 평가 (autonomy loop cadence에서만 호출) ─────────────────────

    /**
     * 전체 의도 경쟁을 수행한다.
     * autonomy loop cadence에서만 호출되어야 한다.
     * Player hot path에서 호출 금지.
     *
     * @return 선택 결과 (선택된 intent, suspended, dropped)
     */
    public IntentSelectionResult evaluate(IntentSourceContext context) {
        if (!enabled) {
            return new IntentSelectionResult(currentlySelected, List.of(), Map.of(), context.tick());
        }

        long startNanos = System.nanoTime();
        long tick = context.tick();

        // 1. 즉시 삽입된 intent 처리
        processInstantInserts(tick);

        // 2. 만료/무효 intent 제거
        expireAndClean(tick);

        // 3. 각 source에서 후보 수집
        List<IntentCandidate> allCandidates = collectCandidates(context);

        // 4. 기존 active intent도 후보에 포함 (hysteresis)
        addActiveAsCandidate(allCandidates, tick);

        // 5. 중복 병합
        allCandidates = mergeDuplicates(allCandidates);

        // 6. 점수 기반 정렬
        allCandidates.sort(Comparator.comparingDouble(IntentCandidate::aggregateScore).reversed());

        // 7. 최고 점수 선택
        IntentCandidate best = allCandidates.isEmpty() ? null : allCandidates.get(0);

        // 8. 선택 결과 구성
        Intent selected = best != null ? best.intent() : null;
        Map<Intent, String> droppedWithReasons = new LinkedHashMap<>();
        List<Intent> suspended = new ArrayList<>();

        if (selected != null) {
            selected.select(tick);
            selected.updateScore(best.score(), tick);

            // 현재 선택과 다른 intent는 suspend 또는 drop
            for (Intent active : activeIntents) {
                if (active.id().equals(selected.id())) continue;
                if (active.state() == IntentState.SELECTED || active.state() == IntentState.RESUMED) {
                    if (shouldSuspend(active, selected)) {
                        active.suspend(tick, "preempted by " + selected.description());
                        suspended.add(active);
                    }
                }
            }

            // 새 intent면 active에 추가
            if (activeIntents.stream().noneMatch(i -> i.id().equals(selected.id()))) {
                activeIntents.add(selected);
            }

            // 탈락 intent 기록
            for (int i = 1; i < allCandidates.size(); i++) {
                Intent dropped = allCandidates.get(i).intent();
                if (!dropped.id().equals(selected.id())) {
                    droppedWithReasons.put(dropped, String.format(
                            "score=%.3f < selected=%.3f",
                            allCandidates.get(i).aggregateScore(), best.aggregateScore()));
                }
            }
        }

        currentlySelected = selected;

        // Active intent 수 제한
        trimActiveIntents(tick);

        // Starvation 방지
        preventStarvation(tick);

        // Trace 기록
        long durationNanos = System.nanoTime() - startNanos;
        IntentTrace trace = new IntentTrace(
                tick, allCandidates, selected,
                selected != null ? "highest_score" : "no_candidates",
                droppedWithReasons, List.of(), List.of(), durationNanos);
        recordTrace(trace);

        if (durationNanos > 5_000_000) { // 5ms 경고
            AiCompanionMod.LOGGER.warn("[IntentArena] evaluate took {}ms (threshold 5ms)",
                    durationNanos / 1_000_000.0);
        }

        return new IntentSelectionResult(selected, suspended, droppedWithReasons, tick);
    }

    // ── 내부 로직 ────────────────────────────────────────────────────────

    private void processInstantInserts(long tick) {
        Intent instant;
        while ((instant = instantInsertQueue.poll()) != null) {
            // Player/Safety intent는 즉시 active에 추가
            activeIntents.add(instant);

            // Player command가 오면 현재 autonomous/commitment를 suspend
            if (instant.type() == IntentType.PLAYER_COMMAND) {
                for (Intent active : activeIntents) {
                    if (active.id().equals(instant.id())) continue;
                    if (active.isActive() && (active.type() == IntentType.AUTONOMOUS
                            || active.type() == IntentType.COMMITMENT)) {
                        active.suspend(tick, "player command arrived");
                    }
                }
                currentlySelected = instant;
            }
            // Safety reflex는 모든 것을 suspend
            if (instant.type() == IntentType.SURVIVAL_REFLEX) {
                for (Intent active : activeIntents) {
                    if (active.id().equals(instant.id())) continue;
                    if (active.isActive()) {
                        active.suspend(tick, "safety reflex");
                    }
                }
                currentlySelected = instant;
            }
        }
    }

    private void expireAndClean(long tick) {
        Iterator<Intent> it = activeIntents.iterator();
        while (it.hasNext()) {
            Intent intent = it.next();
            if (intent.isExpired(tick)) {
                intent.expire(tick);
            }
            if (intent.isTerminal()) {
                it.remove();
            }
        }
    }

    private List<IntentCandidate> collectCandidates(IntentSourceContext context) {
        List<IntentCandidate> all = new ArrayList<>();
        for (IntentSource source : sources) {
            if (!source.isActive()) continue;
            try {
                List<IntentCandidate> candidates = source.generateCandidates(context);
                if (candidates != null) {
                    all.addAll(candidates);
                }
            } catch (Exception e) {
                AiCompanionMod.LOGGER.error("[IntentArena] Source {} failed: {}",
                        source.name(), e.getMessage());
                // 에러 격리: 한 source 실패가 전체를 막지 않음
            }
        }
        return all;
    }

    private void addActiveAsCandidate(List<IntentCandidate> candidates, long tick) {
        if (currentlySelected != null && currentlySelected.isActive()) {
            // 현재 선택된 intent에 hysteresis bonus
            IntentScore boosted = new IntentScore(
                    Math.min(1f, currentlySelected.score().urgency() + HYSTERESIS_BONUS),
                    currentlySelected.score().utility(),
                    currentlySelected.score().feasibility(),
                    currentlySelected.score().risk(),
                    currentlySelected.score().commitmentPressure(),
                    currentlySelected.score().noveltyPenalty(),
                    currentlySelected.score().repetitionPenalty(),
                    currentlySelected.score().memorySupport(),
                    currentlySelected.score().playerPriorityModifier()
            );
            // 이미 candidates에 같은 intent가 없으면 추가
            boolean alreadyPresent = candidates.stream()
                    .anyMatch(c -> c.intent().id().equals(currentlySelected.id()));
            if (!alreadyPresent) {
                candidates.add(new IntentCandidate(currentlySelected, boosted, List.of("hysteresis")));
            }
        }
    }

    private List<IntentCandidate> mergeDuplicates(List<IntentCandidate> candidates) {
        if (candidates.size() <= 1) return candidates;
        List<IntentCandidate> merged = new ArrayList<>();
        Set<UUID> seen = new HashSet<>();
        for (IntentCandidate c : candidates) {
            boolean isDup = false;
            IntentCandidate toReplace = null;
            for (IntentCandidate m : merged) {
                if (c.intent().isDuplicateOf(m.intent())) {
                    isDup = true;
                    if (c.aggregateScore() > m.aggregateScore()) {
                        toReplace = m;
                    }
                    break;
                }
            }
            // for-loop 밖에서 수정 (ConcurrentModificationException 방지)
            if (toReplace != null) {
                merged.remove(toReplace);
                merged.add(c);
                seen.add(c.intent().id());
            }
            if (!isDup && seen.add(c.intent().id())) {
                merged.add(c);
            }
        }
        return merged;
    }

    private boolean shouldSuspend(Intent active, Intent newSelected) {
        // 같은 priority면 suspend 안 함 (교체만)
        return newSelected.priority().rank() <= active.priority().rank();
    }

    private void trimActiveIntents(long tick) {
        while (activeIntents.size() > MAX_ACTIVE_INTENTS) {
            // 가장 오래되고 점수 낮은 것 제거
            Intent oldest = activeIntents.stream()
                    .filter(i -> i.isActive() && i != currentlySelected)
                    .min(Comparator.comparingDouble(i -> i.score().aggregate()))
                    .orElse(null);
            if (oldest != null) {
                oldest.drop(tick, "arena trimmed");
                activeIntents.remove(oldest);
            } else {
                break;
            }
        }
    }

    private void preventStarvation(long tick) {
        // Commitment intent가 너무 오래 suspended면 urgency 증가시켜 복귀 기회 부여
        for (Intent intent : activeIntents) {
            if (intent.type() == IntentType.COMMITMENT
                    && intent.state() == IntentState.SUSPENDED
                    && tick - intent.lastUpdatedTick() > 1200) { // 1분 이상 suspended
                IntentScore boosted = new IntentScore(
                        Math.min(1f, intent.score().urgency() + 0.1f),
                        intent.score().utility(),
                        intent.score().feasibility(),
                        intent.score().risk(),
                        Math.min(1f, intent.score().commitmentPressure() + 0.15f),
                        intent.score().noveltyPenalty(),
                        intent.score().repetitionPenalty(),
                        intent.score().memorySupport(),
                        intent.score().playerPriorityModifier()
                );
                intent.updateScore(boosted, tick);
            }
        }
    }

    private void recordTrace(IntentTrace trace) {
        traceHistory.addLast(trace);
        while (traceHistory.size() > MAX_HISTORY) {
            traceHistory.removeFirst();
        }
        AiCompanionMod.LOGGER.debug(trace.toLogLine());
    }

    // ── 외부 이벤트 수신 ─────────────────────────────────────────────────

    /** 현재 intent가 완료됨 */
    public void onIntentCompleted(UUID intentId, long tick) {
        activeIntents.stream()
                .filter(i -> i.id().equals(intentId))
                .findFirst()
                .ifPresent(i -> i.complete(tick));
    }

    /** 현재 intent가 실패함 */
    public void onIntentFailed(UUID intentId, long tick, String reason) {
        activeIntents.stream()
                .filter(i -> i.id().equals(intentId))
                .findFirst()
                .ifPresent(i -> i.drop(tick, "failed: " + reason));
    }

    /** Suspended intent 중 조건이 맞는 것을 resume */
    public void tryResumeSuspended(long tick) {
        // Player command가 끝났으면 suspended autonomous/commitment를 resume
        boolean playerActive = activeIntents.stream()
                .anyMatch(i -> i.type() == IntentType.PLAYER_COMMAND && i.isActive());
        if (!playerActive) {
            activeIntents.stream()
                    .filter(i -> i.state() == IntentState.SUSPENDED)
                    .max(Comparator.comparingDouble(i -> i.score().aggregate()))
                    .ifPresent(i -> i.resume(tick));
        }
    }

    // ── 상태 조회 ────────────────────────────────────────────────────────

    public Intent currentlySelected() { return currentlySelected; }

    public List<Intent> activeIntents() { return Collections.unmodifiableList(activeIntents); }

    public List<IntentTrace> recentTraces() { return List.copyOf(traceHistory); }

    public boolean isEnabled() { return enabled; }

    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public int activeCount() { return activeIntents.size(); }

    public int sourceCount() { return sources.size(); }

    public String statusSummary() {
        String selected = currentlySelected != null
                ? currentlySelected.toString()
                : "NONE";
        long activeCount = activeIntents.stream().filter(Intent::isActive).count();
        long suspendedCount = activeIntents.stream()
                .filter(i -> i.state() == IntentState.SUSPENDED).count();
        return String.format("IntentArena[selected=%s active=%d suspended=%d sources=%d]",
                selected, activeCount, suspendedCount, sources.size());
    }
}
