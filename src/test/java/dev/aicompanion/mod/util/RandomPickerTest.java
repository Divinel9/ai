package dev.aicompanion.mod.util;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import java.util.List;
final class RandomPickerTest {
    @Test void picksFromList() { assertNotNull(RandomPicker.pick(List.of("a", "b", "c"))); }
    @Test void rangeInBounds() { int v = RandomPicker.range(5, 10); assertTrue(v >= 5 && v <= 10); }
    @Test void chanceWorks() { int hits = 0; for(int i=0;i<1000;i++) if(RandomPicker.chance(0.5)) hits++; assertTrue(hits > 300 && hits < 700); }
}
