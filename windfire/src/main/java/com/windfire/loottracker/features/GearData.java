package com.windfire.loottracker.features;

import java.util.*;

public class GearData {
    public final String itemId;

    public String displayName = "";

    public int soulCount = 0;

    public String soulType = "";

    public final Map<String, Integer> enchants = new LinkedHashMap<>();

    public final List<String> essences = new ArrayList<>();

    public int essenceCount() { return essences.size(); }

    public boolean hasMending() {
        return enchants.containsKey("mending");
    }

    public boolean soulsInRange(int min, int max) {
        return soulCount >= min && soulCount <= max;
    }

    public boolean soulTypeMatches(String required) {
        if (required == null || required.equalsIgnoreCase("any")) return true;
        return soulType.toLowerCase().contains(required.toLowerCase());
    }

    public GearData(String itemId) {
        this.itemId = itemId;
    }

    @Override
    public String toString() {
        return displayName + " (" + itemId + ")"
                + " | souls=" + soulCount + " " + soulType
                + " | essences=" + essences
                + " | enchants=" + enchants.keySet();
    }
}
