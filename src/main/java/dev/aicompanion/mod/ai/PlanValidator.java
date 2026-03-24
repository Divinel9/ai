package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Validate plans before execution.
 * Check resource availability, safety, and time budget.
 */
public final class PlanValidator {

    private static final int DEFAULT_TIME_BUDGET_TICKS = 24000;
    private static final float MIN_HEALTH_FOR_RISKY_PLAN = 10.0F;
    private static final int MAX_HOSTILE_FOR_SAFE_PLAN = 2;

    public ValidationResult validate(CompanionEntity companion, List<String> planSteps) {
        try {
            List<String> warnings = new ArrayList<>();
            List<String> errors = new ArrayList<>();

            CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
            if (snapshot == null) {
                errors.add("No perception data available");
                return new ValidationResult(false, errors, warnings, "validate:no_snapshot");
            }

            checkSafety(snapshot, companion, planSteps, warnings, errors);
            checkTimeBudget(planSteps, warnings);
            checkResources(companion, planSteps, warnings);

            boolean valid = errors.isEmpty();
            String statusCode = valid ? "validate:ok" : "validate:rejected";
            companion.getBehaviorSettings().setLastWorkCycleSummary(statusCode);
            return new ValidationResult(valid, errors, warnings, statusCode);
        } catch (Exception e) {
            return new ValidationResult(false, List.of("Validation error: " + e.getMessage()),
                List.of(), "validate:error");
        }
    }

    private void checkSafety(CompanionPerceptionSnapshot snapshot, CompanionEntity companion,
                             List<String> planSteps, List<String> warnings, List<String> errors) {
        if (snapshot.isCriticallyDangerous()) {
            errors.add("Environment is critically dangerous");
        }

        if (snapshot.isDangerous() && companion.getHealth() < MIN_HEALTH_FOR_RISKY_PLAN) {
            errors.add("Health too low for risky plan");
        }

        if (snapshot.nearbyHostileCount() > MAX_HOSTILE_FOR_SAFE_PLAN) {
            warnings.add("Multiple hostiles nearby: " + snapshot.nearbyHostileCount());
        }

        boolean hasOutdoorSteps = planSteps.stream().anyMatch(s ->
            s.contains("explore") || s.contains("gather") || s.contains("mine"));
        if (hasOutdoorSteps && snapshot.isStormy()) {
            warnings.add("Plan includes outdoor activities during storm");
        }

        if (hasOutdoorSteps && snapshot.isNight()) {
            warnings.add("Plan includes outdoor activities at night");
        }
    }

    private void checkTimeBudget(List<String> planSteps, List<String> warnings) {
        int estimatedTicks = planSteps.size() * 1200;
        if (estimatedTicks > DEFAULT_TIME_BUDGET_TICKS) {
            warnings.add("Plan may exceed time budget: estimated "
                + estimatedTicks + " ticks vs budget " + DEFAULT_TIME_BUDGET_TICKS);
        }
    }

    private void checkResources(CompanionEntity companion, List<String> planSteps, List<String> warnings) {
        boolean needsTools = planSteps.stream().anyMatch(s ->
            s.contains("mine") || s.contains("dig") || s.contains("chop"));
        if (needsTools && companion.getMainHandStack().isEmpty()) {
            warnings.add("Plan requires tools but companion has no main hand item");
        }

        boolean needsFood = planSteps.stream().anyMatch(s ->
            s.contains("travel") || s.contains("explore"));
        CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
        if (needsFood && snapshot != null && snapshot.isCompanionHungry()) {
            warnings.add("Plan involves travel but companion is hungry");
        }
    }

    public record ValidationResult(
        boolean valid,
        List<String> errors,
        List<String> warnings,
        String statusCode
    ) {}
}
