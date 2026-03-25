package dev.aicompanion.mod.client;

import dev.aicompanion.mod.network.CompanionHudPayload;
import dev.aicompanion.mod.skill.HudData;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.Map;

/**
 * Client-side developer HUD overlay for companion runtime diagnostics.
 * <p>
 * Receives {@link CompanionHudPayload} from the server every 5 ticks and
 * renders real-time state in the top-left corner with monospace-style formatting.
 * <p>
 * Toggle with F8 keybind.
 * <p>
 * Displays six lines:
 * <ul>
 *   <li>[SKILL] current skill, progress, elapsed/timeout</li>
 *   <li>[NAV]   destination, path distance, stuck state</li>
 *   <li>[PLAN]  planner status, latency, last failure/replan</li>
 *   <li>[SAFE]  safety rejection, throttle status</li>
 *   <li>[INV]   free slots, reserved slots</li>
 *   <li>[PERF]  tick duration, average tick duration</li>
 * </ul>
 */
public final class CompanionDevHud {

    private static volatile HudData latestData;
    private static boolean visible;

    private static final KeyBinding TOGGLE_KEY = KeyBindingHelper.registerKeyBinding(
        new KeyBinding(
            "key.ai-companion.dev_hud_toggle",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_F8,
            "category.ai-companion"
        )
    );

    private CompanionDevHud() {}

    /**
     * Registers client-side networking receiver, keybind handler, and HUD render callback.
     * Called from AiCompanionModClient.onInitializeClient().
     */
    public static void register() {
        // Receive HUD data packets from server
        ClientPlayNetworking.registerGlobalReceiver(CompanionHudPayload.ID, (payload, context) ->
            context.client().execute(() -> latestData = payload.toHudData())
        );

        // Keybind toggle
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (TOGGLE_KEY.wasPressed()) {
                visible = !visible;
            }
        });

        // HUD render callback
        HudRenderCallback.EVENT.register((drawContext, tickDelta) -> {
            if (visible) {
                renderDevHud(drawContext);
            }
        });
    }

    /**
     * Returns true if the developer HUD is currently visible.
     */
    public static boolean isVisible() {
        return visible;
    }

    /**
     * Sets visibility of the developer HUD.
     */
    public static void setVisible(boolean show) {
        visible = show;
    }

    // ── Rendering ───────────────────────────────────────────────────────────

    private static void renderDevHud(DrawContext drawContext) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null) {
            return;
        }

        HudData data = latestData;
        if (data == null) {
            data = HudData.empty();
        }

        int x = 4;
        int y = 4;
        int lineHeight = 10;
        int bgColor = 0xAA000000;
        int headerColor = 0xFF00CCFF;
        int valueColor = 0xFFCCCCCC;
        int warnColor = 0xFFFFAA00;
        int errorColor = 0xFFFF4444;

        // Background panel
        int panelWidth = 300;
        int panelHeight = 6 * lineHeight + 16;
        drawContext.fill(x - 2, y - 2, x + panelWidth, y + panelHeight, bgColor);

        // Header
        drawContext.drawText(client.textRenderer,
            Text.literal("== COMPANION DEV HUD =="),
            x, y, headerColor, true);
        y += lineHeight + 2;

        // [SKILL] line
        String progressStr = data.skillProgress() >= 0
            ? String.format("%.0f%%", data.skillProgress() * 100)
            : "N/A";
        String skillLine = String.format("[SKILL] %s  %s  %d/%d ticks",
            data.currentSkill(),
            progressStr,
            data.skillElapsedTicks(),
            data.skillTimeoutTicks());
        drawContext.drawText(client.textRenderer,
            Text.literal(skillLine), x, y, valueColor, false);
        y += lineHeight;

        // [NAV] line
        String navLine = String.format("[NAV]   dest=%s  dist=%.1f  stuck=%d (%s)",
            data.destination().isEmpty() ? "none" : data.destination(),
            data.pathDistance(),
            data.stuckTicks(),
            data.stuckPhase());
        drawContext.drawText(client.textRenderer,
            Text.literal(navLine), x, y,
            data.stuckTicks() > 100 ? warnColor : valueColor, false);
        y += lineHeight;

        // [PLAN] line
        String planLine = String.format("[PLAN]  %s  lat=%dms  fail=%s  replan=%s",
            data.plannerInFlight() ? "IN_FLIGHT" : "IDLE",
            data.plannerLatencyMs(),
            data.lastFailureCode(),
            data.lastReplanReason());
        drawContext.drawText(client.textRenderer,
            Text.literal(planLine), x, y,
            data.plannerInFlight() ? warnColor : valueColor, false);
        y += lineHeight;

        // [SAFE] line
        String safeLine = String.format("[SAFE]  reject=%s  throttle=%s",
            data.lastSafetyRejection(),
            data.throttled() ? "YES" : "no");
        drawContext.drawText(client.textRenderer,
            Text.literal(safeLine), x, y,
            data.throttled() ? errorColor : valueColor, false);
        y += lineHeight;

        // [INV] line
        String invLine = String.format("[INV]   free=%d  reserved=%d",
            data.freeSlots(), data.reservedSlots());
        drawContext.drawText(client.textRenderer,
            Text.literal(invLine), x, y, valueColor, false);
        y += lineHeight;

        // [PERF] line
        String perfLine = String.format("[PERF]  tick=%.2fms  avg=%.2fms",
            data.tickDurationMs(), data.avgTickDurationMs());
        int perfColor = data.tickDurationMs() > 2.0f ? errorColor
            : data.tickDurationMs() > 1.0f ? warnColor
            : valueColor;
        drawContext.drawText(client.textRenderer,
            Text.literal(perfLine), x, y, perfColor, false);

        // Lane occupancy as a small sub-line if present
        Map<String, String> lanes = data.laneOccupancy();
        if (!lanes.isEmpty()) {
            y += lineHeight;
            StringBuilder laneStr = new StringBuilder("[LANE]  ");
            for (Map.Entry<String, String> entry : lanes.entrySet()) {
                laneStr.append(entry.getKey()).append("=").append(entry.getValue()).append(" ");
            }
            drawContext.drawText(client.textRenderer,
                Text.literal(laneStr.toString().trim()), x, y, 0xFF88AACC, false);
        }
    }
}
