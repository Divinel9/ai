package dev.aicompanion.mod.gather;

final class UtilitySurvivalLearner {
    private int attempts;
    private int successes;
    private int failures;

    void record(String action, boolean success) {
        this.attempts++;
        if (success) {
            this.successes++;
        } else {
            this.failures++;
        }
    }

    String emitCode() {
        { String __r = emitCode("", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String emitCode(String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "survival:learning:attempts=" + this.attempts
            + ":success=" + this.successes
            + ":fail=" + this.failures
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + learnerMode(normalizedContext)
            + ":focus=" + learnerFocus(normalizedContext);
    }

    private String learnerMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "stabilize";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "learn";
    }

    private String learnerFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        if (containsAny(context, "food", "farm", "harvest", "hunger")) {
            return "supplies";
        }
        return "survival";
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "survival" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
