package com.windfire.windchat.ui.settings;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class Category {
    public static class Section {
        public final String name;
        public final List<Option> options = new ArrayList<>();
        public String description = "";
        public boolean folding;
        public boolean folded;
        public Supplier<String> liveName;
        public String key;

        public Section(String name) {
            this.name = name;
        }

        public String title() {
            if (liveName == null) return name;
            String s = liveName.get();
            return s == null ? "" : s;
        }
    }

    public final String name;
    public final List<Section> sections = new ArrayList<>();

    public Category(String name) {
        this.name = name;
    }

    public Category section(String name) {
        sections.add(new Section(name));
        return this;
    }

    public Category foldingSection(String name, String description, boolean folded) {
        Section s = new Section(name);
        s.description = description == null ? "" : description;
        s.folding = true;
        s.folded = folded;
        sections.add(s);
        return this;
    }

    public Category foldingSection(String key, Supplier<String> name, String description, boolean folded) {
        foldingSection("", description, foldedBefore.getOrDefault(key, folded));
        Section s = sections.get(sections.size() - 1);
        s.liveName = name;
        s.key = key;
        return this;
    }

    private final Map<String, Boolean> foldedBefore = new HashMap<>();

    public void clear() {
        for (Section s : sections) if (s.key != null) foldedBefore.put(s.key, s.folded);
        sections.clear();
    }

    public Category add(Option option) {
        if (sections.isEmpty()) section("");
        sections.get(sections.size() - 1).options.add(option);
        return this;
    }
}
