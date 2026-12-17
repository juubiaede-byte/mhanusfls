package com.mhanusfls.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.exoplayer.analytics.AnalyticsListener;
import androidx.media3.exoplayer.source.LoadEventInfo;
import androidx.media3.exoplayer.source.MediaLoadData;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.datasource.okhttp.OkHttpDataSource;
import okhttp3.OkHttpClient;
import androidx.media3.ui.PlayerView;

/**
 * Integrated Media3 player for user-provided HTTP(S) media URLs.
 * It does not discover streams, fetch credentials, or bypass access controls.
 */
@UnstableApi
public final class PlayerActivity extends Activity {
    private static final String EXTRA_MEDIA_URL = "com.mhanusfls.extra.MEDIA_URL";
    private static final int MAX_URL_LENGTH = 4096;

    private Uri mediaUri;
    private PlayerView playerView;
    private ExoPlayer player;
    private NetworkDiagnostics diagnostics;

    static Intent createIntent(Context context, String rawUrl) {
        Uri uri = validateMediaUri(rawUrl);
        if (uri == null) return null;
        return new Intent(context, PlayerActivity.class)
                .putExtra(EXTRA_MEDIA_URL, uri.toString());
    }

    private static Uri validateMediaUri(String rawUrl) {
        if (rawUrl == null) return null;
        String value = rawUrl.trim();
        if (value.isEmpty() || value.length() > MAX_URL_LENGTH) return null;
        for (int i = 0; i < value.length(); i++) {
            if (Character.isISOControl(value.charAt(i))) return null;
        }

        Uri uri = Uri.parse(value);
        String scheme = uri.getScheme();
        if (uri.getHost() == null || uri.getUserInfo() != null) return null;
        if (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme)) return null;
        return uri;
    }

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        diagnostics = new NetworkDiagnostics(this);
        mediaUri = validateMediaUri(getIntent().getStringExtra(EXTRA_MEDIA_URL));
        if (mediaUri == null) {
            Toast.makeText(this, "Adresse vidéo invalide.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        playerView = new PlayerView(this);
        playerView.setUseController(true);
        playerView.setControllerAutoShow(true);
        playerView.setControllerShowTimeoutMs(3500);
        playerView.setKeepScreenOn(true);
        playerView.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(playerView);
        enterImmersiveMode();
    }

    @Override protected void onStart() {
        super.onStart();
        if (mediaUri != null && playerView != null) initializePlayer();
    }

    private void initializePlayer() {
        if (player != null) return;

        OkHttpClient httpClient = new OkHttpClient.Builder()
                .addNetworkInterceptor(new SafeNetworkInterceptor(diagnostics))
                .build();
        OkHttpDataSource.Factory dataSourceFactory = new OkHttpDataSource.Factory(httpClient);
        DefaultMediaSourceFactory mediaSourceFactory = new DefaultMediaSourceFactory(dataSourceFactory);
        player = new ExoPlayer.Builder(this)
                .setMediaSourceFactory(mediaSourceFactory)
                .build();
        playerView.setPlayer(player);
        player.addAnalyticsListener(new AnalyticsListener() {
            @Override public void onLoadStarted(EventTime eventTime, LoadEventInfo loadEventInfo, MediaLoadData mediaLoadData) {
                diagnostics.mediaLoad(loadEventInfo.dataSpec.uri, "START", loadKind(mediaLoadData.dataType), "request");
            }
            @Override public void onLoadCompleted(EventTime eventTime, LoadEventInfo loadEventInfo, MediaLoadData mediaLoadData) {
                diagnostics.mediaLoad(loadEventInfo.dataSpec.uri, "COMPLETE", loadKind(mediaLoadData.dataType), "success");
            }
            @Override public void onLoadError(EventTime eventTime, LoadEventInfo loadEventInfo, MediaLoadData mediaLoadData, java.io.IOException error, boolean wasCanceled) {
                diagnostics.mediaLoad(loadEventInfo.dataSpec.uri, "ERROR", loadKind(mediaLoadData.dataType),
                        error == null ? "io_error" : error.getClass().getSimpleName());
            }
        });
        player.addListener(new androidx.media3.common.Player.Listener() {
            @Override public void onPlayerError(PlaybackException error) {
                Toast.makeText(PlayerActivity.this,
                        "Lecture impossible. Vérifie le lien et l'autorisation d'accès.",
                        Toast.LENGTH_LONG).show();
            }
        });

        MediaItem item = MediaItem.fromUri(mediaUri);
        player.setMediaItem(item);
        player.prepare();
        player.play();
    }

    private static String loadKind(int dataType) {
        if (dataType == C.DATA_TYPE_MANIFEST) return "MANIFEST";
        if (dataType == C.DATA_TYPE_MEDIA) return "SEGMENT";
        if (dataType == C.DATA_TYPE_DRM) return "DRM_EVENT";
        return "OTHER";
    }

    private void releasePlayer() {
        if (player != null) {
            if (playerView != null) playerView.setPlayer(null);
            player.release();
            player = null;
        }
    }

    private void enterImmersiveMode() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) enterImmersiveMode();
    }

    @Override protected void onStop() {
        releasePlayer();
        super.onStop();
    }

    @Override protected void onDestroy() {
        releasePlayer();
        super.onDestroy();
    }
}
