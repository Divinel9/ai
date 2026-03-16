package dev.aicompanion.mod.item;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class ModItems {
    private static final Identifier COMPANION_CORE_ID = Identifier.of(AiCompanionMod.MOD_ID, "companion_core");
    private static final RegistryKey<Item> COMPANION_CORE_KEY = RegistryKey.of(RegistryKeys.ITEM, COMPANION_CORE_ID);
    private static final Identifier DATA_CHIP_ID = Identifier.of(AiCompanionMod.MOD_ID, "data_chip");
    private static final RegistryKey<Item> DATA_CHIP_KEY = RegistryKey.of(RegistryKeys.ITEM, DATA_CHIP_ID);

    public static final Item COMPANION_CORE = Registry.register(
        Registries.ITEM,
        COMPANION_CORE_ID,
        new Item(new Item.Settings().registryKey(COMPANION_CORE_KEY))
    );
    public static final DataChipItem DATA_CHIP = Registry.register(
        Registries.ITEM,
        DATA_CHIP_ID,
        new DataChipItem(new Item.Settings().registryKey(DATA_CHIP_KEY).maxCount(1))
    );

    private ModItems() {
    }

    public static void register() {
    }

    public static boolean isDataChip(ItemStack stack) {
        return stack.isOf(DATA_CHIP);
    }
}
