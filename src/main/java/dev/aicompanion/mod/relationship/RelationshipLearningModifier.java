package dev.aicompanion.mod.relationship;

import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import dev.aicompanion.mod.AiCompanionMod;

public final class RelationshipLearningModifier {
    public static final double COOP_LEARNING_BONUS = 1.3D;
    public static final double COOP_RANGE = 16.0D;

    private static final String NBT_SCOPE = "LearningScope";
    private static final String NBT_EXPERIMENT = "ExperimentAllowed";
    private static final String NBT_CODEGEN = "CodegenAllowed";
    private static final String NBT_VERIFIED_ONLY = "VerifiedOnly";
    private static final String NBT_COOP_BONUS = "LastCoopBonus";
    private static final String NBT_STATUS = "LastStatus";
    private static final String NBT_LEVEL = "LastRelationshipLevel";
    private static final String NBT_REPORT = "LastRelationshipReport";

    public enum LearningScope {
        DIRECT_ONLY,
        BASIC_AUTONOMY,
        EXTENDED_AUTONOMY,
        FULL_AUTONOMY
    }

    private LearningScope currentScope = LearningScope.DIRECT_ONLY;
    private boolean experimentsAllowed;
    private boolean codeGenerationAllowed;
    private boolean verifiedOnly = true;
    private double lastCoopBonus = 1.0D;
    private String lastStatus = "relationship.learning:idle";
    private String lastRelationshipLevel = "stranger";
    private String lastRelationshipReport = "";

    public String reevaluate(CompanionEntity companion) {
        RelationshipState state = companion == null ? null : companion.getRelationshipState();
        String previousLevel = this.lastRelationshipLevel;
        this.currentScope = resolveScope(state);
        this.experimentsAllowed = allowsExperiments(this.currentScope);
        this.codeGenerationAllowed = this.currentScope == LearningScope.FULL_AUTONOMY;
        this.verifiedOnly = this.currentScope == LearningScope.DIRECT_ONLY || this.currentScope == LearningScope.BASIC_AUTONOMY;
        this.lastRelationshipLevel = state == null ? "stranger" : state.relationshipLevel();
        this.lastStatus = "relationship.learning:scope=" + this.currentScope.name().toLowerCase(Locale.ROOT)
            + ":level=" + this.lastRelationshipLevel
            + ":experiment=" + this.experimentsAllowed
            + ":verified_only=" + this.verifiedOnly;
        if (!previousLevel.equals(this.lastRelationshipLevel)) {
            this.lastRelationshipReport = previousLevel.compareTo(this.lastRelationshipLevel) < 0
                ? ResponseTemplateLoader.get("trust_expanded", "relationship.learning:trust_expanded")
                : "relationship.learning:trust_reduced";
        }
        return this.lastStatus;
    }

    public boolean allowsExperimentalSkills() {
        return this.experimentsAllowed;
    }

    public boolean allowsCodeGeneration() {
        return this.codeGenerationAllowed;
    }

    public boolean requiresVerifiedSkillsOnly() {
        return this.verifiedOnly;
    }

    public boolean shouldAbortOnFailure() {
        return this.currentScope == LearningScope.DIRECT_ONLY || this.currentScope == LearningScope.BASIC_AUTONOMY;
    }

    public double applyCooperationBonus(CompanionEntity companion, String activityCode) {
        if (companion == null || companion.getOwnerPlayer() == null) {
            this.lastCoopBonus = 1.0D;
            return this.lastCoopBonus;
        }
        boolean closeEnough = companion.squaredDistanceTo(companion.getOwnerPlayer()) <= COOP_RANGE * COOP_RANGE;
        String normalizedActivity = normalize(activityCode);
        String currentWork = normalize(companion.getBehaviorSettings().getLastWorkCycleSummary());
        boolean sameActivity = normalizedActivity.isBlank() || currentWork.contains(normalizedActivity);
        this.lastCoopBonus = closeEnough && sameActivity ? COOP_LEARNING_BONUS : 1.0D;
        if (this.lastCoopBonus > 1.0D) {
            RelationshipState coopState = companion.getRelationshipState();
            if (coopState != null) {
                coopState.changeCooperation(1.0D);
            }
        }
        this.lastStatus = "relationship.learning:coop_bonus=" + formatDouble(this.lastCoopBonus) + ":activity=" + (normalizedActivity.isBlank() ? "general" : normalizedActivity);
        return this.lastCoopBonus;
    }

    public Map<String, String> snapshot() {
        Map<String, String> snapshot = new LinkedHashMap<>();
        snapshot.put("relationship_learning_scope", this.currentScope.name().toLowerCase(Locale.ROOT));
        snapshot.put("relationship_learning_experiment", String.valueOf(this.experimentsAllowed));
        snapshot.put("relationship_learning_codegen", String.valueOf(this.codeGenerationAllowed));
        snapshot.put("relationship_learning_verified_only", String.valueOf(this.verifiedOnly));
        snapshot.put("relationship_learning_coop_bonus", formatDouble(this.lastCoopBonus));
        snapshot.put("relationship_learning_status", this.lastStatus);
        snapshot.put("relationship_learning_report", this.lastRelationshipReport.isBlank() ? "none" : this.lastRelationshipReport);
        return snapshot;
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.putString(NBT_SCOPE, this.currentScope.name());
        nbt.putBoolean(NBT_EXPERIMENT, this.experimentsAllowed);
        nbt.putBoolean(NBT_CODEGEN, this.codeGenerationAllowed);
        nbt.putBoolean(NBT_VERIFIED_ONLY, this.verifiedOnly);
        nbt.putDouble(NBT_COOP_BONUS, this.lastCoopBonus);
        nbt.putString(NBT_STATUS, this.lastStatus);
        nbt.putString(NBT_LEVEL, this.lastRelationshipLevel);
        nbt.putString(NBT_REPORT, this.lastRelationshipReport);
    }

    public void readNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        if (nbt.contains(NBT_SCOPE)) {
            try {
                this.currentScope = LearningScope.valueOf(nbt.getString(NBT_SCOPE));
            } catch (IllegalArgumentException exception) {
                AiCompanionMod.LOGGER.debug("Invalid LearningScope in NBT, defaulting to DIRECT_ONLY", exception);
                this.currentScope = LearningScope.DIRECT_ONLY;
            }
        }
        this.experimentsAllowed = nbt.contains(NBT_EXPERIMENT) && nbt.getBoolean(NBT_EXPERIMENT);
        this.codeGenerationAllowed = nbt.contains(NBT_CODEGEN) && nbt.getBoolean(NBT_CODEGEN);
        this.verifiedOnly = !nbt.contains(NBT_VERIFIED_ONLY) || nbt.getBoolean(NBT_VERIFIED_ONLY);
        this.lastCoopBonus = nbt.contains(NBT_COOP_BONUS) ? Math.max(1.0D, nbt.getDouble(NBT_COOP_BONUS)) : 1.0D;
        this.lastStatus = nbt.contains(NBT_STATUS) ? normalize(nbt.getString(NBT_STATUS)) : "relationship.learning:idle";
        this.lastRelationshipLevel = nbt.contains(NBT_LEVEL) ? normalize(nbt.getString(NBT_LEVEL)) : "stranger";
        this.lastRelationshipReport = nbt.contains(NBT_REPORT) ? nbt.getString(NBT_REPORT) : "";
    }

    private static LearningScope resolveScope(RelationshipState state) {
        String level = state == null ? "stranger" : state.relationshipLevel();
        return switch (level) {
            case "best_friend", "friend" -> state != null && state.trust() >= 80 ? LearningScope.FULL_AUTONOMY : LearningScope.EXTENDED_AUTONOMY;
            case "acquaintance" -> LearningScope.BASIC_AUTONOMY;
            default -> LearningScope.DIRECT_ONLY;
        };
    }

    private static boolean allowsExperiments(LearningScope scope) {
        return scope == LearningScope.EXTENDED_AUTONOMY || scope == LearningScope.FULL_AUTONOMY;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static String formatDouble(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
