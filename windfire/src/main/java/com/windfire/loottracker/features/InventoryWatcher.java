package com.windfire.loottracker.features;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class InventoryWatcher {
    private static final long PENDING_TIMEOUT_MS = 5_000L;

    private final Map<String, Integer> itemBaseline = new HashMap<>();
    private final Map<String, Integer> keyBaseline = new HashMap<>();
    private boolean initialised;

    private String pendingKeyType;
    private long pendingSetAt;

    public void initialise(Inventory inventory) {
        updateBaseline(inventory);
        initialised = true;
    }

    public void updateBaseline(Inventory inventory) {
        itemBaseline.clear();
        keyBaseline.clear();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            itemBaseline.merge(stackIdentifier(stack), stack.getCount(), Integer::sum);
            String keyName = extractKeyName(stack);
            if (keyName != null) keyBaseline.merge(keyName, stack.getCount(), Integer::sum);
        }
    }

    public void reset() {
        itemBaseline.clear();
        keyBaseline.clear();
        pendingKeyType = null;
        initialised = false;
    }

    public String detectAndConsumePendingKey(Inventory inventory) {
        if (pendingKeyType != null && System.currentTimeMillis() - pendingSetAt > PENDING_TIMEOUT_MS) {
            pendingKeyType = null;
        }
        String detected = findLostKey(inventory);
        if (detected != null) {
            pendingKeyType = detected;
            pendingSetAt = System.currentTimeMillis();
        }
        String result = pendingKeyType;
        pendingKeyType = null;
        return result;
    }

    public void tick(Inventory inventory) {
        if (!initialised) return;
        Map<String, Integer> current = countKeys(inventory);
        String lost = findLostKey(current);
        if (lost != null) {
            pendingKeyType = lost;
            pendingSetAt = System.currentTimeMillis();
        }
        keyBaseline.clear();
        keyBaseline.putAll(current);
    }

    private String findLostKey(Inventory inventory) {
        return findLostKey(countKeys(inventory));
    }

    private String findLostKey(Map<String, Integer> currentKeys) {
        for (Map.Entry<String, Integer> entry : keyBaseline.entrySet()) {
            if (currentKeys.getOrDefault(entry.getKey(), 0) < entry.getValue()) return entry.getKey();
        }
        return null;
    }

    private static Map<String, Integer> countKeys(Inventory inventory) {
        Map<String, Integer> keys = new HashMap<>();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            String keyName = extractKeyName(stack);
            if (keyName != null) keys.merge(keyName, stack.getCount(), Integer::sum);
        }
        return keys;
    }

    public List<ItemStack> findNewItems(Inventory inventory) {
        if (!initialised) return List.of();
        Map<String, Integer> current = new HashMap<>();
        Map<String, ItemStack> firstStack = new LinkedHashMap<>();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            String id = stackIdentifier(stack);
            current.merge(id, stack.getCount(), Integer::sum);
            firstStack.putIfAbsent(id, stack);
        }
        List<ItemStack> result = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : current.entrySet()) {
            int was = itemBaseline.getOrDefault(entry.getKey(), 0);
            int now = entry.getValue();
            if (now > was) {
                ItemStack copy = firstStack.get(entry.getKey()).copy();
                copy.setCount(now - was);
                result.add(copy);
            }
        }
        return result;
    }

    private static String extractKeyName(ItemStack stack) {
        if (!"tripwire_hook".equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath())) return null;
        Component customName = stack.get(DataComponents.CUSTOM_NAME);
        if (customName == null) return null;
        String name = customName.getString().trim();
        return KeyTypes.isKnownKey(name) ? name : null;
    }

    private static String stackIdentifier(ItemStack stack) {
        StringBuilder sb = new StringBuilder();
        sb.append("ID:").append(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        Component customName = stack.get(DataComponents.CUSTOM_NAME);
        if (customName != null) sb.append("|N:").append(customName.getString());
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore != null) {
            sb.append("|L:");
            for (Component line : lore.lines()) sb.append(line.getString()).append('|');
        }
        return sb.toString();
    }
}
