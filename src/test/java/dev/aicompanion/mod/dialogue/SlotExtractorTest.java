package dev.aicompanion.mod.dialogue;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SlotExtractorTest {

    // ── extractQuantity ───────────────────────────────────────────────────────

    @Test
    void extractQuantity_digitWithSuffix() {
        assertEquals(3, SlotExtractor.extractQuantity("3개"));
        assertEquals(10, SlotExtractor.extractQuantity("10블록"));
        assertEquals(5, SlotExtractor.extractQuantity("5개만"));
    }

    @Test
    void extractQuantity_koreanNumerals() {
        assertEquals(1, SlotExtractor.extractQuantity("하나"));
        assertEquals(2, SlotExtractor.extractQuantity("두 블록"));
        assertEquals(5, SlotExtractor.extractQuantity("다섯개"));
        assertEquals(10, SlotExtractor.extractQuantity("열"));
    }

    @Test
    void extractQuantity_englishWords() {
        assertEquals(1, SlotExtractor.extractQuantity("one block"));
        assertEquals(3, SlotExtractor.extractQuantity("three ore"));
        assertEquals(7, SlotExtractor.extractQuantity("seven times"));
    }

    @Test
    void extractQuantity_fuzzyWords() {
        assertEquals(4, SlotExtractor.extractQuantity("조금만 캐줘"));
        assertEquals(16, SlotExtractor.extractQuantity("많이 모아줘"));
        assertEquals(64, SlotExtractor.extractQuantity("한 스택 가져와"));
    }

    @Test
    void extractQuantity_noMatch_returnsZero() {
        assertEquals(0, SlotExtractor.extractQuantity("그냥 캐줘"));
        assertEquals(0, SlotExtractor.extractQuantity(""));
        assertEquals(0, SlotExtractor.extractQuantity(null));
    }

    // ── extractDirection ─────────────────────────────────────────────────────

    @Test
    void extractDirection_forward() {
        assertEquals("forward", SlotExtractor.extractDirection("앞으로 파줘"));
        assertEquals("forward", SlotExtractor.extractDirection("tunnel forward"));
    }

    @Test
    void extractDirection_down() {
        assertEquals("down", SlotExtractor.extractDirection("아래로 파줘"));
        assertEquals("down", SlotExtractor.extractDirection("stairs down"));
    }

    @Test
    void extractDirection_unknown_returnsEmpty() {
        assertEquals("", SlotExtractor.extractDirection("랜덤 방향"));
        assertEquals("", SlotExtractor.extractDirection(null));
    }

    // ── extractEntityTarget ───────────────────────────────────────────────────

    @Test
    void extractEntityTarget_resolvesViaLexicon() {
        assertEquals("zombie", SlotExtractor.extractEntityTarget("좀비"));
        assertEquals("pig", SlotExtractor.extractEntityTarget("돼지 잡아줘"));
        assertEquals("hostile", SlotExtractor.extractEntityTarget("모르는 몹")); // "몹" maps to hostile
        assertEquals("", SlotExtractor.extractEntityTarget("완전히 알 수 없는 대상"));
    }

    // ── extractBlockTarget ────────────────────────────────────────────────────

    @Test
    void extractBlockTarget_resolvesViaLexicon() {
        assertEquals("coal", SlotExtractor.extractBlockTarget("석탄 캐줘"));
        assertEquals("diamond", SlotExtractor.extractBlockTarget("다이아 캐줘"));
        assertEquals("", SlotExtractor.extractBlockTarget("알 수 없는 블록"));
    }

    // ── extractItemTarget ─────────────────────────────────────────────────────

    @Test
    void extractItemTarget_resolvesViaLexicon() {
        assertEquals("pickaxe", SlotExtractor.extractItemTarget("곡괭이 들어"));
        assertEquals("sword", SlotExtractor.extractItemTarget("검 착용해줘"));
        assertEquals("", SlotExtractor.extractItemTarget("모르는 아이템"));
    }

    // ── extractRadius ─────────────────────────────────────────────────────────

    @Test
    void extractRadius_explicit() {
        assertEquals(10, SlotExtractor.extractRadius("반경 10블록"));
        assertEquals(5, SlotExtractor.extractRadius("5칸 안에"));
        assertEquals(16, SlotExtractor.extractRadius("16 blocks around"));
    }

    @Test
    void extractRadius_defaultKeyword() {
        assertEquals(8, SlotExtractor.extractRadius("주변에 있는"));
        assertEquals(8, SlotExtractor.extractRadius("근처 적들"));
    }

    @Test
    void extractRadius_noRadius_returnsZero() {
        assertEquals(0, SlotExtractor.extractRadius("그냥 공격해"));
        assertEquals(0, SlotExtractor.extractRadius(null));
    }

    // ── extractQuantity edge cases (Phase 8) ─────────────────────────────────

    @Test
    void extractQuantity_dueoGae_returnsTwo() {
        assertEquals(2, SlotExtractor.extractQuantity("두어 개 캐줘"));
        assertEquals(2, SlotExtractor.extractQuantity("두어개만"));
    }

    @Test
    void extractQuantity_seoneorGae_returnsThree() {
        assertEquals(3, SlotExtractor.extractQuantity("서너 개 가져와"));
        assertEquals(3, SlotExtractor.extractQuantity("서너개"));
    }

    @Test
    void extractQuantity_myeotGae_returnsThree() {
        assertEquals(3, SlotExtractor.extractQuantity("몇 개 캐줘"));
        assertEquals(3, SlotExtractor.extractQuantity("몇개만"));
        assertEquals(3, SlotExtractor.extractQuantity("몇 블록 파줘"));
    }

    @Test
    void extractQuantity_gadeuk_returnsFullStack() {
        assertEquals(64, SlotExtractor.extractQuantity("가득 채워줘"));
        assertEquals(64, SlotExtractor.extractQuantity("가득 캐와줘"));
    }

    @Test
    void extractQuantity_banStack_returnsHalfStack() {
        assertEquals(32, SlotExtractor.extractQuantity("반 스택 캐줘"));
        assertEquals(32, SlotExtractor.extractQuantity("반스택만"));
    }
}
