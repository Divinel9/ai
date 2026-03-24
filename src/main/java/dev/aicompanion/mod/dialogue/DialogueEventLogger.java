package dev.aicompanion.mod.dialogue;

import java.util.ArrayDeque;
import java.util.Deque;

public final class DialogueEventLogger {
    public static final int MAX_LOG_ENTRIES = 200;
    public static final String LOG_EVENT_GREETING = "event.greeting";
    public static final String LOG_EVENT_COMMAND = "event.command";
    public static final String LOG_EVENT_CHAT = "event.chat";

    private final Deque<DialogueEvent> events = new ArrayDeque<>();

    public void logEvent(String eventType, String details, long gameTick) {
        this.events.addLast(new DialogueEvent(eventType == null ? "" : eventType, details == null ? "" : details, gameTick));
        while (this.events.size() > MAX_LOG_ENTRIES) {
            this.events.removeFirst();
        }
    }

    public DialogueStats generateStats() {
        int greetings = 0;
        int commands = 0;
        int chats = 0;
        for (DialogueEvent event : this.events) {
            if (LOG_EVENT_GREETING.equals(event.eventType())) {
                greetings++;
            } else if (LOG_EVENT_COMMAND.equals(event.eventType())) {
                commands++;
            } else if (LOG_EVENT_CHAT.equals(event.eventType())) {
                chats++;
            }
        }
        return new DialogueStats(this.events.size(), greetings, commands, chats);
    }

    public record DialogueEvent(String eventType, String details, long gameTick) {
    }

    public record DialogueStats(int totalEvents, int greetingCount, int commandCount, int chatCount) {
    }
}
