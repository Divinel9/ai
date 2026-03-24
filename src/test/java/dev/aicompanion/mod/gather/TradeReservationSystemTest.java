package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeReservationSystemTest {
    @Test
    void testReserveResource() {
        TradeReservationSystem reservationSystem = new TradeReservationSystem();

        assertEquals(
            "trade:resource_reservation:item=wheat:quantity=32:purpose=emerald_farm:expiry=48000",
            reservationSystem.emitResourceCode(reservationSystem.reserveResource("wheat", 32, "emerald_farm"))
        );
    }
}
