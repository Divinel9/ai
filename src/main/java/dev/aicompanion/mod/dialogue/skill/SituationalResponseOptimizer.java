package dev.aicompanion.mod.dialogue.skill;

import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

public final class SituationalResponseOptimizer {
    public static final int MIN_SAMPLES_FOR_OPTIMIZATION = 5;

    private static final String NBT_SITUATIONS = "Situations";
    private static final String NBT_LAST_STATUS = "LastStatus";

    public record ResponseVariantStats(String response, int attempts, int successes, long lastUsedTick) {
        public ResponseVariantStats {
            response = response == null ? "" : response.trim();
            attempts = Math.max(0, attempts);
            successes = Math.max(0, Math.min(attempts, successes));
            lastUsedTick = Math.max(0L, lastUsedTick);
        }

        public double successRate() {
            return this.attempts <= 0 ? 0.0D : this.successes / (double) this.attempts;
        }
    }

    private final Map<String, Map<String, ResponseVariantStats>> situationVariants = new LinkedHashMap<>();
    private String lastStatus = "dialogue.optimize:idle";

    public void recordOutcome(String situationKey, String response, boolean success, long tick) {
        String situation = normalize(situationKey);
        String normalizedResponse = response == null ? "" : response.trim();
        if (situation.isBlank() || normalizedResponse.isBlank()) {
            return;
        }
        Map<String, ResponseVariantStats> variants = this.situationVariants.computeIfAbsent(situation, ignored -> new LinkedHashMap<>());
        ResponseVariantStats existing = variants.get(normalizedResponse);
        int attempts = existing == null ? 0 : existing.attempts();
        int successes = existing == null ? 0 : existing.successes();
        attempts++;
        if (success) {
            successes++;
        }
        variants.put(normalizedResponse, new ResponseVariantStats(normalizedResponse, attempts, successes, tick));
        this.lastStatus = "dialogue.optimize:record:situation=" + situation + ":variants=" + variants.size();
    }

    public String chooseBestResponse(String situationKey, String fallback) {
        String situation = normalize(situationKey);
        Map<String, ResponseVariantStats> variants = this.situationVariants.get(situation);
        if (variants == null || variants.isEmpty()) {
            this.lastStatus = "dialogue.optimize:miss";
            return fallback == null ? "" : fallback;
        }
        ResponseVariantStats best = variants.values().stream()
            .filter(variant -> variant.attempts() >= MIN_SAMPLES_FOR_OPTIMIZATION)
            .sorted((left, right) -> {
                int successCompare = Double.compare(right.successRate(), left.successRate());
                if (successCompare != 0) {
                    return successCompare;
                }
                int attemptsCompare = Integer.compare(right.attempts(), left.attempts());
                if (attemptsCompare != 0) {
                    return attemptsCompare;
                }
                return Long.compare(right.lastUsedTick(), left.lastUsedTick());
            })
            .findFirst()
            .orElse(null);
        if (best == null) {
            this.lastStatus = "dialogue.optimize:warmup";
            return fallback == null ? "" : fallback;
        }
        this.lastStatus = "dialogue.optimize:best:situation=" + situation;
        return best.response();
    }

    public String chooseTemplateVariant(String templateKey, String fallback, String situationKey) {
        String best = chooseBestResponse(situationKey, "");
        if (!best.isBlank()) {
            return best;
        }
        List<String> variants = ResponseTemplateLoader.getAll(templateKey);
        if (variants.isEmpty()) {
            return fallback == null ? "" : fallback;
        }
        ResponseVariantStats weightedBest = this.situationVariants.getOrDefault(normalize(situationKey), Map.of()).values().stream()
            .max((left, right) -> Double.compare(weight(left), weight(right)))
            .orElse(null);
        if (weightedBest != null && variants.contains(weightedBest.response())) {
            return weightedBest.response();
        }
        return ResponseTemplateLoader.get(templateKey, fallback);
    }

    public int optimizedResponseCount() {
        return (int) this.situationVariants.values().stream().flatMap(variants -> variants.values().stream()).filter(variant -> variant.attempts() >= MIN_SAMPLES_FOR_OPTIMIZATION).count();
    }

    public String lastStatus() {
        return this.lastStatus;
    }

    public void writeNbt(NbtCompound nbt) {
        if (nbt == null) {
            return;
        }
        NbtList situationList = new NbtList();
        for (Map.Entry<String, Map<String, ResponseVariantStats>> entry : this.situationVariants.entrySet()) {
            NbtCompound situation = new NbtCompound();
            situation.putString("Key", entry.getKey());
            NbtList variants = new NbtList();
            for (ResponseVariantStats stats : entry.getValue().values()) {
                NbtCompound variant = new NbtCompound();
                variant.putString("Response", stats.response());
                variant.putInt("Attempts", stats.attempts());
                variant.putInt("Successes", stats.successes());
                variant.putLong("LastUsedTick", stats.lastUsedTick());
                variants.add(variant);
            }
            situation.put("Variants", variants);
            situationList.add(situation);
        }
        nbt.put(NBT_SITUATIONS, situationList);
        nbt.putString(NBT_LAST_STATUS, this.lastStatus);
    }

    public void readNbt(NbtCompound nbt) {
        this.situationVariants.clear();
        if (nbt == null) {
            return;
        }
        if (nbt.contains(NBT_SITUATIONS, NbtElement.LIST_TYPE)) {
            NbtList situations = nbt.getList(NBT_SITUATIONS, NbtElement.COMPOUND_TYPE);
            for (int index = 0; index < situations.size(); index++) {
                NbtCompound situation = situations.getCompound(index);
                String key = normalize(situation.getString("Key"));
                NbtList variants = situation.getList("Variants", NbtElement.COMPOUND_TYPE);
                LinkedHashMap<String, ResponseVariantStats> restored = new LinkedHashMap<>();
                for (int variantIndex = 0; variantIndex < variants.size(); variantIndex++) {
                    NbtCompound variant = variants.getCompound(variantIndex);
                    ResponseVariantStats stats = new ResponseVariantStats(
                        variant.getString("Response"),
                        variant.getInt("Attempts"),
                        variant.getInt("Successes"),
                        variant.getLong("LastUsedTick")
                    );
                    restored.put(stats.response(), stats);
                }
                this.situationVariants.put(key, restored);
            }
        }
        this.lastStatus = nbt.contains(NBT_LAST_STATUS) ? normalize(nbt.getString(NBT_LAST_STATUS)) : "dialogue.optimize:idle";
    }

    private static double weight(ResponseVariantStats stats) {
        return (stats.successRate() * 0.7D) + (Math.min(1.0D, stats.attempts() / 10.0D) * 0.3D);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
