package dev.aicompanion.mod.item;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;

public final class DataChipItem extends Item {
    private static final String COMPANION_DATA_KEY = "CompanionData";
    private static final String COMPANION_NAME_KEY = "CompanionName";
    private static final String DEATH_CAUSE_KEY = "DeathCause";
    private static final String TRUST_LEVEL_KEY = "TrustLevel";
    private static final String MEMORY_COUNT_KEY = "MemoryCount";
    private static final String POI_COUNT_KEY = "PoiCount";
    private static final String CREATION_TIME_KEY = "CreationTime";

    public DataChipItem(Settings settings) {
        super(settings);
    }

    public static ItemStack createFromCompanion(CompanionEntity companion) {
        return createFromCompanion(companion, null);
    }

    public static ItemStack createFromCompanion(CompanionEntity companion, DamageSource deathCause) {
        ItemStack stack = new ItemStack(ModItems.DATA_CHIP);
        NbtCompound chipData = new NbtCompound();
        NbtCompound companionData = new NbtCompound();
        companion.writeDataChipData(companionData);
        chipData.put(COMPANION_DATA_KEY, companionData);

        String companionName = companion.getDisplayName().getString();
        chipData.putString(COMPANION_NAME_KEY, companionName);

        if (deathCause != null) {
            chipData.putString(DEATH_CAUSE_KEY, formatDeathCause(deathCause));
        }

        int trustLevel = companion.getRelationshipState().trust();
        chipData.putInt(TRUST_LEVEL_KEY, trustLevel);

        int memoryCount = companion.getMemorySystem().snapshot().size();
        chipData.putInt(MEMORY_COUNT_KEY, memoryCount);

        int poiCount = companion.getMemorySystem().snapshotPointsOfInterest().size();
        chipData.putInt(POI_COUNT_KEY, poiCount);

        chipData.putLong(CREATION_TIME_KEY, companion.getWorld().getTime());

        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(chipData));

        stack.set(DataComponentTypes.CUSTOM_NAME,
            Text.literal(companionName + "의 데이터칩").formatted(Formatting.AQUA));

        List<Text> loreLines = new ArrayList<>();
        loreLines.add(Text.literal("동료: " + companionName).formatted(Formatting.GRAY));
        loreLines.add(Text.literal("신뢰도: " + trustLevel).formatted(Formatting.GREEN));
        loreLines.add(Text.literal("기억: " + memoryCount + "건 | 관심지점: " + poiCount + "곳").formatted(Formatting.YELLOW));
        if (deathCause != null) {
            loreLines.add(Text.literal("사인: " + formatDeathCause(deathCause)).formatted(Formatting.RED));
        }
        loreLines.add(Text.empty());
        loreLines.add(Text.literal("새 동료에게 사용하여 기억을 복원하세요").formatted(Formatting.DARK_AQUA));
        loreLines.add(Text.literal("오프핸드에 들고 동료를 소환하세요").formatted(Formatting.DARK_AQUA));
        loreLines.add(Text.empty());
        loreLines.add(Text.literal("주의: 용암/공허에 떨어뜨리면 영구 소실!").formatted(Formatting.DARK_RED, Formatting.ITALIC));
        stack.set(DataComponentTypes.LORE, new LoreComponent(loreLines));

        return stack;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        if (!hasCompanionData(stack)) {
            tooltip.add(Text.literal("빈 데이터칩").formatted(Formatting.GRAY, Formatting.ITALIC));
            return;
        }

        NbtCompound chipNbt = getChipNbt(stack);
        if (chipNbt == null) {
            return;
        }

        String companionName = chipNbt.getString(COMPANION_NAME_KEY);
        if (!companionName.isEmpty()) {
            tooltip.add(Text.literal("동료: " + companionName).formatted(Formatting.AQUA));
        }

        if (chipNbt.contains(TRUST_LEVEL_KEY)) {
            int trust = chipNbt.getInt(TRUST_LEVEL_KEY);
            Formatting trustColor = trust >= 50 ? Formatting.GREEN : trust >= 20 ? Formatting.YELLOW : Formatting.RED;
            tooltip.add(Text.literal("신뢰도: " + trust).formatted(trustColor));
        }

        if (chipNbt.contains(MEMORY_COUNT_KEY)) {
            tooltip.add(Text.literal("기억: " + chipNbt.getInt(MEMORY_COUNT_KEY) + "건").formatted(Formatting.GRAY));
        }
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

    public static String getCompanionName(ItemStack stack) {
        NbtCompound chipNbt = getChipNbt(stack);
        if (chipNbt == null) {
            return "";
        }
        return chipNbt.getString(COMPANION_NAME_KEY);
    }

    private static NbtCompound getChipNbt(ItemStack stack) {
        NbtComponent customData = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (customData == null) {
            return null;
        }
        return customData.copyNbt();
    }

    /**
     * Applies persistent state from a DataChip to a new companion entity.
     * Restores memory, relationship, personality, and other persistent data.
     */
    public static void applyToCompanion(CompanionEntity companion, ItemStack chipStack) {
        NbtCompound companionData = getCompanionData(chipStack);
        if (companionData == null) {
            return;
        }
        companion.readCustomDataFromNbt(companionData);
        String savedName = getCompanionName(chipStack);
        if (!savedName.isEmpty()) {
            companion.setCustomName(Text.literal(savedName));
        }
    }

    private static String formatDeathCause(DamageSource source) {
        String type = source.getType().msgId();
        return switch (type) {
            case "mob" -> source.getAttacker() != null
                ? source.getAttacker().getType().getName().getString() + "에 의한 전투 사망"
                : "몬스터에 의한 사망";
            case "player" -> "플레이어에 의한 사망";
            case "fall" -> "추락사";
            case "lava" -> "용암에 의한 사망";
            case "drown" -> "익사";
            case "inFire", "onFire" -> "화재에 의한 사망";
            case "explosion", "playerExplosion" -> "폭발에 의한 사망";
            case "wither" -> "위더 효과에 의한 사망";
            case "starve" -> "굶주림에 의한 사망";
            case "magic" -> "마법에 의한 사망";
            case "void", "outOfWorld" -> "공허에 떨어져 사망";
            case "cactus" -> "선인장에 의한 사망";
            case "lightningBolt" -> "낙뢰에 의한 사망";
            case "freeze" -> "동사";
            default -> type;
        };
    }
}
