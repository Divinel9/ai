package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.CombatMode;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class CombatRelationshipTest {
    @Test
    void defensiveSurvivedBoostsTrustByThree() {
        RelationshipState state = new RelationshipState();
        int before = state.trust();
        state.onCombatComplete(CombatMode.DEFENSIVE, true, 1);
        assertEquals(before + 3, state.trust());
    }

    @Test
    void balancedSurvivedBoostsTrustByTwoCoopByOne() {
        RelationshipState state = new RelationshipState();
        int trustBefore = state.trust();
        int coopBefore = state.cooperation();
        state.onCombatComplete(CombatMode.BALANCED, true, 1);
        assertEquals(trustBefore + 2, state.trust());
        assertEquals(coopBefore + 1, state.cooperation());
    }

    @Test
    void aggressiveSurvivedBoostsTrustByOneCoopByOne() {
        RelationshipState state = new RelationshipState();
        int trustBefore = state.trust();
        int coopBefore = state.cooperation();
        state.onCombatComplete(CombatMode.AGGRESSIVE, true, 1);
        assertEquals(trustBefore + 1, state.trust());
        assertEquals(coopBefore + 1, state.cooperation());
    }

    @Test
    void failedCombatDecreasesTrustAndCoop() {
        RelationshipState state = new RelationshipState();
        int trustBefore = state.trust();
        int coopBefore = state.cooperation();
        state.onCombatComplete(CombatMode.BALANCED, false, 0);
        assertEquals(trustBefore - 1, state.trust());
        assertEquals(coopBefore - 1, state.cooperation());
    }

    @Test
    void trustNeverGoesBelowZero() {
        RelationshipState state = stateWith(0, 5, 0);
        state.onCombatComplete(CombatMode.DEFENSIVE, false, 0);
        assertEquals(0, state.trust());
        assertEquals(0, state.cooperation());
    }

    @Test
    void trustNeverExceedsHundred() {
        RelationshipState state = stateWith(100, 50, 99);
        state.onCombatComplete(CombatMode.DEFENSIVE, true, 10);
        assertEquals(100, state.trust());
    }

    @Test
    void fiveDefeatsGivesExtraCooperation() {
        RelationshipState state = new RelationshipState();
        int coopBefore = state.cooperation();
        state.onCombatComplete(CombatMode.BALANCED, true, 5);
        assertEquals(coopBefore + 2, state.cooperation());
    }

    @Test
    void tenDefeatsGivesExtraTrust() {
        RelationshipState state = new RelationshipState();
        int trustBefore = state.trust();
        state.onCombatComplete(CombatMode.BALANCED, true, 10);
        assertEquals(trustBefore + 3, state.trust());
    }

    @Test
    void fourDefeatsNoBonus() {
        RelationshipState state = new RelationshipState();
        int trustBefore = state.trust();
        int coopBefore = state.cooperation();
        state.onCombatComplete(CombatMode.AGGRESSIVE, true, 4);
        assertEquals(trustBefore + 1, state.trust());
        assertEquals(coopBefore + 1, state.cooperation());
    }

    @Test
    void survivedAlwaysIncreasesFamiliarity() {
        RelationshipState state = new RelationshipState();
        int before = state.familiarity();
        state.onCombatComplete(CombatMode.AGGRESSIVE, true, 0);
        assertEquals(before + 1, state.familiarity());
    }

    @Test
    void failedCombatDoesNotChangeFamiliarity() {
        RelationshipState state = new RelationshipState();
        int before = state.familiarity();
        state.onCombatComplete(CombatMode.DEFENSIVE, false, 0);
        assertEquals(before, state.familiarity());
    }

    @Test
    void onCommandAcceptedStillWorks() {
        RelationshipState state = new RelationshipState();
        int before = state.familiarity();
        state.onCommandAccepted();
        assertEquals(before + 1, state.familiarity());
    }

    @Test
    void combatCompleteLogsRelationshipEvent() {
        RelationshipState state = new RelationshipState();

        state.onCombatComplete(CombatMode.BALANCED, true, 2);

        assertEquals(1, state.recentEvents(5).size());
        assertEquals("combat_complete", state.recentEvents(1).getFirst().eventType());
    }

    @Test
    void milestoneCodeUpdatesWhenLevelChanges() {
        RelationshipState state = stateWith(95, 80, 65);

        state.onCombatComplete(CombatMode.DEFENSIVE, true, 10);

        assertTrue(state.lastMilestoneCode().startsWith("relationship:level_up:"));
    }

    @Test
    void noMilestoneRecordedWhenLevelUnchanged() {
        RelationshipState state = new RelationshipState();

        state.onCombatComplete(CombatMode.AGGRESSIVE, true, 1);

        assertFalse(state.lastMilestoneCode().startsWith("relationship:level_up:"));
    }

    private static RelationshipState stateWith(int trust, int familiarity, int cooperation) {
        RelationshipState state = new RelationshipState();
        NbtCompound nbt = new NbtCompound();
        nbt.putInt("Trust", trust);
        nbt.putInt("Familiarity", familiarity);
        nbt.putInt("Cooperation", cooperation);
        state.readNbt(nbt);
        return state;
    }
}
