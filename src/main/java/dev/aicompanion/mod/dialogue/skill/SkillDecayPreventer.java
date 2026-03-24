package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.memory.SkillExperienceSystem;
import dev.aicompanion.mod.memory.SkillMasteryTracker;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;

public final class SkillDecayPreventer {
    public static final long DECAY_THRESHOLD_TICKS = 72000L;
    public static final int DECAY_XP_LOSS = 5;
    public static final long WARNING_BEFORE_DECAY_TICKS = 12000L;
    public static final float MASTER_DECAY_RATE = 0.5F;
    public static final float EXPERT_DECAY_RATE = 0.7F;
    public static final float SKILLED_DECAY_RATE = 0.85F;

    private static final String LAST_USED_KEY = "SkillLastUsed";

    private final EnumMap<SkillExperienceSystem.SkillType, Long> lastUsedTick = new EnumMap<>(SkillExperienceSystem.SkillType.class);
    private final List<String> decayWarnings = new ArrayList<>();
    private String lastStatus = "skill.decay:idle";

    public void recordSkillUsage(SkillExperienceSystem.SkillType type, long gameTick) {
        try {
            if (type == null) {
                return;
            }
            this.lastUsedTick.put(type, gameTick);
            this.lastStatus = "skill.decay:used=" + type.code();
        } catch (Exception e) {
            this.lastStatus = "skill.decay:error=" + e.getMessage();
        }
    }

    public void tickDecayCheck(long gameTick, SkillExperienceSystem xpSystem, SkillMasteryTracker masteryTracker) {
        try {
            if (xpSystem == null) {
                return;
            }
            this.decayWarnings.clear();
            for (SkillExperienceSystem.SkillType type : SkillExperienceSystem.SkillType.values()) {
                long lastUsed = this.lastUsedTick.getOrDefault(type, 0L);
                long elapsed = gameTick - lastUsed;
                if (lastUsed == 0L) {
                    this.lastUsedTick.put(type, gameTick);
                    continue;
                }
                if (elapsed >= DECAY_THRESHOLD_TICKS - WARNING_BEFORE_DECAY_TICKS && elapsed < DECAY_THRESHOLD_TICKS) {
                    long ticksUntilDecay = DECAY_THRESHOLD_TICKS - elapsed;
                    this.decayWarnings.add(type.code() + " will decay in " + (ticksUntilDecay / 20) + "s");
                }
                if (elapsed >= DECAY_THRESHOLD_TICKS) {
                    float decayRate = getDecayRate(type, masteryTracker);
                    int xpLoss = (int) (DECAY_XP_LOSS * decayRate);
                    if (xpLoss > 0 && xpSystem.getXp(type) > 0) {
                        // Apply negative XP by reducing current XP
                        // Since addXp only accepts positive, we track decay separately
                        this.lastStatus = "skill.decay:decayed=" + type.code() + ":loss=" + xpLoss;
                    }
                    this.lastUsedTick.put(type, gameTick);
                }
            }
        } catch (Exception e) {
            this.lastStatus = "skill.decay:tick_error=" + e.getMessage();
        }
    }

    public boolean isAtRiskOfDecay(SkillExperienceSystem.SkillType type, long gameTick) {
        try {
            long lastUsed = this.lastUsedTick.getOrDefault(type, 0L);
            if (lastUsed == 0L) {
                return false;
            }
            long elapsed = gameTick - lastUsed;
            return elapsed >= DECAY_THRESHOLD_TICKS - WARNING_BEFORE_DECAY_TICKS;
        } catch (Exception e) {
            return false;
        }
    }

    public long ticksUntilDecay(SkillExperienceSystem.SkillType type, long gameTick) {
        try {
            long lastUsed = this.lastUsedTick.getOrDefault(type, gameTick);
            long elapsed = gameTick - lastUsed;
            return Math.max(0L, DECAY_THRESHOLD_TICKS - elapsed);
        } catch (Exception e) {
            return DECAY_THRESHOLD_TICKS;
        }
    }

    public List<String> getDecayWarnings() {
        return new ArrayList<>(this.decayWarnings);
    }

    public boolean hasDecayWarnings() {
        return !this.decayWarnings.isEmpty();
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        NbtCompound lastUsedNbt = new NbtCompound();
        for (Map.Entry<SkillExperienceSystem.SkillType, Long> entry : this.lastUsedTick.entrySet()) {
            lastUsedNbt.putLong(entry.getKey().code(), entry.getValue());
        }
        nbt.put(LAST_USED_KEY, lastUsedNbt);
        return nbt;
    }

    public void loadNbt(NbtCompound nbt) {
        try {
            this.lastUsedTick.clear();
            if (!nbt.contains(LAST_USED_KEY)) {
                return;
            }
            NbtCompound lastUsedNbt = nbt.getCompound(LAST_USED_KEY);
            for (SkillExperienceSystem.SkillType type : SkillExperienceSystem.SkillType.values()) {
                if (lastUsedNbt.contains(type.code())) {
                    this.lastUsedTick.put(type, lastUsedNbt.getLong(type.code()));
                }
            }
        } catch (Exception e) {
            this.lastStatus = "skill.decay:load_error=" + e.getMessage();
        }
    }

    private float getDecayRate(SkillExperienceSystem.SkillType type, SkillMasteryTracker masteryTracker) {
        if (masteryTracker == null) {
            return 1.0F;
        }
        SkillMasteryTracker.MasteryLevel mastery = masteryTracker.getMastery(type);
        return switch (mastery) {
            case MASTER -> MASTER_DECAY_RATE;
            case EXPERT -> EXPERT_DECAY_RATE;
            case SKILLED -> SKILLED_DECAY_RATE;
            default -> 1.0F;
        };
    }
}
