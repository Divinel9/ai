package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.personality.SocialStyle;
import java.util.List;

public final class NicknameEvolution {
    private static final int WARY_THRESHOLD = 20;
    private static final int FRIEND_THRESHOLD = 50;
    private static final int CLOSE_THRESHOLD = 85;

    private static final List<String> WARY_NAMES = List.of("traveler", "player", "rookie");
    private static final List<String> FRIEND_NAMES = List.of("partner", "builder", "scout");
    private static final List<String> CLOSE_NAMES = List.of("ace", "captain", "favorite human");

    public NurturedNickname evolveNickname(int affinity, int sharedMemories, boolean combatBond, SocialStyle style) {
        int score = Math.max(0, affinity) + Math.max(0, sharedMemories * 3) + (combatBond ? 10 : 0);
        String tier = resolveTier(score);
        String nickname = selectNickname(tier, style);
        double warmth = Math.min(1.0D, score / 120.0D);
        return new NurturedNickname(nickname, tier, warmth);
    }

    private String resolveTier(int score) {
        if (score >= CLOSE_THRESHOLD) {
            return "close";
        }
        if (score >= FRIEND_THRESHOLD) {
            return "friend";
        }
        if (score >= WARY_THRESHOLD) {
            return "warming";
        }
        return "wary";
    }

    private String selectNickname(String tier, SocialStyle style) {
        SocialStyle resolvedStyle = style == null ? SocialStyle.ADAPTIVE : style;
        List<String> pool = switch (tier) {
            case "close" -> CLOSE_NAMES;
            case "friend" -> FRIEND_NAMES;
            case "warming" -> List.of("teammate", "miner", "pal");
            default -> WARY_NAMES;
        };
        int index = switch (resolvedStyle) {
            case PLAYFUL -> Math.min(pool.size() - 1, 2);
            case FAITHFUL -> 0;
            case QUIET -> Math.min(pool.size() - 1, 1);
            case FREEBIRD -> Math.min(pool.size() - 1, 2);
            case ADAPTIVE -> 0;
        };
        return pool.get(index);
    }

    public record NurturedNickname(String nickname, String tier, double warmth) {
    }
}
