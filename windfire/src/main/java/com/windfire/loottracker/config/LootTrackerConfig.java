package com.windfire.loottracker.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.windfire.loottracker.features.KeyTypes;
import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class LootTrackerConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final Path CONFIG_DIR =
            FabricLoader.getInstance().getConfigDir().resolve("windfire");
    private static final Path CONFIG_FILE = CONFIG_DIR.resolve("loot_tracker.json");

    public boolean enabled = true;

    public boolean fileLogging = true;

    public boolean notificationsEnabled = true;

    public boolean notificationSound = true;

    public boolean trackChaosMidasKey      = true;
    public boolean trackJesterKey          = true;
    public boolean trackTempestMidasKey    = true;
    public boolean trackParadoxMidasKey    = true;
    public boolean trackDimensionalMidasKey = true;
    public boolean trackInfernoMidasKey    = true;
    public boolean trackOriginMidasKey     = true;

    public Map<String, List<String>> tracked_essences = new LinkedHashMap<>();

    public List<ArmorRule> tracked_armor = new ArrayList<>();

    public static LootTrackerConfig load() {
        try {
            Files.createDirectories(CONFIG_DIR);
        } catch (IOException e) {
            System.err.println("[Windfire] Could not create config dir: " + e.getMessage());
        }

        if (CONFIG_FILE.toFile().exists()) {
            try (Reader r = new FileReader(CONFIG_FILE.toFile())) {
                LootTrackerConfig cfg = GSON.fromJson(r, LootTrackerConfig.class);
                if (cfg != null) {
                    cfg.ensureDefaults();
                    return cfg;
                }
            } catch (Exception e) {
                System.err.println("[Windfire] Failed to load config: " + e.getMessage());
            }
        }

        LootTrackerConfig def = createDefault();
        def.ensureDefaults();
        def.save();
        return def;
    }

    public void save() {
        try (Writer w = new FileWriter(CONFIG_FILE.toFile())) {
            GSON.toJson(this, w);
        } catch (Exception e) {
            System.err.println("[Windfire] Failed to save config: " + e.getMessage());
        }
    }

    private static LootTrackerConfig createDefault() {
        LootTrackerConfig cfg = new LootTrackerConfig();

        cfg.tracked_essences.put("chaos", new ArrayList<>(List.of(
                "Wither III", "Slow V", "Cripple III", "Feed Blocker III",
                "Magic Disrupt III", "Life Steal II", "Lightning Strike III",
                "Backstab II", "Increased Melee Damage III",
                "Increased Lightning Damage V", "Increased Magic Damage III",
                "Arrow Damage IV", "Arrow Damage V",
                "Regeneration III", "Absorption III", "Speed IV", "Speed V",
                "Strength III", "Strength IV", "Haste II", "Anti Mage III",
                "Increased Heal Power V", "Nature Free Cast V",
                "Increased Summon Damage III"
        )));
        cfg.tracked_essences.put("tempest", new ArrayList<>(List.of(
                "Vampire Strike", "Fairy Barrier III", "Fairy Barrier IV",
                "Web Eater IV", "Gravity Resistance III", "Gravity Resistance IV",
                "Blood Walker III", "Blood Walker IV"
        )));
        cfg.tracked_essences.put("paradox", new ArrayList<>(List.of(
                "Absorption On Teleport III", "Heal On Teleport III",
                "Slow Resistance III", "Slow Resistance IV", "Slow Resistance V",
                "Weakness Resistance III", "Weakness Resistance IV",
                "Fatigue Resistance III", "Fatigue Resistance IV"
        )));
        cfg.tracked_essences.put("dimensional", new ArrayList<>(List.of(
                "Fatal Strike", "Untouchable III",
                "Heightened Senses III", "Stability Field II", "Stability Field III"
        )));
        cfg.tracked_essences.put("inferno", new ArrayList<>(List.of(
                "Death Claw Critical", "Flower Healing III", "Explosion Resistance II"
        )));

        for (String material : List.of("diamond", "netherite")) {
            for (String slot : List.of("helmet", "chestplate", "leggings", "boots",
                                       "sword", "pickaxe", "axe", "shovel", "hoe")) {
                ArmorRule rule = new ArmorRule();
                rule.type            = material + "_" + slot;
                rule.souls_min       = 3;
                rule.souls_max       = 4;
                rule.soul_type       = "any";
                rule.required_enchants = new ArrayList<>(List.of("mending"));
                rule.required_essences = new ArrayList<>();
                cfg.tracked_armor.add(rule);
            }
        }
        ArmorRule elytraRule = new ArmorRule();
        elytraRule.type             = "elytra";
        elytraRule.souls_min        = 3;
        elytraRule.souls_max        = 4;
        elytraRule.soul_type        = "any";
        elytraRule.required_enchants = new ArrayList<>(List.of("mending"));
        elytraRule.required_essences = new ArrayList<>();
        cfg.tracked_armor.add(elytraRule);

        ArmorRule leatherBoots = new ArmorRule();
        leatherBoots.type             = "leather_boots";
        leatherBoots.souls_min        = 1;
        leatherBoots.souls_max        = 4;
        leatherBoots.soul_type        = "any";
        leatherBoots.required_enchants = new ArrayList<>(List.of("depth_strider:3"));
        leatherBoots.required_essences = new ArrayList<>();
        cfg.tracked_armor.add(leatherBoots);

        return cfg;
    }

    private void ensureDefaults() {
        if (tracked_essences == null) tracked_essences = new LinkedHashMap<>();
        if (tracked_armor    == null) tracked_armor    = new ArrayList<>();
        for (String section : List.of("chaos", "tempest", "paradox", "dimensional", "inferno", "origin")) {
            tracked_essences.putIfAbsent(section, new ArrayList<>());
        }
    }

    public boolean isKeyEnabled(String keyType) {
        if (!enabled) return false;
        return switch (keyType) {
            case KeyTypes.CHAOS       -> trackChaosMidasKey;
            case KeyTypes.JESTER      -> trackJesterKey;
            case KeyTypes.TEMPEST     -> trackTempestMidasKey;
            case KeyTypes.PARADOX     -> trackParadoxMidasKey;
            case KeyTypes.DIMENSIONAL -> trackDimensionalMidasKey;
            case KeyTypes.INFERNO     -> trackInfernoMidasKey;
            case KeyTypes.ORIGIN      -> trackOriginMidasKey;
            default                   -> false;
        };
    }

    public boolean keyToggle(String keyType) {
        return switch (keyType) {
            case KeyTypes.CHAOS       -> trackChaosMidasKey;
            case KeyTypes.JESTER      -> trackJesterKey;
            case KeyTypes.TEMPEST     -> trackTempestMidasKey;
            case KeyTypes.PARADOX     -> trackParadoxMidasKey;
            case KeyTypes.DIMENSIONAL -> trackDimensionalMidasKey;
            case KeyTypes.INFERNO     -> trackInfernoMidasKey;
            case KeyTypes.ORIGIN      -> trackOriginMidasKey;
            default                   -> false;
        };
    }

    public void setKeyToggle(String keyType, boolean on) {
        switch (keyType) {
            case KeyTypes.CHAOS       -> trackChaosMidasKey = on;
            case KeyTypes.JESTER      -> trackJesterKey = on;
            case KeyTypes.TEMPEST     -> trackTempestMidasKey = on;
            case KeyTypes.PARADOX     -> trackParadoxMidasKey = on;
            case KeyTypes.DIMENSIONAL -> trackDimensionalMidasKey = on;
            case KeyTypes.INFERNO     -> trackInfernoMidasKey = on;
            case KeyTypes.ORIGIN      -> trackOriginMidasKey = on;
            default                   -> { }
        }
    }

    public static String sectionFor(String keyType) {
        return switch (keyType) {
            case KeyTypes.CHAOS       -> "chaos";
            case KeyTypes.JESTER      -> "jester";
            case KeyTypes.TEMPEST     -> "tempest";
            case KeyTypes.PARADOX     -> "paradox";
            case KeyTypes.DIMENSIONAL -> "dimensional";
            case KeyTypes.INFERNO     -> "inferno";
            case KeyTypes.ORIGIN      -> "origin";
            default                   -> keyType.toLowerCase().replace(" ", "_");
        };
    }
}
