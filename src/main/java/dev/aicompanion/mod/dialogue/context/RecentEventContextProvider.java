package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public final class RecentEventContextProvider implements ContextProvider {
    @Override
    public String key() {
        return "recent_event";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null) {
            return values;
        }
        ContextProviderSupport.put(values, "work", companion.getBehaviorSettings().getLastWorkCycleSummary());
        ContextProviderSupport.put(values, "reply", companion.getBehaviorSettings().getLastDialogueReply());
        return values;
    }
}
