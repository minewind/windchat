package com.windfire.windchat.api;

import com.windfire.windchat.core.Pipeline;
import com.windfire.windchat.core.Tab;
import com.windfire.windchat.core.Tabs;
import net.minecraft.network.chat.Component;

public final class AddonTab {
    private final String id;
    private final Tab tab;

    AddonTab(String id, Tab tab) {
        this.id = id;
        this.tab = tab;
    }

    public String id() {
        return id;
    }

    public String label() {
        return tab.label;
    }

    public void post(Component text) {
        Pipeline.postToAddonTab(id, text, false);
    }

    public void post(String text) {
        post(Component.literal(text));
    }

    public void alert(Component text) {
        Pipeline.postToAddonTab(id, text, true);
    }

    public void alert(String text) {
        alert(Component.literal(text));
    }

    public boolean isOpen() {
        return Tabs.active() == tab;
    }

    public void open() {
        Tabs.switchTo(tab);
    }
}
