package com.mhanusfls.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Minimal parser for user-supplied, authorized M3U and JSON playlists.
 * It deliberately ignores DRM directives, cookies, authorization headers and
 * other credential-bearing metadata. Parsed media URIs stay in memory only.
 */
public final class PlaylistParser {
    private static final Pattern GROUP = Pattern.compile("group-title=\"([^\"]*)\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern LOGO = Pattern.compile("tvg-logo=\"([^\"]*)\"", Pattern.CASE_INSENSITIVE);

    private PlaylistParser() { }

    public static List<PlaylistEntry> parse(String source) {
        if (source == null || source.trim().isEmpty()) return Collections.emptyList();
        String trimmed = source.trim();
        if (trimmed.startsWith("[")) {
            try {
                return parseJson(new JSONArray(trimmed));
            } catch (JSONException ignored) {
                // Not a valid JSON array; try the plain M3U parser.
            }
        }
        return parseM3u(source);
    }

    static List<PlaylistEntry> parseM3u(String source) {
        List<PlaylistEntry> entries = new ArrayList<>();
        String name = "";
        String group = "";
        String logo = "";
        boolean hasMetadata = false;

        String[] lines = source.split("\\r?\\n");
        for (String raw : lines) {
            String line = raw == null ? "" : raw.trim();
            if (line.isEmpty() || line.startsWith("#EXTM3U")) continue;

            if (line.startsWith("#EXTINF")) {
                hasMetadata = true;
                group = capture(GROUP, line);
                logo = capture(LOGO, line);
                int comma = line.lastIndexOf(',');
                name = comma >= 0 ? line.substring(comma + 1).trim() : "";
                continue;
            }

            // Ignore all directive lines, including credential/DRM/header directives.
            if (line.startsWith("#")) continue;

            if (hasMetadata && isHttpUri(line) && !name.isEmpty()) {
                entries.add(new PlaylistEntry(name, group, logo, line));
            }
            name = "";
            group = "";
            logo = "";
            hasMetadata = false;
        }
        return Collections.unmodifiableList(entries);
    }

    private static List<PlaylistEntry> parseJson(JSONArray array) {
        List<PlaylistEntry> entries = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            JSONObject outer = array.optJSONObject(i);
            if (outer == null) continue;
            try {
                JSONObject channel = outer.optJSONObject("channel");
                if (channel == null) {
                    String nested = outer.optString("channel", "");
                    if (!nested.isEmpty()) channel = new JSONObject(nested);
                }
                if (channel == null || !channel.optBoolean("visible", true)) continue;

                String name = channel.optString("name", "");
                String logo = channel.optString("logo", "");
                String group = channel.optString("group", "");

                // The original catalogue can expose several link choices per channel.
                // Keep every valid HTTP(S) choice so diagnostics can identify each host.
                JSONArray linkNames = channel.optJSONArray("link_names");
                JSONArray links = channel.optJSONArray("links");
                if (links == null) {
                    String rawLinks = channel.optString("links", "");
                    if (!rawLinks.isEmpty() && rawLinks.trim().startsWith("[")) {
                        try { links = new JSONArray(rawLinks); } catch (JSONException ignored) { }
                    }
                }

                if (!name.trim().isEmpty()) {
                    String direct = channel.optString("link", channel.optString("url", ""));
                    if (links != null) {
                        for (int linkIndex = 0; linkIndex < links.length(); linkIndex++) {
                            Object candidate = links.opt(linkIndex);
                            String uri = "";
                            if (candidate instanceof String) uri = (String) candidate;
                            else if (candidate instanceof JSONObject) {
                                JSONObject link = (JSONObject) candidate;
                                uri = link.optString("link", link.optString("url", ""));
                            }
                            if (!isHttpUri(uri)) continue;
                            String label = linkNames != null && linkIndex < linkNames.length()
                                    ? linkNames.optString(linkIndex, "") : "";
                            String displayName = label.trim().isEmpty()
                                    ? (links.length() > 1 ? name + " — Lien " + (linkIndex + 1) : name)
                                    : name + " — " + label.trim();
                            entries.add(new PlaylistEntry(displayName, group, logo, uri));
                        }
                    } else {
                        String uri = direct;
                        if (uri.isEmpty()) {
                            String rawLinks = channel.optString("links", "");
                            if (isHttpUri(rawLinks)) uri = rawLinks;
                        }
                        if (isHttpUri(uri)) entries.add(new PlaylistEntry(name, group, logo, uri));
                    }
                }
            } catch (JSONException ignored) {
                // Skip malformed entries; continue parsing the remaining playlist.
            }
        }
        return Collections.unmodifiableList(entries);
    }

    private static String capture(Pattern pattern, String value) {
        Matcher matcher = pattern.matcher(value);
        return matcher.find() ? matcher.group(1).trim() : "";
    }

    private static boolean isHttpUri(String value) {
        if (value == null || value.length() > 4096) return false;
        String candidate = value.trim();
        if (candidate.isEmpty()) return false;
        for (int i = 0; i < candidate.length(); i++) {
            char ch = candidate.charAt(i);
            if (Character.isISOControl(ch) || Character.isWhitespace(ch)) return false;
        }
        try {
            URI parsed = new URI(candidate);
            String scheme = parsed.getScheme();
            return parsed.isAbsolute() && scheme != null
                    && (scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))
                    && parsed.getHost() != null && !parsed.getHost().isEmpty()
                    && parsed.getUserInfo() == null;
        } catch (URISyntaxException ignored) {
            return false;
        }
    }
}
