package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class UtilityBannerDesignerTest {
    @Test
    void testDesignBanner() {
        UtilityBannerDesigner designer = new UtilityBannerDesigner();
        assertEquals("utility:banner:layers=2:pattern=stripe:color=blue", designer.designBanner(List.of("stripe", "flower"), List.of("blue", "white")));
    }
}
