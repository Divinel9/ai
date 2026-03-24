package dev.aicompanion.mod.dialogue.verify;

import dev.aicompanion.mod.config.CompanionConfig;
import dev.aicompanion.mod.dialogue.DialogueIntent;
import dev.aicompanion.mod.dialogue.RegistryLexicon;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.dialogue.skill.SkillCategory;
import dev.aicompanion.mod.dialogue.skill.SkillLibrary;
import dev.aicompanion.mod.dialogue.skill.SkillResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.task.curriculum.AutoCurriculumEngine;
import dev.aicompanion.mod.task.curriculum.CurriculumGoal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.network.ServerPlayerEntity;

public final class SelfVerifier {
    public static final long COMBAT_MAX_DURATION_TICKS = 600L;
    public static final double MIN_HEALTH_RATIO = 0.5D;
    public static final double MAX_ALLY_DAMAGE_RATIO = 0.3D;
    public static final long RESPONSE_WAIT_TICKS = 600L;
    public static final int MAX_RETRY_COUNT = 3;
    public static final int STRATEGY_SWITCH_THRESHOLD = 2;
    public static final int LEARNING_CURVE_WINDOW = 20;
    public static final int MAX_SAVED_RESULTS = 50;
    public static final int MASTERY_STREAK = 5;

    private final CombatVerificationCriteria combatCriteria = new CombatVerificationCriteria();
    private final DialogueVerificationCriteria dialogueCriteria = new DialogueVerificationCriteria();
    private final Deque<VerificationEntry> recentResults = new ArrayDeque<>();
    private final Deque<PendingDialogueVerification> pendingDialogue = new ArrayDeque<>();
    private final Map<String, Integer> retryCount = new LinkedHashMap<>();
    private final Map<String, Integer> failureCounts = new LinkedHashMap<>();
    private final Map<String, Integer> consecutiveFailures = new LinkedHashMap<>();
    private final Map<String, Integer> masteryStreaks = new LinkedHashMap<>();
    private final Map<String, Deque<Boolean>> learningCurve = new LinkedHashMap<>();
    private final Map<FailureCause, Integer> failureCauseCounts = new EnumMap<>(FailureCause.class);
    private String lastStatus = "dialogue:verification:idle";
    private String lastAnalysis = "verification:analysis:none";

    public VerificationResult verify(SkillResult result, VerificationCriteria criteria, VerificationContext context) {
        if (!CompanionConfig.get().isSelfVerificationEnabled()) {
            VerificationResult skipped = new VerificationResult(true, List.of(), "verification:disabled", new SuggestedAction(SuggestedAction.ActionType.RETRY, "verification_disabled", 0), FailureCause.UNKNOWN, 1.0D);
            this.lastStatus = "dialogue:verification:disabled";
            return skipped;
        }
        List<String> failed = criteria == null ? List.of() : criteria.evaluate(context);
        boolean passed = result != null && result.success() && failed.isEmpty() && !context.companionDied();
        double score = criteria == null || criteria.size() == 0 ? (passed ? 1.0D : 0.0D) : (double) Math.max(0, criteria.size() - failed.size()) / (double) criteria.size();
        FailureCause cause = passed ? FailureCause.UNKNOWN : analyzeFailure(result, failed, context);
        SuggestedAction action = passed ? new SuggestedAction(SuggestedAction.ActionType.RETRY, "verification:stable", 0) : generateImprovement(cause, context);
        VerificationResult verificationResult = new VerificationResult(
            passed,
            failed,
            buildAnalysis(passed, cause, failed, context),
            action,
            cause,
            score
        );
        rememberResult(context.skillName(), verificationResult);
        this.lastStatus = "dialogue:verification:" + (passed ? "pass" : "fail") + ":" + sanitize(context.skillName());
        this.lastAnalysis = verificationResult.analysis();
        return verificationResult;
    }

    public VerificationCriteria buildCombatCriteria() {
        return VerificationCriteria.builder()
            .require("combat:kill_target", VerificationContext::targetEliminated)
            .require("combat:survive", context -> !context.companionDied())
            .require("combat:health_ratio", context -> context.companionHealthRatio() >= MIN_HEALTH_RATIO)
            .require("combat:duration", context -> context.durationTicks() <= COMBAT_MAX_DURATION_TICKS)
            .require("combat:ally_damage", context -> context.allyDamageRatio() <= MAX_ALLY_DAMAGE_RATIO)
            .build();
    }

    public VerificationCriteria buildDialogueCriteria() {
        return VerificationCriteria.builder()
            .require("dialogue:response_window", context -> context.responseDelayTicks() <= RESPONSE_WAIT_TICKS || !context.playerReply().isBlank())
            .require("dialogue:reaction", context -> !context.playerReply().isBlank() || context.dialogueContinued() || context.topicShifted())
            .build();
    }

    public void recordCombatOutcome(
        CompanionEntity companion,
        SkillLibrary skillLibrary,
        String skillName,
        String hostileType,
        boolean won,
        MobEntity target,
        int damageTaken,
        long durationTicks
    ) {
        if (companion == null || skillName == null || skillName.isBlank()) {
            return;
        }
        VerificationContext.Builder builder = VerificationContext.builder()
            .skillName(skillName)
            .category(SkillCategory.COMBAT)
            .durationTicks(durationTicks)
            .companionHealthBefore(Math.max(companion.getMaxHealth(), companion.getHealth() + Math.max(0, damageTaken)))
            .companionHealthAfter(companion.getHealth())
            .playerHealthBefore(companion.getOwnerPlayer() == null ? 20.0D : companion.getOwnerPlayer().getMaxHealth())
            .playerHealthAfter(companion.getOwnerPlayer() == null ? 20.0D : companion.getOwnerPlayer().getHealth())
            .hostilesBefore(1)
            .hostilesAfter(won ? 0 : 1)
            .resourcesConsumed(Math.max(0, damageTaken))
            .targetEliminated(won || target == null || target.isDead() || target.isRemoved())
            .targetExploded(hostileType != null && hostileType.toLowerCase(Locale.ROOT).contains("creeper") && !won)
            .shieldUsed(companion.getOffHandStack() != null && companion.getOffHandStack().getItem().toString().toLowerCase(Locale.ROOT).contains("shield"))
            .bossFight(isBoss(hostileType))
            .companionDied(!companion.isAlive())
            .environment(companion.getWorld() == null ? "" : companion.getWorld().getRegistryKey().getValue().getPath())
            .metadata("hostile", hostileType == null ? "" : hostileType);
        if (target != null) {
            builder.arrowHits(readIntMetadata(target, "arrow_hits"));
        }
        VerificationCriteria criteria = mergeCriteria(buildCombatCriteria(), this.combatCriteria.forHostileType(hostileType));
        SkillResult result = won
            ? SkillResult.success("combat:verification:executed", durationTicks * 50L, Map.of("hostile", hostileType == null ? "" : hostileType))
            : SkillResult.failure("combat:verification:failed", durationTicks * 50L, "combat_failed", Map.of("hostile", hostileType == null ? "" : hostileType));
        VerificationResult verification = verify(result, criteria, builder.build());
        applyVerification(companion, skillLibrary, verification, builder.build());
    }

    public void recordDialogueOutcome(
        CompanionEntity companion,
        SkillLibrary skillLibrary,
        ServerPlayerEntity player,
        String message,
        String reply,
        DialogueIntent intent
    ) {
        if (companion == null || player == null || intent == null) {
            return;
        }
        VerificationContext context = VerificationContext.builder()
            .skillName(resolveDialogueSkillName(intent))
            .category(SkillCategory.DIALOGUE)
            .playerMessage(message)
            .playerReply("")
            .companionHealthBefore(companion.getHealth())
            .companionHealthAfter(companion.getHealth())
            .playerHealthBefore(player.getHealth())
            .playerHealthAfter(player.getHealth())
            .dialogueContinued(false)
            .topicShifted(false)
            .environment(companion.getBehaviorSettings().getLastDialogueContextSummary())
            .metadata("reply", reply == null ? "" : reply)
            .metadata("intent_family", intent.intentFamily().orElse("general"))
            .build();
        this.pendingDialogue.addFirst(new PendingDialogueVerification(
            companion.getUuidAsString(),
            skillLibrary,
            context,
            buildDialogueCriteria(),
            this.dialogueCriteria.forIntentFamily(intent.intentFamily().orElse("general")),
            companion.getWorld().getTime()
        ));
        trimPending();
        this.lastStatus = "dialogue:verification:pending:" + sanitize(context.skillName());
    }

    public void observePlayerMessage(CompanionEntity companion, ServerPlayerEntity player, String message) {
        if (companion == null || player == null || message == null || message.isBlank() || this.pendingDialogue.isEmpty()) {
            return;
        }
        long currentTick = companion.getWorld().getTime();
        PendingDialogueVerification pending = this.pendingDialogue.peekFirst();
        if (pending == null || !pending.companionId().equals(companion.getUuidAsString())) {
            return;
        }
        if (currentTick - pending.startedAt() > RESPONSE_WAIT_TICKS) {
            return;
        }
        boolean praise = RegistryLexicon.matchesPraiseKeyword(message);
        boolean criticism = RegistryLexicon.matchesCriticismKeyword(message);
        boolean correction = RegistryLexicon.matchesCorrectionExclude(message) || RegistryLexicon.matchesCorrectionNegative(message);
        boolean laugh = RegistryLexicon.matchesJokeLaugh(message);
        VerificationContext updated = VerificationContext.builder()
            .skillName(pending.context().skillName())
            .category(pending.context().category())
            .durationTicks(pending.context().durationTicks())
            .hostilesBefore(pending.context().hostilesBefore())
            .hostilesAfter(pending.context().hostilesAfter())
            .companionHealthBefore(pending.context().companionHealthBefore())
            .companionHealthAfter(pending.context().companionHealthAfter())
            .playerHealthBefore(pending.context().playerHealthBefore())
            .playerHealthAfter(pending.context().playerHealthAfter())
            .resourcesConsumed(pending.context().resourcesConsumed())
            .arrowHits(pending.context().arrowHits())
            .targetEliminated(pending.context().targetEliminated())
            .targetExploded(pending.context().targetExploded())
            .shieldUsed(pending.context().shieldUsed())
            .bossFight(pending.context().bossFight())
            .companionDied(pending.context().companionDied())
            .playerMovedAfterWarning(pending.context().playerMovedAfterWarning())
            .dialogueContinued(praise || laugh || criticism || correction || hasFollowupMessage(message))
            .topicShifted(!praise && !criticism && !correction && hasFollowupMessage(message))
            .playerMessage(pending.context().playerMessage())
            .playerReply(message)
            .responseDelayTicks(currentTick - pending.startedAt())
            .environment(pending.context().environment())
            .metadata("reaction", praise ? "praise" : criticism ? "criticism" : correction ? "correction" : laugh ? "laugh" : "neutral")
            .build();
        this.pendingDialogue.removeFirst();
        this.pendingDialogue.addFirst(new PendingDialogueVerification(
            pending.companionId(),
            pending.skillLibrary(),
            updated,
            pending.baseCriteria(),
            pending.specializedCriteria(),
            pending.startedAt()
        ));
        if (correction) {
            finalizePending(companion, this.pendingDialogue.removeFirst(), false);
        }
    }

    public void tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null || this.pendingDialogue.isEmpty()) {
            return;
        }
        PendingDialogueVerification pending = this.pendingDialogue.peekLast();
        if (pending == null || !pending.companionId().equals(companion.getUuidAsString())) {
            return;
        }
        if (companion.getWorld().getTime() - pending.startedAt() < RESPONSE_WAIT_TICKS) {
            return;
        }
        finalizePending(companion, this.pendingDialogue.removeLast(), true);
    }

    public Map<String, String> statusSnapshot() {
        Map<String, String> snapshot = new LinkedHashMap<>();
        snapshot.put("dialogue_verification_status", this.lastStatus);
        snapshot.put("dialogue_verification_recent", this.recentResults.stream().findFirst().map(entry -> entry.result().analysis()).orElse("verification:recent:none"));
        snapshot.put("dialogue_verification_failures", topFailureCauseCode());
        snapshot.put("dialogue_verification_pending", this.pendingDialogue.isEmpty() ? "none" : sanitize(this.pendingDialogue.peekFirst().context().skillName()));
        return snapshot;
    }

    public List<String> recentContextCodes(int limit) {
        int max = Math.max(1, limit);
        List<String> codes = new ArrayList<>();
        codes.add(this.lastStatus);
        codes.add(this.lastAnalysis);
        codes.add("dialogue:verification:pending=" + this.pendingDialogue.size());
        this.recentResults.stream()
            .limit(max)
            .forEach(entry -> codes.add(
                "dialogue:verification:recent="
                    + sanitize(entry.skillName())
                    + ":"
                    + (entry.result().passed() ? "pass" : sanitize(entry.result().failureCause().name()))
            ));
        return codes.stream().filter(code -> code != null && !code.isBlank()).distinct().limit(max + 3L).toList();
    }

    public Map<String, Object> getVerificationStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        int total = this.recentResults.size();
        long passed = this.recentResults.stream().filter(entry -> entry.result().passed()).count();
        stats.put("total", total);
        stats.put("passed", passed);
        stats.put("failed", Math.max(0L, total - passed));
        stats.put("top_failure", topFailureCauseCode());
        stats.put("top_skill", this.recentResults.stream()
            .collect(java.util.stream.Collectors.groupingBy(VerificationEntry::skillName, LinkedHashMap::new, java.util.stream.Collectors.counting()))
            .entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("none"));
        return stats;
    }

    public String generateReport() {
        Map<String, Object> stats = getVerificationStats();
        return "dialogue:verification:report:top_skill="
            + sanitize(String.valueOf(stats.getOrDefault("top_skill", "none")))
            + ":top_failure="
            + sanitize(String.valueOf(stats.getOrDefault("top_failure", "none")))
            + ":total="
            + stats.getOrDefault("total", 0)
            + ":passed="
            + stats.getOrDefault("passed", 0);
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.putString("LastStatus", this.lastStatus);
        nbt.putString("LastAnalysis", this.lastAnalysis);
        NbtList results = new NbtList();
        this.recentResults.stream().limit(MAX_SAVED_RESULTS).forEach(entry -> {
            NbtCompound record = new NbtCompound();
            record.putString("SkillName", entry.skillName());
            record.putBoolean("Passed", entry.result().passed());
            record.putString("Analysis", entry.result().analysis());
            record.putString("FailureCause", entry.result().failureCause().name());
            record.putString("SuggestedAction", entry.result().suggestedAction().type().name());
            record.putString("SuggestedDetails", entry.result().suggestedAction().details());
            record.putInt("SuggestedPriority", entry.result().suggestedAction().priority());
            record.putDouble("Score", entry.result().score());
            NbtList failedCriteria = new NbtList();
            entry.result().failedCriteria().forEach(code -> failedCriteria.add(net.minecraft.nbt.NbtString.of(code)));
            record.put("FailedCriteria", failedCriteria);
            results.add(record);
        });
        nbt.put("RecentResults", results);
        NbtCompound retries = new NbtCompound();
        this.retryCount.forEach(retries::putInt);
        nbt.put("RetryCount", retries);
        NbtCompound failures = new NbtCompound();
        this.failureCounts.forEach(failures::putInt);
        nbt.put("FailureCounts", failures);
        NbtCompound mastery = new NbtCompound();
        this.masteryStreaks.forEach(mastery::putInt);
        nbt.put("MasteryStreaks", mastery);
    }

    public void readNbt(NbtCompound nbt) {
        this.recentResults.clear();
        this.retryCount.clear();
        this.failureCounts.clear();
        this.masteryStreaks.clear();
        this.failureCauseCounts.clear();
        if (nbt == null) {
            this.lastStatus = "dialogue:verification:idle";
            this.lastAnalysis = "verification:analysis:none";
            return;
        }
        this.lastStatus = nbt.getString("LastStatus");
        this.lastAnalysis = nbt.getString("LastAnalysis");
        if (nbt.contains("RecentResults", NbtElement.LIST_TYPE)) {
            NbtList results = nbt.getList("RecentResults", NbtElement.COMPOUND_TYPE);
            for (int index = 0; index < results.size(); index++) {
                NbtCompound record = results.getCompound(index);
                NbtList failedCriteria = record.getList("FailedCriteria", NbtElement.STRING_TYPE);
                List<String> failed = new ArrayList<>();
                for (int inner = 0; inner < failedCriteria.size(); inner++) {
                    failed.add(failedCriteria.getString(inner));
                }
                VerificationResult result = new VerificationResult(
                    record.getBoolean("Passed"),
                    failed,
                    record.getString("Analysis"),
                    new SuggestedAction(
                        SuggestedAction.ActionType.valueOf(record.getString("SuggestedAction")),
                        record.getString("SuggestedDetails"),
                        record.getInt("SuggestedPriority")
                    ),
                    FailureCause.valueOf(record.getString("FailureCause")),
                    record.getDouble("Score")
                );
                rememberResult(record.getString("SkillName"), result);
            }
        }
        if (nbt.contains("RetryCount", NbtElement.COMPOUND_TYPE)) {
            readIntMap(nbt.getCompound("RetryCount"), this.retryCount);
        }
        if (nbt.contains("FailureCounts", NbtElement.COMPOUND_TYPE)) {
            readIntMap(nbt.getCompound("FailureCounts"), this.failureCounts);
        }
        if (nbt.contains("MasteryStreaks", NbtElement.COMPOUND_TYPE)) {
            readIntMap(nbt.getCompound("MasteryStreaks"), this.masteryStreaks);
        }
    }

    private void finalizePending(CompanionEntity companion, PendingDialogueVerification pending, boolean timedOut) {
        VerificationContext context = pending.context();
        VerificationCriteria criteria = mergeCriteria(pending.baseCriteria(), pending.specializedCriteria());
        SkillResult result = timedOut
            ? SkillResult.failure("dialogue:verification:timeout", RESPONSE_WAIT_TICKS * 50L, "dialogue_timeout", Map.of())
            : SkillResult.success("dialogue:verification:reply", context.responseDelayTicks() * 50L, Map.of());
        VerificationResult verification = verify(result, criteria, context);
        applyVerification(companion, pending.skillLibrary(), verification, context);
    }

    private void applyVerification(CompanionEntity companion, SkillLibrary skillLibrary, VerificationResult verification, VerificationContext context) {
        if (companion == null || verification == null || context == null) {
            return;
        }
        if (skillLibrary != null) {
            skillLibrary.recordVerification(
                verification.passed()
                    ? SkillResult.success("dialogue:verification:pass", 0L, Map.of("skill", context.skillName()))
                    : SkillResult.failure("dialogue:verification:fail", 0L, verification.analysis(), Map.of("skill", context.skillName())),
                verification
            );
        }
        String skillName = context.skillName();
        if (!verification.passed()) {
            this.failureCounts.merge(skillName, 1, Integer::sum);
            int attempts = this.retryCount.merge(skillName, 1, Integer::sum);
            if (attempts >= MAX_RETRY_COUNT) {
                companion.getBehaviorSettings().setLastDialogueReply(ResponseTemplateLoader.get("skill_failed_report", "dialogue:verification:failed_report"));
                this.lastStatus = "dialogue:verification:give_up:" + sanitize(skillName);
            }
            int failureStreak = this.consecutiveFailures.merge(skillName, 1, Integer::sum);
            if (failureStreak >= STRATEGY_SWITCH_THRESHOLD && skillLibrary != null) {
                var alternative = skillLibrary.findAlternativeSkill(context.category(), skillName);
                if (alternative != null) {
                    companion.getBehaviorSettings().setLastWorkCycleSummary("dialogue:verification:switch=" + sanitize(alternative.getName()));
                }
            }
            if (verification.failureCause() == FailureCause.INSUFFICIENT_EQUIPMENT) {
                companion.getBehaviorSettings().setLastDialogueReply(ResponseTemplateLoader.get("need_better_equipment", "dialogue:verification:need_better_equipment"));
            }
        } else {
            this.retryCount.remove(skillName);
            this.consecutiveFailures.remove(skillName);
            int streak = this.masteryStreaks.merge(skillName, 1, Integer::sum);
            if (streak >= MASTERY_STREAK) {
                companion.getBehaviorSettings().setLastDialogueReply(ResponseTemplateLoader.get("skill_mastered", "dialogue:verification:skill_mastered"));
                this.lastStatus = "dialogue:verification:mastered:" + sanitize(skillName);
            }
        }
        updateLearningCurve(skillName, verification.passed());
        companion.getMemorySystem().record(
            MemoryEventType.EVALUATION,
            verification.analysis(),
            verification.passed() ? 2 : 4,
            companion.getWorld().getTime(),
            companion.getBlockPos()
        );
        AutoCurriculumEngine curriculum = companion.getLearningSystemManager() == null ? null : companion.getLearningSystemManager().curriculumEngine();
        if (curriculum != null) {
            CurriculumGoal goal = curriculum.currentGoal();
            if (goal != null) {
                curriculum.recordCompletion(goal, verification.passed(), context.durationTicks());
            }
        }
        if (!verification.passed() && verification.suggestedAction().type() == SuggestedAction.ActionType.GIVE_UP) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("dialogue:verification:give_up:" + sanitize(skillName));
        }
    }

    private void updateLearningCurve(String skillName, boolean passed) {
        Deque<Boolean> history = this.learningCurve.computeIfAbsent(skillName, key -> new ArrayDeque<>());
        history.addFirst(passed);
        while (history.size() > LEARNING_CURVE_WINDOW) {
            history.removeLast();
        }
    }

    private void rememberResult(String skillName, VerificationResult verification) {
        this.recentResults.addFirst(new VerificationEntry(skillName, verification));
        while (this.recentResults.size() > MAX_SAVED_RESULTS) {
            this.recentResults.removeLast();
        }
        this.failureCauseCounts.merge(verification.failureCause(), verification.passed() ? 0 : 1, Integer::sum);
    }

    private FailureCause analyzeFailure(SkillResult result, List<String> failed, VerificationContext context) {
        if (context.companionDied()) {
            return FailureCause.BAD_TIMING;
        }
        if (context.targetExploded() || context.environment().contains("lava") || context.environment().contains("nether")) {
            return FailureCause.ENVIRONMENTAL_HAZARD;
        }
        if (context.resourcesConsumed() > 8 || failed.stream().anyMatch(code -> code.contains("equipment"))) {
            return FailureCause.INSUFFICIENT_EQUIPMENT;
        }
        if (failed.stream().anyMatch(code -> code.contains("duration")) || (result != null && result.failureReason().contains("timeout"))) {
            return FailureCause.BAD_TIMING;
        }
        if (failed.stream().anyMatch(code -> code.contains("ally_damage") || code.contains("movement"))) {
            return FailureCause.WRONG_STRATEGY;
        }
        if (failed.stream().anyMatch(code -> code.contains("reaction")) || failed.stream().anyMatch(code -> code.contains("arrow"))) {
            return FailureCause.LOW_SKILL_LEVEL;
        }
        return FailureCause.UNKNOWN;
    }

    private SuggestedAction generateImprovement(FailureCause cause, VerificationContext context) {
        return switch (cause) {
            case INSUFFICIENT_EQUIPMENT -> new SuggestedAction(SuggestedAction.ActionType.UPGRADE_EQUIPMENT, "verification:upgrade_equipment:" + sanitize(context.skillName()), 9);
            case WRONG_STRATEGY -> new SuggestedAction(SuggestedAction.ActionType.CHANGE_STRATEGY, "verification:change_strategy:" + sanitize(context.skillName()), 8);
            case LOW_SKILL_LEVEL -> new SuggestedAction(SuggestedAction.ActionType.LEARN_NEW_SKILL, "verification:learn_new_skill:" + sanitize(context.skillName()), 7);
            case BAD_TIMING, ENVIRONMENTAL_HAZARD -> new SuggestedAction(SuggestedAction.ActionType.RETRY, "verification:retry_later:" + sanitize(context.skillName()), 6);
            case RESOURCE_SHORTAGE -> new SuggestedAction(SuggestedAction.ActionType.UPGRADE_EQUIPMENT, "verification:collect_resources:" + sanitize(context.skillName()), 7);
            case UNKNOWN -> new SuggestedAction(SuggestedAction.ActionType.GIVE_UP, "verification:reassess:" + sanitize(context.skillName()), 5);
        };
    }

    private static VerificationCriteria mergeCriteria(VerificationCriteria left, VerificationCriteria right) {
        VerificationCriteria.Builder builder = VerificationCriteria.builder();
        if (left != null) {
            for (VerificationCriteria.Criterion criterion : left.conditions()) {
                builder.require(criterion.name(), criterion.predicate());
            }
        }
        if (right != null) {
            for (VerificationCriteria.Criterion criterion : right.conditions()) {
                builder.require(criterion.name(), criterion.predicate());
            }
        }
        return builder.build();
    }

    private static String buildAnalysis(boolean passed, FailureCause cause, List<String> failed, VerificationContext context) {
        if (passed) {
            return "verification:analysis:success:skill=" + sanitize(context.skillName());
        }
        return "verification:analysis:fail:cause="
            + sanitize(cause.name())
            + ":skill="
            + sanitize(context.skillName())
            + ":criteria="
            + sanitize(String.join(",", failed));
    }

    private static boolean hasFollowupMessage(String message) {
        String normalized = message == null ? "" : message.trim();
        return normalized.length() >= 4;
    }

    private static String resolveDialogueSkillName(DialogueIntent intent) {
        String family = intent.intentFamily().orElse("general");
        String action = intent.subaction().orElse(intent.type().name().toLowerCase(Locale.ROOT));
        return "dialogue_" + sanitize(family) + "_" + sanitize(action);
    }

    private static boolean isBoss(String hostileType) {
        String normalized = hostileType == null ? "" : hostileType.toLowerCase(Locale.ROOT);
        return normalized.contains("wither") || normalized.contains("dragon") || normalized.contains("warden");
    }

    private static int readIntMetadata(MobEntity target, String key) {
        try {
            return target.getDataTracker() == null ? 0 : 0;
        } catch (RuntimeException exception) {
            return 0;
        }
    }

    private String topFailureCauseCode() {
        Optional<Map.Entry<FailureCause, Integer>> top = this.failureCauseCounts.entrySet().stream()
            .max(Comparator.comparingInt(Map.Entry::getValue));
        return top.map(entry -> "dialogue:verification:failure=" + sanitize(entry.getKey().name()) + ":count=" + entry.getValue()).orElse("dialogue:verification:failure=none");
    }

    private void trimPending() {
        while (this.pendingDialogue.size() > MAX_SAVED_RESULTS) {
            this.pendingDialogue.removeLast();
        }
    }

    private static void readIntMap(NbtCompound source, Map<String, Integer> target) {
        for (String key : source.getKeys()) {
            target.put(key, source.getInt(key));
        }
    }

    private static String sanitize(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9:_-]+", "_");
    }

    private record VerificationEntry(String skillName, VerificationResult result) {
    }

    private record PendingDialogueVerification(
        String companionId,
        SkillLibrary skillLibrary,
        VerificationContext context,
        VerificationCriteria baseCriteria,
        VerificationCriteria specializedCriteria,
        long startedAt
    ) {
    }
}
