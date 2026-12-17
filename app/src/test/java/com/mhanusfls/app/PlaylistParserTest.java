package com.mhanusfls.app;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class PlaylistParserTest {
    @Test public void parsesM3uGroupsNamesAndLogos() {
        String m3u = "#EXTM3U\n"
                + "#EXTINF:-1 tvg-logo=\"https://img.example/logo.png\" group-title=\"News\",Example News\n"
                + "https://media.example/live.m3u8\n";
        List<PlaylistEntry> entries = PlaylistParser.parse(m3u);
        assertEquals(1, entries.size());
        assertEquals("Example News", entries.get(0).name);
        assertEquals("News", entries.get(0).group);
        assertEquals("https://img.example/logo.png", entries.get(0).logo);
        assertEquals("https://media.example/live.m3u8", entries.get(0).uri);
    }

    @Test public void ignoresDirectivesAndNonHttpUris() {
        String m3u = "#EXTM3U\n#EXTINF:-1,Local\nfile:///private/video.mp4\n"
                + "#EXTINF:-1,Remote\nhttps://media.example/video.m3u8\n";
        List<PlaylistEntry> entries = PlaylistParser.parse(m3u);
        assertEquals(1, entries.size());
        assertEquals("Remote", entries.get(0).name);
    }

    @Test public void parsesJsonChannelAndSkipsInvisibleEntries() {
        String json = "["
                + "{\"channel\":\"{\\\"name\\\":\\\"Visible\\\",\\\"logo\\\":\\\"https://img.example/a.png\\\",\\\"links\\\":\\\"https://media.example/a.m3u8\\\"}\"},"
                + "{\"channel\":\"{\\\"name\\\":\\\"Hidden\\\",\\\"links\\\":\\\"https://media.example/b.m3u8\\\",\\\"visible\\\":false}\"}"
                + "]";
        List<PlaylistEntry> entries = PlaylistParser.parse(json);
        assertEquals(1, entries.size());
        assertEquals("Visible", entries.get(0).name);
        assertEquals("https://media.example/a.m3u8", entries.get(0).uri);
    }

    @Test public void rejectsMalformedAndCredentialBearingUris() {
        String m3u = "#EXTM3U\n"
                + "#EXTINF:-1,Bad host\nhttps:///missing-host.m3u8\n"
                + "#EXTINF:-1,Credentials\nhttps://user:pass@media.example/live.m3u8\n"
                + "#EXTINF:-1,Whitespace\nhttps://media.example/live stream.m3u8\n"
                + "#EXTINF:-1,Good\nhttps://media.example/live.m3u8\n";
        List<PlaylistEntry> entries = PlaylistParser.parse(m3u);
        assertEquals(1, entries.size());
        assertEquals("Good", entries.get(0).name);
    }

    @Test public void invalidInputReturnsEmptyList() {
        assertTrue(PlaylistParser.parse("").isEmpty());
        assertTrue(PlaylistParser.parse(null).isEmpty());
    }
}
