package com.windfire.windchat.mc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Game {
    public static Minecraft mc() {
        return Minecraft.getInstance();
    }

    public static Font font() {
        return mc().font;
    }

    public static String playerName() {
        return mc().getUser().getName();
    }

    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{3,16}");

    public static PlayerInfo findSender(String plain) {
        ClientPacketListener connection = mc().getConnection();
        if (connection == null) return null;
        return findSender(plain, connection::getPlayerInfoIgnoreCase, () -> nicknames(connection));
    }

    public static PlayerInfo findSender(String plain, java.util.function.Function<String, PlayerInfo> byIgn,
                                        java.util.function.Supplier<Map<String, PlayerInfo>> byNickname) {
        List<String> names = namesBeforeColon(plain);
        Map<String, PlayerInfo> nicknames = null;
        for (int i = names.size() - 1; i >= 0; i--) {
            String name = names.get(i);
            PlayerInfo info = byIgn.apply(name);
            if (info != null) return info;
            if (nicknames == null) nicknames = byNickname.get();
            info = nicknames.get(name.toLowerCase());
            if (info != null) return info;
            String real = Nicknames.realName(name);
            if (real != null && (info = byIgn.apply(real)) != null) return info;
        }
        return null;
    }

    public static String nameGuess(String plain) {
        List<String> names = namesBeforeColon(plain);
        return names.isEmpty() ? null : names.get(names.size() - 1);
    }

    private static List<String> namesBeforeColon(String plain) {
        List<String> names = new ArrayList<>();
        int colon = plain.indexOf(": ");
        int dm = plain.indexOf(" >> ");
        int end = colon < 0 ? dm : dm < 0 ? colon : Math.min(colon, dm);
        if (end <= 0 || end > 48) return names;
        Matcher m = NAME.matcher(plain.substring(0, end));
        while (m.find()) names.add(m.group());
        return names;
    }

    private static Map<String, PlayerInfo> nicknameCache = new HashMap<>();
    private static long nicknameCacheTime;

    private static Map<String, PlayerInfo> nicknames(ClientPacketListener connection) {
        long now = System.currentTimeMillis();
        if (now - nicknameCacheTime < 1000) return nicknameCache;
        nicknameCache = nicknameTable(connection.getOnlinePlayers());
        nicknameCacheTime = now;
        return nicknameCache;
    }

    public static Map<String, PlayerInfo> nicknameTable(java.util.Collection<PlayerInfo> players) {
        Map<String, PlayerInfo> map = new HashMap<>();
        Set<String> shared = new HashSet<>();
        for (PlayerInfo info : players) {
            Component shown = info.getTabListDisplayName();
            if (shown == null) continue;
            Matcher m = NAME.matcher(com.windfire.windchat.core.TextTools.plain(shown).replaceAll("§.", ""));
            while (m.find()) {
                String word = m.group().toLowerCase();
                PlayerInfo before = map.putIfAbsent(word, info);
                if (before != null && before != info) shared.add(word);
            }
        }
        for (String word : shared) map.remove(word);
        return map;
    }

    public static void copy(String text) {
        mc().keyboardHandler.setClipboard(text);
        tell("[WindChat] Copied to the clipboard.");
    }

    public static void ping() {
        play(com.windfire.windchat.WindChatClient.config.addonSound);
    }

    public static void play(com.windfire.windchat.config.WindChatConfig.PingSound sound) {
        net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.tryParse(sound.id);
        if (id == null) return;
        mc().getSoundManager().play(new SimpleSoundInstance(id, soundSource(), sound.volume / 100f, sound.pitch / 100f,
                net.minecraft.util.RandomSource.create(), false, 0,
                net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE, 0, 0, 0, true));
    }

    public static net.minecraft.sounds.SoundSource soundSource() {
        String name = com.windfire.windchat.WindChatClient.config.soundSource;
        for (net.minecraft.sounds.SoundSource s : net.minecraft.sounds.SoundSource.values()) {
            if (s.getName().equalsIgnoreCase(name)) return s;
        }
        return net.minecraft.sounds.SoundSource.UI;
    }

    public static void click() {
        mc().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    public static void send(String text) {
        if (mc().player == null) return;
        if (text.startsWith("/")) {
            mc().player.connection.sendCommand(text.substring(1));
        } else {
            mc().player.connection.sendChat(text);
        }
    }

    public static void startTyping(Object owner) {
        mc().textInputManager().startTextInput(owner);
    }

    public static void stopTyping(Object owner) {
        mc().textInputManager().stopTextInput(owner);
    }

    public static void rememberSent(String text) {
        mc().gui.hud.getChat().addRecentChat(text);
    }

    public static void tell(String text) {
        com.windfire.windchat.ui.Theme t = com.windfire.windchat.ui.Theme.current();
        int close = text.indexOf(']');
        Component line;
        if (text.startsWith("[") && close > 1 && close <= 24) {
            line = Component.empty()
                    .append(Component.literal(text.substring(0, close + 1)).withColor(t.accent & 0xFFFFFF))
                    .append(Component.literal(text.substring(close + 1)).withColor(t.menuText & 0xFFFFFF));
        } else {
            line = Component.literal(text).withColor(t.menuText & 0xFFFFFF);
        }
        mc().gui.hud.getChat().addClientSystemMessage(line);
    }
}
