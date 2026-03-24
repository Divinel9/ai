package dev.aicompanion.mod.observation.scanner;

import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.world.ServerWorld;

public final class WeatherImpactAnalyzer {
    public static final int THUNDER_DANGER_MULTIPLIER = 3;
    private static final int RUN_INTERVAL = 10;
    private static final int CACHE_VALID_TICKS = 10;
    private long lastImpactTick = Long.MIN_VALUE;
    private WeatherImpact cachedImpact = new WeatherImpact(0, "clear", CompanionDirective.OBSERVE_WORLD);

    public WeatherImpact analyzeImpact(ServerWorld world, CompanionEntity companion) {
        long tick = world == null ? 0L : world.getTime();
        if (!shouldRun(tick) && tick - this.lastImpactTick <= CACHE_VALID_TICKS) {
            return this.cachedImpact;
        }
        if (world == null || companion == null) {
            return new WeatherImpact(0, "clear", CompanionDirective.OBSERVE_WORLD);
        }
        int risk = 0;
        String weather = "clear";
        if (world.isThundering()) {
            risk = 30 * THUNDER_DANGER_MULTIPLIER;
            weather = "thunder";
        } else if (world.isRaining()) {
            risk = 20;
            weather = "rain";
        }
        CompanionDirective directive = companion.getBehaviorSettings() == null
            ? CompanionDirective.OBSERVE_WORLD
            : companion.getBehaviorSettings().getCurrentDirective();
        if (directive == CompanionDirective.BUILD_STRUCTURE) {
            risk += 10;
        } else if (directive == CompanionDirective.FOLLOW_PLAYER) {
            risk += 5;
        }
        this.lastImpactTick = tick;
        this.cachedImpact = new WeatherImpact(Math.max(0, Math.min(100, risk)), weather, directive == null ? CompanionDirective.OBSERVE_WORLD : directive);
        return this.cachedImpact;
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - 3L, RUN_INTERVAL) == 0L;
    }

    static WeatherImpact analyzeImpact(boolean raining, boolean thundering, CompanionDirective directive) {
        int risk = thundering ? 30 * THUNDER_DANGER_MULTIPLIER : raining ? 20 : 0;
        if (directive == CompanionDirective.BUILD_STRUCTURE) {
            risk += 10;
        }
        return new WeatherImpact(Math.max(0, Math.min(100, risk)), thundering ? "thunder" : raining ? "rain" : "clear", directive);
    }

    public record WeatherImpact(int riskScore, String weatherState, CompanionDirective directive) {
        public WeatherImpact {
            riskScore = Math.max(0, Math.min(100, riskScore));
            weatherState = weatherState == null || weatherState.isBlank() ? "clear" : weatherState;
            directive = directive == null ? CompanionDirective.OBSERVE_WORLD : directive;
        }
    }
}
