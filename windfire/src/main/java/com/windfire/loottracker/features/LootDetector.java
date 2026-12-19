package com.windfire.loottracker.features;

import com.windfire.loottracker.LootTrackerAddon;
import com.windfire.loottracker.config.ArmorRule;
import com.windfire.loottracker.storage.LootStorage;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LootDetector {
    private static final Pattern CHAT_ITEM_PATTERN = Pattern.compile("^\\w+ <- .+");
    private static final Pattern ARROW_SPLIT = Pattern.compile("<- ");
    private static final Pattern MAIL_CLAIM_PATTERN = Pattern.compile("^Claimed mail: \\[.+\\]$");

    private final InventoryWatcher watcher;
    private final NotifierManager notifier;
    private final LootStorage storage;

    private final Queue<PendingDrop> pending = new ArrayDeque<>();

    public LootDetector(InventoryWatcher watcher, NotifierManager notifier, LootStorage storage) {
        this.watcher = watcher;
        this.notifier = notifier;
        this.storage = storage;
    }

    public void onChatMessage(Component message, String plain) {
        if (!LootTrackerAddon.config.enabled) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        boolean isArrowFormat = CHAT_ITEM_PATTERN.matcher(plain).matches();
        boolean isMailFormat = MAIL_CLAIM_PATTERN.matcher(plain).matches();
        if (!isArrowFormat && !isMailFormat) return;

        Inventory inventory = mc.player.getInventory();

        String keyType = watcher.detectAndConsumePendingKey(inventory);
        if (keyType == null
                || KeyTypes.RAW_ITEM_ONLY.contains(keyType)
                || !LootTrackerAddon.config.isKeyEnabled(keyType)) {
            watcher.updateBaseline(inventory);
            return;
        }

        ItemStack stack = extractHoverStack(message);
        if (stack != null && !stack.isEmpty()) {
            processStack(stack, keyType);
            watcher.updateBaseline(inventory);
            return;
        }

        String itemName = isMailFormat ? parseNameFromMailMessage(plain) : parseNameFromMessage(plain);
        pending.add(new PendingDrop(itemName, keyType));
    }

    public void onClientTick(Minecraft mc) {
        if (mc.level == null || mc.player == null) return;
        watcher.tick(mc.player.getInventory());
        if (pending.isEmpty()) return;
        PendingDrop drop = pending.poll();
        Inventory inventory = mc.player.getInventory();

        List<ItemStack> newItems = watcher.findNewItems(inventory);
        for (ItemStack stack : newItems) {
            if (GearParser.getFullItemName(stack).contains(drop.chatName)) {
                processStack(stack, drop.keyType);
                break;
            }
        }
        watcher.updateBaseline(inventory);
    }

    private void processStack(ItemStack stack, String keyType) {
        long keyCount = storage.incrementKeyCount(keyType);

        GearData gear = GearParser.parse(stack);
        if (gear != null) {
            processGear(gear, keyType, keyCount);
            return;
        }

        if (KeyTypes.JESTER.equals(keyType)) return;

        processEssence(GearParser.getFullItemName(stack), keyType, keyCount);
    }

    private void processGear(GearData gear, String keyType, long keyCount) {
        if (KeyTypes.JESTER.equals(keyType)) storage.recordJesterDrop(gear, keyCount);
        else storage.recordGearDrop(keyType, gear, keyCount);

        ArmorRule rule = notifier.matchesArmorRule(gear, keyType);
        if (rule != null) notifier.notifyGear(gear, keyType, keyCount);
    }

    private void processEssence(String fullName, String keyType, long keyCount) {
        if (!fullName.startsWith("Essence of ")) return;
        storage.recordEssenceDrop(keyType, fullName, keyCount);
        if (notifier.isCovetedEssence(fullName, keyType)) {
            notifier.notifyEssence(fullName, keyType, keyCount);
        }
    }

    private static ItemStack extractHoverStack(Component text) {
        if (text.getStyle().getHoverEvent() instanceof HoverEvent.ShowItem(var item)) {
            return item.create();
        }
        for (Component sibling : text.getSiblings()) {
            ItemStack found = extractHoverStack(sibling);
            if (found != null) return found;
        }
        return null;
    }

    private static String parseNameFromMessage(String plain) {
        Matcher m = ARROW_SPLIT.matcher(plain);
        if (m.find()) return plain.substring(m.end()).replaceAll("[\\[\\]]", "").trim();
        return plain;
    }

    private static String parseNameFromMailMessage(String plain) {
        int start = plain.indexOf('[');
        int end = plain.lastIndexOf(']');
        if (start >= 0 && end > start) return plain.substring(start + 1, end).trim();
        return plain;
    }

    private record PendingDrop(String chatName, String keyType) {}
}
