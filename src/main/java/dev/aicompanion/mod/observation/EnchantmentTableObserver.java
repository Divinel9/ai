package dev.aicompanion.mod.observation;

public record EnchantmentTableObserver(int bookshelfCount, int powerLevel, int lapisCount, String readiness) {
    public EnchantmentTableObserver {
        bookshelfCount = Math.max(0, bookshelfCount);
        powerLevel = Math.max(0, powerLevel);
        lapisCount = Math.max(0, lapisCount);
        readiness = readiness == null || readiness.isBlank() ? "idle" : readiness;
    }

    public static EnchantmentTableObserver observe(int bookshelfCount, int lapisCount) {
        int powerLevel = Math.min(30, bookshelfCount * 2);
        String readiness = powerLevel >= 30 && lapisCount >= 3 ? "maxed" : (powerLevel >= 16 && lapisCount >= 1 ? "ready" : "weak");
        return new EnchantmentTableObserver(bookshelfCount, powerLevel, lapisCount, readiness);
    }

    public String summary() {
        return "power=" + this.powerLevel + ",bookshelves=" + this.bookshelfCount + ",lapis=" + this.lapisCount + ",state=" + this.readiness;
    }

    public String statusCode() {
        return "observation:enchantment_table:bookshelves=" + this.bookshelfCount
            + ":power=" + this.powerLevel
            + ":lapis=" + this.lapisCount
            + ":readiness=" + this.readiness;
    }
}
