package dev.aicompanion.mod.dialogue;

import java.util.Map;

public final class AbbreviationExpander {
    static final int MAX_ABBREVIATIONS = 100;

    public String expand(String input) {
        String expanded = input == null ? "" : input;
        for (Map.Entry<String, String> entry : RegistryLexicon.getAbbreviations().entrySet()) {
            if (expanded.contains(entry.getKey()) && !expanded.contains(entry.getValue())) {
                expanded = expanded.replace(entry.getKey(), entry.getValue());
            }
        }
        return expanded;
    }
}
