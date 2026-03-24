package dev.aicompanion.mod.action;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class ActionRegistryRememberPoiTest {
    @Test
    void infersRememberedPoiKindsFromLocationHints() {
        assertEquals("home", ActionRegistry.resolvePoiKind("home", "여기"));
        assertEquals("container", ActionRegistry.resolvePoiKind("", "이 상자"));
        assertEquals("portal", ActionRegistry.resolvePoiKind("", "여기 포탈"));
        assertEquals("waypoint", ActionRegistry.resolvePoiKind("", "이 위치"));
    }

    @Test
    void normalizesRememberedPoiLabelsIntoStableNames() {
        assertEquals("home", ActionRegistry.resolvePoiLabel("집", "여기"));
        assertEquals("container", ActionRegistry.resolvePoiLabel("", "이 상자"));
        assertEquals("portal", ActionRegistry.resolvePoiLabel("", "여기 포탈"));
        assertEquals("saved waypoint", ActionRegistry.resolvePoiLabel("", ""));
    }
}
