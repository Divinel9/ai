package dev.aicompanion.mod.affordance;

import dev.aicompanion.mod.AiCompanionMod;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AffordanceScorer 결과를 캐시하는 이벤트 기반 캐시 레이어.
 * <p>
 * Hot path에서는 캐시된 결과만 반환한다.
 * 이벤트(inventory 변경, station 접근 가능성 변경)가 발생하면 invalidate.
 */
public final class AffordanceCache {

    private static final long CACHE_TTL_TICKS = 200; // 10초

    private final AffordanceScorer scorer;
    private final Map<String, CachedScore> cache = new ConcurrentHashMap<>();
    private volatile long lastInvalidationTick = 0;

    public AffordanceCache(AffordanceScorer scorer) {
        this.scorer = scorer;
    }

    /**
     * 캐시에서 점수를 가져온다. 없으면 scorer에서 계산.
     * Hot path에서는 캐시 hit만 허용 (계산 시간 제한).
     */
    public float getScore(String skillName, long currentTick) {
        CachedScore cached = cache.get(skillName);
        if (cached != null && currentTick - cached.computedTick < CACHE_TTL_TICKS) {
            return cached.score;
        }
        // 캐시 miss — 이 경우에도 빠르게 기본값 반환
        return 0.5f; // 기본 feasibility
    }

    /**
     * 캐시를 갱신한다. Autonomy loop에서 호출.
     */
    public void refresh(String skillName, float score, long tick) {
        cache.put(skillName, new CachedScore(score, tick));
    }

    /**
     * 이벤트로 인한 캐시 invalidation.
     * Inventory 변경, station 이동 등에서 호출.
     */
    public void invalidate(long tick) {
        cache.clear();
        lastInvalidationTick = tick;
        AiCompanionMod.LOGGER.debug("[AffordanceCache] Invalidated at tick {}", tick);
    }

    /**
     * 특정 스킬의 캐시만 invalidate.
     */
    public void invalidateSkill(String skillName) {
        cache.remove(skillName);
    }

    public int cacheSize() { return cache.size(); }
    public long lastInvalidationTick() { return lastInvalidationTick; }

    private record CachedScore(float score, long computedTick) {}
}
