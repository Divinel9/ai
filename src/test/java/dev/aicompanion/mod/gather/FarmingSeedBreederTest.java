package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingSeedBreederTest {
    @Test
    void testEvaluateBreedingPotential() {
        FarmingSeedBreeder breeder = new FarmingSeedBreeder();
        FarmingSeedBreeder.BreedingPotential same = breeder.evaluateBreedingPotential("wheat", "wheat");
        FarmingSeedBreeder.BreedingPotential mixed = breeder.evaluateBreedingPotential("carrot", "potato");

        assertEquals("wheat", same.resultType());
        assertEquals("root_mix", mixed.resultType());
        assertEquals("farm:seed_breeding:a=carrot:b=potato:rate=0.40:result=root_mix", breeder.emitCode(mixed));
    }
}
