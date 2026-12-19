package com.windfire.windchat.mc;

import com.mojang.blaze3d.platform.InputConstants;
import com.windfire.windchat.WindChatClient;
import com.windfire.windchat.config.WindChatConfig;
import net.minecraft.client.Minecraft;

import java.util.HashMap;
import java.util.Map;

public class Macros {
    private static final Map<String, Boolean> wasDown = new HashMap<>();
    private static long nextPostAt;
    private static String postSettings = "";

    public static void tick(Minecraft mc) {
        if (mc.player == null) {
            wasDown.clear();
            nextPostAt = 0;
            return;
        }
        runMacros(mc);
        runAutoPost();
    }

    private static void runMacros(Minecraft mc) {
        boolean playing = mc.gui.screen() == null;
        Map<String, Boolean> downNow = new HashMap<>();
        for (WindChatConfig.ChatMacro m : WindChatClient.config.macros) {
            if (m.key.isEmpty() || m.command.isBlank()) continue;
            boolean down = downNow.computeIfAbsent(m.key, Macros::isDown);
            if (playing && down && !wasDown.getOrDefault(m.key, false)) {
                Game.send(m.command.trim());
            }
        }
        wasDown.clear();
        wasDown.putAll(downNow);
    }

    private static boolean isDown(String keyName) {
        try {
            InputConstants.Key key = InputConstants.getKey(keyName);
            if (key.getType() != InputConstants.Type.KEYBOARD) return false;
            return InputConstants.isKeyDown(key.getValue());
        } catch (Exception e) {
            return false;
        }
    }

    public static String keyLabel(String keyName) {
        if (keyName == null || keyName.isEmpty()) return "";
        try {
            return InputConstants.getKey(keyName).getDisplayName().getString();
        } catch (Exception e) {
            return keyName;
        }
    }

    public static String keyName(net.minecraft.client.input.KeyEvent event) {
        return InputConstants.getKey(event).getName();
    }

    private static void runAutoPost() {
        WindChatConfig cfg = WindChatClient.config;
        String message = cfg.autoPostMessage.trim();
        if (!cfg.autoPostEnabled || message.isEmpty()) {
            nextPostAt = 0;
            return;
        }
        long now = System.currentTimeMillis();
        long interval = cfg.autoPostIntervalMinutes * 60_000L;

        String settings = cfg.autoPostIntervalMinutes + "|" + message;
        if (!settings.equals(postSettings) || nextPostAt == 0) {
            postSettings = settings;
            nextPostAt = now + interval;
            return;
        }
        if (now >= nextPostAt) {
            Game.send(message);
            nextPostAt = now + interval;
        }
    }

    public static long minutesUntilPost() {
        if (nextPostAt == 0) return -1;
        return Math.max(0, (nextPostAt - System.currentTimeMillis() + 59_999L) / 60_000L);
    }
}
