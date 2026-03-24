package dev.aicompanion.mod.gather;

final class FarmingSporeBlossom {
    String emitCode(int blossoms, int radius, boolean ceilingMounted) {
        return "farm:spore_blossom:blossoms=" + Math.max(0, blossoms)
            + ":radius=" + Math.max(0, radius)
            + ":ceiling=" + ceilingMounted;
    }
}
