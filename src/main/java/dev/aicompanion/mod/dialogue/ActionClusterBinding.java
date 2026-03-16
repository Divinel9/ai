package dev.aicompanion.mod.dialogue;

public record ActionClusterBinding(
    int step,
    String action,
    String clusterCitation,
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
    String targetClusterCitation,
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
    String methodClusterCitation,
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
    String stopClusterCitation,
    String stopClusterEvidenceCitation,
    String stopClusterEvidenceMotifCitation,
    String stopClusterRoleHistoryCitation,
    String stopClusterRoleHistoryFamilyCitation,
    String stopClusterRoleHistoryFamilyGroupCitation,
    String stopClusterRoleHistoryFamilyGroupCompetitionCitation,
    String stopClusterRoleHistoryFamilyGroupTrendCitation,
    String stopClusterRoleReasoningSummaryCitation,
    String stopClusterRoleReasoningSummaryFamilyCitation,
    String stopClusterRoleReasoningSummaryFamilyGroupCitation,
    String stopClusterRoleReasoningSummaryFamilyTrendCitation
) {
    public ActionClusterBinding {
        step = Math.max(1, step);
        action = action == null ? "" : action;
        clusterCitation = clusterCitation == null ? "" : clusterCitation;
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
        targetClusterCitation = targetClusterCitation == null ? "" : targetClusterCitation;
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
        methodClusterCitation = methodClusterCitation == null ? "" : methodClusterCitation;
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
        stopClusterCitation = stopClusterCitation == null ? "" : stopClusterCitation;
        stopClusterEvidenceCitation = stopClusterEvidenceCitation == null ? "" : stopClusterEvidenceCitation;
        stopClusterEvidenceMotifCitation = stopClusterEvidenceMotifCitation == null ? "" : stopClusterEvidenceMotifCitation;
        stopClusterRoleHistoryCitation = stopClusterRoleHistoryCitation == null ? "" : stopClusterRoleHistoryCitation;
        stopClusterRoleHistoryFamilyCitation = stopClusterRoleHistoryFamilyCitation == null ? "" : stopClusterRoleHistoryFamilyCitation;
        stopClusterRoleHistoryFamilyGroupCitation = stopClusterRoleHistoryFamilyGroupCitation == null ? "" : stopClusterRoleHistoryFamilyGroupCitation;
        stopClusterRoleHistoryFamilyGroupCompetitionCitation = stopClusterRoleHistoryFamilyGroupCompetitionCitation == null ? "" : stopClusterRoleHistoryFamilyGroupCompetitionCitation;
        stopClusterRoleHistoryFamilyGroupTrendCitation = stopClusterRoleHistoryFamilyGroupTrendCitation == null ? "" : stopClusterRoleHistoryFamilyGroupTrendCitation;
        stopClusterRoleReasoningSummaryCitation = stopClusterRoleReasoningSummaryCitation == null ? "" : stopClusterRoleReasoningSummaryCitation;
        stopClusterRoleReasoningSummaryFamilyCitation = stopClusterRoleReasoningSummaryFamilyCitation == null ? "" : stopClusterRoleReasoningSummaryFamilyCitation;
        stopClusterRoleReasoningSummaryFamilyGroupCitation = stopClusterRoleReasoningSummaryFamilyGroupCitation == null ? "" : stopClusterRoleReasoningSummaryFamilyGroupCitation;
        stopClusterRoleReasoningSummaryFamilyTrendCitation = stopClusterRoleReasoningSummaryFamilyTrendCitation == null ? "" : stopClusterRoleReasoningSummaryFamilyTrendCitation;
    }
}
