package dev.aicompanion.mod.observation.scanner;

import java.util.Locale;
import java.util.Optional;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class BiomeEntryDetector {
    public String getCurrentBiome(ServerWorld world, BlockPos pos) {
        if (world == null || pos == null) {
            return "";
        }
        return world.getBiome(pos).getKey()
            .map(key -> key.getValue().getPath())
            .orElse("");
    }

    public Optional<String> detectBiomeChange(String prevBiome, String currentBiome) {
        String previous = normalize(prevBiome);
        String current = normalize(currentBiome);
        if (current.isBlank() || previous.equals(current)) {
            return Optional.empty();
        }
        return Optional.of("observation:biome_entered:biome=" + current);
    }

    private String normalize(String biome) {
        return biome == null ? "" : biome.toLowerCase(Locale.ROOT);
    }
}
