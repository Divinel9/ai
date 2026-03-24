package dev.aicompanion.mod.storage;

import dev.aicompanion.mod.dialogue.ContextResolver;
import dev.aicompanion.mod.dialogue.RegistryLexicon;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Locale;
import net.minecraft.util.math.BlockPos;

public final class StorageController {
    private final ContextResolver contextResolver = new ContextResolver();

    public BlockPos resolveContainerTarget(CompanionEntity companion, String containerText) {
        return this.contextResolver.resolveContainer(containerText, companion);
    }

    public static String normalizeStoredItemTarget(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("철갑옷")) {
            return "iron_chestplate";
        }
        if (lower.contains("철")) {
            return "iron_ingot";
        }
        String resolved = RegistryLexicon.resolveItem(text);
        if (!resolved.isBlank()) {
            return switch (resolved) {
                case "iron" -> "iron_ingot";
                case "lapis" -> "lapis_lazuli";
                default -> resolved;
            };
        }
        String block = RegistryLexicon.resolveBlock(text);
        return block.isBlank() ? "" : block;
    }

    public static String normalizeContainerType(String text) {
        if (text == null || text.isBlank()) {
            return "chest";
        }
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("배럴") || lower.contains("barrel")) {
            return "barrel";
        }
        return "chest";
    }

    public static String summarizeAction(String action, String itemTarget, BlockPos containerPos) {
        String location = containerPos == null ? "근처 보관함" : containerPos.toShortString();
        return switch (action == null ? "" : action) {
            case "open_container" -> location + " 보관함을 확인할게요";
            case "store_item" -> (itemTarget.isBlank() ? "아이템" : itemTarget) + "을(를) " + location + "에 보관할게요";
            case "retrieve_item" -> (itemTarget.isBlank() ? "아이템" : itemTarget) + "을(를) " + location + "에서 꺼낼게요";
            case "sort_container" -> location + " 보관함을 정리할게요";
            default -> "";
        };
    }
}
