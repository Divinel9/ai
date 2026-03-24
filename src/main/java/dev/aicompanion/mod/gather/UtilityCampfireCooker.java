package dev.aicompanion.mod.gather;

import java.util.List;

final class UtilityCampfireCooker {
    private final UtilityCampfireCooking utilityCampfireCooking = new UtilityCampfireCooking();

    String emitCode(List<String> foods, int slots) {
        return this.utilityCampfireCooking.planCampfireCooking(foods, slots);
    }
}
