package dev.aicompanion.mod.client;

import dev.aicompanion.mod.task.status.CompanionStatusData.HudData;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.util.Optional;

/**
 * Shows the companion's current task on the HUD, including name, progress, and time estimate.
 */
public final class CompanionTaskDisplay {

    private static final int TASK_LABEL_COLOR = 0xFFFFAA00;
    private static final int TASK_TEXT_COLOR = 0xFFE0E0E0;
    private static final int PROGRESS_BG = 0xFF333333;
    private static final int PROGRESS_FILL = 0xFF44AAFF;
    private static final int PROGRESS_BAR_WIDTH = 80;
    private static final int PROGRESS_BAR_HEIGHT = 4;

    private CompanionTaskDisplay() {
    }

    /**
     * Renders the current task display at the given position.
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
        String task = data.task();
        if (task == null || task.isEmpty() || "IDLE".equalsIgnoreCase(task) || "NONE".equalsIgnoreCase(task)) {
            // Show idle status
            context.drawText(client.textRenderer, Text.literal("Task: Idle"),
                    x, y, 0xFF888888, false);
            return;
        }

        // Task label
        context.drawText(client.textRenderer, Text.literal("Task:"),
                x, y, TASK_LABEL_COLOR, false);

        // Task name (truncate if too long)
        String displayTask = task.length() > 25 ? task.substring(0, 22) + "..." : task;
        context.drawText(client.textRenderer, Text.literal(displayTask),
                x + 30, y, TASK_TEXT_COLOR, false);

        // Progress bar (extracted from runtime summary if available)
        String runtime = data.runtimeSummary();
        double progress = extractProgress(runtime);
        if (progress >= 0.0) {
            int barY = y + 12;
            context.fill(x, barY, x + PROGRESS_BAR_WIDTH, barY + PROGRESS_BAR_HEIGHT, PROGRESS_BG);
            int fillW = (int) (PROGRESS_BAR_WIDTH * Math.max(0.0, Math.min(1.0, progress)));
            context.fill(x, barY, x + fillW, barY + PROGRESS_BAR_HEIGHT, PROGRESS_FILL);

            String pctText = (int) (progress * 100) + "%";
            context.drawText(client.textRenderer, Text.literal(pctText),
                    x + PROGRESS_BAR_WIDTH + 4, barY - 2, TASK_TEXT_COLOR, false);
        }
    }

    /**
     * Attempts to extract a progress value (0.0 to 1.0) from the runtime summary string.
     * Returns -1.0 if no progress information is found.
     */
    static double extractProgress(String runtimeSummary) {
        if (runtimeSummary == null || runtimeSummary.isEmpty()) {
            return -1.0;
        }
        // Look for patterns like "50%" or "3/5"
        try {
            int pctIdx = runtimeSummary.indexOf('%');
            if (pctIdx > 0) {
                int start = pctIdx - 1;
                while (start > 0 && (Character.isDigit(runtimeSummary.charAt(start - 1)) || runtimeSummary.charAt(start - 1) == '.')) {
                    start--;
                }
                String numStr = runtimeSummary.substring(start, pctIdx).trim();
                if (!numStr.isEmpty()) {
                    return Double.parseDouble(numStr) / 100.0;
                }
            }
            int slashIdx = runtimeSummary.indexOf('/');
            if (slashIdx > 0 && slashIdx < runtimeSummary.length() - 1) {
                int numStart = slashIdx - 1;
                while (numStart > 0 && Character.isDigit(runtimeSummary.charAt(numStart - 1))) {
                    numStart--;
                }
                int denomEnd = slashIdx + 1;
                while (denomEnd < runtimeSummary.length() && Character.isDigit(runtimeSummary.charAt(denomEnd))) {
                    denomEnd++;
                }
                String num = runtimeSummary.substring(numStart, slashIdx).trim();
                String denom = runtimeSummary.substring(slashIdx + 1, denomEnd).trim();
                if (!num.isEmpty() && !denom.isEmpty()) {
                    double d = Double.parseDouble(denom);
                    if (d > 0) {
                        return Double.parseDouble(num) / d;
                    }
                }
            }
        } catch (NumberFormatException ignored) {
            // Not parsable
        }
        return -1.0;
    }
}
