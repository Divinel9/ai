package dev.aicompanion.mod.dialogue;

import java.util.Locale;
import java.util.Optional;

public final class DirectionExpressionParser {
    static final String DIRECTION_FORWARD = "direction.forward";
    static final String DIRECTION_BACKWARD = "direction.backward";
    static final String DIRECTION_LEFT = "direction.left";
    static final String DIRECTION_RIGHT = "direction.right";
    private DirectionExpressionParser() {
    }

    public static Optional<CardinalDirection> parseDirection(String text) {
        String normalized = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        if (normalized.isBlank()) return Optional.empty();
        if (RegistryLexicon.matchesDirectionNortheast(normalized)) return Optional.of(CardinalDirection.NORTHEAST);
        if (RegistryLexicon.matchesDirectionNorthwest(normalized)) return Optional.of(CardinalDirection.NORTHWEST);
        if (RegistryLexicon.matchesDirectionSoutheast(normalized)) return Optional.of(CardinalDirection.SOUTHEAST);
        if (RegistryLexicon.matchesDirectionSouthwest(normalized)) return Optional.of(CardinalDirection.SOUTHWEST);
        if (RegistryLexicon.matchesDirectionNorth(normalized)) return Optional.of(CardinalDirection.NORTH);
        if (RegistryLexicon.matchesDirectionSouth(normalized)) return Optional.of(CardinalDirection.SOUTH);
        if (RegistryLexicon.matchesDirectionEast(normalized)) return Optional.of(CardinalDirection.EAST);
        if (RegistryLexicon.matchesDirectionWest(normalized)) return Optional.of(CardinalDirection.WEST);
        if (RegistryLexicon.matchesDirectionUp(normalized)) return Optional.of(CardinalDirection.UP);
        if (RegistryLexicon.matchesDirectionDown(normalized)) return Optional.of(CardinalDirection.DOWN);
        return Optional.empty();
    }

    public enum CardinalDirection {
        NORTH, SOUTH, EAST, WEST, NORTHEAST, NORTHWEST, SOUTHEAST, SOUTHWEST, UP, DOWN
    }

    public static String parseRelativeDirection(String expression, float playerYaw) {
        return parseRelativeDirection(expression, (double) playerYaw);
    }

    public static String parseRelativeDirection(String expression, double playerYaw) {
        String normalized = expression == null ? "" : expression.trim().toLowerCase(Locale.ROOT);
        if (RegistryLexicon.matchesRelativeForward(normalized)) {
            return DIRECTION_FORWARD;
        }
        if (RegistryLexicon.matchesRelativeBackward(normalized)) {
            return DIRECTION_BACKWARD;
        }
        if (RegistryLexicon.matchesRelativeLeft(normalized)) {
            return DIRECTION_LEFT;
        }
        if (RegistryLexicon.matchesRelativeRight(normalized)) {
            return DIRECTION_RIGHT;
        }
        return playerYaw >= 180.0D ? DIRECTION_BACKWARD : DIRECTION_FORWARD;
    }
}
