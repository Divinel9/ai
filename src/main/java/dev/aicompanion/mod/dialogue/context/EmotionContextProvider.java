package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public final class EmotionContextProvider implements ContextProvider {
    @Override
    public String key() {
        return "emotion";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null) {
            return values;
        }
        ContextProviderSupport.put(values, "state", companion.getEmotionController().getCurrent().name().toLowerCase(java.util.Locale.ROOT));
        ContextProviderSupport.put(values, "intensity", String.format(java.util.Locale.ROOT, "%.2f", companion.getEmotionController().getIntensity()));
        ContextProviderSupport.put(values, "recent", ContextProviderSupport.join(companion.getEmotionController().getRecentEmotionChanges(3), 3));
        return values;
    }
}
