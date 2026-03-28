package dev.aicompanion.mod.relationship;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import dev.aicompanion.mod.AiCompanionMod;

public final class RelationshipState {
    private static final String TRUST_KEY = "Trust";
    private static final String FAMILIARITY_KEY = "Familiarity";
    private static final String COOPERATION_KEY = "Cooperation";
    private static final String SHARED_EXPERIENCES_KEY = "SharedExperiences";
    private static final String DAYS_KNOWN_KEY = "DaysKnown";
    public static final int TRUST_LEVEL_1 = 30;
    public static final int TRUST_LEVEL_2 = 60;
    public static final int TRUST_LEVEL_3 = 80;
    public static final double STRANGER_FOLLOW_DIST = 5.0D;
    public static final double FRIEND_FOLLOW_DIST = 3.0D;
    public static final double BEST_FRIEND_FOLLOW_DIST = 2.0D;
    public static final double STRANGER_RANGE = 10.0D;
    public static final double ACQUAINTANCE_RANGE = 30.0D;
    public static final double FRIEND_RANGE = 100.0D;
    public static final double COMBAT_COOP_BONUS = 2.0D;
    public static final double BUILD_FAM_BONUS = 1.0D;
    public static final double CHAT_TRUST_BONUS = 1.0D;
    public static final double ATTACK_TRUST_PENALTY = -10.0D;
    public static final double IGNORE_FAM_PENALTY = -1.0D;
    public static final double ABANDON_TRUST_PENALTY = -5.0D;
    public static final int LONG_TERM_DAYS = 30;
    public static final double STABILITY_MULTIPLIER = 0.5D;
    public static final double GIFT_TRUST_RECOVERY = 3.0D;
    public static final double APOLOGY_FAM_RECOVERY = 2.0D;
    static final double COOPERATION_SUCCESS_BONUS = 2.0D;
    static final double COOPERATION_FAILURE_PENALTY = 0.5D;
    static final String NBT_KEY_MILESTONES = "milestones";
    static final String NBT_KEY_GIFT_HISTORY = "gift_history";
    static final String NBT_KEY_BETRAYAL_COUNT = "betrayal_count";
    static final String NBT_VERSION_KEY = "rel_version";
    static final int NBT_VERSION = 2;
    static final String TITLE_STRANGER = "title.stranger";
    static final String TITLE_ACQUAINTANCE = "title.acquaintance";
    static final String TITLE_FRIEND = "title.friend";
    static final String TITLE_CLOSE_FRIEND = "title.close_friend";
    static final String TITLE_BEST_FRIEND = "title.best_friend";

    private final RelationshipMilestoneTracker milestoneTracker = new RelationshipMilestoneTracker();
    private final RelationshipEventLogger eventLogger = new RelationshipEventLogger();
    // ── Wired relationship orphan subsystems ──────────────────────────────
    private final ApologyForgivenessCycle apologyForgivenessCycle = new ApologyForgivenessCycle();
    private final GiftAppreciator giftAppreciator = new GiftAppreciator();
    private final RelationshipAutonomyAdapter relationshipAutonomyAdapter = new RelationshipAutonomyAdapter();
    private final RelationshipCombatModifier relationshipCombatModifier = new RelationshipCombatModifier();
    private final RelationshipDisplayData relationshipDisplayData = new RelationshipDisplayData();
    private final RelationshipEmotionModifier relationshipEmotionModifier = new RelationshipEmotionModifier();
    private final SharedDangerBonder sharedDangerBonder = new SharedDangerBonder();
    private final SharedMemoryBond sharedMemoryBond = new SharedMemoryBond();
    private final TrustGatedAbilities trustGatedAbilities = new TrustGatedAbilities();
    private final RelationshipTrustTest relationshipTrustTest = new RelationshipTrustTest();
    private int trust = 10;
    private int familiarity = 5;
    private int cooperation = 5;
    private String lastMilestoneCode = "";
    private int betrayalCount;
    private long totalInteractions;
    private int sharedExperiences;
    private int daysKnown;
    private final List<String> milestones = new ArrayList<>();
    private final Map<String, Double> giftPreferences = new LinkedHashMap<>();

    public void onCommandAccepted() {
        RelationshipSnapshot before = snapshot();
        this.familiarity = Math.min(100, this.familiarity + 1);
        this.cooperation = Math.min(100, this.cooperation + 1);
        recordRelationshipChange("command_accepted", before);
    }

    public void onTeachModeEnabled() {
        RelationshipSnapshot before = snapshot();
        this.trust = Math.min(100, this.trust + 1);
        recordRelationshipChange("teach_mode_enabled", before);
    }

    public void onTaskInterrupted() {
        RelationshipSnapshot before = snapshot();
        this.cooperation = Math.max(0, this.cooperation - 1);
        recordRelationshipChange("task_interrupted", before);
    }

    public void onTaskResumed() {
        RelationshipSnapshot before = snapshot();
        this.cooperation = Math.min(100, this.cooperation + 1);
        recordRelationshipChange("task_resumed", before);
    }

    public int trust() {
        return this.trust;
    }

    public int familiarity() {
        return this.familiarity;
    }

    public int cooperation() {
        return this.cooperation;
    }

    public int betrayalCount() {
        return this.betrayalCount;
    }

    public long totalInteractions() {
        return this.totalInteractions;
    }

    public int sharedExperiences() {
        return this.sharedExperiences;
    }

    public int daysKnown() {
        return this.daysKnown;
    }

    public List<String> milestones() {
        return List.copyOf(this.milestones);
    }

    public Map<String, Double> giftPreferences() {
        return Map.copyOf(this.giftPreferences);
    }

    public void addCooperation(float amount) {
        RelationshipSnapshot before = snapshot();
        int delta = Math.round(amount);
        this.cooperation = Math.max(0, Math.min(100, this.cooperation + delta));
        recordRelationshipChange("cooperation_adjusted", before);
    }

    public void addCooperationFromTask(String taskType, boolean success) {
        RelationshipSnapshot before = snapshot();
        double delta = success ? COOPERATION_SUCCESS_BONUS : -COOPERATION_FAILURE_PENALTY;
        if (taskType != null && taskType.contains("combat") && success) {
            delta += 1.0D;
        }
        this.cooperation = clampStat(this.cooperation + delta);
        recordRelationshipChange("task_cooperation", before);
    }

    public void onCombatComplete(dev.aicompanion.mod.combat.CombatMode mode, boolean survived, int defeated) {
        RelationshipSnapshot before = snapshot();
        if (survived) {
            this.familiarity = Math.min(100, this.familiarity + 1);
            switch (mode) {
                case DEFENSIVE -> {
                    this.trust = Math.min(100, this.trust + 3);
                }
                case BALANCED -> {
                    this.trust = Math.min(100, this.trust + 2);
                    this.cooperation = Math.min(100, this.cooperation + 1);
                }
                case AGGRESSIVE -> {
                    this.trust = Math.min(100, this.trust + 1);
                    this.cooperation = Math.min(100, this.cooperation + 1);
                }
            }
            if (defeated >= 10) {
                this.trust = Math.min(100, this.trust + 1);
            }
            if (defeated >= 5) {
                this.cooperation = Math.min(100, this.cooperation + 1);
            }
        } else {
            this.trust = Math.max(0, this.trust - 1);
            this.cooperation = Math.max(0, this.cooperation - 1);
        }
        recordRelationshipChange("combat_complete", before);
    }

    public void onPlayerPraise() {
        RelationshipSnapshot before = snapshot();
        this.trust = Math.min(100, this.trust + 2);
        this.cooperation = Math.min(100, this.cooperation + 1);
        recordRelationshipChange("player_praise", before);
    }

    public void onPlayerCriticism() {
        RelationshipSnapshot before = snapshot();
        this.trust = Math.max(0, this.trust - 1);
        recordRelationshipChange("player_criticism", before);
    }

    public void onGiftReceived() {
        RelationshipSnapshot before = snapshot();
        this.trust = Math.min(100, this.trust + 3);
        this.familiarity = Math.min(100, this.familiarity + 2);
        recordRelationshipChange("gift_received", before);
    }

    public void onLongAbsence(long ticksAway) {
        if (ticksAway <= 0) return;
        RelationshipSnapshot before = snapshot();
        int periods = (int) (ticksAway / 1200L);
        this.familiarity = Math.max(0, this.familiarity - periods);
        recordRelationshipChange("long_absence", before);
    }

    public void onReunion() {
        RelationshipSnapshot before = snapshot();
        this.familiarity = Math.min(100, this.familiarity + 2);
        this.cooperation = Math.min(100, this.cooperation + 1);
        recordRelationshipChange("reunion", before);
    }

    public String relationshipLevel() {
        int total = this.trust + this.familiarity + this.cooperation;
        if (total >= 245) return "best_friend";
        if (total >= 150) return "friend";
        if (total >= 60) return "acquaintance";
        return "stranger";
    }

    public int autonomyLevel() {
        if (this.trust < TRUST_LEVEL_1) {
            return 0;
        }
        if (this.trust < TRUST_LEVEL_2) {
            return 1;
        }
        if (this.trust < TRUST_LEVEL_3) {
            return 2;
        }
        return 3;
    }

    public boolean requiresPermissionForAutonomy() {
        return autonomyLevel() == 0;
    }

    public boolean shouldRefuseCommand() {
        return false;
    }

    public String dialogueToneCode() {
        return switch (relationshipLevel()) {
            case "best_friend" -> "intimate";
            case "friend" -> "casual";
            case "acquaintance" -> "polite";
            default -> "formal";
        };
    }

    public double getFollowDistance() {
        return switch (relationshipLevel()) {
            case "best_friend" -> BEST_FRIEND_FOLLOW_DIST;
            case "friend" -> FRIEND_FOLLOW_DIST;
            case "acquaintance" -> 4.0D;
            default -> STRANGER_FOLLOW_DIST;
        };
    }

    public double getRiskTolerance() {
        return switch (relationshipLevel()) {
            case "best_friend" -> 1.0D;
            case "friend" -> 0.75D;
            case "acquaintance" -> 0.5D;
            default -> 0.25D;
        };
    }

    public int getHumorLevel() {
        return switch (relationshipLevel()) {
            case "best_friend" -> 5;
            case "friend" -> 3;
            case "acquaintance" -> 1;
            default -> 0;
        };
    }

    public double getProactiveDialogueMultiplier() {
        return switch (relationshipLevel()) {
            case "best_friend" -> 1.5D;
            case "friend" -> 1.0D;
            case "acquaintance" -> 0.5D;
            default -> 0.2D;
        };
    }

    public double getDangerAlertFrequency() {
        return switch (relationshipLevel()) {
            case "best_friend" -> 1.4D;
            case "friend" -> 1.0D;
            case "acquaintance" -> 0.7D;
            default -> 0.4D;
        };
    }

    public double getExplorationRange() {
        return switch (relationshipLevel()) {
            case "best_friend" -> Double.MAX_VALUE;
            case "friend" -> FRIEND_RANGE;
            case "acquaintance" -> ACQUAINTANCE_RANGE;
            default -> STRANGER_RANGE;
        };
    }

    public int getBuildHelpLevel() {
        return switch (relationshipLevel()) {
            case "best_friend" -> 3;
            case "friend" -> 2;
            case "acquaintance" -> 1;
            default -> 0;
        };
    }

    public int getMiningShareLevel() {
        return switch (relationshipLevel()) {
            case "best_friend" -> 3;
            case "friend" -> 2;
            case "acquaintance" -> 1;
            default -> 0;
        };
    }

    public int getItemShareWillingness() {
        return switch (relationshipLevel()) {
            case "best_friend" -> 3;
            case "friend" -> 2;
            case "acquaintance" -> 1;
            default -> 0;
        };
    }

    public double getCombatLoyalty() {
        return switch (relationshipLevel()) {
            case "best_friend" -> 1.0D;
            case "friend" -> 0.8D;
            case "acquaintance" -> 0.55D;
            default -> 0.35D;
        };
    }

    public boolean allowsProactiveDialogue() {
        return !"stranger".equals(relationshipLevel());
    }

    public boolean canSharePastMemories() {
        return "friend".equals(relationshipLevel()) || "best_friend".equals(relationshipLevel());
    }

    public String commandAcknowledgementKey() {
        return switch (dialogueToneCode()) {
            case "casual" -> "command_acknowledge.casual";
            case "intimate" -> "command_acknowledge.friendly";
            default -> "command_acknowledge.formal";
        };
    }

    public String farewellTemplateKey() {
        return switch (dialogueToneCode()) {
            case "casual" -> "farewell.casual";
            case "intimate" -> "farewell.intimate";
            case "formal", "polite" -> "farewell.formal";
            default -> "farewell.friendly";
        };
    }

    public String getRelationshipSummary() {
        return "relationship:summary:level=" + relationshipLevel()
            + ":trust=" + this.trust
            + ":fam=" + this.familiarity
            + ":coop=" + this.cooperation
            + ":shared=" + this.sharedExperiences
            + ":days=" + this.daysKnown
            + ":milestones=" + this.milestones.size();
    }

    public void recordSharedExperience(String eventType) {
        RelationshipSnapshot before = snapshot();
        this.sharedExperiences++;
        if (eventType != null && !eventType.isBlank()) {
            String normalized = eventType.trim().toLowerCase(java.util.Locale.ROOT);
            if (normalized.contains("combat")) {
                this.cooperation = clampStat(this.cooperation + COMBAT_COOP_BONUS);
            } else if (normalized.contains("build")) {
                this.familiarity = clampStat(this.familiarity + BUILD_FAM_BONUS);
            } else if (normalized.contains("chat") || normalized.contains("dialogue")) {
                this.trust = clampStat(this.trust + CHAT_TRUST_BONUS);
            }
        }
        recordRelationshipChange("shared_experience", before);
    }

    public void onPlayerAttack() {
        RelationshipSnapshot before = snapshot();
        this.trust = clampStat(this.trust + ATTACK_TRUST_PENALTY);
        this.betrayalCount++;
        recordRelationshipChange("player_attack", before);
    }

    public void onIgnoredByPlayer() {
        RelationshipSnapshot before = snapshot();
        double penalty = this.daysKnown >= LONG_TERM_DAYS ? IGNORE_FAM_PENALTY * STABILITY_MULTIPLIER : IGNORE_FAM_PENALTY;
        this.familiarity = clampStat(this.familiarity + penalty);
        recordRelationshipChange("player_ignored", before);
    }

    public void onAbandonedInDanger() {
        RelationshipSnapshot before = snapshot();
        double penalty = this.daysKnown >= LONG_TERM_DAYS ? ABANDON_TRUST_PENALTY * STABILITY_MULTIPLIER : ABANDON_TRUST_PENALTY;
        this.trust = clampStat(this.trust + penalty);
        recordRelationshipChange("danger_abandoned", before);
    }

    public void recoverTrustFromGift() {
        RelationshipSnapshot before = snapshot();
        this.trust = clampStat(this.trust + GIFT_TRUST_RECOVERY);
        recordRelationshipChange("trust_recovered_gift", before);
    }

    public void recoverFamiliarityFromApology() {
        RelationshipSnapshot before = snapshot();
        this.familiarity = clampStat(this.familiarity + APOLOGY_FAM_RECOVERY);
        recordRelationshipChange("familiarity_recovered_apology", before);
    }

    public void advanceKnownDays(int deltaDays) {
        if (deltaDays <= 0) {
            return;
        }
        this.daysKnown = Math.max(this.daysKnown, this.daysKnown + deltaDays);
    }

    public String statusCode() {
        return "relationship:trust=" + this.trust + ":fam=" + this.familiarity
            + ":coop=" + this.cooperation + ":level=" + relationshipLevel();
    }

    public String lastMilestoneCode() {
        return this.lastMilestoneCode;
    }

    public java.util.List<RelationshipEventLogger.RelationshipEvent> recentEvents(int count) {
        return this.eventLogger.getRecentEvents(count);
    }

    public void writeNbt(NbtCompound nbt) {
        nbt.putInt(TRUST_KEY, this.trust);
        nbt.putInt(FAMILIARITY_KEY, this.familiarity);
        nbt.putInt(COOPERATION_KEY, this.cooperation);
        nbt.putInt(SHARED_EXPERIENCES_KEY, this.sharedExperiences);
        nbt.putInt(DAYS_KNOWN_KEY, this.daysKnown);
    }

    public void readNbt(NbtCompound nbt) {
        this.trust = nbt.getInt(TRUST_KEY);
        this.familiarity = nbt.getInt(FAMILIARITY_KEY);
        this.cooperation = nbt.getInt(COOPERATION_KEY);
        this.sharedExperiences = nbt.contains(SHARED_EXPERIENCES_KEY) ? nbt.getInt(SHARED_EXPERIENCES_KEY) : 0;
        this.daysKnown = nbt.contains(DAYS_KNOWN_KEY) ? nbt.getInt(DAYS_KNOWN_KEY) : 0;
        this.milestoneTracker.setLastKnownLevel(relationshipLevel());
    }

    public void writeExtendedNbt(NbtCompound nbt) {
        NbtCompound milestonesTag = new NbtCompound();
        for (int i = 0; i < this.milestones.size(); i++) {
            milestonesTag.putString("milestone_" + i, this.milestones.get(i));
        }
        nbt.put(NBT_KEY_MILESTONES, milestonesTag);
        NbtCompound giftHistoryTag = new NbtCompound();
        this.giftPreferences.forEach(giftHistoryTag::putDouble);
        nbt.put(NBT_KEY_GIFT_HISTORY, giftHistoryTag);
        nbt.putInt(NBT_KEY_BETRAYAL_COUNT, this.betrayalCount);
    }

    public void readExtendedNbt(NbtCompound nbt) {
        this.milestones.clear();
        this.giftPreferences.clear();
        this.betrayalCount = 0;
        if (nbt == null) {
            return;
        }
        if (nbt.contains(NBT_KEY_MILESTONES)) {
            NbtCompound milestonesTag = nbt.getCompound(NBT_KEY_MILESTONES);
            for (String key : milestonesTag.getKeys()) {
                this.milestones.add(milestonesTag.getString(key));
            }
        }
        if (nbt.contains(NBT_KEY_GIFT_HISTORY)) {
            NbtCompound giftHistoryTag = nbt.getCompound(NBT_KEY_GIFT_HISTORY);
            for (String key : giftHistoryTag.getKeys()) {
                this.giftPreferences.put(key, giftHistoryTag.getDouble(key));
            }
        }
        if (nbt.contains(NBT_KEY_BETRAYAL_COUNT)) {
            this.betrayalCount = nbt.getInt(NBT_KEY_BETRAYAL_COUNT);
        }
    }

    public void writeFullRelationshipNbt(NbtCompound nbt) {
        nbt.putInt(NBT_VERSION_KEY, NBT_VERSION);
        writeNbt(nbt);
        writeExtendedNbt(nbt);
    }

    public String getRelationshipTitle(double trustValue) {
        if (trustValue >= 95.0D) {
            return TITLE_BEST_FRIEND;
        }
        if (trustValue >= 80.0D) {
            return TITLE_CLOSE_FRIEND;
        }
        if (trustValue >= 50.0D) {
            return TITLE_FRIEND;
        }
        if (trustValue >= 20.0D) {
            return TITLE_ACQUAINTANCE;
        }
        return TITLE_STRANGER;
    }

    private void recordRelationshipChange(String eventType, RelationshipSnapshot before) {
        RelationshipSnapshot after = snapshot();
        this.totalInteractions++;
        this.eventLogger.log(
            eventType,
            before.trust(),
            after.trust(),
            before.familiarity(),
            after.familiarity()
        );
        this.lastMilestoneCode = this.milestoneTracker.checkMilestone(this).orElse("");
        if (!this.lastMilestoneCode.isBlank()) {
            this.milestones.add(this.lastMilestoneCode);
        }
    }

    private RelationshipSnapshot snapshot() {
        return new RelationshipSnapshot(this.trust, this.familiarity, this.cooperation);
    }

    public void changeTrust(double delta) {
        this.trust = clampStat(this.trust + delta);
    }

    /**
     * Called by the tutorial reward system to increase trust.
     */
    public void onTutorialReward(int trustBonus) {
        RelationshipSnapshot before = snapshot();
        this.trust = Math.min(100, this.trust + trustBonus);
        recordRelationshipChange("tutorial_reward", before);
    }

    public void changeFamiliarity(double delta) {
        this.familiarity = clampStat(this.familiarity + delta);
    }

    public void changeCooperation(double delta) {
        this.cooperation = clampStat(this.cooperation + delta);
    }

    public void incrementBetrayalCount() {
        this.betrayalCount++;
    }

    public void recordGiftPreference(String itemType, double reactionScore) {
        if (itemType == null || itemType.isBlank()) {
            return;
        }
        this.giftPreferences.put(itemType, reactionScore);
    }

    private int clampStat(double value) {
        return Math.max(0, Math.min(100, (int) Math.round(value)));
    }

    // ── Wired orphan accessors ──────────────────────────────
    public ApologyForgivenessCycle getApologyForgivenessCycle() { return this.apologyForgivenessCycle; }
    public GiftAppreciator getGiftAppreciator() { return this.giftAppreciator; }
    public RelationshipAutonomyAdapter getRelationshipAutonomyAdapter() { return this.relationshipAutonomyAdapter; }
    public RelationshipCombatModifier getRelationshipCombatModifier() { return this.relationshipCombatModifier; }
    public RelationshipDisplayData getRelationshipDisplayData() { return this.relationshipDisplayData; }
    public RelationshipEmotionModifier getRelationshipEmotionModifier() { return this.relationshipEmotionModifier; }
    public SharedDangerBonder getSharedDangerBonder() { return this.sharedDangerBonder; }
    public SharedMemoryBond getSharedMemoryBond() { return this.sharedMemoryBond; }
    public TrustGatedAbilities getTrustGatedAbilities() { return this.trustGatedAbilities; }
    public RelationshipTrustTest getRelationshipTrustTest() { return this.relationshipTrustTest; }

    /** Checks if a trust-gated ability is unlocked at the current trust level. */
    public boolean isAbilityUnlocked(String abilityCode) {
        try { return this.trustGatedAbilities.isAbilityUnlocked(abilityCode, this.trust); } catch (Exception e) { return false; }
    }

    /** Returns the autonomy level based on current trust. */
    public int getAutonomyLevelFromTrust() {
        try { return this.relationshipAutonomyAdapter.getAutonomyLevel(this.trust); } catch (Exception e) { return 0; }
    }

    /** Returns display data for the UI. */
    public RelationshipDisplayData.DisplayData buildDisplayData() {
        try { return this.relationshipDisplayData.buildDisplayData(this); } catch (Exception e) { return null; }
    }

    /** Processes shared combat events for relationship bonding. */
    public void onSharedCombat(int enemyCount, double combinedDamageDealt) {
        try { this.sharedDangerBonder.onSharedCombat(this, enemyCount, combinedDamageDealt); } catch (Exception ignored) { AiCompanionMod.LOGGER.debug("[RelationshipState] Swallowed exception", ignored); }
    }

    /** Returns combat protection priority based on relationship. */
    public int getProtectionPriority() {
        try { return this.relationshipCombatModifier.getProtectionPriority(this.trust); } catch (Exception e) { return 50; }
    }

    private record RelationshipSnapshot(int trust, int familiarity, int cooperation) {
    }
}
