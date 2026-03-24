package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.combat.strategy.MultiTargetCombat;
import java.util.Collections;
import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.EntityType;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class MultiTargetCombatTest {
    @Test void testMultiThreatEval() {
        MultiTargetCombat combat = new MultiTargetCombat();
        assertEquals("focus_fire", combat.evaluateMultiThreat(Collections.nCopies(3, (LivingEntity) null)));
        assertEquals("funnel", combat.evaluateMultiThreat(Collections.nCopies(4, (LivingEntity) null)));
        assertEquals("retreat", combat.evaluateMultiThreat(Collections.nCopies(6, (LivingEntity) null)));
        assertEquals("single_target", combat.evaluateMultiThreat(Collections.emptyList()));
    }

    @Test
    void mixedThreatsPrioritizeRangedTargets() {
        LivingEntity ranged = Mockito.mock(LivingEntity.class);
        LivingEntity melee = Mockito.mock(LivingEntity.class);
        Mockito.doReturn(EntityType.SKELETON).when(ranged).getType();
        Mockito.doReturn(EntityType.ZOMBIE).when(melee).getType();

        assertEquals("focus_ranged", new MultiTargetCombat().evaluateMultiThreat(List.of(ranged, melee)));
    }
}
