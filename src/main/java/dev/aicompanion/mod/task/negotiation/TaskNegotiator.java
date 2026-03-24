package dev.aicompanion.mod.task.negotiation;

import dev.aicompanion.mod.task.TaskPriority;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class TaskNegotiator {
    public static final double SURVIVAL_OVERRIDE_HP = 0.2D;
    private static final double PRIORITY_DIFF_THRESHOLD = 0.3D;
    private static final double RESOURCE_SHARE_RATIO = 0.5D;
    private static final double OWNER_PRIORITY = 1.0D;
    private static final double COLLABORATOR_PRIORITY = 0.7D;
    private static final double OTHERS_PRIORITY = 0.3D;
    private static final double BROADCAST_RANGE = 128.0D;
    private static final long MESSAGE_TTL_TICKS = 200L;
    private static final int MAX_BROADCAST_RATE = 5;
    private static final long DELEGATION_TIMEOUT_TICKS = 600L;
    private static final boolean DELEGATION_APPROVAL_REQUIRED = true;
    private static final int MAX_DELEGATED_TASKS = 3;
    private final Deque<SharedSignal> signals = new ArrayDeque<>();
    private final Map<UUID, Integer> broadcastsPerCompanion = new LinkedHashMap<>();
    private final Map<String, DelegationRequest> delegations = new LinkedHashMap<>();

    public String negotiate(String playerRequest, String autoTask, double currentHp) {
        if (isSurvivalCritical(currentHp) && autoTask != null && !autoTask.isBlank()) {
            return autoTask;
        }
        if (playerRequest != null && !playerRequest.isBlank()) {
            return playerRequest;
        }
        return autoTask == null ? "" : autoTask;
    }

    public boolean isSurvivalCritical(double hp) {
        return hp <= SURVIVAL_OVERRIDE_HP;
    }

    public String emitNegotiationCode(String originalTask, String suggestedTask) {
        String safeOriginal = originalTask == null || originalTask.isBlank() ? "task" : originalTask;
        String safeSuggested = suggestedTask == null || suggestedTask.isBlank() ? "none" : suggestedTask;
        return "task:negotiate:original=" + safeOriginal + ":suggested=" + safeSuggested;
    }

    public Resolution negotiate(TaskPriority left, TaskPriority right, double requestedShare) {
        TaskPriority safeLeft = left == null ? TaskPriority.NORMAL : left;
        TaskPriority safeRight = right == null ? TaskPriority.NORMAL : right;
        double diff = Math.abs(safeLeft.level() - safeRight.level()) / 3.0D;
        if (diff >= PRIORITY_DIFF_THRESHOLD) {
            return safeLeft.isHigherThan(safeRight)
                ? new Resolution("left_priority", 1.0D, 0.0D)
                : new Resolution("right_priority", 0.0D, 1.0D);
        }
        double share = Math.max(0.0D, Math.min(1.0D, requestedShare <= 0.0D ? RESOURCE_SHARE_RATIO : requestedShare));
        return new Resolution("shared", share, 1.0D - share);
    }

    public Map<UUID, Double> prioritizePlayers(UUID ownerId, java.util.Set<UUID> collaborators, java.util.List<UUID> players) {
        Map<UUID, Double> priorities = new LinkedHashMap<>();
        if (players == null || players.isEmpty()) {
            return priorities;
        }
        java.util.Set<UUID> safeCollaborators = collaborators == null ? java.util.Set.of() : collaborators;
        for (UUID playerId : players) {
            if (playerId == null) {
                continue;
            }
            double priority = playerId.equals(ownerId)
                ? OWNER_PRIORITY
                : safeCollaborators.contains(playerId)
                    ? COLLABORATOR_PRIORITY
                    : OTHERS_PRIORITY;
            priorities.put(playerId, priority);
        }
        return Map.copyOf(priorities);
    }

    public OptionalDecision decideSharedCommand(UUID ownerId, java.util.Set<UUID> collaborators, Map<UUID, TaskPriority> requests) {
        if (requests == null || requests.isEmpty()) {
            return new OptionalDecision(null, 0.0D);
        }
        Map<UUID, Double> priorities = prioritizePlayers(ownerId, collaborators, java.util.List.copyOf(requests.keySet()));
        return requests.entrySet().stream()
            .filter(entry -> entry.getKey() != null && entry.getValue() != null)
            .map(entry -> new OptionalDecision(entry.getKey(), priorities.getOrDefault(entry.getKey(), OTHERS_PRIORITY) + priorityWeight(entry.getValue())))
            .max(java.util.Comparator.comparingDouble(OptionalDecision::weight))
            .orElse(new OptionalDecision(null, 0.0D));
    }

    public boolean broadcastSignal(UUID companionId, String type, String payload, long currentTick, double distance) {
        if (companionId == null || type == null || type.isBlank() || distance > BROADCAST_RANGE) {
            return false;
        }
        expireSignals(currentTick);
        int used = this.broadcastsPerCompanion.getOrDefault(companionId, 0);
        if (used >= MAX_BROADCAST_RATE) {
            return false;
        }
        this.broadcastsPerCompanion.put(companionId, used + 1);
        this.signals.addFirst(new SharedSignal(companionId, normalize(type), payload == null ? "" : payload, currentTick));
        while (this.signals.size() > MAX_BROADCAST_RATE * 8) {
            this.signals.removeLast();
        }
        return true;
    }

    public List<SharedSignal> recentSignals(long currentTick) {
        expireSignals(currentTick);
        return List.copyOf(this.signals);
    }

    public boolean requestDelegation(UUID ownerId, UUID requesterId, UUID companionId, String taskId, long currentTick) {
        if (ownerId == null || requesterId == null || companionId == null || taskId == null || taskId.isBlank()) {
            return false;
        }
        expireDelegations(currentTick);
        long activeCount = this.delegations.values().stream()
            .filter(request -> companionId.equals(request.companionId()))
            .count();
        if (activeCount >= MAX_DELEGATED_TASKS) {
            return false;
        }
        String key = delegationKey(companionId, taskId);
        this.delegations.put(key, new DelegationRequest(ownerId, requesterId, companionId, taskId, currentTick, !DELEGATION_APPROVAL_REQUIRED));
        return true;
    }

    public boolean approveDelegation(UUID ownerId, UUID companionId, String taskId, long currentTick) {
        String key = delegationKey(companionId, taskId);
        DelegationRequest request = this.delegations.get(key);
        if (request == null || ownerId == null || !ownerId.equals(request.ownerId()) || currentTick - request.createdTick() > DELEGATION_TIMEOUT_TICKS) {
            return false;
        }
        this.delegations.put(key, request.approvedAt(currentTick));
        return true;
    }

    public List<DelegationRequest> activeDelegations(UUID companionId, long currentTick) {
        expireDelegations(currentTick);
        return this.delegations.values().stream()
            .filter(request -> companionId == null || companionId.equals(request.companionId()))
            .toList();
    }

    private double priorityWeight(TaskPriority priority) {
        TaskPriority safePriority = priority == null ? TaskPriority.NORMAL : priority;
        int maxLevel = TaskPriority.values().length - 1;
        return (maxLevel - safePriority.level()) / (double) Math.max(1, maxLevel);
    }

    private void expireSignals(long currentTick) {
        while (!this.signals.isEmpty() && currentTick - this.signals.peekLast().createdTick() > MESSAGE_TTL_TICKS) {
            SharedSignal expired = this.signals.removeLast();
            this.broadcastsPerCompanion.computeIfPresent(expired.companionId(), (ignored, count) -> count <= 1 ? null : count - 1);
        }
    }

    private void expireDelegations(long currentTick) {
        this.delegations.entrySet().removeIf(entry -> currentTick - entry.getValue().createdTick() > DELEGATION_TIMEOUT_TICKS);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private static String delegationKey(UUID companionId, String taskId) {
        return (companionId == null ? "companion" : companionId) + ":" + (taskId == null ? "task" : taskId);
    }

    public record Resolution(String strategy, double leftShare, double rightShare) {
        public Resolution {
            strategy = strategy == null || strategy.isBlank() ? "shared" : strategy;
            leftShare = Math.max(0.0D, Math.min(1.0D, leftShare));
            rightShare = Math.max(0.0D, Math.min(1.0D, rightShare));
        }
    }

    public record OptionalDecision(UUID playerId, double weight) {}

    public record SharedSignal(UUID companionId, String type, String payload, long createdTick) {
        public SharedSignal {
            type = type == null ? "" : type;
            payload = payload == null ? "" : payload;
            createdTick = Math.max(0L, createdTick);
        }
    }

    public record DelegationRequest(UUID ownerId, UUID requesterId, UUID companionId, String taskId, long createdTick, boolean approved) {
        public DelegationRequest {
            taskId = taskId == null ? "" : taskId;
            createdTick = Math.max(0L, createdTick);
        }

        private DelegationRequest approvedAt(long currentTick) {
            return new DelegationRequest(this.ownerId, this.requesterId, this.companionId, this.taskId, Math.max(this.createdTick, currentTick), true);
        }
    }
}
