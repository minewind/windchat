package com.windfire.windchat;

import com.mojang.blaze3d.platform.InputConstants;
import com.windfire.windchat.api.WindChat;
import com.windfire.windchat.config.Patterns;
import com.windfire.windchat.config.WindChatConfig;
import com.windfire.windchat.core.Rules;
import com.windfire.windchat.core.Tabs;
import com.windfire.windchat.mc.ChatCapture;
import com.windfire.windchat.mc.Commands;
import com.windfire.windchat.mc.Macros;
import com.windfire.windchat.mc.Nicknames;
import com.windfire.windchat.ui.ChatBox;
import com.windfire.windchat.ui.settings.SettingsScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.ChatScreen;

public class WindChatClient implements ClientModInitializer {
    public static WindChatConfig config = new WindChatConfig();
    public static Patterns patterns = new Patterns();

    private static boolean openSettings;

    @Override
    public void onInitializeClient() {
        reload();

        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            if (screen instanceof ChatScreen) {
                ScreenMouseEvents.beforeMouseRelease(screen).register((s, event) -> ChatBox.mouseReleased());
            }
        });

        KeyMapping settingsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.windchat.settings", InputConstants.KEY_RSHIFT, KeyMapping.Category.MULTIPLAYER));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Macros.tick(mc);
            ChatCapture.tick(mc);
            Nicknames.tick(mc);
            while (settingsKey.consumeClick()) openSettings = true;
            if (openSettings) {
                openSettings = false;
                mc.gui.setScreen(new SettingsScreen(null));
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> Commands.register(dispatcher));

        WindChat.loadAddons();
    }

    public static void openSettings() {
        openSettings = true;
    }

    public static void reload() {
        config = WindChatConfig.load();
        patterns = Patterns.load();
        Rules.configChanged();
        Nicknames.load();
        Tabs.openPinnedDms();
        Tabs.version++;
    }
}
