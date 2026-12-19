package com.windfire.windchat.api;

import com.windfire.windchat.config.WindChatConfig;
import com.windfire.windchat.ui.settings.Category;
import com.windfire.windchat.ui.settings.Option;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

public final class SettingsPage {
    final Category category;

    SettingsPage(String name) {
        this.category = new Category(name);
    }

    public SettingsPage section(String name) {
        category.section(name);
        return this;
    }

    public SettingsPage foldingSection(String name, String description) {
        category.foldingSection(name, description, true);
        return this;
    }

    public SettingsPage foldingSection(String key, Supplier<String> name, String description, boolean startFolded) {
        category.foldingSection(key, name, description, startFolded);
        return this;
    }

    public SettingsPage clear() {
        category.clear();
        return this;
    }

    public SettingsPage sound(String title, String description, Supplier<WindChatConfig.PingSound> sound) {
        category.add(Option.sound(title, description, sound));
        return this;
    }

    public SettingsPage color(String title, String description, Supplier<String> get, Consumer<String> set,
                              int fallbackRgb) {
        IntSupplier shown = () -> {
            String hex = get.get();
            try {
                return hex != null && hex.matches("#?[0-9a-fA-F]{6}") ? Integer.parseInt(hex.replace("#", ""), 16) : fallbackRgb;
            } catch (NumberFormatException e) {
                return fallbackRgb;
            }
        };
        category.add(Option.color(title, description, get, set, shown, PRESETS));
        return this;
    }

    private static final int[] PRESETS = {0xFF5555, 0xFFAA00, 0xFFFF55, 0x55FF55, 0x55FFFF, 0x5599FF, 0xFF55FF, 0xFFFFFF};

    public SettingsPage toggle(String title, String description, BooleanSupplier get, Consumer<Boolean> set) {
        category.add(Option.toggle(title, description, get, set));
        return this;
    }

    public SettingsPage slider(String title, String description, int min, int max, IntSupplier get, IntConsumer set) {
        category.add(Option.slider(title, description, min, max, get, set));
        return this;
    }

    public SettingsPage choice(String title, String description, List<String> choices,
                               Supplier<String> get, Consumer<String> set) {
        category.add(Option.choice(title, description, choices, get, set));
        return this;
    }

    public SettingsPage text(String title, String description, String hint, Supplier<String> get, Consumer<String> set) {
        category.add(Option.text(title, description, hint, get, set));
        return this;
    }

    public SettingsPage wideText(String title, String description, String hint, Supplier<String> get, Consumer<String> set) {
        category.add(Option.wideText(title, description, hint, get, set));
        return this;
    }

    public SettingsPage list(String title, String description, String hint, Supplier<List<String>> list) {
        category.add(Option.stringList(title, description, hint, list));
        return this;
    }

    public SettingsPage list(String title, String description, String hint, Supplier<List<String>> shown,
                             Consumer<String> add, IntConsumer removeAt) {
        category.add(Option.list(title, description, hint, shown, add, removeAt));
        return this;
    }

    public SettingsPage button(String title, String description, String label, Runnable action) {
        category.add(Option.button(title, description, label, action));
        return this;
    }

    public SettingsPage info(String title, String description, Supplier<String> value) {
        category.add(Option.info(title, description, value));
        return this;
    }

    public SettingsPage info(String title, String description) {
        return info(title, description, null);
    }
}
