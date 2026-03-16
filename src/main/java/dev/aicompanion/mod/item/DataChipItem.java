package dev.aicompanion.mod.item;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.nbt.NbtCompound;

public final class DataChipItem extends Item {
    private static final String COMPANION_DATA_KEY = "CompanionData";
    private static final String COMPANION_NAME_KEY = "CompanionName";

    public DataChipItem(Settings settings) {
        super(settings);
    }

    public static ItemStack createFromCompanion(CompanionEntity companion) {
        ItemStack stack = new ItemStack(ModItems.DATA_CHIP);
        NbtCompound chipData = new NbtCompound();
        NbtCompound companionData = new NbtCompound();
        companion.writeDataChipData(companionData);
        chipData.put(COMPANION_DATA_KEY, companionData);
        chipData.putString(COMPANION_NAME_KEY, companion.getDisplayName().getString());
        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(chipData));
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal("AI 데이터칩").formatted(Formatting.AQUA));
        return stack;
    }

    public static boolean hasCompanionData(ItemStack stack) {
        NbtComponent customData = stack.get(DataComponentTypes.CUSTOM_DATA);
        return customData != null && customData.contains(COMPANION_DATA_KEY);
    }

    public static NbtCompound getCompanionData(ItemStack stack) {
        NbtComponent customData = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (customData == null || !customData.contains(COMPANION_DATA_KEY)) {
            return null;
        }
        return customData.copyNbt().getCompound(COMPANION_DATA_KEY);
    }
}
