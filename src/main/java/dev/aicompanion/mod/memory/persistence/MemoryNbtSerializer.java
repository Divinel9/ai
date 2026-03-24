package dev.aicompanion.mod.memory.persistence;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemorySystem;
import java.util.List;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import dev.aicompanion.mod.AiCompanionMod;

public final class MemoryNbtSerializer {
    public static final int SERIALIZER_VERSION = 2;
    public MemoryNbtSerializer() {}

    public static NbtCompound serializeAll(MemorySystem memory) {
        NbtCompound tag = new NbtCompound();
        if (memory != null) {
            memory.writeNbt(tag);
        }
        return tag;
    }

    public static MemorySystem deserializeAll(NbtCompound tag) {
        MemorySystem memory = new MemorySystem();
        if (tag != null) {
            memory.readNbt(tag);
        }
        return memory;
    }

    public static NbtCompound serialize(MemoryEvent event) {
        return event == null ? new NbtCompound() : event.toNbt();
    }

    public static MemoryEvent deserialize(NbtCompound nbt) {
        if (nbt == null || nbt.isEmpty()) {
            return null;
        }
        try {
            return MemoryEvent.fromNbt(nbt);
        } catch (RuntimeException exception) {
            AiCompanionMod.LOGGER.debug("Failed to deserialize MemoryEvent from NBT", exception);
            return null;
        }
    }

    public static NbtList serializeAll(List<MemoryEvent> events) {
        NbtList list = new NbtList();
        if (events != null) {
            for (MemoryEvent event : events) {
                list.add(serialize(event));
            }
        }
        return list;
    }

    public static int getVersion() {
        return MemorySystem.MEMORY_NBT_VERSION;
    }

    public static NbtCompound serialize(MemorySystem memory) {
        NbtCompound tag = new NbtCompound();
        tag.putInt("SerializerVersion", SERIALIZER_VERSION);
        if (memory != null) {
            memory.writeNbt(tag);
        }
        return tag;
    }
}
