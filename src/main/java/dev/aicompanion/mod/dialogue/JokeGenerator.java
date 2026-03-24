package dev.aicompanion.mod.dialogue;

import java.util.List;
import java.util.Random;

public final class JokeGenerator {
    private static final String STATUS_JOKE = "dialogue:joke";
    private final Random random = new Random();
    private final List<String> jokes = List.of(
        "dialogue:joke:creeper_hug",
        "dialogue:joke:diamond_pickaxe",
        "dialogue:joke:villager_hmm",
        "dialogue:joke:ender_pearl_miss"
    );

    public JokeLine generateJoke(long seedHint) {
        if (seedHint != 0L) {
            this.random.setSeed(seedHint ^ 0x5DEECE66DL);
        }
        String punchlineCode = this.jokes.get(this.random.nextInt(this.jokes.size()));
        return new JokeLine(punchlineCode, STATUS_JOKE + ":type=" + punchlineCode.substring(punchlineCode.lastIndexOf(':') + 1));
    }

    public record JokeLine(String punchlineCode, String statusCode) {
    }
}
