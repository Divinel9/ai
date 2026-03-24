package dev.aicompanion.mod.combat;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public final class CombatEnviroDamageTracker {
    private final Deque<DamageEvent> events = new ArrayDeque<>();

    public DamageEvent record(String damageType, float amount, long gameTick) {
        DamageEvent event = new DamageEvent(damageType == null ? "unknown" : damageType, Math.max(0.0F, amount), gameTick);
        this.events.addLast(event);
        while (this.events.size() > 20) {
            this.events.removeFirst();
        }
        return event;
    }

    public float totalDamage() {
        float sum = 0.0F;
        for (DamageEvent event : this.events) {
            sum += event.amount();
        }
        return sum;
    }

    public List<DamageEvent> recent() {
        return List.copyOf(this.events);
    }

    public record DamageEvent(String damageType, float amount, long gameTick) {
    }
}
