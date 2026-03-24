package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public interface ContextProvider {
    String key();

    Map<String, String> collect(CompanionEntity companion);
}
