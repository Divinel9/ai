package dev.aicompanion.mod.gather;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.world.ServerWorld;

final class FarmingAIManager {
    record ManagerDecision(String action, int signalCount) {}

    List<String> tick(CompanionEntity companion, ServerWorld world) {
        List<String> signals = new ArrayList<>();
        if (companion == null || world == null) {
            return signals;
        }
        if (world.isRaining()) {
            signals.add("weather");
        }
        if (Math.floorMod(world.getTime(), 24000L) >= 12000L) {
            signals.add("night");
        }
        if (companion.getPerceptionSnapshot().isOwnerFarAway()) {
            signals.add("anchor");
        }
        return signals;
    }

    ManagerDecision summarize(List<String> baseSignals, String... farmingSignals) {
        int signalCount = baseSignals == null ? 0 : baseSignals.size();
        String action = "maintain";
        if (farmingSignals != null) {
            for (String signal : farmingSignals) {
                if (signal == null || signal.isBlank()) {
                    continue;
                }
                signalCount++;
                if (signal.contains(":repair:") || signal.contains(":damage:")) {
                    action = "repair";
                } else if (signal.contains(":security:") || signal.contains(":animal_proof:")) {
                    action = "secure";
                } else if (signal.contains(":compost:")) {
                    action = "recycle";
                } else if (signal.contains(":weather:") || signal.contains(":accelerate:")) {
                    action = "optimize";
                }
            }
        }
        return new ManagerDecision(action, signalCount);
    }

    String emitCode(ManagerDecision decision) {
        ManagerDecision normalized = decision == null ? new ManagerDecision("maintain", 0) : decision;
        return "farm:manager:action=" + normalize(normalized.action()) + ":signals=" + Math.max(0, normalized.signalCount());
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "maintain" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
