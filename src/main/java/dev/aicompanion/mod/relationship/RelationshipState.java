package dev.aicompanion.mod.relationship;

import net.minecraft.nbt.NbtCompound;

public final class RelationshipState {
    private static final String TRUST_KEY = "Trust";
    private static final String FAMILIARITY_KEY = "Familiarity";
    private static final String COOPERATION_KEY = "Cooperation";

    private int trust = 10;
    private int familiarity = 5;
    private int cooperation = 5;

    public void onCommandAccepted() {
        this.familiarity = Math.min(100, this.familiarity + 1);
        this.cooperation = Math.min(100, this.cooperation + 1);
    }

    public void onTeachModeEnabled() {
        this.trust = Math.min(100, this.trust + 1);
    }

    public void onTaskInterrupted() {
        this.cooperation = Math.max(0, this.cooperation - 1);
    }

    public void onTaskResumed() {
        this.cooperation = Math.min(100, this.cooperation + 1);
    }

    public int trust() {
        return this.trust;
    }

    public int familiarity() {
        return this.familiarity;
    }

    public int cooperation() {
        return this.cooperation;
    }

    public void writeNbt(NbtCompound nbt) {
        nbt.putInt(TRUST_KEY, this.trust);
        nbt.putInt(FAMILIARITY_KEY, this.familiarity);
        nbt.putInt(COOPERATION_KEY, this.cooperation);
    }

    public void readNbt(NbtCompound nbt) {
        this.trust = nbt.getInt(TRUST_KEY);
        this.familiarity = nbt.getInt(FAMILIARITY_KEY);
        this.cooperation = nbt.getInt(COOPERATION_KEY);
    }
}

