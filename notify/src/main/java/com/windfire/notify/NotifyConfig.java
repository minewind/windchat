package com.windfire.notify;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.windfire.windchat.config.WindChatConfig.PingSound;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class NotifyConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("windchat-notify.json");

    public List<Rule> rules = new ArrayList<>();

    public static class Rule {
        public String id = UUID.randomUUID().toString();
        public boolean enabled = true;
        public String name = "New rule";
        public List<String> triggers = new ArrayList<>();
        public boolean regex = false;
        public List<String> mustInclude = new ArrayList<>();
        public List<String> exclude = new ArrayList<>();
        public boolean playSound = true;
        public PingSound sound = new PingSound();
        public String highlight = "Matched text";
        public String color = "#FFD24A";
        public boolean bold = false;
        public boolean italic = false;
        public boolean underline = false;
        public boolean toMentions = true;
        public boolean ignoreMine = true;
        public String reply = "";
    }

    public static NotifyConfig load() {
        if (Files.exists(PATH)) {
            try (Reader r = Files.newBufferedReader(PATH)) {
                NotifyConfig cfg = GSON.fromJson(r, NotifyConfig.class);
                if (cfg != null) {
                    cfg.fixNulls();
                    return cfg;
                }
            } catch (Exception e) {
                System.err.println("[WindChat Notify] Could not read windchat-notify.json: " + e.getMessage());
            }
        }
        NotifyConfig cfg = new NotifyConfig();
        cfg.rules.add(example());
        cfg.save();
        return cfg;
    }

    private static Rule example() {
        Rule r = new Rule();
        r.enabled = false;
        r.name = "Trade offers";
        r.triggers.add("wtb");
        r.triggers.add("wts");
        r.triggers.add("selling");
        r.sound.id = "minecraft:block.note_block.bell";
        r.sound.pitch = 100;
        r.highlight = "Matched text";
        r.color = "#55FF55";
        r.toMentions = false;
        return r;
    }

    public void save() {
        try (Writer w = Files.newBufferedWriter(PATH)) {
            GSON.toJson(this, w);
        } catch (Exception e) {
            System.err.println("[WindChat Notify] Could not save windchat-notify.json: " + e.getMessage());
        }
    }

    private void fixNulls() {
        if (rules == null) rules = new ArrayList<>();
        rules.removeIf(r -> r == null);
        for (Rule r : rules) {
            if (r.id == null || r.id.isBlank()) r.id = UUID.randomUUID().toString();
            if (r.name == null) r.name = "";
            if (r.triggers == null) r.triggers = new ArrayList<>();
            if (r.mustInclude == null) r.mustInclude = new ArrayList<>();
            if (r.exclude == null) r.exclude = new ArrayList<>();
            if (r.sound == null) r.sound = new PingSound();
            if (r.highlight == null) r.highlight = "Matched text";
            if (r.color == null) r.color = "";
            if (r.reply == null) r.reply = "";
        }
    }
}
