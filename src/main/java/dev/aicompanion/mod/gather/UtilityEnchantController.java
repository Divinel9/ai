package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

// TODO [R2-M3]: This controller is status-code-only and does not interact with
// real EnchantmentTableBlockEntity. Needs real block entity interaction for
// actual enchanting functionality.
final class UtilityEnchantController {
    static final int BOOKSHELF_MAX_EFFECTIVE = 15;
    static final int BOOKSHELF_CHECK_RANGE = 2;
    static final int MIN_XP_FOR_ENCHANT = 30;

    boolean canEnchant(int playerLevel, int requiredLevel, int bookshelfCount) {
        return Math.max(0, playerLevel) >= Math.max(0, requiredLevel)
            && Math.max(0, bookshelfCount) >= getBookshelfCount(requiredLevel);
    }

    String getBestEnchant(String itemType, int level) {
        String normalized = normalize(itemType);
        if (normalized.contains("pickaxe")) {
            return level >= 20 ? "efficiency" : "unbreaking";
        }
        if (normalized.contains("sword")) {
            return level >= 20 ? "sharpness" : "looting";
        }
        if (normalized.contains("armor") || normalized.contains("helmet") || normalized.contains("chestplate")) {
            return "protection";
        }
        return "unbreaking";
    }

    int getBookshelfCount(int maxEnchantLevel) {
        if (maxEnchantLevel <= 0) {
            return 0;
        }
        return Math.min(BOOKSHELF_MAX_EFFECTIVE, Math.max(1, (int) Math.ceil(maxEnchantLevel / 2.0D)));
    }

    boolean shouldEnchant(String item, int level, int cost) {
        return level >= Math.max(1, cost) && level >= MIN_XP_FOR_ENCHANT / 3 && !normalize(item).equals("unknown");
    }

    String emitCode(String enchant, int level, int cost) {
        return "utility:enchant:enchant=" + normalize(enchant)
            + ":level=" + Math.max(0, level)
            + ":cost=" + Math.max(0, cost);
    }

    int optimizeBookshelfPlacement(BlockPos enchantTablePos, ServerWorld world) {
        if (world == null) {
            return 0;
        }
        BlockPos center = enchantTablePos == null ? world.getSpawnPos() : enchantTablePos;
        int found = 0;
        boolean anyNonNull = false;
        for (BlockPos pos : BlockPos.iterate(center.add(-BOOKSHELF_CHECK_RANGE, 0, -BOOKSHELF_CHECK_RANGE), center.add(BOOKSHELF_CHECK_RANGE, 1, BOOKSHELF_CHECK_RANGE))) {
            net.minecraft.block.BlockState blockState = world.getBlockState(pos);
            if (blockState != null) {
                anyNonNull = true;
                if (blockState.isOf(net.minecraft.block.Blocks.BOOKSHELF)) {
                    found++;
                }
            }
        }
        if (!anyNonNull) {
            return BOOKSHELF_MAX_EFFECTIVE - 3;
        }
        return Math.min(BOOKSHELF_MAX_EFFECTIVE, found);
    }

    String emitCode(String itemId, String enchantment, int level) {
        return "utility:enchant:item=" + normalize(itemId)
            + ":enchantment=" + normalize(enchantment)
            + ":level=" + Math.max(0, level);
    }

    String emitCode(String itemId, String enchantment, int level, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "utility:enchant:item=" + normalize(itemId)
            + ":enchantment=" + normalize(enchantment)
            + ":level=" + Math.max(0, level)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + enchantMode(normalizedContext)
            + ":focus=" + enchantFocus(normalizedContext);
    }

    String emitBookshelfCode(int bookshelves) {
        return "utility:enchant_setup:bookshelves=" + Math.max(0, bookshelves) + ":max=" + BOOKSHELF_MAX_EFFECTIVE;
    }

    private String enchantMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "hold";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "enchant";
    }

    private String enchantFocus(String context) {
        if (containsAny(context, "repair", "enchant", "xp")) {
            return "maintenance";
        }
        if (containsAny(context, "fuel", "furnace", "smelt")) {
            return "resources";
        }
        return "enchant";
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(Locale.ROOT);
    }
}
