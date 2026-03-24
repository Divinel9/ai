package dev.aicompanion.mod.dialogue;

public final class IdiomsParser {
    static final int STACK_SIZE = 64;
    static final int DOUBLE_STACK = 128;
    static final int SMALL_BATCH = 16;

    public int parseIdiom(String input) {
        String normalized = input == null ? "" : input.trim();
        if (RegistryLexicon.matchesIdiomPile(normalized)) return STACK_SIZE;
        if (RegistryLexicon.matchesIdiomMassive(normalized)) return DOUBLE_STACK;
        if (RegistryLexicon.matchesIdiomTiny(normalized)) return 1;
        if (RegistryLexicon.matchesIdiomModerate(normalized)) return 16;
        return 0;
    }

    public boolean meansUntilComplete(String input) {
        String normalized = input == null ? "" : input.trim();
        return RegistryLexicon.matchesIdiomUntilComplete(normalized);
    }

    public int parseApproximateAmount(String input) {
        String normalized = input == null ? "" : input.trim();
        if (RegistryLexicon.matchesIdiomModerate(normalized)) {
            return SMALL_BATCH;
        }
        return parseIdiom(normalized);
    }
}
