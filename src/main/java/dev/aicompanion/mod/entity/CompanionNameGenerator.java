package dev.aicompanion.mod.entity;

import java.util.List;
import java.util.Random;

public final class CompanionNameGenerator {
    private static final List<String> NAMES = List.of(
        "소라", "하늘", "별이", "구름", "달이",
        "바람", "노을", "보름", "이슬", "새벽",
        "연우", "가온", "나래", "도담", "라온",
        "마루", "비단", "산호", "아라", "온새"
    );
    private static final Random RNG = new Random();

    private CompanionNameGenerator() {}

    public static String generate() {
        return NAMES.get(RNG.nextInt(NAMES.size()));
    }

    public static String generate(Random random) {
        return NAMES.get(random.nextInt(NAMES.size()));
    }

    public static List<String> pool() {
        return NAMES;
    }

    public static int poolSize() {
        return NAMES.size();
    }
}
