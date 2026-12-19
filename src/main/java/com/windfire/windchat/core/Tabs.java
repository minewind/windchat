package com.windfire.windchat.core;

import com.windfire.windchat.WindChatClient;
import com.windfire.windchat.config.WindChatConfig;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Tabs {
    private static final int MAX_MESSAGES = 4000;
    private static final long DM_TIMEOUT_MS = 150_000L;

    public static final List<ChatMessage> messages = new ArrayList<>();
    public static int version = 0;

    private static final Map<String, Tab> fixed = new LinkedHashMap<>();
    private static final Map<String, Tab> addonTabs = new LinkedHashMap<>();
    private static final Map<String, Tab> dmTabs = new LinkedHashMap<>();
    private static Tab active;

    static {
        add(new Tab(Tab.Kind.MAIN, "main", "Main", 0));
        add(new Tab(Tab.Kind.GLOBAL, "global", "Global", 0));
        add(new Tab(Tab.Kind.CLAN, "clan", "Clan", 0));
        add(new Tab(Tab.Kind.EVENTS, "events", "Events", 0));
        add(new Tab(Tab.Kind.DEATHS, "deaths", "Deaths", 0));
        add(new Tab(Tab.Kind.MENTIONS, "mentions", "Mentions", 0));
        active = fixed.get("main");
    }

    private static void add(Tab t) {
        fixed.put(t.id, t);
    }

    public static List<Tab> visible() {
        WindChatConfig cfg = WindChatClient.config;
        List<Tab> out = new ArrayList<>();
        out.add(fixed.get("main"));
        if (cfg.tabsEnabled) {
            if (cfg.showGlobalTab) out.add(fixed.get("global"));
            if (cfg.showClanTab) out.add(fixed.get("clan"));
            if (cfg.showEventsTab) out.add(fixed.get("events"));
            if (cfg.showDeathsTab) out.add(fixed.get("deaths"));
            if (cfg.showMentionsTab) out.add(fixed.get("mentions"));
        }
        out.addAll(addonTabs.values());
        if (cfg.showDmsTab) {
            long now = System.currentTimeMillis();
            for (Tab dm : dmTabs.values()) {
                boolean timedOut = cfg.dmTabTimeoutEnabled && !isPinned(dm.label)
                        && dm != active && now - dm.lastActivity > DM_TIMEOUT_MS;
                if (!timedOut) out.add(dm);
            }
        }
        return out;
    }

    public static Tab active() {
        if (!visible().contains(active)) active = fixed.get("main");
        return active;
    }

    public static void switchTo(Tab tab) {
        active = tab;
        tab.unread = 0;
        tab.lastActivity = System.currentTimeMillis();
        version++;
    }

    public static Tab openDm(String name) {
        Tab tab = dmTabs.get(name.toLowerCase());
        if (tab == null) {
            tab = new Tab(Tab.Kind.DM, "dm:" + name.toLowerCase(), name, 0);
            dmTabs.put(name.toLowerCase(), tab);
            version++;
        }
        tab.lastActivity = System.currentTimeMillis();
        return tab;
    }

    public static void closeDm(Tab tab) {
        if (tab.kind != Tab.Kind.DM || isPinned(tab.label)) return;
        dmTabs.remove(tab.label.toLowerCase());
        if (active == tab) active = fixed.get("main");
        version++;
    }

    public static boolean isPinned(String name) {
        for (String p : WindChatClient.config.pinnedDmUsers) {
            if (p.equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    public static void openPinnedDms() {
        for (String name : WindChatClient.config.pinnedDmUsers) openDm(name);
    }

    public static Tab addAddonTab(String id, String label, int color) {
        Tab tab = new Tab(Tab.Kind.ADDON, "addon:" + id, label, color);
        addonTabs.put(id, tab);
        version++;
        return tab;
    }

    public static void addMessage(ChatMessage m) {
        messages.add(m);
        if (messages.size() > MAX_MESSAGES) messages.subList(0, MAX_MESSAGES / 10).clear();

        if (m.channel == Channel.DM && m.dmPartner != null) openDm(m.dmPartner);

        Tab current = active();
        for (Tab tab : visible()) {
            if (tab != current && tab.countsAsUnread(m)) tab.unread++;
        }
        version++;
    }

    public static void clear() {
        messages.clear();
        for (Tab t : fixed.values()) t.unread = 0;
        for (Tab t : addonTabs.values()) t.unread = 0;
        dmTabs.clear();
        active = fixed.get("main");
        openPinnedDms();
        version++;
    }
}
