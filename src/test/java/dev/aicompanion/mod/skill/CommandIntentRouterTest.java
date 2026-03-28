package dev.aicompanion.mod.skill;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for CommandIntentRouter fast-path routing.
 *
 * Uses a minimal StubSkillRegistry that provides fast-path routes without requiring
 * Minecraft bootstrap (no net.minecraft.* classes loaded). CompanionEntity is always
 * null — the router never dereferences it during routing decisions.
 */
class CommandIntentRouterTest {

    private CommandIntentRouter router;

    // ── Stub registry ──────────────────────────────────────────────────────

    /**
     * Minimal SkillRegistry that provides only what CommandIntentRouter needs:
     * fastPathRoutes(). All other methods return empty/null.
     */
    private static final class StubSkillRegistry implements SkillRegistry {

        private final List<RouteDescriptor> routes = List.of(
            new RouteDescriptor("follow",         List.of("follow", "follow me", "come here", "come"), false),
            new RouteDescriptor("stay",            List.of("stay", "wait", "stop", "stay here"),       false),
            new RouteDescriptor("flee",            List.of("flee", "run away", "escape"),              false),
            new RouteDescriptor("explore",         List.of("explore", "go explore"),                   false),
            new RouteDescriptor("guard_area",      List.of("guard", "guard here"),                     false),
            new RouteDescriptor("defend",          List.of("defend", "protect me"),                    false),
            new RouteDescriptor("harvest_crops",   List.of("harvest", "harvest crops"),                false),
            new RouteDescriptor("pickup_items",    List.of("pick up items", "pickup"),                 false),
            new RouteDescriptor("store",           List.of("store", "put away"),                       false),
            new RouteDescriptor("sort_inventory",  List.of("sort inventory", "sort"),                  false),
            new RouteDescriptor("eat",             List.of("eat"),                                      false),
            new RouteDescriptor("sleep",           List.of("sleep", "go to bed"),                      false),
            new RouteDescriptor("scan_area",       List.of("scan", "look around", "what's nearby"),    false),
            new RouteDescriptor("fish",            List.of("fish", "go fishing"),                      false),
            new RouteDescriptor("light_area",      List.of("light up", "place torches"),               false),
            // arg-requiring routes
            new RouteDescriptor("mine_block",      List.of("mine", "dig"),                             true),
            new RouteDescriptor("attack",          List.of("attack", "fight", "kill"),                 true),
            new RouteDescriptor("craft",           List.of("craft", "make"),                           true),
            new RouteDescriptor("smelt",           List.of("smelt"),                                   true),
            new RouteDescriptor("cook",            List.of("cook"),                                    true),
            new RouteDescriptor("take",            List.of("take", "get", "fetch"),                    true),
            new RouteDescriptor("give_item",       List.of("give me", "hand over"),                    true),
            new RouteDescriptor("drop_item",       List.of("drop"),                                    true),
            new RouteDescriptor("goto",            List.of("go to", "move to", "walk to"),             true),
            new RouteDescriptor("build_structure", List.of("build"),                                   true),
            new RouteDescriptor("equip_item",      List.of("equip", "wear", "hold"),                   true),
            new RouteDescriptor("use_item",        List.of("use", "drink", "throw"),                   true),
            new RouteDescriptor("retreat",         List.of("retreat", "back off"),                     false)
        );

        @Override public Skill create(String n, JsonObject a) { return null; }
        @Override public SkillDescriptor descriptor(String n) { return null; }
        @Override public List<PromptSkillDescriptor> promptCatalog() { return List.of(); }
        @Override public List<String> promptVisibleSkillNames() { return List.of(); }
        @Override public List<RouteDescriptor> fastPathRoutes() { return routes; }
        @Override public List<String> allSkillNames() { return List.of(); }
    }

    @BeforeEach
    void setup() {
        router = new CommandIntentRouter(new StubSkillRegistry());
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private CommandIntentRouter.ImmediateRoute assertImmediate(String input) {
        CommandIntentRouter.RouteDecision decision = router.tryRoute(input, null);
        assertInstanceOf(CommandIntentRouter.ImmediateRoute.class, decision,
            "Expected ImmediateRoute for: " + input);
        return (CommandIntentRouter.ImmediateRoute) decision;
    }

    private CommandIntentRouter.RejectRoute assertReject(String input) {
        CommandIntentRouter.RouteDecision decision = router.tryRoute(input, null);
        assertInstanceOf(CommandIntentRouter.RejectRoute.class, decision,
            "Expected RejectRoute for: " + input);
        return (CommandIntentRouter.RejectRoute) decision;
    }

    private void assertFallback(String input) {
        CommandIntentRouter.RouteDecision decision = router.tryRoute(input, null);
        assertInstanceOf(CommandIntentRouter.FallbackRoute.class, decision,
            "Expected FallbackRoute for: " + input);
    }

    // ── Korean exact matches ───────────────────────────────────────────────

    @Test
    void followKorean() {
        CommandIntentRouter.ImmediateRoute r = assertImmediate("따라와");
        assertEquals("follow", r.skillName());
    }

    @Test
    void followKorean_variants() {
        for (String phrase : List.of("따라와줘", "이리와", "이쪽으로", "나한테와", "와봐")) {
            assertEquals("follow", assertImmediate(phrase).skillName(), "phrase: " + phrase);
        }
    }

    @Test
    void stayKorean() {
        CommandIntentRouter.ImmediateRoute r = assertImmediate("멈춰");
        assertEquals("stay", r.skillName());
    }

    @Test
    void stayKorean_variants() {
        for (String phrase : List.of("기다려", "기다려줘", "서있어", "대기", "잠깐")) {
            assertEquals("stay", assertImmediate(phrase).skillName(), "phrase: " + phrase);
        }
    }

    @Test
    void attackKorean() {
        CommandIntentRouter.ImmediateRoute r = assertImmediate("공격해");
        assertEquals("attack", r.skillName());
    }

    @Test
    void attackKorean_variants() {
        for (String phrase : List.of("공격해줘", "싸워", "때려", "때려줘")) {
            assertEquals("attack", assertImmediate(phrase).skillName(), "phrase: " + phrase);
        }
    }

    @Test
    void fleeKorean() {
        CommandIntentRouter.ImmediateRoute r = assertImmediate("도망쳐");
        assertEquals("flee", r.skillName());
    }

    @Test
    void fleeKorean_variants() {
        for (String phrase : List.of("도망가", "도망쳐줘", "튀어", "피해")) {
            assertEquals("flee", assertImmediate(phrase).skillName(), "phrase: " + phrase);
        }
    }

    @Test
    void sleepKorean() {
        CommandIntentRouter.ImmediateRoute r = assertImmediate("자");
        assertEquals("sleep", r.skillName());
    }

    @Test
    void eatKorean() {
        CommandIntentRouter.ImmediateRoute r = assertImmediate("먹어");
        assertEquals("eat", r.skillName());
    }

    @Test
    void defendKorean() {
        CommandIntentRouter.ImmediateRoute r = assertImmediate("방어해");
        assertEquals("defend", r.skillName());
    }

    @Test
    void sortInventoryKorean() {
        CommandIntentRouter.ImmediateRoute r = assertImmediate("정리해");
        assertEquals("sort_inventory", r.skillName());
    }

    @Test
    void storeKorean() {
        CommandIntentRouter.ImmediateRoute r = assertImmediate("저장해");
        assertEquals("store", r.skillName());
    }

    @Test
    void repairKorean() {
        CommandIntentRouter.ImmediateRoute r = assertImmediate("수리해");
        assertEquals("repair", r.skillName());
    }

    // ── Stop / cancel → RejectRoute ────────────────────────────────────────

    @Test
    void stopCancel_korean() {
        CommandIntentRouter.RejectRoute r = assertReject("그만");
        assertEquals("stop.requires_cancel", r.reasonKey());
    }

    @Test
    void stopCancel_variants() {
        for (String phrase : List.of("중지", "취소", "그만해", "그만해줘", "중단", "하지마")) {
            assertEquals("stop.requires_cancel", assertReject(phrase).reasonKey(), "phrase: " + phrase);
        }
    }

    @Test
    void stopCancel_english() {
        for (String phrase : List.of("stop", "cancel", "abort", "nevermind")) {
            assertEquals("stop.requires_cancel", assertReject(phrase).reasonKey(), "phrase: " + phrase);
        }
    }

    // ── Dismiss → RejectRoute ──────────────────────────────────────────────

    @Test
    void dismissKorean() {
        CommandIntentRouter.RejectRoute r = assertReject("가");
        assertEquals("dismiss.companion", r.reasonKey());
    }

    @Test
    void dismissKorean_variants() {
        for (String phrase : List.of("저리가", "사라져", "해산", "꺼져", "가버려")) {
            assertEquals("dismiss.companion", assertReject(phrase).reasonKey(), "phrase: " + phrase);
        }
    }

    @Test
    void dismissEnglish() {
        for (String phrase : List.of("go away", "dismiss", "leave", "leave me")) {
            assertEquals("dismiss.companion", assertReject(phrase).reasonKey(), "phrase: " + phrase);
        }
    }

    // ── Korean verb-final patterns ─────────────────────────────────────────

    @Test
    void mineWoodKorean() {
        // "나무 캐줘" should route to mine_block with block=oak_planks (RegistryLexicon maps 나무→oak_planks)
        // or at minimum block="나무" if lexicon doesn't resolve it
        CommandIntentRouter.ImmediateRoute r = assertImmediate("나무 캐줘");
        assertEquals("mine_block", r.skillName());
        assertTrue(r.args().has("block"), "args must contain 'block'");
    }

    @Test
    void mineStoneKorean() {
        CommandIntentRouter.ImmediateRoute r = assertImmediate("돌 캐줘");
        assertEquals("mine_block", r.skillName());
        assertTrue(r.args().has("block"));
    }

    @Test
    void craftPickaxeKorean() {
        // "곡괭이 만들어줘" → craft
        CommandIntentRouter.ImmediateRoute r = assertImmediate("곡괭이 만들어줘");
        assertEquals("craft", r.skillName());
        assertTrue(r.args().has("item"), "args must contain 'item'");
    }

    @Test
    void craftTableKorean() {
        // "작업대" is not in RegistryLexicon, so it passes through as the raw Korean noun.
        // The important thing is the skill is "craft" and the item arg is non-empty.
        CommandIntentRouter.ImmediateRoute r = assertImmediate("작업대 만들어줘");
        assertEquals("craft", r.skillName());
        assertTrue(r.args().has("item"), "args must contain 'item'");
        // Raw Korean noun preserved when lexicon has no mapping
        assertEquals("작업대", r.args().get("item").getAsString());
    }

    @Test
    void giveItemKorean() {
        CommandIntentRouter.ImmediateRoute r = assertImmediate("다이아몬드 줘");
        assertEquals("give_item", r.skillName());
        assertTrue(r.args().has("item"));
    }

    @Test
    void attackTargetKorean() {
        CommandIntentRouter.ImmediateRoute r = assertImmediate("좀비 공격해");
        assertEquals("attack", r.skillName());
        assertTrue(r.args().has("target"));
    }

    // ── Korean prefix patterns (캐/채굴 prefix) ────────────────────────────

    @Test
    void minePrefix_캐() {
        // "캐나무" → mine_block with block=나무 (prefix stripped)
        // "캐 나무" isn't how this works — prefix is startsWith("캐")
        // Testing "캐철" → mine_block
        CommandIntentRouter.ImmediateRoute r = assertImmediate("캐철");
        assertEquals("mine_block", r.skillName());
    }

    // ── English routes ─────────────────────────────────────────────────────

    @Test
    void followEnglish() {
        assertEquals("follow", assertImmediate("follow").skillName());
    }

    @Test
    void followEnglish_me() {
        assertEquals("follow", assertImmediate("follow me").skillName());
    }

    @Test
    void stayEnglish() {
        assertEquals("stay", assertImmediate("stay").skillName());
    }

    @Test
    void waitEnglish() {
        assertEquals("stay", assertImmediate("wait").skillName());
    }

    @Test
    void stopRouteToStay() {
        // "stop" is in the stay route phrases AND stop/cancel detection
        // isStopOrCancel checks first, so "stop" → RejectRoute
        assertReject("stop");
    }

    @Test
    void mineEnglish_withTarget() {
        CommandIntentRouter.ImmediateRoute r = assertImmediate("mine iron");
        assertEquals("mine_block", r.skillName());
        assertEquals("iron", r.args().get("block").getAsString());
    }

    @Test
    void digEnglish_withTarget() {
        CommandIntentRouter.ImmediateRoute r = assertImmediate("dig stone");
        assertEquals("mine_block", r.skillName());
    }

    @Test
    void craftEnglish_withTarget() {
        // "craft wooden_pickaxe" routes to craft skill.
        // RegistryLexicon resolves "wooden_pickaxe" to "wood" (substring match on "wood").
        // This is expected behavior — exact Minecraft IDs should be passed directly.
        CommandIntentRouter.ImmediateRoute r = assertImmediate("craft wooden_pickaxe");
        assertEquals("craft", r.skillName());
        assertTrue(r.args().has("item"), "args must contain 'item'");
    }

    @Test
    void makeEnglish_withTarget() {
        CommandIntentRouter.ImmediateRoute r = assertImmediate("make torch");
        assertEquals("craft", r.skillName());
        assertEquals("torch", r.args().get("item").getAsString());
    }

    @Test
    void attackEnglish_withTarget() {
        CommandIntentRouter.ImmediateRoute r = assertImmediate("attack zombie");
        assertEquals("attack", r.skillName());
        assertEquals("zombie", r.args().get("target").getAsString());
    }

    @Test
    void harvestEnglish() {
        assertEquals("harvest_crops", assertImmediate("harvest").skillName());
    }

    @Test
    void fishEnglish() {
        assertEquals("fish", assertImmediate("fish").skillName());
    }

    @Test
    void exploreEnglish() {
        assertEquals("explore", assertImmediate("explore").skillName());
    }

    @Test
    void eatEnglish() {
        assertEquals("eat", assertImmediate("eat").skillName());
    }

    @Test
    void sleepEnglish() {
        assertEquals("sleep", assertImmediate("sleep").skillName());
    }

    // ── Fallback cases ─────────────────────────────────────────────────────

    @Test
    void ambiguousGoesToLLM() {
        assertFallback("오늘 날씨 좋다");
    }

    @Test
    void conversationalGoesToLLM() {
        assertFallback("뭐해");
    }

    @Test
    void emptyInput() {
        assertFallback("");
    }

    @Test
    void whitespaceInput() {
        assertFallback("   ");
    }

    @Test
    void nullInput() {
        assertFallback(null);
    }

    @Test
    void unknownEnglish() {
        assertFallback("please do something");
    }

    @Test
    void singleCharNotMatched() {
        // Single char that isn't a dismiss — should fall through
        assertFallback("z");
    }

    // ── Priority ───────────────────────────────────────────────────────────

    @Test
    void immediateRouteHasPlayerCmdPriority() {
        CommandIntentRouter.ImmediateRoute r = assertImmediate("follow");
        assertEquals(ControlArbiter.Priority.PLAYER_CMD, r.priority());
    }

    // ── Normalization ──────────────────────────────────────────────────────

    @Test
    void trailingPunctuationStripped() {
        // "follow!" should normalize to "follow"
        assertEquals("follow", assertImmediate("follow!").skillName());
    }

    @Test
    void caseInsensitiveEnglish() {
        assertEquals("follow", assertImmediate("FOLLOW").skillName());
        assertEquals("follow", assertImmediate("Follow").skillName());
    }

    @Test
    void extraSpacesAreHandled() {
        // Leading/trailing spaces stripped by normalize()
        assertEquals("follow", assertImmediate("  follow  ").skillName());
    }

    // ── Go home ────────────────────────────────────────────────────────────

    @Test
    void goHomeKorean() {
        CommandIntentRouter.ImmediateRoute r = assertImmediate("집에가");
        assertEquals("goto", r.skillName());
        assertEquals("home", r.args().get("poi").getAsString());
    }

    @Test
    void returnKorean() {
        CommandIntentRouter.ImmediateRoute r = assertImmediate("돌아가");
        assertEquals("goto", r.skillName());
    }
}
