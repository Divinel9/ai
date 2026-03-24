package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

final class VoicePriorityQueueTest {
    @Test void combatDequeuesBeforeNormal() { VoicePriorityQueue q = new VoicePriorityQueue(); q.enqueue(new VoiceReplyRequest(null,null,"normal","ko",false), TtsPriorityContext.NORMAL); q.enqueue(new VoiceReplyRequest(null,null,"combat","ko",false), TtsPriorityContext.COMBAT); assertEquals("combat", q.dequeue().orElseThrow().text()); }
    @Test void emptyQueueReturnsEmpty() { assertTrue(new VoicePriorityQueue().dequeue().isEmpty()); }
    @Test void queueCapsAtTen() { VoicePriorityQueue q = new VoicePriorityQueue(); for (int i=0;i<11;i++) q.enqueue(new VoiceReplyRequest(null,null,"t"+i,"ko",false), TtsPriorityContext.CASUAL); assertEquals(10, q.size()); }
}
