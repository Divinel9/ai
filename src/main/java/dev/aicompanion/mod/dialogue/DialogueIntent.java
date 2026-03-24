package dev.aicompanion.mod.dialogue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.behavior.AggressionLevel;
import dev.aicompanion.mod.behavior.AutonomyLevel;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.behavior.Talkativeness;
import java.util.List;
import java.util.Optional;

public record DialogueIntent(
    DialogueIntentType type,
    String originalMessage,
    Optional<CompanionDirective> directive,
    Optional<Talkativeness> talkativeness,
    Optional<AutonomyLevel> autonomy,
    Optional<AggressionLevel> aggression,
    Optional<Boolean> askBeforeBuilding,
    Optional<Boolean> teachMode,
    Optional<String> gatherTarget,
    Optional<String> buildTarget,
    Optional<String> terrainTarget,
    boolean learningMode,
    Optional<String> intentFamily,
    Optional<String> subaction,
    JsonObject slots,
    boolean clarificationRequired,
    Optional<String> unsupportedReason,
    List<String> canonicalActions,
    Optional<String> generatedReply,
    double confidence,
    String rationale,
    List<DialoguePlanStep> plan,
    List<String> memoryCitations,
    List<ActionClusterBinding> actionClusterBindings
) {
    public DialogueIntent {
        directive = directive == null ? Optional.empty() : directive;
        talkativeness = talkativeness == null ? Optional.empty() : talkativeness;
        autonomy = autonomy == null ? Optional.empty() : autonomy;
        aggression = aggression == null ? Optional.empty() : aggression;
        askBeforeBuilding = askBeforeBuilding == null ? Optional.empty() : askBeforeBuilding;
        teachMode = teachMode == null ? Optional.empty() : teachMode;
        gatherTarget = gatherTarget == null ? Optional.empty() : gatherTarget;
        buildTarget = buildTarget == null ? Optional.empty() : buildTarget;
        terrainTarget = terrainTarget == null ? Optional.empty() : terrainTarget;
        intentFamily = intentFamily == null ? Optional.empty() : intentFamily;
        subaction = subaction == null ? Optional.empty() : subaction;
        slots = slots == null ? new JsonObject() : slots.deepCopy();
        unsupportedReason = unsupportedReason == null ? Optional.empty() : unsupportedReason;
        canonicalActions = canonicalActions == null ? List.of() : List.copyOf(canonicalActions);
        generatedReply = generatedReply == null ? Optional.empty() : generatedReply;
        rationale = rationale == null || rationale.isBlank() ? "unspecified" : rationale;
        plan = plan == null ? List.of() : List.copyOf(plan);
        memoryCitations = memoryCitations == null ? List.of() : List.copyOf(memoryCitations);
        actionClusterBindings = actionClusterBindings == null ? List.of() : List.copyOf(actionClusterBindings);
    }

    public DialogueIntent(
        DialogueIntentType type,
        String originalMessage,
        Optional<CompanionDirective> directive,
        Optional<Talkativeness> talkativeness,
        Optional<AutonomyLevel> autonomy,
        Optional<AggressionLevel> aggression,
        Optional<Boolean> askBeforeBuilding,
        Optional<Boolean> teachMode,
        Optional<String> gatherTarget,
        Optional<String> buildTarget,
        Optional<String> terrainTarget,
        boolean learningMode,
        Optional<String> intentFamily,
        Optional<String> subaction,
        JsonObject slots,
        boolean clarificationRequired,
        Optional<String> unsupportedReason,
        List<String> canonicalActions,
        Optional<String> generatedReply,
        double confidence,
        String rationale,
        List<DialoguePlanStep> plan
    ) {
        this(
            type,
            originalMessage,
            directive,
            talkativeness,
            autonomy,
            aggression,
            askBeforeBuilding,
            teachMode,
            gatherTarget,
            buildTarget,
            terrainTarget,
            learningMode,
            intentFamily,
            subaction,
            slots,
            clarificationRequired,
            unsupportedReason,
            canonicalActions,
            generatedReply,
            confidence,
            rationale,
            plan,
            List.of(),
            List.of()
        );
    }

    public DialogueIntent(
        DialogueIntentType type,
        String originalMessage,
        Optional<CompanionDirective> directive,
        Optional<Talkativeness> talkativeness,
        Optional<AutonomyLevel> autonomy,
        Optional<AggressionLevel> aggression,
        Optional<Boolean> askBeforeBuilding,
        Optional<Boolean> teachMode,
        Optional<String> gatherTarget,
        Optional<String> buildTarget,
        Optional<String> terrainTarget,
        boolean learningMode,
        double confidence,
        String rationale
    ) {
        this(
            type,
            originalMessage,
            directive,
            talkativeness,
            autonomy,
            aggression,
            askBeforeBuilding,
            teachMode,
            gatherTarget,
            buildTarget,
            terrainTarget,
            learningMode,
            Optional.empty(),
            Optional.empty(),
            new JsonObject(),
            false,
            Optional.empty(),
            List.of(),
            Optional.empty(),
            confidence,
            rationale,
            List.of(),
            List.of(),
            List.of()
        );
    }

    public DialogueIntent(
        DialogueIntentType type,
        String originalMessage,
        Optional<CompanionDirective> directive,
        Optional<Talkativeness> talkativeness,
        Optional<AutonomyLevel> autonomy,
        Optional<AggressionLevel> aggression,
        Optional<Boolean> askBeforeBuilding,
        Optional<Boolean> teachMode,
        Optional<String> gatherTarget,
        Optional<String> buildTarget,
        Optional<String> terrainTarget,
        boolean learningMode,
        Optional<String> generatedReply,
        double confidence,
        String rationale,
        List<DialoguePlanStep> plan
    ) {
        this(
            type,
            originalMessage,
            directive,
            talkativeness,
            autonomy,
            aggression,
            askBeforeBuilding,
            teachMode,
            gatherTarget,
            buildTarget,
            terrainTarget,
            learningMode,
            Optional.empty(),
            Optional.empty(),
            new JsonObject(),
            false,
            Optional.empty(),
            List.of(),
            generatedReply,
            confidence,
            rationale,
            plan,
            List.of(),
            List.of()
        );
    }

    public static DialogueIntent freeform(String originalMessage, double confidence, String rationale) {
        return new DialogueIntent(
            DialogueIntentType.FREEFORM_CONVERSATION,
            originalMessage,
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            false,
            Optional.empty(),
            Optional.empty(),
            new JsonObject(),
            false,
            Optional.empty(),
            List.of(),
            Optional.empty(),
            confidence,
            rationale,
            List.of(),
            List.of(),
            List.of()
        );
    }

    public DialogueIntent withGeneratedReply(String reply) {
        return new DialogueIntent(
            this.type,
            this.originalMessage,
            this.directive,
            this.talkativeness,
            this.autonomy,
            this.aggression,
            this.askBeforeBuilding,
            this.teachMode,
            this.gatherTarget,
            this.buildTarget,
            this.terrainTarget,
            this.learningMode,
            this.intentFamily,
            this.subaction,
            this.slots,
            this.clarificationRequired,
            this.unsupportedReason,
            this.canonicalActions,
            Optional.ofNullable(reply).filter(value -> !value.isBlank()),
            this.confidence,
            this.rationale,
            this.plan,
            this.memoryCitations,
            this.actionClusterBindings
        );
    }

    public DialogueIntent withPlan(List<DialoguePlanStep> plan) {
        return new DialogueIntent(
            this.type,
            this.originalMessage,
            this.directive,
            this.talkativeness,
            this.autonomy,
            this.aggression,
            this.askBeforeBuilding,
            this.teachMode,
            this.gatherTarget,
            this.buildTarget,
            this.terrainTarget,
            this.learningMode,
            this.intentFamily,
            this.subaction,
            this.slots,
            this.clarificationRequired,
            this.unsupportedReason,
            this.canonicalActions,
            this.generatedReply,
            this.confidence,
            this.rationale,
            plan,
            this.memoryCitations,
            this.actionClusterBindings
        );
    }

    public DialogueIntent withMemoryCitations(List<String> memoryCitations) {
        return new DialogueIntent(
            this.type,
            this.originalMessage,
            this.directive,
            this.talkativeness,
            this.autonomy,
            this.aggression,
            this.askBeforeBuilding,
            this.teachMode,
            this.gatherTarget,
            this.buildTarget,
            this.terrainTarget,
            this.learningMode,
            this.intentFamily,
            this.subaction,
            this.slots,
            this.clarificationRequired,
            this.unsupportedReason,
            this.canonicalActions,
            this.generatedReply,
            this.confidence,
            this.rationale,
            this.plan,
            memoryCitations,
            this.actionClusterBindings
        );
    }

    public DialogueIntent withActionClusterBindings(List<ActionClusterBinding> actionClusterBindings) {
        return new DialogueIntent(
            this.type,
            this.originalMessage,
            this.directive,
            this.talkativeness,
            this.autonomy,
            this.aggression,
            this.askBeforeBuilding,
            this.teachMode,
            this.gatherTarget,
            this.buildTarget,
            this.terrainTarget,
            this.learningMode,
            this.intentFamily,
            this.subaction,
            this.slots,
            this.clarificationRequired,
            this.unsupportedReason,
            this.canonicalActions,
            this.generatedReply,
            this.confidence,
            this.rationale,
            this.plan,
            this.memoryCitations,
            actionClusterBindings
        );
    }

    public DialogueIntent withOmniMetadata(
        String family,
        String subaction,
        JsonObject slots,
        boolean clarificationRequired,
        String unsupportedReason,
        List<String> canonicalActions
    ) {
        return new DialogueIntent(
            this.type,
            this.originalMessage,
            this.directive,
            this.talkativeness,
            this.autonomy,
            this.aggression,
            this.askBeforeBuilding,
            this.teachMode,
            this.gatherTarget,
            this.buildTarget,
            this.terrainTarget,
            this.learningMode,
            Optional.ofNullable(family).filter(value -> !value.isBlank()),
            Optional.ofNullable(subaction).filter(value -> !value.isBlank()),
            slots == null ? new JsonObject() : slots,
            clarificationRequired,
            Optional.ofNullable(unsupportedReason).filter(value -> !value.isBlank()),
            canonicalActions == null ? List.of() : canonicalActions,
            this.generatedReply,
            this.confidence,
            this.rationale,
            this.plan,
            this.memoryCitations,
            this.actionClusterBindings
        );
    }

    public String planSummary() {
        if (this.plan.isEmpty()) {
            return "[]";
        }
        return this.plan.stream().map(DialoguePlanStep::summary).reduce((left, right) -> left + ", " + right).orElse("[]");
    }

    public Optional<String> omniCategory() {
        return this.intentFamily;
    }

    public DialogueIntent withTeachMode(boolean enabled) {
        return new DialogueIntent(
            this.type,
            this.originalMessage,
            this.directive,
            this.talkativeness,
            this.autonomy,
            this.aggression,
            this.askBeforeBuilding,
            Optional.of(enabled),
            this.gatherTarget,
            this.buildTarget,
            this.terrainTarget,
            this.learningMode,
            this.intentFamily,
            this.subaction,
            this.slots,
            this.clarificationRequired,
            this.unsupportedReason,
            this.canonicalActions,
            this.generatedReply,
            this.confidence,
            this.rationale,
            this.plan,
            this.memoryCitations,
            this.actionClusterBindings
        );
    }

    public DialogueIntent withSlots(JsonObject newSlots) {
        return new DialogueIntent(
            this.type,
            this.originalMessage,
            this.directive,
            this.talkativeness,
            this.autonomy,
            this.aggression,
            this.askBeforeBuilding,
            this.teachMode,
            this.gatherTarget,
            this.buildTarget,
            this.terrainTarget,
            this.learningMode,
            this.intentFamily,
            this.subaction,
            newSlots == null ? new JsonObject() : newSlots,
            this.clarificationRequired,
            this.unsupportedReason,
            this.canonicalActions,
            this.generatedReply,
            this.confidence,
            this.rationale,
            this.plan,
            this.memoryCitations,
            this.actionClusterBindings
        );
    }
}
