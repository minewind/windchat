package com.windfire.notify;

import com.windfire.notify.NotifyConfig.Rule;
import com.windfire.windchat.api.IncomingMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Style;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public class RuleMatcher {
    private static final long REPLY_COOLDOWN_MS = 5000;

    private final Map<String, Pattern> patterns = new HashMap<>();
    private final Map<String, Long> lastReply = new HashMap<>();
    private final Queue<String> replies = new ArrayDeque<>();

    public void onMessage(IncomingMessage msg) {
        for (Rule rule : NotifyAddon.config.rules) {
            if (!rule.enabled || rule.triggers.isEmpty()) continue;
            if (rule.ignoreMine && msg.fromMe()) continue;
            String plain = msg.plain();

            List<Pattern> hits = new ArrayList<>();
            for (String trigger : rule.triggers) {
                Pattern p = pattern(trigger, rule.regex);
                if (p != null && p.matcher(plain).find()) hits.add(p);
            }
            if (hits.isEmpty()) continue;
            if (!allMatch(rule.mustInclude, rule.regex, plain)) continue;
            if (anyMatch(rule.exclude, rule.regex, plain)) continue;

            apply(rule, msg, hits);
        }
    }

    private void apply(Rule rule, IncomingMessage msg, List<Pattern> hits) {
        UnaryOperator<Style> style = styleFor(rule);
        if (style != null) {
            if (rule.highlight.equals("Whole line")) {
                msg.restyleAll(style);
            } else if (rule.highlight.equals("Matched text")) {
                for (Pattern p : hits) msg.restyleMatches(p, style);
            }
        }
        if (rule.toMentions) msg.markMention();
        if (rule.playSound) msg.playSound(rule.sound);

        if (!rule.reply.isBlank() && !msg.fromMe()) {
            long now = System.currentTimeMillis();
            if (now - lastReply.getOrDefault(rule.id, 0L) >= REPLY_COOLDOWN_MS) {
                lastReply.put(rule.id, now);
                String who = msg.sender() == null ? "" : msg.sender();
                replies.add(rule.reply.replace("{name}", who));
            }
        }
    }

    public void tick(Minecraft mc) {
        while (!replies.isEmpty()) {
            String text = replies.poll();
            if (mc.player == null) continue;
            if (text.startsWith("/")) mc.player.connection.sendCommand(text.substring(1));
            else mc.player.connection.sendChat(text);
        }
    }

    private static UnaryOperator<Style> styleFor(Rule rule) {
        if (rule.highlight.equals("Off")) return null;
        Integer rgb = parseColor(rule.color);
        return s -> {
            Style out = s;
            if (rgb != null) out = out.withColor(rgb);
            if (rule.bold) out = out.withBold(true);
            if (rule.italic) out = out.withItalic(true);
            if (rule.underline) out = out.withUnderlined(true);
            return out;
        };
    }

    private static Integer parseColor(String hex) {
        if (hex == null) return null;
        String clean = hex.trim().replace("#", "");
        if (!clean.matches("[0-9a-fA-F]{6}")) return null;
        return Integer.parseInt(clean, 16);
    }

    private boolean allMatch(List<String> triggers, boolean regex, String plain) {
        for (String t : triggers) {
            Pattern p = pattern(t, regex);
            if (p != null && !p.matcher(plain).find()) return false;
        }
        return true;
    }

    private boolean anyMatch(List<String> triggers, boolean regex, String plain) {
        for (String t : triggers) {
            Pattern p = pattern(t, regex);
            if (p != null && p.matcher(plain).find()) return true;
        }
        return false;
    }

    Pattern pattern(String trigger, boolean regex) {
        String t = trigger.trim();
        if (t.isEmpty()) return null;
        String key = (regex ? "r:" : "w:") + t;
        if (patterns.containsKey(key)) return patterns.get(key);
        Pattern p;
        try {
            p = regex
                    ? Pattern.compile(t)
                    : Pattern.compile("(?i)(?<![A-Za-z0-9_])" + Pattern.quote(t) + "(?![A-Za-z0-9_])");
        } catch (PatternSyntaxException e) {
            p = null;
        }
        if (patterns.size() > 500) patterns.clear();
        patterns.put(key, p);
        return p;
    }

    public static String regexProblem(List<String> triggers) {
        for (String t : triggers) {
            try {
                Pattern.compile(t.trim());
            } catch (PatternSyntaxException e) {
                return "\"" + t + "\" is not a valid regex";
            }
        }
        return null;
    }
}
