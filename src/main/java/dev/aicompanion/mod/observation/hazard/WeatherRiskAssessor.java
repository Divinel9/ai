package dev.aicompanion.mod.observation.hazard;

import java.util.Locale;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class WeatherRiskAssessor {
    public static final double RAIN_VISIBILITY_PENALTY = 0.2D;
    public static final double THUNDER_FIRE_RISK = 0.3D;
    private static final double LIGHTNING_RISK_THRESHOLD = 0.7D;
    private static final double RAIN_SLIP_FACTOR = 0.1D;
    private static final double STORM_VISIBILITY_PENALTY = 0.4D;
    private final LightningStrikeRisk lightningStrikeRisk = new LightningStrikeRisk();

    public String assess(String weather) {
        String normalized = weather == null ? "clear" : weather.toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "thunder", "storm" -> "observation:weather_risk:level=high:type=thunder";
            case "rain" -> "observation:weather_risk:level=medium:type=rain";
            default -> "observation:weather_risk:level=low:type=clear";
        };
    }

    public int assessRisk(String weather, boolean isOutdoor, boolean hasArmor, boolean nearWater) {
        int risk = 0;
        String normalized = weather == null ? "clear" : weather.toLowerCase(Locale.ROOT);
        if (normalized.equals("rain")) {
            risk += 20;
        }
        if (normalized.equals("thunder") || normalized.equals("storm")) {
            risk += 45;
        }
        if (isOutdoor) {
            risk += 20;
        }
        if (!hasArmor) {
            risk += 10;
        }
        if (nearWater && !normalized.equals("clear")) {
            risk += 15;
        }
        return Math.min(100, Math.max(0, risk));
    }

    public int getLightningRisk(String weather, boolean isHighGround, boolean hasMetalArmor) {
        String normalized = weather == null ? "clear" : weather.toLowerCase(Locale.ROOT);
        int risk = normalized.equals("thunder") || normalized.equals("storm") ? 50 : 0;
        if (isHighGround) {
            risk += 25;
        }
        if (hasMetalArmor) {
            risk += 15;
        }
        return Math.min(100, risk);
    }

    public int getFloodRisk(String weather, int elevation) {
        String normalized = weather == null ? "clear" : weather.toLowerCase(Locale.ROOT);
        if (!normalized.equals("rain") && !normalized.equals("thunder") && !normalized.equals("storm")) {
            return 0;
        }
        int elevationPenalty = elevation <= 60 ? 40 : elevation <= 70 ? 20 : 5;
        return Math.min(100, 20 + elevationPenalty);
    }

    public WeatherRiskDetails assess(ServerWorld world, BlockPos pos, boolean exposed, boolean slipperySurface) {
        if (world == null || pos == null) {
            return new WeatherRiskDetails("clear", 0.0D, 0.0D, 0.0D, 0.0D);
        }
        String weather = world.isThundering() ? "thunder" : (world.isRaining() ? "rain" : "clear");
        double lightning = this.lightningStrikeRisk.assessRisk(world, pos);
        double slip = world.isRaining() && slipperySurface ? RAIN_SLIP_FACTOR : 0.0D;
        double visibility = world.isThundering() ? STORM_VISIBILITY_PENALTY : (world.isRaining() ? RAIN_VISIBILITY_PENALTY : 0.0D);
        double total = Math.max(0.0D, Math.min(1.0D, lightning + slip + visibility + (exposed && world.isThundering() ? 0.1D : 0.0D)));
        return new WeatherRiskDetails(weather, lightning, slip, visibility, total);
    }

    public boolean shouldSeekShelter(WeatherRiskDetails details) {
        return details != null && (details.totalRisk() >= LIGHTNING_RISK_THRESHOLD || details.lightningRisk() >= LIGHTNING_RISK_THRESHOLD);
    }

    public record WeatherRiskDetails(String weather, double lightningRisk, double slipRisk, double visibilityPenalty, double totalRisk) {
        public WeatherRiskDetails {
            weather = weather == null || weather.isBlank() ? "clear" : weather;
            lightningRisk = clamp(lightningRisk);
            slipRisk = clamp(slipRisk);
            visibilityPenalty = clamp(visibilityPenalty);
            totalRisk = clamp(totalRisk);
        }

        private static double clamp(double value) {
            return Math.max(0.0D, Math.min(1.0D, value));
        }
    }
}
