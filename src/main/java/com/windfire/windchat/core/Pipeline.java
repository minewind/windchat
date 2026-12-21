package com.windfire.windchat.core;

import com.windfire.windchat.WindChatClient;
import com.windfire.windchat.api.IncomingMessage;
import com.windfire.windchat.api.WindChat;
import net.minecraft.client.multiplayer.PlayerInfo;
import com.windfire.windchat.config.WindChatConfig;
import com.windfire.windchat.mc.Game;
import com.windfire.windchat.mc.Nicknames;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.regex.Pattern;

public class Pipeline {
    public static final int MENTION_COLOR = 0xFFA24A;
    public static final int DM_COLOR = 0xFFA3F4;

    public static boolean onMessage(Component original) {
        try {
            return handle(original);
        } catch (Exception e) {
            System.err.println("[WindChat] Failed to process a message: " + e);
            return false;
        }
    }

    private static boolean handle(Component original) {
        WindChatConfig cfg = WindChatClient.config;
        String plain = Rules.clean(TextTools.plain(original));
        WindChat.fireChat(original, plain);
        if (Rules.shouldHide(plain)) return true;
        if (Nicknames.onLine(plain)) return true;

        String ownName = Game.playerName();
        Channel channel = Rules.classify(plain);
        String partner = channel == Channel.DM ? Rules.dmPartner(plain) : null;
        boolean mention = (channel == Channel.MAIN || channel == Channel.CLAN || channel == Channel.GLOBAL_ONLY)
                ? Rules.isMention(plain, ownName)
                : channel == Channel.EVENTS && Rules.namesYou(plain, ownName);

        Component text = original;
        boolean interactive = TextTools.hasRunCommand(original);
        if (!interactive) {
            text = applyColorRules(text, plain, channel);
            if (channel == Channel.DM) text = TextTools.colorLine(text, DM_COLOR);
            if (mention) text = highlightMention(text, ownName);
        }

        if (Game.mc().options.chatLinks().get()) text = TextTools.linkify(text);

        String accept = TextTools.findCommand(original, "tpaccept", "accepttp", "tpyes");
        boolean teleport = accept != null || Rules.looksLikeTeleportRequest(plain);
        if (teleport) text = TextTools.beforeCommands(text, plain);

        PlayerInfo sender = Game.findSender(plain);
        String guess = Game.nameGuess(plain);
        boolean fromMe = sender != null ? sender.getProfile().name().equalsIgnoreCase(ownName) : ownName.equalsIgnoreCase(guess);
        IncomingMessage incoming = WindChat.fireMessage(text, plain, channel.name().toLowerCase(), guess, fromMe, mention);
        if (incoming.isHidden()) return true;
        text = incoming.text();

        ChatMessage message = new ChatMessage(text, plain, channel, incoming.isMention(), partner, null);
        message.sender = sender;
        message.original = original;
        message.senderGuess = guess;
        Nicknames.consider(message);

        if (teleport) {
            message.tpCommand = accept != null ? accept : Rules.teleportAcceptFromText(plain);
            message.tpDenyCommand = TextTools.findCommand(original, "ignoretp", "tpdeny", "denytp", "tpno");
            if (message.tpDenyCommand == null) {
                String requester = Rules.teleportRequester(plain);
                if (requester != null) message.tpDenyCommand = "/ignoretp " + requester;
            }
        }
        Tabs.addMessage(message);

        if (cfg.notifySound) {
            if (incoming.hasSound()) Game.play(WindChat.soundOf(incoming));
            else if (cfg.notifyOnDM && channel == Channel.DM) Game.play(cfg.dmSound);
            else if (mention) Game.play(cfg.mentionSound);
            else if (cfg.notifyOnEvent && Rules.isEventPing(plain)) Game.play(cfg.eventSound);
        }
        return false;
    }

    public static void postToAddonTab(String tabId, Component text, boolean ping) {
        Tabs.addMessage(new ChatMessage(text, TextTools.plain(text), Channel.ADDON, false, null, tabId));
        if (ping && WindChatClient.config.notifySound) Game.play(WindChatClient.config.addonSound);
    }

    private static Component highlightMention(Component text, String ownName) {
        List<String> words = Rules.mentionWords(ownName);
        if (words.isEmpty()) return text;
        StringBuilder alternatives = new StringBuilder();
        for (String w : words) {
            if (alternatives.length() > 0) alternatives.append("|");
            alternatives.append(Pattern.quote(w));
        }
        Pattern p = Pattern.compile(alternatives.toString(), Pattern.CASE_INSENSITIVE);
        int from = Math.max(0, Rules.bodyStart(TextTools.plain(text)));
        return TextTools.colorMatches(text, p, from, MENTION_COLOR, true);
    }

    private static Component applyColorRules(Component text, String plain, Channel channel) {
        for (WindChatConfig.ColorRule rule : WindChatClient.config.colorRules) {
            if (rule.keyword == null || rule.keyword.isBlank()) continue;
            String scope = rule.scope == null ? "LINE" : rule.scope.toUpperCase();
            int color = parseHex(rule.hexColor);

            if (scope.equals("CLAN")) {
                if (channel != Channel.MAIN) continue;
                if (plain.toLowerCase().startsWith(rule.keyword.toLowerCase().trim() + ".")) {
                    return TextTools.colorLine(text, color);
                }
                continue;
            }
            Pattern p;
            try {
                p = Pattern.compile(rule.keyword, Pattern.CASE_INSENSITIVE);
            } catch (Exception e) {
                continue;
            }
            if (!p.matcher(plain).find()) continue;
            return scope.equals("LINE") ? TextTools.colorLine(text, color)
                    : TextTools.colorMatches(text, p, 0, color, false);
        }
        return text;
    }

    private static int parseHex(String hex) {
        try {
            return (int) Long.parseLong(hex.replace("#", "").trim(), 16) & 0xFFFFFF;
        } catch (Exception e) {
            return 0xFFFFFF;
        }
    }
}
