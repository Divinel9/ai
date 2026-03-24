package dev.aicompanion.mod.ai.emotion;

import java.util.List;
import java.util.Locale;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;

public final class EmotionNbtSerializer {
    static final String NBT_KEY_EMOTION = "CurrentEmotion";
    static final String NBT_KEY_HISTORY = "EmotionHistory";
    static final int EMOTION_NBT_VERSION = 2;
    static final String NBT_KEY_STRESS = "stress";
    static final String NBT_KEY_RESILIENCE = "resilience";
    private static final String EMOTION_STATE_KEY = "emotion_state";
    private static final String EMOTION_START_TICK_KEY = "emotion_start_tick";
    private static final String EMOTION_VERSION_KEY = "emotion_version";

    private double stressSnapshot;
    private List<String> resilienceSnapshot = List.of();
    private List<String> historySnapshot = List.of();

    public void writeNbt(NbtCompound nbt, EmotionState state, long startTick) {
        if (nbt == null) {
            return;
        }
        nbt.putString(EMOTION_STATE_KEY, (state == null ? EmotionState.CALM : state).name().toLowerCase(Locale.ROOT));
        nbt.putLong(EMOTION_START_TICK_KEY, Math.max(0L, startTick));
    }

    public void writeNbt(NbtCompound nbt, EmotionController controller) {
        if (nbt == null) {
            return;
        }
        EmotionController resolved = controller == null ? new EmotionController() : controller;
        nbt.putString(NBT_KEY_EMOTION, resolved.getCurrent().name());
        NbtList history = new NbtList();
        List<String> changes = resolved.getRecentEmotionChanges(EmotionController.MAX_EMOTION_HISTORY);
        for (String change : changes) {
            history.add(NbtString.of(change));
        }
        nbt.put(NBT_KEY_HISTORY, history);
        writeNbt(nbt, resolved.getCurrent(), resolved.getEmotionStartTick());
    }

    public EmotionSnapshot readNbt(NbtCompound nbt) {
        if (nbt == null || nbt.isEmpty()) {
            return new EmotionSnapshot(EmotionState.CALM, 0L);
        }
        EmotionState state = EmotionState.CALM;
        if (nbt.contains(EMOTION_STATE_KEY)) {
            try {
                state = EmotionState.valueOf(nbt.getString(EMOTION_STATE_KEY).trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                state = EmotionState.CALM;
            }
        }
        return new EmotionSnapshot(state, Math.max(0L, nbt.getLong(EMOTION_START_TICK_KEY)));
    }

    public void writeFullEmotionNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        nbt.putInt(EMOTION_VERSION_KEY, EMOTION_NBT_VERSION);
        nbt.putDouble(NBT_KEY_STRESS, this.stressSnapshot);
        NbtList resilience = new NbtList();
        for (String entry : this.resilienceSnapshot) {
            resilience.add(NbtString.of(entry));
        }
        nbt.put(NBT_KEY_RESILIENCE, resilience);
        NbtList history = new NbtList();
        for (String entry : this.historySnapshot) {
            history.add(NbtString.of(entry));
        }
        nbt.put(NBT_KEY_HISTORY, history);
    }

    public EmotionFullSnapshot readFullEmotionNbt(NbtCompound nbt) {
        if (nbt == null || nbt.isEmpty()) {
            return new EmotionFullSnapshot(EmotionState.CALM, 0L, 0.0D, List.of(), List.of());
        }
        EmotionSnapshot snapshot = readNbt(nbt);
        List<String> resilience = nbt.contains(NBT_KEY_RESILIENCE)
            ? nbt.getList(NBT_KEY_RESILIENCE, net.minecraft.nbt.NbtElement.STRING_TYPE).stream().map(element -> element.asString()).toList()
            : List.of();
        List<String> history = nbt.contains(NBT_KEY_HISTORY)
            ? nbt.getList(NBT_KEY_HISTORY, net.minecraft.nbt.NbtElement.STRING_TYPE).stream().map(element -> element.asString()).toList()
            : List.of();
        this.stressSnapshot = nbt.getDouble(NBT_KEY_STRESS);
        this.resilienceSnapshot = resilience;
        this.historySnapshot = history;
        return new EmotionFullSnapshot(snapshot.state(), snapshot.startTick(), this.stressSnapshot, resilience, history);
    }

    public void captureFullState(EmotionController controller) {
        EmotionController resolved = controller == null ? new EmotionController() : controller;
        this.stressSnapshot = resolved.getStressAccumulator().getStress();
        this.historySnapshot = resolved.getRecentEmotionChanges(EmotionController.MAX_EMOTION_HISTORY);
        this.resilienceSnapshot = resolved.getResilienceTracker().getResilienceByTrigger().entrySet().stream()
            .map(entry -> entry.getKey() + "=" + entry.getValue())
            .toList();
    }

    public record EmotionSnapshot(EmotionState state, long startTick) {
    }

    public record EmotionFullSnapshot(EmotionState state, long startTick, double stress, List<String> resilience, List<String> history) {
    }
}
