package dev.aicompanion.mod.gather;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ResourceDemandForecaster {
    static final int FORECAST_HORIZON_TICKS = 72000;
    static final int MIN_BUFFER_AMOUNT = 8;
    static final int MAX_FORECAST_ITEMS = 32;

    record Forecast(Map<String, Integer> demands, int totalItems, String statusCode) {}
    record ProjectDemand(String projectName, Map<String, Integer> materials) {}

    Forecast forecastDemands(Map<String, Integer> currentInventory, Map<String, Double> consumptionRates) {
        try {
            if (currentInventory == null || consumptionRates == null) {
                return new Forecast(Map.of(), 0, "forecast:empty");
            }
            Map<String, Integer> demands = new LinkedHashMap<>();
            int total = 0;
            for (Map.Entry<String, Double> entry : consumptionRates.entrySet()) {
                String resource = entry.getKey();
                double rate = Math.max(0.0D, entry.getValue());
                int current = currentInventory.getOrDefault(resource, 0);
                int projected = (int) Math.ceil(rate * (FORECAST_HORIZON_TICKS / 1200.0D));
                int deficit = Math.max(0, projected + MIN_BUFFER_AMOUNT - current);
                if (deficit > 0 && demands.size() < MAX_FORECAST_ITEMS) {
                    demands.put(resource, deficit);
                    total += deficit;
                }
            }
            return new Forecast(Map.copyOf(demands), total, "forecast:ok:items=" + demands.size());
        } catch (Exception e) {
            return new Forecast(Map.of(), 0, "forecast:error:" + e.getMessage());
        }
    }

    Forecast forecastForProject(ProjectDemand project, Map<String, Integer> currentInventory) {
        try {
            if (project == null || project.materials() == null || currentInventory == null) {
                return new Forecast(Map.of(), 0, "forecast:project:empty");
            }
            Map<String, Integer> demands = new LinkedHashMap<>();
            int total = 0;
            for (Map.Entry<String, Integer> entry : project.materials().entrySet()) {
                int current = currentInventory.getOrDefault(entry.getKey(), 0);
                int deficit = Math.max(0, entry.getValue() - current);
                if (deficit > 0 && demands.size() < MAX_FORECAST_ITEMS) {
                    demands.put(entry.getKey(), deficit);
                    total += deficit;
                }
            }
            return new Forecast(Map.copyOf(demands), total, "forecast:project:items=" + demands.size());
        } catch (Exception e) {
            return new Forecast(Map.of(), 0, "forecast:project:error:" + e.getMessage());
        }
    }

    Map<String, Integer> estimateRepairNeeds(Map<String, Integer> toolDurabilities) {
        try {
            if (toolDurabilities == null || toolDurabilities.isEmpty()) {
                return Map.of();
            }
            Map<String, Integer> needs = new LinkedHashMap<>();
            for (Map.Entry<String, Integer> entry : toolDurabilities.entrySet()) {
                if (entry.getValue() < 50) {
                    String material = extractMaterial(entry.getKey());
                    needs.merge(material, 2, Integer::sum);
                }
            }
            return Map.copyOf(needs);
        } catch (Exception e) {
            return Map.of();
        }
    }

    String emitCode(Forecast forecast) {
        if (forecast == null) {
            return "forecast:none";
        }
        return forecast.statusCode();
    }

    private String extractMaterial(String toolName) {
        if (toolName == null) {
            return "iron_ingot";
        }
        if (toolName.contains("diamond")) {
            return "diamond";
        }
        if (toolName.contains("iron")) {
            return "iron_ingot";
        }
        if (toolName.contains("gold")) {
            return "gold_ingot";
        }
        return "iron_ingot";
    }
}
