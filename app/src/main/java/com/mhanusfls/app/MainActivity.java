package com.mhanusfls.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceError;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.List;

public class MainActivity extends Activity {
    private WebView webView;
    private NetworkDiagnostics diagnostics;
    private AuthorizedPlaylistClient playlistClient;

    private final class PlayerBridge {
        @JavascriptInterface public void openPlayer(String rawUrl) {
            runOnUiThread(() -> {
                Intent intent = PlayerActivity.createIntent(MainActivity.this, rawUrl);
                if (intent == null) {
                    Toast.makeText(MainActivity.this, "Adresse HTTP/HTTPS invalide.", Toast.LENGTH_LONG).show();
                    return;
                }
                startActivity(intent);
            });
        }
        @JavascriptInterface public void openVlc(String rawUrl) {
            runOnUiThread(() -> {
                ExternalPlayer.Result result = ExternalPlayer.open(MainActivity.this, rawUrl);
                if (result == ExternalPlayer.Result.INVALID_URL)
                    Toast.makeText(MainActivity.this, "Adresse HTTP/HTTPS invalide.", Toast.LENGTH_LONG).show();
                else if (result == ExternalPlayer.Result.NO_PLAYER)
                    Toast.makeText(MainActivity.this, "Aucun lecteur vidéo compatible n'est installé.", Toast.LENGTH_LONG).show();
            });
        }
        @JavascriptInterface public void loadPlaylist(String rawUrl) {
            playlistClient.load(rawUrl, (entries, error) -> runOnUiThread(() -> {
                if (webView == null) return;
                JSONArray result = new JSONArray();
                try {
                    for (PlaylistEntry entry : entries) {
                        JSONObject item = new JSONObject();
                        item.put("name", entry.name);
                        item.put("group", entry.group);
                        item.put("logo", entry.logo);
                        item.put("url", entry.uri);
                        result.put(item);
                    }
                } catch (Exception ignored) { }
                String errorValue = error == null ? "null" : JSONObject.quote(error);
                webView.evaluateJavascript("window.onPlaylistResult(" + result.toString() + "," + errorValue + ")", null);
            }));
        }
        @JavascriptInterface public String diagnosticsText() { return diagnostics.read(); }
        @JavascriptInterface public void clearDiagnostics() {
            diagnostics.clear();
            runOnUiThread(() -> Toast.makeText(MainActivity.this, "Journal effacé.", Toast.LENGTH_SHORT).show());
        }
        @JavascriptInterface public void exportDiagnostics() {
            runOnUiThread(() -> {
                try {
                    Uri uri = FileProvider.getUriForFile(MainActivity.this, getPackageName() + ".fileprovider", diagnostics.exportFile());
                    Intent share = new Intent(Intent.ACTION_SEND);
                    share.setType("text/plain");
                    share.putExtra(Intent.EXTRA_STREAM, uri);
                    share.putExtra(Intent.EXTRA_SUBJECT, "Diagnostic réseau mhanusfls");
                    share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(share, "Exporter le diagnostic"));
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "Export impossible.", Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        diagnostics = new NetworkDiagnostics(this);
        playlistClient = new AuthorizedPlaylistClient(diagnostics);
        webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                diagnostics.request(request);
                return super.shouldInterceptRequest(view, request);
            }
            @Override public void onReceivedHttpError(WebView view, WebResourceRequest request, WebResourceResponse response) {
                diagnostics.httpError(request, response);
                super.onReceivedHttpError(view, request, response);
            }
            @Override public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                diagnostics.networkError(request, error == null ? "unknown" : error.getDescription().toString());
                super.onReceivedError(view, request, error);
            }
        });
        webView.setWebChromeClient(new WebChromeClient());
        webView.addJavascriptInterface(new PlayerBridge(), "MhanusPlayer");
        setContentView(webView);
        if (savedInstanceState == null) webView.loadUrl("file:///android_asset/index.html");
        else webView.restoreState(savedInstanceState);
    }
    @Override protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) webView.saveState(outState);
    }
    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack(); else super.onBackPressed();
    }
    @Override protected void onDestroy() {
        if (playlistClient != null) playlistClient.close();
        if (webView != null) {
            webView.removeJavascriptInterface("MhanusPlayer");
            webView.destroy(); webView = null;
        }
        super.onDestroy();
    }
}
