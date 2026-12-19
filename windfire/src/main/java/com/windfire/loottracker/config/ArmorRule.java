package com.windfire.loottracker.config;

import java.util.ArrayList;
import java.util.List;

public class ArmorRule {
    public String type = "";

    public int souls_min = 1;

    public int souls_max = 4;

    public String soul_type = "any";

    public List<String> required_enchants = new ArrayList<>();

    public List<String> required_essences = new ArrayList<>();

    public boolean isValid() {
        return type != null && !type.isBlank()
                && souls_min >= 1 && souls_max <= 4
                && souls_min <= souls_max;
    }

    public String summary() {
        StringBuilder sb = new StringBuilder(type);
        sb.append(" souls ").append(souls_min).append('–').append(souls_max);
        if (!"any".equalsIgnoreCase(soul_type)) sb.append(" (").append(soul_type).append(')');
        if (!required_enchants.isEmpty()) sb.append(" | enchants: ").append(required_enchants);
        if (!required_essences.isEmpty()) sb.append(" | essences: ").append(required_essences);
        return sb.toString();
    }
}
