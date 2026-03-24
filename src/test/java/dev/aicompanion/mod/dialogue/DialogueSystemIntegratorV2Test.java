package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.ai.emotion.EmotionController;
import dev.aicompanion.mod.behavior.CompanionBehaviorSettings;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.relationship.RelationshipState;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class DialogueSystemIntegratorV2Test {
    @Test
    void testFullContextBuild() {
        DialogueSystemIntegrator integrator = new DialogueSystemIntegrator();
        assertEquals(DialogueSystemIntegrator.DialogueKind.SUCCESS, integrator.buildDialogueContext(null, "안녕").kind());
    }

    @Test
    void buildDialogueContextUsesObservationSummaryForDangerHints() {
        DialogueSystemIntegrator integrator = new DialogueSystemIntegrator();
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setLastDialogueContextSummary(
            "observation:danger_surface:level=critical:reason=warden:severity=96 | observation:time_weather:phase=night:weather=thunder"
        );
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getBehaviorSettings()).thenReturn(settings);
        Mockito.when(companion.getEmotionController()).thenReturn(new EmotionController());
        Mockito.when(companion.getRelationshipState()).thenReturn(new RelationshipState());
        Mockito.when(companion.getPerceptionSnapshot()).thenReturn(CompanionPerceptionSnapshot.empty());

        DialogueSystemIntegrator.DialogueContext context = integrator.buildDialogueContext(companion, "뭐 봤어");
        assertEquals(DialogueSystemIntegrator.DialogueKind.DANGER, context.kind());
        assertEquals("thunder", context.weatherHint());
        assertTrue(context.night());
        assertEquals("dialogue:tone:urgent", context.toneHint());
    }

    @Test
    void buildDialogueContextUsesObservationSummaryForDiscoveryHints() {
        DialogueSystemIntegrator integrator = new DialogueSystemIntegrator();
        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setLastDialogueContextSummary(
            "observation:scan_area:filter=hostile:count=3:top=zombie | observation:inspect_target:type=entity:id=zombie:health=12.0:max_health=20.0"
        );
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getBehaviorSettings()).thenReturn(settings);
        Mockito.when(companion.getEmotionController()).thenReturn(new EmotionController());
        Mockito.when(companion.getRelationshipState()).thenReturn(new RelationshipState());
        Mockito.when(companion.getPerceptionSnapshot()).thenReturn(CompanionPerceptionSnapshot.empty());

        DialogueSystemIntegrator.DialogueContext context = integrator.buildDialogueContext(companion, "상황 말해");
        assertEquals(DialogueSystemIntegrator.DialogueKind.DISCOVERY, context.kind());
        assertEquals("explore", context.activityHint());
        assertEquals("dialogue:tone:curious", context.toneHint());
    }

    @Test
    void testDialogueSystemTick() {
        DialogueSystemIntegrator integrator = new DialogueSystemIntegrator();
        assertTrue(integrator.tickDialogueSystem(null, 5L).contains("dialogue:success:"));
    }
}
