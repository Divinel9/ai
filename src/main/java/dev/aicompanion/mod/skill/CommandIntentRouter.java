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
 * and RegistryLexicon for Korean name resolution.
 * <p>
 * Design principle: fast-path only handles unambiguous 1-2 word commands.
 * Anything requiring suffix stripping, prefix parsing with RegistryLexicon,
 * or exception lists is too fragile — let LLM handle it via FallbackRoute.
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

    // ── Logger ───────────────────────────────────────────────────────────────

    private static final org.slf4j.Logger LOGGER = AiCompanionMod.LOGGER;

    // ── State ───────────────────────────────────────────────────────────────

    private final SkillRegistry skillRegistry;

    public CommandIntentRouter(SkillRegistry skillRegistry) {
        this.skillRegistry = skillRegistry;
        int routeCount = skillRegistry.fastPathRoutes().size();
        AiCompanionMod.LOGGER.info("[CommandIntentRouter] Initialized with {} registry fast-path routes + Korean exact patterns", routeCount);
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
            LOGGER.info("[ROUTER] REJECT: '{}' → {}", normalized, "stop.requires_cancel");
            return new RejectRoute("stop.requires_cancel");
        }

        // ── Dismiss companion (English) ─────────────────────────────────
        if (isDismiss(normalized)) {
            LOGGER.info("[ROUTER] REJECT: '{}' → {}", normalized, "dismiss.companion");
            return new RejectRoute("dismiss.companion");
        }

        // ── Korean exact matches ────────────────────────────────────────
        RouteDecision koreanResult = tryKoreanExact(normalized);
        if (koreanResult != null) {
            logDecision(normalized, koreanResult);
            return koreanResult;
        }

        // ── English exact matches from registry routes ──────────────────
        RouteDecision registryResult = tryRegistryRoutes(normalized);
        if (registryResult != null) {
            logDecision(normalized, registryResult);
            return registryResult;
        }

        // ── Prefix routes: mine/craft/etc. with args ────────────────────
        RouteDecision prefixResult = tryPrefixRoutes(normalized);
        if (prefixResult != null) {
            logDecision(normalized, prefixResult);
            return prefixResult;
        }

        // ── Nothing matched ─────────────────────────────────────────────
        LOGGER.info("[ROUTER] FALLBACK: '{}' → LLM", normalized);
        return new FallbackRoute();
    }

    // ── Korean exact matches ────────────────────────────────────────────────

    private RouteDecision tryKoreanExact(String normalized) {
        // Follow
        if (normalized.equals("따라와") || normalized.equals("따라와줘") || normalized.equals("따라와라")
                || normalized.equals("따라와 봐") || normalized.equals("따라와봐")
                || normalized.equals("이리와") || normalized.equals("이리와봐") || normalized.equals("이리와 봐")
                || normalized.equals("이쪽으로") || normalized.equals("여기로와") || normalized.equals("여기로 와")
                || normalized.equals("나한테 와") || normalized.equals("나한테와")
                || normalized.equals("와봐") || normalized.equals("와 봐") || normalized.equals("이리로")) {
            return immediate("follow", emptyArgs(), "follow.ack");
        }

        // Stay
        if (normalized.equals("멈춰") || normalized.equals("멈춰줘") || normalized.equals("기다려")
                || normalized.equals("기다려줘") || normalized.equals("서있어")
                || normalized.equals("대기") || normalized.equals("잠깐")) {
            return immediate("stay", emptyArgs(), "stay.ack");
        }
        // "비켜"/"비켜줘" are ambiguous (move aside vs. leave me alone) — fall through to LLM

        // Attack
        if (normalized.equals("싸워") || normalized.equals("공격해") || normalized.equals("공격해줘")
                || normalized.equals("때려") || normalized.equals("때려줘")) {
            return immediate("attack", emptyArgs(), "attack.ack");
        }

        // Eat
        if (normalized.equals("먹어") || normalized.equals("먹어줘") || normalized.equals("밥먹어")
                || normalized.equals("밥 먹어") || normalized.equals("식사해")) {
            return immediate("eat", emptyArgs(), "eat.ack");
        }

        // Flee
        if (normalized.equals("도망쳐") || normalized.equals("도망가") || normalized.equals("도망쳐줘")
                || normalized.equals("도망가줘") || normalized.equals("튀어")
                || normalized.equals("피해")) {
            return immediate("flee", emptyArgs(), "flee.ack");
        }

        // Sleep
        if (normalized.equals("쉬어") || normalized.equals("자") || normalized.equals("잠자")
                || normalized.equals("잠자줘") || normalized.equals("쉬어줘")) {
            return immediate("sleep", emptyArgs(), "sleep.ack");
        }

        // Defend
        if (normalized.equals("방어") || normalized.equals("방어해") || normalized.equals("방어해줘")
                || normalized.equals("지켜줘") || normalized.equals("보호해줘")) {
            return immediate("defend", emptyArgs(), "defend.ack");
        }

        // Sort inventory
        if (normalized.equals("정리해") || normalized.equals("인벤정리") || normalized.equals("인벤토리정리")
                || normalized.equals("인벤토리 정리") || normalized.equals("짐 정리")
                || normalized.equals("짐정리")) {
            return immediate("sort_inventory", emptyArgs(), "sort.ack");
        }

        // Store items
        if (normalized.equals("저장해") || normalized.equals("상자에넣어") || normalized.equals("상자에 넣어")
                || normalized.equals("보관해") || normalized.equals("보관해줘")) {
            return immediate("store", emptyArgs(), "store.ack");
        }

        // Go home
        if (normalized.equals("집에가") || normalized.equals("집에 가") || normalized.equals("집으로")
                || normalized.equals("돌아가") || normalized.equals("돌아가줘")) {
            JsonObject args = new JsonObject();
            args.addProperty("poi", "home");
            return immediate("goto", args, "goto.ack");
        }

        // "뭐해", "상태" etc. are conversational — fall through to LLM which handles them correctly

        // Dismiss companion
        if (normalized.equals("가") || normalized.equals("가줘") || normalized.equals("저리가")
                || normalized.equals("사라져") || normalized.equals("해산")
                || normalized.equals("꺼져") || normalized.equals("가버려")) {
            return new RejectRoute("dismiss.companion");
        }

        // Repair
        if (normalized.equals("수리해") || normalized.equals("수리해줘") || normalized.equals("고쳐")
                || normalized.equals("고쳐줘")) {
            return immediate("repair", emptyArgs(), "repair.ack");
        }

        // ── Korean prefix route: mine only (비교적 명확) ──────────────────

        // Mine prefix: 캐/채굴 with target
        if (normalized.startsWith("캐") || normalized.startsWith("채굴")) {
            String remainder = normalized.startsWith("채굴") ? normalized.substring(2) : normalized.substring(1);
            remainder = remainder.replace("줘", "").replace("해", "").trim();
            if (!remainder.isEmpty()) {
                String resolved = RegistryLexicon.resolveAny(remainder);
                String blockId = resolved.isEmpty() ? remainder : resolved;
                JsonObject args = new JsonObject();
                args.addProperty("block", blockId);
                args.addProperty("count", 8);
                return immediate("mine_block", args, "mine.ack");
            }
        }

        // ── Korean verb-final patterns: "X 캐줘", "X 만들어줘", etc. ────────
        // These are the most natural Korean command forms (noun + space + verb).
        // Only match when there is a clear "noun space verb" structure.
        RouteDecision verbFinal = tryKoreanVerbFinal(normalized);
        if (verbFinal != null) return verbFinal;

        return null;
    }

    // ── Korean verb-final patterns ────────────────────────────────────────────

    /**
     * Matches Korean "noun + verb" patterns like "나무 캐줘", "돌곡괭이 만들어줘".
     * Only matches when there is an unambiguous verb suffix AND a resolvable noun.
     * If the noun doesn't resolve via RegistryLexicon, falls through to LLM.
     */
    private RouteDecision tryKoreanVerbFinal(String normalized) {
        // Reject compound sentences — "만들어서 줘", "캐서 만들어" etc.
        // These need LLM multi-step planning, not fast-path.
        if (normalized.contains("서 ") || normalized.contains("하고 ") || normalized.contains("한다음 ")) {
            return null;
        }

        // Must contain a space to have noun + verb structure
        int lastSpace = normalized.lastIndexOf(' ');
        if (lastSpace <= 0) return null;

        String noun = normalized.substring(0, lastSpace).trim();
        String verb = normalized.substring(lastSpace + 1).trim();

        // Noun must be non-empty and at least 1 character
        if (noun.isEmpty()) return null;

        // Strip Korean particles from noun: 를, 을, 이, 가, 의, 에, 도, 은, 는, 좀
        noun = stripKoreanParticles(noun);
        if (noun.isEmpty()) return null;

        // ── Mine: "X 캐줘" / "X 캐" / "X 채굴해" / "X 채굴해줘" ────────
        if (verb.equals("캐줘") || verb.equals("캐") || verb.equals("채굴해") || verb.equals("채굴해줘") || verb.equals("채굴")) {
            String resolved = RegistryLexicon.resolveAny(noun);
            if (resolved.isEmpty()) return null; // Can't resolve → LLM
            JsonObject args = new JsonObject();
            args.addProperty("block", resolved);
            args.addProperty("count", 8);
            return immediate("mine_block", args, "mine.ack");
        }

        // ── Craft: "X 만들어줘" / "X 만들어" / "X 크래프트" ─────────────
        if (verb.equals("만들어줘") || verb.equals("만들어") || verb.equals("크래프트") || verb.equals("제작해") || verb.equals("제작해줘")) {
            String resolved = RegistryLexicon.resolveAny(noun);
            if (resolved.isEmpty()) return null; // Can't resolve → LLM
            JsonObject args = new JsonObject();
            args.addProperty("item", resolved);
            args.addProperty("count", 1);
            return immediate("craft", args, "craft.ack");
        }

        // ── Give: "X 줘" / "X 가져와" (only simple 2-word: "검 줘", "활 줘") ──
        if (verb.equals("줘") || verb.equals("가져와") || verb.equals("가져와줘") || verb.equals("꺼내줘")) {
            // Only match if noun is a SINGLE word (no spaces) to avoid grabbing complex sentences
            if (noun.contains(" ")) return null; // "나무 곡괭이 만들어서 나한테" → LLM
            String resolved = RegistryLexicon.resolveAny(noun);
            String item = resolved.isEmpty() ? noun : resolved;
            JsonObject args = new JsonObject();
            args.addProperty("item", item);
            args.addProperty("count", 1);
            return immediate("give_item", args, "give_item.ack");
        }

        // ── Goto: "X 가" / "X 가줘" / "X 가봐" ─────────────────────────
        // Only match for place-like targets, not items.
        if (verb.equals("가줘") || verb.equals("가봐") || verb.equals("가자")) {
            // "가" alone is too ambiguous — skip it
            JsonObject args = new JsonObject();
            args.addProperty("target", noun);
            return immediate("goto", args, "goto.ack");
        }

        // ── Eat: "X 먹어" / "X 먹어줘" ─────────────────────────────────
        if (verb.equals("먹어") || verb.equals("먹어줘")) {
            // "먹어" without a noun is caught by exact match above
            String resolved = RegistryLexicon.resolveAny(noun);
            String item = resolved.isEmpty() ? noun : resolved;
            JsonObject args = new JsonObject();
            args.addProperty("item", item);
            return immediate("eat", args, "eat.ack");
        }

        // ── Attack: "X 공격해" / "X 때려" ───────────────────────────────
        if (verb.equals("공격해") || verb.equals("공격해줘") || verb.equals("때려") || verb.equals("때려줘")) {
            String resolved = RegistryLexicon.resolveAny(noun);
            String target = resolved.isEmpty() ? noun : resolved;
            JsonObject args = new JsonObject();
            args.addProperty("target", target);
            return immediate("attack", args, "attack.ack");
        }

        return null;
    }

    /**
     * Strip common Korean particles from the end of a noun.
     * "작업대를" → "작업대", "나무가" → "나무", "돌을" → "돌"
     */
    private static String stripKoreanParticles(String noun) {
        // Strip from the END of the last word
        // Multi-word nouns: only strip from the last token
        String[] tokens = noun.split(" ");
        String last = tokens[tokens.length - 1];
        for (String particle : new String[]{"를", "을", "이를", "에게", "한테", "에서", "이", "가", "의", "에", "도", "은", "는", "좀"}) {
            if (last.endsWith(particle) && last.length() > particle.length()) {
                last = last.substring(0, last.length() - particle.length());
                break; // only strip one particle
            }
        }
        tokens[tokens.length - 1] = last;
        return String.join(" ", tokens).trim();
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
        // Korean ("멈춰/멈춰줘"는 stay로 라우팅 — 여기서 제외)
        if (normalized.equals("그만") || normalized.equals("중지") || normalized.equals("취소")
                || normalized.equals("그만해") || normalized.equals("그만해줘")
                || normalized.equals("중단")
                || normalized.equals("하지마") || normalized.equals("하지마라")) {
            return true;
        }
        // English
        return normalized.equals("stop") || normalized.equals("cancel")
            || normalized.equals("stop it") || normalized.equals("cancel that")
            || normalized.equals("nevermind") || normalized.equals("never mind")
            || normalized.equals("abort");
    }

    // ── Dismiss detection ───────────────────────────────────────────────────

    private boolean isDismiss(String normalized) {
        return normalized.equals("go away") || normalized.equals("dismiss")
            || normalized.equals("leave") || normalized.equals("leave me")
            || normalized.equals("go home") || normalized.equals("dismissed");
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

    private void logDecision(String normalized, RouteDecision decision) {
        switch (decision) {
            case ImmediateRoute ir ->
                LOGGER.info("[ROUTER] FAST_PATH: '{}' → {} (speech={})", normalized, ir.skillName(), ir.speechKey());
            case RejectRoute rr ->
                LOGGER.info("[ROUTER] REJECT: '{}' → {}", normalized, rr.reasonKey());
            case FallbackRoute ignored ->
                LOGGER.info("[ROUTER] FALLBACK: '{}' → LLM", normalized);
        }
    }
}
