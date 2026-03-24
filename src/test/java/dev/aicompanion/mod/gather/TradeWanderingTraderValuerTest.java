package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class TradeWanderingTraderValuerTest {
    @Test
    void testEvaluateOffers() {
        TradeWanderingTraderValuer valuer = new TradeWanderingTraderValuer();

        assertEquals(
            "trade:wandering_value:valuable=2:best=slime_ball",
            valuer.emitCode(valuer.evaluateOffers(List.of("slime_ball", "sea_pickle", "coral_fan")))
        );
    }
}
