package dev.aicompanion.mod.memory.sharing;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import dev.aicompanion.mod.memory.index.ImportanceRanker;
import java.util.List;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;

public final class MemoryExchanger {
    public static final int MAX_SHARED_EVENTS = 50;
    private static final String TARGET_AGENT_ID = "TargetAgentId";
    private static final String EVENTS_KEY = "SharedEvents";

    private MemoryExchanger() {
    }

    public static NbtCompound exportSharedMemory(MemorySystem memory, String targetAgentId) {
        NbtCompound tag = new NbtCompound();
        tag.putString(TARGET_AGENT_ID, targetAgentId == null ? "" : targetAgentId);
        NbtList events = new NbtList();
        for (MemoryEvent event : ImportanceRanker.rankByImportance(memory == null ? List.of() : memory.snapshot()).stream().limit(MAX_SHARED_EVENTS).toList()) {
            events.add(event.toNbt());
        }
        tag.put(EVENTS_KEY, events);
        return tag;
    }

    public static int importSharedMemory(MemorySystem memory, NbtCompound data) {
        if (memory == null || data == null) {
            return 0;
        }
        int imported = 0;
        NbtList list = data.getList(EVENTS_KEY, net.minecraft.nbt.NbtElement.COMPOUND_TYPE);
        for (net.minecraft.nbt.NbtElement element : list) {
            MemoryEvent event = MemoryEvent.fromNbt((NbtCompound) element);
            memory.record(event.type(), "memory:shared:" + event.summary(), event.importance(), event.gameTime(), event.position());
            imported++;
        }
        return imported;
    }
}
