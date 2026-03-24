package dev.aicompanion.mod.dialogue.context;
 
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public final class FarmingContextProvider implements ContextProvider {
    @Override
    public String key() {
        return "farming";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null) {
            return values;
        }
        ContextProviderSupport.put(values, "target", companion.getBehaviorSettings().getRequestedFarmingTarget());
        ContextProviderSupport.put(values, "crop_blocks", companion.getPerceptionSnapshot().nearbyCropBlocks());
        ContextProviderSupport.put(values, "farmland_blocks", companion.getPerceptionSnapshot().nearbyFarmlandBlocks());
        return values;
    }
}
