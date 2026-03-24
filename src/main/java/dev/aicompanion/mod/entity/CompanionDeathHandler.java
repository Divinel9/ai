package dev.aicompanion.mod.entity;

import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import java.util.ArrayList;
import java.util.List;

public final class CompanionDeathHandler {
    private CompanionDeathHandler() {}

    /**
     * @deprecated R2-L1: Unused dead code. Death drops are handled directly in
     * CompanionEntity.onDeath() via DataChipItem.createFromCompanion(). Kept for
     * reference but should be removed in a future cleanup pass.
     */
    @Deprecated
    public static List<ItemStack> collectDrops(CompanionEntity companion) {
        List<ItemStack> drops = new ArrayList<>();
        ItemStack chip = new ItemStack(Items.PAPER);
        NbtCompound tag = new NbtCompound();
        companion.writeDataChipData(tag);
        drops.add(chip);
        return drops;
    }

    public static NbtCompound createDeathRecord(CompanionEntity companion) {
        NbtCompound record = new NbtCompound();
        record.putString("Name", companion.getName().getString());
        record.putDouble("Health", companion.getHealth());
        record.putLong("Age", companion.getCompanionAge());
        return record;
    }

    public static boolean shouldDropDataChip(CompanionEntity companion) {
        return companion != null && companion.getOwnerUuid() != null;
    }
}
