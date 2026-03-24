package dev.aicompanion.mod.client;

import dev.aicompanion.mod.task.status.CompanionStatusData.HudData;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Renders a mini inventory preview on the HUD showing the top items the companion carries.
 */
public final class CompanionInventoryPreview {

    private static final int MAX_ITEMS_SHOWN = 5;
    private static final int LABEL_COLOR = 0xFFB9D6A8;
    private static final int ITEM_COLOR = 0xFFE0E0E0;
    private static final int HEADER_COLOR = 0xFFFFCC44;
    private static final int LINE_HEIGHT = 10;

    private CompanionInventoryPreview() {
    }

    /**
     * Renders a compact inventory preview at the given position.
     */
    public static void render(DrawContext context, int x, int y) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null) {
            return;
        }

        Optional<HudData> focused = ClientProfileState.focusedHudData();
        if (focused.isEmpty()) {
            return;
        }
        HudData data = focused.get();
        String inventorySummary = data.inventorySummary();
        if (inventorySummary == null || inventorySummary.isEmpty()) {
            return;
        }

        // Header
        context.drawText(client.textRenderer, Text.literal("Inventory"),
                x, y, HEADER_COLOR, true);

        // Parse inventory summary into individual items
        List<String> items = parseInventoryItems(inventorySummary);
        int lineY = y + LINE_HEIGHT + 2;

        if (items.isEmpty()) {
            context.drawText(client.textRenderer, Text.literal("(empty)"),
                    x, lineY, 0xFF888888, false);
            return;
        }

        int shown = Math.min(items.size(), MAX_ITEMS_SHOWN);
        for (int i = 0; i < shown; i++) {
            String item = items.get(i);
            // Truncate long item names
            if (item.length() > 30) {
                item = item.substring(0, 27) + "...";
            }
            context.drawText(client.textRenderer, Text.literal("\u2022 " + item),
                    x, lineY, ITEM_COLOR, false);
            lineY += LINE_HEIGHT;
        }

        if (items.size() > MAX_ITEMS_SHOWN) {
            int remaining = items.size() - MAX_ITEMS_SHOWN;
            context.drawText(client.textRenderer, Text.literal("  +" + remaining + " more"),
                    x, lineY, LABEL_COLOR, false);
        }
    }

    /**
     * Parses the inventory summary string into individual item entries.
     */
    static List<String> parseInventoryItems(String summary) {
        List<String> items = new ArrayList<>();
        if (summary == null || summary.isBlank()) {
            return items;
        }
        // Summary may be comma-separated or line-separated
        String[] parts = summary.split("[,\n;|]");
        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                items.add(trimmed);
            }
        }
        return items;
    }
}
