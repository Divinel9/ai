package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class RelationshipEventLoggerTest {
    @Test
    void testEventLogging() {
        RelationshipEventLogger logger = new RelationshipEventLogger();
        logger.logRelationshipEvent("rel.gift", 10.0D, 15.0D, 20L);
        assertEquals(1, logger.eventCount());
    }

    @Test
    void testRecentEventRetrieval() {
        RelationshipEventLogger logger = new RelationshipEventLogger();
        logger.logRelationshipEvent("rel.gift", 10.0D, 15.0D, 20L);
        assertEquals(1, logger.getRecentEvents(1).size());
    }
}
