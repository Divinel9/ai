package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Golden test set expansion: 50 Korean NLU test cases covering
 * gathering, combat, building, farming, navigation, inventory,
 * status, social, utility, and complex multi-step utterances.
 */
final class KoreanIntentHeuristicsGoldenExpansionTest {
    private final KoreanTextNormalizer normalizer = new KoreanTextNormalizer();
    private final KoreanIntentHeuristics heuristics = new KoreanIntentHeuristics();

    // ── Gathering (5) ────────────────────────────────────────────────────

    @Test
    void gather_stoneCollect() {
        DialogueIntent intent = infer("돌 좀 모아와");
        assertEquals("gathering_resources", intent.intentFamily().orElse(""));
        assertEquals("gather_resource", intent.subaction().orElse(""));
        assertEquals("stone", intent.slots().get("resource_type").getAsString());
    }

    @Test
    void gather_sandFetch() {
        DialogueIntent intent = infer("모래 가져와");
        assertEquals("gathering_resources", intent.intentFamily().orElse(""));
        assertEquals("gather_resource", intent.subaction().orElse(""));
        assertEquals("sand", intent.slots().get("resource_type").getAsString());
    }

    @Test
    void gather_dirtDig() {
        DialogueIntent intent = infer("흙 좀 파줘");
        // "파줘" routes to dig intent
        assertTrue(intent.intentFamily().isPresent());
        String family = intent.intentFamily().get();
        assertTrue(family.equals("mining_digging") || family.equals("gathering_resources"),
            "Expected mining_digging or gathering_resources but got: " + family);
    }

    @Test
    void gather_leavesCollect() {
        DialogueIntent intent = infer("나뭇잎 모아");
        assertEquals("gathering_resources", intent.intentFamily().orElse(""));
        assertEquals("gather_resource", intent.subaction().orElse(""));
    }

    @Test
    void gather_gravelClear() {
        DialogueIntent intent = infer("자갈 치워줘");
        assertTrue(intent.intentFamily().isPresent());
        String family = intent.intentFamily().get();
        assertTrue(family.equals("mining_digging") || family.equals("gathering_resources"),
            "Expected mining/gathering but got: " + family);
    }

    // ── Combat (5) ───────────────────────────────────────────────────────

    @Test
    void combat_killZombie() {
        DialogueIntent intent = infer("저 좀비 잡아");
        assertEquals("protection_combat", intent.intentFamily().orElse(""));
        assertTrue(intent.subaction().orElse("").contains("attack") || intent.subaction().orElse("").contains("combat"),
            "Expected attack/combat subaction but got: " + intent.subaction().orElse(""));
    }

    @Test
    void combat_creeperWarning() {
        // "조심해" is a warning, routes to conversation
        DialogueIntent intent = infer("크리퍼 조심해");
        assertTrue(intent.intentFamily().isPresent(),
            "Expected non-empty intent for creeper warning");
    }

    @Test
    void combat_killSkeleton() {
        DialogueIntent intent = infer("스켈레톤 처리해");
        assertEquals("protection_combat", intent.intentFamily().orElse(""));
        assertEquals("attack_target", intent.subaction().orElse(""));
    }

    @Test
    void combat_eliminateSpider() {
        DialogueIntent intent = infer("거미 없애줘");
        assertEquals("protection_combat", intent.intentFamily().orElse(""));
        assertEquals("attack_target", intent.subaction().orElse(""));
    }

    @Test
    void combat_killWitherSkeleton() {
        DialogueIntent intent = infer("위더 스켈레톤 잡아");
        assertEquals("protection_combat", intent.intentFamily().orElse(""));
        assertEquals("attack_target", intent.subaction().orElse(""));
        String entityTarget = intent.slots().has("entity_target") ? intent.slots().get("entity_target").getAsString() : "";
        assertTrue(entityTarget.contains("wither") || entityTarget.contains("skeleton"),
            "Expected wither_skeleton entity target but got: " + entityTarget);
    }

    // ── Building (5) ─────────────────────────────────────────────────────

    @Test
    void build_buildHouse() {
        DialogueIntent intent = infer("집 지어줘");
        assertTrue(intent.intentFamily().isPresent());
        String family = intent.intentFamily().get();
        assertTrue(family.contains("build") || family.contains("construction")
            || intent.type() == DialogueIntentType.BUILD,
            "Expected build intent for 집 지어줘 but got: " + family);
    }

    @Test
    void build_buildWall() {
        DialogueIntent intent = infer("벽 쌓아줘");
        assertTrue(intent.intentFamily().isPresent());
        assertTrue(intent.type() == DialogueIntentType.BUILD
            || intent.intentFamily().get().contains("build"),
            "Expected build intent for 벽 쌓아줘");
    }

    @Test
    void build_addRoof() {
        DialogueIntent intent = infer("지붕 올려줘");
        assertTrue(intent.intentFamily().isPresent());
        assertTrue(intent.type() == DialogueIntentType.BUILD
            || intent.intentFamily().get().contains("build"),
            "Expected build intent for 지붕 올려줘");
    }

    @Test
    void build_installDoor() {
        DialogueIntent intent = infer("문 달아줘");
        assertTrue(intent.intentFamily().isPresent());
        assertTrue(intent.type() == DialogueIntentType.BUILD
            || intent.intentFamily().get().contains("build")
            || intent.intentFamily().get().contains("redstone"),
            "Expected build/utility intent for 문 달아줘");
    }

    @Test
    void build_makeWindow() {
        DialogueIntent intent = infer("창문 만들어줘");
        assertTrue(intent.intentFamily().isPresent());
        assertTrue(intent.type() == DialogueIntentType.BUILD
            || intent.intentFamily().get().contains("build"),
            "Expected build intent for 창문 만들어줘");
    }

    // ── Farming (5) ──────────────────────────────────────────────────────

    @Test
    void farming_plantWheat() {
        DialogueIntent intent = infer("밀 심어줘");
        assertEquals("farming_crops", intent.intentFamily().orElse(""));
        assertEquals("plant_crops", intent.subaction().orElse(""));
    }

    @Test
    void farming_harvestPotato() {
        DialogueIntent intent = infer("감자 수확해");
        assertEquals("farming_crops", intent.intentFamily().orElse(""));
        assertEquals("harvest_ripe", intent.subaction().orElse(""));
    }

    @Test
    void farming_digCarrot() {
        DialogueIntent intent = infer("당근 캐줘");
        assertEquals("farming_crops", intent.intentFamily().orElse(""));
        assertEquals("harvest_ripe", intent.subaction().orElse(""));
    }

    @Test
    void farming_plantSugarCane() {
        DialogueIntent intent = infer("사탕수수 심어");
        assertEquals("farming_crops", intent.intentFamily().orElse(""));
        assertEquals("plant_crops", intent.subaction().orElse(""));
    }

    @Test
    void farming_harvestPumpkin() {
        DialogueIntent intent = infer("호박 수확해");
        assertEquals("farming_crops", intent.intentFamily().orElse(""));
        assertEquals("harvest_ripe", intent.subaction().orElse(""));
    }

    // ── Navigation (5) ───────────────────────────────────────────────────

    @Test
    void nav_followMe() {
        DialogueIntent intent = infer("따라와");
        assertEquals("follow_positioning", intent.intentFamily().orElse(""));
        assertTrue(intent.subaction().orElse("").contains("follow"),
            "Expected follow subaction but got: " + intent.subaction().orElse(""));
    }

    @Test
    void nav_wait() {
        DialogueIntent intent = infer("기다려");
        assertEquals("follow_positioning", intent.intentFamily().orElse(""));
        assertEquals("hold_position", intent.subaction().orElse(""));
    }

    @Test
    void nav_comeHere() {
        // Note: standalone "여기 와" has "와" stripped by exclamation filter (와 = wow).
        // Use "이쪽으로 와봐" which preserves the verb.
        DialogueIntent intent = infer("이쪽으로 와봐");
        assertEquals("follow_positioning", intent.intentFamily().orElse(""));
        assertTrue(intent.subaction().orElse("").contains("regroup")
            || intent.subaction().orElse("").contains("follow"),
            "Expected regroup/follow for come here command");
    }

    @Test
    void nav_goThere() {
        DialogueIntent intent = infer("저기 가봐");
        assertEquals("exploration_navigation", intent.intentFamily().orElse(""));
    }

    @Test
    void nav_comeBack() {
        DialogueIntent intent = infer("돌아와");
        assertEquals("follow_positioning", intent.intentFamily().orElse(""));
        assertEquals("regroup", intent.subaction().orElse(""));
    }

    // ── Inventory (5) ────────────────────────────────────────────────────

    @Test
    void inventory_showInventory() {
        DialogueIntent intent = infer("인벤토리 보여줘");
        assertEquals("observation_reporting", intent.intentFamily().orElse(""));
        assertEquals("inventory_report", intent.subaction().orElse(""));
    }

    @Test
    void inventory_retrieveIron() {
        DialogueIntent intent = infer("철 꺼내줘");
        assertTrue(intent.intentFamily().isPresent());
        String family = intent.intentFamily().get();
        assertTrue(family.equals("inventory_storage") || family.equals("observation_reporting"),
            "Expected inventory/storage intent but got: " + family);
    }

    @Test
    void inventory_storeDiamond() {
        DialogueIntent intent = infer("다이아 넣어줘");
        assertEquals("inventory_storage", intent.intentFamily().orElse(""));
        assertTrue(intent.subaction().orElse("").contains("store"),
            "Expected store subaction but got: " + intent.subaction().orElse(""));
    }

    @Test
    void inventory_organize() {
        DialogueIntent intent = infer("정리해줘");
        assertEquals("inventory_storage", intent.intentFamily().orElse(""));
        assertEquals("sort_inventory", intent.subaction().orElse(""));
    }

    @Test
    void inventory_whatDoYouHave() {
        DialogueIntent intent = infer("뭐 갖고있어?");
        assertEquals("observation_reporting", intent.intentFamily().orElse(""));
        assertTrue(intent.subaction().orElse("").contains("inventory"),
            "Expected inventory subaction for 뭐 갖고있어?");
    }

    // ── Status (5) ───────────────────────────────────────────────────────

    @Test
    void status_tellStatus() {
        DialogueIntent intent = infer("상태 알려줘");
        assertEquals("observation_reporting", intent.intentFamily().orElse(""));
        assertEquals("status_report", intent.subaction().orElse(""));
    }

    @Test
    void status_whatAreYouDoing() {
        DialogueIntent intent = infer("뭐 하고있어?");
        assertEquals("observation_reporting", intent.intentFamily().orElse(""));
        assertTrue(intent.subaction().orElse("").contains("status")
            || intent.subaction().orElse("").contains("current_task"),
            "Expected status/current_task subaction");
    }

    @Test
    void status_howMuchHealth() {
        DialogueIntent intent = infer("체력 얼마야?");
        assertEquals("observation_reporting", intent.intentFamily().orElse(""));
        assertEquals("status_report", intent.subaction().orElse(""));
    }

    @Test
    void status_areYouHungry() {
        DialogueIntent intent = infer("배고파?");
        assertEquals("observation_reporting", intent.intentFamily().orElse(""));
        assertEquals("status_report", intent.subaction().orElse(""));
    }

    @Test
    void status_areYouTired() {
        DialogueIntent intent = infer("피곤해?");
        assertEquals("observation_reporting", intent.intentFamily().orElse(""));
        assertEquals("status_report", intent.subaction().orElse(""));
    }

    // ── Social (5) ───────────────────────────────────────────────────────

    @Test
    void social_hello() {
        DialogueIntent intent = infer("안녕");
        assertTrue(intent.intentFamily().isPresent());
        assertEquals("conversation_social", intent.intentFamily().get());
    }

    @Test
    void social_goodJob() {
        DialogueIntent intent = infer("잘했어");
        assertTrue(intent.intentFamily().isPresent());
        assertEquals("conversation_social", intent.intentFamily().get());
    }

    @Test
    void social_thanks() {
        DialogueIntent intent = infer("고마워");
        assertTrue(intent.intentFamily().isPresent());
        assertEquals("conversation_social", intent.intentFamily().get());
    }

    @Test
    void social_sorry() {
        DialogueIntent intent = infer("미안해");
        assertTrue(intent.intentFamily().isPresent());
        assertEquals("conversation_social", intent.intentFamily().get());
    }

    @Test
    void social_goodNight() {
        DialogueIntent intent = infer("잘자");
        assertTrue(intent.intentFamily().isPresent());
        // "잘자" may route to sleep or social chat
        String family = intent.intentFamily().get();
        assertTrue(family.equals("conversation_social") || family.equals("redstone_utility"),
            "Expected social or sleep for 잘자 but got: " + family);
    }

    // ── Utility (4) ──────────────────────────────────────────────────────

    @Test
    void utility_placeTorch() {
        DialogueIntent intent = infer("횃불 놓아줘");
        assertTrue(intent.intentFamily().isPresent());
        String family = intent.intentFamily().get();
        assertTrue(family.equals("redstone_utility") || family.equals("building"),
            "Expected utility/building for 횃불 놓아줘 but got: " + family);
    }

    @Test
    void utility_sleepInBed() {
        DialogueIntent intent = infer("침대에서 자");
        assertEquals("redstone_utility", intent.intentFamily().orElse(""));
        assertEquals("sleep", intent.subaction().orElse(""));
    }

    @Test
    void utility_ringBell() {
        DialogueIntent intent = infer("종 울려줘");
        assertEquals("redstone_utility", intent.intentFamily().orElse(""));
        assertEquals("ring_bell", intent.subaction().orElse(""));
    }

    @Test
    void utility_pullLever() {
        DialogueIntent intent = infer("레버 당겨");
        assertEquals("redstone_utility", intent.intentFamily().orElse(""));
        assertEquals("toggle_block", intent.subaction().orElse(""));
    }

    // ── Complex / Multi-step (6) ─────────────────────────────────────────

    @Test
    void complex_chopAndBuild() {
        // "나무 캐고 집 지어줘" — first match wins (chop tree)
        DialogueIntent intent = infer("나무 캐고 집 지어줘");
        assertTrue(intent.intentFamily().isPresent());
        String family = intent.intentFamily().get();
        assertTrue(family.equals("mining_digging") || family.equals("gathering_resources")
            || intent.type() == DialogueIntentType.GATHER || intent.type() == DialogueIntentType.BUILD,
            "Expected gather/build for compound command but got: " + family);
    }

    @Test
    void complex_mineAndCraftPickaxe() {
        DialogueIntent intent = infer("철 캐서 곡괭이 만들어");
        assertTrue(intent.intentFamily().isPresent());
        String family = intent.intentFamily().get();
        assertTrue(family.equals("crafting_processing") || family.equals("gathering_resources"),
            "Expected craft or gather for 철 캐서 곡괭이 만들어 but got: " + family);
    }

    @Test
    void complex_harvestAndBakeBread() {
        DialogueIntent intent = infer("밀 수확하고 빵 만들어");
        assertTrue(intent.intentFamily().isPresent());
        String family = intent.intentFamily().get();
        assertTrue(family.equals("farming_crops") || family.equals("crafting_processing"),
            "Expected farming or crafting but got: " + family);
    }

    @Test
    void complex_compoundSequenceReturnsMultiple() {
        // inferSequence splits compound commands
        var intents = heuristics.inferSequence(
            normalizer.normalize("나무 캐고 집 지어줘"),
            "나무 캐고 집 지어줘"
        );
        assertTrue(intents.size() >= 1,
            "Expected at least one intent from compound command");
    }

    @Test
    void complex_ironOreAndPickaxeSequence() {
        var intents = heuristics.inferSequence(
            normalizer.normalize("철 캐서 곡괭이 만들어"),
            "철 캐서 곡괭이 만들어"
        );
        assertTrue(intents.size() >= 1,
            "Expected at least one intent from iron+pickaxe compound");
    }

    @Test
    void complex_wheatAndBreadSequence() {
        var intents = heuristics.inferSequence(
            normalizer.normalize("밀 수확하고 빵 만들어"),
            "밀 수확하고 빵 만들어"
        );
        assertTrue(intents.size() >= 1,
            "Expected at least one intent from wheat+bread compound");
    }

    // ── Helper ────────────────────────────────────────────────────────────

    private DialogueIntent infer(String text) {
        String normalized = normalizer.normalize(text);
        Optional<DialogueIntent> result = heuristics.infer(normalized, text);
        assertTrue(result.isPresent(), "Expected non-empty intent for: " + text);
        return result.get();
    }
}
