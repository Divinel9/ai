package dev.aicompanion.mod.observation.scanner;

import java.lang.reflect.Method;
import java.util.Locale;
import net.minecraft.server.world.ServerWorld;

public final class WeatherForecast {
    public static final int FORECAST_UPDATE_INTERVAL_TICKS = 200;
    public static final int THUNDER_TRANSITION_TICKS = 100;
    private static final int RUN_INTERVAL = 10;
    private static final int CACHE_VALID_TICKS = 10;
    private long lastForecastTick = Long.MIN_VALUE;
    private ForecastData cachedForecast = new ForecastData("clear", "clear", 0L, false);

    public String forecast(String currentWeather, long changeInTicks) {
        String safeWeather = currentWeather == null || currentWeather.isBlank() ? "clear" : currentWeather.toLowerCase(Locale.ROOT);
        return "observation:weather_forecast:current=" + safeWeather + ":change_in=" + Math.max(0L, changeInTicks);
    }

    public ForecastData forecast(ServerWorld world) {
        long tick = world == null ? 0L : world.getTime();
        if (!shouldRun(tick) && tick - this.lastForecastTick <= CACHE_VALID_TICKS) {
            return this.cachedForecast;
        }
        if (world == null) {
            return new ForecastData("clear", "clear", 0L, false);
        }
        WeatherState state = readWeatherState(world);
        String current = currentWeather(state.raining(), state.thundering());
        WeatherTransition transition = resolveTransition(state);
        this.lastForecastTick = tick;
        this.cachedForecast = new ForecastData(
            current,
            transition.nextWeather(),
            transition.ticksUntilChange(),
            shouldSeekShelter(current, false)
                || ("thunder".equals(transition.nextWeather()) && transition.ticksUntilChange() <= FORECAST_UPDATE_INTERVAL_TICKS)
        );
        return this.cachedForecast;
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick, RUN_INTERVAL) == 0L;
    }

    public String predictNextWeather(String current, long worldTick) {
        return switch (current == null ? "clear" : current.toLowerCase(Locale.ROOT)) {
            case "thunder" -> "rain";
            case "rain" -> "clear";
            default -> "rain";
        };
    }

    public int getSeverity(String weather) {
        String normalized = weather == null ? "clear" : weather.toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "thunder", "storm" -> 2;
            case "rain", "snow" -> 1;
            default -> 0;
        };
    }

    public boolean shouldSeekShelter(String weather, boolean hasArmor) {
        int severity = getSeverity(weather);
        return severity >= 2 || (severity == 1 && !hasArmor);
    }

    public String emitForecastCode(ServerWorld world) {
        ForecastData data = forecast(world);
        return forecast(data.currentWeather(), data.ticksUntilChange());
    }

    private static String currentWeather(boolean raining, boolean thundering) {
        if (thundering) {
            return "thunder";
        }
        if (raining) {
            return "rain";
        }
        return "clear";
    }

    private static long estimateChangeTicks(long worldTick, String current, String next) {
        if (current == null || next == null || current.equals(next)) {
            return FORECAST_UPDATE_INTERVAL_TICKS;
        }
        return "thunder".equals(next) ? THUNDER_TRANSITION_TICKS : FORECAST_UPDATE_INTERVAL_TICKS;
    }

    private WeatherState readWeatherState(ServerWorld world) {
        boolean raining = world.isRaining();
        boolean thundering = world.isThundering();
        long rainTicks = readPropertyTicks(world, "getRainTime", FORECAST_UPDATE_INTERVAL_TICKS);
        long thunderTicks = readPropertyTicks(world, "getThunderTime", THUNDER_TRANSITION_TICKS);
        return new WeatherState(raining, thundering, rainTicks, thunderTicks);
    }

    private WeatherTransition resolveTransition(WeatherState state) {
        if (state.thundering()) {
            return new WeatherTransition(state.raining() ? "rain" : "clear", positiveTicks(state.thunderTicks(), THUNDER_TRANSITION_TICKS));
        }
        if (state.raining()) {
            long thunderTicks = positiveTicks(state.thunderTicks(), Long.MAX_VALUE);
            long rainTicks = positiveTicks(state.rainTicks(), FORECAST_UPDATE_INTERVAL_TICKS);
            if (thunderTicks < rainTicks) {
                return new WeatherTransition("thunder", thunderTicks);
            }
            return new WeatherTransition("clear", rainTicks);
        }
        long rainTicks = positiveTicks(state.rainTicks(), FORECAST_UPDATE_INTERVAL_TICKS);
        return new WeatherTransition("rain", rainTicks);
    }

    private static long positiveTicks(long value, long fallback) {
        return value > 0L ? value : fallback;
    }

    private static long readPropertyTicks(ServerWorld world, String accessor, long fallback) {
        if (world == null) {
            return fallback;
        }
        try {
            Method getLevelProperties = world.getClass().getMethod("getLevelProperties");
            Object properties = getLevelProperties.invoke(world);
            if (properties == null) {
                return fallback;
            }
            Method method = properties.getClass().getMethod(accessor);
            Object value = method.invoke(properties);
            if (value instanceof Number number) {
                return Math.max(0L, number.longValue());
            }
        } catch (ReflectiveOperationException ignored) {
            return fallback;
        }
        return fallback;
    }

    public record ForecastData(String currentWeather, String nextWeather, long ticksUntilChange, boolean shelterRecommended) {
        public ForecastData {
            currentWeather = currentWeather == null || currentWeather.isBlank() ? "clear" : currentWeather;
            nextWeather = nextWeather == null || nextWeather.isBlank() ? "clear" : nextWeather;
            ticksUntilChange = Math.max(0L, ticksUntilChange);
        }
    }

    private record WeatherState(boolean raining, boolean thundering, long rainTicks, long thunderTicks) {
    }

    private record WeatherTransition(String nextWeather, long ticksUntilChange) {
    }
}
