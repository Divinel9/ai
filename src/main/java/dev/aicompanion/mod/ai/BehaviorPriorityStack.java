package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.Optional;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Priority stack for behaviors. Push/pop with priority override and timeout expiry.
 */
public final class BehaviorPriorityStack {

    private static final int MAX_STACK_SIZE = 16;

    private final Deque<BehaviorEntry> stack = new ArrayDeque<>();

    public void tick(CompanionEntity companion) {
        try {
            long gameTime = companion.getWorld().getTime();
            expireEntries(gameTime);

            Optional<BehaviorEntry> top = peek();
            if (top.isPresent()) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "behavior_stack:active=" + top.get().name());
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[BehaviorPriorityStack] Swallowed exception", e); // silently handle
        }
    }

    public void push(String name, int priority, long timeoutTick) {
        try {
            if (this.stack.size() >= MAX_STACK_SIZE) {
                removeLowestPriority();
            }

            Optional<BehaviorEntry> current = peek();
            if (current.isPresent() && current.get().priority() > priority) {
                // Insert below current top
                BehaviorEntry top = this.stack.pop();
                this.stack.push(new BehaviorEntry(name, priority, timeoutTick));
                this.stack.push(top);
            } else {
                this.stack.push(new BehaviorEntry(name, priority, timeoutTick));
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[BehaviorPriorityStack] Swallowed exception", e); // silently handle
        }
    }

    public void pushOverride(String name, int priority, long timeoutTick) {
        this.stack.push(new BehaviorEntry(name, priority, timeoutTick));
    }

    public Optional<BehaviorEntry> pop() {
        if (this.stack.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(this.stack.pop());
    }

    public Optional<BehaviorEntry> peek() {
        if (this.stack.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(this.stack.peek());
    }

    public int size() {
        return this.stack.size();
    }

    public boolean isEmpty() {
        return this.stack.isEmpty();
    }

    public void clear() {
        this.stack.clear();
    }

    public boolean contains(String name) {
        for (BehaviorEntry entry : this.stack) {
            if (entry.name().equals(name)) {
                return true;
            }
        }
        return false;
    }

    public void remove(String name) {
        this.stack.removeIf(e -> e.name().equals(name));
    }

    private void expireEntries(long currentTick) {
        this.stack.removeIf(e -> e.timeoutTick() > 0 && currentTick >= e.timeoutTick());
    }

    private void removeLowestPriority() {
        if (this.stack.isEmpty()) return;
        BehaviorEntry lowest = null;
        for (BehaviorEntry entry : this.stack) {
            if (lowest == null || entry.priority() < lowest.priority()) {
                lowest = entry;
            }
        }
        if (lowest != null) {
            this.stack.remove(lowest);
        }
    }

    public record BehaviorEntry(String name, int priority, long timeoutTick) {}
}
