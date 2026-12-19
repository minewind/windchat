package com.windfire.loottracker.storage;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import com.windfire.loottracker.config.LootTrackerConfig;
import com.windfire.loottracker.features.GearData;
import com.windfire.loottracker.features.KeyTypes;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;

public class LootStorage {
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .create();

    private static final int JESTER_RECENT_MAX = 200;

    private final Path dir = LootTrackerConfig.CONFIG_DIR;

    private final Map<String, Long> keyCounts = new LinkedHashMap<>();

    public long getKeyCount(String keyType) {
        return keyCounts.getOrDefault(keyType, 0L);
    }

    public long incrementKeyCount(String keyType) {
        long next = keyCounts.getOrDefault(keyType, 0L) + 1L;
        keyCounts.put(keyType, next);
        saveKeyCounts();
        return next;
    }

    public static class DropRecord {
        public String timestamp;
        public String type;
        public long   keyCount;
        public String essenceName;
        public long   count = 1;
        public String displayName;
        public String itemId;
        public int    soulCount;
        public String soulType;
        public boolean hasMending;
        public List<String> essences = new ArrayList<>();
        public Map<String, Integer> enchants = new LinkedHashMap<>();
    }

    public void recordEssenceDrop(String keyType, String essenceName, long keyCount) {
        DropRecord rec = new DropRecord();
        rec.timestamp  = Instant.now().toString();
        rec.type       = "essence";
        rec.keyCount   = keyCount;
        rec.essenceName = essenceName;
        appendDropRecord(dropsFileFor(keyType), rec);
    }

    public void appendLegacyRecord(String keyType, DropRecord record) {
        appendDropRecord(dropsFileFor(keyType), record);
    }

    public void recordGearDrop(String keyType, GearData gear, long keyCount) {
        DropRecord rec  = new DropRecord();
        rec.timestamp   = Instant.now().toString();
        rec.type        = "gear";
        rec.keyCount    = keyCount;
        rec.displayName = gear.displayName;
        rec.itemId      = gear.itemId;
        rec.soulCount   = gear.soulCount;
        rec.soulType    = gear.soulType;
        rec.hasMending  = gear.hasMending();
        rec.essences    = new ArrayList<>(gear.essences);
        rec.enchants    = new LinkedHashMap<>(gear.enchants);
        appendDropRecord(dropsFileFor(keyType), rec);
    }

    public static class JesterBucket {
        public String  itemId;
        public int     soulCount;
        public String  soulType;
        public boolean hasMending;
        public long    count;

        public String key() {
            return itemId + "|" + soulCount + "|" + soulType + "|" + hasMending;
        }
    }

    private final Map<String, JesterBucket> jesterSummary = new LinkedHashMap<>();
    private final ArrayDeque<DropRecord>    jesterRecent  = new ArrayDeque<>();

    public void recordJesterDrop(GearData gear, long keyCount) {
        JesterBucket bucket = new JesterBucket();
        bucket.itemId     = gear.itemId;
        bucket.soulCount  = gear.soulCount;
        bucket.soulType   = gear.soulType;
        bucket.hasMending = gear.hasMending();
        bucket.count      = 1;

        jesterSummary.merge(bucket.key(), bucket,
                (existing, incoming) -> { existing.count++; return existing; });

        DropRecord rec  = new DropRecord();
        rec.timestamp   = Instant.now().toString();
        rec.type        = "gear";
        rec.keyCount    = keyCount;
        rec.displayName = gear.displayName;
        rec.itemId      = gear.itemId;
        rec.soulCount   = gear.soulCount;
        rec.soulType    = gear.soulType;
        rec.hasMending  = gear.hasMending();
        rec.essences    = new ArrayList<>(gear.essences);
        rec.enchants    = new LinkedHashMap<>(gear.enchants);

        jesterRecent.addLast(rec);
        while (jesterRecent.size() > JESTER_RECENT_MAX) jesterRecent.pollFirst();

        saveJester();
    }

    public Collection<JesterBucket> getJesterSummary() {
        return Collections.unmodifiableCollection(jesterSummary.values());
    }

    public List<DropRecord> getJesterRecent() {
        return new ArrayList<>(jesterRecent);
    }

    public void load() {
        try { Files.createDirectories(dir); } catch (IOException e) {  }
        loadKeyCounts();
        loadJester();
    }

    private void loadKeyCounts() {
        Path file = dir.resolve("key_counts.json");
        if (!file.toFile().exists()) {
            migrateFromProperties();
            return;
        }
        try (Reader r = new FileReader(file.toFile())) {
            Type type = new TypeToken<Map<String, Long>>(){}.getType();
            Map<String, Long> loaded = GSON.fromJson(r, type);
            if (loaded != null) keyCounts.putAll(loaded);
        } catch (Exception e) {
            System.err.println("[Windfire] Failed to load key_counts.json: " + e.getMessage());
        }
    }

    private void saveKeyCounts() {
        writeJson(dir.resolve("key_counts.json"), keyCounts);
    }

    private void migrateFromProperties() {
        Path propsFile = dir.getParent().resolve("key_counts.properties");
        if (!propsFile.toFile().exists()) return;
        try {
            Properties props = new Properties();
            try (FileInputStream fis = new FileInputStream(propsFile.toFile())) {
                props.load(fis);
            }
            for (String key : props.stringPropertyNames()) {
                String name = key.replace("\\ ", " ");
                try {
                    keyCounts.put(name, Long.parseLong(props.getProperty(key)));
                } catch (NumberFormatException ignored) {}
            }
            saveKeyCounts();
            System.out.println("[Windfire] Migrated key counts from key_counts.properties.");
        } catch (Exception e) {
            System.err.println("[Windfire] Failed to migrate key counts: " + e.getMessage());
        }
    }

    private void loadJester() {
        Path summaryFile = dir.resolve("jester_summary.json");
        if (summaryFile.toFile().exists()) {
            try (Reader r = new FileReader(summaryFile.toFile())) {
                Type type = new TypeToken<List<JesterBucket>>(){}.getType();
                List<JesterBucket> buckets = GSON.fromJson(r, type);
                if (buckets != null) {
                    for (JesterBucket b : buckets) {
                        jesterSummary.put(b.key(), b);
                    }
                }
            } catch (Exception e) {
                System.err.println("[Windfire] Failed to load jester_summary.json: " + e.getMessage());
            }
        }
        Path recentFile = dir.resolve("jester_recent.json");
        if (recentFile.toFile().exists()) {
            try (Reader r = new FileReader(recentFile.toFile())) {
                Type type = new TypeToken<List<DropRecord>>(){}.getType();
                List<DropRecord> records = GSON.fromJson(r, type);
                if (records != null) {
                    for (DropRecord rec : records) jesterRecent.addLast(rec);
                    while (jesterRecent.size() > JESTER_RECENT_MAX) jesterRecent.pollFirst();
                }
            } catch (Exception e) {
                System.err.println("[Windfire] Failed to load jester_recent.json: " + e.getMessage());
            }
        }
    }

    private void saveJester() {
        writeJson(dir.resolve("jester_summary.json"),
                new ArrayList<>(jesterSummary.values()));
        writeJson(dir.resolve("jester_recent.json"),
                new ArrayList<>(jesterRecent));
    }

    private void appendDropRecord(Path file, DropRecord record) {
        List<DropRecord> existing = readDropFile(file);
        existing.add(record);
        writeJson(file, existing);
    }

    private List<DropRecord> readDropFile(Path file) {
        if (!file.toFile().exists()) return new ArrayList<>();
        try (Reader r = new FileReader(file.toFile())) {
            Type type = new TypeToken<List<DropRecord>>(){}.getType();
            List<DropRecord> list = GSON.fromJson(r, type);
            return list != null ? list : new ArrayList<>();
        } catch (Exception e) {
            System.err.println("[Windfire] Failed to read " + file.getFileName()
                    + ": " + e.getMessage());
            return new ArrayList<>();
        }
    }

    public List<DropRecord> getDropsForKey(String keyType) {
        return readDropFile(dropsFileFor(keyType));
    }

    private Path dropsFileFor(String keyType) {
        String name = keyType.toLowerCase().replace(" ", "_") + "_drops.json";
        return dir.resolve(name);
    }

    public Map<String, Long> essenceDropCounts(String keyType) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (DropRecord rec : getDropsForKey(keyType)) {
            if ("essence".equals(rec.type) && rec.essenceName != null) {
                long weight = (rec.count > 0) ? rec.count : 1L;
                counts.merge(rec.essenceName, weight, Long::sum);
            }
        }
        return counts;
    }

    public String recount() {
        StringBuilder sb = new StringBuilder();
        for (String keyType : new String[]{
                "Chaos Midas Key", "Tempest Midas Key", "Paradox Midas Key",
                "Dimensional Midas Key", "Inferno Midas Key", "Origin Midas Key"}) {
            List<DropRecord> records = readDropFile(dropsFileFor(keyType));
            long total = 0;
            for (DropRecord r : records) total += (r.count > 0 ? r.count : 1L);
            long old = keyCounts.getOrDefault(keyType, 0L);
            keyCounts.put(keyType, total);
            sb.append(String.format("  %s: %d → %d%n", keyType, old, total));
        }
        long jesterTotal = 0;
        for (JesterBucket b : jesterSummary.values()) jesterTotal += b.count;
        long oldJester = keyCounts.getOrDefault("Jester Key", 0L);
        keyCounts.put("Jester Key", jesterTotal);
        sb.append(String.format("  Jester Key: %d → %d%n", oldJester, jesterTotal));
        saveKeyCounts();
        return sb.toString();
    }

    private void writeJson(Path file, Object obj) {
        try (Writer w = new FileWriter(file.toFile())) {
            GSON.toJson(obj, w);
        } catch (Exception e) {
            System.err.println("[Windfire] Failed to write " + file.getFileName()
                    + ": " + e.getMessage());
        }
    }
}
