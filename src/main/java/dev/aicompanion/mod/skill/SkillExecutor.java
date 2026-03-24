package dev.aicompanion.mod.skill;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.BiConsumer;

/**
 * 매 틱 현재 스킬을 실행하고, 완료/실패/방해 시 콜백을 호출한다.
 * LLM 플래너가 콜백을 통해 다음 스킬을 결정한다.
 */
public final class SkillExecutor {
    private static final long SKILL_TIMEOUT_TICKS = 1200L; // 60초

    private Skill currentSkill;
    private final Deque<Skill> skillQueue = new ArrayDeque<>();
    private long skillStartTick;
    private BiConsumer<CompanionEntity, SkillResult> onComplete;
    private BiConsumer<CompanionEntity, SkillResult> onFailed;
    private BiConsumer<CompanionEntity, SkillResult> onInterrupted;

    /** 스킬 설정 */
    public void setSkill(Skill skill) {
        if (this.currentSkill != null) {
            this.currentSkill.cancel();
        }
        this.currentSkill = skill;
        this.skillStartTick = -1L;
        this.skillQueue.clear();
    }

    /** 스킬 큐에 추가 (멀티스텝) */
    public void queueSkill(Skill skill) {
        this.skillQueue.addLast(skill);
    }

    /** 현재 스킬 중단 */
    public void interrupt(String reason) {
        if (this.currentSkill != null) {
            this.currentSkill.cancel();
            Skill interrupted = this.currentSkill;
            this.currentSkill = null;
            this.skillQueue.clear();
            if (this.onInterrupted != null) {
                // 콜백은 다음 틱에서 처리하도록 기록만
                AiCompanionMod.LOGGER.info("[SKILL] Interrupted: {} reason={}", interrupted.name(), reason);
            }
        }
    }

    /** 콜백 설정 */
    public void onComplete(BiConsumer<CompanionEntity, SkillResult> callback) {
        this.onComplete = callback;
    }

    public void onFailed(BiConsumer<CompanionEntity, SkillResult> callback) {
        this.onFailed = callback;
    }

    public void onInterrupted(BiConsumer<CompanionEntity, SkillResult> callback) {
        this.onInterrupted = callback;
    }

    /** 현재 스킬 이름 */
    public String currentSkillName() {
        return this.currentSkill != null ? this.currentSkill.name() : "idle";
    }

    /** 현재 스킬 있는지 */
    public boolean isIdle() {
        return this.currentSkill == null;
    }

    /** 매 틱 호출 */
    public void tick(CompanionEntity companion) {
        if (this.currentSkill == null) {
            // 큐에서 다음 스킬 꺼내기
            if (!this.skillQueue.isEmpty()) {
                this.currentSkill = this.skillQueue.pollFirst();
                this.skillStartTick = companion.getWorld().getTime();
                AiCompanionMod.LOGGER.info("[SKILL] Started: {}", this.currentSkill.name());
            }
            return;
        }

        // 타임아웃 체크
        if (this.skillStartTick < 0) {
            this.skillStartTick = companion.getWorld().getTime();
        }
        long elapsed = companion.getWorld().getTime() - this.skillStartTick;
        if (elapsed > SKILL_TIMEOUT_TICKS) {
            AiCompanionMod.LOGGER.warn("[SKILL] Timeout: {} after {}ticks", this.currentSkill.name(), elapsed);
            SkillResult timeout = SkillResult.failed("timeout");
            this.currentSkill.cancel();
            this.currentSkill = null;
            if (this.onFailed != null) {
                this.onFailed.accept(companion, timeout);
            }
            return;
        }

        // 스킬 실행
        try {
            SkillResult result = this.currentSkill.tick(companion);

            switch (result.status()) {
                case RUNNING -> {} // 계속
                case SUCCESS -> {
                    AiCompanionMod.LOGGER.info("[SKILL] Complete: {} result={}", this.currentSkill.name(), result.summary());
                    this.currentSkill = null;
                    if (!this.skillQueue.isEmpty()) {
                        // 큐에 다음 스킬 있으면 바로 시작
                        this.currentSkill = this.skillQueue.pollFirst();
                        this.skillStartTick = companion.getWorld().getTime();
                        AiCompanionMod.LOGGER.info("[SKILL] Next: {}", this.currentSkill.name());
                    } else if (this.onComplete != null) {
                        this.onComplete.accept(companion, result);
                    }
                }
                case FAILED -> {
                    AiCompanionMod.LOGGER.info("[SKILL] Failed: {} reason={}", this.currentSkill.name(), result.summary());
                    this.currentSkill.cancel();
                    this.currentSkill = null;
                    this.skillQueue.clear();
                    if (this.onFailed != null) {
                        this.onFailed.accept(companion, result);
                    }
                }
                case INTERRUPTED -> {
                    AiCompanionMod.LOGGER.info("[SKILL] Interrupted: {} reason={}", this.currentSkill.name(), result.summary());
                    this.currentSkill.cancel();
                    this.currentSkill = null;
                    this.skillQueue.clear();
                    if (this.onInterrupted != null) {
                        this.onInterrupted.accept(companion, result);
                    }
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("[SKILL] Exception in {}: {}", this.currentSkill.name(), e.getMessage());
            this.currentSkill.cancel();
            this.currentSkill = null;
            this.skillQueue.clear();
            if (this.onFailed != null) {
                this.onFailed.accept(companion, SkillResult.failed("exception: " + e.getMessage()));
            }
        }
    }
}
