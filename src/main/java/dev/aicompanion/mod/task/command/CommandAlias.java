package dev.aicompanion.mod.task.command;

import java.util.LinkedHashMap;
import java.util.Map;

public final class CommandAlias {
    private final Map<String, String> aliases = new LinkedHashMap<>();

    public void register(String alias, String target) {
        if (alias == null || alias.isBlank() || target == null || target.isBlank()) {
            return;
        }
        this.aliases.put(alias.trim().toLowerCase(java.util.Locale.ROOT), target.trim().toLowerCase(java.util.Locale.ROOT));
    }

    public String resolve(String alias) {
        if (alias == null || alias.isBlank()) {
            return "";
        }
        return this.aliases.getOrDefault(alias.trim().toLowerCase(java.util.Locale.ROOT), alias.trim().toLowerCase(java.util.Locale.ROOT));
    }

    public String statusCode() {
        return "task:command:alias:size=" + this.aliases.size();
    }
}
