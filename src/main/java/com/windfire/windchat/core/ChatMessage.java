package com.windfire.windchat.core;

import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

public class ChatMessage {
    public final Component text;
    public final String plain;
    public final Channel channel;
    public final boolean mention;
    public final String dmPartner;
    public final String addonTabId;
    public final long time = System.currentTimeMillis();

    public String tpCommand;
    public net.minecraft.client.multiplayer.PlayerInfo sender;
    public String senderGuess;
    public String tpDenyCommand;
    public boolean tpAnswered;
    public Component original;

    public List<FormattedCharSequence> lines;
    public int linesKey = -1;

    public ChatMessage(Component text, String plain, Channel channel, boolean mention,
                       String dmPartner, String addonTabId) {
        this.text = text;
        this.plain = plain;
        this.channel = channel;
        this.mention = mention;
        this.dmPartner = dmPartner;
        this.addonTabId = addonTabId;
    }

    public boolean tpPending() {
        return tpCommand != null && !tpAnswered && System.currentTimeMillis() - time < 120_000L;
    }
}
