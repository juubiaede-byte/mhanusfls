package com.mhanusfls.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

public class MainActivity extends Activity {
    private WebView webView;

    private final class PlayerBridge {
        @JavascriptInterface
        public void openPlayer(String rawUrl) {
            runOnUiThread(() -> {
                Intent intent = PlayerActivity.createIntent(MainActivity.this, rawUrl);
                if (intent == null) {
                    Toast.makeText(MainActivity.this,
                            "Adresse HTTP/HTTPS invalide.", Toast.LENGTH_LONG).show();
                    return;
                }
                startActivity(intent);
            });
        }

        @JavascriptInterface
        public void openVlc(String rawUrl) {
            runOnUiThread(() -> {
                ExternalPlayer.Result result = ExternalPlayer.open(MainActivity.this, rawUrl);
                if (result == ExternalPlayer.Result.INVALID_URL) {
                    Toast.makeText(MainActivity.this, "Adresse HTTP/HTTPS invalide.", Toast.LENGTH_LONG).show();
                } else if (result == ExternalPlayer.Result.NO_PLAYER) {
                    Toast.makeText(MainActivity.this, "Aucun lecteur vidéo compatible n'est installé.", Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());
        webView.addJavascriptInterface(new PlayerBridge(), "MhanusPlayer");
        setContentView(webView);
        if (savedInstanceState == null) {
            webView.loadUrl("file:///android_asset/index.html");
        } else {
            webView.restoreState(savedInstanceState);
        }
    }

    @Override protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) webView.saveState(outState);
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (webView != null) {
            webView.removeJavascriptInterface("MhanusPlayer");
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
