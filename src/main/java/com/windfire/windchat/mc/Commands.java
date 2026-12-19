package com.windfire.windchat.mc;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.windfire.windchat.WindChatClient;
import com.windfire.windchat.config.WindChatConfig;
import com.windfire.windchat.config.WindChatConfig.ChatMacro;
import com.windfire.windchat.config.WindChatConfig.ColorRule;
import com.windfire.windchat.config.WindChatConfig.RegexFilterEntry;
import com.windfire.windchat.core.Rules;
import com.windfire.windchat.core.Tab;
import com.windfire.windchat.core.Tabs;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.multiplayer.PlayerInfo;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.regex.Pattern;

public class Commands {
    private static WindChatConfig cfg() {
        return WindChatClient.config;
    }

    private static void say(String text) {
        Game.tell("[WindChat] " + text);
    }

    private static void saved() {
        cfg().save();
        Rules.configChanged();
        Tabs.version++;
    }

    private static String arg(CommandContext<FabricClientCommandSource> ctx, String name) {
        return StringArgumentType.getString(ctx, name);
    }

    public static void register(CommandDispatcher<FabricClientCommandSource> d) {
        d.register(ClientCommands.literal("wconfig").executes(ctx -> {
            WindChatClient.openSettings();
            return 1;
        }));
        d.register(ClientCommands.literal("windchat")
                .executes(ctx -> {
                    WindChatClient.openSettings();
                    return 1;
                })
                .then(ClientCommands.literal("clear").executes(ctx -> {
                    Tabs.clear();
                    return 1;
                }))
                .then(ClientCommands.literal("reload").executes(ctx -> {
                    WindChatClient.reload();
                    say("Config reloaded.");
                    return 1;
                })));

        registerMute(d);
        registerTabs(d);
        registerFilters(d);
        registerColors(d);
        registerMacros(d);
        registerNotify(d);
        registerPost(d);
    }

    private static void registerMute(CommandDispatcher<FabricClientCommandSource> d) {
        d.register(ClientCommands.literal("wmute")
                .then(ClientCommands.literal("clan")
                        .then(ClientCommands.argument("tag", StringArgumentType.word()).executes(ctx -> {
                            String tag = arg(ctx, "tag");
                            say(addTo(cfg().mutedClans, tag) ? "Muted clan " + tag + "." : tag + " is already muted.");
                            return 1;
                        })))
                .then(ClientCommands.argument("player", StringArgumentType.word()).suggests(onlinePlayers())
                        .executes(ctx -> {
                            String player = arg(ctx, "player");
                            say(addTo(cfg().mutedPlayers, player) ? "Muted " + player + "." : player + " is already muted.");
                            return 1;
                        })));

        d.register(ClientCommands.literal("wunmute")
                .then(ClientCommands.literal("clan")
                        .then(ClientCommands.argument("tag", StringArgumentType.word()).suggests(listed(() -> cfg().mutedClans))
                                .executes(ctx -> {
                                    String tag = arg(ctx, "tag");
                                    say(removeFrom(cfg().mutedClans, tag) ? "Unmuted clan " + tag + "." : tag + " is not muted.");
                                    return 1;
                                })))
                .then(ClientCommands.argument("player", StringArgumentType.word()).suggests(listed(() -> cfg().mutedPlayers))
                        .executes(ctx -> {
                            String player = arg(ctx, "player");
                            say(removeFrom(cfg().mutedPlayers, player) ? "Unmuted " + player + "." : player + " is not muted.");
                            return 1;
                        })));
    }

    private static boolean addTo(List<String> list, String value) {
        for (String s : list) if (s.equalsIgnoreCase(value)) return false;
        list.add(value);
        saved();
        return true;
    }

    private static boolean removeFrom(List<String> list, String value) {
        boolean removed = list.removeIf(s -> s.equalsIgnoreCase(value));
        if (removed) saved();
        return removed;
    }

    private static final List<String> TAB_WORDS = List.of(
            "main", "global", "clan", "events", "deaths", "mentions", "dms", "pin", "unpin");

    private static void registerTabs(CommandDispatcher<FabricClientCommandSource> d) {
        LiteralArgumentBuilder<FabricClientCommandSource> wtab = ClientCommands.literal("wtab");

        wtab.then(ClientCommands.literal("main").executes(ctx -> switchTo("main")));
        wtab.then(tabSwitch("global", "Global", v -> cfg().showGlobalTab = v));
        wtab.then(tabSwitch("clan", "Clan", v -> cfg().showClanTab = v));
        wtab.then(tabSwitch("events", "Events", v -> cfg().showEventsTab = v));
        wtab.then(tabSwitch("deaths", "Deaths", v -> cfg().showDeathsTab = v));
        wtab.then(tabSwitch("mentions", "Mentions", v -> cfg().showMentionsTab = v));
        wtab.then(ClientCommands.literal("dms")
                .then(ClientCommands.literal("on").executes(ctx -> setTab("DM tabs", v -> cfg().showDmsTab = v, true)))
                .then(ClientCommands.literal("off").executes(ctx -> setTab("DM tabs", v -> cfg().showDmsTab = v, false))));

        wtab.then(ClientCommands.literal("pin")
                .then(ClientCommands.argument("player", StringArgumentType.word()).suggests(onlinePlayers())
                        .executes(ctx -> {
                            String name = arg(ctx, "player");
                            if (Tabs.isPinned(name)) {
                                say(name + " is already pinned.");
                            } else {
                                cfg().pinnedDmUsers.add(name);
                                saved();
                                Tabs.openDm(name);
                                say("Pinned " + name + ". Their DM tab stays open.");
                            }
                            return 1;
                        })));
        wtab.then(ClientCommands.literal("unpin")
                .then(ClientCommands.argument("player", StringArgumentType.word()).suggests(listed(() -> cfg().pinnedDmUsers))
                        .executes(ctx -> {
                            String name = arg(ctx, "player");
                            say(removeFrom(cfg().pinnedDmUsers, name) ? "Unpinned " + name + "." : name + " is not pinned.");
                            return 1;
                        })));

        wtab.then(ClientCommands.argument("player", StringArgumentType.word()).suggests(onlinePlayers())
                .executes(ctx -> {
                    String name = arg(ctx, "player");
                    if (TAB_WORDS.contains(name.toLowerCase(Locale.ROOT))) {
                        say(name + " is a tab name, not a player.");
                        return 0;
                    }
                    Tab open = findDm(name);
                    if (open != null) {
                        if (Tabs.isPinned(name)) {
                            say(name + " is pinned. Use /wtab unpin " + name + " to close it.");
                        } else {
                            Tabs.closeDm(open);
                            say("Closed the DM tab for " + name + ".");
                        }
                    } else {
                        if (!cfg().showDmsTab) {
                            say("DM tabs are off. Turn them on with /wtab dms on.");
                            return 0;
                        }
                        Tabs.switchTo(Tabs.openDm(name));
                    }
                    return 1;
                }));
        d.register(wtab);
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> tabSwitch(String id, String label, Consumer<Boolean> set) {
        return ClientCommands.literal(id)
                .executes(ctx -> switchTo(id))
                .then(ClientCommands.literal("on").executes(ctx -> setTab(label + " tab", set, true)))
                .then(ClientCommands.literal("off").executes(ctx -> setTab(label + " tab", set, false)));
    }

    private static int setTab(String label, Consumer<Boolean> set, boolean on) {
        set.accept(on);
        saved();
        say(label + (on ? " on." : " off."));
        return 1;
    }

    private static int switchTo(String id) {
        for (Tab t : Tabs.visible()) {
            if (t.id.equals(id)) {
                Tabs.switchTo(t);
                return 1;
            }
        }
        say("That tab is off. Turn it on with /wtab " + id + " on.");
        return 0;
    }

    private static Tab findDm(String name) {
        for (Tab t : Tabs.visible()) {
            if (t.kind == Tab.Kind.DM && t.label.equalsIgnoreCase(name)) return t;
        }
        return null;
    }

    private static void registerFilters(CommandDispatcher<FabricClientCommandSource> d) {
        d.register(ClientCommands.literal("wfilter")
                .then(ClientCommands.literal("add")
                        .then(ClientCommands.argument("name", StringArgumentType.word())
                                .then(ClientCommands.argument("regex", StringArgumentType.greedyString()).executes(ctx -> {
                                    String name = arg(ctx, "name").replace('-', ' ');
                                    String regex = arg(ctx, "regex");
                                    try {
                                        Pattern.compile(regex);
                                    } catch (Exception e) {
                                        say("That regex doesn't work: " + e.getMessage().lines().findFirst().orElse(""));
                                        return 0;
                                    }
                                    cfg().regexFilters.removeIf(f -> name.equalsIgnoreCase(f.id));
                                    RegexFilterEntry entry = new RegexFilterEntry();
                                    entry.id = name;
                                    entry.pattern = regex;
                                    cfg().regexFilters.add(entry);
                                    saved();
                                    say("Filter " + name + " added: " + regex);
                                    return 1;
                                }))))
                .then(ClientCommands.literal("remove")
                        .then(ClientCommands.argument("name", StringArgumentType.word()).executes(ctx -> {
                            String name = arg(ctx, "name").replace('-', ' ');
                            boolean removed = cfg().regexFilters.removeIf(f -> name.equalsIgnoreCase(f.id));
                            if (removed) saved();
                            say(removed ? "Removed filter " + name + "." : "No filter called " + name + ".");
                            return 1;
                        })))
                .then(ClientCommands.literal("list").executes(ctx -> {
                    if (cfg().regexFilters.isEmpty()) say("No filters.");
                    for (RegexFilterEntry f : cfg().regexFilters) say(f.id + ": " + f.pattern);
                    return 1;
                })));

        d.register(ClientCommands.literal("wtrigger")
                .then(ClientCommands.literal("add")
                        .then(ClientCommands.argument("word", StringArgumentType.greedyString()).executes(ctx -> {
                            String word = arg(ctx, "word").trim();
                            say(addTo(cfg().triggerWords, word) ? "Trigger word added: " + word : word + " is already a trigger word.");
                            return 1;
                        })))
                .then(ClientCommands.literal("remove")
                        .then(ClientCommands.argument("word", StringArgumentType.greedyString()).suggests(listed(() -> cfg().triggerWords))
                                .executes(ctx -> {
                                    String word = arg(ctx, "word").trim();
                                    say(removeFrom(cfg().triggerWords, word) ? "Removed " + word + "." : word + " is not a trigger word.");
                                    return 1;
                                })))
                .then(ClientCommands.literal("list").executes(ctx -> {
                    say(cfg().triggerWords.isEmpty() ? "No trigger words." : "Trigger words: " + String.join(", ", cfg().triggerWords));
                    return 1;
                })));
    }

    private static void registerColors(CommandDispatcher<FabricClientCommandSource> d) {
        d.register(ClientCommands.literal("wcolor")
                .then(ClientCommands.literal("add")
                        .then(ClientCommands.argument("keyword", StringArgumentType.word())
                                .then(ClientCommands.argument("color and scope", StringArgumentType.greedyString())
                                        .executes(ctx -> {
                                            String keyword = arg(ctx, "keyword").replace('-', ' ');
                                            String[] parts = arg(ctx, "color and scope").trim().split("\\s+");
                                            String hex = parts[0].replace("#", "");
                                            String scope = parts.length > 1 ? parts[1].toUpperCase(Locale.ROOT) : "";
                                            if (!hex.matches("[0-9a-fA-F]{6}")) {
                                                say("Colors look like #FF8800.");
                                                return 0;
                                            }
                                            if (!List.of("LINE", "WORD", "CLAN").contains(scope)) {
                                                say("Scope must be LINE, WORD or CLAN, like /wcolor add dove #FF88CC WORD.");
                                                return 0;
                                            }
                                            cfg().colorRules.removeIf(r -> keyword.equalsIgnoreCase(r.keyword));
                                            ColorRule rule = new ColorRule();
                                            rule.keyword = keyword;
                                            rule.hexColor = hex;
                                            rule.scope = scope;
                                            cfg().colorRules.add(rule);
                                            saved();
                                            say("Color rule added: " + keyword + " #" + hex + " " + scope);
                                            return 1;
                                        }))))
                .then(ClientCommands.literal("remove")
                        .then(ClientCommands.argument("keyword", StringArgumentType.word()).executes(ctx -> {
                            String keyword = arg(ctx, "keyword").replace('-', ' ');
                            boolean removed = cfg().colorRules.removeIf(r -> keyword.equalsIgnoreCase(r.keyword));
                            if (removed) saved();
                            say(removed ? "Removed the rule for " + keyword + "." : "No color rule for " + keyword + ".");
                            return 1;
                        })))
                .then(ClientCommands.literal("list").executes(ctx -> {
                    if (cfg().colorRules.isEmpty()) say("No color rules.");
                    for (ColorRule r : cfg().colorRules) say(r.keyword + ": #" + r.hexColor + " " + r.scope);
                    return 1;
                })));
    }

    private static void registerMacros(CommandDispatcher<FabricClientCommandSource> d) {
        d.register(ClientCommands.literal("wmacro")
                .then(ClientCommands.literal("set")
                        .then(ClientCommands.argument("key", StringArgumentType.word())
                                .then(ClientCommands.argument("command", StringArgumentType.greedyString()).executes(ctx -> {
                                    String key = keyName(arg(ctx, "key"));
                                    if (key == null) {
                                        say("Unknown key " + arg(ctx, "key") + ". Try F6, NUMPAD7, G or 5.");
                                        return 0;
                                    }
                                    cfg().macros.removeIf(m -> key.equals(m.key));
                                    ChatMacro macro = new ChatMacro();
                                    macro.key = key;
                                    macro.command = arg(ctx, "command");
                                    cfg().macros.add(macro);
                                    saved();
                                    say("Macro set: " + Macros.keyLabel(key) + " sends " + macro.command);
                                    return 1;
                                }))))
                .then(ClientCommands.literal("clear")
                        .then(ClientCommands.argument("key", StringArgumentType.word()).executes(ctx -> {
                            String key = keyName(arg(ctx, "key"));
                            boolean removed = key != null && cfg().macros.removeIf(m -> key.equals(m.key));
                            if (removed) saved();
                            say(removed ? "Cleared the macro on " + Macros.keyLabel(key) + "." : "No macro on that key.");
                            return 1;
                        })))
                .then(ClientCommands.literal("list").executes(ctx -> {
                    if (cfg().macros.isEmpty()) say("No macros.");
                    for (ChatMacro m : cfg().macros) say(Macros.keyLabel(m.key) + ": " + m.command);
                    return 1;
                })));
    }

    static String keyName(String typed) {
        String t = typed.trim().toLowerCase(Locale.ROOT);
        String name;
        if (t.startsWith("key.")) {
            name = t;
        } else if (t.matches("\\d{2,3}")) {
            name = WindChatConfig.oldKeyName(Integer.parseInt(t));
        } else if (t.matches("(numpad|kp|keypad)\\d")) {
            name = "key.keyboard.keypad." + t.charAt(t.length() - 1);
        } else {
            name = "key.keyboard." + t;
        }
        if (name == null || name.isEmpty()) return null;
        try {
            InputConstants.Key key = InputConstants.getKey(name);
            return key.getType() == InputConstants.Type.KEYBOARD && key.getValue() >= 0 ? name : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static void registerNotify(CommandDispatcher<FabricClientCommandSource> d) {
        d.register(ClientCommands.literal("wtimestamp")
                .then(ClientCommands.literal("off").executes(ctx -> timestamps("OFF", "Timestamps off.")))
                .then(ClientCommands.literal("12h").executes(ctx -> timestamps("12H", "Timestamps set to 12 hour.")))
                .then(ClientCommands.literal("24h").executes(ctx -> timestamps("24H", "Timestamps set to 24 hour."))));

        d.register(ClientCommands.literal("wnotify")
                .then(onOff("dm", "DM pings", v -> cfg().notifyOnDM = v))
                .then(onOff("mention", "Mention pings", v -> cfg().notifyOnMention = v))
                .then(onOff("event", "Event pings", v -> cfg().notifyOnEvent = v))
                .then(onOff("sound", "Notification sound", v -> cfg().notifySound = v)));
    }

    private static int timestamps(String mode, String text) {
        cfg().timestampMode = mode;
        saved();
        say(text);
        return 1;
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> onOff(String id, String label, Consumer<Boolean> set) {
        return ClientCommands.literal(id)
                .then(ClientCommands.literal("on").executes(ctx -> setTab(label, set, true)))
                .then(ClientCommands.literal("off").executes(ctx -> setTab(label, set, false)));
    }

    private static void registerPost(CommandDispatcher<FabricClientCommandSource> d) {
        d.register(ClientCommands.literal("wpost")
                .executes(ctx -> postStatus())
                .then(ClientCommands.literal("status").executes(ctx -> postStatus()))
                .then(ClientCommands.literal("set")
                        .then(ClientCommands.argument("interval", StringArgumentType.word())
                                .suggests((ctx, b) -> {
                                    for (String s : List.of("5m", "10m", "15m", "30m", "1h")) b.suggest(s);
                                    return b.buildFuture();
                                })
                                .then(ClientCommands.argument("message", StringArgumentType.greedyString()).executes(ctx -> {
                                    int minutes = parseMinutes(arg(ctx, "interval"));
                                    if (minutes < 1) {
                                        say("Interval must be like 30m, 1h or 45 (1 to 60 minutes).");
                                        return 0;
                                    }
                                    cfg().autoPostIntervalMinutes = minutes;
                                    cfg().autoPostMessage = stripQuotes(arg(ctx, "message"));
                                    cfg().autoPostEnabled = true;
                                    saved();
                                    say("Auto-post set: every " + minutes + " min.");
                                    return 1;
                                }))))
                .then(ClientCommands.literal("on").executes(ctx -> {
                    if (cfg().autoPostMessage.isBlank()) {
                        say("No message yet. Use /wpost set 30m <message>.");
                        return 0;
                    }
                    cfg().autoPostEnabled = true;
                    saved();
                    say("Auto-post on, every " + cfg().autoPostIntervalMinutes + " min.");
                    return 1;
                }))
                .then(ClientCommands.literal("off").executes(ctx -> {
                    cfg().autoPostEnabled = false;
                    saved();
                    say("Auto-post off.");
                    return 1;
                }))
                .then(ClientCommands.literal("remove").executes(ctx -> {
                    cfg().autoPostEnabled = false;
                    cfg().autoPostMessage = "";
                    saved();
                    say("Auto-post removed.");
                    return 1;
                })));
    }

    private static int postStatus() {
        if (!cfg().autoPostEnabled || cfg().autoPostMessage.isBlank()) {
            say("Auto-post is off. Use /wpost set 30m <message>.");
        } else {
            long left = Macros.minutesUntilPost();
            say("Auto-post every " + cfg().autoPostIntervalMinutes + " min"
                    + (left >= 0 ? ", next in " + left + " min" : "") + ": " + cfg().autoPostMessage);
        }
        return 1;
    }

    static int parseMinutes(String s) {
        try {
            String lower = s.toLowerCase(Locale.ROOT).trim();
            int minutes;
            if (lower.endsWith("h")) minutes = Integer.parseInt(lower.substring(0, lower.length() - 1)) * 60;
            else if (lower.endsWith("m")) minutes = Integer.parseInt(lower.substring(0, lower.length() - 1));
            else minutes = Integer.parseInt(lower);
            return minutes >= 1 && minutes <= 60 ? minutes : -1;
        } catch (Exception e) {
            return -1;
        }
    }

    private static String stripQuotes(String s) {
        s = s.strip();
        if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"")) s = s.substring(1, s.length() - 1);
        return s;
    }

    private static SuggestionProvider<FabricClientCommandSource> onlinePlayers() {
        return (ctx, b) -> {
            var connection = Game.mc().getConnection();
            if (connection != null) {
                String typed = b.getRemainingLowerCase();
                for (PlayerInfo info : connection.getOnlinePlayers()) {
                    String name = info.getProfile().name();
                    if (name.toLowerCase(Locale.ROOT).startsWith(typed)) b.suggest(name);
                }
            }
            return b.buildFuture();
        };
    }

    private static SuggestionProvider<FabricClientCommandSource> listed(java.util.function.Supplier<List<String>> list) {
        return (ctx, b) -> {
            String typed = b.getRemainingLowerCase();
            for (String s : list.get()) if (s.toLowerCase(Locale.ROOT).startsWith(typed)) b.suggest(s);
            return b.buildFuture();
        };
    }
}
