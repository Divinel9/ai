package dev.aicompanion.mod.event;

/**
 * Fired when the trust level between companion and player changes.
 * Contains the previous and new trust values and the cause of the change.
 */
public final class RelationshipChangeEvent extends CompanionEvent {
    private final double previousTrust;
    private final double newTrust;
    private final String cause;

    public RelationshipChangeEvent(String source, double previousTrust, double newTrust, String cause) {
        super(source, "relationship_change", false);
        this.previousTrust = previousTrust;
        this.newTrust = newTrust;
        this.cause = cause;
    }

    public double getPreviousTrust() {
        return this.previousTrust;
    }

    public double getNewTrust() {
        return this.newTrust;
    }

    public String getCause() {
        return this.cause;
    }

    public double getTrustDelta() {
        return this.newTrust - this.previousTrust;
    }

    public boolean isIncrease() {
        return this.newTrust > this.previousTrust;
    }

    @Override
    public String toString() {
        return "RelationshipChangeEvent[trust=" + this.previousTrust + " -> " + this.newTrust
                + ", cause=" + this.cause + "]";
    }
}
