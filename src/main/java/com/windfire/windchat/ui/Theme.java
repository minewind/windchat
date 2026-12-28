package com.windfire.windchat.ui;

import com.windfire.windchat.WindChatClient;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Theme {
    public enum Layout { TOP_TABS, SIDE_RAIL, BOTTOM_TABS }
    public enum TabStyle { UNDERLINE, PILL, LIST }

    public final String id;
    public final String name;

    public Layout layout = Layout.TOP_TABS;
    public TabStyle tabStyle = TabStyle.UNDERLINE;
    public int tabBarH = 13;
    public int railW = 72;
    public int panelRadius = 0;
    public int menuRadius = 2;
    public int badgeRadius = 0;
    public int buttonRadius = 0;
    public boolean filledButtons = false;
    public boolean floatingInput = false;
    public boolean panelBorder = false;
    public boolean coloredTabs = false;
    public int tabPill = 0x14FFFFFF;
    public int separator = 0x1AFFFFFF;

    public int clanColor = 0xFF9FF0AB;
    public int mentionsColor = 0xFFFFB872;
    public int dmColor = 0xFFFFA3F4;
    public int addonColor = 0xFFFFD25A;

    public int panel = 0xCC0C0E12;
    public int tabBar = 0xE6040609;
    public int border = 0xFF33414F;
    public int accent = 0xFF5BA3E0;
    public int tabActiveBg = 0x2E5BA3E0;
    public int tabText = 0xFFB9C1CB;
    public int tabTextActive = 0xFFFFFFFF;
    public int badge = 0xFFE8833A;
    public int badgeText = 0xFF1A1109;
    public int timestamp = 0xA9B1BB;
    public int mentionRow = 0x24FFA24A;
    public int accept = 0xFF7BE38A;
    public int ignore = 0xFFB9C1CB;
    public int inputBg = 0xD1040609;
    public int inputText = 0xFFF2F4F6;
    public int scrollTrack = 0x14FFFFFF;
    public int grip = 0xFF6B7785;

    public int menuDim = 0x99000000;
    public int menuWindow = 0xF4111419;
    public int menuSidebar = 0xFF0B0D11;
    public int menuCard = 0xFF191D24;
    public int menuCardHover = 0xFF20262F;
    public int menuField = 0xFF0B0D11;
    public int menuText = 0xFFF2F4F6;
    public int menuTextDim = 0xFFA3ACB8;
    public int menuSwitchOff = 0xFF3A424D;
    public int menuKnob = 0xFFF2F4F6;
    public int menuDanger = 0xFFE86A6A;

    private Theme(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public static final List<String> PALETTES = List.of("Blue", "Gray", "Lunar", "Custom");

    public static final int[] PRESET_ACCENTS = {
            0x49ADD7, 0xDA5A57, 0xBA3EE9, 0xE79238, 0x41BD4B, 0x5BA3E0, 0x4CC26E, 0xF2F4F6
    };
    public static final int DEFAULT_CUSTOM_BACKGROUND = 0x16181D;

    public int onAccent = 0xFF08131D;

    private void applyPalette(String palette) {
        switch (palette) {
            case "gray" -> applyGray();
            case "lunar" -> applyLunar();
            case "custom" -> applyCustom(parseColor(WindChatClient.config.backgroundColor, DEFAULT_CUSTOM_BACKGROUND));
            default -> { }
        }
    }

    private void applyLunar() {
        panel = 0xD60A0A0A;
        tabBar = 0xF0060606;
        border = 0xFF26282C;
        accent = 0xFF49ADD7;
        tabText = 0xFFB4B6BA;
        timestamp = 0x8E9196;
        badge = 0xFFE79238;
        accept = 0xFF41BD4B;
        ignore = 0xFFB4B6BA;
        mentionRow = 0x24E79238;
        inputBg = 0xE6060606;
        grip = 0xFF5C5F65;
        menuWindow = 0xF70A0A0A;
        menuSidebar = 0xFF0E0F11;
        menuCard = 0xFF121315;
        menuCardHover = 0xFF1A1C1F;
        menuField = 0xFF0A0A0A;
        menuText = 0xFFF5F5F5;
        menuTextDim = 0xFF8E9196;
        menuSwitchOff = 0xFF2A2C30;
        menuKnob = 0xFFF5F5F5;
    }

    private void applyCustom(int base) {
        float lum = luminance(base);
        if (lum > 0.3f) base = mix(base, 0x000000, 1f - 0.3f / lum);
        panel = 0xD0000000 | base;
        tabBar = 0xEB000000 | mix(base, 0x000000, 0.45f);
        border = 0xFF000000 | mix(base, 0xFFFFFF, 0.14f);
        tabText = 0xFF000000 | mix(base, 0xFFFFFF, 0.72f);
        timestamp = mix(base, 0xFFFFFF, 0.6f);
        ignore = tabText;
        inputBg = tabBar;
        grip = 0xFF000000 | mix(base, 0xFFFFFF, 0.38f);
        menuWindow = 0xF6000000 | base;
        menuSidebar = 0xFF000000 | mix(base, 0x000000, 0.35f);
        menuCard = 0xFF000000 | mix(base, 0xFFFFFF, 0.05f);
        menuCardHover = 0xFF000000 | mix(base, 0xFFFFFF, 0.09f);
        menuField = 0xFF000000 | mix(base, 0x000000, 0.4f);
        menuText = 0xFFF2F2F2;
        menuTextDim = 0xFF000000 | mix(base, 0xFFFFFF, 0.6f);
        menuSwitchOff = 0xFF000000 | mix(base, 0xFFFFFF, 0.2f);
        menuKnob = 0xFFF2F2F2;
    }

    private void applyAccent() {
        String picked = WindChatClient.config.accentColor;
        if (picked != null && !picked.isBlank()) {
            accent = 0xFF000000 | parseColor(picked, accent & 0xFFFFFF);
        }
        tabActiveBg = 0x2E000000 | (accent & 0xFFFFFF);
        onAccent = luminance(accent & 0xFFFFFF) > 0.45f ? 0xFF08131D : 0xFFFFFFFF;
    }

    public static int parseColor(String hex, int fallback) {
        if (hex == null || hex.isBlank()) return fallback;
        try {
            return Integer.parseInt(hex.replace("#", "").trim(), 16) & 0xFFFFFF;
        } catch (Exception e) {
            return fallback;
        }
    }

    public static String hex(int rgb) {
        return String.format("#%06X", rgb & 0xFFFFFF);
    }

    public static int mix(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
        int g = Math.round(((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
        int bl = Math.round((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        return (r << 16) | (g << 8) | bl;
    }

    public static float luminance(int rgb) {
        return (0.299f * ((rgb >> 16) & 0xFF) + 0.587f * ((rgb >> 8) & 0xFF) + 0.114f * (rgb & 0xFF)) / 255f;
    }

    private void applyGray() {
        panel = 0xCC1C1C1C;
        tabBar = 0xE6121212;
        border = 0xFF3C3C3C;
        accent = 0xFF4CC26E;
        tabActiveBg = 0x2E4CC26E;
        tabText = 0xFFB8B8B8;
        timestamp = 0xA8A8A8;
        ignore = 0xFFB8B8B8;
        inputBg = 0xD1121212;
        grip = 0xFF7A7A7A;
        menuWindow = 0xF4242424;
        menuSidebar = 0xFF1B1B1B;
        menuCard = 0xFF2F2F2F;
        menuCardHover = 0xFF383838;
        menuField = 0xFF1B1B1B;
        menuText = 0xFFE8E8E8;
        menuTextDim = 0xFFA6A6A6;
        menuSwitchOff = 0xFF4A4A4A;
        menuKnob = 0xFFF0F0F0;
    }

    private static final Map<String, String> NAMES = new LinkedHashMap<>();
    private static final Map<String, Theme> CACHE = new HashMap<>();

    static {
        NAMES.put("slate", "Slate");
        NAMES.put("glass", "Glass");
        NAMES.put("rail", "Rail");
        NAMES.put("dock", "Dock");
    }

    public static Map<String, String> all() {
        return NAMES;
    }

    private static Theme create(String id) {
        Theme t = new Theme(id, NAMES.get(id));
        switch (id) {
            case "glass" -> {
                t.tabStyle = TabStyle.PILL;
                t.tabBarH = 17;
                t.panelRadius = 6;
                t.menuRadius = 5;
                t.badgeRadius = 999;
                t.buttonRadius = 3;
                t.filledButtons = true;
                t.floatingInput = true;
                t.panelBorder = true;
                t.coloredTabs = true;
            }
            case "rail" -> {
                t.layout = Layout.SIDE_RAIL;
                t.tabStyle = TabStyle.LIST;
                t.panelRadius = 3;
                t.menuRadius = 3;
                t.badgeRadius = 2;
                t.buttonRadius = 2;
                t.filledButtons = true;
                t.panelBorder = true;
            }
            case "dock" -> t.layout = Layout.BOTTOM_TABS;
            default -> { }
        }
        return t;
    }

    private void applyShapeColors() {
        if (id.equals("glass")) {
            border = 0x29FFFFFF;
            panel = (0xD1 << 24) | (panel & 0xFFFFFF);
            inputBg = panel;
        }
    }

    public int tabLabelColor(com.windfire.windchat.core.Tab tab) {
        boolean own = coloredTabs || layout == Layout.SIDE_RAIL;
        return switch (tab.kind) {
            case CLAN -> coloredTabs ? clanColor : tabText;
            case MENTIONS -> coloredTabs ? mentionsColor : tabText;
            case DM -> own ? dmColor : tabText;
            case ADDON -> own ? (tab.color != 0 ? 0xFF000000 | tab.color : addonColor) : (tab.color != 0 ? 0xFF000000 | tab.color : tabText);
            default -> tabText;
        };
    }

    public static Theme current() {
        String id = WindChatClient.config.theme == null ? "" : WindChatClient.config.theme.toLowerCase();
        if (!NAMES.containsKey(id)) id = "slate";
        String palette = WindChatClient.config.palette == null ? "blue" : WindChatClient.config.palette.toLowerCase();
        String themeId = id;
        String key = id + "/" + palette + "/" + WindChatClient.config.accentColor + "/" + WindChatClient.config.backgroundColor;
        if (CACHE.size() > 64) CACHE.clear();
        return CACHE.computeIfAbsent(key, k -> {
            Theme t = create(themeId);
            t.applyPalette(palette);
            t.applyShapeColors();
            t.applyAccent();
            return t;
        });
    }
}
