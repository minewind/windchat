package com.windfire.loottracker.command;

import com.mojang.brigadier.CommandDispatcher;
import com.windfire.loottracker.LootTrackerAddon;
import com.windfire.loottracker.config.LootTrackerConfig;
import java.util.Map;
import com.windfire.loottracker.features.KeyTypes;
import com.windfire.loottracker.storage.LootStorage;
import com.windfire.loottracker.storage.LegacyImporter;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

public class LootCommand {
    private final LootStorage storage;
    private final Runnable    reloadFn;

    public LootCommand(LootStorage storage, Runnable reloadFn) {
        this.storage  = storage;
        this.reloadFn = reloadFn;
    }

    public void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(
                ClientCommands.literal("wloot")

                        .then(ClientCommands.literal("keys")
                                .executes(ctx -> {
                                    msg(ctx.getSource(), "§6Key Open Counts:");
                                    for (String keyType : KeyTypes.ORDER) {
                                        long count = storage.getKeyCount(keyType);
                                        msg(ctx.getSource(),
                                                "  §e" + keyType + " §7→ §f" + count);
                                    }
                                    return 1;
                                }))

                        .then(ClientCommands.literal("stats")
                                .then(ClientCommands.argument("key",
                                                com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                                        .executes(ctx -> {
                                            String key = com.mojang.brigadier.arguments.StringArgumentType
                                                    .getString(ctx, "key");
                                            printStats(ctx.getSource(), resolveKeyType(key));
                                            return 1;
                                        })))

                        .then(ClientCommands.literal("reload")
                                .executes(ctx -> {
                                    reloadFn.run();
                                    msg(ctx.getSource(), "§a[Windfire] Config reloaded.");
                                    return 1;
                                }))

                        .then(ClientCommands.literal("recount")
                                .executes(ctx -> {
                                    msg(ctx.getSource(), "§e[Windfire] Recounting from drop records...");
                                    String result = storage.recount();
                                    for (String line : result.split("\\n")) {
                                        if (!line.isBlank()) msg(ctx.getSource(), "§7" + line.trim());
                                    }
                                    msg(ctx.getSource(), "§a[Windfire] Recount complete.");
                                    return 1;
                                }))

                        .then(ClientCommands.literal("import")
                                .executes(ctx -> {
                                    try {
                                        msg(ctx.getSource(), "§e[Windfire] Importing legacy drop files...");
                                        LegacyImporter importer = new LegacyImporter(
                                                com.windfire.loottracker.config.LootTrackerConfig.CONFIG_DIR,
                                                storage);
                                        String result = importer.importAll();
                                        msg(ctx.getSource(), "§a[Windfire] " + result);
                                    } catch (Exception e) {
                                        msg(ctx.getSource(), "§c[Windfire] Import failed: " + e.getMessage());
                                        e.printStackTrace();
                                    }
                                    return 1;
                                }))
        );
    }

    private void printStats(FabricClientCommandSource src, String keyType) {
        if (keyType == null) {
            msg(src, "§cUnknown key type. Use: chaos, jester, tempest, paradox, dimensional, inferno, origin");
            return;
        }

        long opens = storage.getKeyCount(keyType);
        msg(src, "§6" + keyType + " §7— §f" + opens + " opens");

        if (KeyTypes.JESTER.equals(keyType)) {
            printJesterStats(src, opens);
            return;
        }

        var allCounts = storage.essenceDropCounts(keyType);
        if (allCounts.isEmpty()) {
            msg(src, "  §7No essence drops recorded yet.");
            return;
        }

        String section = LootTrackerConfig.sectionFor(keyType);
        java.util.List<String> tracked = LootTrackerAddon.config.tracked_essences.getOrDefault(section, java.util.List.of());

        if (tracked.isEmpty()) {
            msg(src, "  §7(No tracked essences configured — showing top 15)");
            allCounts.entrySet().stream()
                    .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                    .limit(15)
                    .forEach(e -> {
                        double rate = opens > 0 ? (double) e.getValue() / opens * 100.0 : 0;
                        msg(src, String.format("  §e%s §7→ §f%d §7(%.2f%%)",
                                e.getKey(), e.getValue(), rate));
                    });
            return;
        }

        msg(src, "  §a── Tracked ──");
        boolean anyTracked = false;
        for (String trackedEntry : tracked) {
            String fullBase  = "Essence of " + trackedEntry;
            boolean isBaseName = !trackedEntry.matches(".+ [IVX]+$");

            long count = 0;
            for (var e : allCounts.entrySet()) {
                String dropName = e.getKey();
                if (isBaseName) {
                    if (dropName.equals(fullBase) || dropName.startsWith(fullBase + " ")) {
                        count += e.getValue();
                    }
                } else {
                    if (dropName.equalsIgnoreCase(fullBase)) {
                        count += e.getValue();
                    }
                }
            }

            anyTracked = true;
            if (count > 0) {
                double rate = (double) count / opens * 100.0;
                String label = isBaseName ? trackedEntry + " (all tiers)" : trackedEntry;
                msg(src, String.format("  §e%s §7→ §f%d §7(%.2f%%)", label, count, rate));
            } else {
                msg(src, String.format("  §e%s §7→ §80 drops", trackedEntry));
            }
        }
        if (!anyTracked) msg(src, "  §7None of your tracked essences have dropped yet.");
    }

    private void printJesterStats(FabricClientCommandSource src, long opens) {
        var buckets = new java.util.ArrayList<>(storage.getJesterSummary());
        if (buckets.isEmpty()) {
            msg(src, "  §7No Jester drops recorded yet.");
            return;
        }
        buckets.sort(java.util.Comparator.comparingLong(b -> -b.count));
        msg(src, "  §7(showing top 20 by count)");
        int shown = 0;
        for (var bucket : buckets) {
            if (shown++ >= 20) break;
            double rate = opens > 0 ? (double) bucket.count / opens * 100.0 : 0;
            String soulStr = bucket.soulType.isBlank()
                    ? "+" + bucket.soulCount
                    : "+" + bucket.soulCount + " " + bucket.soulType;
            msg(src, String.format("  §e%s %s %s §7→ §f%d §7(%.2f%%)",
                    bucket.itemId,
                    soulStr,
                    bucket.hasMending ? "§aMending" : "§cno Mending",
                    bucket.count,
                    rate));
        }
    }

    private static String resolveKeyType(String input) {
        if (input == null) return null;
        return switch (input.trim().toLowerCase()) {
            case "chaos"       -> KeyTypes.CHAOS;
            case "jester"      -> KeyTypes.JESTER;
            case "tempest"     -> KeyTypes.TEMPEST;
            case "paradox"     -> KeyTypes.PARADOX;
            case "dimensional" -> KeyTypes.DIMENSIONAL;
            case "inferno"     -> KeyTypes.INFERNO;
            case "origin"      -> KeyTypes.ORIGIN;
            default            -> {
                for (String kt : KeyTypes.TRACKED) {
                    if (kt.toLowerCase().contains(input.toLowerCase())) yield kt;
                }
                yield null;
            }
        };
    }

    private static void msg(FabricClientCommandSource src, String text) {
        src.sendFeedback(Component.literal(text));
    }
}
