package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.nbt.NbtCompound;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Manage context switches between tasks.
 * Save state, restore state. Minimize transition cost.
 */
public final class ContextSwitchManager {

    private static final int MAX_SAVED_CONTEXTS = 8;
    private static final int SWITCH_COST_TICKS = 20;

    private final Deque<SavedContext> contextStack = new ArrayDeque<>();
    private String activeContext = "idle";
    private int switchCooldown;
    private int totalSwitches;

    public void tick(CompanionEntity companion) {
        try {
            if (this.switchCooldown > 0) {
                this.switchCooldown--;
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[ContextSwitchManager] Swallowed exception", e); // silently handle
        }
    }

    public String saveAndSwitch(CompanionEntity companion, String newContext) {
        try {
            if (this.switchCooldown > 0) {
                return "context:cooldown";
            }

            // Save current context
            SavedContext saved = new SavedContext(
                this.activeContext,
                companion.getBlockPos().getX(),
                companion.getBlockPos().getY(),
                companion.getBlockPos().getZ(),
                companion.getWorld().getTime()
            );

            this.contextStack.push(saved);
            if (this.contextStack.size() > MAX_SAVED_CONTEXTS) {
                this.contextStack.removeLast();
            }

            this.activeContext = newContext;
            this.switchCooldown = SWITCH_COST_TICKS;
            this.totalSwitches++;

            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "context:switch:" + saved.name() + "->" + newContext);
            return "context:switched";
        } catch (Exception e) {
            return "context:error";
        }
    }

    public String restorePrevious(CompanionEntity companion) {
        try {
            if (this.contextStack.isEmpty()) {
                return "context:no_saved";
            }

            if (this.switchCooldown > 0) {
                return "context:cooldown";
            }

            SavedContext restored = this.contextStack.pop();
            String previous = this.activeContext;
            this.activeContext = restored.name();
            this.switchCooldown = SWITCH_COST_TICKS;
            this.totalSwitches++;

            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "context:restored:" + previous + "->" + restored.name());
            return "context:restored";
        } catch (Exception e) {
            return "context:error";
        }
    }

    public String evaluate(CompanionEntity companion) {
        try {
            companion.getBehaviorSettings().setLastWorkCycleSummary(
                "context:active=" + this.activeContext + ":saved=" + this.contextStack.size());
            return "context:ok";
        } catch (Exception e) {
            return "context:error";
        }
    }

    public String getActiveContext() {
        return this.activeContext;
    }

    public int getSavedContextCount() {
        return this.contextStack.size();
    }

    public int getTotalSwitches() {
        return this.totalSwitches;
    }

    public boolean isOnCooldown() {
        return this.switchCooldown > 0;
    }

    public Optional<SavedContext> peekSaved() {
        return this.contextStack.isEmpty() ? Optional.empty() : Optional.of(this.contextStack.peek());
    }

    public void reset() {
        this.contextStack.clear();
        this.activeContext = "idle";
        this.switchCooldown = 0;
    }

    public record SavedContext(String name, int x, int y, int z, long savedTick) {}
}
