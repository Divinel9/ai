package dev.aicompanion.mod.observation.status;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.Registries;

public final class PotionEffectMonitor {
    public static final int EFFECT_EXPIRY_WARNING_TICKS = 200;
    private static final int SHORT_DURATION_TICKS = 600;
    private static final int HIGH_AMPLIFIER = 2;

    public List<ActiveEffect> monitorEffects(LivingEntity entity) {
        if (entity == null) {
            return List.of();
        }
        List<ActiveEffect> effects = new ArrayList<>();
        for (StatusEffectInstance effect : entity.getStatusEffects()) {
            String effectId = Registries.STATUS_EFFECT.getId(effect.getEffectType().value()).getPath();
            effects.add(new ActiveEffect(
                effectId,
                effect.getAmplifier(),
                effect.getDuration(),
                effect.getDuration() <= EFFECT_EXPIRY_WARNING_TICKS,
                isBeneficial(effectId),
                classifyStrength(effect.getAmplifier(), effect.getDuration()),
                shouldRefresh(effectId, effect.getDuration(), effect.getAmplifier())
            ));
        }
        return List.copyOf(effects);
    }

    private static boolean isBeneficial(String effectId) {
        return switch (effectId) {
            case "night_vision", "speed", "strength", "regeneration", "fire_resistance", "water_breathing" -> true;
            default -> false;
        };
    }

    public String summarize(List<ActiveEffect> effects) {
        if (effects == null || effects.isEmpty()) {
            return "observation:effects:none";
        }
        long beneficial = effects.stream().filter(ActiveEffect::beneficial).count();
        long expiring = effects.stream().filter(ActiveEffect::expiringSoon).count();
        return "observation:effects:count=" + effects.size()
            + ":beneficial=" + beneficial
            + ":expiring=" + expiring;
    }

    public String classifyStrength(int amplifier, int remainingTicks) {
        int safeAmplifier = Math.max(0, amplifier);
        int safeTicks = Math.max(0, remainingTicks);
        if (safeAmplifier >= HIGH_AMPLIFIER) {
            return "strong";
        }
        if (safeTicks <= SHORT_DURATION_TICKS) {
            return "fading";
        }
        return "steady";
    }

    public boolean shouldRefresh(String effectId, int remainingTicks, int amplifier) {
        if (!isBeneficial(effectId)) {
            return false;
        }
        return remainingTicks <= EFFECT_EXPIRY_WARNING_TICKS || (amplifier <= 0 && remainingTicks <= SHORT_DURATION_TICKS);
    }

    public record ActiveEffect(
        String effectId,
        int amplifier,
        int remainingTicks,
        boolean expiringSoon,
        boolean beneficial,
        String strength,
        boolean refreshRecommended
    ) {
        public ActiveEffect {
            effectId = effectId == null || effectId.isBlank() ? "unknown_effect" : effectId;
            amplifier = Math.max(0, amplifier);
            remainingTicks = Math.max(0, remainingTicks);
            strength = strength == null || strength.isBlank() ? "steady" : strength;
        }
    }
}
