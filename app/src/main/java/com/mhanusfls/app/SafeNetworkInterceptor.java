package com.mhanusfls.app;

import java.io.IOException;
import android.os.SystemClock;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Optional interceptor for an OkHttpClient owned by this app.
 * Logs only host, method, coarse resource category and HTTP outcome.
 * Never logs URL paths, query parameters, headers, cookies or payloads.
 */
final class SafeNetworkInterceptor implements Interceptor {
    private final NetworkDiagnostics diagnostics;

    SafeNetworkInterceptor(NetworkDiagnostics diagnostics) {
        if (diagnostics == null) throw new IllegalArgumentException("diagnostics required");
        this.diagnostics = diagnostics;
    }

    @Override public Response intercept(Chain chain) throws IOException {
        Request request = chain.request();
        String host = request.url().host();
        String method = request.method();
        String category = NetworkTargetClassifier.classify(request.url().toString());
        long startedAt = SystemClock.elapsedRealtime();
        try {
            Response response = chain.proceed(request);
            diagnostics.networkExchange(host, method, category, "HTTP_" + response.code(),
                    SystemClock.elapsedRealtime() - startedAt);
            return response;
        } catch (IOException error) {
            diagnostics.networkExchange(host, method, category,
                    "IO_" + error.getClass().getSimpleName(),
                    SystemClock.elapsedRealtime() - startedAt);
            throw error;
        }
    }
}
