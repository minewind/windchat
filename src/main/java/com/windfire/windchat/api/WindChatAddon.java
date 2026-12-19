package com.windfire.windchat.api;

public interface WindChatAddon {
    void onInitialize();

    default void onSettingsSaved() {
    }
}
