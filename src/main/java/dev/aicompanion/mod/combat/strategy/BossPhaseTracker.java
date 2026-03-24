package dev.aicompanion.mod.combat.strategy;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.entity.boss.dragon.phase.PhaseType;

public final class BossPhaseTracker {
    private final Map<String, PhaseState> states = new LinkedHashMap<>();

    public BossPhaseSnapshot track(String bossKey, String phaseCode, long gameTick) {
        String normalizedBossKey = normalize(bossKey);
        String normalizedPhaseCode = normalizePhase(phaseCode);
        PhaseState current = this.states.get(normalizedBossKey);
        if (current == null) {
            PhaseState created = new PhaseState(normalizedPhaseCode, "", 0, gameTick);
            this.states.put(normalizedBossKey, created);
            return snapshot(normalizedBossKey, created, gameTick);
        }
        if (current.currentPhase().equals(normalizedPhaseCode)) {
            return snapshot(normalizedBossKey, current, gameTick);
        }
        PhaseState updated = new PhaseState(
            normalizedPhaseCode,
            current.currentPhase(),
            current.transitionCount() + 1,
            gameTick
        );
        this.states.put(normalizedBossKey, updated);
        return snapshot(normalizedBossKey, updated, gameTick);
    }

    public BossPhaseSnapshot trackWither(double healthRatio, long gameTick) {
        return track("wither", healthRatio <= WitherBossStrategy.WITHER_PHASE2_HEALTH_RATIO ? "boss.wither.phase2" : "boss.wither.phase1", gameTick);
    }

    public BossPhaseSnapshot trackDragon(PhaseType<?> phaseType, boolean sittingOrHovering, long gameTick) {
        String phaseCode;
        if (sittingOrHovering
            || phaseType == PhaseType.LANDING
            || phaseType == PhaseType.LANDING_APPROACH
            || phaseType == PhaseType.HOVER) {
            phaseCode = "boss.dragon.landing";
        } else if (phaseType == PhaseType.CHARGING_PLAYER) {
            phaseCode = "boss.dragon.charge";
        } else if (phaseType == PhaseType.STRAFE_PLAYER) {
            phaseCode = "boss.dragon.strafe";
        } else {
            phaseCode = "boss.dragon.flight";
        }
        return track("ender_dragon", phaseCode, gameTick);
    }

    public BossPhaseSnapshot trackWarden(int angerLevel, boolean sonicCharging, boolean darknessActive, long gameTick) {
        String phaseCode = sonicCharging
            ? "boss.warden.sonic"
            : darknessActive
                ? "boss.warden.darkness"
                : angerLevel >= WardenStrategy.WARDEN_HIGH_ANGER
                    ? "boss.warden.hunt"
                    : "boss.warden.stealth";
        return track("warden", phaseCode, gameTick);
    }

    public BossPhaseSnapshot trackElderGuardian(boolean miningFatigue, boolean submerged, boolean lowAir, long gameTick) {
        String phaseCode = miningFatigue
            ? "boss.elder_guardian.fatigue"
            : submerged && lowAir
                ? "boss.elder_guardian.surface"
                : submerged
                    ? "boss.elder_guardian.underwater"
                    : "boss.elder_guardian.engage";
        return track("elder_guardian", phaseCode, gameTick);
    }

    public BossPhaseSnapshot snapshot(String bossKey, long gameTick) {
        PhaseState state = this.states.get(normalize(bossKey));
        if (state == null) {
            return new BossPhaseSnapshot(normalize(bossKey), "", "", 0, Long.MIN_VALUE, 0L);
        }
        return snapshot(normalize(bossKey), state, gameTick);
    }

    private static BossPhaseSnapshot snapshot(String bossKey, PhaseState state, long gameTick) {
        return new BossPhaseSnapshot(
            bossKey,
            state.currentPhase(),
            state.previousPhase(),
            state.transitionCount(),
            state.lastChangedTick(),
            state.lastChangedTick() == Long.MIN_VALUE ? 0L : Math.max(0L, gameTick - state.lastChangedTick())
        );
    }

    private static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "boss";
        }
        return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("_+", "_").replaceAll("^_|_$", "");
    }

    private static String normalizePhase(String phaseCode) {
        return phaseCode == null || phaseCode.isBlank() ? "boss.phase.unknown" : phaseCode.toLowerCase(Locale.ROOT);
    }

    public record BossPhaseSnapshot(
        String bossKey,
        String currentPhase,
        String previousPhase,
        int transitionCount,
        long lastChangedTick,
        long staleTicks
    ) {
    }

    private record PhaseState(
        String currentPhase,
        String previousPhase,
        int transitionCount,
        long lastChangedTick
    ) {
    }
}
