package dev.aicompanion.mod.dialogue;

import java.util.List;

public final class PunGenerator {
    private static final List<String> PUNS = List.of(
        "dialogue:pun:pickaxe",
        "dialogue:pun:creeper",
        "dialogue:pun:redstone",
        "dialogue:pun:cobble"
    );

    public PunLine generate(long seed) {
        String message = PUNS.get(Math.floorMod((int) seed, PUNS.size()));
        return new PunLine(message, "light");
    }

    public record PunLine(String message, String tone) {
    }
}
