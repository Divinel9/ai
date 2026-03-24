package dev.aicompanion.mod.task;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

public final class CompanionTaskQueue {
    public static final int MAX_QUEUE_SIZE = 20;
    public static final int TASK_EXPIRY_TICKS = 12000;
    private static final String TASKS_KEY = "Tasks";
    private static final String PAUSED_KEY = "Paused";
    private static final String LAST_TERMINAL_TASK_KEY = "LastTerminalTask";
    private static final String HISTORY_KEY = "TaskHistory";
    private static final String CHAINS_KEY = "CompletionChains";
    private static final String CHAIN_ACTION_KEY = "ChainAction";
    private static final String CHAIN_ON_COMPLETE_KEY = "OnComplete";
    private static final String CHAIN_ON_FAIL_KEY = "OnFail";
    private static final int MAX_HISTORY_SIZE = 10;
    private final Deque<CompanionTask> tasks = new ArrayDeque<>();
    private final Deque<CompanionTask> taskHistory = new ArrayDeque<>();
    private final Map<String, ConditionalChain> completionChains = new LinkedHashMap<>();
    private boolean paused;
    private CompanionTask lastTerminalTask;
    private String lastQueueSignal = "";

    public void replaceWith(List<CompanionTask> newTasks, long gameTime, String reason) {
        cancelAll(gameTime, reason);
        this.tasks.clear();
        this.completionChains.clear();
        if (newTasks != null) {
            this.tasks.addAll(newTasks);
        }
    }

    public void enqueue(CompanionTask task) {
        if (task == null) {
            return;
        }
        dropOverflowIfNeeded();
        this.tasks.addLast(task);
    }

    public void offer(CompanionTask task) {
        enqueue(task);
    }

    public void enqueueCritical(CompanionTask task) {
        if (task == null) {
            return;
        }
        if (task.priority() != TaskPriority.CRITICAL) {
            enqueue(task);
            return;
        }
        pruneFinishedHeads();
        CompanionTask head = this.tasks.peekFirst();
        if (head != null && head.status() == TaskStatus.ACTIVE) {
            head.markPending(head.updatedAt());
        }
        this.tasks.addFirst(task);
    }

    public void enqueueBatch(List<CompanionTask> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return;
        }
        for (TaskPriority priority : TaskPriority.values()) {
            for (CompanionTask task : tasks) {
                if (task != null && task.priority() == priority) {
                    enqueue(task);
                }
            }
        }
    }

    public void registerChain(String onCompleteActionId, CompanionTask followUpTask) {
        registerConditionalChain(onCompleteActionId, followUpTask, null);
    }

    public void registerConditionalChain(String actionId, CompanionTask onComplete, CompanionTask onFail) {
        if (actionId == null || actionId.isBlank()) {
            return;
        }
        if (onComplete == null && onFail == null) {
            this.completionChains.remove(actionId);
            return;
        }
        this.completionChains.put(actionId, new ConditionalChain(copyFollowUpTask(onComplete), copyFollowUpTask(onFail)));
    }

    public void cancelAll(long gameTime, String reason) {
        for (CompanionTask task : this.tasks) {
            if (!task.isTerminal()) {
                task.markCancelled(gameTime, reason);
                captureTerminalTask(task);
            }
        }
    }

    public void overrideForPlayerCommand(long gameTime, String reason) {
        cancelAll(gameTime, reason);
        this.tasks.clear();
        this.completionChains.clear();
        this.paused = false;
    }

    public void replaceFollowers(List<CompanionTask> newFollowers, long gameTime, String reason) {
        pruneFinishedHeads();
        if (this.tasks.isEmpty()) {
            this.tasks.clear();
            if (newFollowers != null) {
                this.tasks.addAll(newFollowers);
            }
            return;
        }

        CompanionTask head = this.tasks.peekFirst();
        Deque<CompanionTask> rebuilt = new ArrayDeque<>();
        rebuilt.addLast(head);
        boolean skippedHead = false;
        for (CompanionTask task : this.tasks) {
            if (!skippedHead) {
                skippedHead = true;
                continue;
            }
            if (!task.isTerminal()) {
                task.markCancelled(gameTime, reason);
            }
        }
        if (newFollowers != null) {
            rebuilt.addAll(newFollowers);
        }
        this.tasks.clear();
        this.tasks.addAll(rebuilt);
    }

    public Optional<CompanionTask> peek() {
        pruneFinishedHeads();
        return Optional.ofNullable(this.tasks.peekFirst());
    }

    public void markHeadActive(long gameTime) {
        peek().ifPresent(task -> {
            if (task.status() == TaskStatus.PENDING) {
                task.markActive(gameTime);
            }
        });
    }

    public void completeHead(long gameTime, String reason) {
        peek().ifPresent(task -> task.markCompleted(gameTime, reason));
        pruneFinishedHeads();
    }

    public void blockHead(long gameTime, String reason) {
        peek().ifPresent(task -> task.markBlocked(gameTime, reason));
    }

    public void failHead(long gameTime, String reason) {
        peek().ifPresent(task -> task.markFailed(gameTime, reason));
        pruneFinishedHeads();
    }

    public boolean isPaused() {
        return this.paused;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    public boolean hasRunnableTask() {
        return !this.paused && peek().filter(task -> task.status() != TaskStatus.BLOCKED).isPresent();
    }

    public int size() {
        pruneFinishedHeads();
        return this.tasks.size();
    }

    public String lastQueueSignal() {
        return this.lastQueueSignal;
    }

    public List<CompanionTask> snapshot() {
        pruneFinishedHeads();
        return List.copyOf(this.tasks);
    }

    public List<CompanionTask> getTaskHistory() {
        return this.taskHistory.stream().map(task -> CompanionTask.fromNbt(task.toNbt())).toList();
    }

    public Optional<CompanionTask> lastTerminalTask() {
        pruneFinishedHeads();
        return Optional.ofNullable(this.lastTerminalTask).map(task -> CompanionTask.fromNbt(task.toNbt()));
    }

    public String summarizeHistory() {
        return new TaskResultSummary().summarize(this.taskHistory.stream().map(CompanionTask::toTaskResult).toList());
    }

    public void tickTimeouts(long gameTime) {
        pruneFinishedHeads();
        CompanionTask head = this.tasks.peekFirst();
        if (head == null || head.status() != TaskStatus.ACTIVE || head.maxDurationTicks() <= 0L) {
            return;
        }
        long elapsed = Math.max(0L, gameTime - head.createdAt());
        if (elapsed < head.maxDurationTicks()) {
            return;
        }
        head.markFailed(gameTime, "timeout");
        pruneFinishedHeads();
    }

    public OptionalLong computeAverageCompletionTicks(String actionId) {
        if (actionId == null || actionId.isBlank()) {
            return OptionalLong.empty();
        }
        double average = this.taskHistory.stream()
            .filter(task -> task.status() == TaskStatus.COMPLETED)
            .filter(task -> actionId.equals(task.actionId()))
            .mapToLong(task -> Math.max(0L, task.updatedAt() - task.createdAt()))
            .average()
            .orElse(-1.0D);
        return average < 0.0D ? OptionalLong.empty() : OptionalLong.of(Math.round(average));
    }

    public OptionalLong estimateCompletionTicks(long currentGameTime) {
        pruneFinishedHeads();
        CompanionTask head = this.tasks.peekFirst();
        if (head == null) {
            return OptionalLong.empty();
        }
        OptionalLong average = computeAverageCompletionTicks(head.actionId());
        if (average.isEmpty()) {
            return OptionalLong.empty();
        }
        long elapsed = Math.max(0L, currentGameTime - head.createdAt());
        return OptionalLong.of(Math.max(0L, average.getAsLong() - elapsed));
    }

    public String snapshotSummary() {
        pruneFinishedHeads();
        CompanionTask head = this.tasks.peekFirst();
        return "queue_size=" + this.tasks.size()
            + ",head="
            + (head == null ? "none" : head.actionId() + ":" + head.status().name())
            + ",paused="
            + this.paused;
    }

    public boolean cancelByActionId(String actionId, long gameTime, String reason) {
        if (actionId == null || actionId.isBlank()) {
            return false;
        }
        for (Iterator<CompanionTask> iterator = this.tasks.iterator(); iterator.hasNext();) {
            CompanionTask task = iterator.next();
            if (!actionId.equals(task.actionId())) {
                continue;
            }
            task.markCancelled(gameTime, reason);
            iterator.remove();
            captureTerminalTask(task);
            return true;
        }
        return false;
    }

    public void pruneExpiredTasks(long currentGameTime) {
        for (Iterator<CompanionTask> iterator = this.tasks.iterator(); iterator.hasNext();) {
            CompanionTask task = iterator.next();
            if (task.isTerminal()) {
                continue;
            }
            if (currentGameTime - task.createdAt() < TASK_EXPIRY_TICKS) {
                continue;
            }
            task.markCancelled(currentGameTime, "expired");
            iterator.remove();
            captureTerminalTask(task);
        }
    }

    public void writeNbt(NbtCompound nbt) {
        NbtList list = new NbtList();
        for (CompanionTask task : this.tasks) {
            list.add(task.toNbt());
        }
        nbt.put(TASKS_KEY, list);
        nbt.putBoolean(PAUSED_KEY, this.paused);
        if (this.lastTerminalTask != null) {
            nbt.put(LAST_TERMINAL_TASK_KEY, this.lastTerminalTask.toNbt());
        }
        NbtList historyList = new NbtList();
        for (CompanionTask task : this.taskHistory) {
            historyList.add(task.toNbt());
        }
        nbt.put(HISTORY_KEY, historyList);
        NbtList chainsList = new NbtList();
        this.completionChains.forEach((actionId, chain) -> {
            NbtCompound chainNbt = new NbtCompound();
            chainNbt.putString(CHAIN_ACTION_KEY, actionId);
            if (chain.onComplete() != null) {
                chainNbt.put(CHAIN_ON_COMPLETE_KEY, chain.onComplete().toNbt());
            }
            if (chain.onFail() != null) {
                chainNbt.put(CHAIN_ON_FAIL_KEY, chain.onFail().toNbt());
            }
            chainsList.add(chainNbt);
        });
        nbt.put(CHAINS_KEY, chainsList);
    }

    public void readNbt(NbtCompound nbt) {
        this.tasks.clear();
        this.taskHistory.clear();
        this.completionChains.clear();
        this.paused = nbt.getBoolean(PAUSED_KEY);
        this.lastTerminalTask = nbt.contains(LAST_TERMINAL_TASK_KEY, NbtElement.COMPOUND_TYPE)
            ? CompanionTask.fromNbt(nbt.getCompound(LAST_TERMINAL_TASK_KEY))
            : null;
        NbtList list = nbt.getList(TASKS_KEY, NbtElement.COMPOUND_TYPE);
        for (NbtElement element : list) {
            this.tasks.addLast(CompanionTask.fromNbt((NbtCompound) element));
        }
        NbtList history = nbt.getList(HISTORY_KEY, NbtElement.COMPOUND_TYPE);
        for (NbtElement element : history) {
            this.taskHistory.addLast(CompanionTask.fromNbt((NbtCompound) element));
        }
        NbtList chains = nbt.getList(CHAINS_KEY, NbtElement.COMPOUND_TYPE);
        for (NbtElement element : chains) {
            NbtCompound chainNbt = (NbtCompound) element;
            String actionId = chainNbt.getString(CHAIN_ACTION_KEY);
            CompanionTask onComplete = chainNbt.contains(CHAIN_ON_COMPLETE_KEY, NbtElement.COMPOUND_TYPE)
                ? CompanionTask.fromNbt(chainNbt.getCompound(CHAIN_ON_COMPLETE_KEY))
                : null;
            CompanionTask onFail = chainNbt.contains(CHAIN_ON_FAIL_KEY, NbtElement.COMPOUND_TYPE)
                ? CompanionTask.fromNbt(chainNbt.getCompound(CHAIN_ON_FAIL_KEY))
                : null;
            registerConditionalChain(actionId, onComplete, onFail);
        }
        pruneFinishedHeads();
    }

    private void pruneFinishedHeads() {
        while (!this.tasks.isEmpty() && this.tasks.peekFirst().isTerminal()) {
            CompanionTask task = this.tasks.removeFirst();
            if (task.status() == TaskStatus.FAILED && task.canRetry()) {
                task.incrementRetry();
                task.resetForRetry(task.updatedAt());
                this.tasks.addFirst(task);
                return;
            }
            captureTerminalTask(task);
            enqueueRegisteredFollowUp(task);
        }
    }

    private void captureTerminalTask(CompanionTask task) {
        if (task == null || !task.isTerminal()) {
            return;
        }
        this.lastTerminalTask = CompanionTask.fromNbt(task.toNbt());
        this.taskHistory.addLast(CompanionTask.fromNbt(task.toNbt()));
        while (this.taskHistory.size() > MAX_HISTORY_SIZE) {
            this.taskHistory.removeFirst();
        }
    }

    private void enqueueRegisteredFollowUp(CompanionTask task) {
        if (task == null) {
            return;
        }
        ConditionalChain chain = this.completionChains.get(task.actionId());
        if (chain == null) {
            return;
        }
        CompanionTask followUp = switch (task.status()) {
            case COMPLETED -> chain.onComplete();
            case FAILED -> chain.onFail();
            default -> null;
        };
        if (followUp == null) {
            return;
        }
        this.tasks.addLast(copyFollowUpTask(followUp));
    }

    private static CompanionTask copyFollowUpTask(CompanionTask template) {
        return template == null ? null : CompanionTask.fromNbt(template.toNbt());
    }

    private void dropOverflowIfNeeded() {
        if (this.tasks.size() < MAX_QUEUE_SIZE) {
            return;
        }
        Iterator<CompanionTask> iterator = this.tasks.iterator();
        while (iterator.hasNext()) {
            CompanionTask candidate = iterator.next();
            if (candidate.status() == TaskStatus.ACTIVE) {
                continue;
            }
            iterator.remove();
            this.lastQueueSignal = "task:queue_overflow:dropped=" + candidate.actionId();
            return;
        }
        CompanionTask dropped = this.tasks.removeLast();
        this.lastQueueSignal = "task:queue_overflow:dropped=" + dropped.actionId();
    }

    private record ConditionalChain(CompanionTask onComplete, CompanionTask onFail) {}
}
