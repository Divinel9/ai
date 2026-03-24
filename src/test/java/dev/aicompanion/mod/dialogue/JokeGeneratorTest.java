package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class JokeGeneratorTest {
    @Test
    void generatesMinecraftJokeCode() {
        JokeGenerator generator = new JokeGenerator();
        JokeGenerator.JokeLine joke = generator.generateJoke(42L);
        assertTrue(joke.punchlineCode().startsWith("dialogue:joke:"));
    }
}
