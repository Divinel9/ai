package dev.aicompanion.mod.observation;

import java.util.List;

public record WoodlandMansionAnalyzer(boolean detected, int darkOakCount, int illagerSigns, int roomSignals) {
    public static WoodlandMansionAnalyzer analyze(List<String> blockIds) {
        List<String> safeBlocks = blockIds == null ? List.of() : List.copyOf(blockIds);
        int darkOak = ObservationRound2Support.countMatches(safeBlocks, "dark_oak", "birch");
        int illagers = ObservationRound2Support.countMatches(safeBlocks, "vindicator", "evoker");
        int rooms = ObservationRound2Support.countMatches(safeBlocks, "carpet", "bookshelf", "chest");
        return new WoodlandMansionAnalyzer(darkOak >= 10, darkOak, illagers, rooms);
    }

    public String statusCode() {
        return "observation:woodland_mansion:detected=" + this.detected + ":dark_oak=" + this.darkOakCount + ":illager_signs=" + this.illagerSigns + ":room_signals=" + this.roomSignals;
    }

    public String summary() {
        return "detected=" + this.detected + ",dark_oak=" + this.darkOakCount + ",illagers=" + this.illagerSigns;
    }
}
