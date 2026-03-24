package dev.aicompanion.mod.task.lock;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class TaskLockManager {
    private static final long LOCK_TIMEOUT_TICKS = 200L;
    private static final long WORLD_LOCK_TIMEOUT_TICKS = 100L;
    private static final int MAX_WORLD_LOCKS = 50;
    private static final double ENTITY_CLAIM_RADIUS = 5.0D;
    private static final long CLAIM_TIMEOUT_TICKS = 100L;
    private static final double YIELD_PROBABILITY = 0.5D;
    private final Map<String, String> locks = new LinkedHashMap<>();
    private final Map<String, Long> lockTicks = new LinkedHashMap<>();
    private final Map<String, UUID> worldOwners = new LinkedHashMap<>();
    private final Map<String, EntityClaim> entityClaims = new LinkedHashMap<>();

    public boolean acquireLock(String resource, String taskId) {
        if (resource == null || resource.isBlank() || taskId == null || taskId.isBlank()) {
            return false;
        }
        if (this.locks.containsKey(resource) && !taskId.equals(this.locks.get(resource))) {
            return false;
        }
        this.locks.put(resource, taskId);
        this.lockTicks.put(resource, 0L);
        return true;
    }

    public boolean acquireLock(String resource, String taskId, long currentTick) {
        if (!acquireLock(resource, taskId)) {
            expireLocks(currentTick);
            if (!this.locks.containsKey(resource)) {
                this.locks.put(resource, taskId);
                this.lockTicks.put(resource, currentTick);
                return true;
            }
            return false;
        }
        this.lockTicks.put(resource, Math.max(0L, currentTick));
        return true;
    }

    public void releaseLock(String resource, String taskId) {
        if (resource == null || resource.isBlank() || taskId == null || taskId.isBlank()) {
            return;
        }
        if (taskId.equals(this.locks.get(resource))) {
            this.locks.remove(resource);
            this.lockTicks.remove(resource);
        }
    }

    public void expireLocks(long currentTick) {
        java.util.List<String> expired = new java.util.ArrayList<>();
        for (Map.Entry<String, Long> entry : this.lockTicks.entrySet()) {
            if (currentTick - entry.getValue() >= LOCK_TIMEOUT_TICKS) {
                expired.add(entry.getKey());
            }
        }
        for (String resource : expired) {
            this.locks.remove(resource);
            this.lockTicks.remove(resource);
            this.worldOwners.remove(resource);
        }
    }

    public boolean acquireWorldLock(String resource, UUID ownerId, long currentTick) {
        if (resource == null || resource.isBlank() || ownerId == null) {
            return false;
        }
        expireWorldLocks(currentTick);
        UUID existingOwner = this.worldOwners.get(resource);
        if (existingOwner != null && !existingOwner.equals(ownerId)) {
            return false;
        }
        this.worldOwners.put(resource, ownerId);
        this.lockTicks.put(resource, currentTick);
        trimWorldLocks();
        return true;
    }

    public void releaseWorldLock(String resource, UUID ownerId) {
        if (resource == null || resource.isBlank() || ownerId == null) {
            return;
        }
        if (ownerId.equals(this.worldOwners.get(resource))) {
            this.worldOwners.remove(resource);
            this.lockTicks.remove(resource);
        }
    }

    public boolean ownsWorldLock(String resource, UUID ownerId) {
        return resource != null && ownerId != null && ownerId.equals(this.worldOwners.get(resource));
    }

    public boolean claimEntity(String entityKey, UUID ownerId, double distance, long currentTick) {
        if (entityKey == null || entityKey.isBlank() || ownerId == null) {
            return false;
        }
        expireEntityClaims(currentTick);
        EntityClaim existing = this.entityClaims.get(entityKey);
        double safeDistance = Math.max(0.0D, distance);
        if (existing != null && !ownerId.equals(existing.ownerId())) {
            if (existing.distance() + ENTITY_CLAIM_RADIUS <= safeDistance) {
                return false;
            }
        }
        this.entityClaims.put(entityKey, new EntityClaim(ownerId, safeDistance, currentTick));
        trimEntityClaims();
        return true;
    }

    public boolean shouldYieldEntity(String entityKey, UUID challengerId, double challengerDistance, long currentTick) {
        expireEntityClaims(currentTick);
        EntityClaim existing = this.entityClaims.get(entityKey);
        if (existing == null || challengerId == null || challengerId.equals(existing.ownerId())) {
            return false;
        }
        double safeDistance = Math.max(0.0D, challengerDistance);
        double improvement = existing.distance() - safeDistance;
        return improvement <= ENTITY_CLAIM_RADIUS * YIELD_PROBABILITY;
    }

    public UUID entityOwner(String entityKey, long currentTick) {
        expireEntityClaims(currentTick);
        EntityClaim claim = entityKey == null ? null : this.entityClaims.get(entityKey);
        return claim == null ? null : claim.ownerId();
    }

    private void expireWorldLocks(long currentTick) {
        java.util.List<String> expired = new java.util.ArrayList<>();
        for (Map.Entry<String, Long> entry : this.lockTicks.entrySet()) {
            if (!this.worldOwners.containsKey(entry.getKey())) {
                continue;
            }
            if (currentTick - entry.getValue() >= WORLD_LOCK_TIMEOUT_TICKS) {
                expired.add(entry.getKey());
            }
        }
        for (String resource : expired) {
            this.worldOwners.remove(resource);
            this.lockTicks.remove(resource);
        }
    }

    private void trimWorldLocks() {
        while (this.worldOwners.size() > MAX_WORLD_LOCKS) {
            String oldest = this.worldOwners.keySet().iterator().next();
            this.worldOwners.remove(oldest);
            this.lockTicks.remove(oldest);
        }
    }

    private void expireEntityClaims(long currentTick) {
        this.entityClaims.entrySet().removeIf(entry -> currentTick - entry.getValue().claimedAt() > CLAIM_TIMEOUT_TICKS);
    }

    private void trimEntityClaims() {
        while (this.entityClaims.size() > MAX_WORLD_LOCKS) {
            String oldest = this.entityClaims.keySet().iterator().next();
            this.entityClaims.remove(oldest);
        }
    }

    private record EntityClaim(UUID ownerId, double distance, long claimedAt) {
        private EntityClaim {
            distance = Math.max(0.0D, distance);
            claimedAt = Math.max(0L, claimedAt);
        }
    }
}
