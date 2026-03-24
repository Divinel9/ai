package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.personality.PersonalityType;
import java.util.List;
import org.junit.jupiter.api.Test;

final class Round2DialoguePhase6Test {
    @Test
    void miningPatternCatalogContainsTwentyPatterns() {
        assertEquals(20, new IntentPatternMining().patterns().size());
    }

    @Test
    void emergencyPatternCatalogContainsTwentyPatterns() {
        assertEquals(20, new IntentPatternEmergency().patterns().size());
    }

    @Test
    void slangNormalizerExpandsShortForms() {
        SlangNormalizer normalizer = new SlangNormalizer();
        assertTrue(normalizer.normalize("pls check inv asap").text().contains("please"));
    }

    @Test
    void typoCorrectorFixesInventoryMisspelling() {
        TypoCorrector corrector = new TypoCorrector();
        assertEquals("inventory", corrector.correct("invetory").corrected());
    }

    @Test
    void homophoneResolverUsesDomain() {
        HomophoneResolver resolver = new HomophoneResolver();
        assertEquals("ore", resolver.resolve("ore", "mining").canonical());
    }

    @Test
    void contextDisambiguatorUsesPriorIntentForHome() {
        ContextDisambiguator disambiguator = new ContextDisambiguator();
        assertEquals("navigation:home", disambiguator.disambiguate("home", "navigation", false, false).decision());
    }

    @Test
    void multiCommandChainerJoinsCommandsInOrder() {
        MultiCommandChainer chainer = new MultiCommandChainer();
        assertEquals(2, chainer.chain(List.of("mine", "return"), true).commands().size());
    }

    @Test
    void feedbackLearnerAdjustsScore() {
        FeedbackResponseLearner learner = new FeedbackResponseLearner();
        assertTrue(learner.learn("ack", "good", true).score() > 0);
    }

    @Test
    void dialoguePersonalityFilterAddsTonePrefix() {
        DialoguePersonalityFilter filter = new DialoguePersonalityFilter();
        assertTrue(filter.filter("Proceed.", PersonalityType.BRAVE).response().contains("tone:bold"));
    }

    @Test
    void emotionAwareResponderTagsEmotion() {
        EmotionAwareResponder responder = new EmotionAwareResponder();
        assertTrue(responder.respond("stay ready", EmotionState.ALERT, true).response().contains("emotion:alert"));
    }

    @Test
    void relationshipAwareResponderUsesCloseStageAtHighTrust() {
        RelationshipAwareResponder responder = new RelationshipAwareResponder();
        assertTrue(responder.respond("I am here", 90, true).response().contains("relationship:close"));
    }

    @Test
    void situationAwareResponderMarksDanger() {
        SituationAwareResponder responder = new SituationAwareResponder();
        assertTrue(responder.respond("fall back", "combat", true).tag().contains("danger"));
    }
}
