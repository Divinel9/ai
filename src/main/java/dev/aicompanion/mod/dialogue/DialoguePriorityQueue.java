package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import java.util.PriorityQueue;

public final class DialoguePriorityQueue {
    public static final int MAX_QUEUE_SIZE = 20;
    public static final long QUEUE_EXPIRE_TICKS = 200L;
    public static final double AFRAID_DANGER_BOOST = 0.2D;
    public static final double HAPPY_HUMOR_BOOST = 0.15D;

    private final PriorityQueue<QueuedDialogue> queue = new PriorityQueue<>();
    private long syntheticTick;

    public void enqueue(String message, ProactiveReportTrigger.ReportPriority priority) {
        enqueue(message, priority, 0L);
    }

    public void enqueue(String message, ProactiveReportTrigger.ReportPriority priority, long queuedTick) {
        this.syntheticTick++;
        this.queue.add(new QueuedDialogue(
            message == null ? "" : message,
            priority == null ? ProactiveReportTrigger.ReportPriority.LOW : priority,
            queuedTick > 0L ? queuedTick : this.syntheticTick
        ));
        while (this.queue.size() > MAX_QUEUE_SIZE) {
            QueuedDialogue worst = this.queue.stream().max(QueuedDialogue::compareTo).orElse(null);
            if (worst == null) {
                break;
            }
            this.queue.remove(worst);
        }
    }

    public String dequeue() {
        QueuedDialogue entry = this.queue.poll();
        return entry == null ? "" : entry.message();
    }

    public void expireOldMessages(long currentTick) {
        this.queue.removeIf(entry -> currentTick - entry.queuedTick() > QUEUE_EXPIRE_TICKS);
    }

    public double adjustPriorityForEmotion(double basePriority, EmotionState emotion) {
        EmotionState resolved = emotion == null ? EmotionState.CALM : emotion;
        if (resolved == EmotionState.AFRAID || resolved == EmotionState.ALERT) {
            return Math.min(1.0D, basePriority + AFRAID_DANGER_BOOST);
        }
        if (resolved == EmotionState.HAPPY || resolved == EmotionState.EXCITED) {
            return Math.min(1.0D, basePriority + HAPPY_HUMOR_BOOST);
        }
        return basePriority;
    }

    private record QueuedDialogue(String message, ProactiveReportTrigger.ReportPriority priority, long queuedTick)
        implements Comparable<QueuedDialogue> {
        @Override
        public int compareTo(QueuedDialogue other) {
            int priorityCompare = Integer.compare(this.priority.ordinal(), other.priority.ordinal());
            if (priorityCompare != 0) {
                return priorityCompare;
            }
            return Long.compare(this.queuedTick, other.queuedTick);
        }
    }
}
