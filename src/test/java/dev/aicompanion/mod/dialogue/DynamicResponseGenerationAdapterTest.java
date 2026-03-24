package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.behavior.RuntimeTaskResult;
import dev.aicompanion.mod.task.CompanionTask;
import org.junit.jupiter.api.Test;

final class DynamicResponseGenerationAdapterTest {
    @Test
    void diagnosticsSummaryIncludesFullVoiceLatencyBreakdown() {
        String summary = DynamicResponseGenerationAdapter.formatDiagnosticsSummary(
            "openai",
            "none",
            "COMBAT target=slime rationale=test plan=[1:COMBAT_SUPPORT]",
            "running",
            2,
            "combat_support",
            "combat_support:completed:tick=480:detail=cleared slime",
            12L,
            840L,
            910L,
            70L,
            2L,
            4L,
            420L,
            435L,
            180L,
            1180L,
            3L,
            2.5D
        );

        assertTrue(summary.contains("interpreter=openai"));
        assertTrue(summary.contains("runtime=combat_support:completed:tick=480:detail=cleared slime"));
        assertTrue(summary.contains("route_ms=435"));
        assertTrue(summary.contains("inflight_rejects=2"));
        assertTrue(summary.contains("voice_total_ms=1180"));
        assertTrue(summary.contains("dup_transcripts=3"));
        assertTrue(summary.contains("danger=2.5"));
    }

    @Test
    void formatsVerifiedRuntimeResultFromStructuredOutcome() {
        DynamicResponseGenerationAdapter adapter = new DynamicResponseGenerationAdapter();
        String success = adapter.formatVerifiedRuntimeResult(
            new RuntimeTaskResult("task", "BUILD_STRUCTURE", true, "Finished structure build near 5, 64, 5", "completed", 480L)
        );
        String failure = adapter.formatVerifiedRuntimeResult(
            new RuntimeTaskResult("task", "OPEN_VILLAGER_TRADE", false, "no nearby merchant", "failed", 512L)
        );

        assertTrue(success.contains("build structure"));
        assertTrue(success.contains("completed"));
        assertTrue(success.contains("480"));
        assertTrue(success.contains("Finished structure build near 5, 64, 5"));
        assertTrue(failure.contains("check villager trades"));
        assertTrue(failure.contains("failed"));
        assertTrue(failure.contains("512"));
        assertTrue(failure.contains("no nearby merchant"));
    }

    @Test
    void formatsDiagnosticsRuntimeResultCompactly() {
        String formatted = DynamicResponseGenerationAdapter.formatDiagnosticsRuntimeResult(
            new RuntimeTaskResult("task", "COMBAT_SUPPORT", false, "line one,\nline two", "target_unreachable", 320L)
        );

        assertTrue(formatted.contains("combat_support:target_unreachable"));
        assertTrue(formatted.contains("tick=320"));
        assertTrue(formatted.contains("detail=line one; line two"));
    }

    @Test
    void labelsKeepDistanceFollowTaskDistinctly() {
        DynamicResponseGenerationAdapter adapter = new DynamicResponseGenerationAdapter();
        JsonObject params = new JsonObject();
        params.addProperty("distance_policy", "far");
        params.addProperty("distance_blocks", 6.5D);
        CompanionTask task = new CompanionTask("FOLLOW_PLAYER", "follow with spacing", "test", params, 0L, "");

        assertTrue(invokeDescribeTask(adapter, task).contains("거리를 두고 따라가기"));
    }

    @Test
    void labelsGuardAreaTaskDistinctly() {
        DynamicResponseGenerationAdapter adapter = new DynamicResponseGenerationAdapter();
        CompanionTask task = new CompanionTask("GUARD_AREA", "guard nearby", "test", new JsonObject(), 0L, "");

        assertTrue(invokeDescribeTask(adapter, task).contains("경계"));
    }

    @Test
    void labelsPatrolAreaTaskDistinctly() {
        DynamicResponseGenerationAdapter adapter = new DynamicResponseGenerationAdapter();
        CompanionTask task = new CompanionTask("PATROL_AREA", "patrol nearby", "test", new JsonObject(), 0L, "");

        assertTrue(invokeDescribeTask(adapter, task).contains("순찰"));
    }

    @Test
    void labelsLeadWayTaskDistinctly() {
        DynamicResponseGenerationAdapter adapter = new DynamicResponseGenerationAdapter();
        CompanionTask task = new CompanionTask("LEAD_WAY", "lead nearby", "test", new JsonObject(), 0L, "");

        assertTrue(invokeDescribeTask(adapter, task).contains("안내"));
    }

    @Test
    void labelsJukeboxTaskDistinctly() {
        DynamicResponseGenerationAdapter adapter = new DynamicResponseGenerationAdapter();
        CompanionTask task = new CompanionTask("PLAY_JUKEBOX", "play jukebox", "test", new JsonObject(), 0L, "");

        assertTrue(invokeDescribeTask(adapter, task).contains("주크박스"));
    }

    @Test
    void composesCombatReplyFromCombatAndRelationshipSurfaces() {
        String reply = DynamicResponseGenerationAdapter.composeCombatReplyForTest(0.8F, 1, false);

        assertTrue(reply.contains("dialogue:combat:start"));
        assertTrue(reply.contains("dialogue:combat:kill_confirm"));
        assertTrue(reply.contains("dialogue:relationship:warm"));
    }

    @Test
    void composesConversationReplyWithPostCombatGreeting() {
        String reply = DynamicResponseGenerationAdapter.composeConversationReplyForTest(0.2F, true);

        assertTrue(reply.contains("dialogue:greet:post_combat"));
        assertTrue(reply.contains("dialogue:relationship:formal"));
    }

    @Test
    void formatsPreciseHealthStatusForStatusReports() {
        String reply = DynamicResponseGenerationAdapter.preciseHealthStatusForTest(15.0F, 8.0F);

        assertTrue(reply.contains("dialogue:answer:stat:companion_health=15.0"));
        assertTrue(reply.contains("dialogue:answer:stat:player_health=8.0"));
    }

    @Test
    void quantitativeStatusesFormatHealthAndDistanceReports() {
        String health = DynamicResponseGenerationAdapter.quantitativeHealthStatusForTest(14.0F, 20.0F, 8.0F, 20.0F);
        String distance = DynamicResponseGenerationAdapter.quantitativeDistanceStatusForTest(25.5D);

        assertTrue(health.contains("dialogue:health_report:14.0:20.0"));
        assertTrue(health.contains("dialogue:health_report:8.0:20.0"));
        assertTrue(distance.contains("dialogue:distance_report:25.5"));
    }

    @Test
    void inventoryCountStatusFormatsMainAndOffhandCounts() {
        String counts = DynamicResponseGenerationAdapter.inventoryCountStatusForTest("iron_ingot", 15, "torch", 8);

        assertTrue(counts.contains("dialogue:quantity:iron_ingot:15"));
        assertTrue(counts.contains("dialogue:quantity:torch:8"));
    }

    @Test
    void suggestsAlternativeOnlyForFailures() {
        assertTrue(DynamicResponseGenerationAdapter.latestFailureAlternativeForTest("mining", false).contains("dialogue:failure:variant_"));
        assertTrue(DynamicResponseGenerationAdapter.latestFailureAlternativeForTest("mining", false).contains("dialogue:suggest:alternative:mining"));
        assertTrue(DynamicResponseGenerationAdapter.latestFailureAlternativeForTest("mining", false).contains("dialogue:suggest_alternative:gather"));
        assertTrue(DynamicResponseGenerationAdapter.latestFailureAlternativeForTest("mining", true).isBlank());
    }

    @Test
    void formatsRelationshipStatusFromRecentEventAndMilestone() {
        String status = DynamicResponseGenerationAdapter.relationshipStatusForTest(
            "player_praise",
            "relationship:level_up:friend"
        );

        assertTrue(status.contains("relationship:event:player_praise"));
        assertTrue(status.contains("relationship:level_up:friend"));
    }

    @Test
    void formatsRelationshipDeltaFromRecentEvent() {
        String status = DynamicResponseGenerationAdapter.relationshipDeltaStatusForTest(
            "player_praise",
            40,
            45,
            10,
            12
        );

        assertTrue(status.contains("relationship:delta:player_praise"));
        assertTrue(status.contains("trust=5"));
        assertTrue(status.contains("familiarity=2"));
    }

    @Test
    void conversationReplyCanCarryCompanionMoodStatuses() {
        String joined = invokeJoinStatuses(
            DynamicResponseGenerationAdapter.composeConversationReplyForTest(0.6F, false),
            "emotion:happy",
            "confidence:display:high",
            "personality:loyal",
            "personality:summary:type=loyal:trust_mod=0.1"
        );

        assertTrue(joined.contains("emotion:happy"));
        assertTrue(joined.contains("confidence:display:high"));
        assertTrue(joined.contains("personality:loyal"));
        assertTrue(joined.contains("personality:summary:type=loyal:trust_mod=0.1"));
    }

    @Test
    void conversationReplyCanCarryCuriousQuestionStatus() {
        String joined = invokeJoinStatuses(
            DynamicResponseGenerationAdapter.composeConversationReplyForTest(0.6F, false),
            "personality:curious:question"
        );

        assertTrue(joined.contains("personality:curious:question"));
    }

    @Test
    void workSummaryMapsForecastAndHazardSurfaces() {
        String forecast = DynamicResponseGenerationAdapter.workSummaryStatusForTest("observation:forecast:danger:radius=12:reason=night:severity=72");
        String movement = DynamicResponseGenerationAdapter.workSummaryStatusForTest("observation:movement_hazard:level=caution:risk=58:pos=1,64,1");
        String danger = DynamicResponseGenerationAdapter.workSummaryStatusForTest("observation:danger_surface:level=critical:reason=warden:severity=96:pos=1,64,1");

        assertTrue(forecast.contains("dialogue:observe:forecast:level=danger:reason=night:severity=72"));
        assertTrue(movement.contains("dialogue:observe:movement_hazard:level=caution:risk=58"));
        assertTrue(danger.contains("dialogue:observe:danger_surface:level=critical:reason=warden:severity=96"));
    }

    @Test
    void workSummaryPassesStructuredObservationReportContext() {
        assertTrue(
            DynamicResponseGenerationAdapter.workSummaryStatusForTest(
                "observation:report:type=forecast:channel=advise:tone=calm:trend=rising:repeat=2:urgency=0.72:key=observation_forecast_night:tick=220"
            ).contains("dialogue:observation:report:type=forecast")
        );
    }

    @Test
    void workSummaryMapsStructuredObservationCommandSurfaces() {
        String scan = DynamicResponseGenerationAdapter.workSummaryStatusForTest("observation:scan_area:filter=hostile:count=3:top=zombie");
        String inventory = DynamicResponseGenerationAdapter.workSummaryStatusForTest("observation:inventory_report:free=33:tools=1:resources=1:food=1:top=coal");
        String weather = DynamicResponseGenerationAdapter.workSummaryStatusForTest("observation:time_weather:phase=night:weather=thunder");
        String inspect = DynamicResponseGenerationAdapter.workSummaryStatusForTest("observation:inspect_target:type=entity:id=zombie:health=12.0:max_health=20.0");

        assertTrue(scan.contains("dialogue:observe:scan_area:filter=hostile:count=3:top=zombie"));
        assertTrue(inventory.contains("dialogue:observe:inventory_report:free=33:tools=1:resources=1:food=1:top=coal"));
        assertTrue(weather.contains("dialogue:observe:time_weather:phase=night:weather=thunder"));
        assertTrue(inspect.contains("dialogue:observe:inspect_target:type=entity:id=zombie:health=12.0:max_health=20.0"));
    }

    @Test
    void careStatusAppearsForLowHealthPlayer() {
        assertTrue(DynamicResponseGenerationAdapter.careStatusForTest(0.2F).contains("dialogue:care:low_health"));
        assertTrue(DynamicResponseGenerationAdapter.careStatusForTest(0.9F).isBlank());
    }

    @Test
    void masteryStatusFormatsTopActionAndConfidence() {
        String status = DynamicResponseGenerationAdapter.masteryStatusForTest(0.75D, "combat", 12);

        assertTrue(status.contains("confidence:level=0.75"));
        assertTrue(status.contains(":mastery=combat:12"));
    }

    @Test
    void masteryProgressFormatsLevelReport() {
        String status = DynamicResponseGenerationAdapter.masteryProgressForTest("combat", 12, "SKILLED");

        assertTrue(status.contains("combat:mastery=12"));
        assertTrue(status.contains("level=skilled"));
    }

    @Test
    void autonomousDecisionStatusFormatsDecisionReasonComparisonAndCandidates() {
        String status = DynamicResponseGenerationAdapter.autonomousDecisionStatusForTest(
            "gather_wood",
            0.875D,
            "forest nearby",
            "gather_wood>explore",
            "gather_wood,explore,observe"
        );

        assertTrue(status.contains("autonomy:decision=gather_wood"));
        assertTrue(status.contains("autonomy:score=0.88"));
        assertTrue(status.contains("autonomy:reason=forest_nearby"));
        assertTrue(status.contains("autonomy:compare=gather_wood>explore"));
        assertTrue(status.contains("autonomy:candidates=gather_wood,explore,observe"));
    }

    @Test
    void runtimeStateStatusFormatsDirectiveQueueDangerInventoryAndResult() {
        String status = DynamicResponseGenerationAdapter.runtimeStateStatusForTest(
            "OBSERVE_WORLD",
            false,
            true,
            3,
            2.75D,
            "stone x12, torch x4",
            new RuntimeTaskResult("task-1", "COMBAT_SUPPORT", true, "cleared nearby mob", "completed", 480L)
        );

        assertTrue(status.contains("runtime:directive=observe_world"));
        assertTrue(status.contains("runtime:standby=false"));
        assertTrue(status.contains("runtime:queue_state=paused"));
        assertTrue(status.contains("runtime:queue_size=3"));
        assertTrue(status.contains("runtime:danger_score=2.75"));
        assertTrue(status.contains("runtime:inventory=stone_x12,_torch_x4"));
        assertTrue(status.contains("runtime:result_task=task-1"));
        assertTrue(status.contains("runtime:result_action=combat_support"));
        assertTrue(status.contains("runtime:result_family=combat"));
        assertTrue(status.contains("runtime:result_label=combat_support"));
        assertTrue(status.contains("runtime:result_success=true"));
        assertTrue(status.contains("runtime:result_outcome=completed"));
        assertTrue(status.contains("runtime:result_tick=480"));
        assertTrue(status.contains("runtime:result_detail=cleared_nearby_mob"));
    }

    @Test
    void runtimeProfileStatusFormatsBehaviorVoiceAndRequestPreferences() {
        String status = DynamicResponseGenerationAdapter.runtimeProfileStatusForTest(
            "TALKATIVE",
            "AGGRESSIVE",
            "FULL",
            true,
            true,
            false,
            true,
            false,
            6.5D,
            "village",
            "safe_zone",
            "creeper",
            true,
            "breed",
            "cow",
            "open_trade",
            "villager",
            "ring_bell",
            "town_square"
        );

        assertTrue(status.contains("profile:talkativeness=talkative"));
        assertTrue(status.contains("profile:aggression=aggressive"));
        assertTrue(status.contains("profile:autonomy=full"));
        assertTrue(status.contains("profile:ask_before_building=true"));
        assertTrue(status.contains("profile:learning_mode=true"));
        assertTrue(status.contains("profile:teach_mode=false"));
        assertTrue(status.contains("profile:voice_replies=true"));
        assertTrue(status.contains("profile:subtitle_replies=false"));
        assertTrue(status.contains("profile:follow_distance=6.5"));
        assertTrue(status.contains("profile:exploration_target=village"));
        assertTrue(status.contains("profile:recovery_mode=safe_zone"));
        assertTrue(status.contains("profile:combat_target=creeper"));
        assertTrue(status.contains("profile:combat_nearby_only=true"));
        assertTrue(status.contains("profile:animal_action=breed"));
        assertTrue(status.contains("profile:animal_target=cow"));
        assertTrue(status.contains("profile:trade_action=open_trade"));
        assertTrue(status.contains("profile:trade_target=villager"));
        assertTrue(status.contains("profile:utility_action=ring_bell"));
        assertTrue(status.contains("profile:utility_target=town_square"));
    }

    @Test
    void requestStatusFormatsBuildGatherInventoryCraftAndFarmingRequests() {
        String status = DynamicResponseGenerationAdapter.requestStatusForTest(
            "watchtower",
            "oak_log",
            12,
            "flatten",
            "store",
            "chest",
            8,
            "barrel",
            "craft",
            "torch",
            "harvest_ripe",
            "wheat_field",
            true,
            "OBSERVE_WORLD",
            true,
            "12,64,-8",
            8.0D,
            "village_square",
            true,
            "10,63,-4",
            true
        );

        assertTrue(status.contains("request:build_target=watchtower"));
        assertTrue(status.contains("request:resource_target=oak_log"));
        assertTrue(status.contains("request:resource_amount=12"));
        assertTrue(status.contains("request:terrain_task=flatten"));
        assertTrue(status.contains("request:inventory_action=store"));
        assertTrue(status.contains("request:inventory_target=chest"));
        assertTrue(status.contains("request:inventory_amount=8"));
        assertTrue(status.contains("request:inventory_container=barrel"));
        assertTrue(status.contains("request:craft_action=craft"));
        assertTrue(status.contains("request:craft_target=torch"));
        assertTrue(status.contains("request:farming_action=harvest_ripe"));
        assertTrue(status.contains("request:farming_target=wheat_field"));
        assertTrue(status.contains("request:farming_replant=true"));
        assertTrue(status.contains("request:preferred_idle=observe_world"));
        assertTrue(status.contains("request:guard_anchor_present=true"));
        assertTrue(status.contains("request:guard_anchor=12,64,-8"));
        assertTrue(status.contains("request:guard_radius=8.0"));
        assertTrue(status.contains("request:guard_location=village_square"));
        assertTrue(status.contains("request:terrain_anchor_present=true"));
        assertTrue(status.contains("request:terrain_anchor=10,63,-4"));
        assertTrue(status.contains("request:lead_mode=true"));
    }

    @Test
    void plannerStatusFormatsBundleMemoryCountsAndCommandHold() {
        String status = DynamicResponseGenerationAdapter.plannerStatusForTest(
            "bundle:surface_return",
            "return to safe zone",
            4,
            3,
            2,
            1,
            900L,
            750L
        );

        assertTrue(status.contains("planner:bundle_key=bundle:surface_return"));
        assertTrue(status.contains("planner:bundle_summary=return_to_safe_zone"));
        assertTrue(status.contains("planner:retrieved_memories=4"));
        assertTrue(status.contains("planner:relied_keys=3"));
        assertTrue(status.contains("planner:relied_summaries=2"));
        assertTrue(status.contains("planner:action_clusters=1"));
        assertTrue(status.contains("planner:command_hold_until=900"));
        assertTrue(status.contains("planner:last_player_command_tick=750"));
    }

    @Test
    void plannerCompletionStatusFormatsCompletedBundleCountsAndHistory() {
        String status = DynamicResponseGenerationAdapter.plannerCompletionStatusForTest(
            "bundle:finished",
            "finished safe retreat",
            5,
            4,
            3,
            2,
            6
        );

        assertTrue(status.contains("planner:completed_bundle_key=bundle:finished"));
        assertTrue(status.contains("planner:completed_bundle_summary=finished_safe_retreat"));
        assertTrue(status.contains("planner:completed_memories=5"));
        assertTrue(status.contains("planner:completed_relied_keys=4"));
        assertTrue(status.contains("planner:completed_relied_summaries=3"));
        assertTrue(status.contains("planner:completed_action_clusters=2"));
        assertTrue(status.contains("planner:decision_history=6"));
    }

    @Test
    void runtimeDeltaStatusFormatsBaselinesDeltasAndLastRuntimeResult() {
        String status = DynamicResponseGenerationAdapter.runtimeDeltaStatusForTest(
            "stone x8",
            "village_center",
            "+coal x4",
            "moved_to_cave",
            new RuntimeTaskResult("task-2", "GATHER_RESOURCE", false, "target unreachable", "failed", 520L)
        );

        assertTrue(status.contains("runtime:inventory_baseline=stone_x8"));
        assertTrue(status.contains("runtime:destination_baseline=village_center"));
        assertTrue(status.contains("runtime:inventory_delta=+coal_x4"));
        assertTrue(status.contains("runtime:destination_delta=moved_to_cave"));
        assertTrue(status.contains("runtime:last_result_success=false"));
        assertTrue(status.contains("runtime:last_result_outcome=failed"));
        assertTrue(status.contains("runtime:last_result_detail=target_unreachable"));
    }

    @Test
    void runtimeDialogueStatusFormatsDialogueVerifiedResultAndLatestDecisionHistory() {
        String status = DynamicResponseGenerationAdapter.runtimeDialogueStatusForTest(
            "dialogue:status:standby",
            "discovery_report:category=structure:target=stronghold:distance=42.0|discovery:followup:explore:target=stronghold:steps=3",
            "completed",
            true,
            "cleared nearby mob",
            "120:gather_wood:0.88"
        );

        assertTrue(status.contains("dialogue:last_reply=dialogue:status:standby"));
        assertTrue(status.contains("dialogue:last_context=discovery_report:category=structure:target=stronghold:distance=42.0|discovery:followup:explore:target=stronghold:steps=3"));
        assertTrue(status.contains("dialogue:discovery:category=structure"));
        assertTrue(status.contains("dialogue:discovery:target=stronghold"));
        assertTrue(status.contains("dialogue:discovery:distance=42.0"));
        assertTrue(status.contains("dialogue:followup:explore:target=stronghold:steps=3"));
        assertTrue(status.contains("runtime:verified_outcome=completed"));
        assertTrue(status.contains("runtime:verified_success=true"));
        assertTrue(status.contains("runtime:verified_detail=cleared_nearby_mob"));
        assertTrue(status.contains("planner:decision_latest=120:gather_wood:0.88"));
    }

    @Test
    void observedPlayerHealthStatusReflectsLowAndCritical() {
        assertTrue(DynamicResponseGenerationAdapter.observedPlayerHealthStatusForTest(2.0F, 20.0F).contains("dialogue:player_health_critical"));
        assertTrue(DynamicResponseGenerationAdapter.observedPlayerHealthStatusForTest(5.0F, 20.0F).contains("dialogue:player_health_low"));
    }

    @Test
    void recoveryCareStatusAppearsWhenPlayerRecovers() {
        assertTrue(DynamicResponseGenerationAdapter.recoveryCareStatusForTest(0.2F, 0.85F).contains("dialogue:care:relief"));
        assertTrue(DynamicResponseGenerationAdapter.recoveryCareStatusForTest(0.5F, 0.85F).isBlank());
    }

    @Test
    void playerContextStatusReflectsNicknameGiftAndDislikeHints() {
        String status = DynamicResponseGenerationAdapter.playerContextStatusForTest(
            "도와줘 player_context=activity=mining,preference=iron_ore,nickname=철수아,dislikes_known=true,gifted=diamond"
        );

        assertTrue(status.contains("dialogue:player_context:activity=mining"));
        assertTrue(status.contains("dialogue:player_context:preference=iron_ore"));
        assertTrue(status.contains("dialogue:player_context:nickname=철수아"));
        assertTrue(status.contains("dialogue:player_context:gifted=diamond"));
        assertTrue(status.contains("dialogue:player_context:dislikes_known"));
    }

    @Test
    void playerContextStatusStaysBlankWithoutPlayerContextHint() {
        assertTrue(DynamicResponseGenerationAdapter.playerContextStatusForTest("그냥 도와줘").isBlank());
    }

    @Test
    void idleMonologueStatusAppearsForCalmConversationFallback() {
        String status = DynamicResponseGenerationAdapter.idleMonologueStatusForTest(false, "심심해", "");

        assertTrue(status.startsWith("dialogue:monologue:"));
    }

    @Test
    void idleMonologueStatusIsSuppressedAfterCombatOrFailureAlternative() {
        assertTrue(DynamicResponseGenerationAdapter.idleMonologueStatusForTest(true, "심심해", "").isBlank());
        assertTrue(DynamicResponseGenerationAdapter.idleMonologueStatusForTest(false, "심심해", "dialogue:suggest:alternative:mining").isBlank());
    }

    @Test
    void sentimentResponseStatusUsesPraiseAndCriticismVariants() {
        assertTrue(DynamicResponseGenerationAdapter.sentimentResponseStatusForTest("정말 잘했어").contains("dialogue:praise_response:"));
        assertTrue(DynamicResponseGenerationAdapter.sentimentResponseStatusForTest("왜 그렇게 못해").contains("dialogue:criticism_response:"));
        assertTrue(DynamicResponseGenerationAdapter.sentimentResponseStatusForTest("같이 가자").isBlank());
    }

    @Test
    void humorStatusAppearsOnlyForSafeCalmConversation() {
        String humor = DynamicResponseGenerationAdapter.humorStatusForTest("오늘 동굴이 조용하네", false, "");

        assertTrue(humor.isBlank() || humor.contains("dialogue:humor:variant_"));
        assertTrue(DynamicResponseGenerationAdapter.humorStatusForTest("정말 잘했어", false, "").isBlank());
        assertTrue(DynamicResponseGenerationAdapter.humorStatusForTest("오늘 동굴이 조용하네", true, "").isBlank());
        assertTrue(DynamicResponseGenerationAdapter.humorStatusForTest("오늘 동굴이 조용하네", false, "dialogue:suggest:alternative:mining").isBlank());
    }

    @Test
    void firstContactStatusAppearsOnlyForLowTrustNoHistoryConversation() {
        assertTrue(DynamicResponseGenerationAdapter.firstContactStatusForTest(0.1F, false, false).contains("dialogue:first_contact:intro"));
        assertTrue(DynamicResponseGenerationAdapter.firstContactStatusForTest(0.3F, false, false).isBlank());
        assertTrue(DynamicResponseGenerationAdapter.firstContactStatusForTest(0.1F, true, false).isBlank());
        assertTrue(DynamicResponseGenerationAdapter.firstContactStatusForTest(0.1F, false, true).isBlank());
    }

    @Test
    void workSummaryStatusSurfacesCelebrationRecoveryAndRareDiscovery() {
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("celebration:task_complete:total=3").contains("dialogue:task_complete:celebration:total=3"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("status:health_recovering:18").contains("dialogue:health_recovery:current=18"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("discovery:rare_mob:enderman").contains("dialogue:rare_discovery:mob=enderman"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("combat:complete").isBlank());
    }

    @Test
    void workSummaryStatusSurfacesCaveFriendlyMobSunsetAndSurfaceAdvice() {
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("observation:entered_cave:y=32").contains("dialogue:explore:cave_enter:y=32"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("observation:exited_cave").contains("dialogue:explore:cave_exit"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("observation:friendly_mob:cat").contains("dialogue:friendly_mob:cat"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("observation:sunset_beautiful").contains("dialogue:observe:sunset"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("suggest:return_surface:underground_ticks=6000").contains("dialogue:suggest:return_surface:ticks=6000"));
    }

    @Test
    void workSummaryStatusSurfacesReminderHungerEquipmentAndNearbyPlayers() {
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("remind:items_on_ground:count=4").contains("dialogue:remind:items_on_ground:count=4"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("suggest:milk_for_healing").contains("dialogue:suggest:milk_for_healing"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("observation:nearby_players:3").contains("dialogue:observe:nearby_players:count=3"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("status:companion_hungry:food=5").contains("dialogue:status:hungry:food=5"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("observation:player_equipped:diamond_sword").contains("dialogue:observe:player_equipped:item=diamond_sword"));
    }

    @Test
    void workSummaryStatusSurfacesBossDimensionContainerAndSnowStatuses() {
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("alert:boss:wither").contains("dialogue:alert:boss=wither"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("observation:containers_nearby:count=2").contains("dialogue:observe:containers_nearby:count=2"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("dimension:entered_nether").contains("dialogue:dimension:entered_nether"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("dimension:left_end").contains("dialogue:dimension:left_end"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("observation:snow_terrain").contains("dialogue:observe:snow_terrain"));
    }

    @Test
    void workSummaryStatusSurfacesCampfireContainerDurabilityLavaDarkAndTrade() {
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("discovery:campfire:distance=6").contains("dialogue:discover:campfire:distance=6"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("observation:container_full").contains("dialogue:observe:container_full"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("equipment:durability_low:diamond_sword:17").contains("dialogue:equipment:durability_low:diamond_sword=17"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("status:hungry:food=7").contains("dialogue:status:hungry:food=7"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("alert:lava:distance=3").contains("dialogue:alert:lava:distance=3"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("observation:dark:light=4").contains("dialogue:observe:dark:light=4"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("discovery:villager_trade:villagers=2").contains("dialogue:discover:villager_trade:villagers=2"));
    }

    @Test
    void workSummaryStatusSurfacesExplosionStretchAndPortalStatuses() {
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("alert:possible_explosion:damage=7").contains("dialogue:alert:possible_explosion:damage=7"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("idle:stretch").contains("dialogue:idle:stretch"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("discovery:nether_portal").contains("dialogue:discover:nether_portal"));
    }

    @Test
    void workSummaryStatusSurfacesAmbientAnimalDamageAndInventorySignals() {
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("ambient:mood:eerie").contains("dialogue:ambient:mood=eerie"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("observation:animals:count=5").contains("dialogue:observe:animals:count=5"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("observation:block_break_nearby").contains("dialogue:observe:block_break_nearby"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("reaction:damage_taken:amount=4").contains("dialogue:reaction:damage_taken:amount=4"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("alert:falling_block").contains("dialogue:alert:falling_block"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("alert:fire_spread:count=6").contains("dialogue:alert:fire_spread:count=6"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("inventory:critical:free=1").contains("dialogue:inventory:critical:free=1"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("inventory:low:free=4").contains("dialogue:inventory:low:free=4"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("discovery:item_drop:count=3").contains("dialogue:discover:item_drop:count=3"));
    }

    @Test
    void workSummaryStatusSurfacesPredictionOwnerPotionAndTravelSignals() {
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("prediction:mob_spawn_likely").contains("dialogue:prediction:mob_spawn_likely"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("discovery:structure:village").contains("dialogue:discover:structure=village"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("player:death:nearby").contains("dialogue:player:death:nearby"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("status:effect:minecraft:speed:duration=30").contains("dialogue:status:effect:minecraft:speed:duration=30"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("action:seek_shelter:rain").contains("dialogue:action:seek_shelter:rain"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("suggest:sleep").contains("dialogue:suggest:sleep"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("nav:spawn_point:distance=12").contains("dialogue:nav:spawn_point:distance=12"));
    }

    @Test
    void workSummaryStatusSurfacesToolWaterWorkAndXpSignals() {
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("warning:tool_break_soon:iron_pickaxe:4").contains("dialogue:warning:tool_break_soon:iron_pickaxe=4"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("alert:drowning:depth=5").contains("dialogue:alert:drowning:depth=5"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("status:work_efficiency:collected=7").contains("dialogue:status:work_efficiency:collected=7"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("discovery:xp_orbs:6").contains("dialogue:discover:xp_orbs:count=6"));
    }

    @Test
    void workSummaryStatusSurfacesBiomeCreeperTimeWeatherAndPlayerStatuses() {
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("biome:entered:plains").contains("dialogue:biome:entered=plains"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("alert:creeper:distance=4").contains("dialogue:alert:creeper:distance=4"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("time:dusk").contains("dialogue:time:dusk"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("time:dawn").contains("dialogue:time:dawn"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("player:health_low:6").contains("dialogue:player:health_low=6"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("player:health_recovered").contains("dialogue:player:health_recovered"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("player:far_away:worried").contains("dialogue:player:far_away:worried"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("player:returned:happy").contains("dialogue:player:returned:happy"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("weather:thunder_start").contains("dialogue:weather:thunder_start"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("weather:rain_start").contains("dialogue:weather:rain_start"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("weather:clear").contains("dialogue:weather:clear"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("status:zone_safety:72").contains("dialogue:status:zone_safety=72"));
    }

    @Test
    void workSummaryStatusSurfacesAutonomySuggestionGuardAndPatrolSignals() {
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("autonomy:flee:danger=7:health=5").contains("dialogue:autonomy:flee:danger=7:health=5"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("autonomy:state:key=cook-food:action=smelt_items:score=3.20").contains("dialogue:autonomy:state:key=cook-food:action=smelt_items:score=3.20"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("autonomy:monitor:stalled:key=store-items:ticks=320").contains("dialogue:autonomy:monitor:stalled:key=store-items:ticks=320"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("suggest:village_nearby:villagers=6").contains("dialogue:suggest:village_nearby:villagers=6"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("suggest:items_on_ground:count=5").contains("dialogue:suggest:items_on_ground:count=5"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("suggest:crops_ready").contains("dialogue:suggest:crops_ready"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("suggest:safe_night").contains("dialogue:suggest:safe_night"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("suggest:container_nearby").contains("dialogue:suggest:container_nearby"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("guard:returning").contains("dialogue:guard:returning"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("guard:holding").contains("dialogue:guard:holding"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("patrol:returning").contains("dialogue:patrol:returning"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("patrol:holding").contains("dialogue:patrol:holding"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("patrol:moving").contains("dialogue:patrol:moving"));
    }

    @Test
    void workSummaryStatusSurfacesLeadExploreSurvivalAndCombatCallouts() {
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("lead:regroup").contains("dialogue:lead:regroup"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("lead:found:village").contains("dialogue:lead:found:village"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("lead:advanced:stronghold").contains("dialogue:lead:advanced:stronghold"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("lead:retry:mineshaft").contains("dialogue:lead:retry:mineshaft"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("lead:failed:temple").contains("dialogue:lead:failed:temple"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("explore:found:cave").contains("dialogue:explore:found:cave"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("explore:empty:forest").contains("dialogue:explore:empty:forest"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("explore:chain-gather:coal").contains("dialogue:explore:chain_gather:coal"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("explore:retry:ruins").contains("dialogue:explore:retry:ruins"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("explore:failed:desert").contains("dialogue:explore:failed:desert"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("survival_recover:arrived:safe_zone").contains("dialogue:survival_recover:arrived:safe_zone"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("survival_recover:moving:safe_zone").contains("dialogue:survival_recover:moving:safe_zone"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("survival_recover:fallback-owner").contains("dialogue:survival_recover:fallback_owner"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("combat:callout:engage").contains("dialogue:combat:callout:engage"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("combat:callout:victory").contains("dialogue:combat:callout:victory"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("combat:callout:low_health:5").contains("dialogue:combat:callout:low_health=5"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("combat:callout:half_health:9").contains("dialogue:combat:callout:half_health=9"));
    }

    @Test
    void workSummaryStatusSurfacesCuriosityDiscoveryStatuses() {
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("discovery:mob:enderman").contains("dialogue:discover:mob=enderman"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("discovery:ore:diamond_ore").contains("dialogue:discover:ore=diamond_ore"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("discovery:biome:badlands").contains("dialogue:discover:biome=badlands"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("discovery:anomaly:hazard_cluster").contains("dialogue:discover:anomaly=hazard_cluster"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("discovery:summary:recent=3:level=5:coverage=0.20").contains("dialogue:summary:recent=3:level=5:coverage=0.20"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("discovery:unexplored:direction=north,structure").contains("dialogue:unexplored:direction=north,structure"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("discovery:share:category=structure:target=stronghold:enthusiasm=1.00").contains("dialogue:share:category=structure:target=stronghold:enthusiasm=1.00"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("discovery:followup:explore:target=stronghold:steps=3").contains("dialogue:followup:explore:target=stronghold:steps=3"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("discovery:danger:structure=monument:risk=0.70:ready=false").contains("dialogue:danger:structure=monument:risk=0.70:ready=false"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("discovery:catalog:ore=0.20:total=2/10:recommended_y=12").contains("dialogue:catalog:ore=0.20:total=2/10:recommended_y=12"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("discovery:avoid:target=hazard_cluster:direction=west:distance=16.0").contains("dialogue:avoid:target=hazard_cluster:direction=west:distance=16.0"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("discovery:efficiency:rate=0.0040:target=stronghold").contains("dialogue:efficiency:rate=0.0040:target=stronghold"));
    }

    @Test
    void workSummaryStatusSurfacesHostileIdleAndPlayerActivitySignals() {
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("alert:hostile_group:count=4").contains("dialogue:alert:hostile_group:count=4"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("idle:activity:explore").contains("dialogue:idle:activity=explore"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("player:activity:combat").contains("dialogue:player:activity=combat"));
    }

    @Test
    void workSummaryStatusSurfacesNightSafetySignals() {
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("night_safety:follow_owner").contains("dialogue:night_safety:follow_owner"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("night_safety:hold_near_owner").contains("dialogue:night_safety:hold_near_owner"));
    }

    @Test
    void workSummaryStatusSurfacesFollowRecoverySignals() {
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("follow_recovery:move:stationary=20").contains("dialogue:follow_recovery:move:stationary=20"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("follow_recovery:jump:stationary=35").contains("dialogue:follow_recovery:jump:stationary=35"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("follow_recovery:teleport:stationary=80").contains("dialogue:follow_recovery:teleport:stationary=80"));
    }

    @Test
    void workSummaryStatusPassesThroughDialogueIdleMonologueCodes() {
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("dialogue:monologue:variant_2").contains("dialogue:monologue:variant_2"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("dialogue:monologue:variant_2|dialogue:humor:variant_1").contains("dialogue:humor:variant_1"));
    }

    @Test
    void workSummaryStatusPassesThroughFatigueCodes() {
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("fatigue:level=82:work_ticks=900").contains("dialogue:fatigue:level=82:work_ticks=900"));
    }

    @Test
    void workSummaryStatusSurfacesStandbyAndObserveStates() {
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("standby").contains("dialogue:status:standby"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("observe").contains("dialogue:idle:observe"));
    }

    @Test
    void workSummaryStatusSurfacesCombatStrategyStatuses() {
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("combat:environment:cliff").contains("dialogue:combat:environment=cliff"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("combat:defense:shield_up").contains("dialogue:combat:defense=shield_up"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("combat:lure:creeper:safe=20").contains("dialogue:combat:lure=creeper:safe=20"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("combat:item:heal").contains("dialogue:combat:item=heal"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("combat:weapon:bow").contains("dialogue:combat:weapon=bow"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("combat:style:creeper=aggressive").contains("dialogue:combat:style=creeper=aggressive"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("combat:inventory:top=diamond").contains("dialogue:combat:inventory:top=diamond"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("combat:experience:mob=creeper:count=3").contains("dialogue:combat:experience:mob=creeper:count=3"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("combat:evasion:zigzag").contains("dialogue:combat:evasion:zigzag"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("combat:terrain:high_ground").contains("dialogue:combat:terrain:high_ground"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("combat:mob_specific:creeper:weapon=bow").contains("dialogue:combat:mob_specific=creeper:weapon=bow"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("combat:post_recover:wait=200").contains("dialogue:combat:post_recover:wait=200"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("combat:post_loot:radius=8:delay=40").contains("dialogue:combat:post_loot:radius=8:delay=40"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("combat:stats:mob=creeper").contains("dialogue:combat:stats:mob=creeper"));
        assertTrue(DynamicResponseGenerationAdapter.workSummaryStatusForTest("combat:strategy:flank").contains("dialogue:combat:strategy:flank"));
    }

    private String invokeDescribeTask(DynamicResponseGenerationAdapter adapter, CompanionTask task) {
        try {
            var method = DynamicResponseGenerationAdapter.class.getDeclaredMethod("describeTask", CompanionTask.class);
            method.setAccessible(true);
            return (String) method.invoke(adapter, task);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }

    private String invokeJoinStatuses(String... parts) {
        try {
            var method = DynamicResponseGenerationAdapter.class.getDeclaredMethod("joinStatuses", String[].class);
            method.setAccessible(true);
            return (String) method.invoke(null, new Object[]{parts});
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }
}
