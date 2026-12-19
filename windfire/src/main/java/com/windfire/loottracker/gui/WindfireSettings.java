package com.windfire.loottracker.gui;

import com.windfire.loottracker.LootTrackerAddon;
import com.windfire.loottracker.config.ArmorRule;
import com.windfire.loottracker.config.LootTrackerConfig;
import com.windfire.loottracker.features.EssenceMapper;
import com.windfire.loottracker.features.KeyTypes;
import com.windfire.loottracker.features.NotifierManager;
import com.windfire.windchat.api.SettingsPage;
import com.windfire.windchat.api.WindChat;

import java.util.ArrayList;
import java.util.List;

public class WindfireSettings {
    private static LootTrackerConfig cfg() {
        return LootTrackerAddon.config;
    }

    public static void build(EssenceMapper mapper, Runnable reload) {
        SettingsPage page = WindChat.addSettingsPage("Windfire");

        page.section("General")
                .toggle("Enabled", "Track key drops. Off means nothing is counted, logged or announced.",
                        () -> cfg().enabled, v -> cfg().enabled = v)
                .toggle("Notifications", "Post the drops you are watching for to the Windfire tab.",
                        () -> cfg().notificationsEnabled, v -> cfg().notificationsEnabled = v)
                .toggle("Notification sound", "Ping when one of those drops comes in.",
                        () -> cfg().notificationSound, v -> cfg().notificationSound = v);

        page.section("Keys");
        for (String key : KeyTypes.ORDER) {
            page.toggle(key, "", () -> cfg().keyToggle(key), v -> cfg().setKeyToggle(key, v));
        }

        for (String key : KeyTypes.ORDER) {
            if (KeyTypes.JESTER.equals(key)) continue;
            List<String> pool = mapper.getPoolForKey(key);
            if (pool.isEmpty()) continue;
            String section = LootTrackerConfig.sectionFor(key);
            page.foldingSection(NotifierManager.shortKeyName(key) + " essences",
                    "Type the tiers to be told about: III for one tier, III,IV,V for a few, * for any tier. Blank means ignore it.");
            for (String essence : pool) {
                page.text(essence, "", "off", () -> tiersFor(section, essence), v -> setTiers(section, essence, v));
            }
        }

        page.section("Gear")
                .list("Gear rules",
                        "Announce gear that matches a rule. Type: item soulsMin soulsMax soulType enchants, "
                                + "like netherite_chestplate 3 4 any mending or leather_boots 1 4 any depth_strider:3",
                        "item min max soul enchants", WindfireSettings::ruleLines, WindfireSettings::addRule,
                        i -> cfg().tracked_armor.remove(i));

        page.section("Stats");
        for (String key : KeyTypes.ORDER) {
            page.info(key, "", () -> LootTrackerAddon.storage.getKeyCount(key) + " opened");
        }
        page.info("Drop rates", "Type /wloot stats <key> in chat (chaos, jester, tempest, paradox, dimensional, inferno or origin).")
                .button("Reload from file", "Read Windfire's config file again after editing it by hand.",
                        "Reload", reload);
    }

    private static String tiersFor(String section, String essence) {
        List<String> tiers = new ArrayList<>();
        for (String entry : cfg().tracked_essences.getOrDefault(section, List.of())) {
            if (entry.equals(essence)) return "*";
            if (entry.startsWith(essence + " ")) tiers.add(entry.substring(essence.length()).trim());
        }
        return String.join(",", tiers);
    }

    private static void setTiers(String section, String essence, String typed) {
        List<String> list = cfg().tracked_essences.computeIfAbsent(section, k -> new ArrayList<>());
        list.removeIf(e -> e.equals(essence) || e.startsWith(essence + " "));
        String value = typed.trim();
        if (value.isEmpty()) return;
        if (value.equals("*") || value.equalsIgnoreCase("any")) {
            list.add(essence);
            return;
        }
        for (String tier : value.split(",")) {
            String t = tier.trim().toUpperCase();
            if (!t.isEmpty()) list.add(essence + " " + t);
        }
    }

    private static List<String> ruleLines() {
        List<String> lines = new ArrayList<>();
        for (ArmorRule rule : cfg().tracked_armor) {
            String line = rule.type + " " + rule.souls_min + " " + rule.souls_max + " " + rule.soul_type;
            if (!rule.required_enchants.isEmpty()) line += " " + String.join(",", rule.required_enchants);
            lines.add(line);
        }
        return lines;
    }

    private static void addRule(String typed) {
        ArmorRule rule = parseRule(typed);
        if (rule == null) {
            WindChat.notice("[Windfire] Could not read that gear rule. Example: netherite_chestplate 3 4 any mending");
            return;
        }
        cfg().tracked_armor.add(rule);
    }

    private static ArmorRule parseRule(String s) {
        if (s == null || s.isBlank()) return null;
        String[] parts = s.trim().split("\\s+", 5);
        if (parts.length < 4) return null;
        try {
            ArmorRule rule = new ArmorRule();
            rule.type = parts[0].toLowerCase();
            rule.souls_min = Integer.parseInt(parts[1]);
            rule.souls_max = Integer.parseInt(parts[2]);
            rule.soul_type = parts[3];
            if (parts.length == 5) {
                for (String ench : parts[4].split("[,\\s]+")) {
                    if (!ench.isBlank()) rule.required_enchants.add(ench.trim());
                }
            }
            return rule.isValid() ? rule : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
