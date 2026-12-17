package com.mhanusfls.app;

import java.net.URI;
import java.util.Locale;

/** Classifies a request without retaining its path, query, fragment or credentials. */
final class NetworkTargetClassifier {
    private NetworkTargetClassifier() { }

    static String classify(String rawUrl) {
        if (rawUrl == null || rawUrl.length() > 8192) return "OTHER";
        try {
            URI uri = new URI(rawUrl);
            String scheme = uri.getScheme();
            if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))
                    || uri.getHost() == null || uri.getUserInfo() != null) return "OTHER";
            String path = uri.getPath() == null ? "" : uri.getPath().toLowerCase(Locale.ROOT);
            if (path.endsWith("/app.txt") || path.equals("app.txt")) return "APP_CONFIG";
            if (path.endsWith(".m3u")) return "M3U_PLAYLIST";
            if (path.endsWith(".m3u8") || path.endsWith(".mpd")) return "STREAM_MANIFEST";
            if (path.endsWith(".ts") || path.endsWith(".m4s") || path.endsWith(".cmfv")
                    || path.endsWith(".cmfa") || path.endsWith(".aac"))
                return "MEDIA_SEGMENT";
            if (path.endsWith(".mp4") || path.endsWith(".m4v") || path.endsWith(".webm"))
                return "MEDIA_FILE";
            return "OTHER_WEB_RESOURCE";
        } catch (Exception ignored) {
            return "OTHER";
        }
    }
}
