package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class KoreanTextNormalizerTest {
    private final KoreanTextNormalizer normalizer = new KoreanTextNormalizer();

    @Test
    void normalizesCommonCompanionCallSpacing() {
        assertEquals("동료 따라와", this.normalizer.normalize("동료 야, 따라 와!"));
    }

    @Test
    void normalizesWaitAndInventoryVariants() {
        assertEquals("기다려", this.normalizer.normalize("가만히 있어"));
        assertEquals("인벤토리 보여줘", this.normalizer.normalize("인벤 보여줘"));
    }

    @Test
    void normalizesTalkativenessPhrases() {
        assertEquals("조용", this.normalizer.normalize("말 좀 줄여"));
        assertEquals("많이 말해", this.normalizer.normalize("말 많이 해"));
    }
}