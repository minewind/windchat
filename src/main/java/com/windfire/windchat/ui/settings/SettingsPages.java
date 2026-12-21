package com.windfire.windchat.ui.settings;

import com.windfire.windchat.WindChatClient;
import com.windfire.windchat.config.WindChatConfig;
import com.windfire.windchat.mc.Nicknames;
import com.windfire.windchat.ui.Draw;
import com.windfire.windchat.ui.Theme;

import java.util.ArrayList;
import java.util.List;

public class SettingsPages {
    public static final List<Category> extraPages = new ArrayList<>();

    private static final int[] PRESET_BACKGROUNDS = {
            0x121315, 0x111419, 0x242424, 0x0F1A2B, 0x13201A, 0x1D1426, 0x24121A, 0x0A0A0A
    };

    private static WindChatConfig cfg() {
        return WindChatClient.config;
    }

    private static final List<String> SOUND_SOURCES = List.of(
            "Master", "Interface", "Players", "Friendly creatures", "Hostile creatures",
            "Blocks", "Weather", "Ambient", "Jukebox / note blocks", "Voice", "Music");
    private static final List<String> SOUND_SOURCE_NAMES = List.of(
            "master", "ui", "player", "neutral", "hostile", "block", "weather", "ambient", "record", "voice", "music");

    private static String sourceLabel(String name) {
        int i = SOUND_SOURCE_NAMES.indexOf(name.toLowerCase());
        return i < 0 ? "Interface" : SOUND_SOURCES.get(i);
    }

    private static String sourceName(String label) {
        int i = SOUND_SOURCES.indexOf(label);
        return i < 0 ? "ui" : SOUND_SOURCE_NAMES.get(i);
    }

    public static List<Category> build() {
        List<Category> pages = new ArrayList<>();

        List<String> themeNames = new ArrayList<>();
        themeNames.addAll(Theme.all().values());

        pages.add(new Category("Appearance")
                .section("Look")
                .add(Option.choice("Theme", "How the chat box and this menu look.", themeNames,
                        () -> Theme.current().name, v -> cfg().theme = v.toLowerCase()))
                .add(Option.choice("Color palette", "Colors for the chat box and this menu. Works with every theme.", Theme.PALETTES,
                        () -> Theme.PALETTES.stream().filter(p -> p.equalsIgnoreCase(cfg().palette)).findFirst().orElse("Blue"),
                        v -> {
                            cfg().palette = v.toLowerCase();
                            if (v.equals("Custom") && cfg().backgroundColor.isEmpty()) {
                                cfg().backgroundColor = Theme.hex(Theme.DEFAULT_CUSTOM_BACKGROUND);
                            }
                        }))
                .add(Option.color("Accent color", "Color of the open tab, switches, sliders and buttons. Reset to use the palette's own.",
                        () -> cfg().accentColor, v -> cfg().accentColor = v,
                        () -> Theme.current().accent & 0xFFFFFF, Theme.PRESET_ACCENTS))
                .add(Option.color("Background color", "Base color for the chat box and this menu. Picking one switches the palette to Custom.",
                        () -> cfg().palette.equals("custom") ? cfg().backgroundColor : "",
                        v -> {
                            cfg().backgroundColor = v;
                            if (!v.isEmpty()) cfg().palette = "custom";
                            else if (cfg().palette.equals("custom")) cfg().palette = "blue";
                        },
                        () -> Theme.current().menuWindow & 0xFFFFFF, PRESET_BACKGROUNDS))
                .add(Option.choice("Interface font", "Font for tab names, buttons and this menu. Chat messages always use the game font, so resource packs still apply.", Draw.FONTS,
                        () -> Draw.FONTS.stream().filter(f -> f.equalsIgnoreCase(cfg().interfaceFont)).findFirst().orElse("Figtree"),
                        v -> cfg().interfaceFont = v.toLowerCase()))
                .add(Option.choice("Timestamps", "Show the time in front of every message.", List.of("Off", "12H", "24H"),
                        () -> cfg().timestampMode.equalsIgnoreCase("OFF") ? "Off" : cfg().timestampMode.toUpperCase(),
                        v -> cfg().timestampMode = v.toUpperCase()))
                .add(Option.toggle("Persistent chat", "Keep the chat box on screen. When off it fades out after the time set in Fade after.",
                        () -> cfg().chatAlwaysVisible, v -> cfg().chatAlwaysVisible = v))
                .add(seconds(Option.slider("Fade after", "When Persistent chat is off: how many seconds the chat box stays after the last message before it fades. "
                                + "At 0 it disappears as soon as you close chat, and new messages only show when you open it.", 0, 30,
                        () -> cfg().chatFadeSeconds, v -> cfg().chatFadeSeconds = v)))
                .add(Option.toggle("Keep chat history", "Do not clear chat when you teleport, switch servers or reconnect. Up to 4,000 messages are kept. Use /windchat clear to wipe it yourself.",
                        () -> cfg().keepChatHistory, v -> cfg().keepChatHistory = v))
                .add(Option.toggle("Chat heads", "Show a player's face in front of their messages, like the Chat Heads mod. Works for players on the server you are on.",
                        () -> cfg().chatHeads, v -> cfg().chatHeads = v))
                .add(Option.toggle("Look up nicknames", "When someone with a nickname has no head, ask the server with /realname and remember the answer. Needs a rank that can use /realname. The reply is hidden. Answers to /realname you run yourself are always remembered.",
                        () -> cfg().autoRealname, v -> cfg().autoRealname = v))
                .add(Option.slider("Chat box opacity", "How solid the chat box background is: 100 is the full theme color, 0 is no background. Text always stays fully visible.", 0, 100,
                        () -> cfg().chatOpacity, v -> cfg().chatOpacity = v))
                .section("Size and position")
                .add(Option.slider("Width", "You can also drag the corner grip on the chat box.", 160, 600,
                        () -> cfg().boxWidth, v -> cfg().boxWidth = v))
                .add(Option.slider("Lines", "How many lines of chat are visible.", 3, 30,
                        () -> cfg().boxLines, v -> cfg().boxLines = v))
                .add(percent(Option.slider("Text size", "Size of chat messages in percent. Handy with a big GUI scale. "
                                + "This replaces Minecraft's Chat Text Size slider, which WindChat does not use.", 50, 150,
                        () -> cfg().chatTextSize, v -> cfg().chatTextSize = v)))
                .add(Option.button("Position", "Put the chat box back in the bottom left corner.", "Reset", () -> {
                    cfg().boxX = 2;
                    cfg().boxBottom = 40;
                })));

        pages.add(new Category("Tabs")
                .section("Tabs")
                .add(Option.toggle("Enable tabs", "Sort chat into tabs. When off everything goes to Main.",
                        () -> cfg().tabsEnabled, v -> cfg().tabsEnabled = v))
                .add(Option.toggle("Global", "Unfiltered view of everything.",
                        () -> cfg().showGlobalTab, v -> cfg().showGlobalTab = v))
                .add(Option.toggle("Clan", "Clan chat, like [TAG] name: message.",
                        () -> cfg().showClanTab, v -> cfg().showClanTab = v))
                .add(Option.toggle("Events", "Server event announcements.",
                        () -> cfg().showEventsTab, v -> cfg().showEventsTab = v))
                .add(Option.toggle("Deaths", "Kill feed and death messages.",
                        () -> cfg().showDeathsTab, v -> cfg().showDeathsTab = v))
                .add(Option.toggle("Mentions", "Messages that mention you or one of your trigger words.",
                        () -> cfg().showMentionsTab, v -> cfg().showMentionsTab = v))
                .section("When a tab is turned off")
                .add(Option.toggle("Keep clan chat out of Main", "Clan messages only show in Global.",
                        () -> cfg().filterClanFromMain, v -> cfg().filterClanFromMain = v))
                .add(Option.toggle("Keep deaths out of Main", "Death messages only show in Global.",
                        () -> cfg().filterDeathsFromMain, v -> cfg().filterDeathsFromMain = v))
                .add(Option.toggle("Keep events out of Main", "Event messages only show in Global.",
                        () -> cfg().filterEventsFromMain, v -> cfg().filterEventsFromMain = v))
                .section("Direct messages")
                .add(Option.toggle("DM tabs", "Open a tab for each player you message.",
                        () -> cfg().showDmsTab, v -> cfg().showDmsTab = v))
                .add(Option.toggle("Close idle DM tabs", "Hide a DM tab after 2.5 minutes without messages. Pinned tabs stay.",
                        () -> cfg().dmTabTimeoutEnabled, v -> cfg().dmTabTimeoutEnabled = v))
                .add(Option.stringList("Pinned DMs", "These players always have a tab.", "Player name",
                        () -> cfg().pinnedDmUsers)));

        pages.add(new Category("Notifications")
                .section("Ping me when")
                .add(Option.toggle("Sound", "Play the ping sound at all.",
                        () -> cfg().notifySound, v -> cfg().notifySound = v))
                .add(Option.toggle("Direct messages", "Someone sends you a DM.",
                        () -> cfg().notifyOnDM, v -> cfg().notifyOnDM = v))
                .add(Option.toggle("Mentions", "Your name or a trigger word shows up in chat. Also highlights the word.",
                        () -> cfg().notifyOnMention, v -> cfg().notifyOnMention = v))
                .add(Option.toggle("Events", "An event is 1 minute away, or starts (Fox Hunt, Labyrinth, Snowmen, Giant, Battle for Minewind).",
                        () -> cfg().notifyOnEvent, v -> cfg().notifyOnEvent = v))
                .section("Sounds")
                .add(Option.sound("Direct messages", "Click to pick any game or resource pack sound.",
                        () -> cfg().dmSound))
                .add(Option.sound("Mentions", "", () -> cfg().mentionSound))
                .add(Option.sound("Events", "", () -> cfg().eventSound))
                .add(Option.sound("Addon alerts", "Drops and other alerts from addons like Windfire.",
                        () -> cfg().addonSound))
                .add(Option.choice("Volume slider", "Which game volume slider also turns these sounds up or down.",
                        SOUND_SOURCES, () -> sourceLabel(cfg().soundSource), v -> cfg().soundSource = sourceName(v)))
                .section("Mentions")
                .add(Option.stringList("Trigger words", "Extra words that count as a mention. Your own name always does.", "Word",
                        () -> cfg().triggerWords)));

        pages.add(new Category("Filters")
                .section("Mute")
                .add(Option.stringList("Muted players", "Hide everything these players say.", "Player name",
                        () -> cfg().mutedPlayers))
                .add(Option.stringList("Muted clans", "Hide everything from these clan tags.", "TAG",
                        () -> cfg().mutedClans))
                .section("Hide server messages")
                .add(Option.toggle("Server-muted players", "Hide the heart messages shown for players you muted on the server.",
                        () -> cfg().filterHeartReplacement, v -> cfg().filterHeartReplacement = v))
                .add(Option.toggle("Welcome messages", "Hide \"Welcome ...!\" lines.",
                        () -> cfg().hideWelcome, v -> cfg().hideWelcome = v))
                .add(Option.toggle("Vote messages", "Hide /vote announcements.",
                        () -> cfg().hideVotes, v -> cfg().hideVotes = v))
                .add(Option.toggle("Sharpen messages", "Hide \"sharpened ... to +N!\" announcements.",
                        () -> cfg().hideSharpen, v -> cfg().hideSharpen = v))
                .section("Advanced")
                .add(regexFilters())
                .add(colorRules()));

        pages.add(new Category("Macros")
                .section("Macros")
                .add(Option.macroList("Key macros", "Press the key while playing to send the command or message. Click a key button, then press a key. Backspace clears it, Esc cancels.",
                        () -> cfg().macros))
                .section("Auto-post")
                .add(Option.toggle("Auto-post", "Send a message on a timer, for example a trade ad. The first one goes out one interval after you turn it on or join.",
                        () -> cfg().autoPostEnabled, v -> cfg().autoPostEnabled = v))
                .add(Option.slider("Interval", "Minutes between posts.", 1, 60,
                        () -> cfg().autoPostIntervalMinutes, v -> cfg().autoPostIntervalMinutes = v))
                .add(Option.wideText("Message", "What gets sent. Can also be a /command. You can set it with /wpost set 30m <message> too.", "Selling Chaos keys, /msg me",
                        () -> cfg().autoPostMessage, v -> cfg().autoPostMessage = v)));

        pages.addAll(extraPages);
        return pages;
    }

    private static Option regexFilters() {
        return Option.list("Regex filters", "Hide any message matching a pattern. Type it as: name = pattern", "name = pattern",
                () -> {
                    List<String> out = new ArrayList<>();
                    for (WindChatConfig.RegexFilterEntry e : cfg().regexFilters) out.add(e.id + " = " + e.pattern);
                    return out;
                },
                s -> {
                    int eq = s.indexOf('=');
                    WindChatConfig.RegexFilterEntry e = new WindChatConfig.RegexFilterEntry();
                    e.id = eq > 0 ? s.substring(0, eq).trim() : "filter" + (cfg().regexFilters.size() + 1);
                    e.pattern = eq > 0 ? s.substring(eq + 1).trim() : s.trim();
                    try {
                        java.util.regex.Pattern.compile(e.pattern);
                        cfg().regexFilters.add(e);
                    } catch (Exception bad) {
                    }
                },
                i -> cfg().regexFilters.remove(i));
    }

    private static Option colorRules() {
        return Option.list("Color rules", "Color messages by keyword. Type it as: keyword #ff8800 LINE (or WORD, or CLAN)", "keyword #ff8800 LINE",
                () -> {
                    List<String> out = new ArrayList<>();
                    for (WindChatConfig.ColorRule r : cfg().colorRules) {
                        out.add(r.keyword + " #" + String.valueOf(r.hexColor).replace("#", "") + " " + (r.scope == null ? "LINE" : r.scope));
                    }
                    return out;
                },
                s -> {
                    String[] parts = s.trim().split("\\s+");
                    if (parts.length < 2) return;
                    WindChatConfig.ColorRule r = new WindChatConfig.ColorRule();
                    String last = parts[parts.length - 1].toUpperCase();
                    boolean hasScope = last.equals("LINE") || last.equals("WORD") || last.equals("CLAN");
                    int colorIndex = hasScope ? parts.length - 2 : parts.length - 1;
                    if (colorIndex < 1) return;
                    r.scope = hasScope ? last : "LINE";
                    r.hexColor = parts[colorIndex].replace("#", "");
                    r.keyword = String.join(" ", java.util.Arrays.copyOfRange(parts, 0, colorIndex));
                    cfg().colorRules.add(r);
                },
                i -> cfg().colorRules.remove(i));
    }

    private static Option seconds(Option o) {
        o.format = v -> v == 0 ? "Instant" : v + "s";
        return o;
    }

    private static Option percent(Option o) {
        o.format = v -> v + "%";
        return o;
    }
}
