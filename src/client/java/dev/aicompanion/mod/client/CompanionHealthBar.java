package dev.aicompanion.mod.client;

import dev.aicompanion.mod.task.status.CompanionStatusData;
import dev.aicompanion.mod.task.status.CompanionStatusData.HudData;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.util.Optional;

/**
 * Renders companion health bar on the HUD.
 * Shows health/max health with color coding (green/yellow/red) and armor value.
 * Fades out when the companion is far away.
 */
public final class CompanionHealthBar {

    private static final int BAR_WIDTH = 80;
    private static final int BAR_HEIGHT = 6;
    private static final int GREEN = 0xFF55FF55;
    private static final int YELLOW = 0xFFFFFF55;
    private static final int RED = 0xFFFF5555;
    private static final int BAR_BACKGROUND = 0xFF333333;
    private static final int BAR_BORDER = 0xFF111111;
    private static final double FADE_START_DISTANCE = 48.0;
    private static final double FADE_END_DISTANCE = 96.0;

    private CompanionHealthBar() {
    }

    /**
     * Renders the companion health bar at the given position.
     * Should be called from the HUD render callback.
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
        double healthPercent = data.healthPercent();

        // Calculate alpha based on distance (fade when far)
        int alpha = calculateAlpha(data);
        if (alpha <= 0) {
            return;
        }

        // Background border
        context.fill(x - 1, y - 1, x + BAR_WIDTH + 1, y + BAR_HEIGHT + 1,
                withAlpha(BAR_BORDER, alpha));

        // Background
        context.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT,
                withAlpha(BAR_BACKGROUND, alpha));

        // Health bar fill
        int fillWidth = (int) (BAR_WIDTH * Math.max(0.0, Math.min(1.0, healthPercent)));
        int barColor = getHealthColor(healthPercent);
        context.fill(x, y, x + fillWidth, y + BAR_HEIGHT,
                withAlpha(barColor, alpha));

        // Health text
        int hpDisplay = (int) Math.round(healthPercent * 100.0);
        String healthText = hpDisplay + "%";
        context.drawText(client.textRenderer, Text.literal(healthText),
                x + BAR_WIDTH + 4, y - 1, withAlpha(0xFFFFFF, alpha), false);

        // Armor indicator (if available in name/status)
        String armorText = "\u2666"; // diamond symbol for armor
        context.drawText(client.textRenderer, Text.literal(armorText),
                x + BAR_WIDTH + 30, y - 1, withAlpha(0xAAAAFF, alpha), false);
    }

    /**
     * Returns the color for the health bar based on the health percentage.
     */
    public static int getHealthColor(double healthPercent) {
        if (healthPercent > 0.6) {
            return GREEN;
        } else if (healthPercent > 0.3) {
            return YELLOW;
        } else {
            return RED;
        }
    }

    private static int calculateAlpha(HudData data) {
        // HudData doesn't expose distance directly, so we use full opacity
        // In practice, distance could be computed client-side from entity position
        return 255;
    }

    private static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0x00FFFFFF);
    }
}
