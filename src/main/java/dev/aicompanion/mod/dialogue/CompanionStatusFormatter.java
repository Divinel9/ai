package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.behavior.CompanionBehaviorSettings;
import dev.aicompanion.mod.memory.MemorySystem;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraft.item.ItemStack;

public final class CompanionStatusFormatter {
    private CompanionStatusFormatter() {
    }

    public static String formatStatus(CompanionBehaviorSettings settings, CompanionPerceptionSnapshot snapshot, MemorySystem memorySystem) {
        String directive = settings.isRequestedLeadMode() && settings.getCurrentDirective().name().equals("EXPLORE_AREA")
            ? "앞장서 안내하는 중"
            : readableDirective(settings.getCurrentDirective().name());
        String objective = currentObjective(settings);
        String movementDetail = movementDirectiveDetail(settings);
        String decision = settings.getLastAutonomousDecision().isBlank()
            ? "아직 자율 판단 기록이 많지 않아."
            : "최근 자율 판단은 " + settings.getLastAutonomousDecision()
                + " (" + formatScore(settings.getLastAutonomousDecisionScore()) + ") 이야.";
        String decisionReason = settings.getLastAutonomousDecisionReason().isBlank()
            ? ""
            : "판단 이유는 " + settings.getLastAutonomousDecisionReason() + ".";
        String decisionComparison = settings.getLastAutonomousDecisionComparison().isBlank()
            ? ""
            : "후보 비교는 " + settings.getLastAutonomousDecisionComparison() + ".";
        String candidateSummary = settings.getLastAutonomousCandidateSummary().isBlank()
            ? ""
            : "상위 후보는 " + settings.getLastAutonomousCandidateSummary() + ".";
        String danger = "위험도는 " + formatScore(settings.getLastDangerScore()) + "이고";
        String ownerDistance = snapshot.ownerDistance() > 0.0D
            ? "지금은 주인에게서 " + Math.round(snapshot.ownerDistance()) + "블록 정도 떨어져 있어."
            : "지금은 바로 곁에 있어.";
        String focus = formatAutonomyFocus(settings, memorySystem);
        String shelter = describePoi(memorySystem.findNearestPointOfInterest("shelter", snapshot.anchorPos(), 48.0D), "은신처");
        String container = describePoi(memorySystem.findNearestPointOfInterest("container", snapshot.anchorPos(), 24.0D), "보관함");
        String recentTrades = memorySystem.summarizeRecentTradeObservations(1).stream()
            .findFirst()
            .map(summary -> "최근 거래 기억은 " + summary.replace("Checked nearby merchant offers: ", "") + ".")
            .orElse("");
        String recentExploration = memorySystem.summarizeRecentExplorationObservations(1).stream()
            .findFirst()
            .map(summary -> "최근 탐사 결과는 " + summary + ".")
            .orElse("");
        String plannerTrend = memorySystem.summarizePlannerTrend(5).isBlank()
            ? ""
            : "최근 자율 경향은 " + memorySystem.summarizePlannerTrend(5) + ".";
        String plannerStability = memorySystem.summarizePlannerStability(5).isBlank()
            ? ""
            : "자율 안정도는 " + memorySystem.summarizePlannerStability(5) + ".";
        String recentFailure = memorySystem.summarizeRecentActionFailures(1).stream()
            .findFirst()
            .map(summary -> "최근 막힌 일은 " + summary + ".")
            .orElse("");
        String explorationTrend = memorySystem.summarizeExplorationTargetTrend(3).isBlank()
            ? ""
            : "탐사 성향 기록은 " + memorySystem.summarizeExplorationTargetTrend(3) + ".";
        String gatherTrend = memorySystem.summarizeGatherResourceTrend(3).isBlank()
            ? ""
            : "수집 성향 기록은 " + memorySystem.summarizeGatherResourceTrend(3) + ".";
        String farmingTrend = memorySystem.summarizeFarmingTargetTrend(3).isBlank()
            ? ""
            : "농사 성향 기록은 " + memorySystem.summarizeFarmingTargetTrend(3) + ".";
        return String.join(" ", List.of(
            "지금은 " + directive + ".",
            objective,
            movementDetail,
            decision,
            decisionReason,
            decisionComparison,
            candidateSummary,
            danger + " " + ownerDistance,
            focus,
            plannerTrend,
            plannerStability,
            recentFailure,
            explorationTrend,
            gatherTrend,
            farmingTrend,
            shelter,
            container,
            recentTrades,
            recentExploration
        ).stream().filter(part -> part != null && !part.isBlank()).toList());
    }

    public static String formatAutonomyFocus(CompanionBehaviorSettings settings, MemorySystem memorySystem) {
        if (!settings.getRequestedExplorationTarget().isBlank()) {
            double confidence = memorySystem.getExplorationTargetConfidence(settings.getRequestedExplorationTarget());
            int misses = memorySystem.getExplorationTargetMissCount(settings.getRequestedExplorationTarget());
            return "??? ????? " + settings.getRequestedExplorationTarget()
                + "??? ?????? " + formatScore(confidence)
                + ", ??? ??????????" + misses + "?????";
        }
        if (!settings.getRequestedResource().isBlank()) {
            double confidence = memorySystem.getActionOutcome("gather_" + settings.getRequestedResource()).successRate();
            return "??? ????? " + settings.getRequestedResource()
                + "??? ??? ??? ?????? " + formatScore(confidence) + "???.";
        }
        if (!settings.getRequestedFarmingTarget().isBlank()) {
            double harvest = memorySystem.getActionOutcome("farm_harvest_" + settings.getRequestedFarmingTarget()).successRate();
            double plant = memorySystem.getActionOutcome("farm_plant_" + settings.getRequestedFarmingTarget()).successRate();
            return "??? ????? " + settings.getRequestedFarmingTarget()
                + "??? ??? " + formatScore(harvest) + ", ??? " + formatScore(plant) + " ???????? ???.";
        }
        return "";
    }

    public static String formatInventory(
        CompanionBehaviorSettings settings,
        ItemStack mainHand,
        ItemStack offHand,
        List<ItemStack> armor
    ) {
        String armorSummary = armor.stream()
            .filter(stack -> stack != null && !stack.isEmpty())
            .map(CompanionStatusFormatter::itemName)
            .collect(Collectors.joining(", "));
        return formatInventorySummary(
            settings.getLastInventorySummary(),
            itemName(mainHand),
            itemName(offHand),
            armorSummary.isBlank() ? List.of() : List.of(armorSummary)
        );
    }

    static String formatInventorySummary(String inventorySummary, String mainHandName, String offHandName, List<String> armorNames) {
        String carried = inventorySummary == null || inventorySummary.isBlank() ? "empty" : inventorySummary;
        String hands = "주 손에는 " + blankToFallback(mainHandName) + ", 보조 손에는 " + blankToFallback(offHandName) + "을 들고 있어.";
        String armorSummary = armorNames.stream()
            .filter(name -> name != null && !name.isBlank())
            .collect(Collectors.joining(", "));
        String armorText = armorSummary.isBlank() ? "방어구는 아직 특별히 갖춘 게 없어." : "착용 중인 방어구는 " + armorSummary + "이야.";
        return "내가 들고 있는 자원은 " + carried + " 정도고 " + hands + " " + armorText;
    }

    public static String formatDecisionHistory(List<String> history) {
        if (history.isEmpty()) {
            return "-";
        }
        return history.stream()
            .skip(Math.max(0, history.size() - 3))
            .map(CompanionStatusFormatter::formatDecisionEntry)
            .collect(Collectors.joining(" -> "));
    }

    private static String currentObjective(CompanionBehaviorSettings settings) {
        if (settings.getCurrentDirective().name().equals("FOLLOW_PLAYER") && settings.getRequestedFollowDistanceOverride() > 0.0D) {
            return "지금 목표는 주인과 " + Math.round(settings.getRequestedFollowDistanceOverride()) + "블록 정도 거리를 두고 따라가는 거야.";
        }
        if (settings.getCurrentDirective().name().equals("GUARD_AREA")) {
            return "지금 목표는 " + Math.round(settings.getRequestedGuardRadius()) + "블록 반경을 지키면서 그 근처 위협을 보는 거야.";
        }
        if (settings.getCurrentDirective().name().equals("PATROL_AREA")) {
            return "지금 목표는 " + Math.round(settings.getRequestedGuardRadius()) + "블록 반경을 돌면서 그 근처를 순찰하는 거야.";
        }
        if (settings.isRequestedLeadMode() && settings.getCurrentDirective().name().equals("EXPLORE_AREA")) {
            String target = settings.getRequestedExplorationTarget().isBlank()
                ? "근처 길"
                : readableMovementTarget(settings.getRequestedExplorationTarget());
            return "지금 목표는 " + target + " 쪽으로 앞장서서 길을 이끌어 주는 거야.";
        }
        if (!settings.getRequestedResource().isBlank()) {
            return "?????????" + settings.getRequestedResource() + " ??????.";
        }
        if (!settings.getRequestedExplorationTarget().isBlank()) {
            return "???????????? " + settings.getRequestedExplorationTarget() + " ??? ?????? ???.";
        }
        if (!settings.getRequestedBuild().isBlank()) {
            return "?????????" + settings.getRequestedBuild() + " ??????.";
        }
        if (!settings.getRequestedTerrainTask().isBlank()) {
            return "??????????????????";
        }
        if (!settings.getRequestedFarmingAction().isBlank()) {
            return "???????????? ??????.";
        }
        if (!settings.getRequestedTradeAction().isBlank()) {
            return "???????????? ??? ??????.";
        }
        return "????? ??? ????????????? ??? ??????????";
    }

    private static String movementDirectiveDetail(CompanionBehaviorSettings settings) {
        String modifier = movementModifierPrefix(settings.getRequestedMovementModifier());
        String direction = movementDirectionLabel(settings.getRequestedMovementDirection());
        if (modifier.isBlank() && direction.isBlank()) {
            return "";
        }
        if (settings.isRequestedLeadMode() && settings.getCurrentDirective().name().equals("EXPLORE_AREA")) {
            return "지금은 " + modifier + (direction.isBlank() ? "앞쪽 길" : direction + " 쪽") + "을 보면서 앞장서고 있어.";
        }
        if (settings.getCurrentDirective().name().equals("FOLLOW_PLAYER")) {
            return "지금은 " + modifier + (direction.isBlank() ? "주인 쪽" : direction) + " 기준으로 따라붙는 위치를 맞추고 있어.";
        }
        return "";
    }

    private static String describePoi(Optional<PointOfInterestMemory> poi, String label) {
        return poi.map(value -> label + " 기억은 " + value.label() + " 쪽에 있어.")
            .orElse(label + " 기억은 아직 또렷하지 않아.");
    }

    private static String readableDirective(String directive) {
        return switch (directive) {
            case "FOLLOW_PLAYER" -> "따라가는 중";
            case "GUARD_AREA" -> "주변 경계를 지키는 중";
            case "PATROL_AREA" -> "주변을 순찰하는 중";
            case "WAIT" -> "??????";
            case "OBSERVE_WORLD" -> "??????????????";
            case "COMBAT_SUPPORT" -> "??? ??????";
            case "GATHER_RESOURCE" -> "????????????";
            case "BUILD_STRUCTURE" -> "?????? ??? ??";
            case "DIG_TERRAIN" -> "????? ?????? ??";
            case "INVENTORY_ASSIST" -> "?????????????? ??";
            case "CRAFTING_ASSIST" -> "??? ??? ??";
            case "FARMING_ASSIST" -> "??? ??? ??";
            case "ANIMALS_ASSIST" -> "??? ??? ??";
            case "TRADE_ASSIST" -> "??? ??????????? ??";
            case "UTILITY_ASSIST" -> "??? ??????????? ??";
            case "EXPLORE_AREA" -> "??????????? ??";
            default -> directive.toLowerCase(Locale.ROOT);
        };
    }

    private static String movementModifierPrefix(String modifier) {
        if (modifier == null || modifier.isBlank()) {
            return "";
        }
        return switch (modifier) {
            case "modifier.fast" -> "빠르게 ";
            case "modifier.slow" -> "천천히 ";
            case "modifier.careful" -> "조심해서 ";
            default -> "";
        };
    }

    private static String movementDirectionLabel(String direction) {
        if (direction == null || direction.isBlank()) {
            return "";
        }
        return switch (direction) {
            case "toward_player" -> "주인 쪽";
            case "back" -> "뒤쪽";
            case "left" -> "왼쪽";
            case "right" -> "오른쪽";
            case "up" -> "위쪽";
            case "down" -> "아래쪽";
            case "north" -> "북쪽";
            case "south" -> "남쪽";
            case "east" -> "동쪽";
            case "west" -> "서쪽";
            case "northeast" -> "북동쪽";
            case "northwest" -> "북서쪽";
            case "southeast" -> "남동쪽";
            case "southwest" -> "남서쪽";
            case "there" -> "그쪽";
            default -> direction;
        };
    }

    private static String readableMovementTarget(String target) {
        String mapped = movementDirectionLabel(target);
        return mapped.isBlank() ? target : mapped;
    }

    private static String formatScore(double score) {
        return String.format(Locale.ROOT, "%.1f", score);
    }

    private static String formatDecisionEntry(String entry) {
        String[] parts = entry.split(":");
        if (parts.length < 3) {
            return entry;
        }
        return parts[1] + "(" + parts[2] + ")";
    }

    private static String itemName(ItemStack stack) {
        return stack == null || stack.isEmpty() ? "빈손" : stack.getName().getString();
    }

    private static String blankToFallback(String value) {
        return value == null || value.isBlank() ? "빈손" : value;
    }
}
