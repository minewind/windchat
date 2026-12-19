package com.windfire.windchat.mc;

import com.windfire.windchat.WindChatClient;
import com.windfire.windchat.core.ChatMessage;
import com.windfire.windchat.core.Tabs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Nicknames {
    private static final Pattern REPLY = Pattern.compile("^Real name of (\\S+) is ([A-Za-z0-9_]{3,16})\\.?$");
    private static final long GAP_MS = 3000;
    private static final long REPLY_WAIT_MS = 5000;

    private static final Set<String> asked = new HashSet<>();
    private static final Deque<String> queue = new ArrayDeque<>();
    private static final Map<String, Long> waiting = new HashMap<>();
    private static long lastSent;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("windchat-nicknames.json");
    private static Map<String, String> known = new LinkedHashMap<>();

    public static void load() {
        known = new LinkedHashMap<>();
        if (Files.exists(PATH)) {
            try (Reader r = Files.newBufferedReader(PATH)) {
                Map<String, String> read = GSON.fromJson(r, new TypeToken<LinkedHashMap<String, String>>() { }.getType());
                if (read != null) known.putAll(read);
            } catch (Exception e) {
                System.err.println("[WindChat] Could not read windchat-nicknames.json: " + e.getMessage());
            }
        }
        Map<String, String> old = WindChatClient.config.nameAliases;
        if (old != null) {
            old.forEach((nick, ign) -> {
                if (realName(nick) == null) known.put(nick, ign);
            });
            WindChatClient.config.nameAliases = null;
            WindChatClient.config.save();
            save();
        }
    }

    private static void save() {
        try (Writer w = Files.newBufferedWriter(PATH)) {
            GSON.toJson(known, w);
        } catch (Exception e) {
            System.err.println("[WindChat] Could not save windchat-nicknames.json: " + e.getMessage());
        }
    }

    public static String realName(String nick) {
        for (Map.Entry<String, String> e : known.entrySet()) {
            if (e.getKey().equalsIgnoreCase(nick)) return e.getValue();
        }
        return null;
    }

    public static boolean onLine(String plain) {
        Matcher m = REPLY.matcher(plain);
        if (!m.matches()) return false;
        String nick = m.group(1).replaceAll("[^A-Za-z0-9_]", "");
        String ign = m.group(2);
        if (nick.isEmpty()) return false;
        learn(nick, ign);
        Long until = waiting.remove(nick.toLowerCase());
        return until != null && until >= System.currentTimeMillis();
    }

    public static void learn(String nick, String ign) {
        known.entrySet().removeIf(e -> e.getKey().equalsIgnoreCase(nick) || e.getValue().equalsIgnoreCase(ign));
        if (!nick.equalsIgnoreCase(ign)) known.put(nick, ign);
        save();

        var connection = Game.mc().getConnection();
        if (connection == null) return;
        PlayerInfo info = connection.getPlayerInfoIgnoreCase(ign);
        if (info == null) return;
        for (ChatMessage msg : Tabs.messages) {
            if (msg.sender == null && nick.equalsIgnoreCase(msg.senderGuess)) {
                msg.sender = info;
                msg.linesKey = -1;
            }
        }
        Tabs.version++;
    }

    public static void consider(ChatMessage msg) {
        if (!WindChatClient.config.autoRealname || msg.sender != null || msg.senderGuess == null) return;
        String key = msg.senderGuess.toLowerCase();
        if (key.equalsIgnoreCase(Game.playerName())) return;
        if (asked.add(key)) queue.add(msg.senderGuess);
    }

    public static void tick(Minecraft mc) {
        if (mc.player == null) {
            queue.clear();
            asked.clear();
            return;
        }
        long now = System.currentTimeMillis();
        if (queue.isEmpty() || now - lastSent < GAP_MS) return;
        String nick = queue.poll();
        waiting.put(nick.toLowerCase(), now + REPLY_WAIT_MS);
        lastSent = now;
        Game.send("/realname " + nick);
    }
}
