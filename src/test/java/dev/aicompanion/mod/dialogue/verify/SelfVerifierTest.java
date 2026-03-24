package dev.aicompanion.mod.dialogue.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.dialogue.skill.SkillCategory;
import dev.aicompanion.mod.dialogue.skill.SkillResult;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class SelfVerifierTest {
    @Test
    void combatVerificationFlagsEnvironmentalFailureForExplosiveLoss() {
        SelfVerifier verifier = new SelfVerifier();
        VerificationContext context = VerificationContext.builder()
            .skillName("combat_creeper")
            .category(SkillCategory.COMBAT)
            .durationTicks(120L)
            .companionHealthBefore(20.0D)
            .companionHealthAfter(8.0D)
            .playerHealthBefore(20.0D)
            .playerHealthAfter(20.0D)
            .targetEliminated(false)
            .targetExploded(true)
            .build();

        VerificationResult result = verifier.verify(
            SkillResult.failure("combat:failed", 250L, "combat_failed", Map.of("skill", "combat_creeper")),
            verifier.buildCombatCriteria(),
            context
        );

        assertFalse(result.passed());
        assertEquals(FailureCause.ENVIRONMENTAL_HAZARD, result.failureCause());
    }

    @Test
    void dialogueVerificationPassesWhenPlayerRepliesWithinWindow() {
        SelfVerifier verifier = new SelfVerifier();
        VerificationContext context = VerificationContext.builder()
            .skillName("dialogue_chat_status")
            .category(SkillCategory.DIALOGUE)
            .playerReply("okay")
            .responseDelayTicks(40L)
            .dialogueContinued(true)
            .build();

        VerificationResult result = verifier.verify(
            SkillResult.success("dialogue:ok", 120L, Map.of("skill", "dialogue_chat_status")),
            verifier.buildDialogueCriteria(),
            context
        );

        assertTrue(result.passed());
        assertEquals(1.0D, result.score());
    }

    @Test
    void verificationResultsRoundTripThroughNbt() {
        SelfVerifier verifier = new SelfVerifier();
        VerificationContext context = VerificationContext.builder()
            .skillName("dialogue_warning")
            .category(SkillCategory.DIALOGUE)
            .playerReply("")
            .responseDelayTicks(SelfVerifier.RESPONSE_WAIT_TICKS + 1L)
            .build();
        verifier.verify(
            SkillResult.failure("dialogue:timeout", 300L, "timeout", Map.of("skill", "dialogue_warning")),
            verifier.buildDialogueCriteria(),
            context
        );

        NbtCompound nbt = new NbtCompound();
        verifier.writeNbt(nbt);

        SelfVerifier restored = new SelfVerifier();
        restored.readNbt(nbt);

        assertTrue(restored.statusSnapshot().get("dialogue_verification_recent").contains("verification:analysis:fail"));
    }
}
