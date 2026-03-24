package dev.aicompanion.mod.observation.status;

import java.util.Optional;
import java.util.Set;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.LivingEntity;

public final class StatusEffectDetector {
    public static final Set<String> DANGEROUS_EFFECTS = Set.of("poison", "wither", "fire");
    private static final int HIGH_AMPLIFIER = 1;
    private static final int SHORT_DURATION_TICKS = 200;

    public Optional<String> detect(LivingEntity entity) {
        if (entity == null) {
            return Optional.empty();
        }
        if (entity.isOnFire()) {
            return Optional.of(emitCode("fire", 0, 0));
        }
        StatusEffectInstance wither = entity.getStatusEffect(StatusEffects.WITHER);
        if (wither != null) {
            return Optional.of(emitCode("wither", wither.getAmplifier(), wither.getDuration()));
        }
        StatusEffectInstance poison = entity.getStatusEffect(StatusEffects.POISON);
        if (poison != null) {
            return Optional.of(emitCode("poison", poison.getAmplifier(), poison.getDuration()));
        }
        for (StatusEffectInstance effect : entity.getStatusEffects()) {
            String effectId = Registries.STATUS_EFFECT.getId(effect.getEffectType().value()).getPath();
            if (DANGEROUS_EFFECTS.contains(effectId)) {
                return Optional.of(emitCode(effectId, effect.getAmplifier(), effect.getDuration()));
            }
        }
        return Optional.empty();
    }

    public String emitCode(String effect, int amplifier, int duration) {
        String safeEffect = effect == null || effect.isBlank() ? "unknown" : effect;
        return "observation:status_effect:type=" + safeEffect
            + ":amplifier=" + Math.max(0, amplifier)
            + ":duration=" + Math.max(0, duration);
    }

    public String classifySeverity(String effect, int amplifier, int duration) {
        String normalized = effect == null ? "unknown" : effect;
        int safeAmplifier = Math.max(0, amplifier);
        int safeDuration = Math.max(0, duration);
        if ("wither".equals(normalized) || "fire".equals(normalized) || safeAmplifier > HIGH_AMPLIFIER) {
            return "high";
        }
        if (safeDuration <= SHORT_DURATION_TICKS) {
            return "medium";
        }
        return "low";
    }

    public boolean requiresImmediateResponse(String effect, int amplifier) {
        String normalized = effect == null ? "unknown" : effect;
        return "wither".equals(normalized) || "fire".equals(normalized) || Math.max(0, amplifier) > HIGH_AMPLIFIER;
    }

    public String summarize(LivingEntity entity) {
        Optional<String> detected = detect(entity);
        if (detected.isEmpty()) {
            return "observation:status_effect:none";
        }
        return detected.get();
    }
}
