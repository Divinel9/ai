package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Collection;
import java.util.Map;

final class FarmReportGenerator {
    record FarmReport(Map<String, Integer> herds, int totalAnimals, int healthyCount, String status) {}
    record FarmingReport(int fields, int crops, int totalYield, int efficiency) {}

    FarmReport generate(Map<String, Integer> herds, int healthyCount) {
        Map<String, Integer> normalizedHerds = herds == null ? Map.of() : herds;
        int totalAnimals = normalizedHerds.values().stream().mapToInt(Integer::intValue).sum();
        String status = totalAnimals == 0 ? "empty" : (healthyCount >= totalAnimals ? "stable" : "watch");
        return new FarmReport(normalizedHerds, totalAnimals, Math.max(0, healthyCount), status);
    }

    String toStatusCode(FarmReport report) {
        if (report == null) {
            return "animal:farm_report:total=0:healthy=0:status=empty";
        }
        return "animal:farm_report:total=" + report.totalAnimals()
            + ":healthy=" + report.healthyCount()
            + ":status=" + report.status().toLowerCase(Locale.ROOT);
    }

    FarmingReport generateFarming(Collection<FarmingFieldManager.ManagedField> fields, int totalYield, int efficiency) {
        int fieldCount = fields == null ? 0 : fields.size();
        int cropCount = fields == null
            ? 0
            : (int) fields.stream().map(FarmingFieldManager.ManagedField::cropType).filter(crop -> crop != null && !crop.isBlank()).distinct().count();
        return new FarmingReport(fieldCount, cropCount, Math.max(0, totalYield), Math.max(0, efficiency));
    }

    String toFarmingStatusCode(FarmingReport report) {
        if (report == null) {
            return "farm:report:fields=0:crops=0:total_yield=0";
        }
        return "farm:report:fields=" + report.fields()
            + ":crops=" + report.crops()
            + ":total_yield=" + report.totalYield();
    }
}
