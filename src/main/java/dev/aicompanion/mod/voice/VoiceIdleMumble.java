package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public final class VoiceIdleMumble {
    private static final Map<EmotionState, String[]> MUMBLE_POOL = Map.of(
        EmotionState.BORED, new String[]{
            "voice:mumble:bored:1", "voice:mumble:bored:2", "voice:mumble:bored:3",
            "voice:mumble:bored:4", "voice:mumble:bored:5"},
        EmotionState.CALM, new String[]{
            "voice:mumble:calm:1", "voice:mumble:calm:2", "voice:mumble:calm:3",
            "voice:mumble:calm:4", "voice:mumble:calm:5"},
        EmotionState.HAPPY, new String[]{
            "voice:mumble:happy:1", "voice:mumble:happy:2", "voice:mumble:happy:3",
            "voice:mumble:happy:4", "voice:mumble:happy:5"},
        EmotionState.SAD, new String[]{
            "voice:mumble:sad:1", "voice:mumble:sad:2", "voice:mumble:sad:3",
            "voice:mumble:sad:4", "voice:mumble:sad:5"},
        EmotionState.TIRED, new String[]{
            "voice:mumble:tired:1", "voice:mumble:tired:2", "voice:mumble:tired:3",
            "voice:mumble:tired:4", "voice:mumble:tired:5"}
    );

    private VoiceIdleMumble() {
    }

    public static String randomMumble(EmotionState state) {
        String[] pool = MUMBLE_POOL.getOrDefault(state == null ? EmotionState.BORED : state,
            MUMBLE_POOL.get(EmotionState.BORED));
        return pool[ThreadLocalRandom.current().nextInt(pool.length)];
    }
}
