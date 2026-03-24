package dev.aicompanion.mod.gather;

final class TradeInterruptHandler {
    static final int TRADE_RESUME_DELAY_TICKS = 60;

    record InterruptDecision(String interruptType, String currentTrade, String action, int resumeDelay) {}

    InterruptDecision handleInterrupt(String interruptType, String currentTrade) {
        String normalizedInterrupt = normalize(interruptType);
        String action = "resume";
        int delay = TRADE_RESUME_DELAY_TICKS;
        if ("hostile".equals(normalizedInterrupt) || "danger".equals(normalizedInterrupt)) {
            action = "abort";
            delay = 0;
        } else if ("player_call".equals(normalizedInterrupt)) {
            action = "pause";
        }
        return new InterruptDecision(normalizedInterrupt, normalize(currentTrade), action, delay);
    }

    String emitCode(InterruptDecision decision) {
        InterruptDecision safeDecision = decision == null ? new InterruptDecision("none", "trade", "resume", TRADE_RESUME_DELAY_TICKS) : decision;
        return "trade:interrupt:type="
            + safeDecision.interruptType()
            + ":trade="
            + safeDecision.currentTrade()
            + ":action="
            + safeDecision.action()
            + ":delay="
            + safeDecision.resumeDelay();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "none" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
