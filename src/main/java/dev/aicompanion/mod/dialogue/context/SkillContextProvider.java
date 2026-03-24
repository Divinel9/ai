package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public final class SkillContextProvider implements ContextProvider {
    @Override
    public String key() {
        return "skill";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null) {
            return values;
        }
        long currentTick = companion.getWorld() == null ? 0L : companion.getWorld().getTime();
        ContextProviderSupport.put(values, "library", companion.getMemorySystem().getSkillLibraryReport());
        ContextProviderSupport.put(values, "curriculum", companion.getMemorySystem().getCurriculumReport("", currentTick));
        ContextProviderSupport.put(values, "codegen", companion.getMemorySystem().getGeneratedCodeReport());
        return values;
    }
}
