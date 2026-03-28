package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.action.ActionRegistry;
import dev.aicompanion.mod.behavior.CompanionBehaviorSettings;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.CompanionMemoryStore;
import dev.aicompanion.mod.memory.PlayerFeedbackSignal;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.Optional;

public final class DialogueStateUpdater {
    private static final long PLAYER_COMMAND_HOLD_TICKS = 6000L;
    public static final int MAX_EMOTION_SHIFTS = 30;
    public static final double SATISFACTION_BASE = 0.5D;
    public static final double SATISFACTION_TASK_BONUS = 0.2D;
    public static final double SATISFACTION_PRAISE_BONUS = 0.15D;
    private final SupportedCanonicalTaskCompiler canonicalTaskCompiler = new SupportedCanonicalTaskCompiler();
    private final ActionRegistry actionRegistry = new ActionRegistry();
    private final CompanionMemoryStore memoryStore = new CompanionMemoryStore();
    private final java.util.ArrayDeque<String> emotionShiftHistory = new java.util.ArrayDeque<>();

    /** AutonomyLoop가 활성이면 dialogue 계층에서 행동 상태를 직접 변경하면 안 된다. */
    private boolean isAutonomyActive(CompanionEntity companion) {
        var brain = companion.getBrainV2();
        return brain != null && brain.autonomyLoop() != null && brain.autonomyLoop().isEnabled();
    }

    public boolean apply(CompanionEntity companion, DialogueIntent intent) {
        CompanionBehaviorSettings settings = companion.getBehaviorSettings();
        boolean changed = false;

        if (intent.directive().isPresent() && intent.plan().isEmpty() && intent.canonicalActions().isEmpty()) {
            if (isAutonomyActive(companion)) {
                dev.aicompanion.mod.AiCompanionMod.LOGGER.info("DialogueStateUpdater: skipping setCurrentDirective — AutonomyLoop is active");
            } else {
                this.actionRegistry.prepareForPlayerCommandOverride(companion, companion.getWorld().getTime(), "player-command-directive", true);
                settings.setCurrentDirective(intent.directive().get());
                settings.setStandbyMode(false);
                settings.setPreferredIdleDirective(intent.directive().get());
                settings.markRecentPlayerCommand(companion.getWorld().getTime(), PLAYER_COMMAND_HOLD_TICKS);
                if (intent.directive().get() == CompanionDirective.WAIT) {
                    companion.getNavigation().stop();
                    companion.setVelocity(0.0D, companion.getVelocity().y, 0.0D);
                }
                // FIX: Ensure required parameters are set for action controllers when directive is set bare
                if (intent.directive().get() == CompanionDirective.COMBAT_SUPPORT
                        && settings.getRequestedCombatTarget().isBlank()) {
                    settings.setRequestedCombatTarget("hostile");
                    dev.aicompanion.mod.AiCompanionMod.LOGGER.info("DialogueStateUpdater: COMBAT_SUPPORT directive set without combat target, defaulting to 'hostile'");
                }
                if (intent.directive().get() == CompanionDirective.BUILD_STRUCTURE
                        && settings.getRequestedBuild().isBlank() && intent.buildTarget().isEmpty()) {
                    settings.setRequestedBuild("small_house");
                    dev.aicompanion.mod.AiCompanionMod.LOGGER.info("DialogueStateUpdater: BUILD_STRUCTURE directive set without build target, defaulting to 'small_house'");
                }
                if (intent.directive().get() == CompanionDirective.GATHER_RESOURCE
                        && settings.getRequestedResource().isBlank() && intent.gatherTarget().isEmpty()) {
                    dev.aicompanion.mod.AiCompanionMod.LOGGER.warn("DialogueStateUpdater: GATHER_RESOURCE directive set without resource target! Gather will be idle.");
                }
                changed = true;
            }
        }
        if (intent.talkativeness().isPresent()) {
            settings.setTalkativeness(intent.talkativeness().get());
            changed = true;
        }
        if (intent.autonomy().isPresent()) {
            settings.setAutonomy(intent.autonomy().get());
            changed = true;
        }
        if (intent.aggression().isPresent()) {
            settings.setAggression(intent.aggression().get());
            changed = true;
        }
        if (intent.askBeforeBuilding().isPresent()) {
            settings.setAskBeforeBuilding(intent.askBeforeBuilding().get());
            changed = true;
        }
        if (intent.teachMode().isPresent()) {
            settings.setTeachMode(intent.teachMode().get());
            changed = true;
        }
        if (intent.learningMode()) {
            settings.setLearningMode(true);
            changed = true;
        }
        if (intent.gatherTarget().isPresent()) {
            settings.setRequestedResource(intent.gatherTarget().get());
            changed = true;
        }
        if (intent.buildTarget().isPresent()) {
            settings.setRequestedBuild(intent.buildTarget().get());
            changed = true;
        }
        if (intent.directive().filter(CompanionDirective.DIG_TERRAIN::equals).isPresent() || intent.terrainTarget().isPresent()) {
            settings.setRequestedTerrainTask(ActionRegistry.resolveDigTask(
                intent.terrainTarget().orElse(""),
                intent.slots().has("item_count") ? intent.slots().get("item_count").getAsInt() : 0,
                intent.originalMessage()
            ));
            changed = true;
        }

        if (intent.type() == DialogueIntentType.RENAME && intent.slots().has("new_name")) {
            String newName = intent.slots().get("new_name").getAsString().trim();
            if (!newName.isBlank() && newName.length() <= 32) {
                companion.setCustomName(net.minecraft.text.Text.literal(newName));
                companion.setCustomNameVisible(true);
                changed = true;
            }
        }

        boolean voicePolicyHandled = applyVoicePolicy(companion, intent);
        if (voicePolicyHandled) {
            changed = true;
        }

        boolean immediateHandled = !voicePolicyHandled && applyImmediateCanonicalTask(companion, intent);
        if (immediateHandled) {
            changed = true;
        }

        boolean queued = false;
        if (!voicePolicyHandled && !immediateHandled) {
            if (isAutonomyActive(companion)) {
                dev.aicompanion.mod.AiCompanionMod.LOGGER.info("DialogueStateUpdater: skipping replaceQueueFromIntent — AutonomyLoop is active");
            } else {
                queued = this.actionRegistry.replaceQueueFromIntent(companion, intent, "dialogue-llm");
            }
        }
        if (queued) {
            settings.setStandbyMode(false);
            settings.markRecentPlayerCommand(companion.getWorld().getTime(), PLAYER_COMMAND_HOLD_TICKS);
            changed = true;
        } else if (!immediateHandled && intent.directive().isEmpty()) {
            if (!intent.canonicalActions().isEmpty() || !intent.plan().isEmpty()) {
                this.actionRegistry.prepareForPlayerCommandOverride(companion, companion.getWorld().getTime(), "player-command-canonical", true);
            }
            changed |= applyCanonicalMovementOrReportingTask(companion, intent);
        }

        return changed;
    }

    private boolean applyVoicePolicy(CompanionEntity companion, DialogueIntent intent) {
        if (intent.intentFamily().filter("system_voice_task_control"::equals).isEmpty()
            || intent.subaction().filter("voice_policy"::equals).isEmpty()) {
            return false;
        }

        boolean changed = false;
        if (intent.slots().has("voice_enabled")) {
            companion.getBehaviorSettings().setVoiceRepliesEnabled(intent.slots().get("voice_enabled").getAsBoolean());
            changed = true;
        }
        if (intent.slots().has("subtitle_enabled")) {
            companion.getBehaviorSettings().setSubtitleRepliesEnabled(intent.slots().get("subtitle_enabled").getAsBoolean());
            changed = true;
        }
        return changed;
    }

    private boolean applyImmediateCanonicalTask(CompanionEntity companion, DialogueIntent intent) {
        Optional<SupportedCanonicalTaskCompiler.SupportedCanonicalTask> task = this.canonicalTaskCompiler.compile(intent);
        if (task.isEmpty()) {
            return false;
        }

        long gameTime = companion.getWorld().getTime();
        Optional<CompanionTask> currentTask = companion.getTaskQueue().peek();
        return switch (task.get().kind()) {
            case REPORT_TASK_QUEUE, REPORT_DIAGNOSTICS -> true;
            case CANCEL_TASK -> {
                if (isAutonomyActive(companion)) {
                    dev.aicompanion.mod.AiCompanionMod.LOGGER.info("DialogueStateUpdater: skipping CANCEL_TASK behavior changes — AutonomyLoop is active");
                    yield false;
                }
                currentTask.ifPresent(active -> {
                    this.memoryStore.recordPlayerFeedback(companion, active, PlayerFeedbackSignal.CANCELLED, gameTime, companion.getBlockPos());
                    companion.getPlayerPreferenceModel().recordTaskOutcome(active, false);
                    companion.getRelationshipState().onTaskInterrupted();
                });
                companion.getTaskQueue().cancelAll(gameTime, "player-cancelled");
                companion.getTaskQueue().setPaused(false);
                companion.getBehaviorSettings().setStandbyMode(false);
                companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.WAIT);
                companion.getNavigation().stop();
                companion.setVelocity(0.0D, companion.getVelocity().y, 0.0D);
                yield true;
            }
            case PAUSE_TASK -> {
                currentTask.ifPresent(active -> {
                    this.memoryStore.recordPlayerFeedback(companion, active, PlayerFeedbackSignal.PAUSED, gameTime, companion.getBlockPos());
                    companion.getRelationshipState().onTaskInterrupted();
                });
                this.actionRegistry.replaceQueueWithSingleAction(
                    companion,
                    "PAUSE_TASK",
                    "pause_task",
                    "player-dialogue",
                    new com.google.gson.JsonObject(),
                    "dialogue-pause"
                );
                yield true;
            }
            case RESUME_TASK -> {
                currentTask.ifPresent(active -> {
                    this.memoryStore.recordPlayerFeedback(companion, active, PlayerFeedbackSignal.RESUMED, gameTime, companion.getBlockPos());
                    companion.getRelationshipState().onTaskResumed();
                });
                this.actionRegistry.replaceQueueWithSingleAction(
                    companion,
                    "RESUME_TASK",
                    "resume_task",
                    "player-dialogue",
                    new com.google.gson.JsonObject(),
                    "dialogue-resume"
                );
                yield true;
            }
            case ENTER_STANDBY_MODE -> {
                if (isAutonomyActive(companion)) {
                    dev.aicompanion.mod.AiCompanionMod.LOGGER.info("DialogueStateUpdater: skipping ENTER_STANDBY_MODE — AutonomyLoop is active");
                    yield false;
                }
                companion.getBehaviorSettings().setStandbyMode(true);
                companion.getBehaviorSettings().setCurrentDirective(CompanionDirective.WAIT);
                companion.getTaskQueue().setPaused(true);
                companion.getNavigation().stop();
                companion.setVelocity(0.0D, companion.getVelocity().y, 0.0D);
                yield true;
            }
            default -> false;
        };
    }

    private boolean applyCanonicalMovementOrReportingTask(CompanionEntity companion, DialogueIntent intent) {
        if (isAutonomyActive(companion)) {
            dev.aicompanion.mod.AiCompanionMod.LOGGER.info("DialogueStateUpdater: skipping applyCanonicalMovementOrReportingTask — AutonomyLoop is active");
            return false;
        }
        return this.canonicalTaskCompiler.compile(intent)
            .flatMap(task -> task.directive().map(directive -> {
                this.actionRegistry.prepareForPlayerCommandOverride(companion, companion.getWorld().getTime(), "player-command-movement", true);
                companion.getBehaviorSettings().setStandbyMode(false);
                companion.getBehaviorSettings().setCurrentDirective(directive);
                companion.getBehaviorSettings().setPreferredIdleDirective(directive);
                companion.getBehaviorSettings().markRecentPlayerCommand(companion.getWorld().getTime(), PLAYER_COMMAND_HOLD_TICKS);
                if (directive == CompanionDirective.WAIT) {
                    companion.getNavigation().stop();
                    companion.setVelocity(0.0D, companion.getVelocity().y, 0.0D);
                }
                return true;
            }))
            .orElse(false);
    }

    public void trackEmotionShift(dev.aicompanion.mod.ai.emotion.EmotionState before, dev.aicompanion.mod.ai.emotion.EmotionState after, String triggerMessage) {
        String summary = (before == null ? "CALM" : before.name()) + "->" + (after == null ? "CALM" : after.name()) + ":" + (triggerMessage == null ? "" : triggerMessage);
        this.emotionShiftHistory.addLast(summary);
        while (this.emotionShiftHistory.size() > MAX_EMOTION_SHIFTS) {
            this.emotionShiftHistory.removeFirst();
        }
    }

    public double inferConversationSatisfaction(SentimentParser.Sentiment lastSentiment, boolean taskCompleted, double trustChange) {
        double score = SATISFACTION_BASE;
        if (taskCompleted) {
            score += SATISFACTION_TASK_BONUS;
        }
        if (lastSentiment == SentimentParser.Sentiment.PRAISE) {
            score += SATISFACTION_PRAISE_BONUS;
        }
        score += trustChange;
        return Math.max(0.0D, Math.min(1.0D, score));
    }
}
