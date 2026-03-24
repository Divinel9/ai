package dev.aicompanion.mod.task.status;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.behavior.AggressionLevel;
import dev.aicompanion.mod.behavior.AutonomyLevel;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.behavior.Talkativeness;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class CompanionStatusData {
    private static final int HEALTH_UPDATE_INTERVAL = 10;
    private static final int NAMETAG_UPDATE_INTERVAL = 20;
    private static final int STATUS_TICK_INTERVAL = 10;
    private static final int CACHE_EXPIRE_TICKS = 200;
    private static final String PACKET_ID = "companion_status";
    private static long clientTickCounter;

    public static void incrementClientTick() {
        clientTickCounter++;
    }

    private UUID companionId;
    private String baseName = "";
    private double healthPercent = 1.0D;
    private String currentEmotion = EmotionState.CALM.name().toLowerCase(Locale.ROOT);
    private String currentTask = "idle";
    private String socialStyle = "adaptive";
    private String talkativeness = Talkativeness.MEDIUM.name().toLowerCase(Locale.ROOT);
    private String aggression = AggressionLevel.DEFENSIVE.name().toLowerCase(Locale.ROOT);
    private String autonomy = AutonomyLevel.BALANCED.name().toLowerCase(Locale.ROOT);
    private String inventorySummary = "companion_inventory_summary:items=empty:empty=36:food=0:durability=0";
    private String runtimeSummary = "status:idle";
    private boolean dirty = true;
    private double lastSentHealthPercent = -1.0D;
    private String lastSentEmotion = "";
    private String lastSentTask = "";
    private String lastSentSocialStyle = "";
    private String lastSentTalkativeness = "";
    private String lastSentAggression = "";
    private String lastSentAutonomy = "";
    private String lastSentInventorySummary = "";
    private String lastSentRuntimeSummary = "";
    private long lastHealthTick = Long.MIN_VALUE;
    private long lastNametagTick = Long.MIN_VALUE;
    private long lastTick = Long.MIN_VALUE;

    public void tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        this.companionId = companion.getUuid();
        long tick = companion.getWorld().getTime();
        if (this.baseName.isBlank() && companion.hasCustomName()) {
            this.baseName = stripStatusSuffix(companion.getCustomName().getString());
        }
        if (this.baseName.isBlank()) {
            this.baseName = stripStatusSuffix(companion.getDisplayName().getString());
        }
        if (this.lastTick != Long.MIN_VALUE && tick - this.lastTick < STATUS_TICK_INTERVAL) {
            return;
        }
        this.lastTick = tick;
        updateHealth(companion, tick);
        updateEmotion(companion);
        updateTask(companion);
        this.socialStyle = companion.getBehaviorSettings().getSocialStyle().name().toLowerCase(Locale.ROOT);
        this.talkativeness = companion.getBehaviorSettings().getTalkativeness().name().toLowerCase(Locale.ROOT);
        this.aggression = companion.getBehaviorSettings().getAggression().name().toLowerCase(Locale.ROOT);
        this.autonomy = companion.getBehaviorSettings().getAutonomy().name().toLowerCase(Locale.ROOT);
        this.inventorySummary = companion.getCompanionInventory().getInventorySummary();
        this.runtimeSummary = resolveRuntimeSummary(companion);
        this.dirty = hasChanged();
        if (tick - this.lastNametagTick >= NAMETAG_UPDATE_INTERVAL) {
            updateNametag(companion);
            this.lastNametagTick = tick;
        }
        if (this.dirty) {
            sendToClient(companion.getOwnerPlayer());
        }
    }

    public void updateHealth(CompanionEntity companion, long tick) {
        if (companion == null || tick - this.lastHealthTick < HEALTH_UPDATE_INTERVAL) {
            return;
        }
        double maxHealth = Math.max(1.0D, companion.getMaxHealth());
        this.healthPercent = Math.max(0.0D, Math.min(1.0D, companion.getHealth() / maxHealth));
        this.lastHealthTick = tick;
    }

    public void updateEmotion(CompanionEntity companion) {
        if (companion == null) {
            return;
        }
        this.currentEmotion = companion.getEmotionController().getCurrent().name().toLowerCase(Locale.ROOT);
    }

    public void updateTask(CompanionEntity companion) {
        if (companion == null) {
            return;
        }
        String summary = companion.getBehaviorSettings().getLastWorkCycleSummary();
        CompanionDirective directive = companion.getBehaviorSettings().getCurrentDirective();
        this.currentTask = resolveTaskName(summary, directive);
    }

    public void updateNametag(CompanionEntity companion) {
        if (companion == null) {
            return;
        }
        String resolvedBase = this.baseName.isBlank() ? stripStatusSuffix(companion.getDisplayName().getString()) : this.baseName;
        companion.setCustomName(Text.literal(resolvedBase + " " + getActionIcon(this.currentTask)));
        companion.setCustomNameVisible(true);
    }

    public String getActionIcon(String taskName) {
        String normalized = taskName == null ? "idle" : taskName.toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "mining" -> "[mine]";
            case "combat" -> "[combat]";
            case "building" -> "[build]";
            case "farming" -> "[farm]";
            case "trading" -> "[trade]";
            case "exploring" -> "[explore]";
            case "recovering" -> "[recover]";
            default -> "[idle]";
        };
    }

    public boolean hasChanged() {
        return Math.abs(this.healthPercent - this.lastSentHealthPercent) > 0.009D
            || !this.currentEmotion.equals(this.lastSentEmotion)
            || !this.currentTask.equals(this.lastSentTask)
            || !this.socialStyle.equals(this.lastSentSocialStyle)
            || !this.talkativeness.equals(this.lastSentTalkativeness)
            || !this.aggression.equals(this.lastSentAggression)
            || !this.autonomy.equals(this.lastSentAutonomy)
            || !this.inventorySummary.equals(this.lastSentInventorySummary)
            || !this.runtimeSummary.equals(this.lastSentRuntimeSummary)
            || this.dirty;
    }

    public void sendToClient(ServerPlayerEntity player) {
        if (player == null || this.companionId == null) {
            return;
        }
        ServerPlayNetworking.send(player, new CompanionStatusPayload(
            this.companionId.toString(),
            this.baseName,
            this.healthPercent,
            this.currentEmotion,
            this.currentTask,
            this.socialStyle,
            this.talkativeness,
            this.aggression,
            this.autonomy,
            this.inventorySummary,
            this.runtimeSummary
        ));
        this.lastSentHealthPercent = this.healthPercent;
        this.lastSentEmotion = this.currentEmotion;
        this.lastSentTask = this.currentTask;
        this.lastSentSocialStyle = this.socialStyle;
        this.lastSentTalkativeness = this.talkativeness;
        this.lastSentAggression = this.aggression;
        this.lastSentAutonomy = this.autonomy;
        this.lastSentInventorySummary = this.inventorySummary;
        this.lastSentRuntimeSummary = this.runtimeSummary;
        this.dirty = false;
    }

    public String getDebugInfo() {
        return "companion_status:id=" + (this.companionId == null ? "none" : this.companionId)
            + ":hp=" + String.format(Locale.ROOT, "%.2f", this.healthPercent)
            + ":emotion=" + this.currentEmotion
            + ":task=" + this.currentTask
            + ":style=" + this.socialStyle
            + ":talk=" + this.talkativeness
            + ":aggression=" + this.aggression
            + ":autonomy=" + this.autonomy
            + ":inventory=" + this.inventorySummary
            + ":runtime=" + this.runtimeSummary;
    }

    public double healthPercent() {
        return this.healthPercent;
    }

    public String currentEmotion() {
        return this.currentEmotion;
    }

    public String currentTask() {
        return this.currentTask;
    }

    public String socialStyle() {
        return this.socialStyle;
    }

    public void forceDirty() {
        this.dirty = true;
    }

    public static void registerCommonNetworking() {
        PayloadTypeRegistry.playS2C().register(CompanionStatusPayload.ID, CompanionStatusPayload.CODEC);
    }

    public static Optional<HudData> getHudData(UUID companionId) {
        return ClientCompanionStatusCache.get(companionId);
    }

    public static void acceptClientPayload(CompanionStatusPayload payload) {
        ClientCompanionStatusCache.update(payload);
    }

    public static Map<UUID, HudData> snapshotHudData() {
        return ClientCompanionStatusCache.snapshot();
    }

    private static String resolveTaskName(String summary, CompanionDirective directive) {
        String normalizedSummary = summary == null ? "" : summary.toLowerCase(Locale.ROOT);
        if (normalizedSummary.startsWith("combat:")) {
            return "combat";
        }
        if (normalizedSummary.startsWith("dig:") || normalizedSummary.startsWith("mine:")) {
            return "mining";
        }
        if (normalizedSummary.startsWith("build:")) {
            return "building";
        }
        if (normalizedSummary.startsWith("farm:") || normalizedSummary.startsWith("animal:")) {
            return "farming";
        }
        if (normalizedSummary.startsWith("trade:")) {
            return "trading";
        }
        if (normalizedSummary.startsWith("explore:") || normalizedSummary.startsWith("lead:") || normalizedSummary.startsWith("discovery:")) {
            return "exploring";
        }
        if (normalizedSummary.startsWith("survival:") || normalizedSummary.startsWith("utility:") || normalizedSummary.startsWith("recover")) {
            return "recovering";
        }
        if (directive == null) {
            return "idle";
        }
        return switch (directive) {
            case BUILD_STRUCTURE -> "building";
            case GATHER_RESOURCE -> "mining";
            case FARMING_ASSIST, ANIMALS_ASSIST -> "farming";
            case TRADE_ASSIST -> "trading";
            case EXPLORE_AREA, LEAD_WAY -> "exploring";
            case COMBAT_SUPPORT, GUARD_AREA, PATROL_AREA -> "combat";
            default -> "idle";
        };
    }

    private static String stripStatusSuffix(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        int index = value.indexOf(" [");
        return index > 0 ? value.substring(0, index) : value;
    }

    private static String resolveRuntimeSummary(CompanionEntity companion) {
        if (companion == null) {
            return "status:idle";
        }
        String summary = companion.getBehaviorSettings().getLastWorkCycleSummary();
        if (summary != null && !summary.isBlank()) {
            return summary;
        }
        CompanionDirective directive = companion.getBehaviorSettings().getCurrentDirective();
        if (directive != null) {
            return "directive:" + directive.name().toLowerCase(Locale.ROOT);
        }
        return "status:idle";
    }

    public record CompanionStatusPayload(
        String companionUuid,
        String displayName,
        double healthPercent,
        String currentEmotion,
        String currentTask,
        String socialStyle,
        String talkativeness,
        String aggression,
        String autonomy,
        String inventorySummary,
        String runtimeSummary
    ) implements CustomPayload {
        public static final Id<CompanionStatusPayload> ID = new Id<>(Identifier.of(AiCompanionMod.MOD_ID, PACKET_ID));
        public static final PacketCodec<RegistryByteBuf, CompanionStatusPayload> CODEC = PacketCodec.ofStatic(
            (buf, payload) -> {
                PacketCodecs.string(64).encode(buf, payload.companionUuid);
                PacketCodecs.string(128).encode(buf, payload.displayName);
                buf.writeDouble(payload.healthPercent);
                PacketCodecs.string(64).encode(buf, payload.currentEmotion);
                PacketCodecs.string(64).encode(buf, payload.currentTask);
                PacketCodecs.string(64).encode(buf, payload.socialStyle);
                PacketCodecs.string(32).encode(buf, payload.talkativeness);
                PacketCodecs.string(32).encode(buf, payload.aggression);
                PacketCodecs.string(32).encode(buf, payload.autonomy);
                PacketCodecs.string(2048).encode(buf, payload.inventorySummary);
                PacketCodecs.string(2048).encode(buf, payload.runtimeSummary);
            },
            buf -> new CompanionStatusPayload(
                PacketCodecs.string(64).decode(buf),
                PacketCodecs.string(128).decode(buf),
                buf.readDouble(),
                PacketCodecs.string(64).decode(buf),
                PacketCodecs.string(64).decode(buf),
                PacketCodecs.string(64).decode(buf),
                PacketCodecs.string(32).decode(buf),
                PacketCodecs.string(32).decode(buf),
                PacketCodecs.string(32).decode(buf),
                PacketCodecs.string(2048).decode(buf),
                PacketCodecs.string(2048).decode(buf)
            )
        );

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public record HudData(
        UUID companionId,
        String name,
        double healthPercent,
        String emotion,
        String task,
        String socialStyle,
        String talkativeness,
        String aggression,
        String autonomy,
        String inventorySummary,
        String runtimeSummary,
        long updatedAtTick
    ) {
    }

    public static final class ClientCompanionStatusCache {
        private static final Map<UUID, HudData> CACHE = new ConcurrentHashMap<>();

        private ClientCompanionStatusCache() {
        }

        public static void update(CompanionStatusPayload payload) {
            try {
                UUID id = UUID.fromString(payload.companionUuid());
                CACHE.put(id, new HudData(
                    id,
                    payload.displayName(),
                    payload.healthPercent(),
                    payload.currentEmotion(),
                    payload.currentTask(),
                    payload.socialStyle(),
                    payload.talkativeness(),
                    payload.aggression(),
                    payload.autonomy(),
                    payload.inventorySummary(),
                    payload.runtimeSummary(),
                    clientTickCounter
                ));
                expire();
            } catch (IllegalArgumentException exception) {
                AiCompanionMod.LOGGER.warn("CompanionStatusData: invalid payload uuid {}", payload.companionUuid(), exception);
            }
        }

        public static Optional<HudData> get(UUID companionId) {
            expire();
            return Optional.ofNullable(CACHE.get(companionId));
        }

        public static Map<UUID, HudData> snapshot() {
            expire();
            return Map.copyOf(CACHE);
        }

        private static void expire() {
            CACHE.entrySet().removeIf(entry -> clientTickCounter - entry.getValue().updatedAtTick() > CACHE_EXPIRE_TICKS);
        }
    }
}
