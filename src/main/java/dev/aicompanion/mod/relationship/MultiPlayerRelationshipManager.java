package dev.aicompanion.mod.relationship;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import dev.aicompanion.mod.AiCompanionMod;

public final class MultiPlayerRelationshipManager {
    private static final String RELATIONSHIPS_KEY = "relationships";
    static final int MAX_TRACKED_PLAYERS = 20;

    private final Map<UUID, RelationshipState> relationships = new LinkedHashMap<>();

    public RelationshipState getOrCreate(UUID playerUuid) {
        if (playerUuid == null) {
            return new RelationshipState();
        }
        return this.relationships.computeIfAbsent(playerUuid, ignored -> new RelationshipState());
    }

    public Optional<RelationshipState> get(UUID playerUuid) {
        return Optional.ofNullable(playerUuid == null ? null : this.relationships.get(playerUuid));
    }

    public RelationshipState getRelationshipForPlayer(String playerUuid) {
        try {
            UUID uuid = UUID.fromString(playerUuid);
            if (!this.relationships.containsKey(uuid) && this.relationships.size() >= MAX_TRACKED_PLAYERS) {
                UUID first = this.relationships.keySet().iterator().next();
                this.relationships.remove(first);
            }
            return getOrCreate(uuid);
        } catch (IllegalArgumentException exception) {
            return new RelationshipState();
        }
    }

    public Set<UUID> allPlayers() {
        return Set.copyOf(this.relationships.keySet());
    }

    public void writeNbt(NbtCompound nbt) {
        NbtCompound relationshipsTag = new NbtCompound();
        this.relationships.forEach((playerUuid, state) -> {
            NbtCompound stateTag = new NbtCompound();
            state.writeNbt(stateTag);
            relationshipsTag.put(playerUuid.toString(), stateTag);
        });
        nbt.put(RELATIONSHIPS_KEY, relationshipsTag);
    }

    public void readNbt(NbtCompound nbt) {
        this.relationships.clear();
        if (nbt == null || !nbt.contains(RELATIONSHIPS_KEY)) {
            return;
        }
        NbtCompound relationshipsTag = nbt.getCompound(RELATIONSHIPS_KEY);
        for (String key : relationshipsTag.getKeys()) {
            try {
                UUID playerUuid = UUID.fromString(key);
                RelationshipState state = new RelationshipState();
                state.readNbt(relationshipsTag.getCompound(key));
                this.relationships.put(playerUuid, state);
            } catch (IllegalArgumentException exception) {
                AiCompanionMod.LOGGER.debug("Invalid UUID in relationship manager NBT: {}", key, exception);
            }
        }
    }
}
