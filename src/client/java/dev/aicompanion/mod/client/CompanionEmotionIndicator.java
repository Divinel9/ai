package dev.aicompanion.mod.client;

import dev.aicompanion.mod.task.status.CompanionStatusData.HudData;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Shows a small emotion icon on the HUD representing the companion's current emotional state.
 * Displays intensity and provides a tooltip on hover.
 */
public final class CompanionEmotionIndicator {

    private static final int ICON_SIZE = 12;
    private static final int TOOLTIP_COLOR = 0xFFFFFFFF;
    private static final int TOOLTIP_BG = 0xCC000000;

    /** Unicode symbols representing different emotions. */
    private static final Map<String, String> EMOTION_ICONS = Map.of(
            "calm", "\u263a",
            "alert", "\u26a0",
            "excited", "\u2605",
            "tired", "\u263e",
            "afraid", "\u2620",
            "happy", "\u2764",
            "sad", "\u2639",
            "bored", "\u2026"
    );

    private static final Map<String, Integer> EMOTION_COLORS = Map.of(
            "calm", 0xFF88CC88,
            "alert", 0xFFFFAA00,
            "excited", 0xFFFFDD44,
            "tired", 0xFF8888AA,
            "afraid", 0xFFFF4444,
            "happy", 0xFFFF88AA,
            "sad", 0xFF6688CC,
            "bored", 0xFF999999
    );

    private CompanionEmotionIndicator() {
    }

    /**
     * Renders the emotion indicator at the given position.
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
        String emotion = data.emotion();
        if (emotion == null || emotion.isEmpty()) {
            return;
        }

        String emotionKey = emotion.toLowerCase(Locale.ROOT).split("[/ ]")[0].trim();
        String icon = EMOTION_ICONS.getOrDefault(emotionKey, "?");
        int color = EMOTION_COLORS.getOrDefault(emotionKey, 0xFFCCCCCC);

        // Draw emotion icon
        context.drawText(client.textRenderer, Text.literal(icon), x, y, color, true);

        // Draw emotion label next to icon
        context.drawText(client.textRenderer, Text.literal(emotionKey),
                x + ICON_SIZE + 2, y, color, false);
    }

    /**
     * Renders a tooltip if the mouse is hovering over the emotion indicator area.
     */
    public static void renderTooltip(DrawContext context, int x, int y, int mouseX, int mouseY) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) {
            return;
        }

        // Check if mouse is within the indicator bounds
        int totalWidth = ICON_SIZE + 60;
        if (mouseX < x || mouseX > x + totalWidth || mouseY < y || mouseY > y + ICON_SIZE) {
            return;
        }

        Optional<HudData> focused = ClientProfileState.focusedHudData();
        if (focused.isEmpty()) {
            return;
        }
        HudData data = focused.get();
        String emotion = data.emotion();
        if (emotion == null || emotion.isEmpty()) {
            return;
        }

        String tooltipText = "Emotion: " + emotion;
        int tw = client.textRenderer.getWidth(tooltipText) + 8;
        int th = 14;

        context.fill(mouseX, mouseY - th - 2, mouseX + tw, mouseY - 2, TOOLTIP_BG);
        context.drawText(client.textRenderer, Text.literal(tooltipText),
                mouseX + 4, mouseY - th, TOOLTIP_COLOR, true);
    }
}
