package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.personality.SocialStyle;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.PlayerFeedbackSignal;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import net.minecraft.nbt.NbtCompound;

public final class PlayerStyleMirror {
    public static final long OBSERVATION_WINDOW_TICKS = 72000L;
    public static final int HIGH_COMBAT_THRESHOLD = 10;
    public static final int HIGH_DIALOGUE_THRESHOLD = 20;
    public static final int HIGH_EXPLORATION_THRESHOLD = 8;
    public static final int HIGH_BUILD_THRESHOLD = 100;
    public static final long SILENCE_WINDOW_TICKS = 12000L;
    public static final double DEFAULT_BLEND_RATE = 0.1D;
    public static final double FEEDBACK_ADJUST_STEP = 0.05D;
    private static final String NBT_COMBAT_COUNT = "style_mirror_combat_count";
    private static final String NBT_DIALOGUE_COUNT = "style_mirror_dialogue_count";
    private static final String NBT_EXPLORATION_COUNT = "style_mirror_exploration_count";
    private static final String NBT_BUILD_COUNT = "style_mirror_build_count";
    private static final String NBT_LAST_DIALOGUE_TICK = "style_mirror_last_dialogue_tick";
    private static final String NBT_CURRENT_STYLE = "style_mirror_current_style";
    private static final String NBT_BLEND_TALK = "style_mirror_blend_talk";
    private static final String NBT_BLEND_HUMOR = "style_mirror_blend_humor";
    private static final String NBT_BLEND_MISCHIEF = "style_mirror_blend_mischief";
    private static final String NBT_BLEND_BANTER = "style_mirror_blend_banter";
    private static final String NBT_BLEND_SILENCE = "style_mirror_blend_silence";
    private final Deque<Long> combatEvents = new ArrayDeque<>();
    private final Deque<Long> dialogueEvents = new ArrayDeque<>();
    private final Deque<Long> explorationEvents = new ArrayDeque<>();
    private final Deque<Long> buildEvents = new ArrayDeque<>();
    private String lastDialogueReply = "";
    private String lastWorkSummary = "";
    private long lastDialogueTick = Long.MIN_VALUE;
    private long lastCombatTick = Long.MIN_VALUE;
    private SocialStyle adaptedStyle = SocialStyle.FAITHFUL;
    private SocialStyleDialogueIntegrator.DialogueBehavior blendedBehavior =
        new SocialStyleDialogueIntegrator().getDialogueBehavior(SocialStyle.FAITHFUL);

    public void tick(CompanionEntity companion, long currentTick) {
        if (companion == null) {
            return;
        }
        prune(this.combatEvents, currentTick);
        prune(this.dialogueEvents, currentTick);
        prune(this.explorationEvents, currentTick);
        prune(this.buildEvents, currentTick);

        if (companion.isInCombat() && currentTick - this.lastCombatTick >= 200L) {
            this.combatEvents.addLast(currentTick);
            this.lastCombatTick = currentTick;
        }

        String dialogueReply = companion.getBehaviorSettings().getLastDialogueReply();
        if (!dialogueReply.isBlank() && !dialogueReply.equals(this.lastDialogueReply)) {
            this.dialogueEvents.addLast(currentTick);
            this.lastDialogueTick = currentTick;
            this.lastDialogueReply = dialogueReply;
        }

        String workSummary = companion.getBehaviorSettings().getLastWorkCycleSummary().toLowerCase(Locale.ROOT);
        if (!workSummary.isBlank() && !workSummary.equals(this.lastWorkSummary)) {
            if (workSummary.contains("explore") || workSummary.contains("discovery") || workSummary.contains("lead")) {
                this.explorationEvents.addLast(currentTick);
            }
            if (workSummary.contains("build") || !companion.getBehaviorSettings().getRequestedBuild().isBlank()) {
                this.buildEvents.addLast(currentTick);
            }
            this.lastWorkSummary = workSummary;
        }

        trackSilenceFrequency(currentTick);
        this.adaptedStyle = calculateAdaptedStyle();
        SocialStyleDialogueIntegrator integrator = new SocialStyleDialogueIntegrator();
        this.blendedBehavior = blendBehavior(
            this.blendedBehavior,
            integrator.getDialogueBehavior(this.adaptedStyle),
            DEFAULT_BLEND_RATE
        );
    }

    public void trackCombatFrequency(long currentTick) {
        this.combatEvents.addLast(currentTick);
        prune(this.combatEvents, currentTick);
    }

    public void trackDialogueFrequency(long currentTick) {
        this.dialogueEvents.addLast(currentTick);
        this.lastDialogueTick = currentTick;
        prune(this.dialogueEvents, currentTick);
    }

    public void trackExplorationFrequency(long currentTick) {
        this.explorationEvents.addLast(currentTick);
        prune(this.explorationEvents, currentTick);
    }

    public void trackBuildFrequency(long currentTick) {
        this.buildEvents.addLast(currentTick);
        prune(this.buildEvents, currentTick);
    }

    public void trackSilenceFrequency(long currentTick) {
        if (this.lastDialogueTick != Long.MIN_VALUE && currentTick - this.lastDialogueTick >= SILENCE_WINDOW_TICKS) {
            this.adaptedStyle = SocialStyle.QUIET;
        }
    }

    public SocialStyle calculateAdaptedStyle() {
        if (this.buildEvents.size() >= HIGH_BUILD_THRESHOLD) {
            return SocialStyle.FAITHFUL;
        }
        if (this.dialogueEvents.size() >= HIGH_DIALOGUE_THRESHOLD) {
            return SocialStyle.PLAYFUL;
        }
        if (this.explorationEvents.size() >= HIGH_EXPLORATION_THRESHOLD) {
            return SocialStyle.FREEBIRD;
        }
        if (this.combatEvents.size() >= HIGH_COMBAT_THRESHOLD) {
            return SocialStyle.PLAYFUL;
        }
        if (this.lastDialogueTick != Long.MIN_VALUE && latestObservedTick() - this.lastDialogueTick >= SILENCE_WINDOW_TICKS) {
            return SocialStyle.QUIET;
        }
        return SocialStyle.FAITHFUL;
    }

    public SocialStyleDialogueIntegrator.DialogueBehavior blendBehavior(
        SocialStyleDialogueIntegrator.DialogueBehavior current,
        SocialStyleDialogueIntegrator.DialogueBehavior target,
        double blendRate
    ) {
        SocialStyleDialogueIntegrator.DialogueBehavior resolvedCurrent = current == null
            ? new SocialStyleDialogueIntegrator().getDialogueBehavior(SocialStyle.FAITHFUL)
            : current;
        SocialStyleDialogueIntegrator.DialogueBehavior resolvedTarget = target == null ? resolvedCurrent : target;
        double rate = Math.max(0.0D, Math.min(1.0D, blendRate));
        return new SocialStyleDialogueIntegrator.DialogueBehavior(
            lerp(resolvedCurrent.talkFreq(), resolvedTarget.talkFreq(), rate),
            lerp(resolvedCurrent.humorChance(), resolvedTarget.humorChance(), rate),
            lerp(resolvedCurrent.mischiefChance(), resolvedTarget.mischiefChance(), rate),
            lerp(resolvedCurrent.banterChance(), resolvedTarget.banterChance(), rate),
            lerp(resolvedCurrent.silenceThreshold(), resolvedTarget.silenceThreshold(), rate)
        );
    }

    public void onPlayerFeedback(PlayerFeedbackSignal signal) {
        if (signal == null) {
            return;
        }
        double bias = signal.isPositive() ? FEEDBACK_ADJUST_STEP : -FEEDBACK_ADJUST_STEP;
        SocialStyleDialogueIntegrator integrator = new SocialStyleDialogueIntegrator();
        SocialStyleDialogueIntegrator.DialogueBehavior target = integrator.getDialogueBehavior(this.adaptedStyle);
        this.blendedBehavior = new SocialStyleDialogueIntegrator.DialogueBehavior(
            Math.max(0.0D, this.blendedBehavior.talkFreq() + bias),
            Math.max(0.0D, this.blendedBehavior.humorChance() + bias),
            Math.max(0.0D, this.blendedBehavior.mischiefChance() + bias),
            Math.max(0.0D, this.blendedBehavior.banterChance() + bias),
            Math.max(target.silenceThreshold() * 0.5D, this.blendedBehavior.silenceThreshold() - (bias * 1000.0D))
        );
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.putInt(NBT_COMBAT_COUNT, this.combatEvents.size());
        nbt.putInt(NBT_DIALOGUE_COUNT, this.dialogueEvents.size());
        nbt.putInt(NBT_EXPLORATION_COUNT, this.explorationEvents.size());
        nbt.putInt(NBT_BUILD_COUNT, this.buildEvents.size());
        nbt.putLong(NBT_LAST_DIALOGUE_TICK, this.lastDialogueTick);
        nbt.putString(NBT_CURRENT_STYLE, this.adaptedStyle.name());
        nbt.putDouble(NBT_BLEND_TALK, this.blendedBehavior.talkFreq());
        nbt.putDouble(NBT_BLEND_HUMOR, this.blendedBehavior.humorChance());
        nbt.putDouble(NBT_BLEND_MISCHIEF, this.blendedBehavior.mischiefChance());
        nbt.putDouble(NBT_BLEND_BANTER, this.blendedBehavior.banterChance());
        nbt.putDouble(NBT_BLEND_SILENCE, this.blendedBehavior.silenceThreshold());
    }

    public void readNbt(NbtCompound nbt) {
        this.combatEvents.clear();
        this.dialogueEvents.clear();
        this.explorationEvents.clear();
        this.buildEvents.clear();
        if (nbt == null) {
            return;
        }
        restoreCount(this.combatEvents, nbt.getInt(NBT_COMBAT_COUNT));
        restoreCount(this.dialogueEvents, nbt.getInt(NBT_DIALOGUE_COUNT));
        restoreCount(this.explorationEvents, nbt.getInt(NBT_EXPLORATION_COUNT));
        restoreCount(this.buildEvents, nbt.getInt(NBT_BUILD_COUNT));
        this.lastDialogueTick = nbt.contains(NBT_LAST_DIALOGUE_TICK) ? nbt.getLong(NBT_LAST_DIALOGUE_TICK) : Long.MIN_VALUE;
        if (nbt.contains(NBT_CURRENT_STYLE)) {
            this.adaptedStyle = parseStyle(nbt.getString(NBT_CURRENT_STYLE));
        }
        this.blendedBehavior = new SocialStyleDialogueIntegrator.DialogueBehavior(
            nbt.contains(NBT_BLEND_TALK) ? nbt.getDouble(NBT_BLEND_TALK) : 1.0D,
            nbt.contains(NBT_BLEND_HUMOR) ? nbt.getDouble(NBT_BLEND_HUMOR) : 0.05D,
            nbt.contains(NBT_BLEND_MISCHIEF) ? nbt.getDouble(NBT_BLEND_MISCHIEF) : 0.0D,
            nbt.contains(NBT_BLEND_BANTER) ? nbt.getDouble(NBT_BLEND_BANTER) : 0.03D,
            nbt.contains(NBT_BLEND_SILENCE) ? nbt.getDouble(NBT_BLEND_SILENCE) : 1200.0D
        );
    }

    public String getDebugInfo() {
        return "style=" + this.adaptedStyle.name().toLowerCase(Locale.ROOT)
            + "|combat=" + this.combatEvents.size()
            + "|dialogue=" + this.dialogueEvents.size()
            + "|explore=" + this.explorationEvents.size()
            + "|build=" + this.buildEvents.size()
            + "|blend_talk=" + String.format(Locale.ROOT, "%.2f", this.blendedBehavior.talkFreq())
            + "|blend_humor=" + String.format(Locale.ROOT, "%.2f", this.blendedBehavior.humorChance())
            + "|blend_mischief=" + String.format(Locale.ROOT, "%.2f", this.blendedBehavior.mischiefChance())
            + "|blend_banter=" + String.format(Locale.ROOT, "%.2f", this.blendedBehavior.banterChance());
    }

    public SocialStyle adaptedStyle() {
        return this.adaptedStyle;
    }

    public SocialStyleDialogueIntegrator.DialogueBehavior getBlendedBehavior() {
        return this.blendedBehavior;
    }

    private long latestObservedTick() {
        long latest = Long.MIN_VALUE;
        latest = Math.max(latest, this.combatEvents.isEmpty() ? Long.MIN_VALUE : this.combatEvents.getLast());
        latest = Math.max(latest, this.dialogueEvents.isEmpty() ? Long.MIN_VALUE : this.dialogueEvents.getLast());
        latest = Math.max(latest, this.explorationEvents.isEmpty() ? Long.MIN_VALUE : this.explorationEvents.getLast());
        latest = Math.max(latest, this.buildEvents.isEmpty() ? Long.MIN_VALUE : this.buildEvents.getLast());
        return latest == Long.MIN_VALUE ? 0L : latest;
    }

    private void prune(Deque<Long> events, long currentTick) {
        while (!events.isEmpty() && currentTick - events.peekFirst() > OBSERVATION_WINDOW_TICKS) {
            events.removeFirst();
        }
    }

    private void restoreCount(Deque<Long> events, int count) {
        int bounded = Math.max(0, count);
        for (int i = 0; i < bounded; i++) {
            events.addLast((long) i);
        }
    }

    private SocialStyle parseStyle(String name) {
        if (name == null || name.isBlank()) {
            return SocialStyle.FAITHFUL;
        }
        try {
            return SocialStyle.valueOf(name);
        } catch (IllegalArgumentException ignored) {
            return SocialStyle.FAITHFUL;
        }
    }

    private double lerp(double left, double right, double rate) {
        return left + (right - left) * rate;
    }
}
