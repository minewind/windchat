package com.windfire.windchat.api;

@FunctionalInterface
public interface MessageListener {
    void onMessage(IncomingMessage message);
}
