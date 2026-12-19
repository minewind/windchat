package com.windfire.windchat.ui.settings;

import com.mojang.blaze3d.platform.InputConstants;
import com.windfire.windchat.WindChatClient;
import com.windfire.windchat.config.WindChatConfig;
import com.windfire.windchat.core.Rules;
import com.windfire.windchat.core.Tabs;
import com.windfire.windchat.mc.Game;
import com.windfire.windchat.mc.Macros;
import com.windfire.windchat.ui.Draw;
import com.windfire.windchat.ui.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class SettingsScreen extends Screen {
    private static final int SIDEBAR_W = 96;
    private static final int PAD = 8;
    private static final int HEADER_H = 22;
    private static final int CONTROL_W = 100;

    private record Hit(int x0, int y0, int x1, int y1, Runnable action) {}

    private final Screen parent;
    private final List<Category> pages = SettingsPages.build();
    private final List<Hit> hits = new ArrayList<>();
    private static int page = 0;

    private int wx0, wy0, wx1, wy1;
    private int mouseX, mouseY;

    private float scroll, scrollTarget;
    private int contentHeight;
    private long lastFrame = System.currentTimeMillis();

    private String focusId;
    private String buffer = "";
    private Consumer<String> onType;
    private Runnable onEnter;
    private String search = "";
    private final Map<Option, String> drafts = new HashMap<>();

    private Option openChoice;
    private int choiceX, choiceY, choiceW;

    private Option dragSlider;
    private int sliderX, sliderW;

    private static final int PICKER_W = 128;
    private static final int PICKER_H = 112;
    private static final int SV_W = 100;
    private static final int SV_H = 60;
    private Option openColor;
    private int colorRight, colorTop, colorBottom;
    private float hue, sat, val;
    private int colorDrag;
    private int svX, svY, hueX;

    public SettingsScreen(Screen parent) {
        super(Component.literal("WindChat settings"));
        this.parent = parent;
        if (page >= pages.size()) page = 0;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }

    @Override
    public void removed() {
        Game.stopTyping(this);
        WindChatClient.config.save();
        com.windfire.windchat.api.WindChat.fireSettingsSaved();
    }

    private void changed() {
        Rules.configChanged();
        Tabs.version++;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
        mouseX = mx;
        mouseY = my;
        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;

        Theme t = Theme.current();
        Font font = this.font;
        hits.clear();

        int w = Math.max(280, Math.min(460, this.width - 40));
        int h = Math.max(160, Math.min(290, this.height - 36));
        wx0 = (this.width - w) / 2;
        wy0 = (this.height - h) / 2;
        wx1 = wx0 + w;
        wy1 = wy0 + h;

        g.fill(0, 0, this.width, this.height, t.menuDim);
        Draw.round(g, wx0, wy0, wx1, wy1, t.menuWindow);
        drawSidebar(g, t, font);

        int cx0 = wx0 + SIDEBAR_W + PAD;
        int cx1 = wx1 - PAD - 4;
        drawHeader(g, t, font, cx0, cx1);

        int listTop = wy0 + HEADER_H + PAD;
        int listBottom = wy1 - PAD;
        if (dragSlider != null) updateSlider();
        if (colorDrag != 0) updateColorDrag();
        scrollTarget = Math.max(0, Math.min(Math.max(0, contentHeight - (listBottom - listTop)), scrollTarget));
        scroll += (scrollTarget - scroll) * Math.min(1f, dt * 18f);
        if (Math.abs(scrollTarget - scroll) < 0.3f) scroll = scrollTarget;

        g.enableScissor(cx0, listTop, cx1 + 4, listBottom);
        int y = listTop - Math.round(scroll);
        boolean hoverInList = mx >= cx0 && mx < cx1 && my >= listTop && my < listBottom;
        int hitsBefore = hits.size();
        if (search.isBlank()) {
            y = drawSections(g, t, font, pages.get(page), cx0, cx1, y, listTop, listBottom, hoverInList, "");
        } else {
            for (Category c : pages) {
                y = drawSections(g, t, font, c, cx0, cx1, y, listTop, listBottom, hoverInList, search.toLowerCase());
            }
            if (y == listTop - Math.round(scroll)) {
                Draw.text(g, font, "Nothing matches \"" + search + "\"", cx0, listTop + 4, t.menuTextDim);
            }
        }
        g.disableScissor();
        contentHeight = y + Math.round(scroll) - listTop;

        for (int i = hits.size() - 1; i >= hitsBefore; i--) {
            Hit hit = hits.get(i);
            if (hit.y1 <= listTop || hit.y0 >= listBottom) hits.remove(i);
        }

        int viewH = listBottom - listTop;
        if (contentHeight > viewH) {
            int thumbH = Math.max(12, viewH * viewH / contentHeight);
            int thumbY = listTop + Math.round((viewH - thumbH) * (scroll / (contentHeight - viewH)));
            g.fill(cx1 + 2, listTop, cx1 + 4, listBottom, t.scrollTrack);
            g.fill(cx1 + 2, thumbY, cx1 + 4, thumbY + thumbH, t.accent);
        }

        if (openChoice != null) drawChoicePopup(g, t, font);
        if (openColor != null) drawColorPopup(g, t, font);
        if (openSound != null) drawSoundPopup(g, t, font);
    }

    private void drawSidebar(GuiGraphicsExtractor g, Theme t, Font font) {
        Draw.round(g, wx0, wy0, wx0 + SIDEBAR_W, wy1, t.menuSidebar);
        g.fill(wx0 + SIDEBAR_W - 2, wy0, wx0 + SIDEBAR_W, wy1, t.menuSidebar);
        Draw.bold(g, font, "WindChat", wx0 + PAD + 2, wy0 + PAD, t.accent);

        int y = wy0 + PAD + 16;
        for (int i = 0; i < pages.size(); i++) {
            int index = i;
            boolean selected = i == page && search.isBlank();
            boolean hover = mouseX >= wx0 + 4 && mouseX < wx0 + SIDEBAR_W - 4 && mouseY >= y && mouseY < y + 14;
            if (selected || hover) Draw.round(g, wx0 + 4, y, wx0 + SIDEBAR_W - 4, y + 14, selected ? t.tabActiveBg : t.menuCard);
            if (selected) g.fill(wx0 + 4, y + 3, wx0 + 5, y + 11, t.accent);
            Draw.text(g, font, pages.get(i).name, wx0 + PAD + 4, y + 3, selected ? t.accent : hover ? t.menuText : t.menuTextDim);
            hits.add(new Hit(wx0 + 4, y, wx0 + SIDEBAR_W - 4, y + 14, () -> {
                page = index;
                search = "";
                scroll = scrollTarget = 0;
                unfocus();
                Game.click();
            }));
            y += 15;
        }
        Draw.text(g, font, "Esc to close", wx0 + PAD + 2, wy1 - PAD - 8, 0xFF5E6772);
    }

    private void drawHeader(GuiGraphicsExtractor g, Theme t, Font font, int cx0, int cx1) {
        String title = search.isBlank() ? pages.get(page).name : "Search";
        Draw.bold(g, font, title, cx0, wy0 + PAD + 3, t.menuText);
        int fw = 110;
        drawField(g, t, font, "search", cx1 - fw, wy0 + PAD - 1, fw, search, "Search settings", s -> {
            search = s;
            scroll = scrollTarget = 0;
        }, this::unfocus);
    }

    private int drawSections(GuiGraphicsExtractor g, Theme t, Font font, Category category, int x0, int x1,
                             int y, int viewTop, int viewBottom, boolean hoverInList, String query) {
        for (Category.Section section : category.sections) {
            boolean wholeSection = !query.isEmpty() && section.title().toLowerCase().contains(query);
            List<Option> shown = new ArrayList<>();
            for (Option o : section.options) {
                if (query.isEmpty() || wholeSection || o.title.toLowerCase().contains(query) || o.description.toLowerCase().contains(query)) {
                    shown.add(o);
                }
            }
            if (shown.isEmpty()) continue;

            String heading = query.isEmpty() ? section.title() : category.name + (section.title().isEmpty() ? "" : " / " + section.title());
            if (section.folding && query.isEmpty()) {
                y = drawFoldingHeading(g, t, font, section, x0, x1, y, hoverInList);
                if (section.folded) continue;
            } else if (!heading.isEmpty()) {
                Draw.bold(g, font, heading, x0, y + 2, t.menuText);
                y += 14;
            }
            for (Option o : shown) {
                int h = measure(font, o, x1 - x0);
                if (y + h > viewTop && y < viewBottom) {
                    boolean hover = hoverInList && mouseY >= y && mouseY < y + h && openChoice == null;
                    Draw.round(g, x0, y, x1, y + h, hover ? t.menuCardHover : t.menuCard);
                    drawOption(g, t, font, o, x0, y, x1, h);
                }
                y += h + 4;
            }
            y += 4;
        }
        return y;
    }

    private int drawFoldingHeading(GuiGraphicsExtractor g, Theme t, Font font, Category.Section section,
                                   int x0, int x1, int y, boolean hoverInList) {
        int h = 18;
        boolean hover = hoverInList && mouseY >= y && mouseY < y + h && openChoice == null;
        Draw.round(g, x0, y, x1, y + h, hover ? t.menuCardHover : t.menuCard);
        Draw.bold(g, font, section.title(), x0 + 8, y + 5, section.folded ? t.menuText : t.accent);

        int ax = x1 - 14;
        int ay = y + h / 2;
        int color = hover ? t.menuText : t.menuTextDim;
        for (int i = 0; i < 4; i++) {
            if (section.folded) g.fill(ax + i, ay - 3 + i, ax + i + 1, ay + 4 - i, color);
            else g.fill(ax - 3 + i, ay - 1 + i, ax + 4 - i, ay + i, color);
        }
        hits.add(new Hit(x0, y, x1, y + h, () -> {
            section.folded = !section.folded;
            Game.click();
        }));
        y += h + 4;

        if (!section.folded && !section.description.isEmpty()) {
            for (FormattedCharSequence line : font.split(Draw.ui(section.description), x1 - x0 - 16)) {
                g.text(font, line, x0 + 8, y, t.menuTextDim, false);
                y += 10;
            }
            y += 4;
        }
        return y;
    }

    private static boolean fullWidth(Option o) {
        return o.kind == Option.Kind.LIST || o.kind == Option.Kind.MACROS || o.wide
                || (o.kind == Option.Kind.INFO && o.value == null);
    }

    private List<FormattedCharSequence> wrapDescription(Font font, Option o, int cardW) {
        int controlW = o.kind == Option.Kind.SOUND ? SOUND_BOX_W + 18 : CONTROL_W;
        int textW = fullWidth(o) ? cardW - 16 : cardW - 16 - controlW - 8;
        return font.split(Draw.ui(o.description), Math.max(60, textW));
    }

    private int measure(Font font, Option o, int cardW) {
        int h = 6 + 9;
        if (!o.description.isEmpty()) h += 2 + wrapDescription(font, o, cardW).size() * 10;
        if (o.kind == Option.Kind.LIST) h += 4 + chipRows(font, o.items.get(), cardW - 16) * 13 + 14;
        if (o.kind == Option.Kind.MACROS) h += 4 + o.macros.get().size() * MACRO_ROW + 14;
        if (o.wide) h += 4 + 14;
        return h + 6;
    }

    private void drawOption(GuiGraphicsExtractor g, Theme t, Font font, Option o, int x0, int y, int x1, int h) {
        Draw.bold(g, font, o.title, x0 + 8, y + 6, t.menuText);
        int ty = y + 6 + 9 + 2;
        if (!o.description.isEmpty()) {
            for (FormattedCharSequence line : wrapDescription(font, o, x1 - x0)) {
                g.text(font, line, x0 + 8, ty, t.menuTextDim, false);
                ty += 10;
            }
        }
        int right = x1 - 8;
        int mid = y + h / 2;
        switch (o.kind) {
            case TOGGLE -> drawToggle(g, t, o, right, mid);
            case SLIDER -> drawSlider(g, t, font, o, right, mid);
            case CHOICE -> drawChoice(g, t, font, o, right, mid);
            case TEXT -> {
                int fx = o.wide ? x0 + 8 : right - CONTROL_W;
                int fy = o.wide ? ty + 4 : mid - 7;
                int fw = o.wide ? x1 - x0 - 16 : CONTROL_W;
                drawField(g, t, font, "text:" + o.id, fx, fy, fw, o.getText.get(), o.hint, s -> {
                    o.setText.accept(s);
                    changed();
                }, this::unfocus);
            }
            case MACROS -> drawMacros(g, t, font, o, x0 + 8, ty + 4, x1 - x0 - 16);
            case BUTTON -> drawButton(g, t, font, o, right, mid);
            case LIST -> drawList(g, t, font, o, x0 + 8, ty + 4, x1 - x0 - 16);
            case COLOR -> drawColor(g, t, font, o, right, mid);
            case SOUND -> drawSound(g, t, font, o, right, mid);
            case INFO -> {
                String value = o.value == null ? null : o.value.get();
                if (value != null && !value.isEmpty()) {
                    String fitted = Draw.fit(font, value, CONTROL_W + 40);
                    Draw.text(g, font, fitted, right - Draw.width(font, fitted), mid - 4, t.menuTextDim);
                }
            }
        }
    }

    private void drawColor(GuiGraphicsExtractor g, Theme t, Font font, Option o, int right, int mid) {
        int x = right - CONTROL_W;
        int y = mid - 7;
        boolean open = openColor == o;
        boolean hover = mouseX >= x && mouseX < right && mouseY >= y && mouseY < y + 14;
        Draw.round(g, x, y, right, y + 14, hover || open ? t.menuCardHover : t.menuField);
        int color = 0xFF000000 | o.shownColor.getAsInt();
        Draw.roundRect(g, x + 2, y + 2, x + 12, y + 12, 3, 0x40FFFFFF);
        Draw.roundRect(g, x + 3, y + 3, x + 11, y + 11, 2, color);
        String picked = o.getText.get();
        Draw.text(g, font, picked.isEmpty() ? "Default" : picked.toUpperCase(), x + 15, y + 3,
                picked.isEmpty() ? t.menuTextDim : t.menuText);
        if (open) {
            colorRight = right;
            colorTop = y;
            colorBottom = y + 14;
        }
        hits.add(new Hit(x, y, right, y + 14, () -> {
            if (openColor == o) {
                openColor = null;
            } else {
                openColor = o;
                openChoice = null;
                openSound = null;
                loadHsv(o.shownColor.getAsInt());
            }
            Game.click();
        }));
    }

    private void drawColorPopup(GuiGraphicsExtractor g, Theme t, Font font) {
        Option o = openColor;
        int px = colorRight - PICKER_W;
        int py = colorBottom + 2;
        if (py + PICKER_H > wy1 - 2) py = colorTop - 2 - PICKER_H;
        g.nextStratum();
        Draw.round(g, px - 1, py - 1, px + PICKER_W + 1, py + PICKER_H + 1, t.border);
        Draw.round(g, px, py, px + PICKER_W, py + PICKER_H, t.menuSidebar);

        hits.add(new Hit(0, 0, this.width, this.height, () -> openColor = null));
        hits.add(new Hit(px, py, px + PICKER_W, py + PICKER_H, () -> { }));

        svX = px + 6;
        svY = py + 6;
        for (int i = 0; i < SV_W; i++) {
            int topColor = hsvToRgb(hue, i / (float) (SV_W - 1), 1f);
            g.fillGradient(svX + i, svY, svX + i + 1, svY + SV_H, 0xFF000000 | topColor, 0xFF000000);
        }
        int mx = svX + Math.round(sat * (SV_W - 1));
        int my = svY + Math.round((1f - val) * (SV_H - 1));
        g.fill(mx - 2, my - 2, mx + 3, my - 1, 0xFFFFFFFF);
        g.fill(mx - 2, my + 2, mx + 3, my + 3, 0xFFFFFFFF);
        g.fill(mx - 2, my - 1, mx - 1, my + 2, 0xFFFFFFFF);
        g.fill(mx + 2, my - 1, mx + 3, my + 2, 0xFFFFFFFF);
        hits.add(new Hit(svX, svY, svX + SV_W, svY + SV_H, () -> {
            colorDrag = 1;
            updateColorDrag();
        }));

        hueX = svX + SV_W + 6;
        int[] stops = {0xFF0000, 0xFFFF00, 0x00FF00, 0x00FFFF, 0x0000FF, 0xFF00FF, 0xFF0000};
        for (int i = 0; i < 6; i++) {
            int y0 = svY + i * SV_H / 6;
            int y1 = svY + (i + 1) * SV_H / 6;
            g.fillGradient(hueX, y0, hueX + 10, y1, 0xFF000000 | stops[i], 0xFF000000 | stops[i + 1]);
        }
        int hy = svY + Math.round(hue * (SV_H - 1));
        g.fill(hueX - 1, hy - 1, hueX + 11, hy + 2, 0xFFFFFFFF);
        g.fill(hueX, hy, hueX + 10, hy + 1, 0xFF000000 | hsvToRgb(hue, 1f, 1f));
        hits.add(new Hit(hueX - 2, svY, hueX + 12, svY + SV_H, () -> {
            colorDrag = 2;
            updateColorDrag();
        }));

        int sy = svY + SV_H + 6;
        for (int i = 0; i < o.presets.length; i++) {
            int preset = o.presets[i];
            int sx = svX + i * 14;
            boolean hover = mouseX >= sx && mouseX < sx + 12 && mouseY >= sy && mouseY < sy + 12;
            if (hover) Draw.roundRect(g, sx - 1, sy - 1, sx + 13, sy + 13, 3, 0xFFFFFFFF);
            if (!hover) Draw.roundRect(g, sx - 1, sy - 1, sx + 13, sy + 13, 3, 0x40FFFFFF);
            Draw.roundRect(g, sx, sy, sx + 12, sy + 12, 2, 0xFF000000 | preset);
            hits.add(new Hit(sx, sy, sx + 12, sy + 12, () -> {
                setColor(o, preset);
                loadHsv(preset);
                Game.click();
            }));
        }

        int fy = sy + 18;
        drawField(g, t, font, "hex:" + o.id, svX, fy, 66, Theme.hex(o.shownColor.getAsInt()), "#RRGGBB", s -> {
            String clean = s.trim().replace("#", "");
            if (clean.matches("[0-9a-fA-F]{6}")) {
                int rgb = Integer.parseInt(clean, 16);
                setColor(o, rgb);
                loadHsv(rgb);
            }
        }, this::unfocus);
        int bw = Draw.width(font, "Reset") + 12;
        int bx = px + PICKER_W - 6 - bw;
        boolean hover = mouseX >= bx && mouseX < bx + bw && mouseY >= fy && mouseY < fy + 14;
        Draw.round(g, bx, fy, bx + bw, fy + 14, hover ? t.accent : t.menuSwitchOff);
        Draw.text(g, font, "Reset", bx + 6, fy + 3, hover ? t.onAccent : t.menuText);
        hits.add(new Hit(bx, fy, bx + bw, fy + 14, () -> {
            o.setText.accept("");
            changed();
            loadHsv(o.shownColor.getAsInt());
            Game.click();
        }));
    }

    private void updateColorDrag() {
        Option o = openColor;
        if (o == null) {
            colorDrag = 0;
            return;
        }
        if (colorDrag == 1) {
            sat = Math.max(0f, Math.min(1f, (mouseX - svX) / (float) (SV_W - 1)));
            val = Math.max(0f, Math.min(1f, 1f - (mouseY - svY) / (float) (SV_H - 1)));
        } else {
            hue = Math.max(0f, Math.min(0.999f, (mouseY - svY) / (float) (SV_H - 1)));
        }
        setColor(o, hsvToRgb(hue, sat, val));
    }

    private void setColor(Option o, int rgb) {
        String hex = Theme.hex(rgb);
        if (!hex.equalsIgnoreCase(o.getText.get())) {
            o.setText.accept(hex);
            changed();
        }
    }

    private void loadHsv(int rgb) {
        float r = ((rgb >> 16) & 0xFF) / 255f;
        float gr = ((rgb >> 8) & 0xFF) / 255f;
        float b = (rgb & 0xFF) / 255f;
        float max = Math.max(r, Math.max(gr, b));
        float min = Math.min(r, Math.min(gr, b));
        float d = max - min;
        val = max;
        sat = max == 0 ? 0 : d / max;
        if (d == 0) return;
        float h;
        if (max == r) h = ((gr - b) / d) % 6f;
        else if (max == gr) h = (b - r) / d + 2f;
        else h = (r - gr) / d + 4f;
        h /= 6f;
        hue = h < 0 ? h + 1f : h;
    }

    private static int hsvToRgb(float h, float s, float v) {
        float hh = (h % 1f) * 6f;
        int i = (int) Math.floor(hh);
        float f = hh - i;
        float p = v * (1 - s);
        float q = v * (1 - f * s);
        float tt = v * (1 - (1 - f) * s);
        float r, g, b;
        switch (i) {
            case 0 -> { r = v; g = tt; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = tt; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = tt; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return (Math.round(r * 255) << 16) | (Math.round(g * 255) << 8) | Math.round(b * 255);
    }

    private static final int SOUND_BOX_W = 124;
    private static final int SOUND_W = 210;
    private static final int SOUND_H = 178;
    private static final int SOUND_ROWS = 9;
    private static final int SOUND_ROW_H = 11;
    private static final List<String> COMMON_SOUNDS = List.of(
            "minecraft:entity.experience_orb.pickup", "minecraft:entity.player.levelup",
            "minecraft:block.note_block.pling", "minecraft:block.note_block.bell",
            "minecraft:block.note_block.chime", "minecraft:block.note_block.harp",
            "minecraft:block.note_block.bit", "minecraft:block.note_block.xylophone",
            "minecraft:block.amethyst_block.chime", "minecraft:block.bell.use",
            "minecraft:entity.arrow.hit_player", "minecraft:entity.item.pickup",
            "minecraft:entity.villager.yes", "minecraft:ui.toast.challenge_complete",
            "minecraft:ui.button.click", "minecraft:block.anvil.land");

    private Option openSound;
    private int soundRight, soundTop, soundBottom;
    private String soundSearch = "";
    private int soundScroll;
    private List<String> allSounds = List.of();
    private Option volumeSlider, pitchSlider;

    private static String soundName(String id) {
        return id.startsWith("minecraft:") ? id.substring(10) : id;
    }

    private void drawSound(GuiGraphicsExtractor g, Theme t, Font font, Option o, int right, int mid) {
        WindChatConfig.PingSound sound = o.sound.get();
        int x = right - SOUND_BOX_W;
        int y = mid - 7;

        int px = x - 18;
        boolean playHover = mouseX >= px && mouseX < px + 14 && mouseY >= y && mouseY < y + 14;
        Draw.round(g, px, y, px + 14, y + 14, playHover ? t.accent : t.menuField);
        drawPlayIcon(g, px + 5, y + 3, playHover ? t.onAccent : t.menuText);
        hits.add(new Hit(px, y, px + 14, y + 14, () -> Game.play(sound)));

        boolean open = openSound == o;
        boolean hover = mouseX >= x && mouseX < right && mouseY >= y && mouseY < y + 14;
        Draw.round(g, x, y, right, y + 14, hover || open ? t.menuCardHover : t.menuField);
        String[] parts = soundName(sound.id).split("\\.");
        String shortName = (parts.length >= 2 ? parts[parts.length - 2] + " " : "") + parts[parts.length - 1];
        shortName = shortName.replace('_', ' ');
        Draw.text(g, font, Draw.fit(font, shortName, SOUND_BOX_W - 18), x + 5, y + 3, t.menuText);
        Draw.text(g, font, open ? "^" : "v", right - 9, y + 3, t.menuTextDim);
        if (open) {
            soundRight = right;
            soundTop = y;
            soundBottom = y + 14;
        }
        hits.add(new Hit(x, y, right, y + 14, () -> {
            if (openSound == o) {
                openSound = null;
            } else {
                openSoundPicker(o);
            }
            Game.click();
        }));
    }

    private static void drawPlayIcon(GuiGraphicsExtractor g, int x, int y, int color) {
        for (int i = 0; i < 4; i++) g.fill(x + i, y + i, x + i + 1, y + 8 - i, color);
    }

    private void openSoundPicker(Option o) {
        WindChatConfig.PingSound sound = o.sound.get();
        openSound = o;
        openChoice = null;
        openColor = null;
        soundSearch = "";
        soundScroll = 0;
        List<String> ids = new ArrayList<>();
        for (var id : this.minecraft.getSoundManager().getAvailableSounds()) ids.add(id.toString());
        ids.sort((a, b) -> soundName(a).compareTo(soundName(b)));
        allSounds = ids;
        volumeSlider = Option.slider("Volume", "", 0, 100, () -> sound.volume, v -> sound.volume = v);
        volumeSlider.format = v -> v + "%";
        pitchSlider = Option.slider("Pitch", "", 50, 200, () -> sound.pitch, v -> sound.pitch = v);
        pitchSlider.format = v -> String.format(java.util.Locale.US, "%.2f", v / 100f);
    }

    private List<String> soundList() {
        String query = soundSearch.trim().toLowerCase().replaceAll("[._\\s]+", " ");
        List<String> list = new ArrayList<>();
        if (query.isEmpty()) {
            for (String id : COMMON_SOUNDS) if (allSounds.contains(id)) list.add(id);
            list.addAll(allSounds);
        } else {
            List<String> later = new ArrayList<>();
            for (String id : allSounds) {
                String words = " " + id.toLowerCase().replaceAll("[._:\\s]+", " ");
                if (words.contains(" " + query)) list.add(id);
                else if (words.contains(query)) later.add(id);
            }
            list.addAll(later);
        }
        return list;
    }

    private void drawSoundPopup(GuiGraphicsExtractor g, Theme t, Font font) {
        Option o = openSound;
        WindChatConfig.PingSound sound = o.sound.get();
        int px = soundRight - SOUND_W;
        int py = soundBottom + 2;
        if (py + SOUND_H > wy1 - 2) py = Math.max(wy0 + 2, soundTop - 2 - SOUND_H);
        g.nextStratum();
        Draw.round(g, px - 1, py - 1, px + SOUND_W + 1, py + SOUND_H + 1, t.border);
        Draw.round(g, px, py, px + SOUND_W, py + SOUND_H, t.menuSidebar);

        hits.add(new Hit(0, 0, this.width, this.height, () -> openSound = null));
        hits.add(new Hit(px, py, px + SOUND_W, py + SOUND_H, () -> { }));

        int x0 = px + 6;
        int x1 = px + SOUND_W - 6;
        drawField(g, t, font, "soundsearch", x0, py + 6, x1 - x0, soundSearch, "Search sounds", s -> {
            soundSearch = s;
            soundScroll = 0;
        }, this::unfocus);

        List<String> list = soundList();
        int commonCount = soundSearch.isBlank() ? (int) COMMON_SOUNDS.stream().filter(allSounds::contains).count() : 0;
        soundScroll = Math.max(0, Math.min(Math.max(0, list.size() - SOUND_ROWS), soundScroll));
        int listTop = py + 24;
        int listBottom = listTop + SOUND_ROWS * SOUND_ROW_H;
        Draw.round(g, x0, listTop - 2, x1, listBottom + 2, t.menuField);
        soundListBox = new int[]{x0, listTop, x1, listBottom};
        for (int row = 0; row < SOUND_ROWS && soundScroll + row < list.size(); row++) {
            int index = soundScroll + row;
            String id = list.get(index);
            int ry = listTop + row * SOUND_ROW_H;
            boolean current = id.equals(sound.id);
            boolean hover = mouseX >= x0 && mouseX < x1 - 4 && mouseY >= ry && mouseY < ry + SOUND_ROW_H;
            if (hover) g.fill(x0 + 1, ry, x1 - 4, ry + SOUND_ROW_H, t.menuCardHover);
            Draw.text(g, font, Draw.fit(font, soundName(id), x1 - x0 - 14), x0 + 4, ry + 2,
                    current ? t.accent : t.menuText);
            if (commonCount > 0 && index == commonCount - 1) {
                g.fill(x0 + 3, ry + SOUND_ROW_H - 1, x1 - 7, ry + SOUND_ROW_H, t.menuSwitchOff);
            }
            hits.add(new Hit(x0, ry, x1 - 4, ry + SOUND_ROW_H, () -> {
                sound.id = id;
                Game.play(sound);
            }));
        }
        if (list.size() > SOUND_ROWS) {
            int trackH = listBottom - listTop;
            int thumbH = Math.max(8, trackH * SOUND_ROWS / list.size());
            int thumbY = listTop + Math.round((trackH - thumbH) * (soundScroll / (float) (list.size() - SOUND_ROWS)));
            g.fill(x1 - 3, listTop, x1 - 1, listBottom, t.scrollTrack);
            g.fill(x1 - 3, thumbY, x1 - 1, thumbY + thumbH, t.accent);
        } else if (list.isEmpty()) {
            Draw.text(g, font, "No sound matches", x0 + 4, listTop + 2, t.menuTextDim);
        }

        int sy = listBottom + 10;
        Draw.text(g, font, "Volume", x0, sy - 4, t.menuText);
        drawSlider(g, t, font, volumeSlider, x1, sy);
        sy += 16;
        Draw.text(g, font, "Pitch", x0, sy - 4, t.menuText);
        drawSlider(g, t, font, pitchSlider, x1, sy);

        int by = sy + 10;
        int playW = Draw.width(font, "Play") + 16;
        int resetW = Draw.width(font, "Reset") + 12;
        int playX = x1 - playW;
        int resetX = playX - 4 - resetW;
        boolean playHover = mouseX >= playX && mouseX < x1 && mouseY >= by && mouseY < by + 14;
        Draw.round(g, playX, by, x1, by + 14, playHover ? t.accent : t.menuSwitchOff);
        drawPlayIcon(g, playX + 5, by + 3, playHover ? t.onAccent : t.menuText);
        Draw.text(g, font, "Play", playX + 12, by + 3, playHover ? t.onAccent : t.menuText);
        hits.add(new Hit(playX, by, x1, by + 14, () -> Game.play(sound)));
        boolean resetHover = mouseX >= resetX && mouseX < resetX + resetW && mouseY >= by && mouseY < by + 14;
        Draw.round(g, resetX, by, resetX + resetW, by + 14, resetHover ? t.accent : t.menuSwitchOff);
        Draw.text(g, font, "Reset", resetX + 6, by + 3, resetHover ? t.onAccent : t.menuText);
        hits.add(new Hit(resetX, by, resetX + resetW, by + 14, () -> {
            sound.reset();
            Game.play(sound);
        }));
        String full = Draw.fit(font, soundName(sound.id), resetX - x0 - 6);
        Draw.text(g, font, full, x0, by + 3, t.menuTextDim);
    }

    private int[] soundListBox;

    private void drawToggle(GuiGraphicsExtractor g, Theme t, Option o, int right, int mid) {
        boolean on = o.getBool.getAsBoolean();
        int x = right - 22;
        int y = mid - 6;
        Draw.round(g, x, y, x + 22, y + 12, on ? t.accent : t.menuSwitchOff);
        int knobX = on ? x + 12 : x + 2;
        Draw.round(g, knobX, y + 2, knobX + 8, y + 10, t.menuKnob);
        hits.add(new Hit(x - 4, y - 3, x + 26, y + 15, () -> {
            o.setBool.accept(!on);
            changed();
            Game.click();
        }));
    }

    private void drawSlider(GuiGraphicsExtractor g, Theme t, Font font, Option o, int right, int mid) {
        int value = o.getInt.getAsInt();
        int trackW = CONTROL_W - 22;
        int x = right - trackW;
        float progress = (value - o.min) / (float) (o.max - o.min);
        int knob = x + Math.round(progress * trackW);
        String label = o.format != null ? o.format.apply(value) : String.valueOf(value);
        Draw.text(g, font, label, x - 6 - Draw.width(font, label), mid - 4, t.menuTextDim);
        g.fill(x, mid - 1, x + trackW, mid + 1, t.menuSwitchOff);
        g.fill(x, mid - 1, knob, mid + 1, t.accent);
        Draw.round(g, knob - 3, mid - 5, knob + 3, mid + 5, t.menuKnob);
        hits.add(new Hit(x - 4, mid - 7, x + trackW + 4, mid + 7, () -> {
            dragSlider = o;
            sliderX = x;
            sliderW = trackW;
            updateSlider();
        }));
    }

    private void updateSlider() {
        float progress = Math.max(0f, Math.min(1f, (mouseX - sliderX) / (float) sliderW));
        int value = dragSlider.min + Math.round(progress * (dragSlider.max - dragSlider.min));
        if (value != dragSlider.getInt.getAsInt()) {
            dragSlider.setInt.accept(value);
            changed();
        }
    }

    private void drawChoice(GuiGraphicsExtractor g, Theme t, Font font, Option o, int right, int mid) {
        int x = right - CONTROL_W;
        int y = mid - 7;
        boolean open = openChoice == o;
        Draw.round(g, x, y, right, y + 14, t.menuField);
        Draw.text(g, font, Draw.fit(font, o.getText.get(), CONTROL_W - 18), x + 5, y + 3, t.menuText);
        Draw.text(g, font, open ? "^" : "v", right - 9, y + 3, t.menuTextDim);
        if (open) {
            choiceX = x;
            choiceY = y + 15;
            choiceW = CONTROL_W;
        }
        hits.add(new Hit(x, y, right, y + 14, () -> {
            openChoice = open ? null : o;
            openSound = null;
            unfocus();
            Game.click();
        }));
    }

    private void drawChoicePopup(GuiGraphicsExtractor g, Theme t, Font font) {
        Option o = openChoice;
        int h = o.choices.size() * 12 + 4;
        int y = choiceY + h > wy1 - 2 ? choiceY - 15 - h - 1 : choiceY;
        g.nextStratum();
        Draw.round(g, choiceX - 1, y - 1, choiceX + choiceW + 1, y + h + 1, t.border);
        Draw.round(g, choiceX, y, choiceX + choiceW, y + h, t.menuField);
        hits.add(new Hit(0, 0, this.width, this.height, () -> openChoice = null));
        int rowY = y + 2;
        for (String choice : o.choices) {
            boolean current = choice.equalsIgnoreCase(o.getText.get());
            boolean hover = mouseX >= choiceX && mouseX < choiceX + choiceW && mouseY >= rowY && mouseY < rowY + 12;
            if (hover) g.fill(choiceX + 1, rowY, choiceX + choiceW - 1, rowY + 12, t.menuCardHover);
            Draw.text(g, font, choice, choiceX + 5, rowY + 2, current ? t.accent : t.menuText);
            hits.add(new Hit(choiceX, rowY, choiceX + choiceW, rowY + 12, () -> {
                o.setText.accept(choice);
                openChoice = null;
                changed();
                Game.click();
            }));
            rowY += 12;
        }
    }

    private void drawButton(GuiGraphicsExtractor g, Theme t, Font font, Option o, int right, int mid) {
        int w = Draw.width(font, o.buttonLabel) + 16;
        int x = right - w;
        int y = mid - 7;
        boolean hover = mouseX >= x && mouseX < right && mouseY >= y && mouseY < y + 14;
        Draw.round(g, x, y, right, y + 14, hover ? t.accent : t.menuSwitchOff);
        Draw.text(g, font, o.buttonLabel, x + 8, y + 3, hover ? t.onAccent : t.menuText);
        hits.add(new Hit(x, y, right, y + 14, () -> {
            o.action.run();
            changed();
            Game.click();
        }));
    }

    private static final int MACRO_ROW = 17;
    private static final int KEY_W = 70;
    private WindChatConfig.ChatMacro capturing;

    private void drawMacros(GuiGraphicsExtractor g, Theme t, Font font, Option o, int x0, int y, int width) {
        List<WindChatConfig.ChatMacro> list = o.macros.get();
        for (int i = 0; i < list.size(); i++) {
            WindChatConfig.ChatMacro m = list.get(i);
            int index = i;

            boolean waiting = capturing == m;
            boolean hoverKey = mouseX >= x0 && mouseX < x0 + KEY_W && mouseY >= y && mouseY < y + 14;
            Draw.round(g, x0, y, x0 + KEY_W, y + 14, waiting ? t.accent : hoverKey ? t.menuCardHover : t.menuField);
            String keyText = waiting ? "Press a key" : m.key.isEmpty() ? "Set key" : Macros.keyLabel(m.key);
            int keyColor = waiting ? t.onAccent : m.key.isEmpty() ? t.menuTextDim : t.menuText;
            Draw.text(g, font, Draw.fit(font, keyText, KEY_W - 10), x0 + 5, y + 3, keyColor);
            hits.add(new Hit(x0, y, x0 + KEY_W, y + 14, () -> {
                capturing = m;
                Game.click();
            }));

            int fx = x0 + KEY_W + 3;
            int fw = width - KEY_W - 3 - 3 - 14;
            drawField(g, t, font, "macro:" + i, fx, y, fw, m.command, "/command or message", s -> {
                m.command = s;
                changed();
            }, this::unfocus);

            int rx = fx + fw + 3;
            boolean hoverX = mouseX >= rx && mouseX < rx + 14 && mouseY >= y && mouseY < y + 14;
            Draw.round(g, rx, y, rx + 14, y + 14, hoverX ? t.menuCardHover : t.menuField);
            Draw.text(g, font, "x", rx + 5, y + 3, hoverX ? t.menuDanger : t.menuTextDim);
            hits.add(new Hit(rx, y, rx + 14, y + 14, () -> {
                if (capturing == list.get(index)) capturing = null;
                list.remove(index);
                unfocus();
                changed();
                Game.click();
            }));
            y += MACRO_ROW;
        }

        String label = "+ Add macro";
        int bw = Draw.width(font, label) + 14;
        boolean hover = mouseX >= x0 && mouseX < x0 + bw && mouseY >= y && mouseY < y + 14;
        Draw.round(g, x0, y, x0 + bw, y + 14, hover ? t.accent : t.menuSwitchOff);
        Draw.text(g, font, label, x0 + 7, y + 3, hover ? t.onAccent : t.menuText);
        hits.add(new Hit(x0, y, x0 + bw, y + 14, () -> {
            WindChatConfig.ChatMacro m = new WindChatConfig.ChatMacro();
            list.add(m);
            capturing = m;
            changed();
            Game.click();
        }));
    }

    private int chipWidth(Font font, String item, int maxW) {
        return Math.min(maxW, Draw.width(font, item) + 17);
    }

    private int chipRows(Font font, List<String> items, int width) {
        if (items.isEmpty()) return 0;
        int rows = 1;
        int x = 0;
        for (String item : items) {
            int w = chipWidth(font, item, width);
            if (x > 0 && x + w > width) {
                rows++;
                x = 0;
            }
            x += w + 3;
        }
        return rows;
    }

    private void drawList(GuiGraphicsExtractor g, Theme t, Font font, Option o, int x0, int y, int width) {
        List<String> items = o.items.get();
        int x = 0;
        for (int i = 0; i < items.size(); i++) {
            int index = i;
            String item = items.get(i);
            int w = chipWidth(font, item, width);
            if (x > 0 && x + w > width) {
                x = 0;
                y += 13;
            }
            int cx = x0 + x;
            boolean hoverX = mouseX >= cx + w - 11 && mouseX < cx + w && mouseY >= y && mouseY < y + 11;
            Draw.round(g, cx, y, cx + w, y + 11, t.menuSwitchOff);
            Draw.text(g, font, Draw.fit(font, item, w - 17), cx + 4, y + 2, t.menuText);
            Draw.text(g, font, "x", cx + w - 9, y + 1, hoverX ? t.menuDanger : t.menuTextDim);
            hits.add(new Hit(cx + w - 11, y, cx + w, y + 11, () -> {
                o.removeItem.accept(index);
                changed();
                Game.click();
            }));
            x += w + 3;
        }
        if (!items.isEmpty()) y += 13;

        int addW = 16;
        int fieldW = Math.min(170, width - addW - 3);
        Runnable add = () -> {
            String draft = drafts.getOrDefault(o, "").trim();
            if (draft.isEmpty()) return;
            o.addItem.accept(draft);
            drafts.remove(o);
            if (("list:" + o.id).equals(focusId)) buffer = "";
            changed();
        };
        drawField(g, t, font, "list:" + o.id, x0, y, fieldW, drafts.getOrDefault(o, ""), o.hint,
                s -> drafts.put(o, s), add);
        int bx = x0 + fieldW + 3;
        boolean hover = mouseX >= bx && mouseX < bx + addW && mouseY >= y && mouseY < y + 14;
        Draw.round(g, bx, y, bx + addW, y + 14, hover ? t.accent : t.menuSwitchOff);
        Draw.text(g, font, "+", bx + 5, y + 3, hover ? t.onAccent : t.menuText);
        hits.add(new Hit(bx, y, bx + addW, y + 14, () -> {
            add.run();
            Game.click();
        }));
    }

    private void drawField(GuiGraphicsExtractor g, Theme t, Font font, String id, int x, int y, int w,
                           String value, String hint, Consumer<String> typed, Runnable enter) {
        boolean focused = id.equals(focusId);
        Draw.round(g, x, y, x + w, y + 14, t.menuField);
        if (focused) g.fill(x + 2, y + 13, x + w - 2, y + 14, t.accent);
        String shown = focused ? buffer : value;
        if (shown.isEmpty() && !focused) {
            Draw.text(g, font, Draw.fit(font, hint, w - 10), x + 5, y + 3, 0xFF5E6772);
        } else {
            String visible = shown;
            while (Draw.width(font, visible) > w - 12 && visible.length() > 1) visible = visible.substring(1);
            Draw.text(g, font, visible, x + 5, y + 3, t.menuText);
            if (focused && System.currentTimeMillis() / 500 % 2 == 0) {
                int cursorX = x + 5 + Draw.width(font, visible);
                g.fill(cursorX, y + 3, cursorX + 1, y + 11, t.menuText);
            }
        }
        hits.add(new Hit(x, y, x + w, y + 14, () -> {
            fieldClicked = true;
            Game.startTyping(this);
            focusId = id;
            buffer = value;
            onType = typed;
            onEnter = enter;
            openChoice = null;
        }));
    }

    private void unfocus() {
        if (focusId != null) Game.stopTyping(this);
        focusId = null;
        buffer = "";
        onType = null;
        onEnter = null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        mouseX = (int) event.x();
        mouseY = (int) event.y();
        capturing = null;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (mouseX >= h.x0 && mouseX < h.x1 && mouseY >= h.y0 && mouseY < h.y1) {
                fieldClicked = false;
                h.action.run();
                if (!fieldClicked) unfocus();
                return true;
            }
        }
        unfocus();
        openChoice = null;
        openColor = null;
        openSound = null;
        if (mouseX < wx0 || mouseX >= wx1 || mouseY < wy0 || mouseY >= wy1) onClose();
        return true;
    }

    private boolean fieldClicked;

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (openSound != null && dragSlider != null && (dragSlider == volumeSlider || dragSlider == pitchSlider)) {
            Game.play(openSound.sound.get());
        }
        dragSlider = null;
        colorDrag = 0;
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (openSound != null && soundListBox != null && x >= soundListBox[0] && x < soundListBox[2]
                && y >= soundListBox[1] && y < soundListBox[3]) {
            soundScroll -= (int) Math.signum(scrollY) * 3;
            return true;
        }
        openSound = null;
        openChoice = null;
        openColor = null;
        scrollTarget -= (float) scrollY * 28f;
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (focusId == null || !event.isAllowedChatCharacter()) return false;
        buffer += event.codepointAsString();
        onType.accept(buffer);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (capturing != null) {
            if (event.input() == InputConstants.KEY_BACKSPACE || event.input() == InputConstants.KEY_DELETE) {
                capturing.key = "";
            } else if (!event.isEscape()) {
                capturing.key = Macros.keyName(event);
            }
            capturing = null;
            changed();
            return true;
        }
        if (focusId == null) {
            if ((openChoice != null || openColor != null || openSound != null) && event.isEscape()) {
                openChoice = null;
                openColor = null;
                openSound = null;
                return true;
            }
            return super.keyPressed(event);
        }
        if (event.isEscape()) {
            unfocus();
        } else if (event.isConfirmation()) {
            if (onEnter != null) onEnter.run();
        } else if (event.input() == InputConstants.KEY_BACKSPACE) {
            if (!buffer.isEmpty()) {
                buffer = buffer.substring(0, buffer.offsetByCodePoints(buffer.length(), -1));
                onType.accept(buffer);
            }
        } else if (event.isPaste()) {
            buffer += this.minecraft.keyboardHandler.getClipboard().replaceAll("[\\r\\n]", " ");
            onType.accept(buffer);
        }
        return true;
    }
}
