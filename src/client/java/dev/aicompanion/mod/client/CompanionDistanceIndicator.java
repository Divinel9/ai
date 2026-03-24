package dev.aicompanion.mod.client;

import dev.aicompanion.mod.task.status.CompanionStatusData.HudData;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;

import java.util.Optional;

/**
 * Shows distance to the companion on the HUD.
 * Displays a directional arrow when the companion is off-screen, distance in blocks,
 * and a warning when the companion is too far away.
 */
public final class CompanionDistanceIndicator {

    private static final int NORMAL_COLOR = 0xFFCCCCCC;
    private static final int WARNING_COLOR = 0xFFFF5555;
    private static final int FAR_COLOR = 0xFFFFAA00;
    private static final double WARNING_DISTANCE = 64.0;
    private static final double FAR_DISTANCE = 32.0;

    /** Directional arrows: N, NE, E, SE, S, SW, W, NW */
    private static final String[] ARROWS = {
            "\u2191", "\u2197", "\u2192", "\u2198",
            "\u2193", "\u2199", "\u2190", "\u2196"
    };

    private CompanionDistanceIndicator() {
    }

    /**
     * Renders the distance indicator at the given position.
     */
    public static void render(DrawContext context, int x, int y) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || client.world == null) {
            return;
        }

        Optional<HudData> focused = ClientProfileState.focusedHudData();
        if (focused.isEmpty()) {
            return;
        }
        HudData data = focused.get();

        // Try to find the companion entity in the client world by name
        Entity companionEntity = findCompanionEntity(client, data.name());
        if (companionEntity == null) {
            context.drawText(client.textRenderer, Text.literal("? --m"),
                    x, y, 0xFF666666, false);
            return;
        }

        double distance = client.player.distanceTo(companionEntity);
        int distInt = (int) Math.round(distance);

        // Choose color based on distance
        int color;
        if (distance >= WARNING_DISTANCE) {
            color = WARNING_COLOR;
        } else if (distance >= FAR_DISTANCE) {
            color = FAR_COLOR;
        } else {
            color = NORMAL_COLOR;
        }

        // Calculate direction arrow
        double dx = companionEntity.getX() - client.player.getX();
        double dz = companionEntity.getZ() - client.player.getZ();
        String arrow = getDirectionArrow(dx, dz);

        // Render
        String text = arrow + " " + distInt + "m";
        context.drawText(client.textRenderer, Text.literal(text), x, y, color, true);

        // Warning text when too far
        if (distance >= WARNING_DISTANCE) {
            context.drawText(client.textRenderer, Text.literal("Too far!"),
                    x, y + 12, WARNING_COLOR, true);
        }
    }

    /**
     * Finds the companion entity in the client world by matching name.
     */
    private static Entity findCompanionEntity(MinecraftClient client, String name) {
        if (client.world == null || name == null) {
            return null;
        }
        for (Entity entity : client.world.getEntities()) {
            if (entity.hasCustomName()) {
                String entityName = entity.getCustomName() != null
                        ? entity.getCustomName().getString() : "";
                if (name.equals(entityName)) {
                    return entity;
                }
            }
        }
        return null;
    }

    /**
     * Returns a directional arrow string based on the dx/dz offset.
     */
    static String getDirectionArrow(double dx, double dz) {
        double angle = Math.atan2(dx, -dz); // North = -Z
        double degrees = Math.toDegrees(angle);
        if (degrees < 0) {
            degrees += 360;
        }
        int index = (int) ((degrees + 22.5) / 45.0) % 8;
        return ARROWS[index];
    }
}
