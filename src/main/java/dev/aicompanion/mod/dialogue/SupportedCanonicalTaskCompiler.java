package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.behavior.CompanionDirective;
import java.util.List;
import java.util.Optional;

public final class SupportedCanonicalTaskCompiler {
    public Optional<SupportedCanonicalTask> compile(DialogueIntent intent) {
        return selectPrimaryAction(intent)
            .flatMap(this::compileAction);
    }

    private Optional<String> selectPrimaryAction(DialogueIntent intent) {
        if (!intent.canonicalActions().isEmpty()) {
            for (String action : intent.canonicalActions()) {
                if (isSupported(action)) {
                    return Optional.of(action);
                }
            }
        }

        for (DialoguePlanStep step : intent.plan()) {
            if (isSupported(step.action())) {
                return Optional.of(step.action());
            }
        }
        return Optional.empty();
    }

    private boolean isSupported(String action) {
        return List.of(
            "FOLLOW_PLAYER",
            "GUARD_AREA",
            "PATROL_AREA",
            "LEAD_WAY",
            "WAIT",
            "OBSERVE_WORLD",
            "EXPLORE_AREA",
            "RECOVER_TO_SAFETY",
            "COMBAT_SUPPORT",
            "PROTECT_PLAYER",
            "GATHER_RESOURCE",
            "BUILD_STRUCTURE",
            "REPORT_STATUS",
            "STOP_COMBAT",
            "PICKUP_DROPS",
            "SCAN_AREA",
            "INVENTORY_REPORT",
            "REPORT_TIME_WEATHER",
            "INSPECT_TARGET",
            "REPORT_INVENTORY",
            "REPORT_TASK_QUEUE",
            "REPORT_DIAGNOSTICS",
            "CANCEL_TASK",
            "PAUSE_TASK",
            "RESUME_TASK",
            "ENTER_STANDBY_MODE",
            "DIG_TERRAIN",
            "PREPARE_FARMLAND",
            "RING_BELL",
            "PLAY_JUKEBOX"
        ).contains(action);
    }

    private Optional<SupportedCanonicalTask> compileAction(String action) {
        return switch (action) {
            case "FOLLOW_PLAYER" -> Optional.of(new SupportedCanonicalTask(TaskKind.FOLLOW_PLAYER, Optional.of(CompanionDirective.FOLLOW_PLAYER), "movement"));
            case "GUARD_AREA" -> Optional.of(new SupportedCanonicalTask(TaskKind.GUARD_AREA, Optional.of(CompanionDirective.GUARD_AREA), "movement"));
            case "PATROL_AREA" -> Optional.of(new SupportedCanonicalTask(TaskKind.PATROL_AREA, Optional.of(CompanionDirective.PATROL_AREA), "movement"));
            case "LEAD_WAY" -> Optional.of(new SupportedCanonicalTask(TaskKind.LEAD_WAY, Optional.of(CompanionDirective.EXPLORE_AREA), "movement"));
            case "WAIT" -> Optional.of(new SupportedCanonicalTask(TaskKind.HOLD_POSITION, Optional.of(CompanionDirective.WAIT), "movement"));
            case "OBSERVE_WORLD" -> Optional.of(new SupportedCanonicalTask(TaskKind.OBSERVE_WORLD, Optional.of(CompanionDirective.OBSERVE_WORLD), "movement"));
            case "EXPLORE_AREA" -> Optional.of(new SupportedCanonicalTask(TaskKind.EXPLORE_AREA, Optional.of(CompanionDirective.EXPLORE_AREA), "movement"));
            case "RECOVER_TO_SAFETY" -> Optional.of(new SupportedCanonicalTask(TaskKind.RECOVER_TO_SAFETY, Optional.of(CompanionDirective.SURVIVAL_RECOVER), "survival"));
            case "COMBAT_SUPPORT" -> Optional.of(new SupportedCanonicalTask(TaskKind.COMBAT_SUPPORT, Optional.of(CompanionDirective.COMBAT_SUPPORT), "combat"));
            case "PROTECT_PLAYER" -> Optional.of(new SupportedCanonicalTask(TaskKind.COMBAT_SUPPORT, Optional.of(CompanionDirective.COMBAT_SUPPORT), "combat"));
            case "STOP_COMBAT" -> Optional.of(new SupportedCanonicalTask(TaskKind.STOP_COMBAT, Optional.of(CompanionDirective.FOLLOW_PLAYER), "combat"));
            case "GATHER_RESOURCE" -> Optional.of(new SupportedCanonicalTask(TaskKind.GATHER_RESOURCE, Optional.of(CompanionDirective.GATHER_RESOURCE), "gathering"));
            case "PICKUP_DROPS" -> Optional.of(new SupportedCanonicalTask(TaskKind.PICKUP_DROPS, Optional.of(CompanionDirective.GATHER_RESOURCE), "gathering"));
            case "BUILD_STRUCTURE" -> Optional.of(new SupportedCanonicalTask(TaskKind.BUILD_STRUCTURE, Optional.of(CompanionDirective.BUILD_STRUCTURE), "building"));
            case "REPORT_STATUS" -> Optional.of(new SupportedCanonicalTask(TaskKind.REPORT_STATUS, Optional.empty(), "reporting"));
            case "REPORT_INVENTORY" -> Optional.of(new SupportedCanonicalTask(TaskKind.REPORT_INVENTORY, Optional.empty(), "reporting"));
            case "SCAN_AREA" -> Optional.of(new SupportedCanonicalTask(TaskKind.SCAN_AREA, Optional.of(CompanionDirective.OBSERVE_WORLD), "reporting"));
            case "INVENTORY_REPORT" -> Optional.of(new SupportedCanonicalTask(TaskKind.INVENTORY_REPORT, Optional.of(CompanionDirective.OBSERVE_WORLD), "reporting"));
            case "REPORT_TIME_WEATHER" -> Optional.of(new SupportedCanonicalTask(TaskKind.REPORT_TIME_WEATHER, Optional.of(CompanionDirective.OBSERVE_WORLD), "reporting"));
            case "INSPECT_TARGET" -> Optional.of(new SupportedCanonicalTask(TaskKind.INSPECT_TARGET, Optional.of(CompanionDirective.OBSERVE_WORLD), "reporting"));
            case "REPORT_TASK_QUEUE" -> Optional.of(new SupportedCanonicalTask(TaskKind.REPORT_TASK_QUEUE, Optional.empty(), "task-control"));
            case "REPORT_DIAGNOSTICS" -> Optional.of(new SupportedCanonicalTask(TaskKind.REPORT_DIAGNOSTICS, Optional.empty(), "task-control"));
            case "CANCEL_TASK" -> Optional.of(new SupportedCanonicalTask(TaskKind.CANCEL_TASK, Optional.empty(), "task-control"));
            case "PAUSE_TASK" -> Optional.of(new SupportedCanonicalTask(TaskKind.PAUSE_TASK, Optional.empty(), "task-control"));
            case "RESUME_TASK" -> Optional.of(new SupportedCanonicalTask(TaskKind.RESUME_TASK, Optional.empty(), "task-control"));
            case "ENTER_STANDBY_MODE" -> Optional.of(new SupportedCanonicalTask(TaskKind.ENTER_STANDBY_MODE, Optional.empty(), "task-control"));
            case "DIG_TERRAIN" -> Optional.of(new SupportedCanonicalTask(TaskKind.DIG_TERRAIN, Optional.of(CompanionDirective.DIG_TERRAIN), "mining"));
            case "PREPARE_FARMLAND" -> Optional.of(new SupportedCanonicalTask(TaskKind.PREPARE_FARMLAND, Optional.of(CompanionDirective.FARMING_ASSIST), "farming"));
            case "RING_BELL" -> Optional.of(new SupportedCanonicalTask(TaskKind.RING_BELL, Optional.of(CompanionDirective.UTILITY_ASSIST), "utility"));
            case "PLAY_JUKEBOX" -> Optional.of(new SupportedCanonicalTask(TaskKind.PLAY_JUKEBOX, Optional.of(CompanionDirective.UTILITY_ASSIST), "utility"));
            default -> Optional.empty();
        };
    }

    public record SupportedCanonicalTask(
        TaskKind kind,
        Optional<CompanionDirective> directive,
        String family
    ) {
    }

    public enum TaskKind {
        FOLLOW_PLAYER,
        GUARD_AREA,
        PATROL_AREA,
        LEAD_WAY,
        HOLD_POSITION,
        OBSERVE_WORLD,
        EXPLORE_AREA,
        RECOVER_TO_SAFETY,
        COMBAT_SUPPORT,
        GATHER_RESOURCE,
        BUILD_STRUCTURE,
        REPORT_STATUS,
        REPORT_INVENTORY,
        REPORT_TASK_QUEUE,
        REPORT_DIAGNOSTICS,
        CANCEL_TASK,
        PAUSE_TASK,
        RESUME_TASK,
        ENTER_STANDBY_MODE,
        DIG_TERRAIN,
        PREPARE_FARMLAND,
        RING_BELL,
        PLAY_JUKEBOX,
        STOP_COMBAT,
        PICKUP_DROPS,
        SCAN_AREA,
        INVENTORY_REPORT,
        REPORT_TIME_WEATHER,
        INSPECT_TARGET
    }
}
