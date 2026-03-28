package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.math.BlockPos;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Waypoint-based navigation system.
 * Stores named waypoints (home, mine, farm, etc.) and navigates between them.
 */
public final class PathfindingWaypointSystem {
    private static final int MAX_WAYPOINTS = 64;
    private static final double ARRIVAL_DISTANCE_SQ = 4.0D;
    private static final double NAVIGATION_SPEED = 1.0D;
    private static final long DISCOVERY_COOLDOWN_TICKS = 200L;
    private static final String NBT_KEY_WAYPOINTS = "pathfinding_waypoints";
    private static final String NBT_KEY_NAME = "Name";
    private static final String NBT_KEY_POS = "Pos";
    private static final String NBT_KEY_CATEGORY = "Category";

    private final Map<String, Waypoint> waypoints = new LinkedHashMap<>();
    private String activeTarget;
    private long lastDiscoveryTick;

    public int registerWaypoint(String name, BlockPos pos, String category) {
        try {
            if (name == null || name.isBlank() || pos == null) {
                return -1;
            }
            if (waypoints.size() >= MAX_WAYPOINTS && !waypoints.containsKey(name)) {
                return -2;
            }
            waypoints.put(name, new Waypoint(name, pos, category == null ? "generic" : category));
            return 0;
        } catch (Exception e) {
            return -99;
        }
    }

    public int removeWaypoint(String name) {
        try {
            if (name == null || !waypoints.containsKey(name)) {
                return -1;
            }
            waypoints.remove(name);
            if (name.equals(activeTarget)) {
                activeTarget = null;
            }
            return 0;
        } catch (Exception e) {
            return -99;
        }
    }

    public Optional<Waypoint> getWaypoint(String name) {
        if (name == null) return Optional.empty();
        return Optional.ofNullable(waypoints.get(name));
    }

    public Map<String, Waypoint> getAllWaypoints() {
        return Collections.unmodifiableMap(waypoints);
    }

    public int navigateTo(CompanionEntity companion, String waypointName) {
        try {
            if (companion == null || waypointName == null) return -1;
            Waypoint wp = waypoints.get(waypointName);
            if (wp == null) return -2;
            activeTarget = waypointName;
            companion.getNavigation().startMovingTo(
                wp.pos().getX() + 0.5D, wp.pos().getY(), wp.pos().getZ() + 0.5D, NAVIGATION_SPEED);
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "waypoint:navigating:target=" + waypointName);
            return 0;
        } catch (Exception e) {
            return -99;
        }
    }

    public int tick(CompanionEntity companion) {
        try {
            if (companion == null || activeTarget == null) return 0;
            Waypoint wp = waypoints.get(activeTarget);
            if (wp == null) {
                activeTarget = null;
                return -1;
            }
            double distSq = companion.getBlockPos().getSquaredDistance(wp.pos());
            if (distSq <= ARRIVAL_DISTANCE_SQ) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "waypoint:arrived:target=" + activeTarget);
                activeTarget = null;
                return 1;
            }
            if (companion.getNavigation().isIdle()) {
                companion.getNavigation().startMovingTo(
                    wp.pos().getX() + 0.5D, wp.pos().getY(), wp.pos().getZ() + 0.5D, NAVIGATION_SPEED);
            }
            return 0;
        } catch (Exception e) {
            return -99;
        }
    }

    public int tryAutoDiscover(CompanionEntity companion) {
        try {
            if (companion == null || companion.getWorld() == null) return -1;
            long gameTime = companion.getWorld().getTime();
            if (gameTime - lastDiscoveryTick < DISCOVERY_COOLDOWN_TICKS) return 0;
            lastDiscoveryTick = gameTime;

            BlockPos pos = companion.getBlockPos();
            if (!waypoints.containsKey("spawn") && pos.getY() > 60) {
                registerWaypoint("spawn", pos, "shelter");
            }
            return 0;
        } catch (Exception e) {
            return -99;
        }
    }

    public String getActiveTarget() {
        return activeTarget;
    }

    public void writeNbt(NbtCompound root) {
        try {
            NbtList list = new NbtList();
            for (Waypoint wp : waypoints.values()) {
                NbtCompound entry = new NbtCompound();
                entry.putString(NBT_KEY_NAME, wp.name());
                entry.putLong(NBT_KEY_POS, wp.pos().asLong());
                entry.putString(NBT_KEY_CATEGORY, wp.category());
                list.add(entry);
            }
            root.put(NBT_KEY_WAYPOINTS, list);
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[PathfindingWaypointSystem] Swallowed exception", ignored); // NBT write is non-critical
        }
    }

    public void readNbt(NbtCompound root) {
        try {
            waypoints.clear();
            if (!root.contains(NBT_KEY_WAYPOINTS, NbtElement.LIST_TYPE)) return;
            NbtList list = root.getList(NBT_KEY_WAYPOINTS, NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size() && i < MAX_WAYPOINTS; i++) {
                NbtCompound entry = list.getCompound(i);
                String name = entry.getString(NBT_KEY_NAME);
                BlockPos pos = BlockPos.fromLong(entry.getLong(NBT_KEY_POS));
                String category = entry.getString(NBT_KEY_CATEGORY);
                waypoints.put(name, new Waypoint(name, pos, category));
            }
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[PathfindingWaypointSystem] Swallowed exception", ignored); // NBT read is non-critical
        }
    }

    public record Waypoint(String name, BlockPos pos, String category) {}
}
