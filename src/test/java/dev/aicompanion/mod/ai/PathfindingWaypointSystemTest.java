package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class PathfindingWaypointSystemTest {

    /** Lightweight waypoint system under test. */
    static final class WaypointSystem {
        private final List<Waypoint> waypoints = new ArrayList<>();

        record Waypoint(String name, BlockPos position) {}

        void addWaypoint(String name, BlockPos pos) {
            waypoints.removeIf(w -> w.name().equals(name));
            waypoints.add(new Waypoint(name, pos));
        }

        boolean removeWaypoint(String name) {
            return waypoints.removeIf(w -> w.name().equals(name));
        }

        Optional<Waypoint> findNearest(BlockPos origin, double maxRange) {
            double maxRangeSq = maxRange * maxRange;
            return waypoints.stream()
                .filter(w -> distSq(w.position(), origin) <= maxRangeSq)
                .min((a, b) -> Double.compare(distSq(a.position(), origin), distSq(b.position(), origin)));
        }

        private static double distSq(BlockPos a, BlockPos b) {
            double dx = a.getX() - b.getX();
            double dy = a.getY() - b.getY();
            double dz = a.getZ() - b.getZ();
            return dx * dx + dy * dy + dz * dz;
        }

        int size() { return waypoints.size(); }

        List<Waypoint> all() { return List.copyOf(waypoints); }

        void writeNbt(NbtCompound nbt) {
            NbtList list = new NbtList();
            for (Waypoint wp : waypoints) {
                NbtCompound entry = new NbtCompound();
                entry.putString("Name", wp.name());
                entry.putInt("X", wp.position().getX());
                entry.putInt("Y", wp.position().getY());
                entry.putInt("Z", wp.position().getZ());
                list.add(entry);
            }
            nbt.put("Waypoints", list);
        }

        void readNbt(NbtCompound nbt) {
            waypoints.clear();
            NbtList list = nbt.getList("Waypoints", 10);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound entry = list.getCompound(i);
                waypoints.add(new Waypoint(
                    entry.getString("Name"),
                    new BlockPos(entry.getInt("X"), entry.getInt("Y"), entry.getInt("Z"))));
            }
        }
    }

    @Test
    void addAndRemoveWaypoints() {
        WaypointSystem system = new WaypointSystem();
        system.addWaypoint("home", new BlockPos(0, 64, 0));
        system.addWaypoint("mine", new BlockPos(100, 30, 100));

        assertEquals(2, system.size());

        assertTrue(system.removeWaypoint("home"));
        assertEquals(1, system.size());
        assertFalse(system.removeWaypoint("home"));
    }

    @Test
    void findNearestWaypointWithinRange() {
        WaypointSystem system = new WaypointSystem();
        system.addWaypoint("close", new BlockPos(5, 64, 5));
        system.addWaypoint("far", new BlockPos(200, 64, 200));

        Optional<WaypointSystem.Waypoint> nearest = system.findNearest(new BlockPos(0, 64, 0), 50.0);

        assertTrue(nearest.isPresent());
        assertEquals("close", nearest.get().name());
        assertTrue(system.findNearest(new BlockPos(0, 64, 0), 2.0).isEmpty());
    }

    @Test
    void nbtRoundTrip() {
        WaypointSystem system = new WaypointSystem();
        system.addWaypoint("base", new BlockPos(10, 64, 20));
        system.addWaypoint("farm", new BlockPos(30, 64, 40));

        NbtCompound nbt = new NbtCompound();
        system.writeNbt(nbt);

        WaypointSystem restored = new WaypointSystem();
        restored.readNbt(nbt);

        assertEquals(2, restored.size());
        assertEquals("base", restored.all().get(0).name());
        assertEquals(new BlockPos(30, 64, 40), restored.all().get(1).position());
    }

    @Test
    void duplicateNameReplacesExisting() {
        WaypointSystem system = new WaypointSystem();
        system.addWaypoint("home", new BlockPos(0, 64, 0));
        system.addWaypoint("home", new BlockPos(50, 64, 50));

        assertEquals(1, system.size());
        assertEquals(new BlockPos(50, 64, 50), system.all().get(0).position());
    }
}
