package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.AiCompanionMod;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Fallback chain when LLM providers fail.
 * 1. Primary provider (Claude/OpenAI)
 * 2. Secondary provider
 * 3. Rule-based response
 * 4. Generic acknowledgment
 */
public final class LlmFallbackChain {

    private final DialogueModelClient primaryClient;
    private final DialogueModelClient secondaryClient;
    private final DialogueInterpreter ruleBasedInterpreter;

    private final AtomicLong primarySuccesses = new AtomicLong();
    private final AtomicLong secondarySuccesses = new AtomicLong();
    private final AtomicLong ruleBasedFallbacks = new AtomicLong();
    private final AtomicLong genericFallbacks = new AtomicLong();
    private final AtomicLong totalAttempts = new AtomicLong();

    public LlmFallbackChain(
        DialogueModelClient primaryClient,
        DialogueModelClient secondaryClient,
        DialogueInterpreter ruleBasedInterpreter
    ) {
        this.primaryClient = primaryClient;
        this.secondaryClient = secondaryClient;
        this.ruleBasedInterpreter = ruleBasedInterpreter;
    }

    /**
     * Attempt to interpret using the fallback chain.
     */
    public DialogueIntent interpret(DialogueContext context) {
        totalAttempts.incrementAndGet();

        // 1. Try primary provider
        if (this.primaryClient != null) {
            try {
                Optional<DialogueIntent> result = this.primaryClient.interpret(context);
                if (result.isPresent()) {
                    primarySuccesses.incrementAndGet();
                    return result.get();
                }
            } catch (RuntimeException e) {
                AiCompanionMod.LOGGER.warn("Primary LLM provider failed: {}", e.getMessage());
            }
        }

        // 2. Try secondary provider
        if (this.secondaryClient != null) {
            try {
                Optional<DialogueIntent> result = this.secondaryClient.interpret(context);
                if (result.isPresent()) {
                    secondarySuccesses.incrementAndGet();
                    return result.get();
                }
            } catch (RuntimeException e) {
                AiCompanionMod.LOGGER.warn("Secondary LLM provider failed: {}", e.getMessage());
            }
        }

        // 3. Try rule-based interpreter
        if (this.ruleBasedInterpreter != null) {
            try {
                DialogueIntent result = this.ruleBasedInterpreter.interpret(context);
                if (result != null) {
                    ruleBasedFallbacks.incrementAndGet();
                    return result;
                }
            } catch (RuntimeException e) {
                AiCompanionMod.LOGGER.warn("Rule-based interpreter failed: {}", e.getMessage());
            }
        }

        // 4. Generic acknowledgment
        genericFallbacks.incrementAndGet();
        String message = context != null ? context.message() : "";
        return DialogueIntent.freeform(
            message == null ? "" : message,
            0.1D,
            "fallback:generic_acknowledgment"
        ).withGeneratedReply("...");
    }

    public double getFallbackRate() {
        long total = totalAttempts.get();
        if (total == 0L) {
            return 0.0D;
        }
        long fallbacks = ruleBasedFallbacks.get() + genericFallbacks.get();
        return (double) fallbacks / total;
    }

    public String getStatsSummary() {
        return String.format(
            "fallback[total=%d, primary=%d, secondary=%d, ruleBased=%d, generic=%d, fallbackRate=%.1f%%]",
            totalAttempts.get(),
            primarySuccesses.get(),
            secondarySuccesses.get(),
            ruleBasedFallbacks.get(),
            genericFallbacks.get(),
            getFallbackRate() * 100.0D
        );
    }

    public long getPrimarySuccesses() {
        return primarySuccesses.get();
    }

    public long getSecondarySuccesses() {
        return secondarySuccesses.get();
    }

    public long getRuleBasedFallbacks() {
        return ruleBasedFallbacks.get();
    }

    public long getGenericFallbacks() {
        return genericFallbacks.get();
    }
}
