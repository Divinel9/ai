package dev.aicompanion.mod.memory;

import java.util.List;

public record LearningEpisodeOutcome(
    String key,
    String target,
    boolean success,
    int successCount,
    int failureCount,
    long durationTicks,
    String lastActionId,
    int lastStepIndex,
    String lastStepArgSignature,
    List<String> lastStepMemoryCitations,
    List<String> lastStepClusterCitations,
    String lastStepSelectedClusterCitation,
    String lastStepClusterEvidenceCitation,
    String lastStepClusterEvidenceMotifCitation,
    String lastStepClusterRoleHistoryCitation,
    String lastStepClusterRoleHistoryFamilyCitation,
    String lastStepClusterRoleHistoryFamilyGroupCitation,
    String lastStepClusterRoleHistoryFamilyGroupCompetitionCitation,
    String lastStepClusterRoleHistoryFamilyGroupTrendCitation,
    String lastStepClusterRoleReasoningSummaryCitation,
    String lastStepClusterRoleReasoningSummaryFamilyCitation,
    String lastStepClusterRoleReasoningSummaryFamilyGroupCitation,
    String lastStepClusterRoleReasoningSummaryFamilyTrendCitation,
    List<String> lastStepTargetMemoryCitations,
    List<String> lastStepTargetClusterCitations,
    String lastStepSelectedTargetClusterCitation,
    String lastStepTargetClusterEvidenceCitation,
    String lastStepTargetClusterEvidenceMotifCitation,
    String lastStepTargetClusterRoleHistoryCitation,
    String lastStepTargetClusterRoleHistoryFamilyCitation,
    String lastStepTargetClusterRoleHistoryFamilyGroupCitation,
    String lastStepTargetClusterRoleHistoryFamilyGroupCompetitionCitation,
    String lastStepTargetClusterRoleHistoryFamilyGroupTrendCitation,
    String lastStepTargetClusterRoleReasoningSummaryCitation,
    String lastStepTargetClusterRoleReasoningSummaryFamilyCitation,
    String lastStepTargetClusterRoleReasoningSummaryFamilyGroupCitation,
    String lastStepTargetClusterRoleReasoningSummaryFamilyTrendCitation,
    List<String> lastStepMethodMemoryCitations,
    List<String> lastStepMethodClusterCitations,
    String lastStepSelectedMethodClusterCitation,
    String lastStepMethodClusterEvidenceCitation,
    String lastStepMethodClusterEvidenceMotifCitation,
    String lastStepMethodClusterRoleHistoryCitation,
    String lastStepMethodClusterRoleHistoryFamilyCitation,
    String lastStepMethodClusterRoleHistoryFamilyGroupCitation,
    String lastStepMethodClusterRoleHistoryFamilyGroupCompetitionCitation,
    String lastStepMethodClusterRoleHistoryFamilyGroupTrendCitation,
    String lastStepMethodClusterRoleReasoningSummaryCitation,
    String lastStepMethodClusterRoleReasoningSummaryFamilyCitation,
    String lastStepMethodClusterRoleReasoningSummaryFamilyGroupCitation,
    String lastStepMethodClusterRoleReasoningSummaryFamilyTrendCitation,
    List<String> lastStepStopConditionMemoryCitations,
    List<String> lastStepStopConditionClusterCitations,
    String lastStepSelectedStopConditionClusterCitation,
    String lastStepStopConditionClusterEvidenceCitation,
    String lastStepStopConditionClusterEvidenceMotifCitation,
    String lastStepStopConditionClusterRoleHistoryCitation,
    String lastStepStopConditionClusterRoleHistoryFamilyCitation,
    String lastStepStopConditionClusterRoleHistoryFamilyGroupCitation,
    String lastStepStopConditionClusterRoleHistoryFamilyGroupCompetitionCitation,
    String lastStepStopConditionClusterRoleHistoryFamilyGroupTrendCitation,
    String lastStepStopConditionClusterRoleReasoningSummaryCitation,
    String lastStepStopConditionClusterRoleReasoningSummaryFamilyCitation,
    String lastStepStopConditionClusterRoleReasoningSummaryFamilyGroupCitation,
    String lastStepStopConditionClusterRoleReasoningSummaryFamilyTrendCitation,
    String lastStepTargetRationale,
    String lastStepMethodRationale,
    String lastStepStopConditionRationale,
    String lastOutcomeKind,
    String lastDetail,
    String finishedReason
) {
    public LearningEpisodeOutcome {
        lastStepMemoryCitations = lastStepMemoryCitations == null ? List.of() : List.copyOf(lastStepMemoryCitations);
        lastStepClusterCitations = lastStepClusterCitations == null ? List.of() : List.copyOf(lastStepClusterCitations);
        lastStepSelectedClusterCitation = lastStepSelectedClusterCitation == null ? "" : lastStepSelectedClusterCitation;
        lastStepClusterEvidenceCitation = lastStepClusterEvidenceCitation == null ? "" : lastStepClusterEvidenceCitation;
        lastStepClusterEvidenceMotifCitation = lastStepClusterEvidenceMotifCitation == null ? "" : lastStepClusterEvidenceMotifCitation;
        lastStepClusterRoleHistoryCitation = lastStepClusterRoleHistoryCitation == null ? "" : lastStepClusterRoleHistoryCitation;
        lastStepClusterRoleHistoryFamilyCitation = lastStepClusterRoleHistoryFamilyCitation == null ? "" : lastStepClusterRoleHistoryFamilyCitation;
        lastStepClusterRoleHistoryFamilyGroupCitation = lastStepClusterRoleHistoryFamilyGroupCitation == null ? "" : lastStepClusterRoleHistoryFamilyGroupCitation;
        lastStepClusterRoleHistoryFamilyGroupCompetitionCitation = lastStepClusterRoleHistoryFamilyGroupCompetitionCitation == null ? "" : lastStepClusterRoleHistoryFamilyGroupCompetitionCitation;
        lastStepClusterRoleHistoryFamilyGroupTrendCitation = lastStepClusterRoleHistoryFamilyGroupTrendCitation == null ? "" : lastStepClusterRoleHistoryFamilyGroupTrendCitation;
        lastStepClusterRoleReasoningSummaryCitation = lastStepClusterRoleReasoningSummaryCitation == null ? "" : lastStepClusterRoleReasoningSummaryCitation;
        lastStepClusterRoleReasoningSummaryFamilyCitation = lastStepClusterRoleReasoningSummaryFamilyCitation == null ? "" : lastStepClusterRoleReasoningSummaryFamilyCitation;
        lastStepClusterRoleReasoningSummaryFamilyGroupCitation = lastStepClusterRoleReasoningSummaryFamilyGroupCitation == null ? "" : lastStepClusterRoleReasoningSummaryFamilyGroupCitation;
        lastStepClusterRoleReasoningSummaryFamilyTrendCitation = lastStepClusterRoleReasoningSummaryFamilyTrendCitation == null ? "" : lastStepClusterRoleReasoningSummaryFamilyTrendCitation;
        lastStepTargetMemoryCitations = lastStepTargetMemoryCitations == null ? List.of() : List.copyOf(lastStepTargetMemoryCitations);
        lastStepTargetClusterCitations = lastStepTargetClusterCitations == null ? List.of() : List.copyOf(lastStepTargetClusterCitations);
        lastStepSelectedTargetClusterCitation = lastStepSelectedTargetClusterCitation == null ? "" : lastStepSelectedTargetClusterCitation;
        lastStepTargetClusterEvidenceCitation = lastStepTargetClusterEvidenceCitation == null ? "" : lastStepTargetClusterEvidenceCitation;
        lastStepTargetClusterEvidenceMotifCitation = lastStepTargetClusterEvidenceMotifCitation == null ? "" : lastStepTargetClusterEvidenceMotifCitation;
        lastStepTargetClusterRoleHistoryCitation = lastStepTargetClusterRoleHistoryCitation == null ? "" : lastStepTargetClusterRoleHistoryCitation;
        lastStepTargetClusterRoleHistoryFamilyCitation = lastStepTargetClusterRoleHistoryFamilyCitation == null ? "" : lastStepTargetClusterRoleHistoryFamilyCitation;
        lastStepTargetClusterRoleHistoryFamilyGroupCitation = lastStepTargetClusterRoleHistoryFamilyGroupCitation == null ? "" : lastStepTargetClusterRoleHistoryFamilyGroupCitation;
        lastStepTargetClusterRoleHistoryFamilyGroupCompetitionCitation = lastStepTargetClusterRoleHistoryFamilyGroupCompetitionCitation == null ? "" : lastStepTargetClusterRoleHistoryFamilyGroupCompetitionCitation;
        lastStepTargetClusterRoleHistoryFamilyGroupTrendCitation = lastStepTargetClusterRoleHistoryFamilyGroupTrendCitation == null ? "" : lastStepTargetClusterRoleHistoryFamilyGroupTrendCitation;
        lastStepTargetClusterRoleReasoningSummaryCitation = lastStepTargetClusterRoleReasoningSummaryCitation == null ? "" : lastStepTargetClusterRoleReasoningSummaryCitation;
        lastStepTargetClusterRoleReasoningSummaryFamilyCitation = lastStepTargetClusterRoleReasoningSummaryFamilyCitation == null ? "" : lastStepTargetClusterRoleReasoningSummaryFamilyCitation;
        lastStepTargetClusterRoleReasoningSummaryFamilyGroupCitation = lastStepTargetClusterRoleReasoningSummaryFamilyGroupCitation == null ? "" : lastStepTargetClusterRoleReasoningSummaryFamilyGroupCitation;
        lastStepTargetClusterRoleReasoningSummaryFamilyTrendCitation = lastStepTargetClusterRoleReasoningSummaryFamilyTrendCitation == null ? "" : lastStepTargetClusterRoleReasoningSummaryFamilyTrendCitation;
        lastStepMethodMemoryCitations = lastStepMethodMemoryCitations == null ? List.of() : List.copyOf(lastStepMethodMemoryCitations);
        lastStepMethodClusterCitations = lastStepMethodClusterCitations == null ? List.of() : List.copyOf(lastStepMethodClusterCitations);
        lastStepSelectedMethodClusterCitation = lastStepSelectedMethodClusterCitation == null ? "" : lastStepSelectedMethodClusterCitation;
        lastStepMethodClusterEvidenceCitation = lastStepMethodClusterEvidenceCitation == null ? "" : lastStepMethodClusterEvidenceCitation;
        lastStepMethodClusterEvidenceMotifCitation = lastStepMethodClusterEvidenceMotifCitation == null ? "" : lastStepMethodClusterEvidenceMotifCitation;
        lastStepMethodClusterRoleHistoryCitation = lastStepMethodClusterRoleHistoryCitation == null ? "" : lastStepMethodClusterRoleHistoryCitation;
        lastStepMethodClusterRoleHistoryFamilyCitation = lastStepMethodClusterRoleHistoryFamilyCitation == null ? "" : lastStepMethodClusterRoleHistoryFamilyCitation;
        lastStepMethodClusterRoleHistoryFamilyGroupCitation = lastStepMethodClusterRoleHistoryFamilyGroupCitation == null ? "" : lastStepMethodClusterRoleHistoryFamilyGroupCitation;
        lastStepMethodClusterRoleHistoryFamilyGroupCompetitionCitation = lastStepMethodClusterRoleHistoryFamilyGroupCompetitionCitation == null ? "" : lastStepMethodClusterRoleHistoryFamilyGroupCompetitionCitation;
        lastStepMethodClusterRoleHistoryFamilyGroupTrendCitation = lastStepMethodClusterRoleHistoryFamilyGroupTrendCitation == null ? "" : lastStepMethodClusterRoleHistoryFamilyGroupTrendCitation;
        lastStepMethodClusterRoleReasoningSummaryCitation = lastStepMethodClusterRoleReasoningSummaryCitation == null ? "" : lastStepMethodClusterRoleReasoningSummaryCitation;
        lastStepMethodClusterRoleReasoningSummaryFamilyCitation = lastStepMethodClusterRoleReasoningSummaryFamilyCitation == null ? "" : lastStepMethodClusterRoleReasoningSummaryFamilyCitation;
        lastStepMethodClusterRoleReasoningSummaryFamilyGroupCitation = lastStepMethodClusterRoleReasoningSummaryFamilyGroupCitation == null ? "" : lastStepMethodClusterRoleReasoningSummaryFamilyGroupCitation;
        lastStepMethodClusterRoleReasoningSummaryFamilyTrendCitation = lastStepMethodClusterRoleReasoningSummaryFamilyTrendCitation == null ? "" : lastStepMethodClusterRoleReasoningSummaryFamilyTrendCitation;
        lastStepStopConditionMemoryCitations = lastStepStopConditionMemoryCitations == null ? List.of() : List.copyOf(lastStepStopConditionMemoryCitations);
        lastStepStopConditionClusterCitations = lastStepStopConditionClusterCitations == null ? List.of() : List.copyOf(lastStepStopConditionClusterCitations);
        lastStepSelectedStopConditionClusterCitation = lastStepSelectedStopConditionClusterCitation == null ? "" : lastStepSelectedStopConditionClusterCitation;
        lastStepStopConditionClusterEvidenceCitation = lastStepStopConditionClusterEvidenceCitation == null ? "" : lastStepStopConditionClusterEvidenceCitation;
        lastStepStopConditionClusterEvidenceMotifCitation = lastStepStopConditionClusterEvidenceMotifCitation == null ? "" : lastStepStopConditionClusterEvidenceMotifCitation;
        lastStepStopConditionClusterRoleHistoryCitation = lastStepStopConditionClusterRoleHistoryCitation == null ? "" : lastStepStopConditionClusterRoleHistoryCitation;
        lastStepStopConditionClusterRoleHistoryFamilyCitation = lastStepStopConditionClusterRoleHistoryFamilyCitation == null ? "" : lastStepStopConditionClusterRoleHistoryFamilyCitation;
        lastStepStopConditionClusterRoleHistoryFamilyGroupCitation = lastStepStopConditionClusterRoleHistoryFamilyGroupCitation == null ? "" : lastStepStopConditionClusterRoleHistoryFamilyGroupCitation;
        lastStepStopConditionClusterRoleHistoryFamilyGroupCompetitionCitation = lastStepStopConditionClusterRoleHistoryFamilyGroupCompetitionCitation == null ? "" : lastStepStopConditionClusterRoleHistoryFamilyGroupCompetitionCitation;
        lastStepStopConditionClusterRoleHistoryFamilyGroupTrendCitation = lastStepStopConditionClusterRoleHistoryFamilyGroupTrendCitation == null ? "" : lastStepStopConditionClusterRoleHistoryFamilyGroupTrendCitation;
        lastStepStopConditionClusterRoleReasoningSummaryCitation = lastStepStopConditionClusterRoleReasoningSummaryCitation == null ? "" : lastStepStopConditionClusterRoleReasoningSummaryCitation;
        lastStepStopConditionClusterRoleReasoningSummaryFamilyCitation = lastStepStopConditionClusterRoleReasoningSummaryFamilyCitation == null ? "" : lastStepStopConditionClusterRoleReasoningSummaryFamilyCitation;
        lastStepStopConditionClusterRoleReasoningSummaryFamilyGroupCitation = lastStepStopConditionClusterRoleReasoningSummaryFamilyGroupCitation == null ? "" : lastStepStopConditionClusterRoleReasoningSummaryFamilyGroupCitation;
        lastStepStopConditionClusterRoleReasoningSummaryFamilyTrendCitation = lastStepStopConditionClusterRoleReasoningSummaryFamilyTrendCitation == null ? "" : lastStepStopConditionClusterRoleReasoningSummaryFamilyTrendCitation;
        lastStepTargetRationale = lastStepTargetRationale == null ? "" : lastStepTargetRationale;
        lastStepMethodRationale = lastStepMethodRationale == null ? "" : lastStepMethodRationale;
        lastStepStopConditionRationale = lastStepStopConditionRationale == null ? "" : lastStepStopConditionRationale;
    }
}
