package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class KoreanIntentHeuristicsRegressionTest {
    private final KoreanTextNormalizer normalizer = new KoreanTextNormalizer();
    private final KoreanIntentHeuristics heuristics = new KoreanIntentHeuristics();

    @Test
    void marksLeashAndMoveAsExplicitUnsupportedAnimalRuntime() {
        DialogueIntent intent = infer("\ub9ac\ub4dc\ub85c \ub370\ub9ac\uace0 \uac00");

        assertEquals("animals_husbandry", intent.intentFamily().orElseThrow());
        assertEquals("leash_and_move", intent.subaction().orElseThrow());
        assertTrue(intent.unsupportedReason().isPresent());
    }

    @Test
    void keepsNearbyTradeInspectionSupported() {
        DialogueIntent intent = infer("\uadfc\ucc98 \uc8fc\ubbfc \uac70\ub798 \ud655\uc778\ud574");

        assertEquals("villagers_trade", intent.intentFamily().orElseThrow());
        assertEquals("open_trade", intent.subaction().orElseThrow());
        assertTrue(intent.unsupportedReason().isEmpty());
    }

    @Test
    void keepsShortDigUtteranceOnDigPath() {
        DialogueIntent intent = infer("\ub545\ud30c");

        assertEquals(DialogueIntentType.DIG, intent.type());
        assertEquals("mining_digging", intent.intentFamily().orElseThrow());
        assertEquals("dig_here", intent.subaction().orElseThrow());
    }

    @Test
    void keepsDeicticBoundedBlockBreakOnDigPath() {
        DialogueIntent intent = infer("\uC800 \uBE14\uB85D \uC138 \uAC1C \uAE68");

        assertEquals(DialogueIntentType.DIG, intent.type());
        assertEquals("mining_digging", intent.intentFamily().orElseThrow());
        assertEquals("dig_here", intent.subaction().orElseThrow());
        assertEquals("dig near player", intent.slots().get("terrain_target").getAsString());
        assertEquals(3, intent.slots().get("item_count").getAsInt());
    }

    @Test
    void keepsNearbySlimeRequestOnCombatPath() {
        DialogueIntent intent = infer("\uadfc\ucc98 \uc2ac\ub77c\uc784 \uc7a1\uc544\uc918");

        assertEquals(DialogueIntentType.COMBAT, intent.type());
        assertEquals("protection_combat", intent.intentFamily().orElseThrow());
        assertEquals("attack_target", intent.subaction().orElseThrow());
        assertEquals("slime", intent.slots().get("entity_target").getAsString());
        assertTrue(intent.slots().get("nearby_only").getAsBoolean());
    }

    @Test
    void keepsNearbyHostileRequestOnCombatPath() {
        DialogueIntent intent = infer("\uadfc\ucc98 hostile \uc7a1\uc544\uc918");

        assertEquals(DialogueIntentType.COMBAT, intent.type());
        assertEquals("protection_combat", intent.intentFamily().orElseThrow());
        assertEquals("attack_target", intent.subaction().orElseThrow());
        assertEquals("hostile", intent.slots().get("entity_target").getAsString());
        assertTrue(intent.slots().get("nearby_only").getAsBoolean());
    }

    @Test
    void routesRunAwayRequestToRecoveryAction() {
        DialogueIntent intent = infer("\ub3c4\ub9dd\uccd0");

        assertEquals("fluids_fire_hazards", intent.intentFamily().orElseThrow());
        assertEquals("recover_to_safety", intent.subaction().orElseThrow());
        assertEquals("RECOVER_TO_SAFETY", intent.canonicalActions().get(0));
        assertEquals("retreat", intent.slots().get("recovery_mode").getAsString());
    }

    @Test
    void routesHideRequestToRecoveryAction() {
        DialogueIntent intent = infer("\uc228\uc790");

        assertEquals("fluids_fire_hazards", intent.intentFamily().orElseThrow());
        assertEquals("recover_to_safety", intent.subaction().orElseThrow());
        assertEquals("RECOVER_TO_SAFETY", intent.canonicalActions().get(0));
        assertEquals("hide", intent.slots().get("recovery_mode").getAsString());
    }

    @Test
    void routesDangerRetreatRequestToRecoveryAction() {
        DialogueIntent intent = infer("\uc704\ud5d8\ud558\ub2c8 \ube60\uc838");

        assertEquals("fluids_fire_hazards", intent.intentFamily().orElseThrow());
        assertEquals("recover_to_safety", intent.subaction().orElseThrow());
        assertEquals("RECOVER_TO_SAFETY", intent.canonicalActions().get(0));
        assertEquals("retreat", intent.slots().get("recovery_mode").getAsString());
    }

    @Test
    void keepsSpecificCreeperRequestOnCombatPath() {
        DialogueIntent intent = infer("\ud06c\ub9ac\ud37c \uc7a1\uc544\uc918");

        assertEquals(DialogueIntentType.COMBAT, intent.type());
        assertEquals("protection_combat", intent.intentFamily().orElseThrow());
        assertEquals("creeper", intent.slots().get("entity_target").getAsString());
        assertEquals("creeper", intent.slots().get("entity_filter").getAsString());
    }

    @Test
    void keepsSpecificSkeletonRequestOnCombatPath() {
        DialogueIntent intent = infer("\uc2a4\ucf08\ub808\ud1a4 \ucc98\ub9ac\ud574");

        assertEquals(DialogueIntentType.COMBAT, intent.type());
        assertEquals("protection_combat", intent.intentFamily().orElseThrow());
        assertEquals("skeleton", intent.slots().get("entity_target").getAsString());
        assertEquals("skeleton", intent.slots().get("entity_filter").getAsString());
    }

    @Test
    void routesKeepDistanceRequestToSupportedFollowPath() {
        DialogueIntent intent = infer("\uc870\uae08 \ub5a8\uc5b4\uc838\uc11c \ub530\ub77c\uc640");

        assertEquals(DialogueIntentType.FOLLOW, intent.type());
        assertEquals("follow_positioning", intent.intentFamily().orElseThrow());
        assertEquals("keep_distance", intent.subaction().orElseThrow());
        assertEquals("FOLLOW_PLAYER", intent.canonicalActions().get(0));
        assertEquals("far", intent.slots().get("distance_policy").getAsString());
        assertTrue(intent.slots().get("distance_blocks").getAsDouble() >= 5.5D);
        assertTrue(intent.unsupportedReason().isEmpty());
    }

    @Test
    void routesGuardAreaRequestToSupportedMovementPath() {
        DialogueIntent intent = infer("\uc5ec\uae30 \uc8fc\ubcc0 \uac10\uc2dc\ud574");

        assertEquals(DialogueIntentType.FOLLOW, intent.type());
        assertEquals("follow_positioning", intent.intentFamily().orElseThrow());
        assertEquals("guard_area", intent.subaction().orElseThrow());
        assertEquals("GUARD_AREA", intent.canonicalActions().get(0));
        assertTrue(intent.slots().has("radius"));
        assertTrue(intent.unsupportedReason().isEmpty());
    }

    @Test
    void routesPatrolAreaRequestToSupportedMovementPath() {
        DialogueIntent intent = infer("\uc9d1 \uc8fc\ubcc0 \uc21c\ucc30\ud574");

        assertEquals("follow_positioning", intent.intentFamily().orElseThrow());
        assertEquals("patrol_area", intent.subaction().orElseThrow());
        assertEquals("PATROL_AREA", intent.canonicalActions().get(0));
        assertTrue(intent.unsupportedReason().isEmpty());
    }

    @Test
    void routesLeadWayRequestToSupportedMovementPath() {
        DialogueIntent intent = infer("\uc55e\uc7a5\uc11c");

        assertEquals("follow_positioning", intent.intentFamily().orElseThrow());
        assertEquals("lead_way", intent.subaction().orElseThrow());
        assertEquals("LEAD_WAY", intent.canonicalActions().get(0));
        assertTrue(intent.unsupportedReason().isEmpty());
    }

    @Test
    void keepsSignTextRequestExplicitlyUnsupportedOnUtilityPath() {
        DialogueIntent intent = infer("\ud45c\uc9c0\ud310\uc5d0 \uc9d1 \uc774\ub984 \uc368\uc918");

        assertEquals("redstone_utility", intent.intentFamily().orElseThrow());
        assertEquals("sign_text", intent.subaction().orElseThrow());
        assertTrue(intent.unsupportedReason().isPresent());
    }

    @Test
    void routesJukeboxRequestToSupportedUtilityPath() {
        DialogueIntent intent = infer("\uc8fc\ud06c\ubc15\uc2a4 \ud2c0\uc5b4\uc918");

        assertEquals("redstone_utility", intent.intentFamily().orElseThrow());
        assertEquals("jukebox", intent.subaction().orElseThrow());
        assertEquals("PLAY_JUKEBOX", intent.canonicalActions().get(0));
        assertTrue(intent.unsupportedReason().isEmpty());
    }

    @Test
    void routesExplicitTaskQueueReportToSupportedTaskControlPath() {
        DialogueIntent intent = infer("\uc9c0\uae08 \uc791\uc5c5 \ubaa9\ub85d \ubcf4\uc5ec\uc918");

        assertEquals("system_voice_task_control", intent.intentFamily().orElseThrow());
        assertEquals("show_task_queue", intent.subaction().orElseThrow());
        assertEquals("REPORT_TASK_QUEUE", intent.canonicalActions().get(0));
        assertFalse(intent.clarificationRequired());
        assertTrue(intent.unsupportedReason().isEmpty());
    }

    @Test
    void routesPauseAndResumeToImmediateTaskControlActions() {
        DialogueIntent pauseIntent = infer("\uc7a0\uae50 \uba48\ucdb0");
        DialogueIntent resumeIntent = infer("\uc774\uc5b4\uc11c \ud574");

        assertEquals("system_voice_task_control", pauseIntent.intentFamily().orElseThrow());
        assertEquals("pause_resume", pauseIntent.subaction().orElseThrow());
        assertEquals("PAUSE_TASK", pauseIntent.canonicalActions().get(0));
        assertFalse(pauseIntent.slots().get("enabled").getAsBoolean());

        assertEquals("system_voice_task_control", resumeIntent.intentFamily().orElseThrow());
        assertEquals("pause_resume", resumeIntent.subaction().orElseThrow());
        assertEquals("RESUME_TASK", resumeIntent.canonicalActions().get(0));
        assertTrue(resumeIntent.slots().get("enabled").getAsBoolean());
    }

    @Test
    void routesVoicePolicyRequestsToTaskControlFamily() {
        DialogueIntent voiceOnly = infer("\uc74c\uc131\ub9cc \ud574");
        DialogueIntent voiceAndText = infer("\ucc44\ud305\ub3c4 \uac19\uc774 \ubcf4\uc5ec\uc918");
        DialogueIntent subtitleOnly = infer("\ub9d0\ud558\uc9c0 \ub9d0\uace0 \uc790\ub9c9\ub9cc");

        assertEquals("system_voice_task_control", voiceOnly.intentFamily().orElseThrow());
        assertEquals("voice_policy", voiceOnly.subaction().orElseThrow());
        assertTrue(voiceOnly.slots().get("voice_enabled").getAsBoolean());
        assertFalse(voiceOnly.slots().get("subtitle_enabled").getAsBoolean());

        assertEquals("voice_policy", voiceAndText.subaction().orElseThrow());
        assertTrue(voiceAndText.slots().get("voice_enabled").getAsBoolean());
        assertTrue(voiceAndText.slots().get("subtitle_enabled").getAsBoolean());

        assertEquals("voice_policy", subtitleOnly.subaction().orElseThrow());
        assertFalse(subtitleOnly.slots().get("voice_enabled").getAsBoolean());
        assertTrue(subtitleOnly.slots().get("subtitle_enabled").getAsBoolean());
    }

    @Test
    void routesStandbyRequestToImmediateTaskControlAction() {
        DialogueIntent intent = infer("\uc2a4\ud0e0\ubc14\uc774");

        assertEquals("system_voice_task_control", intent.intentFamily().orElseThrow());
        assertEquals("despawn_or_standby", intent.subaction().orElseThrow());
        assertEquals("ENTER_STANDBY_MODE", intent.canonicalActions().get(0));
        assertTrue(intent.unsupportedReason().isEmpty());
    }

    @Test
    void routesDiagnosticsRequestToReadOnlyTaskControlAction() {
        DialogueIntent intent = infer("\uc9c4\ub2e8 \ub85c\uadf8 \ubcf4\uc5ec\uc918");

        assertEquals("system_voice_task_control", intent.intentFamily().orElseThrow());
        assertEquals("diagnostics", intent.subaction().orElseThrow());
        assertEquals("REPORT_DIAGNOSTICS", intent.canonicalActions().get(0));
        assertTrue(intent.unsupportedReason().isEmpty());
    }

    @Test
    void routesExplicitTaskCancelToImmediateTaskControlAction() {
        DialogueIntent intent = infer("\uc9c0\uae08 \uc791\uc5c5 \ucde8\uc18c");

        assertEquals("system_voice_task_control", intent.intentFamily().orElseThrow());
        assertEquals("cancel_task", intent.subaction().orElseThrow());
        assertEquals("CANCEL_TASK", intent.canonicalActions().get(0));
        assertTrue(intent.unsupportedReason().isEmpty());
    }

    private DialogueIntent infer(String utterance) {
        return this.heuristics.infer(this.normalizer.normalize(utterance), utterance).orElseThrow();
    }
}
