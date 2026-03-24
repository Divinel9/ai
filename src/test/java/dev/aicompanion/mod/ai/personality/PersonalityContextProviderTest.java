package dev.aicompanion.mod.ai.personality;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.agent.AgentContextBuilder;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class PersonalityContextProviderTest {
    @Test void braveContext() { Map<String,String> c = new PersonalityContextProvider().buildContext(new PersonalityData(PersonalityType.BRAVE, 0L)); assertEquals("brave", c.get("personality_type")); }
    @Test void loyalTrustContext() { Map<String,String> c = new PersonalityContextProvider().buildContext(new PersonalityData(PersonalityType.LOYAL, 0L)); assertEquals("1.5", c.get("personality_trust_modifier")); }
    @Test void contextString() { assertTrue(new PersonalityContextProvider().toContextString(new PersonalityData(PersonalityType.BRAVE, 0L)).startsWith("personality:brave|trust_mod:1.0")); }
    @Test void testContextInclusion() {
        Map<String, String> context = new PersonalityContextProvider().buildContext(new PersonalityData(PersonalityType.CURIOUS, 0L));
        assertEquals("curious", context.get("personality_type"));
        assertTrue(context.containsKey("personality_tendencies"));
    }

    @Test void addToContextWritesBuilderFields() {
        JsonObject context = new PersonalityContextProvider()
            .addToContext(AgentContextBuilder.context(), new PersonalityData(PersonalityType.LOYAL, 0L))
            .toJsonObject();
        assertEquals("loyal", context.get("personality_type").getAsString());
        assertTrue(context.getAsJsonObject("personality_tendencies").has("summary"));
    }
}
