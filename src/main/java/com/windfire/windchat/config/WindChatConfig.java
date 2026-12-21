package com.windfire.windchat.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class WindChatConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("windchat.json");

    public String theme = "slate";
    public String palette = "blue";
    public String accentColor = "";
    public String backgroundColor = "";
    public boolean chatAlwaysVisible = true;
    public int chatFadeSeconds = 10;
    public String interfaceFont = "figtree";
    public int chatOpacity = 100;
    public boolean chatHeads = true;
    public boolean autoRealname = false;
    public java.util.Map<String, String> nameAliases;
    public boolean keepChatHistory = true;
    public int boxX = 2;
    public int boxBottom = 40;
    public int boxWidth = 330;
    public int boxLines = 10;
    public int chatTextSize = 100;

    public boolean notifyOnDM = true;
    public boolean notifyOnMention = true;
    public boolean notifyOnEvent = true;
    public boolean notifySound = true;
    public List<String> triggerWords = new ArrayList<>();
    public String timestampMode = "24H";
    public PingSound dmSound = new PingSound();
    public PingSound mentionSound = new PingSound();
    public PingSound eventSound = new PingSound();
    public PingSound addonSound = new PingSound();
    public String soundSource = "ui";

    public boolean tabsEnabled = true;
    public boolean showGlobalTab = true;
    public boolean showClanTab = true;
    public boolean showEventsTab = true;
    public boolean showDeathsTab = true;
    public boolean showMentionsTab = true;
    public boolean showDmsTab = true;
    public boolean filterClanFromMain = true;
    public boolean filterDeathsFromMain = true;
    public boolean filterEventsFromMain = true;
    public boolean dmTabTimeoutEnabled = false;
    public List<String> pinnedDmUsers = new ArrayList<>();

    public List<String> mutedPlayers = new ArrayList<>();
    public List<String> mutedClans = new ArrayList<>();
    public boolean filterHeartReplacement = true;
    public boolean hideWelcome = false;
    public boolean hideVotes = false;
    public boolean hideSharpen = false;
    public List<RegexFilterEntry> regexFilters = new ArrayList<>();
    public List<ColorRule> colorRules = new ArrayList<>();

    public boolean autoPostEnabled = false;
    public int autoPostIntervalMinutes = 30;
    public String autoPostMessage = "";
    public List<ChatMacro> macros = new ArrayList<>();

    public static class PingSound {
        public static final String DEFAULT_ID = "minecraft:entity.experience_orb.pickup";
        public String id = DEFAULT_ID;
        public int volume = 50;
        public int pitch = 180;

        public void reset() {
            id = DEFAULT_ID;
            volume = 50;
            pitch = 180;
        }
    }

    public static class RegexFilterEntry { public String id; public String pattern; }
    public static class ColorRule { public String keyword; public String hexColor; public String scope; }

    public static class ChatMacro {
        public String key = "";
        public String command = "";
        public int keyCode;
        public String label;
    }

    public static String oldKeyName(int code) {
        if (code == 32) return "key.keyboard.space";
        if (code >= 48 && code <= 57) return "key.keyboard." + (char) code;
        if (code >= 65 && code <= 90) return "key.keyboard." + Character.toLowerCase((char) code);
        if (code >= 290 && code <= 314) return "key.keyboard.f" + (code - 289);
        if (code >= 320 && code <= 329) return "key.keyboard.keypad." + (code - 320);
        return switch (code) {
            case 330 -> "key.keyboard.keypad.decimal";
            case 331 -> "key.keyboard.keypad.divide";
            case 332 -> "key.keyboard.keypad.multiply";
            case 333 -> "key.keyboard.keypad.subtract";
            case 334 -> "key.keyboard.keypad.add";
            case 335 -> "key.keyboard.keypad.enter";
            default -> "";
        };
    }

    public static WindChatConfig load() {
        if (Files.exists(PATH)) {
            try (Reader r = Files.newBufferedReader(PATH)) {
                WindChatConfig cfg = GSON.fromJson(r, WindChatConfig.class);
                if (cfg != null) {
                    cfg.fixNulls();
                    return cfg;
                }
            } catch (Exception e) {
                System.err.println("[WindChat] Could not read windchat.json: " + e.getMessage());
            }
        }
        WindChatConfig cfg = new WindChatConfig();
        cfg.save();
        return cfg;
    }

    public void save() {
        try (Writer w = Files.newBufferedWriter(PATH)) {
            GSON.toJson(this, w);
        } catch (Exception e) {
            System.err.println("[WindChat] Could not save windchat.json: " + e.getMessage());
        }
    }

    private static PingSound fixSound(PingSound s) {
        if (s == null) return new PingSound();
        if (s.id == null || s.id.isBlank()) s.id = PingSound.DEFAULT_ID;
        s.volume = Math.max(0, Math.min(100, s.volume));
        s.pitch = Math.max(50, Math.min(200, s.pitch));
        return s;
    }

    private void fixNulls() {
        if (theme == null) theme = "slate";
        if (palette == null) palette = "blue";
        if (accentColor == null) accentColor = "";
        if (backgroundColor == null) backgroundColor = "";
        if (interfaceFont == null) interfaceFont = "figtree";
        if (timestampMode == null) timestampMode = "24H";
        dmSound = fixSound(dmSound);
        mentionSound = fixSound(mentionSound);
        eventSound = fixSound(eventSound);
        addonSound = fixSound(addonSound);
        if (soundSource == null || soundSource.isBlank()) soundSource = "ui";
        if (triggerWords == null) triggerWords = new ArrayList<>();
        if (pinnedDmUsers == null) pinnedDmUsers = new ArrayList<>();
        if (mutedPlayers == null) mutedPlayers = new ArrayList<>();
        if (mutedClans == null) mutedClans = new ArrayList<>();
        if (regexFilters == null) regexFilters = new ArrayList<>();
        if (colorRules == null) colorRules = new ArrayList<>();
        if (macros == null) macros = new ArrayList<>();
        macros.removeIf(m -> m == null);
        for (ChatMacro m : macros) {
            if (m.command == null) m.command = "";
            if (m.key == null || m.key.isEmpty()) {
                m.key = m.keyCode > 0 ? oldKeyName(m.keyCode) : "";
            }
        }
        if (autoPostMessage == null) autoPostMessage = "";
        autoPostIntervalMinutes = Math.max(1, Math.min(60, autoPostIntervalMinutes));
        boxWidth = Math.max(160, boxWidth);
        boxLines = Math.max(3, Math.min(40, boxLines));
        if (chatTextSize <= 0) chatTextSize = 100;
        chatTextSize = Math.max(50, Math.min(150, chatTextSize));
        chatFadeSeconds = Math.max(0, Math.min(30, chatFadeSeconds));
        chatOpacity = Math.max(0, Math.min(100, chatOpacity));
    }
}
