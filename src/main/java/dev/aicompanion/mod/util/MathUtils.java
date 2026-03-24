package dev.aicompanion.mod.util;
public final class MathUtils {
    private MathUtils() {}
    public static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
    public static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
    public static double lerp(double a, double b, double t) {
        return a + (b - a) * clamp(t, 0.0, 1.0);
    }
    public static double inverseLerp(double a, double b, double value) {
        return (b - a) == 0 ? 0 : clamp((value - a) / (b - a), 0.0, 1.0);
    }
    public static double smoothStep(double edge0, double edge1, double x) {
        double t = clamp((x - edge0) / (edge1 - edge0), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }
}
