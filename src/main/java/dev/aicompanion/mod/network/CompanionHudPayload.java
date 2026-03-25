package dev.aicompanion.mod.network;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.skill.HudData;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;

/**
 * Server-to-client custom payload carrying developer HUD data for a single companion.
 * Sent every 5 ticks to the companion's owner player.
 */
public record CompanionHudPayload(
    int companionEntityId,
    String currentSkill,
    String skillSubstate,
    float skillProgress,
    int skillElapsedTicks,
    int skillTimeoutTicks,
    String laneOccupancyJson,
    String destination,
    float pathDistance,
    int stuckTicks,
    String stuckPhase,
    int plannerLatencyMs,
    boolean plannerInFlight,
    String lastFailureCode,
    String lastReplanReason,
    String lastSafetyRejection,
    boolean throttled,
    int freeSlots,
    int reservedSlots,
    float tickDurationMs,
    float avgTickDurationMs
) implements CustomPayload {

    public static final Id<CompanionHudPayload> ID =
        new Id<>(Identifier.of(AiCompanionMod.MOD_ID, "companion_hud_s2c"));

    public static final PacketCodec<RegistryByteBuf, CompanionHudPayload> CODEC =
        new PacketCodec<>() {
            @Override
            public void encode(RegistryByteBuf buf, CompanionHudPayload payload) {
                buf.writeVarInt(payload.companionEntityId);
                buf.writeString(payload.currentSkill, 256);
                buf.writeString(payload.skillSubstate, 256);
                buf.writeFloat(payload.skillProgress);
                buf.writeVarInt(payload.skillElapsedTicks);
                buf.writeVarInt(payload.skillTimeoutTicks);
                buf.writeString(payload.laneOccupancyJson, 1024);
                buf.writeString(payload.destination, 256);
                buf.writeFloat(payload.pathDistance);
                buf.writeVarInt(payload.stuckTicks);
                buf.writeString(payload.stuckPhase, 64);
                buf.writeVarInt(payload.plannerLatencyMs);
                buf.writeBoolean(payload.plannerInFlight);
                buf.writeString(payload.lastFailureCode, 128);
                buf.writeString(payload.lastReplanReason, 128);
                buf.writeString(payload.lastSafetyRejection, 128);
                buf.writeBoolean(payload.throttled);
                buf.writeVarInt(payload.freeSlots);
                buf.writeVarInt(payload.reservedSlots);
                buf.writeFloat(payload.tickDurationMs);
                buf.writeFloat(payload.avgTickDurationMs);
            }

            @Override
            public CompanionHudPayload decode(RegistryByteBuf buf) {
                return new CompanionHudPayload(
                    buf.readVarInt(),
                    buf.readString(256),
                    buf.readString(256),
                    buf.readFloat(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readString(1024),
                    buf.readString(256),
                    buf.readFloat(),
                    buf.readVarInt(),
                    buf.readString(64),
                    buf.readVarInt(),
                    buf.readBoolean(),
                    buf.readString(128),
                    buf.readString(128),
                    buf.readString(128),
                    buf.readBoolean(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readFloat(),
                    buf.readFloat()
                );
            }
        };

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    /**
     * Converts a HudData snapshot + entity ID into a network payload.
     */
    public static CompanionHudPayload fromHudData(int entityId, HudData data) {
        StringBuilder lanes = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, String> entry : data.laneOccupancy().entrySet()) {
            if (!first) lanes.append(",");
            lanes.append("\"").append(entry.getKey()).append("\":\"").append(entry.getValue()).append("\"");
            first = false;
        }
        lanes.append("}");

        return new CompanionHudPayload(
            entityId,
            data.currentSkill(),
            data.skillSubstate(),
            data.skillProgress(),
            data.skillElapsedTicks(),
            data.skillTimeoutTicks(),
            lanes.toString(),
            data.destination(),
            (float) data.pathDistance(),
            data.stuckTicks(),
            data.stuckPhase(),
            data.plannerLatencyMs(),
            data.plannerInFlight(),
            data.lastFailureCode(),
            data.lastReplanReason(),
            data.lastSafetyRejection(),
            data.throttled(),
            data.freeSlots(),
            data.reservedSlots(),
            data.tickDurationMs(),
            data.avgTickDurationMs()
        );
    }

    /**
     * Converts this payload back into a HudData record on the client side.
     */
    public HudData toHudData() {
        Map<String, String> lanes = parseLaneJson(laneOccupancyJson);
        return new HudData(
            currentSkill, skillSubstate, skillProgress, skillElapsedTicks, skillTimeoutTicks,
            lanes,
            destination, pathDistance, stuckTicks, stuckPhase,
            plannerLatencyMs, plannerInFlight, lastFailureCode, lastReplanReason,
            lastSafetyRejection, throttled,
            freeSlots, reservedSlots,
            tickDurationMs, avgTickDurationMs
        );
    }

    private static Map<String, String> parseLaneJson(String json) {
        Map<String, String> result = new HashMap<>();
        if (json == null || json.length() <= 2) {
            return result;
        }
        // Simple key-value parser for {"key":"value",...} format
        String inner = json.substring(1, json.length() - 1);
        if (inner.isBlank()) {
            return result;
        }
        String[] pairs = inner.split(",");
        for (String pair : pairs) {
            String[] kv = pair.split(":", 2);
            if (kv.length == 2) {
                String key = kv[0].replace("\"", "").trim();
                String value = kv[1].replace("\"", "").trim();
                if (!key.isEmpty()) {
                    result.put(key, value);
                }
            }
        }
        return result;
    }
}
