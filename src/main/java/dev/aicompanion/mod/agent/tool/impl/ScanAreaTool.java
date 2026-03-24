package dev.aicompanion.mod.agent.tool.impl;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.tool.ActionTool;
import dev.aicompanion.mod.agent.tool.ToolParam;
import dev.aicompanion.mod.agent.tool.ToolResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.DoubleBlockProperties;
import net.minecraft.block.enums.ChestType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;

/**
 * [CODEX TASK] 주변 환경을 스캔하여 요약 정보를 반환합니다.
 * 파라미터: radius(integer, 기본값 16)
 *
 * 구현 방법:
 *   CompanionPerceptionSystem.capture(companion) 호출하거나
 *   직접 주변 블록/엔티티 탐색하여 요약 문자열 반환
 *   "적대 몹 3마리, 상자 1개, 다이아몬드광석 2개 발견" 같은 형식
 */
public final class ScanAreaTool {
    static final int DOUBLE_CHEST_SLOTS = 54;
    static final int MAX_SCAN_PER_TICK = 1000;
    private static final int MAX_BLOCK_DETAILS = 12;
    private static final int MAX_ENTITY_DETAILS = 8;

    private ScanAreaTool() {}

    public static ActionTool create() {
        return ActionTool.of(
            "scan_area",
            "주변 환경을 스캔하여 몬스터, 아이템, 블록, 구조물 등의 요약 정보를 반환합니다.",
            List.of(
                ToolParam.optional("radius", "integer", "스캔 반경 (기본값 16)")
            ),
            ScanAreaTool::execute
        );
    }

    private static ToolResult execute(CompanionEntity companion, ServerPlayerEntity player, JsonObject params) {
        int radius = params.has("radius") ? Math.min(32, Math.max(1, params.get("radius").getAsInt())) : 16;
        BlockPos center = companion.getBlockPos();
        ScanSummary summary = scan(companion, radius);
        StringBuilder sb = new StringBuilder();
        sb.append("scan_area:radius=").append(radius)
            .append(":center=").append(center.getX()).append(",").append(center.getY()).append(",").append(center.getZ())
            .append(":entities=").append(summary.totalEntities())
            .append(":blocks=").append(summary.totalBlocks())
            .append(":limited=").append(summary.scanLimited()).append('\n');
        for (String line : summary.entityLines()) {
            sb.append(line).append('\n');
        }
        for (String line : summary.blockLines()) {
            sb.append(line).append('\n');
        }
        if (!summary.inventoryLines().isEmpty()) {
            sb.append("inventory:\n");
            for (String line : summary.inventoryLines()) {
                sb.append(line).append('\n');
            }
        }
        return new ToolResult("", "scan_area", true, sb.toString().trim());
    }

    static ScanSummary scan(CompanionEntity companion, int radius) {
        Box box = new Box(companion.getBlockPos()).expand(radius);
        Set<String> entitySeen = new HashSet<>();
        Set<String> blockSeen = new HashSet<>();
        Set<BlockPos> chestVisited = new HashSet<>();
        List<ObservationLine> entityLines = new ArrayList<>();
        List<ObservationLine> blockLines = new ArrayList<>();
        List<String> inventoryLines = new ArrayList<>();

        for (Entity entity : companion.getWorld().getOtherEntities(companion, box, Entity::isAlive)) {
            String entityId = Registries.ENTITY_TYPE.getId(entity.getType()).getPath();
            String key = entityId + "@" + entity.getId();
            if (!entitySeen.add(key)) {
                continue;
            }
            entityLines.add(new ObservationLine(
                "entity:type=" + entityId + ":distance=" + (int) Math.round(Math.sqrt(companion.squaredDistanceTo(entity))),
                importance(entity),
                companion.squaredDistanceTo(entity)
            ));
        }

        int scanned = 0;
        int verticalRadius = Math.min(6, radius);
        for (BlockPos pos : BlockPos.iterateOutwards(companion.getBlockPos(), radius, verticalRadius, radius)) {
            if (scanned >= MAX_SCAN_PER_TICK) {
                break;
            }
            scanned++;
            if (!companion.getWorld().isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) {
                continue;
            }
            BlockState state = companion.getWorld().getBlockState(pos);
            if (!isInteresting(state)) {
                continue;
            }
            String blockId = Registries.BLOCK.getId(state.getBlock()).getPath();
            String blockKey = blockId + "@" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
            if (!blockSeen.add(blockKey)) {
                continue;
            }
            double distance = companion.getBlockPos().getSquaredDistance(pos);
            blockLines.add(new ObservationLine(
                "block:type=" + blockId + ":pos=" + pos.getX() + "," + pos.getY() + "," + pos.getZ()
                    + ":distance=" + (int) Math.round(Math.sqrt(distance)),
                importance(state.getBlock()),
                distance
            ));
            if (state.getBlock() instanceof ChestBlock && chestVisited.add(pos.toImmutable())) {
                inventoryLines.addAll(describeChestInventory(companion, pos, state, chestVisited));
            }
        }

        entityLines.sort(ObservationLine.ORDER);
        blockLines.sort(ObservationLine.ORDER);
        return new ScanSummary(
            entityLines.stream().limit(MAX_ENTITY_DETAILS).map(ObservationLine::text).toList(),
            blockLines.stream().limit(MAX_BLOCK_DETAILS).map(ObservationLine::text).toList(),
            inventoryLines,
            entitySeen.size(),
            blockSeen.size(),
            scanned >= MAX_SCAN_PER_TICK
        );
    }

    private static boolean isInteresting(BlockState state) {
        Block block = state.getBlock();
        return block instanceof ChestBlock
            || state.isOf(Blocks.BARREL)
            || state.isOf(Blocks.CRAFTING_TABLE)
            || state.isOf(Blocks.FURNACE)
            || state.isOf(Blocks.BLAST_FURNACE)
            || state.isOf(Blocks.SMOKER)
            || state.isOf(Blocks.SPAWNER)
            || state.isOf(Blocks.NETHER_PORTAL)
            || state.isOf(Blocks.END_PORTAL_FRAME)
            || state.isOf(Blocks.CAMPFIRE)
            || block == Blocks.DIAMOND_ORE
            || block == Blocks.DEEPSLATE_DIAMOND_ORE
            || block == Blocks.EMERALD_ORE
            || block == Blocks.DEEPSLATE_EMERALD_ORE;
    }

    private static int importance(Entity entity) {
        if (entity instanceof HostileEntity) {
            return 100;
        }
        if (entity instanceof AnimalEntity) {
            return 50;
        }
        if (entity instanceof ItemEntity) {
            return 35;
        }
        return 20;
    }

    private static int importance(Block block) {
        if (block == Blocks.SPAWNER || block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE) {
            return 100;
        }
        if (block instanceof ChestBlock || block == Blocks.BARREL) {
            return 85;
        }
        if (block == Blocks.NETHER_PORTAL || block == Blocks.END_PORTAL_FRAME) {
            return 80;
        }
        if (block == Blocks.CRAFTING_TABLE || block == Blocks.FURNACE || block == Blocks.BLAST_FURNACE || block == Blocks.SMOKER) {
            return 60;
        }
        return 30;
    }

    private static List<String> describeChestInventory(
        CompanionEntity companion,
        BlockPos pos,
        BlockState state,
        Set<BlockPos> chestVisited
    ) {
        List<String> lines = new ArrayList<>();
        List<InventoryView> inventories = new ArrayList<>();
        inventories.add(inventoryView(companion, pos, state, "single"));
        BlockPos partnerPos = null;
        BlockState partnerState = null;
        if (state.getBlock() instanceof ChestBlock) {
            DoubleBlockProperties.Type type = ChestBlock.getDoubleBlockType(state);
            if (type != DoubleBlockProperties.Type.SINGLE) {
                partnerPos = findAdjacentChest(companion, pos, state);
                if (partnerPos != null) {
                    chestVisited.add(partnerPos.toImmutable());
                    partnerState = companion.getWorld().getBlockState(partnerPos);
                    inventories.add(inventoryView(companion, partnerPos, partnerState, "paired"));
                }
            }
        }

        animateChest(companion, pos, state, true);
        if (partnerPos != null && partnerState != null) {
            animateChest(companion, partnerPos, partnerState, true);
        }
        int reportedSlots = 0;
        for (InventoryView view : inventories) {
            if (view.inventory() == null) {
                continue;
            }
            int slotLimit = Math.min(view.inventory().size(), DOUBLE_CHEST_SLOTS - reportedSlots);
            for (int slot = 0; slot < slotLimit; slot++) {
                net.minecraft.item.ItemStack stack = view.inventory().getStack(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                lines.add("slot=" + (reportedSlots + slot)
                    + ":item=" + Registries.ITEM.getId(stack.getItem()).getPath().toLowerCase(Locale.ROOT)
                    + ":count=" + stack.getCount()
                    + ":container=" + view.kind()
                    + ":pos=" + view.pos().getX() + "," + view.pos().getY() + "," + view.pos().getZ());
            }
            reportedSlots += slotLimit;
        }
        animateChest(companion, pos, state, false);
        if (partnerPos != null && partnerState != null) {
            animateChest(companion, partnerPos, partnerState, false);
        }
        return lines;
    }

    private static InventoryView inventoryView(CompanionEntity companion, BlockPos pos, BlockState state, String kind) {
        BlockEntity blockEntity = companion.getWorld().getBlockEntity(pos);
        Inventory inventory = blockEntity instanceof Inventory inv ? inv : null;
        return new InventoryView(pos.toImmutable(), inventory, kind);
    }

    private static void animateChest(CompanionEntity companion, BlockPos pos, BlockState state, boolean open) {
        companion.getWorld().addSyncedBlockEvent(pos, state.getBlock(), 1, open ? 1 : 0);
    }

    private static BlockPos findAdjacentChest(CompanionEntity companion, BlockPos pos, BlockState state) {
        for (Direction direction : List.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST)) {
            BlockPos neighbor = pos.offset(direction);
            BlockState neighborState = companion.getWorld().getBlockState(neighbor);
            if (neighborState.getBlock() instanceof ChestBlock) {
                return neighbor.toImmutable();
            }
        }
        return null;
    }

    record InventoryView(BlockPos pos, Inventory inventory, String kind) {
    }

    record ObservationLine(String text, int importance, double distance) {
        static final Comparator<ObservationLine> ORDER = Comparator
            .comparingInt(ObservationLine::importance).reversed()
            .thenComparingDouble(ObservationLine::distance);
    }

    record ScanSummary(
        List<String> entityLines,
        List<String> blockLines,
        List<String> inventoryLines,
        int totalEntities,
        int totalBlocks,
        boolean scanLimited
    ) {
    }
}
