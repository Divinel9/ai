package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.ai.AutonomousActivityController;
import dev.aicompanion.mod.ai.CompanionBrain;
import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.ai.emotion.EmotionController;
import dev.aicompanion.mod.ai.personality.PersonalityType;
import dev.aicompanion.mod.behavior.CompanionBehaviorSettings;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.observation.ObservationReportHandler;
import dev.aicompanion.mod.relationship.RelationshipState;
import dev.aicompanion.mod.task.learning.LearningSystemManager;
import java.util.List;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class AsyncDialogueOrchestratorDialogueQualityTest {
    @Test
    void recognizesShortAcknowledgementVariants() {
        assertTrue(AsyncDialogueOrchestrator.isShortAcknowledgementForTest("응"));
        assertTrue(AsyncDialogueOrchestrator.isShortAcknowledgementForTest("ㅇㅇ"));
        assertFalse(AsyncDialogueOrchestrator.isShortAcknowledgementForTest("안녕"));
    }

    @Test
    void usesUnknownFallbackOnlyForShortUnrecognizedChat() {
        DialogueIntent chat = DialogueIntent.freeform("뭐지", 0.3D, "heuristic-chat")
            .withOmniMetadata("conversation_social", "chat", new JsonObject(), false, null, List.of("CHAT"));
        DialogueIntent greeting = DialogueIntent.freeform("안녕", 0.3D, "heuristic-chat")
            .withOmniMetadata("conversation_social", "chat", new JsonObject(), false, null, List.of("CHAT"));

        assertTrue(AsyncDialogueOrchestrator.shouldUseUnknownUtteranceFallbackForTest("뭐지", chat));
        assertFalse(AsyncDialogueOrchestrator.shouldUseUnknownUtteranceFallbackForTest("안녕", greeting));
    }

    @Test
    void detectsRepeatedUtterancesWithinShortWindow() {
        assertTrue(AsyncDialogueOrchestrator.shouldTreatAsRepeatedUtteranceForTest("크리퍼 먼저", "크리퍼 먼저", 3L));
        assertFalse(AsyncDialogueOrchestrator.shouldTreatAsRepeatedUtteranceForTest("크리퍼 먼저", "크리퍼 먼저", 9L));
        assertFalse(AsyncDialogueOrchestrator.shouldTreatAsRepeatedUtteranceForTest("크리퍼 먼저", "스켈레톤 먼저", 3L));
    }

    @Test
    void resolvesDangerDialogueKindForCombatIntent() {
        DialogueIntent combat = DialogueIntent.freeform("도와줘", 0.8D, "heuristic")
            .withOmniMetadata("protection_combat", "attack_target", new JsonObject(), false, null, List.of("COMBAT_SUPPORT"));

        assertEquals(DialogueSystemIntegrator.DialogueKind.DANGER, AsyncDialogueOrchestrator.resolveDialogueKindForTest(combat));
    }

    @Test
    void buildsDiscoveryContextForObservationHistory() {
        AsyncDialogueOrchestrator orchestrator = new AsyncDialogueOrchestrator();
        UUID playerId = UUID.randomUUID();
        orchestrator.playerActivityTrackerForTest().recordActivity(playerId, "gather");
        orchestrator.conversationHistoryForTest().addTurn(
            playerId,
            new PlayerConversationHistory.ConversationTurn("주변 어때", "안전해", 10L)
        );
        DialogueIntent observation = DialogueIntent.freeform("뭐 보여", 0.7D, "heuristic")
            .withOmniMetadata("observation_reporting", "status_report", new JsonObject(), false, null, List.of("CHAT"));

        DialogueSystemIntegrator.DialogueContext context = orchestrator.buildDialogueQualityContextForTest(null, playerId, observation, 1234L);

        assertEquals(DialogueSystemIntegrator.DialogueKind.DISCOVERY, context.kind());
        assertEquals("gather", context.activityHint());
        assertTrue(context.trustLevel() > 0.35F);
    }

    @Test
    void buildsDangerQualityContextFromRuntimeBundle() {
        AsyncDialogueOrchestrator orchestrator = new AsyncDialogueOrchestrator();
        ObservationReportHandler reportHandler = new ObservationReportHandler();
        NbtCompound root = new NbtCompound();
        NbtCompound state = new NbtCompound();
        NbtCompound frequencyState = new NbtCompound();
        NbtList history = new NbtList();
        NbtCompound entry = new NbtCompound();
        entry.putLong("Tick", 240L);
        entry.putString("ReportCode", "observation:danger_surface:level=critical:reason=warden:severity=96");
        entry.putString("Type", "danger_surface");
        entry.putString("Channel", "alert");
        entry.putString("Tone", "urgent");
        entry.putString("Trend", "rising");
        entry.putInt("RepeatCount", 1);
        entry.putDouble("Urgency", 0.96D);
        history.add(entry);
        frequencyState.put("History", history);
        state.put("report_frequency_state", frequencyState);
        root.put("observation_report_state", state);
        reportHandler.readNbt(root);

        AutonomousActivityController controller = Mockito.mock(AutonomousActivityController.class);
        Mockito.when(controller.currentActivityStatusCode()).thenReturn("autonomy:state:key=patrol-base:action=patrol_area:score=2.00");
        Mockito.when(controller.recentActivityStatuses(2)).thenReturn(List.of("autonomy:state:key=patrol-base:action=patrol_area:score=2.00"));
        Mockito.when(controller.recentAutonomyEventCodes(2)).thenReturn(List.of("autonomy:event:type=start:key=patrol-base"));
        Mockito.when(controller.recentActivityStatCodes(2)).thenReturn(List.of());

        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setLastWorkCycleSummary("observation:time_weather:phase=night:weather=thunder");
        settings.setLastAutonomousDecision("patrol-base");
        settings.setLastAutonomousDecisionReason("danger_pressure_high");

        CompanionBrain brain = Mockito.mock(CompanionBrain.class);
        LearningSystemManager learning = new LearningSystemManager();
        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getCompanionBrain()).thenReturn(brain);
        Mockito.when(companion.getBehaviorSettings()).thenReturn(settings);
        Mockito.when(companion.getLearningSystemManager()).thenReturn(learning);
        Mockito.when(companion.getRelationshipState()).thenReturn(new RelationshipState());
        Mockito.when(companion.getEmotionController()).thenReturn(new EmotionController());
        Mockito.when(companion.getPersonalityType()).thenReturn(PersonalityType.CURIOUS);
        Mockito.when(companion.getPerceptionSnapshot()).thenReturn(CompanionPerceptionSnapshot.empty());
        Mockito.when(companion.getHealth()).thenReturn(20.0F);
        Mockito.when(brain.getObservationReportHandler()).thenReturn(reportHandler);
        Mockito.when(brain.getAutonomousActivityController()).thenReturn(controller);

        DialogueIntent observation = DialogueIntent.freeform("지금 왜 위험해", 0.7D, "heuristic")
            .withOmniMetadata("observation_reporting", "status_report", new JsonObject(), false, null, List.of("CHAT"));

        DialogueSystemIntegrator.DialogueContext context =
            orchestrator.buildDialogueQualityContextForTest(companion, UUID.randomUUID(), observation, 7788L);

        assertEquals(DialogueSystemIntegrator.DialogueKind.DANGER, context.kind());
        assertEquals("patrol", context.activityHint());
        assertEquals("thunder", context.weatherHint());
        assertTrue(context.toneHint().contains("dialogue:tone:urgent"));
        assertTrue(context.recentCombat());
        assertTrue(context.night());
    }

    @Test
    void escalatesAnnoyanceStatusForRepeatedCommands() {
        AsyncDialogueOrchestrator orchestrator = new AsyncDialogueOrchestrator();

        assertEquals("dialogue:annoyance:mild", orchestrator.annoyanceStatusCodeForTest(2));
        assertEquals("dialogue:annoyance:moderate", orchestrator.annoyanceStatusCodeForTest(3));
        assertEquals("dialogue:annoyance:severe", orchestrator.annoyanceStatusCodeForTest(5));
    }

    @Test
    void profanityInputReturnsWarningReply() {
        AsyncDialogueOrchestrator orchestrator = new AsyncDialogueOrchestrator();

        DialogueIntent reply = orchestrator.previewIntentForTest("씨발 뭐해").orElseThrow();

        assertTrue(reply.generatedReply().orElse("").contains("nlu:profanity:warning"));
    }

    @Test
    void exclamationChatCanReturnEmotionShareStatus() {
        AsyncDialogueOrchestrator orchestrator = new AsyncDialogueOrchestrator();
        assertEquals("nlu:emotion:share", orchestrator.exclamationStatusForTest("우와"));
    }

    @Test
    void lowParseAccuracyCanExposeParseFailedStatus() {
        AsyncDialogueOrchestrator orchestrator = new AsyncDialogueOrchestrator();

        orchestrator.previewIntentForTest("뭐지");
        orchestrator.previewIntentForTest("씨발 뭐해");

        assertTrue(orchestrator.parseAccuracyForTest() < 0.75D);
        assertEquals("nlu:parse:failed", orchestrator.lowAccuracyStatusForTest());
    }

    @Test
    void directionParserCanSurfaceDirectionStatus() {
        AsyncDialogueOrchestrator orchestrator = new AsyncDialogueOrchestrator();

        assertEquals("nlu:direction:toward_player", orchestrator.directionStatusForTest("이쪽이 좋아"));
        assertEquals("nlu:direction:left", orchestrator.directionStatusForTest("왼쪽 좀 봐"));
    }

    @Test
    void timeParserCanSurfaceDelayAndResumeStatuses() {
        AsyncDialogueOrchestrator orchestrator = new AsyncDialogueOrchestrator();

        assertEquals("nlu:task:delay=200", orchestrator.timeStatusForTest("조금 후에 얘기하자"));
        assertEquals("nlu:task:resume", orchestrator.timeStatusForTest("계속 말해줘"));
    }

    @Test
    void additionalParsersCanSurfaceExclusionTargetAndIdiomStatuses() {
        AsyncDialogueOrchestrator orchestrator = new AsyncDialogueOrchestrator();

        assertEquals("nlu:exclude:크리퍼", orchestrator.exclusionStatusForTest("크리퍼 말고"));
        assertEquals("nlu:target:all", orchestrator.targetStatusForTest("모든 적 처리해"));
        assertEquals("nlu:target:self", orchestrator.targetStatusForTest("나 지켜"));
        assertEquals("nlu:target:nearest", orchestrator.targetStatusForTest("가장 가까운 적부터"));
        assertEquals("nlu:quantity:64", orchestrator.idiomStatusForTest("한 무더기만 가져와"));
        assertTrue(orchestrator.idiomStatusForTest("끝까지 캐").contains("nlu:quantity:until_complete"));
    }

    @Test
    void incompleteAndPipelineHelpersExposePreviewStatuses() {
        AsyncDialogueOrchestrator orchestrator = new AsyncDialogueOrchestrator();

        assertEquals("nlu:incomplete:marker", orchestrator.incompleteMarkerStatusForTest("그거 좀"));
        assertEquals("", orchestrator.pipelineStatusForTest("안녕"));
    }

    @Test
    void conditionalAndContextHelpersExposePreviewStatuses() {
        AsyncDialogueOrchestrator orchestrator = new AsyncDialogueOrchestrator();

        assertEquals("nlu:conditional:event=적:action=싸워줘", orchestrator.conditionalStatusForTest("적 오면 싸워줘"));
        assertEquals("nlu:conditional:time=밤_되면:action=집으로", orchestrator.conditionalStatusForTest("밤 되면 집으로"));
        assertTrue(orchestrator.contextReferenceStatusForTest("그거 더 해", "mining", "").contains("nlu:context:repeat=mining"));
        assertTrue(orchestrator.contextReferenceStatusForTest("다시", "", "building").contains("nlu:context:retry=building"));
    }

    @Test
    void intentResolverHelperExposesPrioritySpeedAndSentimentStatuses() {
        AsyncDialogueOrchestrator orchestrator = new AsyncDialogueOrchestrator();

        String urgent = orchestrator.resolvedIntentStatusForTest("화나니까 저거 처리해 빨리");
        String implied = orchestrator.resolvedIntentStatusForTest("배고프다");
        String joke = orchestrator.resolvedIntentStatusForTest("죽여줘 ㅋㅋ");

        assertTrue(urgent.contains("nlu:intent:priority=high"));
        assertTrue(implied.contains("nlu:intent:implied_food"));
        assertTrue(joke.contains("nlu:intent:joke"));
    }
}
