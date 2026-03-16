package dev.aicompanion.mod.dialogue;

import com.google.gson.JsonObject;
import java.util.List;

public record DialoguePlanStep(
    int step,
    String action,
    JsonObject params,
    String successCondition,
    List<String> memoryCitations,
    List<String> clusterCitations,
    String selectedClusterCitation,
    String clusterEvidenceCitation,
    String clusterEvidenceMotifCitation,
    String clusterRoleHistoryCitation,
    String clusterRoleHistoryFamilyCitation,
    String clusterRoleHistoryFamilyGroupCitation,
    String clusterRoleHistoryFamilyGroupCompetitionCitation,
    String clusterRoleHistoryFamilyGroupTrendCitation,
    String clusterRoleReasoningSummaryCitation,
    String clusterRoleReasoningSummaryFamilyCitation,
    String clusterRoleReasoningSummaryFamilyGroupCitation,
    String clusterRoleReasoningSummaryFamilyTrendCitation,
    List<String> targetMemoryCitations,
    List<String> targetClusterCitations,
    String selectedTargetClusterCitation,
    String targetClusterEvidenceCitation,
    String targetClusterEvidenceMotifCitation,
    String targetClusterRoleHistoryCitation,
    String targetClusterRoleHistoryFamilyCitation,
    String targetClusterRoleHistoryFamilyGroupCitation,
    String targetClusterRoleHistoryFamilyGroupCompetitionCitation,
    String targetClusterRoleHistoryFamilyGroupTrendCitation,
    String targetClusterRoleReasoningSummaryCitation,
    String targetClusterRoleReasoningSummaryFamilyCitation,
    String targetClusterRoleReasoningSummaryFamilyGroupCitation,
    String targetClusterRoleReasoningSummaryFamilyTrendCitation,
    List<String> methodMemoryCitations,
    List<String> methodClusterCitations,
    String selectedMethodClusterCitation,
    String methodClusterEvidenceCitation,
    String methodClusterEvidenceMotifCitation,
    String methodClusterRoleHistoryCitation,
    String methodClusterRoleHistoryFamilyCitation,
    String methodClusterRoleHistoryFamilyGroupCitation,
    String methodClusterRoleHistoryFamilyGroupCompetitionCitation,
    String methodClusterRoleHistoryFamilyGroupTrendCitation,
    String methodClusterRoleReasoningSummaryCitation,
    String methodClusterRoleReasoningSummaryFamilyCitation,
    String methodClusterRoleReasoningSummaryFamilyGroupCitation,
    String methodClusterRoleReasoningSummaryFamilyTrendCitation,
    List<String> stopConditionMemoryCitations,
    List<String> stopConditionClusterCitations,
    String selectedStopConditionClusterCitation,
    String stopConditionClusterEvidenceCitation,
    String stopConditionClusterEvidenceMotifCitation,
    String stopConditionClusterRoleHistoryCitation,
    String stopConditionClusterRoleHistoryFamilyCitation,
    String stopConditionClusterRoleHistoryFamilyGroupCitation,
    String stopConditionClusterRoleHistoryFamilyGroupCompetitionCitation,
    String stopConditionClusterRoleHistoryFamilyGroupTrendCitation,
    String stopConditionClusterRoleReasoningSummaryCitation,
    String stopConditionClusterRoleReasoningSummaryFamilyCitation,
    String stopConditionClusterRoleReasoningSummaryFamilyGroupCitation,
    String stopConditionClusterRoleReasoningSummaryFamilyTrendCitation,
    String targetSelectionRationale,
    String methodSelectionRationale,
    String stopConditionRationale
) {
    public DialoguePlanStep {
        params = params == null ? new JsonObject() : params;
        action = action == null || action.isBlank() ? "CHAT" : action;
        successCondition = successCondition == null || successCondition.isBlank()
            ? "The executor confirms the requested state change."
            : successCondition;
        memoryCitations = memoryCitations == null ? List.of() : List.copyOf(memoryCitations);
        clusterCitations = clusterCitations == null ? List.of() : List.copyOf(clusterCitations);
        selectedClusterCitation = selectedClusterCitation == null ? "" : selectedClusterCitation;
        clusterEvidenceCitation = clusterEvidenceCitation == null ? "" : clusterEvidenceCitation;
        clusterEvidenceMotifCitation = clusterEvidenceMotifCitation == null ? "" : clusterEvidenceMotifCitation;
        clusterRoleHistoryCitation = clusterRoleHistoryCitation == null ? "" : clusterRoleHistoryCitation;
        clusterRoleHistoryFamilyCitation = clusterRoleHistoryFamilyCitation == null ? "" : clusterRoleHistoryFamilyCitation;
        clusterRoleHistoryFamilyGroupCitation = clusterRoleHistoryFamilyGroupCitation == null ? "" : clusterRoleHistoryFamilyGroupCitation;
        clusterRoleHistoryFamilyGroupCompetitionCitation = clusterRoleHistoryFamilyGroupCompetitionCitation == null ? "" : clusterRoleHistoryFamilyGroupCompetitionCitation;
        clusterRoleHistoryFamilyGroupTrendCitation = clusterRoleHistoryFamilyGroupTrendCitation == null ? "" : clusterRoleHistoryFamilyGroupTrendCitation;
        clusterRoleReasoningSummaryCitation = clusterRoleReasoningSummaryCitation == null ? "" : clusterRoleReasoningSummaryCitation;
        clusterRoleReasoningSummaryFamilyCitation = clusterRoleReasoningSummaryFamilyCitation == null ? "" : clusterRoleReasoningSummaryFamilyCitation;
        clusterRoleReasoningSummaryFamilyGroupCitation = clusterRoleReasoningSummaryFamilyGroupCitation == null ? "" : clusterRoleReasoningSummaryFamilyGroupCitation;
        clusterRoleReasoningSummaryFamilyTrendCitation = clusterRoleReasoningSummaryFamilyTrendCitation == null ? "" : clusterRoleReasoningSummaryFamilyTrendCitation;
        targetMemoryCitations = targetMemoryCitations == null ? List.of() : List.copyOf(targetMemoryCitations);
        targetClusterCitations = targetClusterCitations == null ? List.of() : List.copyOf(targetClusterCitations);
        selectedTargetClusterCitation = selectedTargetClusterCitation == null ? "" : selectedTargetClusterCitation;
        targetClusterEvidenceCitation = targetClusterEvidenceCitation == null ? "" : targetClusterEvidenceCitation;
        targetClusterEvidenceMotifCitation = targetClusterEvidenceMotifCitation == null ? "" : targetClusterEvidenceMotifCitation;
        targetClusterRoleHistoryCitation = targetClusterRoleHistoryCitation == null ? "" : targetClusterRoleHistoryCitation;
        targetClusterRoleHistoryFamilyCitation = targetClusterRoleHistoryFamilyCitation == null ? "" : targetClusterRoleHistoryFamilyCitation;
        targetClusterRoleHistoryFamilyGroupCitation = targetClusterRoleHistoryFamilyGroupCitation == null ? "" : targetClusterRoleHistoryFamilyGroupCitation;
        targetClusterRoleHistoryFamilyGroupCompetitionCitation = targetClusterRoleHistoryFamilyGroupCompetitionCitation == null ? "" : targetClusterRoleHistoryFamilyGroupCompetitionCitation;
        targetClusterRoleHistoryFamilyGroupTrendCitation = targetClusterRoleHistoryFamilyGroupTrendCitation == null ? "" : targetClusterRoleHistoryFamilyGroupTrendCitation;
        targetClusterRoleReasoningSummaryCitation = targetClusterRoleReasoningSummaryCitation == null ? "" : targetClusterRoleReasoningSummaryCitation;
        targetClusterRoleReasoningSummaryFamilyCitation = targetClusterRoleReasoningSummaryFamilyCitation == null ? "" : targetClusterRoleReasoningSummaryFamilyCitation;
        targetClusterRoleReasoningSummaryFamilyGroupCitation = targetClusterRoleReasoningSummaryFamilyGroupCitation == null ? "" : targetClusterRoleReasoningSummaryFamilyGroupCitation;
        targetClusterRoleReasoningSummaryFamilyTrendCitation = targetClusterRoleReasoningSummaryFamilyTrendCitation == null ? "" : targetClusterRoleReasoningSummaryFamilyTrendCitation;
        methodMemoryCitations = methodMemoryCitations == null ? List.of() : List.copyOf(methodMemoryCitations);
        methodClusterCitations = methodClusterCitations == null ? List.of() : List.copyOf(methodClusterCitations);
        selectedMethodClusterCitation = selectedMethodClusterCitation == null ? "" : selectedMethodClusterCitation;
        methodClusterEvidenceCitation = methodClusterEvidenceCitation == null ? "" : methodClusterEvidenceCitation;
        methodClusterEvidenceMotifCitation = methodClusterEvidenceMotifCitation == null ? "" : methodClusterEvidenceMotifCitation;
        methodClusterRoleHistoryCitation = methodClusterRoleHistoryCitation == null ? "" : methodClusterRoleHistoryCitation;
        methodClusterRoleHistoryFamilyCitation = methodClusterRoleHistoryFamilyCitation == null ? "" : methodClusterRoleHistoryFamilyCitation;
        methodClusterRoleHistoryFamilyGroupCitation = methodClusterRoleHistoryFamilyGroupCitation == null ? "" : methodClusterRoleHistoryFamilyGroupCitation;
        methodClusterRoleHistoryFamilyGroupCompetitionCitation = methodClusterRoleHistoryFamilyGroupCompetitionCitation == null ? "" : methodClusterRoleHistoryFamilyGroupCompetitionCitation;
        methodClusterRoleHistoryFamilyGroupTrendCitation = methodClusterRoleHistoryFamilyGroupTrendCitation == null ? "" : methodClusterRoleHistoryFamilyGroupTrendCitation;
        methodClusterRoleReasoningSummaryCitation = methodClusterRoleReasoningSummaryCitation == null ? "" : methodClusterRoleReasoningSummaryCitation;
        methodClusterRoleReasoningSummaryFamilyCitation = methodClusterRoleReasoningSummaryFamilyCitation == null ? "" : methodClusterRoleReasoningSummaryFamilyCitation;
        methodClusterRoleReasoningSummaryFamilyGroupCitation = methodClusterRoleReasoningSummaryFamilyGroupCitation == null ? "" : methodClusterRoleReasoningSummaryFamilyGroupCitation;
        methodClusterRoleReasoningSummaryFamilyTrendCitation = methodClusterRoleReasoningSummaryFamilyTrendCitation == null ? "" : methodClusterRoleReasoningSummaryFamilyTrendCitation;
        stopConditionMemoryCitations = stopConditionMemoryCitations == null ? List.of() : List.copyOf(stopConditionMemoryCitations);
        stopConditionClusterCitations = stopConditionClusterCitations == null ? List.of() : List.copyOf(stopConditionClusterCitations);
        selectedStopConditionClusterCitation = selectedStopConditionClusterCitation == null ? "" : selectedStopConditionClusterCitation;
        stopConditionClusterEvidenceCitation = stopConditionClusterEvidenceCitation == null ? "" : stopConditionClusterEvidenceCitation;
        stopConditionClusterEvidenceMotifCitation = stopConditionClusterEvidenceMotifCitation == null ? "" : stopConditionClusterEvidenceMotifCitation;
        stopConditionClusterRoleHistoryCitation = stopConditionClusterRoleHistoryCitation == null ? "" : stopConditionClusterRoleHistoryCitation;
        stopConditionClusterRoleHistoryFamilyCitation = stopConditionClusterRoleHistoryFamilyCitation == null ? "" : stopConditionClusterRoleHistoryFamilyCitation;
        stopConditionClusterRoleHistoryFamilyGroupCitation = stopConditionClusterRoleHistoryFamilyGroupCitation == null ? "" : stopConditionClusterRoleHistoryFamilyGroupCitation;
        stopConditionClusterRoleHistoryFamilyGroupCompetitionCitation = stopConditionClusterRoleHistoryFamilyGroupCompetitionCitation == null ? "" : stopConditionClusterRoleHistoryFamilyGroupCompetitionCitation;
        stopConditionClusterRoleHistoryFamilyGroupTrendCitation = stopConditionClusterRoleHistoryFamilyGroupTrendCitation == null ? "" : stopConditionClusterRoleHistoryFamilyGroupTrendCitation;
        stopConditionClusterRoleReasoningSummaryCitation = stopConditionClusterRoleReasoningSummaryCitation == null ? "" : stopConditionClusterRoleReasoningSummaryCitation;
        stopConditionClusterRoleReasoningSummaryFamilyCitation = stopConditionClusterRoleReasoningSummaryFamilyCitation == null ? "" : stopConditionClusterRoleReasoningSummaryFamilyCitation;
        stopConditionClusterRoleReasoningSummaryFamilyGroupCitation = stopConditionClusterRoleReasoningSummaryFamilyGroupCitation == null ? "" : stopConditionClusterRoleReasoningSummaryFamilyGroupCitation;
        stopConditionClusterRoleReasoningSummaryFamilyTrendCitation = stopConditionClusterRoleReasoningSummaryFamilyTrendCitation == null ? "" : stopConditionClusterRoleReasoningSummaryFamilyTrendCitation;
        targetSelectionRationale = targetSelectionRationale == null ? "" : targetSelectionRationale;
        methodSelectionRationale = methodSelectionRationale == null ? "" : methodSelectionRationale;
        stopConditionRationale = stopConditionRationale == null ? "" : stopConditionRationale;
    }

    public DialoguePlanStep(int step, String action, JsonObject params, String successCondition) {
        this(step, action, params, successCondition, List.of(), List.of(), "", "", "", "", "", "", "", "", "", "", "", "", List.of(), List.of(), "", "", "", "", "", "", "", "", "", "", "", "", List.of(), List.of(), "", "", "", "", "", "", "", "", "", "", "", "", List.of(), List.of(), "", "", "", "", "", "", "", "", "", "", "", "", "", "", "");
    }

    public DialoguePlanStep(int step, String action, JsonObject params, String successCondition, List<String> memoryCitations) {
        this(step, action, params, successCondition, memoryCitations, List.of(), "", "", "", "", "", "", "", "", "", "", "", "", List.of(), List.of(), "", "", "", "", "", "", "", "", "", "", "", "", List.of(), List.of(), "", "", "", "", "", "", "", "", "", "", "", "", List.of(), List.of(), "", "", "", "", "", "", "", "", "", "", "", "", "", "", "");
    }

    public String summary() {
        return this.step + ":" + this.action + "(" + this.params + ")";
    }
}
