package dev.aicompanion.mod.task.multitask;

import java.util.Map;

public final class DomainQuotaManager {
    public static final int DEFAULT_DOMAIN_QUOTA = 5;

    public boolean canExecute(String domain, Map<String, Integer> domainUsage, Map<String, Integer> domainQuotas) {
        String safeDomain = domain == null || domain.isBlank() ? "default" : domain;
        int used = domainUsage == null ? 0 : Math.max(0, domainUsage.getOrDefault(safeDomain, 0));
        int quota = domainQuotas == null ? DEFAULT_DOMAIN_QUOTA : Math.max(0, domainQuotas.getOrDefault(safeDomain, DEFAULT_DOMAIN_QUOTA));
        return used < quota;
    }
}
