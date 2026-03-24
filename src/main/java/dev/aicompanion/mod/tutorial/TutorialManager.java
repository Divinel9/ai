package dev.aicompanion.mod.tutorial;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.relationship.RelationshipState;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/**
 * Main tutorial controller. Tracks which tutorial steps the player has completed,
 * auto-detects step completion, and shows context-aware hints.
 */
public final class TutorialManager {
    private static final long HINT_INTERVAL_TICKS = 600L; // 30 seconds

    private final TutorialProgressTracker progressTracker = new TutorialProgressTracker();
    private long lastHintTick;
    private boolean tutorialEnabled = true;

    /**
     * Call each tick from the companion entity.
     */
    public void tick(long worldTick, ServerPlayerEntity owner, RelationshipState relationship) {
        if (!this.tutorialEnabled || this.progressTracker.allCompleted()) {
            return;
        }
        this.progressTracker.tick(worldTick);

        // Show periodic hints
        if (owner != null && (worldTick - this.lastHintTick) >= HINT_INTERVAL_TICKS) {
            TutorialStep current = this.progressTracker.currentStep();
            if (current != null && !this.progressTracker.isCompleted(current)) {
                long timeOnStep = this.progressTracker.timeSpentTicks(current);
                if (timeOnStep > HINT_INTERVAL_TICKS) {
                    String hint = TutorialHintGenerator.hintFor(current);
                    owner.sendMessage(Text.literal("[Tutorial] " + hint), true);
                    this.lastHintTick = worldTick;
                }
            }
        }
    }

    /**
     * Signal that a tutorial step has been completed.
     * This should be called when the relevant action is detected.
     */
    public void onStepCompleted(TutorialStep step, ServerPlayerEntity owner, RelationshipState relationship) {
        if (!this.tutorialEnabled) {
            return;
        }
        if (this.progressTracker.completeStep(step)) {
            AiCompanionMod.LOGGER.info("Tutorial step completed: {}", step.name());

            // Send congratulations
            if (owner != null) {
                String congrats = TutorialHintGenerator.congratsFor(step);
                owner.sendMessage(Text.literal("[Tutorial] " + congrats), false);

                // Apply reward
                String rewardMsg = TutorialRewardSystem.applyReward(step, relationship);
                if (!rewardMsg.isEmpty()) {
                    owner.sendMessage(Text.literal("[Tutorial] " + rewardMsg), false);
                }
            }

            if (this.progressTracker.allCompleted() && owner != null) {
                owner.sendMessage(Text.literal("[Tutorial] 모든 튜토리얼을 완료했습니다! 축하합니다!"), false);
            }
        }
    }

    /**
     * Auto-detect step completion from game events.
     */
    public void onCompanionSummoned() {
        // Detection only; actual completion via onStepCompleted
    }

    public void notifySummon(ServerPlayerEntity owner, RelationshipState relationship) {
        onStepCompleted(TutorialStep.SUMMON, owner, relationship);
    }

    public void notifyGreeting(ServerPlayerEntity owner, RelationshipState relationship) {
        onStepCompleted(TutorialStep.GREETING, owner, relationship);
    }

    public void notifyFollow(ServerPlayerEntity owner, RelationshipState relationship) {
        onStepCompleted(TutorialStep.FOLLOW, owner, relationship);
    }

    public void notifyGather(ServerPlayerEntity owner, RelationshipState relationship) {
        onStepCompleted(TutorialStep.GATHER, owner, relationship);
    }

    public void notifyCombat(ServerPlayerEntity owner, RelationshipState relationship) {
        onStepCompleted(TutorialStep.COMBAT, owner, relationship);
    }

    public void notifyBuild(ServerPlayerEntity owner, RelationshipState relationship) {
        onStepCompleted(TutorialStep.BUILD, owner, relationship);
    }

    public void notifyInventory(ServerPlayerEntity owner, RelationshipState relationship) {
        onStepCompleted(TutorialStep.INVENTORY, owner, relationship);
    }

    public boolean isTutorialEnabled() {
        return this.tutorialEnabled;
    }

    public void setTutorialEnabled(boolean enabled) {
        this.tutorialEnabled = enabled;
    }

    public int completionPercent() {
        return this.progressTracker.completionPercent();
    }

    public TutorialStep currentStep() {
        return this.progressTracker.currentStep();
    }

    public boolean isStepCompleted(TutorialStep step) {
        return this.progressTracker.isCompleted(step);
    }

    public void writeNbt(NbtCompound nbt) {
        this.progressTracker.writeNbt(nbt);
        nbt.putBoolean("TutorialEnabled", this.tutorialEnabled);
        nbt.putLong("TutorialLastHintTick", this.lastHintTick);
    }

    public void readNbt(NbtCompound nbt) {
        this.progressTracker.readNbt(nbt);
        if (nbt.contains("TutorialEnabled")) {
            this.tutorialEnabled = nbt.getBoolean("TutorialEnabled");
        }
        if (nbt.contains("TutorialLastHintTick")) {
            this.lastHintTick = nbt.getLong("TutorialLastHintTick");
        }
    }
}
