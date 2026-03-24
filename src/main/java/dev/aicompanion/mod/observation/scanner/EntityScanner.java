package dev.aicompanion.mod.observation.scanner;

import java.util.List;

public record EntityScanner(int entities, int hostiles, int passives, String dominantType) {
    public static EntityScanner scan(List<String> entityIds) {
        List<String> safe = entityIds == null ? List.of() : List.copyOf(entityIds);
        int hostiles = ScannerSurfaceSupport.count(safe, "zombie", "skeleton", "creeper", "spider", "pillager", "witch", "enderman");
        int total = safe.size();
        return new EntityScanner(total, hostiles, Math.max(0, total - hostiles), ScannerSurfaceSupport.dominant(safe));
    }

    public String statusCode() {
        return "observation:scanner:entity:entities=" + this.entities + ":hostiles=" + this.hostiles + ":passives=" + this.passives + ":dominant=" + this.dominantType;
    }

    public String summary() {
        return "entities=" + this.entities + ",hostiles=" + this.hostiles + ",dominant=" + this.dominantType;
    }
}
