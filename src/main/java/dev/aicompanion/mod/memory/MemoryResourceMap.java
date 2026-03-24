package dev.aicompanion.mod.memory;

public final class MemoryResourceMap {
    public ResourceReport build(MemorySystem memorySystem) {
        if (memorySystem == null) {
            return new ResourceReport("none", "none", "none", "memory:resource_map:diamond=none:iron=none:coal=none");
        }
        String diamond = normalize(memorySystem.recommendResourceLocation("diamond"));
        String iron = normalize(memorySystem.recommendResourceLocation("iron"));
        String coal = normalize(memorySystem.recommendResourceLocation("coal"));
        String statusCode = "memory:resource_map:diamond=" + diamond
            + ":iron=" + iron
            + ":coal=" + coal;
        return new ResourceReport(diamond, iron, coal, statusCode);
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "none";
        }
        return value.replace(':', '_');
    }

    public record ResourceReport(String diamond, String iron, String coal, String statusCode) {
        public ResourceReport {
            diamond = diamond == null || diamond.isBlank() ? "none" : diamond;
            iron = iron == null || iron.isBlank() ? "none" : iron;
            coal = coal == null || coal.isBlank() ? "none" : coal;
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:resource_map:diamond=none:iron=none:coal=none"
                : statusCode;
        }
    }
}
