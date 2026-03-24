package dev.aicompanion.mod.util;
import java.util.List;
import java.util.Random;
public final class RandomPicker {
    private static final Random RANDOM = new Random();
    private RandomPicker() {}
    public static <T> T pick(List<T> list) {
        return list.isEmpty() ? null : list.get(RANDOM.nextInt(list.size()));
    }
    public static int range(int min, int max) {
        return min + RANDOM.nextInt(Math.max(1, max - min + 1));
    }
    public static boolean chance(double probability) {
        return RANDOM.nextDouble() < probability;
    }
}
