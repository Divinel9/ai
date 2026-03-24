package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.observation.scanner.StructureDetector;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

public final class SecretLocationDiscovery {
    private static final int DISCOVERY_SCAN_RANGE = 8;
    private static final long SCAN_INTERVAL = 600L;
    private final StructureDetector structureDetector = new StructureDetector();
    private final Set<String> discovered = new LinkedHashSet<>();
    private long lastScanTick = Long.MIN_VALUE;

    public void tick(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }
        long tick = serverWorld.getTime();
        if (this.lastScanTick != Long.MIN_VALUE && tick - this.lastScanTick < SCAN_INTERVAL) {
            return;
        }
        this.lastScanTick = tick;
        Optional<Discovery> structure = scanForStructures(serverWorld, companion.getBlockPos());
        if (structure.isPresent()) {
            reportDiscovery(companion, structure.get());
            return;
        }
        Optional<Discovery> cave = scanForHiddenCave(serverWorld, companion.getBlockPos());
        cave.ifPresent(discovery -> reportDiscovery(companion, discovery));
    }

    public Optional<Discovery> scanForStructures(ServerWorld world, BlockPos center) {
        return this.structureDetector.detectStructures(world, center, DISCOVERY_SCAN_RANGE).stream()
            .map(structure -> new Discovery(mapStructureType(structure.type()), structure.pos()))
            .filter(discovery -> discovery != null && isNew(discovery))
            .findFirst();
    }

    public void reportDiscovery(CompanionEntity companion, Discovery discovery) {
        if (companion == null || discovery == null) {
            return;
        }
        registerPOI(companion, discovery.pos(), discovery.type());
        String status = "secret_discovery:type=" + discovery.type()
            + ":pos=" + discovery.pos().getX() + "," + discovery.pos().getY() + "," + discovery.pos().getZ();
        companion.getBehaviorSettings().setLastWorkCycleSummary(status);
        companion.getBehaviorSettings().setLastDialogueContextSummary(status);
        companion.getBehaviorSettings().setLastDialogueReply(dialogueKey(discovery.type()));
        companion.getMemorySystem().record(
            dev.aicompanion.mod.memory.MemoryEventType.OBSERVATION,
            status,
            4,
            companion.getWorld().getTime(),
            discovery.pos()
        );
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner != null && companion.getBehaviorSettings().isSubtitleRepliesEnabled()) {
            owner.sendMessage(Text.literal(
                "<" + companion.getDisplayName().getString() + "> " + dialogueKey(discovery.type())
            ), false);
        }
    }

    public void registerPOI(CompanionEntity companion, BlockPos pos, String type) {
        if (companion == null || pos == null) {
            return;
        }
        String key = key(type, pos);
        if (!this.discovered.add(key)) {
            return;
        }
        companion.getMemorySystem().rememberPointOfInterest("secret", type == null ? "secret" : type, pos, companion.getWorld().getTime());
    }

    private Optional<Discovery> scanForHiddenCave(ServerWorld world, BlockPos center) {
        for (BlockPos pos : BlockPos.iterate(center.add(-DISCOVERY_SCAN_RANGE, -6, -DISCOVERY_SCAN_RANGE), center.add(DISCOVERY_SCAN_RANGE, 6, DISCOVERY_SCAN_RANGE))) {
            if (!world.isChunkLoaded(pos)) {
                continue;
            }
            BlockState state = world.getBlockState(pos);
            if (!state.isAir()) {
                continue;
            }
            int solidNeighbors = 0;
            if (world.getBlockState(pos.north()).blocksMovement()) {
                solidNeighbors++;
            }
            if (world.getBlockState(pos.south()).blocksMovement()) {
                solidNeighbors++;
            }
            if (world.getBlockState(pos.east()).blocksMovement()) {
                solidNeighbors++;
            }
            if (world.getBlockState(pos.west()).blocksMovement()) {
                solidNeighbors++;
            }
            if (solidNeighbors >= 3 && (world.getBlockState(pos.down()).isOf(Blocks.STONE) || world.getBlockState(pos.down()).isOf(Blocks.DEEPSLATE))) {
                Discovery discovery = new Discovery("cave", pos.toImmutable());
                if (isNew(discovery)) {
                    return Optional.of(discovery);
                }
            }
        }
        return Optional.empty();
    }

    private boolean isNew(Discovery discovery) {
        return discovery != null && !this.discovered.contains(key(discovery.type(), discovery.pos()));
    }

    private static String key(String type, BlockPos pos) {
        return (type == null ? "secret" : type) + ":" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private static String mapStructureType(String type) {
        String normalized = type == null ? "structure" : type.toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "fortress", "temple" -> "dungeon";
            case "village" -> "secret_village";
            default -> "mineshaft";
        };
    }

    private static String dialogueKey(String type) {
        String normalized = type == null ? "secret_discovery" : type.toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "dungeon" -> ResponseTemplateLoader.get("secret_dungeon", "dialogue:secret:dungeon");
            case "mineshaft" -> ResponseTemplateLoader.get("secret_mineshaft", "dialogue:secret:mineshaft");
            case "cave" -> ResponseTemplateLoader.get("secret_cave", "dialogue:secret:cave");
            default -> ResponseTemplateLoader.get("secret_discovery", "dialogue:secret:discovery");
        };
    }

    public record Discovery(String type, BlockPos pos) {
        public Discovery {
            type = type == null || type.isBlank() ? "secret" : type.toLowerCase(Locale.ROOT);
            pos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
        }
    }
}
