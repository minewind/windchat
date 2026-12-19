package com.windfire.loottracker.features;

import java.util.Set;

public final class KeyTypes {
    private KeyTypes() {}

    public static final String CHAOS       = "Chaos Midas Key";
    public static final String JESTER      = "Jester Key";
    public static final String TEMPEST     = "Tempest Midas Key";
    public static final String PARADOX     = "Paradox Midas Key";
    public static final String DIMENSIONAL = "Dimensional Midas Key";
    public static final String INFERNO     = "Inferno Midas Key";
    public static final String ORIGIN      = "Origin Midas Key";

    public static final Set<String> TRACKED = Set.of(
            CHAOS, JESTER, TEMPEST, PARADOX, DIMENSIONAL, INFERNO, ORIGIN
    );

    public static final java.util.List<String> ORDER = java.util.List.of(
            CHAOS, JESTER, TEMPEST, PARADOX, DIMENSIONAL, INFERNO, ORIGIN
    );

    public static final Set<String> RAW_ITEM_ONLY = Set.of(
            "Malphas Building Midas Key",
            "Demon Midas Key",
            "Wizard Midas Key",
            "Belphegor Midas Key",
            "Wild Midas Key",
            "Summoner Midas Key",
            "Blood Midas Key",
            "Abyssal Midas Key",
            "Giant Midas Key",
            "Aura Midas Key",
            "Legendary Midas Key",
            "Key of Midas"
    );

    public static boolean isKnownKey(String name) {
        return TRACKED.contains(name) || RAW_ITEM_ONLY.contains(name);
    }
}
