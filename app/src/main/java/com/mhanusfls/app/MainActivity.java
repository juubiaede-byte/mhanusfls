package com.mhanusfls.app;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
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
        public void openVlc(String rawUrl) {
            runOnUiThread(() -> launchExternalPlayer(rawUrl));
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

    private void launchExternalPlayer(String rawUrl) {
        if (rawUrl == null || rawUrl.length() > 4096) {
            Toast.makeText(this, "Adresse invalide.", Toast.LENGTH_SHORT).show();
            return;
        }
        Uri uri = Uri.parse(rawUrl.trim());
        String scheme = uri.getScheme();
        if (uri.getHost() == null || !("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme))) {
            Toast.makeText(this, "Seules les adresses HTTP/HTTPS sont acceptées.", Toast.LENGTH_LONG).show();
            return;
        }

        Intent vlcIntent = new Intent(Intent.ACTION_VIEW);
        vlcIntent.setDataAndType(uri, "video/*");
        vlcIntent.setPackage("org.videolan.vlc");
        try {
            startActivity(vlcIntent);
        } catch (ActivityNotFoundException notInstalled) {
            Intent chooserIntent = new Intent(Intent.ACTION_VIEW);
            chooserIntent.setDataAndType(uri, "video/*");
            try {
                startActivity(Intent.createChooser(chooserIntent, "Ouvrir avec un lecteur vidéo"));
            } catch (ActivityNotFoundException noPlayer) {
                Toast.makeText(this, "Aucun lecteur vidéo compatible n'est installé.", Toast.LENGTH_LONG).show();
            }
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
}
