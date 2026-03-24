package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.SocialStyle;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import net.minecraft.nbt.NbtCompound;

public final class MischiefSystem {
    public static final long MISCHIEF_COOLDOWN_TICKS = 12000L;
    public static final int ITEM_HIDE_TRUST_THRESHOLD = 60;
    public static final double FAKE_ALERT_CHANCE = 0.02D;
    public static final int FAKE_ALERT_TRUST_THRESHOLD = 75;
    public static final double EXAGGERATION_CHANCE = 0.1D;
    public static final int COWARD_ENEMY_THRESHOLD = 3;
    public static final double COWARD_CHANCE = 0.15D;
    public static final double GREED_CHANCE = 0.12D;
    public static final int HARSH_MISCHIEF_PENALTY = -1;
    public static final int LAUGH_MISCHIEF_BONUS = 1;
    public static final double POSITIVE_ADAPT_STEP = 0.1D;
    public static final double NEGATIVE_ADAPT_STEP = -0.2D;
    private static final String NBT_LAST_MISCHIEF_TICK = "dialogue_mischief_last_tick";
    private static final String NBT_MISCHIEF_MULTIPLIER = "dialogue_mischief_multiplier";
    private static final double MIN_MISCHIEF_MULTIPLIER = 0.2D;
    private static final double MAX_MISCHIEF_MULTIPLIER = 2.0D;
    private static final String TEMPLATE_ITEM_HIDE = "mischief_item_hide";
    private static final String TEMPLATE_FAKE_ALERT = "mischief_fake_alert";
    private static final String TEMPLATE_FAKE_ALERT_REVEAL = "mischief_fake_alert_reveal";
    private static final String TEMPLATE_EXAGGERATION = "mischief_exaggeration";
    private static final String TEMPLATE_COWARD = "mischief_coward";
    private static final String TEMPLATE_GREED = "mischief_greed";
    private long lastMischiefTick = Long.MIN_VALUE;
    private double mischiefMultiplier = 1.0D;
    private double styleMischiefScale = 1.0D;

    public Optional<String> tick(CompanionEntity companion, long currentTick) {
        if (companion == null || !canTrigger(currentTick)) {
            return Optional.empty();
        }
        EmotionState emotion = companion.getEmotionController().getCurrent();
        SocialStyle style = companion.getBehaviorSettings().getSocialStyle();
        int trust = companion.getRelationshipState().trust();
        int enemyCount = companion.getPerceptionSnapshot() == null ? 0 : companion.getPerceptionSnapshot().nearbyHostileCount();
        if (shouldSuppressMischief(companion.isInCombat(), companion.isSleeping(), emotion)) {
            return Optional.empty();
        }
        Random random = new Random(seedFor(companion, currentTick));
        List<String> candidates = new ArrayList<>();
        checkItemHidePrank(companion).ifPresent(candidates::add);
        if (roll(random, FAKE_ALERT_CHANCE, style)) {
            checkFakeAlert(companion).ifPresent(candidates::add);
        }
        if (roll(random, EXAGGERATION_CHANCE, style)) {
            checkExaggeration(companion.getBehaviorSettings().getLastWorkCycleSummary()).ifPresent(candidates::add);
        }
        if (roll(random, COWARD_CHANCE, style)) {
            checkCowardMoment(companion, enemyCount).ifPresent(candidates::add);
        }
        if (roll(random, GREED_CHANCE, style)) {
            checkGreedMoment(companion).ifPresent(candidates::add);
        }
        if (candidates.isEmpty()) {
            return Optional.empty();
        }
        String selected = candidates.get(random.nextInt(candidates.size()));
        this.lastMischiefTick = currentTick;
        return Optional.of(selected);
    }

    public Optional<String> checkItemHidePrank(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        SocialStyle style = companion.getBehaviorSettings().getSocialStyle();
        int trust = companion.getRelationshipState().trust();
        boolean hasItem = !companion.getMainHandStack().isEmpty() || !companion.getOffHandStack().isEmpty();
        if (style != SocialStyle.PLAYFUL || trust < ITEM_HIDE_TRUST_THRESHOLD || !hasItem) {
            return Optional.empty();
        }
        return Optional.of(ResponseTemplateLoader.get(TEMPLATE_ITEM_HIDE, ""))
            .filter(value -> !value.isBlank());
    }

    public Optional<String> checkFakeAlert(CompanionEntity companion) {
        if (companion == null) {
            return Optional.empty();
        }
        SocialStyle style = companion.getBehaviorSettings().getSocialStyle();
        int trust = companion.getRelationshipState().trust();
        int nearbyHostiles = companion.getPerceptionSnapshot() == null ? 0 : companion.getPerceptionSnapshot().nearbyHostileCount();
        if (trust < FAKE_ALERT_TRUST_THRESHOLD || nearbyHostiles > 0 || style == SocialStyle.QUIET || style == SocialStyle.FAITHFUL) {
            return Optional.empty();
        }
        String prank = ResponseTemplateLoader.get(TEMPLATE_FAKE_ALERT, "");
        String reveal = ResponseTemplateLoader.get(TEMPLATE_FAKE_ALERT_REVEAL, "");
        String joined = joinNonBlank(prank, reveal);
        return joined.isBlank() ? Optional.empty() : Optional.of(joined);
    }

    public Optional<String> checkExaggeration(String eventCode) {
        String normalized = eventCode == null ? "" : eventCode.trim().toLowerCase();
        if (normalized.isBlank()) {
            return Optional.empty();
        }
        if (!normalized.contains("combat")
            && !normalized.contains("discovery")
            && !normalized.contains("success")
            && !normalized.contains("gather")
            && !normalized.contains("build")) {
            return Optional.empty();
        }
        return Optional.of(ResponseTemplateLoader.get(TEMPLATE_EXAGGERATION, ""))
            .filter(value -> !value.isBlank());
    }

    public Optional<String> checkCowardMoment(CompanionEntity companion, int enemyCount) {
        if (companion == null) {
            return Optional.empty();
        }
        SocialStyle style = companion.getBehaviorSettings().getSocialStyle();
        if ((style != SocialStyle.PLAYFUL && style != SocialStyle.FREEBIRD) || enemyCount < COWARD_ENEMY_THRESHOLD) {
            return Optional.empty();
        }
        return Optional.of(ResponseTemplateLoader.get(TEMPLATE_COWARD, ""))
            .filter(value -> !value.isBlank());
    }

    public Optional<String> checkGreedMoment(CompanionEntity companion) {
        if (companion == null || companion.getBehaviorSettings().getSocialStyle() != SocialStyle.PLAYFUL) {
            return Optional.empty();
        }
        String inventorySummary = companion.getBehaviorSettings().getLastInventorySummary();
        String normalized = inventorySummary == null ? "" : inventorySummary.toLowerCase();
        if (!normalized.contains("diamond") && !normalized.contains("emerald")) {
            return Optional.empty();
        }
        return Optional.of(ResponseTemplateLoader.get(TEMPLATE_GREED, ""))
            .filter(value -> !value.isBlank());
    }

    public int applyMischiefRelationshipEffect(String mischiefType, int currentTrust) {
        String normalized = mischiefType == null ? "" : mischiefType.trim().toLowerCase();
        if (normalized.contains("fake_alert")) {
            return currentTrust >= FAKE_ALERT_TRUST_THRESHOLD ? 0 : HARSH_MISCHIEF_PENALTY;
        }
        if (normalized.contains("laugh")) {
            return LAUGH_MISCHIEF_BONUS;
        }
        return 0;
    }

    public void adaptFrequency(boolean playerLaughed) {
        double step = playerLaughed ? POSITIVE_ADAPT_STEP : NEGATIVE_ADAPT_STEP;
        this.mischiefMultiplier = clamp(this.mischiefMultiplier + step, MIN_MISCHIEF_MULTIPLIER, MAX_MISCHIEF_MULTIPLIER);
    }

    public boolean shouldSuppressMischief(boolean inCombat, boolean sleeping, EmotionState emotion) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        return inCombat || sleeping || resolved == EmotionState.SAD || resolved == EmotionState.AFRAID;
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.putLong(NBT_LAST_MISCHIEF_TICK, this.lastMischiefTick);
        nbt.putDouble(NBT_MISCHIEF_MULTIPLIER, this.mischiefMultiplier);
    }

    public void readNbt(NbtCompound nbt) {
        if (nbt == null) {
            this.lastMischiefTick = Long.MIN_VALUE;
            this.mischiefMultiplier = 1.0D;
            return;
        }
        this.lastMischiefTick = nbt.contains(NBT_LAST_MISCHIEF_TICK) ? nbt.getLong(NBT_LAST_MISCHIEF_TICK) : Long.MIN_VALUE;
        this.mischiefMultiplier = clamp(
            nbt.contains(NBT_MISCHIEF_MULTIPLIER) ? nbt.getDouble(NBT_MISCHIEF_MULTIPLIER) : 1.0D,
            MIN_MISCHIEF_MULTIPLIER,
            MAX_MISCHIEF_MULTIPLIER
        );
    }

    public double mischiefMultiplier() {
        return this.mischiefMultiplier;
    }

    public void applyDialogueBehavior(SocialStyleDialogueIntegrator.DialogueBehavior behavior) {
        this.styleMischiefScale = behavior == null ? 1.0D : Math.max(0.0D, behavior.mischiefChance() * 10.0D);
    }

    private boolean canTrigger(long currentTick) {
        return this.lastMischiefTick == Long.MIN_VALUE || currentTick - this.lastMischiefTick >= MISCHIEF_COOLDOWN_TICKS;
    }

    private boolean roll(Random random, double baseChance, SocialStyle style) {
        Random safeRandom = random == null ? new Random(0L) : random;
        double styleMultiplier = style == null ? 1.0D : Math.max(0.0D, style.mischiefChance() * 5.0D);
        double chance = Math.max(0.0D, Math.min(1.0D, baseChance * this.mischiefMultiplier * styleMultiplier * this.styleMischiefScale));
        return safeRandom.nextDouble() < chance;
    }

    private long seedFor(CompanionEntity companion, long currentTick) {
        long seed = currentTick / 20L;
        seed = seed * 31L + companion.getId();
        seed = seed * 31L + companion.getRelationshipState().trust();
        seed = seed * 31L + companion.getBehaviorSettings().getSocialStyle().ordinal();
        return seed;
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private String joinNonBlank(String... parts) {
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (part == null || part.isBlank()) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append(' ');
            }
            builder.append(part.trim());
        }
        return builder.toString();
    }
}
