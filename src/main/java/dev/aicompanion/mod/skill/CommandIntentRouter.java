package dev.aicompanion.mod.skill;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.dialogue.RegistryLexicon;
import dev.aicompanion.mod.entity.CompanionEntity;

import java.util.List;
import java.util.Locale;

/**
 * Fast-path command router. Handles only deterministic, unambiguous commands.
 * Ambiguous or complex requests fall through to TaskPlanner via FallbackRoute.
 * <p>
 * Never performs NLU or inference. Uses phrase matching from SkillRegistry.fastPathRoutes()
 * and RegistryLexicon for Korean name resolution in prefix routes.
 */
public final class CommandIntentRouter {

    // ── RouteDecision sealed hierarchy ──────────────────────────────────────

    public sealed interface RouteDecision permits ImmediateRoute, RejectRoute, FallbackRoute {}

    /**
     * Deterministic match: start the skill immediately.
     */
    public record ImmediateRoute(
        String skillName,
        JsonObject args,
        String speechKey,
        ControlArbiter.Priority priority
    ) implements RouteDecision {}

    /**
     * Explicit rejection: do NOT fall through to LLM.
     * Used for stop/cancel commands that require explicit cancel path.
     */
    public record RejectRoute(String reasonKey) implements RouteDecision {}

    /**
     * Ambiguous or unsupported: planner may handle it.
     */
    public record FallbackRoute() implements RouteDecision {}

    // ── State ───────────────────────────────────────────────────────────────

    private final SkillRegistry skillRegistry;

    public CommandIntentRouter(SkillRegistry skillRegistry) {
        this.skillRegistry = skillRegistry;
    }

    // ── tryRoute ────────────────────────────────────────────────────────────

    /**
     * Attempts to route a player message to a deterministic skill.
     * Returns ImmediateRoute for clear commands, RejectRoute for stop/cancel,
     * or FallbackRoute for anything ambiguous.
     */
    public RouteDecision tryRoute(String message, CompanionEntity companion) {
        if (message == null || message.isBlank()) {
            return new FallbackRoute();
        }

        String normalized = normalize(message);

        // ── Reject: stop / cancel ───────────────────────────────────────
        if (isStopOrCancel(normalized)) {
            return new RejectRoute("stop.requires_cancel");
        }

        // ── Korean exact matches ────────────────────────────────────────
        RouteDecision koreanResult = tryKoreanExact(normalized);
        if (koreanResult != null) return koreanResult;

        // ── English exact matches from registry routes ──────────────────
        RouteDecision registryResult = tryRegistryRoutes(normalized);
        if (registryResult != null) return registryResult;

        // ── Prefix routes: mine/craft/etc. with args ────────────────────
        RouteDecision prefixResult = tryPrefixRoutes(normalized);
        if (prefixResult != null) return prefixResult;

        // ── Nothing matched ─────────────────────────────────────────────
        return new FallbackRoute();
    }

    // ── Korean exact matches ────────────────────────────────────────────────

    private RouteDecision tryKoreanExact(String normalized) {
        // Follow
        if (normalized.contains("따라와") || normalized.contains("따라와줘") || normalized.contains("따라와라")) {
            return immediate("follow", emptyArgs(), "follow.ack");
        }

        // Stay
        if (normalized.equals("멈춰") || normalized.equals("멈춰줘") || normalized.equals("기다려")
                || normalized.equals("기다려줘") || normalized.equals("서있어")) {
            return immediate("stay", emptyArgs(), "stay.ack");
        }

        // Eat
        if (normalized.equals("먹어") || normalized.equals("먹어줘") || normalized.equals("밥먹어")) {
            return immediate("eat", emptyArgs(), "eat.ack");
        }

        // Flee
        if (normalized.equals("도망쳐") || normalized.equals("도망가") || normalized.equals("도망쳐줘")
                || normalized.equals("도망가줘") || normalized.equals("튀어")) {
            return immediate("flee", emptyArgs(), "flee.ack");
        }

        // Defend
        if (normalized.equals("방어") || normalized.equals("방어해") || normalized.equals("방어해줘")
                || normalized.equals("지켜줘") || normalized.equals("보호해줘")) {
            return immediate("defend", emptyArgs(), "defend.ack");
        }

        // Sort inventory
        if (normalized.contains("정리") || normalized.equals("인벤정리") || normalized.equals("인벤토리정리")) {
            return immediate("sort_inventory", emptyArgs(), "sort.ack");
        }

        // Korean mine prefix: 캐/캐줘 with target
        if (normalized.startsWith("캐") || normalized.startsWith("채굴")) {
            String remainder = normalized.startsWith("채굴") ? normalized.substring(2) : normalized.substring(1);
            remainder = remainder.replace("줘", "").replace("해줘", "").replace("해", "").trim();
            if (!remainder.isEmpty()) {
                String resolved = RegistryLexicon.resolveAny(remainder);
                String blockId = resolved.isEmpty() ? remainder : resolved;
                JsonObject args = new JsonObject();
                args.addProperty("block", blockId);
                args.addProperty("count", 8);
                return immediate("mine_block", args, "mine.ack");
            }
        }

        return null;
    }

    // ── Registry-based route matching ───────────────────────────────────────

    private RouteDecision tryRegistryRoutes(String normalized) {
        List<RouteDescriptor> routes = skillRegistry.fastPathRoutes();

        for (RouteDescriptor route : routes) {
            if (route.needsArgs()) {
                // For routes that need args, we check prefix in tryPrefixRoutes
                continue;
            }

            for (String phrase : route.phrases()) {
                String normalizedPhrase = phrase.toLowerCase(Locale.ROOT).trim();
                if (normalized.equals(normalizedPhrase) || normalized.equals(normalizedPhrase + " me")
                        || normalized.equals(normalizedPhrase + " here")) {
                    return immediate(route.skillName(), emptyArgs(), route.skillName() + ".ack");
                }
            }
        }

        return null;
    }

    // ── Prefix routes (mine X, craft Y, etc.) ──────────────────────────────

    private RouteDecision tryPrefixRoutes(String normalized) {
        List<RouteDescriptor> routes = skillRegistry.fastPathRoutes();

        for (RouteDescriptor route : routes) {
            if (!route.needsArgs()) continue;

            for (String phrase : route.phrases()) {
                String normalizedPhrase = phrase.toLowerCase(Locale.ROOT).trim();

                if (normalized.startsWith(normalizedPhrase + " ")) {
                    String remainder = normalized.substring(normalizedPhrase.length()).trim();
                    if (remainder.isEmpty()) continue;

                    JsonObject args = parsePrefixArgs(route.skillName(), remainder);
                    if (args != null) {
                        return immediate(route.skillName(), args, route.skillName() + ".ack");
                    }
                }
                // Exact match for arg-requiring routes is also fine (use defaults)
                if (normalized.equals(normalizedPhrase)) {
                    return immediate(route.skillName(), emptyArgs(), route.skillName() + ".ack");
                }
            }
        }

        return null;
    }

    // ── Arg parsing for prefix routes ───────────────────────────────────────

    private JsonObject parsePrefixArgs(String skillName, String remainder) {
        JsonObject args = new JsonObject();

        switch (skillName) {
            case "mine_block" -> {
                // Try to resolve the target via RegistryLexicon
                String resolved = RegistryLexicon.resolveAny(remainder);
                String blockId = resolved.isEmpty() ? remainder : resolved;
                args.addProperty("block", blockId);
                args.addProperty("count", 8);
            }
            case "attack" -> {
                String resolved = RegistryLexicon.resolveAny(remainder);
                String target = resolved.isEmpty() ? remainder : resolved;
                args.addProperty("target", target);
            }
            case "craft" -> {
                String resolved = RegistryLexicon.resolveAny(remainder);
                String item = resolved.isEmpty() ? remainder : resolved;
                args.addProperty("item", item);
                args.addProperty("count", 1);
            }
            case "smelt" -> {
                String resolved = RegistryLexicon.resolveAny(remainder);
                String item = resolved.isEmpty() ? remainder : resolved;
                args.addProperty("item", item);
                args.addProperty("count", 8);
            }
            case "cook" -> {
                String resolved = RegistryLexicon.resolveAny(remainder);
                String food = resolved.isEmpty() ? remainder : resolved;
                args.addProperty("food", food);
            }
            case "take" -> {
                String resolved = RegistryLexicon.resolveAny(remainder);
                String item = resolved.isEmpty() ? remainder : resolved;
                args.addProperty("item", item);
            }
            case "build_structure" -> {
                args.addProperty("type", remainder);
            }
            case "give_item" -> {
                String resolved = RegistryLexicon.resolveAny(remainder);
                String item = resolved.isEmpty() ? remainder : resolved;
                args.addProperty("item", item);
                args.addProperty("count", 1);
            }
            case "drop_item" -> {
                String resolved = RegistryLexicon.resolveAny(remainder);
                String item = resolved.isEmpty() ? remainder : resolved;
                args.addProperty("item", item);
                args.addProperty("count", 1);
            }
            default -> {
                // Generic: put remainder as first arg
                args.addProperty("target", remainder);
            }
        }

        return args;
    }

    // ── Stop / cancel detection ─────────────────────────────────────────────

    private boolean isStopOrCancel(String normalized) {
        // Korean
        if (normalized.equals("그만") || normalized.equals("중지") || normalized.equals("취소")
                || normalized.equals("그만해") || normalized.equals("그만해줘")
                || normalized.equals("중단") || normalized.equals("멈춰줘")
                || normalized.equals("하지마") || normalized.equals("하지마라")) {
            return true;
        }
        // English
        return normalized.equals("stop") || normalized.equals("cancel")
            || normalized.equals("stop it") || normalized.equals("cancel that")
            || normalized.equals("nevermind") || normalized.equals("never mind")
            || normalized.equals("abort");
    }

    // ── Helpers ─────────────────────────────────────────────────────────────

    private String normalize(String message) {
        return message.trim().toLowerCase(Locale.ROOT)
            .replaceAll("[!.?]+$", "")
            .trim();
    }

    private static JsonObject emptyArgs() {
        return new JsonObject();
    }

    private static ImmediateRoute immediate(String skillName, JsonObject args, String speechKey) {
        return new ImmediateRoute(skillName, args, speechKey, ControlArbiter.Priority.PLAYER_CMD);
    }
}
