package com.mhanusfls.app;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

/**
 * Opens a user-provided, authorized HTTP(S) media URL in VLC when available,
 * otherwise displays Android's app chooser. This class does not discover,
 * scrape, or bypass access controls for media streams.
 */
final class ExternalPlayer {
    private static final int MAX_URL_LENGTH = 4096;
    private static final String VLC_PACKAGE = "org.videolan.vlc";

    private ExternalPlayer() { }

    static Result open(Context context, String rawUrl) {
        Uri uri = validate(rawUrl);
        if (uri == null) return Result.INVALID_URL;

        Intent vlc = new Intent(Intent.ACTION_VIEW);
        vlc.setDataAndType(uri, "video/*");
        vlc.setPackage(VLC_PACKAGE);
        try {
            context.startActivity(vlc);
            return Result.OPENED_VLC;
        } catch (ActivityNotFoundException missingVlc) {
            Intent generic = new Intent(Intent.ACTION_VIEW);
            generic.setDataAndType(uri, "video/*");
            try {
                context.startActivity(Intent.createChooser(generic, "Ouvrir avec un lecteur vidéo"));
                return Result.CHOOSER_SHOWN;
            } catch (ActivityNotFoundException noPlayer) {
                return Result.NO_PLAYER;
            }
        }
    }

    private static Uri validate(String rawUrl) {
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

    enum Result {
        OPENED_VLC,
        CHOOSER_SHOWN,
        INVALID_URL,
        NO_PLAYER
    }
}
