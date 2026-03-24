package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

final class SuccessResponseVariatorTest {
    @Test void returnsKnownCode() { assertTrue(new SuccessResponseVariator().selectVariant(new Random(1L)).startsWith("dialogue:success:variant_")); }
    @Test void avoidsImmediateDuplicate() { SuccessResponseVariator v = new SuccessResponseVariator(); assertNotEquals(v.selectVariant(new Random(0L)), v.selectVariant(new Random(0L))); }
    @Test void hasFiveVariants() { assertTrue(new SuccessResponseVariator().getVariantCount() >= 5); }
}
