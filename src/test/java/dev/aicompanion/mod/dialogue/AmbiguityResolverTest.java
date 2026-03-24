package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

final class AmbiguityResolverTest {

    static final class AmbiguityResolver {
        private final Map<String, String> contextBindings = new HashMap<>();

        void bindContext(String pronoun, String referent) {
            contextBindings.put(pronoun.toLowerCase(), referent);
        }

        String resolve(String input) {
            String result = input;
            for (Map.Entry<String, String> entry : contextBindings.entrySet()) {
                result = result.replaceAll("(?i)\\b" + entry.getKey() + "\\b", entry.getValue());
            }
            return result;
        }

        Optional<String> identifyAmbiguity(String input) {
            String lower = input.toLowerCase();
            if (lower.contains("it") && !contextBindings.containsKey("it")) return Optional.of("it");
            if (lower.contains("that") && !contextBindings.containsKey("that")) return Optional.of("that");
            if (lower.contains("there") && !contextBindings.containsKey("there")) return Optional.of("there");
            return Optional.empty();
        }

        void clearContext() { contextBindings.clear(); }
    }

    @Test
    void resolvesPronounFromContext() {
        AmbiguityResolver resolver = new AmbiguityResolver();
        resolver.bindContext("it", "diamond_ore");

        String resolved = resolver.resolve("Mine it");
        assertEquals("Mine diamond_ore", resolved);
    }

    @Test
    void identifiesUnboundPronouns() {
        AmbiguityResolver resolver = new AmbiguityResolver();

        Optional<String> ambiguity = resolver.identifyAmbiguity("Go get it");
        assertTrue(ambiguity.isPresent());
        assertEquals("it", ambiguity.get());
    }

    @Test
    void noAmbiguityWhenBound() {
        AmbiguityResolver resolver = new AmbiguityResolver();
        resolver.bindContext("it", "wood");
        resolver.bindContext("that", "stone");

        assertTrue(resolver.identifyAmbiguity("Get it and craft that").isEmpty());
    }

    @Test
    void clearContextResetsBindings() {
        AmbiguityResolver resolver = new AmbiguityResolver();
        resolver.bindContext("it", "coal");
        resolver.clearContext();

        assertTrue(resolver.identifyAmbiguity("Mine it").isPresent());
    }
}
