package dev.aicompanion.mod.ai.personality;

import net.minecraft.nbt.NbtCompound;

public final class PersonalityData {
    static final String NBT_KEY_PERSONALITY = "PersonalityData";
    private static final String TYPE_KEY = "personality_type";
    private static final String ASSIGNED_TICK_KEY = "personality_assigned_tick";

    private final PersonalityType type;
    private final long assignedTick;

    public PersonalityData(PersonalityType type, long assignedTick) {
        this.type = type == null ? PersonalityType.BRAVE : type;
        this.assignedTick = assignedTick;
    }

    public PersonalityType type() { return this.type; }
    public long assignedTick() { return this.assignedTick; }

    public void writeNbt(NbtCompound nbt) {
        NbtCompound personalityNbt = new NbtCompound();
        personalityNbt.putString(TYPE_KEY, this.type.name());
        personalityNbt.putLong(ASSIGNED_TICK_KEY, this.assignedTick);
        nbt.put(NBT_KEY_PERSONALITY, personalityNbt);
    }

    public static PersonalityData readNbt(NbtCompound nbt) {
        if (nbt == null || nbt.isEmpty()) return new PersonalityData(PersonalityType.BRAVE, 0L);
        NbtCompound personalityNbt = nbt.contains(NBT_KEY_PERSONALITY) ? nbt.getCompound(NBT_KEY_PERSONALITY) : nbt;
        PersonalityType type = PersonalityType.fromString(personalityNbt.getString(TYPE_KEY)).orElse(PersonalityType.BRAVE);
        return new PersonalityData(type, personalityNbt.getLong(ASSIGNED_TICK_KEY));
    }
}
