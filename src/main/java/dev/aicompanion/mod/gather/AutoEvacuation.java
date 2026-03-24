package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;

public final class AutoEvacuation {
    static final double EVAC_HP = 0.15D;
    static final int EVAC_MOB_COUNT = 5;

    private BlockPos homeBase;

    public boolean shouldEvacuate(double hpRatio, int mobCount, boolean isNight) {
        return hpRatio <= EVAC_HP || mobCount >= EVAC_MOB_COUNT;
    }

    public void setHomeBase(BlockPos home) {
        this.homeBase = home == null ? null : home.toImmutable();
    }

    public Optional<BlockPos> getEvacuationTarget() {
        return this.homeBase == null ? Optional.empty() : Optional.of(this.homeBase.toImmutable());
    }

    public String emitEvacuationCode(Optional<BlockPos> target) {
        { String __r = emitEvacuationCode(target, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    public String emitEvacuationCode(Optional<BlockPos> target, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "survival:evacuation:target=" + (target != null && target.isPresent() ? "home" : "unknown")
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + evacuationMode(normalizedContext)
            + ":focus=" + evacuationFocus(normalizedContext);
    }

    private String evacuationMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "evacuate";
    }

    private String evacuationFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "shelter";
        }
        if (containsAny(context, "hostile", "raid", "warden", "phantom")) {
            return "escape";
        }
        return "return";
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
        return value == null || value.isBlank() ? "survival" : value.toLowerCase(Locale.ROOT);
    }
}
