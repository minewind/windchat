package com.windfire.windchat.api;

import com.windfire.windchat.config.WindChatConfig;
import com.windfire.windchat.core.TextTools;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

public final class IncomingMessage {
    private Component text;
    private final String plain;
    private final String channel;
    private final String sender;
    private final boolean fromMe;
    private boolean mention;
    private boolean hidden;
    WindChatConfig.PingSound sound;

    IncomingMessage(Component text, String plain, String channel, String sender, boolean fromMe, boolean mention) {
        this.text = text;
        this.plain = plain;
        this.channel = channel;
        this.sender = sender;
        this.fromMe = fromMe;
        this.mention = mention;
    }

    public Component text() {
        return text;
    }

    public String plain() {
        return plain;
    }

    public String channel() {
        return channel;
    }

    public String sender() {
        return sender;
    }

    public boolean fromMe() {
        return fromMe;
    }

    public boolean isMention() {
        return mention;
    }

    public boolean isHidden() {
        return hidden;
    }

    public void setText(Component text) {
        this.text = text;
    }

    public void restyleMatches(Pattern pattern, UnaryOperator<Style> change) {
        text = TextTools.restyleMatches(text, pattern, 0, change);
    }

    public void restyleAll(UnaryOperator<Style> change) {
        text = TextTools.restyleAll(text, change);
    }

    public void markMention() {
        mention = true;
    }

    public void playSound(WindChatConfig.PingSound sound) {
        if (this.sound == null) this.sound = sound;
    }

    public boolean hasSound() {
        return sound != null;
    }

    public void hide() {
        hidden = true;
    }
}
