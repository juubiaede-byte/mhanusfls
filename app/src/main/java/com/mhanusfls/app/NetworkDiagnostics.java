package com.mhanusfls.app;

import android.content.Context;
import android.net.Uri;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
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
    NetworkDiagnostics(Context context) { file = new File(context.getFilesDir(), FILE_NAME); }

    /** Records native Media3 loads without storing media paths, query strings or headers. */
    synchronized void mediaLoad(Uri uri, String phase, String kind, String detail) {
        if (uri == null) return;
        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (host == null || host.isEmpty()
                || !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))) return;
        append("MEDIA3_" + clean(phase) + "_" + clean(kind), host, "MEDIA", safeError(detail));
    }

    synchronized void networkExchange(String host, String method, String category, String outcome, long durationMs) {
        if (host == null || host.isEmpty()) return;
        append("NATIVE_" + clean(category), host, method,
                clean(outcome) + " duration_ms=" + Math.max(0L, durationMs));
    }

    synchronized void request(WebResourceRequest request) {
        Uri uri = request.getUrl();
        String scheme = uri == null ? "" : String.valueOf(uri.getScheme());
        String host = uri == null ? "" : String.valueOf(uri.getHost());
        if (("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)) && !host.isEmpty()) {
            String category = NetworkTargetClassifier.classify(uri.toString());
            append(category + "_REQUEST", host, request.getMethod(),
                    request.isForMainFrame() ? "MAIN_FRAME" : "SUBRESOURCE");
        }
    }
    synchronized void httpError(WebResourceRequest request, WebResourceResponse response) {
        Uri uri = request.getUrl();
        String host = uri == null ? "" : String.valueOf(uri.getHost());
        if (!host.isEmpty()) {
            String category = NetworkTargetClassifier.classify(uri.toString());
            append(category + "_HTTP_ERROR", host, request.getMethod(),
                    Integer.toString(response.getStatusCode()));
        }
    }
    synchronized void networkError(WebResourceRequest request, String errorType) {
        Uri uri = request.getUrl();
        String host = uri == null ? "" : String.valueOf(uri.getHost());
        if (!host.isEmpty()) {
            String category = NetworkTargetClassifier.classify(uri.toString());
            append(category + "_NETWORK_ERROR", host, request.getMethod(), safeError(errorType));
        }
    }
    synchronized String read() {
        if (!file.exists()) return "Aucun diagnostic enregistré.\n";
        try (FileInputStream in = new FileInputStream(file); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096]; int count;
            while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (Exception e) { return "Impossible de lire le journal.\n"; }
    }
    synchronized File exportFile() {
        if (!file.exists()) append("INFO", "local", "EXPORT", "Journal créé");
        return file;
    }
    synchronized void clear() { if (file.exists()) file.delete(); }
    private void append(String type, String host, String method, String detail) {
        try {
            if (file.exists() && file.length() > MAX_BYTES) {
                File old = new File(file.getParentFile(), FILE_NAME + ".1");
                if (old.exists()) old.delete();
                file.renameTo(old);
            }
            String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
            String line = time + " | " + clean(type) + " | " + clean(host) + " | " + clean(method) + " | " + clean(detail) + "\n";
            try (FileOutputStream out = new FileOutputStream(file, true)) { out.write(line.getBytes(StandardCharsets.UTF_8)); }
        } catch (Exception ignored) { }
    }
    private static String clean(String value) { return value == null ? "-" : value.replaceAll("[^A-Za-z0-9._:/ -]", "_"); }
    private static String safeError(String value) { return value == null ? "unknown" : value.replaceAll("[^A-Za-z0-9 _-]", "_"); }
}
