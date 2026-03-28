package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.observation.SoundDetectionSystem;
import dev.aicompanion.mod.observation.SoundDetectionSystem.SoundCategory;
import dev.aicompanion.mod.observation.SoundDetectionSystem.SoundEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ButtonBlock;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.CropBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.LeverBlock;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.World;

public final class CompanionPerceptionSystem {
    private static final double PERCEPTION_FOV_DEGREES = 120.0D;
    private static final double VERTICAL_FOV_DEGREES = 60.0D;
    private static final double PERCEPTION_RANGE = 12.0D;
    private static final double BEHIND_BLIND_DIST = 5.0D;
    private static final double SIGHT_BRIGHT = 24.0D;
    private static final double SIGHT_DARK = 12.0D;
    private static final double SIGHT_UNDERWATER = 8.0D;
    private static final double SIGHT_NETHER = 16.0D;
    private static final double INVISIBLE_SIGHT_REDUCTION = 0.5D;
    private static final int PERCEPTION_CACHE_TICKS = 5;
    private static final int DETECT_COOLDOWN_TICKS = 30;
    private static final int LEAVES_BLOCK_THRESHOLD = 3;
    private static final double WATER_SIGHT_FROM_AIR = 3.0D;
    private static final double WATER_SIGHT_IN_WATER = 8.0D;
    private static final double PROJECTILE_DETECT_RANGE = 16.0D;
    private static final double RAIN_SIGHT_PENALTY = 0.8D;
    private static final double THUNDER_SIGHT_PENALTY = 0.7D;
    private static final double BLIZZARD_SIGHT_PENALTY = 0.6D;
    private static final double HEAD_TURN_SPEED_PER_TICK = 4.5D;
    private static final double DARK_STATIC_MISS_CHANCE = 0.5D;
    private static final int DARK_THRESHOLD = 4;
    private static final int PERCEPTION_UPDATE_INTERVAL = 10;
    private static final int BLOCK_SCAN_HORIZONTAL_RANGE = 4;
    private static final int BLOCK_SCAN_VERTICAL_RANGE = 3;
    private static final boolean DEBUG_PARTICLES = false;
    private static final double MOVEMENT_SKIP_THRESHOLD_SQ = 4.0D;

    private final SoundDetectionSystem soundDetectionSystem = new SoundDetectionSystem();
    private final Map<UUID, Long> lastDetectTickByEntity = new HashMap<>();
    private final Set<UUID> lastVisibleEntities = new HashSet<>();
    private CompanionPerceptionSnapshot cachedSnapshot = CompanionPerceptionSnapshot.empty();
    private long lastSnapshotTick = Long.MIN_VALUE;
    private double simulatedHeadYaw;
    private int visibleDetectionCount;
    private int soundDetectionCount;
    private int missedThreatCount;
    private Vec3d lastScanPos = Vec3d.ZERO;

    private static final int IDLE_SAFE_CACHE_TICKS = 20;
    private static final int COMBAT_CACHE_TICKS = 5;
    private static final double ENTITY_SCAN_EXPAND = 8.0D;

    public CompanionPerceptionSnapshot capture(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return CompanionPerceptionSnapshot.empty();
        }
        long tick = companion.getWorld().getTime();
        boolean forceRefresh = companion.hurtTime > 0;
        boolean inCombat = this.cachedSnapshot.nearbyHostileCount() > 0;
        int effectiveCacheTicks = inCombat ? COMBAT_CACHE_TICKS : PERCEPTION_CACHE_TICKS;
        if (!forceRefresh
            && this.lastSnapshotTick != Long.MIN_VALUE
            && tick - this.lastSnapshotTick < effectiveCacheTicks) {
            return this.cachedSnapshot;
        }
        // Skip perception entirely if companion hasn't moved > 2 blocks since last scan
        Vec3d currentPos = companion.getPos();
        boolean hasMoved = this.lastScanPos.squaredDistanceTo(currentPos) > MOVEMENT_SKIP_THRESHOLD_SQ;
        // Skip perception entirely if companion is idle, no danger, and hasn't moved
        if (!forceRefresh
            && !hasMoved
            && this.lastSnapshotTick != Long.MIN_VALUE
            && this.cachedSnapshot.nearbyHostileCount() == 0
            && this.cachedSnapshot.nearbyHazardBlocks() == 0
            && tick - this.lastSnapshotTick < IDLE_SAFE_CACHE_TICKS) {
            return this.cachedSnapshot;
        }
        if (!forceRefresh
            && this.lastSnapshotTick != Long.MIN_VALUE
            && tick - this.lastSnapshotTick < PERCEPTION_UPDATE_INTERVAL) {
            return this.cachedSnapshot;
        }

        syncHeadYaw(companion);
        PerceptionResult perception = perceive(companion);
        EntityScanResult entityScan = analyzeNearbyEntities(companion, perception.visibleEntities());
        BlockScanResult blockScan = scanNearbyBlocks(companion, companion.getWorld(), companion.getBlockPos());
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        Optional<PlayerStateSnapshot> playerState = Optional.ofNullable(owner).map(this::capturePlayerState);
        boolean ownerVisible = owner != null && (owner.squaredDistanceTo(companion) <= 4.0D || hasLineOfSight(companion, owner));
        this.visibleDetectionCount += perception.visibleEntities().size();
        this.soundDetectionCount += perception.soundEvents().size();
        this.cachedSnapshot = new CompanionPerceptionSnapshot(
            perception.visibleEntities().stream()
                .map(this::entityDescriptor)
                .limit(8)
                .toList(),
            blockScan.interactableBlocks(),
            entityScan.nearbyHostiles(),
            entityScan.nearbyPassiveAnimals(),
            entityScan.nearbyVillagers(),
            entityScan.nearbyDroppedItems(),
            blockScan.hazardBlocks(),
            blockScan.cropBlocks(),
            blockScan.farmlandBlocks(),
            blockScan.containerBlocks(),
            blockScan.workstationBlocks(),
            weatherCode(companion),
            companion.getWorld().isNight(),
            companion.getHealth(),
            playerState.map(PlayerStateSnapshot::foodLevel).orElse(20),
            owner == null ? 0.0D : companion.distanceTo(owner),
            ownerVisible,
            playerState,
            blockScan.nearestCropPos(),
            blockScan.nearestContainerPos(),
            blockScan.nearestWorkstationPos(),
            blockScan.nearestHazardPos(),
            entityScan.nearestPassiveAnimalPos(),
            entityScan.nearestDroppedItemPos(),
            companion.getBlockPos()
        );
        this.lastSnapshotTick = tick;
        this.lastScanPos = companion.getPos();
        verifyNoXray(companion, perception.visibleEntities());
        maybeVisualizeFov(companion);
        return this.cachedSnapshot;
    }

    public PerceptionResult perceive(CompanionEntity companion) {
        double sightRange = Math.min(PERCEPTION_RANGE, getEffectiveSightRange(companion));
        double scanRange = Math.min(sightRange, ENTITY_SCAN_EXPAND);
        List<Entity> allEntities = companion.getWorld().getOtherEntities(
            companion,
            companion.getBoundingBox().expand(scanRange),
            entity -> entity.isAlive() && !(entity instanceof ExperienceOrbEntity)
        );
        ArrayList<Entity> visibleEntities = new ArrayList<>();
        for (Entity entity : allEntities) {
            if (entity == null) {
                continue;
            }
            if (isOwnerException(companion, entity)) {
                visibleEntities.add(entity);
                continue;
            }
            if (companion.squaredDistanceTo(entity) > sightRange * sightRange) {
                continue;
            }
            if (!isInFieldOfView(companion, entity)) {
                continue;
            }
            if (!hasLineOfSight(companion, entity)) {
                continue;
            }
            if (!passesDarkDetectionCheck(companion, entity)) {
                continue;
            }
            visibleEntities.add(entity);
        }
        visibleEntities.sort(Comparator
            .comparingInt((Entity entity) -> detectionPriority(entity))
            .thenComparingDouble(companion::squaredDistanceTo));
        List<SoundEvent> soundEvents = this.soundDetectionSystem.captureWorldSounds(companion, allEntities, visibleEntities);
        handleDetectEvents(companion, visibleEntities);
        return new PerceptionResult(List.copyOf(visibleEntities), soundEvents);
    }

    public boolean isInFieldOfView(CompanionEntity companion, Entity target) {
        if (companion == null || target == null) {
            return false;
        }
        if (isOwnerException(companion, target)) {
            return true;
        }
        Vec3d from = eyePos(companion);
        Vec3d to = target.getBoundingBox().getCenter();
        if (from.squaredDistanceTo(to) > BEHIND_BLIND_DIST * BEHIND_BLIND_DIST || target.distanceTo(companion) > BEHIND_BLIND_DIST) {
            if (!isWithinFovForTest(this.simulatedHeadYaw, companion.getPitch(), from, to, PERCEPTION_FOV_DEGREES, VERTICAL_FOV_DEGREES)) {
                return false;
            }
        }
        return true;
    }

    public boolean hasLineOfSight(CompanionEntity companion, Entity target) {
        if (companion == null || target == null) {
            return false;
        }
        return hasClearSight(companion, eyePos(companion), target.getBoundingBox().getCenter(), target.getBlockPos());
    }

    public boolean canSeeBlock(CompanionEntity companion, BlockPos pos) {
        if (companion == null || pos == null || companion.getWorld() == null) {
            return false;
        }
        return hasClearSight(companion, eyePos(companion), Vec3d.ofCenter(pos), pos);
    }

    public double getEffectiveSightRange(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) {
            return SIGHT_BRIGHT;
        }
        World world = companion.getWorld();
        double baseRange = SIGHT_BRIGHT;
        if (companion.isSubmergedInWater()) {
            baseRange = SIGHT_UNDERWATER;
        } else if (world.getRegistryKey().getValue().getPath().contains("nether")) {
            baseRange = SIGHT_NETHER;
        } else if (world.getLightLevel(companion.getBlockPos()) <= DARK_THRESHOLD || world.isNight()) {
            baseRange = SIGHT_DARK;
        }
        if (companion.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.NIGHT_VISION)) {
            baseRange = SIGHT_BRIGHT;
        }
        if (world.isThundering()) {
            baseRange *= THUNDER_SIGHT_PENALTY;
        } else if (world.isRaining()) {
            baseRange *= RAIN_SIGHT_PENALTY;
        } else if ((double) world.getBiome(companion.getBlockPos()).value().getTemperature() <= 0.15D && world.isRaining()) {
            baseRange *= BLIZZARD_SIGHT_PENALTY;
        }
        return Math.max(4.0D, Math.min(PERCEPTION_RANGE, baseRange));
    }

    public SoundDetectionSystem getSoundDetectionSystem() {
        return this.soundDetectionSystem;
    }

    public PerceptionStats getPerceptionStats() {
        return new PerceptionStats(this.visibleDetectionCount, this.soundDetectionCount, this.missedThreatCount);
    }

    static boolean isWithinFovForTest(double yawDegrees, double pitchDegrees, Vec3d from, Vec3d to, double horizontalFov, double verticalFov) {
        Vec3d delta = to.subtract(from);
        double horizontalDistance = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        double targetYaw = Math.toDegrees(Math.atan2(-delta.x, delta.z));
        double targetPitch = -Math.toDegrees(Math.atan2(delta.y, Math.max(0.0001D, horizontalDistance)));
        double yawDiff = Math.abs(MathHelper.wrapDegrees((float) (targetYaw - yawDegrees)));
        double pitchDiff = Math.abs(MathHelper.wrapDegrees((float) (targetPitch - pitchDegrees)));
        return yawDiff <= horizontalFov * 0.5D && pitchDiff <= verticalFov;
    }

    private PlayerStateSnapshot capturePlayerState(ServerPlayerEntity player) {
        return new PlayerStateSnapshot(
            player.getBlockPos(),
            player.getHealth(),
            player.getHungerManager().getFoodLevel(),
            player.isSneaking(),
            player.isSprinting()
        );
    }

    private EntityScanResult analyzeNearbyEntities(CompanionEntity companion, List<Entity> entities) {
        int hostiles = 0;
        int passives = 0;
        int villagers = 0;
        int droppedItems = 0;
        BlockPos nearestPassiveAnimalPos = null;
        double nearestPassiveDistance = Double.MAX_VALUE;
        BlockPos nearestDroppedItemPos = null;
        double nearestDroppedDistance = Double.MAX_VALUE;

        for (Entity entity : entities) {
            if (entity instanceof HostileEntity || entity instanceof PersistentProjectileEntity || entity instanceof TridentEntity) {
                hostiles++;
                continue;
            }
            if (entity instanceof MerchantEntity) {
                villagers++;
                continue;
            }
            if (entity instanceof AnimalEntity animal) {
                passives++;
                double distance = companion.squaredDistanceTo(animal);
                if (distance < nearestPassiveDistance) {
                    nearestPassiveDistance = distance;
                    nearestPassiveAnimalPos = animal.getBlockPos().toImmutable();
                }
                continue;
            }
            if (entity instanceof ItemEntity) {
                droppedItems++;
                double distance = companion.squaredDistanceTo(entity);
                if (distance < nearestDroppedDistance) {
                    nearestDroppedDistance = distance;
                    nearestDroppedItemPos = entity.getBlockPos().toImmutable();
                }
            }
        }

        return new EntityScanResult(
            hostiles,
            passives,
            villagers,
            droppedItems,
            Optional.ofNullable(nearestPassiveAnimalPos),
            Optional.ofNullable(nearestDroppedItemPos)
        );
    }

    private BlockScanResult scanNearbyBlocks(CompanionEntity companion, World world, BlockPos center) {
        ArrayList<String> interactables = new ArrayList<>();
        int hazards = 0;
        int crops = 0;
        int farmland = 0;
        int containers = 0;
        int workstations = 0;
        BlockPos nearestCropPos = null;
        BlockPos nearestContainerPos = null;
        BlockPos nearestWorkstationPos = null;
        BlockPos nearestHazardPos = null;

        for (BlockPos pos : BlockPos.iterate(
            center.add(-BLOCK_SCAN_HORIZONTAL_RANGE, -1, -BLOCK_SCAN_HORIZONTAL_RANGE),
            center.add(BLOCK_SCAN_HORIZONTAL_RANGE, BLOCK_SCAN_VERTICAL_RANGE, BLOCK_SCAN_HORIZONTAL_RANGE)
        )) {
            BlockState state = world.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            // Only run expensive line-of-sight raycast for hazards; skip for benign blocks
            if (isHazard(state) && !canSeeBlock(companion, pos.toImmutable())) {
                continue;
            }
            if (isHazard(state)) {
                hazards++;
                if (nearestHazardPos == null) {
                    nearestHazardPos = pos.toImmutable();
                }
                if (interactables.size() < 12) {
                    interactables.add("terrain:" + Registries.BLOCK.getId(state.getBlock()).getPath());
                }
            }
            if (state.getBlock() instanceof CropBlock) {
                crops++;
                if (nearestCropPos == null) {
                    nearestCropPos = pos.toImmutable();
                }
            }
            if (state.getBlock() instanceof FarmlandBlock) {
                farmland++;
            }
            if (isContainerBlock(world, pos, state)) {
                containers++;
                if (nearestContainerPos == null) {
                    nearestContainerPos = pos.toImmutable();
                }
            }
            if (isWorkstation(state)) {
                workstations++;
                if (nearestWorkstationPos == null) {
                    nearestWorkstationPos = pos.toImmutable();
                }
            }
            if (interactables.size() < 12 && isInterestingBlock(world, pos, state)) {
                interactables.add(Registries.BLOCK.getId(state.getBlock()).getPath());
            }
            appendTerrainDescriptors(world, pos, state, interactables);
        }

        return new BlockScanResult(
            List.copyOf(interactables),
            hazards,
            crops,
            farmland,
            containers,
            workstations,
            Optional.ofNullable(nearestCropPos),
            Optional.ofNullable(nearestContainerPos),
            Optional.ofNullable(nearestWorkstationPos),
            Optional.ofNullable(nearestHazardPos)
        );
    }

    private boolean isInterestingBlock(World world, BlockPos pos, BlockState state) {
        BlockEntity blockEntity = world.getBlockEntity(pos);
        if (blockEntity != null) {
            return true;
        }
        return state.isOf(Blocks.CHEST)
            || state.isOf(Blocks.BARREL)
            || state.isOf(Blocks.CRAFTING_TABLE)
            || state.isOf(Blocks.FURNACE)
            || state.isOf(Blocks.BLAST_FURNACE)
            || state.isOf(Blocks.SMOKER)
            || state.getBlock() instanceof DoorBlock
            || state.getBlock() instanceof TrapdoorBlock
            || state.getBlock() instanceof FenceGateBlock
            || state.getBlock() instanceof LeverBlock
            || state.getBlock() instanceof ButtonBlock
            || state.getBlock() instanceof FarmlandBlock
            || state.getBlock() instanceof CropBlock
            || state.getBlock() instanceof CampfireBlock
            || state.isOf(Blocks.SPAWNER)
            || state.isOf(Blocks.LECTERN)
            || state.isOf(Blocks.BELL)
            || state.getBlock() instanceof NetherPortalBlock;
    }

    private void appendTerrainDescriptors(World world, BlockPos pos, BlockState state, List<String> interactables) {
        if (interactables.size() >= 12) {
            return;
        }
        if (state.isOf(Blocks.LAVA) || state.isOf(Blocks.WATER)) {
            interactables.add("terrain:" + Registries.BLOCK.getId(state.getBlock()).getPath());
            return;
        }
        if (state.isOf(Blocks.EMERALD_BLOCK) || state.isOf(Blocks.GOLD_BLOCK) || state.isOf(Blocks.END_PORTAL_FRAME)) {
            interactables.add("structure_hint:" + Registries.BLOCK.getId(state.getBlock()).getPath());
            return;
        }
        if (world.getBlockState(pos.down()).isAir() && world.getBlockState(pos.down(4)).isAir()) {
            interactables.add("terrain:cliff");
        }
    }

    private boolean isHazard(BlockState state) {
        return state.isOf(Blocks.LAVA)
            || state.isOf(Blocks.FIRE)
            || state.isOf(Blocks.CAMPFIRE)
            || state.isOf(Blocks.SOUL_CAMPFIRE)
            || state.isOf(Blocks.CACTUS)
            || state.isOf(Blocks.SWEET_BERRY_BUSH)
            || state.isOf(Blocks.POWDER_SNOW);
    }

    private boolean isContainerBlock(World world, BlockPos pos, BlockState state) {
        return world.getBlockEntity(pos) != null
            || state.isOf(Blocks.CHEST)
            || state.isOf(Blocks.BARREL)
            || state.isOf(Blocks.HOPPER)
            || state.isOf(Blocks.DISPENSER)
            || state.isOf(Blocks.DROPPER);
    }

    private boolean isWorkstation(BlockState state) {
        return state.isOf(Blocks.CRAFTING_TABLE)
            || state.getBlock() instanceof AbstractFurnaceBlock
            || state.isOf(Blocks.SMITHING_TABLE)
            || state.isOf(Blocks.STONECUTTER)
            || state.isOf(Blocks.GRINDSTONE)
            || state.isOf(Blocks.LOOM)
            || state.isOf(Blocks.CARTOGRAPHY_TABLE)
            || state.isOf(Blocks.BREWING_STAND)
            || state.isOf(Blocks.ENCHANTING_TABLE)
            || state.isOf(Blocks.ANVIL)
            || state.isOf(Blocks.CHIPPED_ANVIL)
            || state.isOf(Blocks.DAMAGED_ANVIL);
    }

    private boolean hasClearSight(CompanionEntity companion, Vec3d start, Vec3d end, BlockPos targetPos) {
        double maxDistance = effectiveSightCap(companion, start, end);
        if (start.distanceTo(end) > maxDistance) {
            return false;
        }
        World world = companion.getWorld();
        int steps = Math.max(4, (int) Math.ceil(start.distanceTo(end) * 4.0D));
        int leavesHits = 0;
        int waterHits = 0;
        for (int i = 1; i < steps; i++) {
            double progress = i / (double) steps;
            Vec3d sample = start.lerp(end, progress);
            BlockPos samplePos = BlockPos.ofFloored(sample);
            if (samplePos.equals(targetPos) || samplePos.equals(companion.getBlockPos())) {
                continue;
            }
            BlockState state = world.getBlockState(samplePos);
            if (state.isAir()) {
                continue;
            }
            if (state.getBlock() instanceof NetherPortalBlock) {
                return false;
            }
            if (isTransparentSightBlock(state)) {
                continue;
            }
            if (state.getBlock() instanceof LeavesBlock) {
                leavesHits++;
                if (leavesHits < LEAVES_BLOCK_THRESHOLD) {
                    continue;
                }
                return false;
            }
            if (state.isOf(Blocks.WATER)) {
                waterHits++;
                if (waterHits <= maxWaterSightHits(companion)) {
                    continue;
                }
                return false;
            }
            if (canSeeOverPartialBlock(world, samplePos, state, sample)) {
                continue;
            }
            return false;
        }
        return true;
    }

    private boolean isTransparentSightBlock(BlockState state) {
        Block block = state.getBlock();
        return block instanceof PaneBlock
            || block instanceof DoorBlock && state.get(DoorBlock.OPEN)
            || block instanceof TrapdoorBlock && state.get(TrapdoorBlock.OPEN)
            || block instanceof FenceGateBlock && state.get(FenceGateBlock.OPEN)
            || state.isOf(Blocks.GLASS)
            || state.isOf(Blocks.GLASS_PANE)
            || state.isOf(Blocks.TINTED_GLASS)
            || state.isOf(Blocks.IRON_BARS)
            || state.isOf(Blocks.WATER)
            || state.isOf(Blocks.LADDER)
            || state.isOf(Blocks.VINE);
    }

    private boolean canSeeOverPartialBlock(World world, BlockPos samplePos, BlockState state, Vec3d sample) {
        if (!(state.getBlock() instanceof SlabBlock) && !(state.getBlock() instanceof StairsBlock)) {
            return false;
        }
        VoxelShape shape = state.getOutlineShape(world, samplePos);
        if (shape.isEmpty()) {
            return true;
        }
        double sampleY = sample.y - samplePos.getY();
        return sampleY > shape.getMax(Direction.Axis.Y);
    }

    private double effectiveSightCap(CompanionEntity companion, Vec3d start, Vec3d end) {
        double maxRange = getEffectiveSightRange(companion);
        boolean startInWater = companion.isSubmergedInWater();
        boolean endInWater = companion.getWorld().getBlockState(BlockPos.ofFloored(end)).isOf(Blocks.WATER);
        if (!startInWater && endInWater) {
            return Math.min(maxRange, WATER_SIGHT_FROM_AIR);
        }
        if (startInWater || endInWater) {
            return Math.min(maxRange, WATER_SIGHT_IN_WATER);
        }
        return maxRange;
    }

    private int maxWaterSightHits(CompanionEntity companion) {
        if (companion.isSubmergedInWater()) {
            return companion.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.WATER_BREATHING) ? 12 : 8;
        }
        return 3;
    }

    private static final int MAX_DETECT_TICK_ENTRIES = 200;

    private void handleDetectEvents(CompanionEntity companion, List<Entity> visibleEntities) {
        long tick = companion.getWorld().getTime();
        Set<UUID> currentVisible = new HashSet<>();
        for (Entity entity : visibleEntities) {
            UUID id = entity.getUuid();
            currentVisible.add(id);
            long lastTick = this.lastDetectTickByEntity.getOrDefault(id, Long.MIN_VALUE);
            if (!this.lastVisibleEntities.contains(id) && (lastTick == Long.MIN_VALUE || tick - lastTick >= DETECT_COOLDOWN_TICKS)) {
                this.lastDetectTickByEntity.put(id, tick);
                onEntityDetected(entity);
            }
        }
        for (UUID oldId : new HashSet<>(this.lastVisibleEntities)) {
            if (!currentVisible.contains(oldId)) {
                onEntityLost(oldId);
            }
        }
        this.lastVisibleEntities.clear();
        this.lastVisibleEntities.addAll(currentVisible);

        // Evict oldest entries if map exceeds size bound
        if (this.lastDetectTickByEntity.size() > MAX_DETECT_TICK_ENTRIES) {
            this.lastDetectTickByEntity.entrySet().stream()
                .sorted(Map.Entry.comparingByValue())
                .limit(this.lastDetectTickByEntity.size() - MAX_DETECT_TICK_ENTRIES)
                .map(Map.Entry::getKey)
                .toList()
                .forEach(this.lastDetectTickByEntity::remove);
        }
    }

    private void onEntityDetected(Entity entity) {
        if (entity == null) {
            return;
        }
        String pos = entity.getBlockPos().getX() + "," + entity.getBlockPos().getY() + "," + entity.getBlockPos().getZ();
        AiCompanionMod.LOGGER.debug("[Perception] Detected: {} at {}", entity.getType().getTranslationKey(), pos);
    }

    private void onEntityLost(UUID id) {
        if (id == null) {
            return;
        }
        AiCompanionMod.LOGGER.debug("[Perception] Lost: {}", id);
    }

    private void verifyNoXray(CompanionEntity companion, List<Entity> visibleEntities) {
        for (Entity entity : visibleEntities) {
            if (entity == null || isOwnerException(companion, entity)) {
                continue;
            }
            if (!companion.canSee(entity) || !hasLineOfSight(companion, entity)) {
                AiCompanionMod.LOGGER.warn("Perception X-ray warning: {} at {}", entity.getType().getTranslationKey(), formatPos(entity.getBlockPos()));
            }
        }
    }

    private void maybeVisualizeFov(CompanionEntity companion) {
        if (!DEBUG_PARTICLES || !(companion.getWorld() instanceof net.minecraft.server.world.ServerWorld serverWorld)) {
            return;
        }
        Vec3d eye = eyePos(companion);
        for (int angle = -60; angle <= 60; angle += 20) {
            double rad = Math.toRadians(this.simulatedHeadYaw + angle);
            double x = Math.sin(rad) * 4.0D;
            double z = Math.cos(rad) * 4.0D;
            serverWorld.spawnParticles(net.minecraft.particle.ParticleTypes.END_ROD, eye.x + x, eye.y, eye.z + z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private boolean passesDarkDetectionCheck(CompanionEntity companion, Entity entity) {
        if (!(entity instanceof LivingEntity living)) {
            return true;
        }
        if (companion.getWorld().getLightLevel(living.getBlockPos()) > DARK_THRESHOLD) {
            return true;
        }
        boolean staticEntity = living.getVelocity().horizontalLengthSquared() < 0.0004D;
        if (!staticEntity) {
            return true;
        }
        boolean detected = companion.getRandom().nextDouble() >= DARK_STATIC_MISS_CHANCE;
        if (!detected && entity instanceof HostileEntity) {
            this.missedThreatCount++;
        }
        return detected;
    }

    private boolean isOwnerException(CompanionEntity companion, Entity entity) {
        return entity instanceof ServerPlayerEntity player && companion.getOwnerUuid() != null && companion.getOwnerUuid().equals(player.getUuid());
    }

    private void syncHeadYaw(CompanionEntity companion) {
        if (this.lastSnapshotTick == Long.MIN_VALUE) {
            this.simulatedHeadYaw = companion.getYaw();
            return;
        }
        this.simulatedHeadYaw = approachAngle(this.simulatedHeadYaw, companion.getYaw(), HEAD_TURN_SPEED_PER_TICK);
    }

    private static double approachAngle(double current, double target, double maxStep) {
        double delta = MathHelper.wrapDegrees((float) (target - current));
        if (Math.abs(delta) <= maxStep) {
            return target;
        }
        return current + Math.copySign(maxStep, delta);
    }

    private Vec3d eyePos(CompanionEntity companion) {
        return new Vec3d(companion.getX(), companion.getEyeY(), companion.getZ());
    }

    private String entityDescriptor(Entity entity) {
        String id = Registries.ENTITY_TYPE.getId(entity.getType()).getPath();
        if (entity instanceof ProjectileEntity) {
            return "projectile:" + id;
        }
        return id;
    }

    private int detectionPriority(Entity entity) {
        String id = Registries.ENTITY_TYPE.getId(entity.getType()).getPath();
        if (entity instanceof PersistentProjectileEntity || entity instanceof TridentEntity) {
            return 0;
        }
        if ("creeper".equals(id)) {
            return 1;
        }
        if ("skeleton".equals(id)) {
            return 2;
        }
        if ("zombie".equals(id)) {
            return 3;
        }
        if ("spider".equals(id)) {
            return 4;
        }
        return 5;
    }

    private String weatherCode(CompanionEntity companion) {
        if (companion.getWorld().isThundering()) {
            return "thunder";
        }
        if (companion.getWorld().isRaining()) {
            return "rain";
        }
        return "clear";
    }

    private String formatPos(BlockPos pos) {
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    public record PerceptionResult(List<Entity> visibleEntities, List<SoundEvent> soundEvents) {
    }

    public record PerceptionStats(int visibleDetections, int soundDetections, int missedThreats) {
    }

    private record EntityScanResult(
        int nearbyHostiles,
        int nearbyPassiveAnimals,
        int nearbyVillagers,
        int nearbyDroppedItems,
        Optional<BlockPos> nearestPassiveAnimalPos,
        Optional<BlockPos> nearestDroppedItemPos
    ) {
    }

    private record BlockScanResult(
        List<String> interactableBlocks,
        int hazardBlocks,
        int cropBlocks,
        int farmlandBlocks,
        int containerBlocks,
        int workstationBlocks,
        Optional<BlockPos> nearestCropPos,
        Optional<BlockPos> nearestContainerPos,
        Optional<BlockPos> nearestWorkstationPos,
        Optional<BlockPos> nearestHazardPos
    ) {
    }

    // ═══════════════════════════════════════════════════════════════════════
    // Environment status (ported from EnvironmentStatusResolver)
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * Collect a list of environment status strings for the companion's current position.
     * Includes biome, altitude, light level, underwater, and hazard statuses.
     * (Ported from EnvironmentStatusResolver.collectStatuses)
     */
    public static List<String> collectEnvironmentStatuses(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null) return List.of();
        if (!(companion.getWorld() instanceof net.minecraft.server.world.ServerWorld world)) return List.of();
        BlockPos pos = companion.getBlockPos();
        List<String> statuses = new ArrayList<>();

        // Biome detection
        String biomePath = world.getBiome(pos)
            .getKey()
            .map(key -> key.getValue().getPath())
            .orElse("unknown");
        statuses.add("env:biome:" + biomePath);

        // Altitude
        int y = pos.getY();
        if (y < -32) statuses.add("env:altitude:deep_underground");
        else if (y < 0) statuses.add("env:altitude:underground");
        else if (y < 63) statuses.add("env:altitude:low");
        else if (y < 128) statuses.add("env:altitude:normal");
        else if (y < 200) statuses.add("env:altitude:high");
        else statuses.add("env:altitude:extreme_high");

        // Light level
        int blockLight = world.getLightLevel(net.minecraft.world.LightType.BLOCK, pos);
        int skyLight = world.getLightLevel(net.minecraft.world.LightType.SKY, pos);
        int effectiveLight = Math.max(blockLight, skyLight);
        if (effectiveLight <= 4) statuses.add("env:light:very_dark");
        else if (effectiveLight <= 7) statuses.add("env:light:dark");
        else statuses.add("env:light:bright");

        // Underwater
        if (world.getBlockState(pos).isOf(Blocks.WATER)) {
            statuses.add("env:underwater:submerged");
        }

        // Weather
        if (world.isThundering()) statuses.add("env:weather:thunder");
        else if (world.isRaining()) statuses.add("env:weather:rain");
        else statuses.add("env:weather:clear");

        // Time of day
        long timeOfDay = world.getTimeOfDay() % 24000;
        if (timeOfDay < 6000) statuses.add("env:time:morning");
        else if (timeOfDay < 12000) statuses.add("env:time:afternoon");
        else if (timeOfDay < 18000) statuses.add("env:time:evening");
        else statuses.add("env:time:night");

        // Fire hazard nearby
        for (BlockPos nearby : BlockPos.iterate(pos.add(-2, -1, -2), pos.add(2, 2, 2))) {
            BlockState nearbyState = world.getBlockState(nearby);
            if (nearbyState.isOf(Blocks.FIRE) || nearbyState.isOf(Blocks.LAVA)) {
                statuses.add("env:hazard:fire_nearby");
                break;
            }
        }

        // Temperature simulation
        int temperature = simulateTemperature(biomePath, timeOfDay, y);
        statuses.add("env:temperature:" + temperature);

        return statuses;
    }

    /**
     * Simulate temperature based on biome, time, and altitude.
     * (Ported from EnvironmentStatusResolver.simulateTemperature)
     */
    public static int simulateTemperature(String biomeId, long worldTimeTicks, int altitude) {
        String normalizedBiome = biomeId == null ? "" : biomeId.toLowerCase(Locale.ROOT);
        int baseTemperature;
        if (normalizedBiome.contains("desert") || normalizedBiome.contains("badlands")) {
            baseTemperature = 40;
        } else if (normalizedBiome.contains("snow") || normalizedBiome.contains("frozen") || normalizedBiome.contains("ice")) {
            baseTemperature = -2;
        } else if (normalizedBiome.contains("nether")) {
            baseTemperature = 8;
        } else if (normalizedBiome.contains("jungle")) {
            baseTemperature = 30;
        } else {
            baseTemperature = 20;
        }
        long timeOfDay = Math.floorMod(worldTimeTicks, 24000L);
        if (timeOfDay >= 12000) {
            baseTemperature -= 6; // night
        } else if (timeOfDay > 6000) {
            baseTemperature += 2; // afternoon
        }
        baseTemperature -= Math.max(0, altitude / 10);
        return baseTemperature;
    }
}
