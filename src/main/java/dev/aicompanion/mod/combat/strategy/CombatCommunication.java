package dev.aicompanion.mod.combat.strategy;

public final class CombatCommunication {
    static final String STATUS_COMBAT_PREFIX = "combat:status:";
    private static final String REPORT_FAST_CLEAN = "combat.report_fast_clean";
    private static final String REPORT_HARD_FIGHT = "combat.report_hard_fight";
    private static final String REPORT_NEED_SUPPORT = "combat.report_need_support";
    private static final String REPORT_STALEMATE = "combat.report_stalemate";
    private static final int QUICK_FIGHT_TICKS = 200;
    private static final int LONG_FIGHT_TICKS = 800;
    private static final int HIGH_DAMAGE_TAKEN = 10;

    public String reportCombatStatus(CombatState state) {
        CombatState resolved = state == null ? CombatState.ENGAGING : state;
        return STATUS_COMBAT_PREFIX + resolved.name().toLowerCase();
    }

    public String generateCombatReport(int kills, int damageTaken, int damageDealt, long durationTicks) {
        if (kills > 0 && damageTaken <= 2 && durationTicks <= QUICK_FIGHT_TICKS) {
            return REPORT_FAST_CLEAN + ":kills=" + kills;
        }
        if (damageTaken >= HIGH_DAMAGE_TAKEN) {
            return REPORT_NEED_SUPPORT + ":damage_taken=" + damageTaken;
        }
        if (kills > 0 || damageDealt > damageTaken) {
            return REPORT_HARD_FIGHT + ":kills=" + kills + ":damage=" + damageDealt;
        }
        if (durationTicks >= LONG_FIGHT_TICKS) {
            return REPORT_STALEMATE + ":duration=" + durationTicks;
        }
        return REPORT_HARD_FIGHT + ":kills=" + kills + ":damage=" + damageDealt;
    }

    public enum CombatState {
        ENGAGING,
        RETREATING,
        NEED_HELP,
        ALL_CLEAR
    }
}
