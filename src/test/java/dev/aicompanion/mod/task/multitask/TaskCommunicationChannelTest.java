package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TaskCommunicationChannelTest {
    @Test
    void testMessageDelivered() {
        TaskCommunicationChannel channel = new TaskCommunicationChannel();
        channel.send("a", "b", "hello");
        assertTrue(channel.receive("b").isPresent());
    }
}
