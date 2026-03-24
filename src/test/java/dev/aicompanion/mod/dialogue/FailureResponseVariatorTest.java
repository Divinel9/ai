package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

final class FailureResponseVariatorTest {
    @Test void returnsKnownCode() { assertTrue(new FailureResponseVariator().selectVariant(new Random(1L)).startsWith("dialogue:failure:variant_")); }
    @Test void avoidsImmediateDuplicate() { FailureResponseVariator v = new FailureResponseVariator(); assertNotEquals(v.selectVariant(new Random(0L)), v.selectVariant(new Random(0L))); }
    @Test void hasFiveVariants() { assertTrue(new FailureResponseVariator().getVariantCount() >= 5); }
}
