package dev.aicompanion.mod.task.skill;

public final class LlmSkillEmbedding implements SkillEmbedding {
    public static final String EMBEDDING_MODEL = "text-embedding-3-small";

    public interface EmbeddingProvider {
        double[] embed(String model, String text);
    }

    private final TfIdfSkillEmbedding fallback = new TfIdfSkillEmbedding();
    private final EmbeddingProvider provider;

    public LlmSkillEmbedding() {
        this(null);
    }

    public LlmSkillEmbedding(EmbeddingProvider provider) {
        this.provider = provider;
    }

    @Override
    public double[] embed(String description) {
        if (this.provider == null) {
            return this.fallback.embed(description);
        }
        try {
            double[] embedding = this.provider.embed(EMBEDDING_MODEL, description == null ? "" : description);
            if (embedding == null || embedding.length == 0) {
                return this.fallback.embed(description);
            }
            return embedding;
        } catch (RuntimeException exception) {
            return this.fallback.embed(description);
        }
    }

    @Override
    public double similarity(double[] left, double[] right) {
        return this.fallback.similarity(left, right);
    }
}
