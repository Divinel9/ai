package dev.aicompanion.mod.dialogue;

import java.util.List;
import java.util.Locale;

public final class DirectionParser {
    static final int DIRECTION_FORWARD_DISTANCE = 10;
    static final int DIRECTION_FAR_DISTANCE = 30;
    static final String DIRECTION_LEFT = "left";
    static final String DIRECTION_RIGHT = "right";
    static final String DIRECTION_FORWARD = "forward";
    static final String DIRECTION_BACK = "back";
    static final String DIRECTION_UP = "up";
    static final String DIRECTION_DOWN = "down";
    static final String DIRECTION_FAR = "far";
    static final String DIRECTION_TOWARD_PLAYER = "toward_player";
    private static final List<String> LEFT_MARKERS = List.of("왼쪽", "왼편", "좌측", "왼쪽으로", "좌측으로");
    private static final List<String> RIGHT_MARKERS = List.of("오른쪽", "오른편", "우측", "오른쪽으로", "우측으로");
    private static final List<String> FORWARD_MARKERS = List.of("앞으로", "앞쪽", "전방", "앞");
    private static final List<String> BACKWARD_MARKERS = List.of("뒤로", "뒤쪽", "후방", "뒷쪽", "뒤");
    private static final List<String> UP_MARKERS = List.of("위로", "위쪽", "위");
    private static final List<String> DOWN_MARKERS = List.of("아래로", "밑으로", "아래쪽", "밑", "아래");
    private static final List<String> FAR_MARKERS = List.of("저기", "저쪽", "멀리", "먼 쪽", "먼곳");
    private static final List<String> TOWARD_PLAYER_MARKERS = List.of("이쪽", "이리", "여기", "내 쪽", "우리 쪽");

    public String parseDirection(String input) {
        String normalized = normalize(input);
        if (matchesAny(normalized, LEFT_MARKERS) || RegistryLexicon.matchesDirectionLeft(normalized)) return DIRECTION_LEFT;
        if (matchesAny(normalized, RIGHT_MARKERS) || RegistryLexicon.matchesDirectionRight(normalized)) return DIRECTION_RIGHT;
        if (matchesAny(normalized, FORWARD_MARKERS) || RegistryLexicon.matchesDirectionForward(normalized)) return DIRECTION_FORWARD;
        if (matchesAny(normalized, BACKWARD_MARKERS) || RegistryLexicon.matchesDirectionBackward(normalized)) return DIRECTION_BACK;
        if (matchesAny(normalized, UP_MARKERS) || RegistryLexicon.matchesDirectionUp(normalized)) return DIRECTION_UP;
        if (matchesAny(normalized, DOWN_MARKERS) || RegistryLexicon.matchesDirectionDown(normalized)) return DIRECTION_DOWN;
        if (matchesAny(normalized, FAR_MARKERS) || RegistryLexicon.matchesDirectionFar(normalized)) return DIRECTION_FAR;
        if (matchesAny(normalized, TOWARD_PLAYER_MARKERS) || RegistryLexicon.matchesDirectionTowardPlayer(normalized)) return DIRECTION_TOWARD_PLAYER;
        return "";
    }

    public int parseSuggestedDistance(String input) {
        String direction = parseDirection(input);
        if (DIRECTION_FAR.equals(direction)) {
            return DIRECTION_FAR_DISTANCE;
        }
        if (!direction.isBlank()) {
            return DIRECTION_FORWARD_DISTANCE;
        }
        return 0;
    }

    private static boolean matchesAny(String normalized, List<String> markers) {
        if (normalized.isBlank()) {
            return false;
        }
        for (String marker : markers) {
            if (marker != null && !marker.isBlank() && normalized.contains(marker)) {
                return true;
            }
        }
        return false;
    }

    private static String normalize(String input) {
        if (input == null) {
            return "";
        }
        return input.toLowerCase(Locale.ROOT)
            .replace(",", " ")
            .replace(".", " ")
            .replace("!", " ")
            .replace("?", " ")
            .replaceAll("\\s+", " ")
            .trim();
    }
}
