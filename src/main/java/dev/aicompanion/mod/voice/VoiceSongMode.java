package dev.aicompanion.mod.voice;

public final class VoiceSongMode {
    public SongPlan apply(String text, boolean jukeboxNearby, boolean cheerful) {
        String style = jukeboxNearby ? "jukebox_sync" : cheerful ? "hum" : "soft";
        String formatted = (text == null ? "" : text.trim()) + "|voice:mode=song|voice:style=" + style;
        return new SongPlan(formatted, style);
    }

    public record SongPlan(String text, String style) {
    }
}
