package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.world.World;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class RelationshipSystemIntegratorTest {
    @Test
    void testRelationshipSystemTick() {
        World world = Mockito.mock(World.class);
        Mockito.when(world.isClient()).thenReturn(false);
        CompanionEntity companion = new CompanionEntity(EntityType.WOLF, world);
        String result = new RelationshipSystemIntegrator().tickRelationshipSystem(companion, 20L);
        assertTrue(result.contains("notify."));
    }
}
