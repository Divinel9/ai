package dev.aicompanion.mod.skill.intent.source;

import dev.aicompanion.mod.memory.runtime.MemoryFacade;
import dev.aicompanion.mod.skill.ControlArbiter;
import dev.aicompanion.mod.skill.intent.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 약속 이행, 미완료 작업 재개 의도를 생성하는 소스.
 * <p>
 * MemoryFacade의 promise ledger, item ledger를 기반으로
 * 이행/재개 intent를 생성한다.
 */
public final class CommitmentIntentSource implements IntentSource {

    private static final int MAX_COMMITMENT_INTENTS = 3;

    private boolean active = true;

    @Override
    public IntentType type() { return IntentType.COMMITMENT; }

    @Override
    public String name() { return "CommitmentIntentSource"; }

    @Override
    public boolean isActive() { return active; }

    @Override
    public int cooldownTicks() { return 40; } // 2초마다

    @Override
    public List<IntentCandidate> generateCandidates(IntentSourceContext context) {
        List<IntentCandidate> candidates = new ArrayList<>();
        MemoryFacade memory = context.memoryFacade();
        if (memory == null) return candidates;

        long tick = context.tick();

        // 1. 미이행 약속 → commitment intent
        List<MemoryFacade.PromiseEntry> unfulfilled = memory.unfulfilledPromises();
        for (MemoryFacade.PromiseEntry promise : unfulfilled) {
            if (candidates.size() >= MAX_COMMITMENT_INTENTS) break;

            long ageTicks = tick - promise.recordedTick();
            // 오래될수록 urgency 증가 (최대 0.9)
            float urgency = Math.min(0.9f, 0.3f + (ageTicks / 12000f) * 0.6f);

            candidates.add(createPromiseIntent(
                    promise.text(), promise.text(), urgency, tick));
        }

        // 2. 미완료 작업 재개 → commitment intent
        List<MemoryFacade.UnfinishedTask> tasks = memory.unfinishedTasks();
        for (MemoryFacade.UnfinishedTask task : tasks) {
            if (candidates.size() >= MAX_COMMITMENT_INTENTS) break;
            candidates.add(createResumeTaskIntent(task.skillName(),
                    task.description() != null ? task.description() : task.skillName(),
                    tick));
        }

        // 3. 빌린 아이템 반환 → commitment intent
        MemoryFacade.AutonomyMemory autonomyMem = memory.getForAutonomy();
        Map<String, Integer> borrowed = autonomyMem.borrowedItems();
        for (Map.Entry<String, Integer> entry : borrowed.entrySet()) {
            if (candidates.size() >= MAX_COMMITMENT_INTENTS) break;

            String item = entry.getKey();
            int count = entry.getValue();
            if (count <= 0) continue;

            Intent intent = Intent.builder(IntentType.COMMITMENT)
                    .skillName("give_item")
                    .args(item)
                    .description("빌린 아이템 반환: " + item + " x" + count)
                    .goalCategory(GoalCategory.PROMISE)
                    .priority(ControlArbiter.Priority.TASK)
                    .score(new IntentScore(
                            0.4f, 0.6f, 0.7f, 0.05f,
                            0.5f, 0, 0, 0.4f, 0))
                    .createdTick(tick)
                    .expirationTick(tick + 12000)
                    .build();
            candidates.add(new IntentCandidate(intent, intent.score(),
                    List.of("borrowed=" + item + ":" + count)));
        }

        return candidates;
    }

    /**
     * 약속 이행 intent를 생성하는 팩토리 메서드.
     */
    public static IntentCandidate createPromiseIntent(String promiseId, String description,
                                                       float urgency, long tick) {
        Intent intent = Intent.builder(IntentType.COMMITMENT)
                .description("약속 이행: " + description)
                .promiseId(promiseId)
                .goalCategory(GoalCategory.PROMISE)
                .priority(ControlArbiter.Priority.TASK)
                .score(new IntentScore(
                        urgency, 0.7f, 0.8f, 0.1f,
                        urgency, 0, 0, 0.5f, 0))
                .createdTick(tick)
                .expirationTick(tick + 12000)
                .build();
        return new IntentCandidate(intent, intent.score(),
                List.of("promise=" + promiseId));
    }

    /**
     * 미완료 작업 재개 intent를 생성하는 팩토리 메서드.
     */
    public static IntentCandidate createResumeTaskIntent(String skillName, String description,
                                                          long tick) {
        Intent intent = Intent.builder(IntentType.COMMITMENT)
                .skillName(skillName)
                .description("작업 재개: " + description)
                .goalCategory(GoalCategory.BUILD_RESUME)
                .priority(ControlArbiter.Priority.TASK)
                .score(new IntentScore(
                        0.4f, 0.6f, 0.7f, 0.1f,
                        0.5f, 0, 0.1f, 0.3f, 0))
                .createdTick(tick)
                .expirationTick(tick + 12000)
                .build();
        return new IntentCandidate(intent, intent.score(),
                List.of("resume_skill=" + skillName));
    }

    public void setActive(boolean active) { this.active = active; }
}
