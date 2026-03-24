package dev.aicompanion.mod.dialogue;

public enum SentenceType {
    INTERROGATIVE,
    IMPERATIVE,
    DECLARATIVE;

    public boolean expectsAnswer() {
        return this == INTERROGATIVE;
    }
}
