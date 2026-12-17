package com.mhanusfls.app;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class NetworkTargetClassifierTest {
    @Test public void distinguishesStreamManifestsFromPlaylistsAndConfig() {
        assertEquals("STREAM_MANIFEST", NetworkTargetClassifier.classify("https://cdn.example/live/index.m3u8?token=secret"));
        assertEquals("STREAM_MANIFEST", NetworkTargetClassifier.classify("https://cdn.example/channel/manifest.mpd"));
        assertEquals("M3U_PLAYLIST", NetworkTargetClassifier.classify("https://lists.example/sports.m3u"));
        assertEquals("APP_CONFIG", NetworkTargetClassifier.classify("https://config.example/app.txt?version=2"));
    }

    @Test public void identifiesMediaSegmentsAndFiles() {
        assertEquals("MEDIA_SEGMENT", NetworkTargetClassifier.classify("https://cdn.example/seg-001.ts"));
        assertEquals("MEDIA_SEGMENT", NetworkTargetClassifier.classify("https://cdn.example/chunk.m4s"));
        assertEquals("MEDIA_FILE", NetworkTargetClassifier.classify("https://cdn.example/movie.mp4"));
    }

    @Test public void rejectsNonHttpAndCredentialUrls() {
        assertEquals("OTHER", NetworkTargetClassifier.classify("file:///storage/video.mp4"));
        assertEquals("OTHER", NetworkTargetClassifier.classify("https://user:pass@cdn.example/live.m3u8"));
    }
}
