package dev.aicompanion.mod.util;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
final class StatusCodeBuilderTest {
    @Test void buildsCorrectly() { assertEquals("alert:type=creeper:dist=5", new StatusCodeBuilder("alert").add("type","creeper").add("dist",5).build()); }
    @Test void simpleHelper() { assertEquals("status:hp=20", StatusCodeBuilder.simple("status","hp",20)); }
}
