package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import org.junit.jupiter.api.Test;

final class AutonomousGoalEngineTest {

    enum GoalStatus { ACTIVE, COMPLETED, ABANDONED }

    static final class Goal {
        final String id;
        float progress;
        GoalStatus status;

        Goal(String id) {
            this.id = id;
            this.progress = 0.0F;
            this.status = GoalStatus.ACTIVE;
        }

        void advance(float amount) {
            if (status == GoalStatus.ACTIVE) {
                progress = Math.min(1.0F, progress + amount);
                if (progress >= 1.0F) {
                    status = GoalStatus.COMPLETED;
                }
            }
        }

        void abandon() { status = GoalStatus.ABANDONED; }
    }

    static final class GoalEngine {
        private final List<Goal> goals = new ArrayList<>();

        void addGoal(String id) {
            if (goals.stream().noneMatch(g -> g.id.equals(id) && g.status == GoalStatus.ACTIVE)) {
                goals.add(new Goal(id));
            }
        }

        Optional<Goal> activeGoal(String id) {
            return goals.stream().filter(g -> g.id.equals(id) && g.status == GoalStatus.ACTIVE).findFirst();
        }

        long completedCount() {
            return goals.stream().filter(g -> g.status == GoalStatus.COMPLETED).count();
        }

        long abandonedCount() {
            return goals.stream().filter(g -> g.status == GoalStatus.ABANDONED).count();
        }

        void writeNbt(NbtCompound nbt) {
            NbtList list = new NbtList();
            for (Goal g : goals) {
                NbtCompound entry = new NbtCompound();
                entry.putString("Id", g.id);
                entry.putFloat("Progress", g.progress);
                entry.putString("Status", g.status.name());
                list.add(entry);
            }
            nbt.put("Goals", list);
        }

        void readNbt(NbtCompound nbt) {
            goals.clear();
            NbtList list = nbt.getList("Goals", 10);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound entry = list.getCompound(i);
                Goal g = new Goal(entry.getString("Id"));
                g.progress = entry.getFloat("Progress");
                g.status = GoalStatus.valueOf(entry.getString("Status"));
                goals.add(g);
            }
        }
    }

    @Test
    void addProgressAndCompleteGoal() {
        GoalEngine engine = new GoalEngine();
        engine.addGoal("gather_wood");

        Goal goal = engine.activeGoal("gather_wood").orElseThrow();
        goal.advance(0.5F);
        assertEquals(0.5F, goal.progress, 0.01F);

        goal.advance(0.6F);
        assertEquals(GoalStatus.COMPLETED, goal.status);
        assertEquals(1, engine.completedCount());
    }

    @Test
    void abandonGoalDoesNotCount() {
        GoalEngine engine = new GoalEngine();
        engine.addGoal("explore");

        engine.activeGoal("explore").orElseThrow().abandon();

        assertTrue(engine.activeGoal("explore").isEmpty());
        assertEquals(1, engine.abandonedCount());
        assertEquals(0, engine.completedCount());
    }

    @Test
    void nbtPersistence() {
        GoalEngine engine = new GoalEngine();
        engine.addGoal("mine_diamond");
        engine.activeGoal("mine_diamond").orElseThrow().advance(0.7F);

        NbtCompound nbt = new NbtCompound();
        engine.writeNbt(nbt);

        GoalEngine restored = new GoalEngine();
        restored.readNbt(nbt);

        Goal restoredGoal = restored.activeGoal("mine_diamond").orElseThrow();
        assertEquals(0.7F, restoredGoal.progress, 0.01F);
        assertEquals(GoalStatus.ACTIVE, restoredGoal.status);
    }

    @Test
    void duplicateActiveGoalNotAdded() {
        GoalEngine engine = new GoalEngine();
        engine.addGoal("patrol");
        engine.addGoal("patrol");

        NbtCompound nbt = new NbtCompound();
        engine.writeNbt(nbt);
        assertEquals(1, nbt.getList("Goals", 10).size());
    }
}
