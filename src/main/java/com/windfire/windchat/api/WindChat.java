package com.windfire.windchat.api;

import com.windfire.windchat.config.WindChatConfig;
import com.windfire.windchat.core.Tab;
import com.windfire.windchat.core.Tabs;
import com.windfire.windchat.mc.Game;
import com.windfire.windchat.ui.settings.SettingsPages;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class WindChat {
    public static final int API_VERSION = 3;

    private static final Map<String, AddonTab> tabs = new LinkedHashMap<>();
    private static final List<ChatListener> listeners = new ArrayList<>();
    private static final List<MessageListener> messageListeners = new ArrayList<>();
    private static final List<WindChatAddon> addons = new ArrayList<>();
    private static final Map<WindChatAddon, String> addonNames = new LinkedHashMap<>();

    private WindChat() {
    }

    public static AddonTab addTab(String id, String label, int color) {
        AddonTab existing = tabs.get(id);
        if (existing != null) return existing;
        Tab tab = Tabs.addAddonTab(id, label, color & 0xFFFFFF);
        AddonTab handle = new AddonTab(id, tab);
        tabs.put(id, handle);
        return handle;
    }

    public static AddonTab tab(String id) {
        return tabs.get(id);
    }

    public static SettingsPage addSettingsPage(String name) {
        SettingsPage page = new SettingsPage(name);
        SettingsPages.extraPages.add(page.category);
        return page;
    }

    public static void onChat(ChatListener listener) {
        listeners.add(listener);
    }

    public static void onMessage(MessageListener listener) {
        messageListeners.add(listener);
    }

    public static void playSound(WindChatConfig.PingSound sound) {
        Game.play(sound);
    }

    public static void notice(String text) {
        Game.tell(text);
    }

    public static void notice(Component text) {
        Game.mc().gui.hud.getChat().addClientSystemMessage(text);
    }

    public static void ping() {
        Game.ping();
    }

    public static void loadAddons() {
        for (EntrypointContainer<WindChatAddon> entry :
                FabricLoader.getInstance().getEntrypointContainers("windchat", WindChatAddon.class)) {
            String name = entry.getProvider().getMetadata().getName();
            try {
                WindChatAddon addon = entry.getEntrypoint();
                addon.onInitialize();
                addons.add(addon);
                addonNames.put(addon, name);
                System.out.println("[WindChat] Loaded addon " + name);
            } catch (Throwable e) {
                System.err.println("[WindChat] Addon " + name + " failed to start: " + e);
                e.printStackTrace();
            }
        }
    }

    public static void fireChat(Component text, String plain) {
        for (ChatListener listener : listeners) {
            try {
                listener.onChat(text, plain);
            } catch (Throwable e) {
                System.err.println("[WindChat] A chat listener failed: " + e);
            }
        }
    }

    public static IncomingMessage fireMessage(Component text, String plain, String channel, String sender,
                                              boolean fromMe, boolean mention) {
        IncomingMessage message = new IncomingMessage(text, plain, channel, sender, fromMe, mention);
        for (MessageListener listener : messageListeners) {
            try {
                listener.onMessage(message);
            } catch (Throwable e) {
                System.err.println("[WindChat] A message listener failed: " + e);
            }
            if (message.isHidden()) break;
        }
        return message;
    }

    public static WindChatConfig.PingSound soundOf(IncomingMessage message) {
        return message.sound;
    }

    public static void fireSettingsSaved() {
        for (WindChatAddon addon : addons) {
            try {
                addon.onSettingsSaved();
            } catch (Throwable e) {
                System.err.println("[WindChat] Addon " + addonNames.get(addon) + " failed to save: " + e);
            }
        }
    }
}
