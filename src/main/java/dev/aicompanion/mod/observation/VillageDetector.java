package dev.aicompanion.mod.observation;

public record VillageDetector(int villagerCount, int bedCount, int workstationCount, boolean bellPresent, boolean confirmed, String activity) {
    public VillageDetector {
        villagerCount = Math.max(0, villagerCount);
        bedCount = Math.max(0, bedCount);
        workstationCount = Math.max(0, workstationCount);
        activity = activity == null || activity.isBlank() ? "quiet" : activity;
    }

    public static VillageDetector analyze(int villagerCount, int bedCount, int workstationCount, boolean bellPresent) {
        boolean confirmed = villagerCount >= 3 && (bedCount >= 1 || bellPresent);
        String activity = villagerCount >= 8 || workstationCount >= 4 ? "busy" : (villagerCount >= 3 ? "settled" : "quiet");
        return new VillageDetector(villagerCount, bedCount, workstationCount, bellPresent, confirmed, activity);
    }

    public String summary() {
        return "confirmed=" + this.confirmed + ",villagers=" + this.villagerCount + ",beds=" + this.bedCount + ",activity=" + this.activity;
    }

    public String statusCode() {
        return "observation:village_report:confirmed=" + this.confirmed
            + ":villagers=" + this.villagerCount
            + ":beds=" + this.bedCount
            + ":workstations=" + this.workstationCount
            + ":bell=" + this.bellPresent
            + ":activity=" + this.activity;
    }
}
