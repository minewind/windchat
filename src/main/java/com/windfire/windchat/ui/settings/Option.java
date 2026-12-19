package com.windfire.windchat.ui.settings;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

public class Option {
    public enum Kind { TOGGLE, SLIDER, CHOICE, TEXT, LIST, BUTTON, COLOR, MACROS, INFO, SOUND }

    private static int nextId;
    public final String id = "option" + nextId++;

    public final Kind kind;
    public final String title;
    public final String description;

    public BooleanSupplier getBool;
    public Consumer<Boolean> setBool;
    public int min, max;
    public java.util.function.IntFunction<String> format;
    public IntSupplier getInt;
    public IntConsumer setInt;
    public List<String> choices;
    public Supplier<String> getText;
    public Consumer<String> setText;
    public Supplier<List<String>> items;
    public Consumer<String> addItem;
    public IntConsumer removeItem;
    public String hint = "";
    public boolean wide;
    public Supplier<java.util.List<com.windfire.windchat.config.WindChatConfig.ChatMacro>> macros;
    public String buttonLabel;
    public IntSupplier shownColor;
    public int[] presets;
    public Runnable action;
    public Supplier<String> value;
    public Supplier<com.windfire.windchat.config.WindChatConfig.PingSound> sound;

    private Option(Kind kind, String title, String description) {
        this.kind = kind;
        this.title = title;
        this.description = description;
    }

    public static Option toggle(String title, String description, BooleanSupplier get, Consumer<Boolean> set) {
        Option o = new Option(Kind.TOGGLE, title, description);
        o.getBool = get;
        o.setBool = set;
        return o;
    }

    public static Option slider(String title, String description, int min, int max, IntSupplier get, IntConsumer set) {
        Option o = new Option(Kind.SLIDER, title, description);
        o.min = min;
        o.max = max;
        o.getInt = get;
        o.setInt = set;
        return o;
    }

    public static Option choice(String title, String description, List<String> choices,
                                Supplier<String> get, Consumer<String> set) {
        Option o = new Option(Kind.CHOICE, title, description);
        o.choices = choices;
        o.getText = get;
        o.setText = set;
        return o;
    }

    public static Option text(String title, String description, String hint, Supplier<String> get, Consumer<String> set) {
        Option o = new Option(Kind.TEXT, title, description);
        o.hint = hint;
        o.getText = get;
        o.setText = set;
        return o;
    }

    public static Option wideText(String title, String description, String hint, Supplier<String> get, Consumer<String> set) {
        Option o = text(title, description, hint, get, set);
        o.wide = true;
        return o;
    }

    public static Option macroList(String title, String description,
                                   Supplier<java.util.List<com.windfire.windchat.config.WindChatConfig.ChatMacro>> macros) {
        Option o = new Option(Kind.MACROS, title, description);
        o.macros = macros;
        return o;
    }

    public static Option list(String title, String description, String hint, Supplier<List<String>> items,
                              Consumer<String> add, IntConsumer removeAt) {
        Option o = new Option(Kind.LIST, title, description);
        o.hint = hint;
        o.items = items;
        o.addItem = add;
        o.removeItem = removeAt;
        return o;
    }

    public static Option stringList(String title, String description, String hint, Supplier<List<String>> list) {
        return list(title, description, hint, list,
                s -> { if (!list.get().contains(s)) list.get().add(s); },
                i -> list.get().remove(i));
    }

    public static Option button(String title, String description, String label, Runnable action) {
        Option o = new Option(Kind.BUTTON, title, description);
        o.buttonLabel = label;
        o.action = action;
        return o;
    }

    public static Option color(String title, String description, Supplier<String> get, Consumer<String> set,
                               IntSupplier shown, int[] presets) {
        Option o = new Option(Kind.COLOR, title, description);
        o.getText = get;
        o.setText = set;
        o.shownColor = shown;
        o.presets = presets;
        return o;
    }

    public static Option sound(String title, String description,
                               Supplier<com.windfire.windchat.config.WindChatConfig.PingSound> sound) {
        Option o = new Option(Kind.SOUND, title, description);
        o.sound = sound;
        return o;
    }

    public static Option info(String title, String description, Supplier<String> value) {
        Option o = new Option(Kind.INFO, title, description);
        o.value = value;
        return o;
    }
}
