package com.windfire.windchat.core;

import com.windfire.windchat.WindChatClient;
import com.windfire.windchat.config.WindChatConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Rules {
    private static final Pattern CLAN_BRACKET = Pattern.compile("^\\[[\\w]+\\] \\S+: .+");
    private static final Pattern PLAYER_CHAT = Pattern.compile("^(\\[\\w+\\] )?\\S+: ");
    private static final Pattern DM_RECEIVED = Pattern.compile("^([A-Za-z0-9_.]+) >> .+");
    private static final Pattern DM_SENT = Pattern.compile("^>> ([A-Za-z0-9_.]+): .+");
    private static final Pattern WELCOME = Pattern.compile("^Welcome .+!");
    private static final Pattern VOTE = Pattern.compile("^/vote -> \\S+:");
    private static final Pattern SHARPEN = Pattern.compile("\\bsharpened\\b.+\\bto \\+\\d+!");
    private static final Pattern TP_ACCEPT = Pattern.compile("(?i)/tpaccept(\\s+[A-Za-z0-9_]{3,16})?");

    private static List<Pattern> regexFilters = null;

    public static String clean(String raw) {
        return raw.replaceAll("§.", "").strip();
    }

    public static String dmPartner(String plain) {
        Matcher received = DM_RECEIVED.matcher(plain);
        if (received.matches()) return received.group(1);
        Matcher sent = DM_SENT.matcher(plain);
        if (sent.matches()) return sent.group(1);
        return null;
    }

    public static Channel classify(String plain) {
        WindChatConfig cfg = WindChatClient.config;
        if (cfg.showDmsTab && dmPartner(plain) != null) return Channel.DM;
        if (!cfg.tabsEnabled) return Channel.MAIN;

        if (CLAN_BRACKET.matcher(plain).find()) {
            if (cfg.showClanTab) return Channel.CLAN;
            if (cfg.filterClanFromMain) return Channel.GLOBAL_ONLY;
        }
        boolean playerChat = PLAYER_CHAT.matcher(plain).find();
        if (!playerChat && matchesAny(WindChatClient.patterns.deathPatterns, plain)) {
            if (cfg.showDeathsTab) return Channel.DEATHS;
            if (cfg.filterDeathsFromMain) return Channel.GLOBAL_ONLY;
        }
        if (matchesAny(WindChatClient.patterns.eventPatterns, plain)) {
            if (cfg.showEventsTab) return Channel.EVENTS;
            if (cfg.filterEventsFromMain) return Channel.GLOBAL_ONLY;
        }
        return Channel.MAIN;
    }

    public static boolean isEventPing(String plain) {
        return matchesAny(WindChatClient.patterns.eventPingPatterns, plain);
    }

    private static boolean matchesAny(List<Pattern> patterns, String plain) {
        for (Pattern p : patterns) {
            if (p.matcher(plain).find()) return true;
        }
        return false;
    }

    public static List<String> mentionWords(String ownName) {
        List<String> words = new ArrayList<>();
        for (String w : WindChatClient.config.triggerWords) {
            if (w != null && !w.isBlank()) words.add(w.toLowerCase());
        }
        if (ownName != null && !ownName.isBlank()) words.add(ownName.toLowerCase());
        return words;
    }

    public static int bodyStart(String plain) {
        int colon = plain.indexOf(": ");
        return colon < 0 ? -1 : colon + 2;
    }

    public static boolean isMention(String plain, String ownName) {
        if (!WindChatClient.config.notifyOnMention) return false;
        int start = bodyStart(plain);
        if (start < 0) return false;
        String lower = plain.toLowerCase();
        if (ownName != null && !ownName.isBlank() && lower.startsWith(ownName.toLowerCase() + " <- ")) return false;
        if (lower.startsWith("claimed mail:")) return false;
        String body = lower.substring(start);
        for (String word : mentionWords(ownName)) {
            if (body.contains(word)) return true;
        }
        return false;
    }

    public static boolean namesYou(String plain, String ownName) {
        if (!WindChatClient.config.notifyOnMention || ownName == null || ownName.isBlank()) return false;
        return Pattern.compile("(?i)(?<![A-Za-z0-9_])" + Pattern.quote(ownName) + "(?![A-Za-z0-9_])").matcher(plain).find();
    }

    public static boolean shouldHide(String plain) {
        WindChatConfig cfg = WindChatClient.config;
        String lower = plain.toLowerCase();

        if (cfg.filterHeartReplacement && plain.startsWith("❤")) return true;
        for (String player : cfg.mutedPlayers) {
            if (isFromPlayer(lower, player.toLowerCase())) return true;
        }
        for (String clan : cfg.mutedClans) {
            String c = clan.toLowerCase();
            if (lower.startsWith("[" + c + "] ") || lower.startsWith(c + ".")) return true;
        }
        if (cfg.hideWelcome && WELCOME.matcher(plain).find()) return true;
        if (cfg.hideVotes && VOTE.matcher(plain).find()) return true;
        if (cfg.hideSharpen && SHARPEN.matcher(plain).find()) return true;

        for (Pattern p : regexFilters()) {
            if (p.matcher(plain).find()) return true;
        }
        return false;
    }

    private static boolean isFromPlayer(String lower, String player) {
        if (lower.startsWith(player + ": ")) return true;
        int dot = lower.indexOf('.');
        if (dot > 0 && lower.substring(dot + 1).startsWith(player + ": ")) return true;
        int close = lower.indexOf("] ");
        return close > 0 && lower.substring(close + 2).startsWith(player + ": ");
    }

    private static List<Pattern> regexFilters() {
        if (regexFilters == null) {
            regexFilters = new ArrayList<>();
            for (WindChatConfig.RegexFilterEntry e : WindChatClient.config.regexFilters) {
                try {
                    regexFilters.add(Pattern.compile(e.pattern));
                } catch (Exception ex) {
                    System.err.println("[WindChat] Bad regex filter '" + e.id + "' skipped");
                }
            }
        }
        return regexFilters;
    }

    public static void configChanged() {
        regexFilters = null;
    }

    public static boolean looksLikeTeleportRequest(String plain) {
        String lower = plain.toLowerCase();
        return lower.contains("accepttp") || lower.contains("tpaccept")
                || lower.contains("requested to teleport") || lower.contains("wants to teleport");
    }

    private static final Pattern TP_REQUESTER = Pattern.compile(
            "(?i)^(?:teleport ([A-Za-z0-9_]{3,16})\\?|([A-Za-z0-9_]{3,16}) (?:has )?(?:requested|wants) to teleport)");

    public static String teleportRequester(String plain) {
        Matcher m = TP_REQUESTER.matcher(plain);
        if (!m.find()) return null;
        return m.group(1) != null ? m.group(1) : m.group(2);
    }

    public static String teleportAcceptFromText(String plain) {
        Matcher m = TP_ACCEPT.matcher(plain);
        return m.find() ? m.group().trim() : "/tpaccept";
    }
}
