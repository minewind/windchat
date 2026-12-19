package com.windfire.loottracker;

import com.windfire.loottracker.command.LootCommand;
import com.windfire.loottracker.config.LootTrackerConfig;
import com.windfire.loottracker.features.EssenceMapper;
import com.windfire.loottracker.features.InventoryWatcher;
import com.windfire.loottracker.features.LootDetector;
import com.windfire.loottracker.features.NotifierManager;
import com.windfire.loottracker.gui.WindfireSettings;
import com.windfire.loottracker.storage.LootStorage;
import com.windfire.windchat.api.AddonTab;
import com.windfire.windchat.api.WindChat;
import com.windfire.windchat.api.WindChatAddon;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

public class LootTrackerAddon implements WindChatAddon {
    public static LootTrackerConfig config;
    public static LootStorage storage;
    public static AddonTab tab;

    private InventoryWatcher watcher;

    @Override
    public void onInitialize() {
        config = LootTrackerConfig.load();
        storage = new LootStorage();
        storage.load();

        EssenceMapper mapper = new EssenceMapper();
        watcher = new InventoryWatcher();
        LootDetector detector = new LootDetector(watcher, new NotifierManager(mapper), storage);

        tab = WindChat.addTab("loot", "Windfire", 0xFFD700);
        WindfireSettings.build(mapper, LootTrackerAddon::reload);

        WindChat.onChat(detector::onChatMessage);
        ClientTickEvents.END_CLIENT_TICK.register(detector::onClientTick);

        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> mc.execute(() -> {
            if (mc.player != null) watcher.initialise(mc.player.getInventory());
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> watcher.reset());

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                new LootCommand(storage, LootTrackerAddon::reload).register(dispatcher));
    }

    @Override
    public void onSettingsSaved() {
        config.save();
    }

    public static void reload() {
        config = LootTrackerConfig.load();
    }
}
