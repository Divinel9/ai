package dev.aicompanion.mod.gather;

final class FarmingAnimalProofing {
    static final int REPAIR_PRIORITY_LOW = 1;
    static final int REPAIR_PRIORITY_MEDIUM = 2;
    static final int REPAIR_PRIORITY_HIGH = 3;

    record AnimalProofReport(boolean fenced, boolean gated) {}

    AnimalProofReport inspect(int missingSides, boolean hasGate) {
        return new AnimalProofReport(isProtected(Math.max(0, missingSides) == 0, hasGate, missingSides), hasGate);
    }

    boolean isProtected(boolean hasFence, boolean hasGate, int gapCount) {
        return hasFence && hasGate && Math.max(0, gapCount) == 0;
    }

    java.util.List<String> getVulnerabilities(boolean hasFence, boolean hasGate, int gaps) {
        java.util.List<String> vulnerabilities = new java.util.ArrayList<>();
        if (!hasFence) {
            vulnerabilities.add("missing_fence");
        }
        if (!hasGate) {
            vulnerabilities.add("missing_gate");
        }
        if (Math.max(0, gaps) > 0) {
            vulnerabilities.add("open_gap");
        }
        return vulnerabilities;
    }

    int getRepairPriority(int gapCount) {
        int normalizedGapCount = Math.max(0, gapCount);
        if (normalizedGapCount >= 3) {
            return REPAIR_PRIORITY_HIGH;
        }
        if (normalizedGapCount >= 1) {
            return REPAIR_PRIORITY_MEDIUM;
        }
        return REPAIR_PRIORITY_LOW;
    }

    String emitCode(AnimalProofReport report) {
        AnimalProofReport normalized = report == null ? new AnimalProofReport(false, false) : report;
        return "farm:animal_proof:fenced=" + normalized.fenced() + ":gated=" + normalized.gated();
    }

    String emitCode(boolean protected_, int gaps) {
        return "farm:animal_proof:protected=" + protected_ + ":gaps=" + Math.max(0, gaps);
    }
}
