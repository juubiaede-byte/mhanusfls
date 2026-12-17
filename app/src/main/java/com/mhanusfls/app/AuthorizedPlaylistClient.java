package com.mhanusfls.app;

import android.net.Uri;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Loads only a playlist URL explicitly supplied by the user.
 * It never discovers endpoints or extracts credentials from another app.
 */
final class AuthorizedPlaylistClient {
    interface ResultCallback {
        void onResult(List<PlaylistEntry> entries, String error);
    }

    private static final int MAX_PLAYLIST_BYTES = 2 * 1024 * 1024;
    private final OkHttpClient client;

    AuthorizedPlaylistClient(NetworkDiagnostics diagnostics) {
        client = new OkHttpClient.Builder()
                .addNetworkInterceptor(new SafeNetworkInterceptor(diagnostics))
                .build();
    }

    void load(String rawUrl, ResultCallback callback) {
        String safeUrl = validate(rawUrl);
        if (safeUrl == null) {
            callback.onResult(java.util.Collections.emptyList(), "Adresse de playlist HTTP/HTTPS invalide.");
            return;
        }
        Request request = new Request.Builder().url(safeUrl).get().build();
        client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, java.io.IOException error) {
                callback.onResult(java.util.Collections.emptyList(), "Échec réseau : " + error.getClass().getSimpleName());
            }

            @Override public void onResponse(Call call, Response response) {
                try (Response closeable = response) {
                    if (!closeable.isSuccessful()) {
                        callback.onResult(java.util.Collections.emptyList(), "Réponse HTTP " + closeable.code());
                        return;
                    }
                    if (closeable.body() == null) {
                        callback.onResult(java.util.Collections.emptyList(), "Réponse vide.");
                        return;
                    }
                    long length = closeable.body().contentLength();
                    if (length > MAX_PLAYLIST_BYTES) {
                        callback.onResult(java.util.Collections.emptyList(), "Playlist trop volumineuse (limite 2 Mo).");
                        return;
                    }
                    String content = readLimited(closeable.body().byteStream());
                    List<PlaylistEntry> entries = PlaylistParser.parse(content);
                    if (entries.isEmpty()) {
                        callback.onResult(entries, "Aucune chaîne HTTP/HTTPS reconnue dans cette playlist.");
                    } else {
                        callback.onResult(entries, null);
                    }
                } catch (Exception error) {
                    callback.onResult(java.util.Collections.emptyList(), "Playlist illisible : " + error.getClass().getSimpleName());
                }
            }
        });
    }

    void close() {
        client.dispatcher().cancelAll();
        client.connectionPool().evictAll();
    }

    private static String readLimited(InputStream input) throws java.io.IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int count;
        int total = 0;
        while ((count = input.read(buffer)) != -1) {
            total += count;
            if (total > MAX_PLAYLIST_BYTES) throw new java.io.IOException("playlist_limit");
            output.write(buffer, 0, count);
        }
        return new String(output.toByteArray(), StandardCharsets.UTF_8);
    }

    private static String validate(String rawUrl) {
        if (rawUrl == null || rawUrl.trim().isEmpty() || rawUrl.length() > 4096) return null;
        try {
            URI uri = new URI(rawUrl.trim());
            String scheme = uri.getScheme();
            if (!uri.isAbsolute() || uri.getHost() == null || uri.getHost().isEmpty()
                    || uri.getUserInfo() != null
                    || !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) return null;
            return uri.toASCIIString();
        } catch (Exception ignored) {
            return null;
        }
    }
}
