package dev.aicompanion.mod.dialogue;

public final class HomophoneResolver {
    public Resolution resolve(String token, String domain) {
        String resolvedToken = token == null ? "" : token.trim().toLowerCase();
        String resolvedDomain = domain == null ? "" : domain.trim().toLowerCase();
        String canonical = switch (resolvedToken) {
            case "ore" -> "mining".equals(resolvedDomain) ? "ore" : "or";
            case "base" -> "navigation".equals(resolvedDomain) ? "home_base" : "base";
            case "bow" -> "combat".equals(resolvedDomain) ? "weapon_bow" : "bow";
            default -> resolvedToken;
        };
        return new Resolution(canonical, resolvedDomain);
    }

    public record Resolution(String canonical, String domain) {
    }
}
