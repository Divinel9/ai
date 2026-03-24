package dev.aicompanion.mod.dialogue;

public final class QuantityParser {
    static final int QUANTITY_FEW = 5;
    static final int QUANTITY_MANY = 32;
    static final int QUANTITY_ALL = Integer.MAX_VALUE;
    static final double RATIO_HALF = 0.5D;
    static final double QUANTITY_A_BIT = 0.3D;
    static final double QUANTITY_MORE = 0.5D;
    static final double QUANTITY_A_LOT = 1.0D;
    static final double QUANTITY_LESS = -0.3D;
    static final int DEFAULT_MORE_AMOUNT = 5;
    static final int DEFAULT_LESS_AMOUNT = 3;

    public int parseQuantity(String input) {
        String normalized = input == null ? "" : input.trim();
        if (RegistryLexicon.matchesQuantityAll(normalized)) {
            return QUANTITY_ALL;
        }
        if (RegistryLexicon.matchesQuantityMany(normalized)) {
            return QUANTITY_MANY;
        }
        if (RegistryLexicon.matchesQuantityFew(normalized)) {
            return QUANTITY_FEW;
        }
        return 1;
    }

    public int parseRatio(String input, int currentAmount) {
        String normalized = input == null ? "" : input.trim();
        if (RegistryLexicon.matchesQuantityHalf(normalized)) {
            return (int) Math.round(currentAmount * RATIO_HALF);
        }
        return currentAmount;
    }

    public double parseRelativeQuantity(String expression) {
        String normalized = expression == null ? "" : expression.trim();
        if (RegistryLexicon.matchesQuantityMany(normalized)) {
            return QUANTITY_A_LOT;
        }
        if (RegistryLexicon.matchesQuantityMore(normalized)) {
            return QUANTITY_MORE;
        }
        if (RegistryLexicon.matchesQuantityALittle(normalized)) {
            return QUANTITY_A_BIT;
        }
        if (RegistryLexicon.matchesQuantityLess(normalized)) {
            return QUANTITY_LESS;
        }
        return 0.0D;
    }

    public int resolveToAbsolute(double relativeQuantity, int currentAmount, String itemType) {
        if (relativeQuantity >= QUANTITY_A_LOT) {
            return currentAmount;
        }
        if (relativeQuantity >= QUANTITY_MORE) {
            return Math.max(DEFAULT_MORE_AMOUNT, (int) Math.round(currentAmount * QUANTITY_A_BIT));
        }
        if (relativeQuantity <= QUANTITY_LESS) {
            return -Math.max(DEFAULT_LESS_AMOUNT, (int) Math.round(currentAmount * Math.abs(QUANTITY_LESS)));
        }
        if (relativeQuantity > 0.0D) {
            return Math.max(1, (int) Math.round(currentAmount * relativeQuantity));
        }
        return 0;
    }
}
