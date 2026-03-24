package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Map;

final class TradeReservationSystem {
    static final int MAX_RESERVATIONS = 10;
    static final int RESERVATION_EXPIRE_TICKS = 48000;
    static final int ADVANCE_BOOKING_TICKS = 2000;

    record Reservation(String merchantId, String item, int count) {}
    record ResourceReservation(String itemType, int quantity, String purpose, int expiryTicks) {}

    private final Map<String, Reservation> reservations = new HashMap<>();

    void reserve(String merchantId, String item, int count) {
        if (this.reservations.size() >= MAX_RESERVATIONS && !this.reservations.containsKey(normalize(merchantId))) {
            String oldest = this.reservations.keySet().stream().findFirst().orElse(null);
            if (oldest != null) {
                this.reservations.remove(oldest);
            }
        }
        this.reservations.put(normalize(merchantId), new Reservation(normalize(merchantId), normalize(item), Math.max(0, count)));
    }

    Reservation get(String merchantId) {
        return this.reservations.get(normalize(merchantId));
    }

    ResourceReservation reserveResource(String itemType, int quantity, String purpose) {
        return new ResourceReservation(
            normalize(itemType),
            Math.max(0, quantity),
            normalize(purpose),
            RESERVATION_EXPIRE_TICKS
        );
    }

    String emitCode(String merchantId) {
        Reservation reservation = get(merchantId);
        if (reservation == null) {
            return "trade:reservation:merchant=" + normalize(merchantId) + ":item=none:count=0";
        }
        return "trade:reservation:merchant=" + reservation.merchantId() + ":item=" + reservation.item() + ":count=" + reservation.count();
    }

    String emitResourceCode(ResourceReservation reservation) {
        ResourceReservation safeReservation = reservation == null
            ? new ResourceReservation("unknown", 0, "trade", RESERVATION_EXPIRE_TICKS)
            : reservation;
        return "trade:resource_reservation:item="
            + safeReservation.itemType()
            + ":quantity="
            + safeReservation.quantity()
            + ":purpose="
            + safeReservation.purpose()
            + ":expiry="
            + safeReservation.expiryTicks();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
