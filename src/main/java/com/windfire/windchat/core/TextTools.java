package com.windfire.windchat.core;

import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TextTools {
    public record Run(Style style, String text) {}

    public static List<Run> flatten(Component c) {
        List<Run> runs = new ArrayList<>();
        c.visit((style, text) -> {
            if (!text.isEmpty()) runs.add(new Run(style, text));
            return Optional.empty();
        }, Style.EMPTY);
        return runs;
    }

    public static final String OBJECT = "\uFFFC";

    public static String plain(Component c) {
        StringBuilder sb = new StringBuilder();
        c.visit((style, text) -> {
            sb.append(text);
            return Optional.empty();
        }, Style.EMPTY);
        return sb.toString().replace(OBJECT, "");
    }

    private static int runIndex(CharSequence whole, int plainIndex) {
        int seen = 0;
        for (int i = 0; i < whole.length(); i++) {
            if (whole.charAt(i) == OBJECT.charAt(0)) continue;
            if (seen == plainIndex) return i;
            seen++;
        }
        return whole.length();
    }

    public static Component build(List<Run> runs) {
        MutableComponent out = Component.empty();
        for (Run r : runs) out.append(Component.literal(r.text()).setStyle(r.style()));
        return out;
    }

    private static final Pattern URL = Pattern.compile(
            "(?i)\\b((?:https?://|www\\.)[^\\s<>\"]+|[a-z0-9-]+(?:\\.[a-z0-9-]+)*\\.(?:com|net|org|gg|io|wiki|me|co|tv|xyz|dev|app|link|us|uk|ca)(?:/[^\\s<>\"]*)?)");

    public static Component linkify(Component c) {
        List<Run> runs = flatten(c);
        List<Run> out = new ArrayList<>();
        boolean changed = false;
        for (Run r : runs) {
            if (r.style().getClickEvent() != null) {
                out.add(r);
                continue;
            }
            Matcher m = URL.matcher(r.text());
            int last = 0;
            while (m.find()) {
                String url = m.group(1).replaceAll("[.,!?;:)\\]]+$", "");
                if (url.isEmpty()) continue;
                java.net.URI uri;
                try {
                    uri = new java.net.URI(url.matches("(?i)https?://.*") ? url : "https://" + url);
                } catch (Exception e) {
                    continue;
                }
                int start = m.start(1);
                int end = start + url.length();
                if (start > last) out.add(new Run(r.style(), r.text().substring(last, start)));
                out.add(new Run(r.style().withClickEvent(new ClickEvent.OpenUrl(uri)).withUnderlined(true), url));
                last = end;
                changed = true;
            }
            if (last < r.text().length()) out.add(new Run(r.style(), r.text().substring(last)));
        }
        return changed ? build(out) : c;
    }

    public static String findCommand(Component c, String... keywords) {
        for (Run r : flatten(c)) {
            if (!(r.style().getClickEvent() instanceof ClickEvent.RunCommand run)) continue;
            String lower = run.command().toLowerCase();
            for (String k : keywords) {
                if (lower.contains(k)) return run.command().startsWith("/") ? run.command() : "/" + run.command();
            }
        }
        return null;
    }

    private static final Pattern TP_WORDS = Pattern.compile("(?i)(/?tpaccept|accepttp)");

    public static Component beforeCommands(Component c, String plain) {
        List<Run> runs = flatten(c);
        List<Run> kept = new ArrayList<>();
        boolean cut = false;
        for (Run r : runs) {
            if (r.style().getClickEvent() instanceof ClickEvent.RunCommand) {
                cut = true;
                break;
            }
            kept.add(r);
        }
        if (!cut) {
            Matcher m = TP_WORDS.matcher(plain);
            if (!m.find()) return c;
            kept.clear();
            int left = m.start();
            for (Run r : runs) {
                if (left <= 0) break;
                String text = r.text().length() > left ? r.text().substring(0, left) : r.text();
                kept.add(new Run(r.style(), text));
                left -= text.length();
            }
        }
        while (!kept.isEmpty()) {
            Run last = kept.get(kept.size() - 1);
            String trimmed = last.text().replaceAll("[\\s|:\\-]+$", "");
            if (trimmed.equals(last.text())) break;
            kept.remove(kept.size() - 1);
            if (!trimmed.isEmpty()) {
                kept.add(new Run(last.style(), trimmed));
                break;
            }
        }
        if (kept.isEmpty()) return c;
        return build(kept);
    }

    public static boolean hasRunCommand(Component c) {
        for (Run r : flatten(c)) {
            if (r.style().getClickEvent() instanceof ClickEvent.RunCommand) return true;
        }
        return false;
    }

    public static Component colorLine(Component c, int rgb) {
        List<Run> out = new ArrayList<>();
        for (Run r : flatten(c)) out.add(new Run(r.style().withColor(rgb), r.text()));
        return build(out);
    }

    public static Component colorMatches(Component c, Pattern pattern, int fromIndex, int rgb, boolean bold) {
        return restyleMatches(c, pattern, fromIndex, style -> {
            Style s = style.withColor(rgb);
            return bold ? s.withBold(true) : s;
        });
    }

    public static Component restyleAll(Component c, java.util.function.UnaryOperator<Style> change) {
        List<Run> out = new ArrayList<>();
        for (Run r : flatten(c)) out.add(new Run(change.apply(r.style()), r.text()));
        return build(out);
    }

    public static Component restyleMatches(Component c, Pattern pattern, int fromIndex,
                                           java.util.function.UnaryOperator<Style> change) {
        List<Run> runs = flatten(c);
        StringBuilder whole = new StringBuilder();
        for (Run r : runs) whole.append(r.text());

        boolean[] hit = new boolean[whole.length()];
        fromIndex = fromIndex <= 0 ? 0 : runIndex(whole, fromIndex);
        Matcher m = pattern.matcher(whole);
        boolean any = false;
        while (m.find()) {
            if (m.start() < fromIndex || m.end() == m.start()) continue;
            for (int i = m.start(); i < m.end(); i++) hit[i] = true;
            any = true;
        }
        if (!any) return c;

        List<Run> out = new ArrayList<>();
        int pos = 0;
        for (Run r : runs) {
            String text = r.text();
            int start = 0;
            while (start < text.length()) {
                boolean on = hit[pos + start];
                int end = start;
                while (end < text.length() && hit[pos + end] == on) end++;
                Style style = on ? change.apply(r.style()) : r.style();
                out.add(new Run(style, text.substring(start, end)));
                start = end;
            }
            pos += text.length();
        }
        return build(out);
    }
}
