package dev.aicompanion.mod.dialogue;

public final class ResponseVariant {
    static final String STATUS_SUCCESS_PREFIX = "dialogue:success:";
    static final String STATUS_FAILURE_PREFIX = "dialogue:failure:";
    static final String STATUS_DANGER_PREFIX = "dialogue:danger:";
    static final String STATUS_DISCOVERY_PREFIX = "dialogue:discovery:";
    static final String STATUS_PRAISE_RESPONSE_PREFIX = "dialogue:praise_response:";
    static final String STATUS_CRITICISM_RESPONSE_PREFIX = "dialogue:criticism_response:";

    public String getSuccessVariant(int seed) {
        return STATUS_SUCCESS_PREFIX + "v" + variant(seed);
    }

    public String getFailureVariant(int seed) {
        return STATUS_FAILURE_PREFIX + "v" + variant(seed);
    }

    public String getDangerVariant(int seed) {
        return STATUS_DANGER_PREFIX + "v" + variant(seed);
    }

    public String getDiscoveryVariant(int seed) {
        return STATUS_DISCOVERY_PREFIX + "v" + variant(seed);
    }

    public String getPraiseResponse(int seed) {
        return STATUS_PRAISE_RESPONSE_PREFIX + "v" + variant(seed);
    }

    public String getCriticismResponse(int seed) {
        return STATUS_CRITICISM_RESPONSE_PREFIX + "v" + variant(seed);
    }

    private int variant(int seed) {
        return Math.floorMod(seed, 5) + 1;
    }
}
