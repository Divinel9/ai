package dev.aicompanion.mod.observation;

public record PortalStatusObserver(String portalType, boolean active, String destination, String risk) {
    public PortalStatusObserver {
        portalType = ObservationAdapterSupport.normalizeToken(portalType);
        destination = destination == null || destination.isBlank() ? "unknown" : destination;
        risk = risk == null || risk.isBlank() ? "low" : risk;
    }

    public static PortalStatusObserver observe(String portalType, boolean hasFrame, boolean hasEye, boolean firstVisit, boolean prepared) {
        dev.aicompanion.mod.observation.scanner.PortalDetector detector = new dev.aicompanion.mod.observation.scanner.PortalDetector();
        String normalized = ObservationAdapterSupport.normalizeToken(portalType);
        boolean active = detector.isActive(normalized, hasFrame, hasEye);
        return new PortalStatusObserver(normalized, active, detector.getDestination(normalized), detector.classifyRisk(normalized, firstVisit, prepared));
    }

    public String summary() {
        return "type=" + this.portalType + ",active=" + this.active + ",dest=" + this.destination + ",risk=" + this.risk;
    }

    public String statusCode() {
        return "observation:portal_status:type=" + this.portalType
            + ":active=" + this.active
            + ":destination=" + this.destination
            + ":risk=" + this.risk;
    }
}
