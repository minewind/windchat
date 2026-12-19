package com.windfire.windchat.core;

public class Tab {
    public enum Kind { MAIN, GLOBAL, CLAN, EVENTS, DEATHS, MENTIONS, ADDON, DM }

    public final Kind kind;
    public final String id;
    public final String label;
    public final int color;
    public int unread;
    public long lastActivity = System.currentTimeMillis();

    public Tab(Kind kind, String id, String label, int color) {
        this.kind = kind;
        this.id = id;
        this.label = label;
        this.color = color;
    }

    public boolean accepts(ChatMessage m) {
        if (m.tpPending()) return true;
        return switch (kind) {
            case GLOBAL -> m.channel != Channel.DM && m.channel != Channel.ADDON;
            case MAIN -> m.channel == Channel.MAIN;
            case CLAN -> m.channel == Channel.CLAN;
            case EVENTS -> m.channel == Channel.EVENTS;
            case DEATHS -> m.channel == Channel.DEATHS;
            case MENTIONS -> m.mention;
            case DM -> m.channel == Channel.DM && label.equalsIgnoreCase(m.dmPartner);
            case ADDON -> m.channel == Channel.ADDON && id.equals("addon:" + m.addonTabId);
        };
    }

    public boolean countsAsUnread(ChatMessage m) {
        return switch (kind) {
            case GLOBAL, EVENTS, DEATHS -> false;
            case MAIN -> m.channel == Channel.MAIN && m.mention;
            case MENTIONS -> m.mention;
            default -> accepts(m) && !m.tpPending();
        };
    }
}
