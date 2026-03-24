package dev.aicompanion.mod.gather;

final class TradeHeroDiscountTracker {
    static final long HERO_EFFECT_DURATION_TICKS = 48000L;
    static final double HERO_DISCOUNT_RATIO = 0.3D;
    static final int EFFECT_CHECK_INTERVAL = 200;

    record HeroDiscountStatus(boolean active, long remainingTicks) {}

    HeroDiscountStatus trackHeroDiscount(boolean hasHeroEffect, long effectDuration) {
        if (!hasHeroEffect) {
            return new HeroDiscountStatus(false, 0L);
        }
        long remaining = Math.min(HERO_EFFECT_DURATION_TICKS, Math.max(0L, effectDuration));
        return new HeroDiscountStatus(true, remaining);
    }

    double discountRatio(HeroDiscountStatus status) {
        return status != null && status.active() ? HERO_DISCOUNT_RATIO : 0.0D;
    }

    String emitCode(HeroDiscountStatus status) {
        HeroDiscountStatus safeStatus = status == null ? new HeroDiscountStatus(false, 0L) : status;
        return "trade:hero_discount:active="
            + safeStatus.active()
            + ":remaining="
            + safeStatus.remainingTicks();
    }
}
