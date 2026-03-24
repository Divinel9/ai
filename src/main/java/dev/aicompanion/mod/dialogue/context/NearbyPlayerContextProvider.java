package dev.aicompanion.mod.dialogue.context;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Map;

public final class NearbyPlayerContextProvider implements ContextProvider {
    @Override
    public String key() {
        return "nearby_player";
    }

    @Override
    public Map<String, String> collect(CompanionEntity companion) {
        Map<String, String> values = ContextProviderSupport.map();
        if (companion == null || companion.getWorld() == null) {
            return values;
        }
        int nearbyPlayers = companion.getWorld().getPlayers().stream()
            .mapToInt(player -> player.squaredDistanceTo(companion) <= 256.0D ? 1 : 0)
            .sum();
        ContextProviderSupport.put(values, "count", nearbyPlayers);
        ContextProviderSupport.put(values, "owner_visible", companion.getPerceptionSnapshot().ownerVisible());
        return values;
    }
}
