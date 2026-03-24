package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeEconomyForecasterTest {
    @Test
    void testForecast() {
        TradeEconomyForecaster forecaster = new TradeEconomyForecaster();

        assertEquals("trade:forecast:days=5:balance=60", forecaster.emitCode(forecaster.forecast(40, 4.0D, 5), 5));
    }
}
