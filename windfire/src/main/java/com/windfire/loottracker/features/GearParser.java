package com.windfire.loottracker.features;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class GearParser {
    private static final Pattern SOUL_PATTERN = Pattern.compile("- Accumulates (\\d+) ([\\w ]+)");
    private static final Pattern ENCHANT_PATTERN = Pattern.compile("(.+?) (\\d+|[IVXLCDM]+)$");
    private static final Pattern LORE_LEVEL_PATTERN = Pattern.compile(" (I{1,3}|IV|VI{0,3}|IX|X)$", Pattern.CASE_INSENSITIVE);

    public static GearData parse(ItemStack stack) {
        String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        if ("knowledge_book".equals(itemId)) return null;

        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore == null || lore.lines().isEmpty()) return null;

        GearData data = new GearData(itemId);
        boolean hasEssenceSection = false;
        boolean inEssenceSection = false;

        for (Component line : lore.lines()) {
            String text = line.getString().trim();
            if (text.isEmpty() || text.contains("-->") || text.contains("<--")) continue;

            if (text.equals("Essence")) {
                hasEssenceSection = true;
                inEssenceSection = true;
                continue;
            }

            Matcher soul = SOUL_PATTERN.matcher(text);
            if (soul.find()) {
                try {
                    data.soulCount = Integer.parseInt(soul.group(1));
                } catch (NumberFormatException ignored) {
                }
                data.soulType = soul.group(2).trim();
                continue;
            }

            if (inEssenceSection) {
                if (!text.equals("-")) data.essences.add(text);
            } else {
                Matcher ench = ENCHANT_PATTERN.matcher(text);
                if (ench.matches()) {
                    String name = ench.group(1).trim().toLowerCase().replace("_", " ");
                    String levelText = ench.group(2);
                    int level;
                    try {
                        level = Integer.parseInt(levelText);
                    } catch (NumberFormatException e) {
                        level = fromRoman(levelText);
                    }
                    if (level > 0) data.enchants.put(name, level);
                } else {
                    data.enchants.put(text.toLowerCase().replace("_", " "), 1);
                }
            }
        }

        if (!hasEssenceSection) return null;

        Component customName = stack.get(DataComponents.CUSTOM_NAME);
        if (customName != null) data.displayName = customName.getString().trim();
        if (data.displayName.isBlank()) data.displayName = stack.getHoverName().getString();
        return data;
    }

    public static String getFullItemName(ItemStack stack) {
        Component customName = stack.get(DataComponents.CUSTOM_NAME);
        String base = customName != null ? customName.getString().trim() : stack.getHoverName().getString();

        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore != null) {
            for (Component line : lore.lines()) {
                Matcher m = LORE_LEVEL_PATTERN.matcher(line.getString());
                if (m.find()) return base + m.group(0);
            }
        }
        return base;
    }

    private static int fromRoman(String r) {
        return switch (r.toUpperCase()) {
            case "I" -> 1;
            case "II" -> 2;
            case "III" -> 3;
            case "IV" -> 4;
            case "V" -> 5;
            case "VI" -> 6;
            case "VII" -> 7;
            case "VIII" -> 8;
            case "IX" -> 9;
            case "X" -> 10;
            default -> 0;
        };
    }
}
