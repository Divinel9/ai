package dev.aicompanion.mod.relationship;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import dev.aicompanion.mod.AiCompanionMod;

public final class PlayerNameRegistry {
    private static final String PLAYER_NAMES_KEY = "player_names";

    private final Map<UUID, String> namesByPlayer = new LinkedHashMap<>();

    public void register(UUID playerUuid, String name) {
        if (playerUuid == null || name == null || name.isBlank()) {
            return;
        }
        this.namesByPlayer.put(playerUuid, name.trim());
    }

    public Optional<String> getName(UUID playerUuid) {
        return Optional.ofNullable(playerUuid == null ? null : this.namesByPlayer.get(playerUuid));
    }

    public boolean isKnown(UUID playerUuid) {
        return getName(playerUuid).isPresent();
    }

    public Set<UUID> allPlayers() {
        return Set.copyOf(this.namesByPlayer.keySet());
    }

    public void writeNbt(NbtCompound nbt) {
        NbtCompound namesTag = new NbtCompound();
        this.namesByPlayer.forEach((playerUuid, name) -> namesTag.putString(playerUuid.toString(), name));
        nbt.put(PLAYER_NAMES_KEY, namesTag);
    }

    public void readNbt(NbtCompound nbt) {
        this.namesByPlayer.clear();
        if (nbt == null || !nbt.contains(PLAYER_NAMES_KEY)) {
            return;
        }
        NbtCompound namesTag = nbt.getCompound(PLAYER_NAMES_KEY);
        for (String key : namesTag.getKeys()) {
            try {
                this.namesByPlayer.put(UUID.fromString(key), namesTag.getString(key));
            } catch (IllegalArgumentException exception) {
                AiCompanionMod.LOGGER.debug("Invalid UUID in player name registry NBT: {}", key, exception);
            }
        }
    }
}
