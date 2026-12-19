package com.windfire.loottracker.storage;

import com.windfire.loottracker.features.KeyTypes;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public class LegacyImporter {
    private static final Pattern KEYS_OPENED  = Pattern.compile("^Keys Opened:\\s*(\\d+)");
    private static final Pattern ESSENCE_LINE = Pattern.compile("^(Essence of .+) x(\\d+)$");
    private static final Pattern ITEM_HEADER  = Pattern.compile("^(.+) \\((\\w+)\\)$");
    private static final Pattern ENCHANT_LINE = Pattern.compile("^\\s+- (.+)$");
    private static final Pattern ESSENCE_LORE = Pattern.compile("^\\s+- (.+)$");
    private static final Pattern SOULS_LINE   = Pattern.compile("^\\s+Souls: (\\d+)(.*)$");

    private static final String LEGACY_TIMESTAMP = "1970-01-01T00:00:00Z";

    private final Path           dir;
    private final LootStorage    storage;

    public LegacyImporter(Path configDir, LootStorage storage) {
        this.dir     = configDir;
        this.storage = storage;
    }

    public String importAll() {
        int essenceCount = 0;
        int gearCount    = 0;
        int skipCount    = 0;

        for (String keyType : KeyTypes.TRACKED) {
            String fileName = legacyFileName(keyType);
            Path file = dir.resolve(fileName);
            if (!file.toFile().exists()) continue;

            ImportResult result = importFile(file, keyType);
            essenceCount += result.essences;
            gearCount    += result.gear;
            skipCount    += result.skipped;
        }

        return String.format(
                "Import complete — %d essence records, %d gear records imported. %d skipped (already present).",
                essenceCount, gearCount, skipCount);
    }

    private ImportResult importFile(Path file, String keyType) {
        int essences = 0, gear = 0, skipped = 0;

        List<LootStorage.DropRecord> existing = storage.getDropsForKey(keyType);
        Set<String> existingKeys = new HashSet<>();
        for (LootStorage.DropRecord r : existing) {
            existingKeys.add(dedupeKey(r));
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(file.toFile()))) {
            String line;
            long keyCount = 0;

            List<String> block = new ArrayList<>();

            while ((line = reader.readLine()) != null) {
                line = line.replace("\r", "");

                Matcher km = KEYS_OPENED.matcher(line);
                if (km.matches()) {
                    keyCount = Long.parseLong(km.group(1));
                    continue;
                }

                Matcher em = ESSENCE_LINE.matcher(line);
                if (em.matches()) {
                    String essenceName = em.group(1);
                    int    count       = Integer.parseInt(em.group(2));
                    String dk = "essence|" + essenceName;
                    if (!existingKeys.contains(dk)) {
                        LootStorage.DropRecord rec = new LootStorage.DropRecord();
                        rec.timestamp   = LEGACY_TIMESTAMP;
                        rec.type        = "essence";
                        rec.keyCount    = keyCount;
                        rec.essenceName = essenceName;
                        rec.count       = count;
                        appendLegacy(keyType, rec);
                        existingKeys.add(dk);
                        essences += count;
                    } else {
                        skipped++;
                    }
                    continue;
                }

                Matcher hm = ITEM_HEADER.matcher(line);
                if (hm.matches()) {
                    if (!block.isEmpty()) {
                        ImportResult r = processGearBlock(block, keyType, keyCount,
                                existingKeys, KeyTypes.JESTER.equals(keyType));
                        gear    += r.gear;
                        skipped += r.skipped;
                    }
                    block.clear();
                    block.add(line);
                    continue;
                }

                if (!block.isEmpty()) {
                    block.add(line);
                }
            }

            if (!block.isEmpty()) {
                ImportResult r = processGearBlock(block, keyType, keyCount,
                        existingKeys, KeyTypes.JESTER.equals(keyType));
                gear    += r.gear;
                skipped += r.skipped;
            }
        } catch (IOException e) {
            System.err.println("[Windfire] Import failed for " + file.getFileName()
                    + ": " + e.getMessage());
        }

        return new ImportResult(essences, gear, skipped);
    }

    private ImportResult processGearBlock(List<String> block, String keyType,
                                          long keyCount, Set<String> existing,
                                          boolean isJester) {
        if (block.isEmpty()) return new ImportResult(0, 0, 0);

        Matcher hm = ITEM_HEADER.matcher(block.get(0));
        if (!hm.matches()) return new ImportResult(0, 0, 0);

        String displayName = hm.group(1).trim();
        String itemId      = hm.group(2).trim();

        List<String> enchants  = new ArrayList<>();
        List<String> essences  = new ArrayList<>();
        int    soulCount = 0;
        String soulType  = "";
        String section   = "";

        for (int i = 1; i < block.size(); i++) {
            String l = block.get(i).trim();
            if (l.equals("Enchants:"))  { section = "enchants"; continue; }
            if (l.equals("Essence:"))   { section = "essences"; continue; }
            if (l.startsWith("Souls:")) {
                String soulPart = l.substring("Souls:".length()).trim();
                String[] parts = soulPart.split("\\s+", 2);
                try { soulCount = Integer.parseInt(parts[0]); } catch (NumberFormatException ignored) {}
                soulType = parts.length > 1 ? parts[1].trim() : "";
                continue;
            }
            Matcher lm = ENCHANT_LINE.matcher(block.get(i));
            if (lm.matches()) {
                String entry = lm.group(1).trim();
                if ("enchants".equals(section)) enchants.add(entry);
                else if ("essences".equals(section)) essences.add(entry);
            }
        }

        String dk = "gear|" + itemId + "|" + soulCount + "|" + soulType
                + "|" + String.join(",", essences);
        if (existing.contains(dk)) return new ImportResult(0, 0, 1);

        LootStorage.DropRecord rec = new LootStorage.DropRecord();
        rec.timestamp   = LEGACY_TIMESTAMP;
        rec.type        = "gear";
        rec.keyCount    = keyCount;
        rec.displayName = displayName;
        rec.itemId      = itemId;
        rec.soulCount   = soulCount;
        rec.soulType    = soulType;
        rec.hasMending  = enchants.stream()
                .anyMatch(e -> e.toLowerCase().startsWith("mending"));
        rec.essences    = essences;
        for (String ench : enchants) {
            String[] parts = ench.split("\\s+");
            if (parts.length >= 2) {
                String name = String.join(" ", Arrays.copyOf(parts, parts.length - 1))
                        .toLowerCase().replace("_", " ");
                try { rec.enchants.put(name, Integer.parseInt(parts[parts.length - 1])); }
                catch (NumberFormatException e) { rec.enchants.put(name, 1); }
            }
        }

        if (isJester) {
            com.windfire.loottracker.features.GearData gd =
                    new com.windfire.loottracker.features.GearData(itemId);
            gd.displayName = displayName;
            gd.soulCount   = soulCount;
            gd.soulType    = soulType;
            gd.essences.addAll(essences);
            rec.enchants.forEach(gd.enchants::put);
            storage.recordJesterDrop(gd, keyCount);
        } else {
            appendLegacy(keyType, rec);
        }

        existing.add(dk);
        return new ImportResult(0, 1, 0);
    }

    private void appendLegacy(String keyType, LootStorage.DropRecord rec) {
        if (KeyTypes.JESTER.equals(keyType)) return;
        storage.appendLegacyRecord(keyType, rec);
    }

    private String dedupeKey(LootStorage.DropRecord r) {
        if ("essence".equals(r.type)) return "essence|" + r.essenceName;
        return "gear|" + r.itemId + "|" + r.soulCount + "|" + r.soulType
                + "|" + String.join(",", r.essences);
    }

    private static String legacyFileName(String keyType) {
        return keyType.toLowerCase().replace(" ", "_") + "_drops.txt";
    }

    private record ImportResult(int essences, int gear, int skipped) {}
}
