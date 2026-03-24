package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.effect.StatusEffectInstance;

import java.util.Collection;

public final class PotionEffectMonitor {
    private static final int COOLDOWN_TICKS = 200;
    private int cooldown;

    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        Collection<StatusEffectInstance> effects = companion.getStatusEffects();
        if (effects.isEmpty()) return;
        StatusEffectInstance first = effects.iterator().next();
        String name = first.getEffectType().value().getTranslationKey();
        int duration = first.getDuration();
        companion.getBehaviorSettings().setLastWorkCycleSummary(
            "status:effect:" + name + ":duration=" + (duration / 20));
        this.cooldown = COOLDOWN_TICKS;
    }
}
