package dev.aicompanion.mod.integration;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Hook into the chat system.
 * Intercepts messages directed at the companion and formats companion replies.
 */
public final class ChatIntegrationHook implements ModIntegrationManager.IntegrationHook {
    private static final Logger LOGGER = LoggerFactory.getLogger("ChatIntegrationHook");

    private boolean enabled;
    private final List<Predicate<String>> messageInterceptors = new ArrayList<>();
    private final List<Function<String, String>> replyFormatters = new ArrayList<>();

    @Override
    public void enable() {
        this.enabled = true;
        LOGGER.info("Chat integration hook enabled");
    }

    @Override
    public void disable() {
        this.enabled = false;
        this.messageInterceptors.clear();
        this.replyFormatters.clear();
    }

    @Override
    public boolean isEnabled() {
        return this.enabled;
    }

    /**
     * Register a predicate that intercepts chat messages.
     * Returns 0 on success.
     */
    public int registerInterceptor(Predicate<String> interceptor) {
        try {
            this.messageInterceptors.add(interceptor);
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Failed to register interceptor: {}", ex.getMessage());
            return -1;
        }
    }

    /**
     * Register a formatter for companion reply messages.
     * Returns 0 on success.
     */
    public int registerReplyFormatter(Function<String, String> formatter) {
        try {
            this.replyFormatters.add(formatter);
            return 0;
        } catch (Exception ex) {
            LOGGER.error("Failed to register reply formatter: {}", ex.getMessage());
            return -1;
        }
    }

    /**
     * Check if a chat message should be intercepted by the companion.
     */
    public boolean shouldIntercept(String message) {
        if (!this.enabled || message == null) {
            return false;
        }
        for (Predicate<String> interceptor : this.messageInterceptors) {
            try {
                if (interceptor.test(message)) {
                    return true;
                }
            } catch (Exception ex) {
                LOGGER.error("Error in message interceptor: {}", ex.getMessage());
            }
        }
        return false;
    }

    /**
     * Format a companion reply through all registered formatters.
     */
    public String formatReply(String rawReply) {
        if (!this.enabled || rawReply == null) {
            return rawReply;
        }
        String result = rawReply;
        for (Function<String, String> formatter : this.replyFormatters) {
            try {
                result = formatter.apply(result);
            } catch (Exception ex) {
                LOGGER.error("Error in reply formatter: {}", ex.getMessage());
            }
        }
        return result;
    }
}
