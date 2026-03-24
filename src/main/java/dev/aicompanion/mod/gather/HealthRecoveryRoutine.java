package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

final class HealthRecoveryRoutine {
    static final double CRITICAL_HP = 0.3D;
    static final double LOW_HP = 0.7D;

    Optional<String> getRecoveryAction(double hpRatio, List<String> inventory) {
        if (hpRatio >= LOW_HP) {
            return Optional.empty();
        }
        List<String> items = inventory == null ? List.of() : inventory;
        if (hpRatio < CRITICAL_HP) {
            if (items.contains("golden_apple")) {
                return Optional.of("golden_apple");
            }
            if (items.contains("potion")) {
                return Optional.of("potion");
            }
        }
        String food = selectBestFood(items, hpRatio);
        return Optional.of(food.isBlank() ? "rest" : food);
    }

    String selectBestFood(List<String> inventory, double hpRatio) {
        List<String> items = inventory == null ? List.of() : inventory;
        if (items.contains("cooked_beef")) {
            return "cooked_beef";
        }
        if (items.contains("bread")) {
            return "bread";
        }
        if (items.contains("carrot")) {
            return "carrot";
        }
        return "";
    }

    String recoveryStatusCode(String action) {
        return "survival:recovery:action=" + normalize(action);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "rest" : value.toLowerCase(Locale.ROOT);
    }
}
