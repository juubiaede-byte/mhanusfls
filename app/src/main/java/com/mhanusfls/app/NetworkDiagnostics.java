package com.mhanusfls.app;

import android.content.Context;
import android.net.Uri;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Local, privacy-filtered diagnostics. Never stores paths, query strings, headers or bodies. */
final class NetworkDiagnostics {
    private static final String FILE_NAME = "network_diagnostics.log";
    private static final long MAX_BYTES = 512 * 1024L;
    private final File file;

    NetworkDiagnostics(Context context) {
        file = new File(context.getFilesDir(), FILE_NAME);
    }

    synchronized void request(WebResourceRequest request) {
        Uri uri = request.getUrl();
        String scheme = uri == null ? "" : String.valueOf(uri.getScheme());
        String host = uri == null ? "" : String.valueOf(uri.getHost());
        if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) return;
        if (host.isEmpty()) return;
        append("REQUEST", host, request.getMethod(), "-");
    }

    synchronized void httpError(WebResourceRequest request, WebResourceResponse response) {
        Uri uri = request.getUrl();
        String host = uri == null ? "" : String.valueOf(uri.getHost());
        if (!host.isEmpty()) append("HTTP_ERROR", host, request.getMethod(),
                Integer.toString(response.getStatusCode()));
    }

    synchronized void networkError(WebResourceRequest request, String errorType) {
        Uri uri = request.getUrl();
        String host = uri == null ? "" : String.valueOf(uri.getHost());
        if (!host.isEmpty()) append("NETWORK_ERROR", host, request.getMethod(),
                safeError(errorType));
    }

    synchronized String read() {
        try {
            if (!file.exists()) return "Aucun diagnostic enregistré.\n";
            byte[] bytes = java.nio.file.Files.readAllBytes(file.toPath());
            return new String(bytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "Impossible de lire le journal.\n";
        }
    }

    synchronized File exportFile() {
        if (!file.exists()) append("INFO", "local", "EXPORT", "Journal créé");
        return file;
    }

    synchronized void clear() {
        if (file.exists()) file.delete();
    }

    private void append(String type, String host, String method, String detail) {
        try {
            if (file.exists() && file.length() > MAX_BYTES) {
                File old = new File(file.getParentFile(), FILE_NAME + ".1");
                if (old.exists()) old.delete();
                file.renameTo(old);
            }
            String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                    .format(new Date());
            String line = time + " | " + clean(type) + " | " + clean(host) + " | "
                    + clean(method) + " | " + clean(detail) + "\n";
            try (FileOutputStream out = new FileOutputStream(file, true)) {
                out.write(line.getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception ignored) { }
    }

    private static String clean(String value) {
        if (value == null) return "-";
        return value.replaceAll("[^A-Za-z0-9._:/ -]", "_");
    }

    private static String safeError(String value) {
        if (value == null) return "unknown";
        return value.replaceAll("[^A-Za-z0-9 _-]", "_");
    }
}
