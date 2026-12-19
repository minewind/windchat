package com.windfire.windchat.api;

import net.minecraft.network.chat.Component;

@FunctionalInterface
public interface ChatListener {
    void onChat(Component text, String plain);
}
