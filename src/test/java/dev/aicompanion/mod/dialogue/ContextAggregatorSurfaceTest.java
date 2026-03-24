package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.dialogue.context.ContextAggregator;
import org.junit.jupiter.api.Test;

final class ContextAggregatorSurfaceTest {
    @Test
    void nullCompanionStillProducesStableAggregateSurface() {
        ContextAggregator.AggregatedContext context = new ContextAggregator().collect(null);
        ContextResolver resolver = new ContextResolver();

        assertEquals("context:aggregate:entries=0", context.statusCode());
        assertEquals("context:empty", context.summary());
        assertEquals("context:empty", resolver.buildAdaptiveContextSummary(null));
    }
}
