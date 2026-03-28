package dev.aicompanion.mod.client;

import dev.aicompanion.mod.task.status.CompanionStatusData;
import dev.aicompanion.mod.task.status.CompanionStatusData.CompanionStatusPayload;
import dev.aicompanion.mod.task.status.CompanionStatusData.HudData;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import dev.aicompanion.mod.AiCompanionMod;

import java.util.Optional;

public final class CompanionStatusHudRenderer {
    private CompanionStatusHudRenderer() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(CompanionStatusPayload.ID, (payload, context) ->
            context.client().execute(() -> CompanionStatusData.acceptClientPayload(payload))
        );
        ClientTickEvents.END_CLIENT_TICK.register(client -> CompanionStatusData.incrementClientTick());
        HudRenderCallback.EVENT.register((drawContext, tickDelta) -> renderHud(drawContext));
    }

    private static void renderHud(DrawContext drawContext) {
        try {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client == null || client.player == null || client.world == null) {
                return;
            }
            Optional<HudData> focused = ClientProfileState.focusedHudData();
            if (focused.isEmpty()) {
                return;
            }
            HudData data = focused.get();
            int x = 12;
            int y = 12;
            drawContext.fill(x - 4, y - 4, x + 196, y + 62, 0x88000000);
            drawContext.drawText(client.textRenderer, Text.literal(data.name()), x, y, 0xFFFFAA00, true);
            drawContext.drawText(client.textRenderer, Text.literal("hp " + (int) Math.round(data.healthPercent() * 100.0D) + "%"), x, y + 10, 0xFFFFFFFF, false);
            drawContext.drawText(client.textRenderer, Text.literal(data.emotion() + " / " + data.task()), x, y + 20, 0xFFFFFFFF, false);
            drawContext.drawText(
                client.textRenderer,
                Text.literal(data.socialStyle() + " / " + data.talkativeness() + " / " + data.aggression() + " / " + data.autonomy()),
                x,
                y + 30,
                0xFFBBBBBB,
                false
            );
            drawContext.drawText(client.textRenderer, Text.literal(ClientProfileState.compactRuntime(data.runtimeSummary())), x, y + 40, 0xFFD9E2F1, false);
            drawContext.drawText(client.textRenderer, Text.literal(ClientProfileState.compactInventory(data.inventorySummary())), x, y + 50, 0xFFB9D6A8, false);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("HUD render error suppressed", e);
        }
    }
}
