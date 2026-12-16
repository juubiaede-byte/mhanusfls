package com.mhanusfls.app;

/** Safe, in-memory representation of a playlist item. Never write its URI to diagnostics. */
public final class PlaylistEntry {
    public final String name;
    public final String group;
    public final String logo;
    public final String uri;

    public PlaylistEntry(String name, String group, String logo, String uri) {
        this.name = clean(name);
        this.group = clean(group);
        this.logo = clean(logo);
        this.uri = clean(uri);
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
