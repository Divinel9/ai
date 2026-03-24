package dev.aicompanion.mod.observation.player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

public final class NearbyPlayerDetector {
    public static final int PLAYER_DETECT_RADIUS = 32;

    public Optional<String> detect(String playerName, double distance) {
        if (playerName == null || playerName.isBlank() || distance > PLAYER_DETECT_RADIUS) {
            return Optional.empty();
        }
        return Optional.of("observation:other_player:name=" + playerName.toLowerCase(Locale.ROOT)
            + ":distance=" + String.format(Locale.ROOT, "%.1f", Math.max(0.0D, distance)));
    }

    public boolean isOtherPlayer(ServerPlayerEntity owner, ServerPlayerEntity candidate) {
        return owner != null && candidate != null && !owner.getUuid().equals(candidate.getUuid());
    }

    public List<BlockPos> detectPlayers(List<BlockPos> playerPositions, BlockPos companionPos, int detectionRadius) {
        if (playerPositions == null || companionPos == null) {
            return List.of();
        }
        int safeRadius = Math.max(0, detectionRadius);
        List<BlockPos> detected = new ArrayList<>();
        for (BlockPos playerPos : playerPositions) {
            if (playerPos == null) {
                continue;
            }
            if (companionPos.isWithinDistance(playerPos, safeRadius)) {
                detected.add(playerPos.toImmutable());
            }
        }
        return List.copyOf(detected);
    }

    public BlockPos getClosestPlayer(List<BlockPos> players, BlockPos companion) {
        if (players == null || players.isEmpty() || companion == null) {
            return companion;
        }
        BlockPos closest = companion;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos player : players) {
            if (player == null) {
                continue;
            }
            double distance = companion.getSquaredDistance(player);
            if (distance < bestDistance) {
                bestDistance = distance;
                closest = player;
            }
        }
        return closest;
    }

    public boolean isOwnerNearby(BlockPos ownerPos, BlockPos companionPos, int radius) {
        if (ownerPos == null || companionPos == null) {
            return false;
        }
        return companionPos.isWithinDistance(ownerPos, Math.max(0, radius));
    }
}
