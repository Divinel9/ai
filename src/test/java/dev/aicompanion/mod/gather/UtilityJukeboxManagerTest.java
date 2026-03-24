package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class UtilityJukeboxManagerTest {
    @Test
    void testCreatePlaylist() {
        UtilityJukeboxManager manager = new UtilityJukeboxManager();
        List<String> playlist = manager.createPlaylist(List.of("music_disc_cat", "music_disc_13", "music_disc_pigstep"));

        assertEquals("utility:jukebox_playlist:size=3:first=music_disc_cat", manager.emitPlaylistCode(playlist));
        assertEquals("music_disc_13", manager.getNextDisc(0, playlist));
    }
}
