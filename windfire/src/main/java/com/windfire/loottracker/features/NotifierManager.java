package com.windfire.loottracker.features;

import com.windfire.loottracker.LootTrackerAddon;
import com.windfire.loottracker.config.ArmorRule;
import com.windfire.loottracker.config.LootTrackerConfig;
import net.minecraft.network.chat.Component;

import java.util.List;

public class NotifierManager {
    private static final int GOLD = 0xFFD700;

    private final EssenceMapper mapper;

    public NotifierManager(EssenceMapper mapper) {
        this.mapper = mapper;
    }

    private static LootTrackerConfig config() {
        return LootTrackerAddon.config;
    }

    public boolean isCovetedEssence(String rawName, String keyType) {
        if (!config().isKeyEnabled(keyType)) return false;
        String section = LootTrackerConfig.sectionFor(keyType);
        List<String> wanted = config().tracked_essences.getOrDefault(section, List.of());
        if (wanted.isEmpty()) return false;

        String bareName = rawName.startsWith("Essence of ") ? rawName.substring(11) : rawName;
        for (String tracked : wanted) {
            boolean anyTier = !tracked.matches(".+ [IVX]+$");
            if (anyTier) {
                String bare = bareName.toLowerCase();
                String want = tracked.toLowerCase();
                if (bare.equals(want) || bare.startsWith(want + " ")) return true;
            } else if (bareName.equalsIgnoreCase(tracked)) {
                return true;
            }
        }
        return false;
    }

    public ArmorRule matchesArmorRule(GearData gear, String keyType) {
        if (!config().isKeyEnabled(keyType)) return null;
        for (ArmorRule rule : config().tracked_armor) {
            if (!rule.isValid()) continue;
            if (!rule.type.equalsIgnoreCase(gear.itemId)) continue;
            if (!gear.soulsInRange(rule.souls_min, rule.souls_max)) continue;
            if (!gear.soulTypeMatches(rule.soul_type)) continue;
            if (!hasRequiredEnchants(gear, rule.required_enchants)) continue;
            if (!hasRequiredEssences(gear, rule.required_essences)) continue;
            return rule;
        }
        return null;
    }

    public void notifyEssence(String essenceName, String keyType, long keyCount) {
        if (!config().notificationsEnabled) return;
        dispatch("✦ " + shortKeyName(keyType) + " #" + keyCount + " → " + essenceName);
    }

    public void notifyGear(GearData gear, String keyType, long keyCount) {
        if (!config().notificationsEnabled) return;
        StringBuilder sb = new StringBuilder();
        sb.append("✦ ").append(shortKeyName(keyType)).append(" #").append(keyCount)
                .append(" → ").append(gear.displayName)
                .append(" (").append(gear.itemId).append(')');
        if (!gear.essences.isEmpty()) sb.append(" | ").append(String.join(", ", gear.essences));
        if (gear.soulCount > 0) {
            sb.append(" | +").append(gear.soulCount);
            if (!gear.soulType.isBlank()) sb.append(' ').append(gear.soulType);
        }
        dispatch(sb.toString());
    }

    private void dispatch(String message) {
        Component text = Component.literal(message).withStyle(s -> s.withBold(true).withColor(GOLD));
        if (config().notificationSound) LootTrackerAddon.tab.alert(text);
        else LootTrackerAddon.tab.post(text);
    }

    public static String shortKeyName(String keyType) {
        return switch (keyType) {
            case KeyTypes.CHAOS -> "Chaos";
            case KeyTypes.JESTER -> "Jester";
            case KeyTypes.TEMPEST -> "Tempest";
            case KeyTypes.PARADOX -> "Paradox";
            case KeyTypes.DIMENSIONAL -> "Dimensional";
            case KeyTypes.INFERNO -> "Inferno";
            case KeyTypes.ORIGIN -> "Origin";
            default -> keyType;
        };
    }

    private boolean hasRequiredEnchants(GearData gear, List<String> required) {
        if (required == null || required.isEmpty()) return true;
        for (String req : required) {
            String[] parts = req.split(":", 2);
            String name = parts[0].trim().toLowerCase().replace("_", " ");
            int level = parts.length > 1 ? parseLevel(parts[1]) : 1;
            Integer found = gear.enchants.get(name);
            if (found == null || found < level) return false;
        }
        return true;
    }

    private boolean hasRequiredEssences(GearData gear, List<String> required) {
        if (required == null || required.isEmpty()) return true;
        for (String req : required) {
            String want = mapper.normalise(req);
            boolean found = gear.essences.stream().anyMatch(e -> mapper.normalise(e).equals(want));
            if (!found) return false;
        }
        return true;
    }

    private static int parseLevel(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return 1;
        }
    }
}
