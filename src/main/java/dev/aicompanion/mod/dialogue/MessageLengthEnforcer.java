package dev.aicompanion.mod.dialogue;

import java.util.Optional;

/**
 * Enforces maximum message length for player input.
 */
public final class MessageLengthEnforcer {

    /** Maximum allowed message length in characters. */
    public static final int MAX_LENGTH = 500;

    private MessageLengthEnforcer() {
    }

    /**
     * Checks whether the input exceeds the maximum allowed length.
     *
     * @param input the user input to check
     * @return an optional rejection reason if too long, empty otherwise
     */
    public static Optional<String> check(String input) {
        if (input == null) {
            return Optional.empty();
        }
        if (input.length() > MAX_LENGTH) {
            return Optional.of("message_too_long");
        }
        return Optional.empty();
    }

    /**
     * Truncates input to the maximum allowed length.
     *
     * @param input the user input
     * @return truncated input
     */
    public static String truncate(String input) {
        if (input == null) {
            return "";
        }
        if (input.length() <= MAX_LENGTH) {
            return input;
        }
        return input.substring(0, MAX_LENGTH);
    }
}
