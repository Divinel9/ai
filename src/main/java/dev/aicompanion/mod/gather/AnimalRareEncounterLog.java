package dev.aicompanion.mod.gather;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class AnimalRareEncounterLog {
    static final int RARE_ENCOUNTER_LOG_MAX = 50;

    record RareEncounter(String entityType, BlockPos pos, long tick) {}

    private final Deque<RareEncounter> encounters = new ArrayDeque<>();

    void logRareEncounter(String entityType, BlockPos pos, long tick) {
        RareEncounter encounter = new RareEncounter(normalize(entityType), pos == null ? BlockPos.ORIGIN : pos.toImmutable(), Math.max(0L, tick));
        encounters.addFirst(encounter);
        while (encounters.size() > RARE_ENCOUNTER_LOG_MAX) {
            encounters.removeLast();
        }
    }

    RareEncounter latest() {
        return encounters.peekFirst();
    }

    String emitCode() {
        RareEncounter encounter = latest();
        if (encounter == null) {
            return "animal:rare_encounter:none";
        }
        return "animal:rare_encounter:type=" + encounter.entityType()
            + ":pos=" + encounter.pos().getX() + "," + encounter.pos().getY() + "," + encounter.pos().getZ()
            + ":tick=" + encounter.tick();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "rare" : value.toLowerCase(Locale.ROOT);
    }
}
