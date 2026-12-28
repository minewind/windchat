package com.windfire.windchat.ui;

import com.windfire.windchat.WindChatClient;
import com.windfire.windchat.config.WindChatConfig;
import com.windfire.windchat.core.TextTools;
import com.windfire.windchat.core.ChatMessage;
import com.windfire.windchat.core.Tab;
import com.windfire.windchat.core.Tabs;
import com.windfire.windchat.mc.ChatCapture;
import com.windfire.windchat.mc.Game;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ComponentRenderUtils;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ChatBox {
    private static final int LINE_H = 10;
    private static final int PAD = 4;
    private static final int INPUT_H = 14;
    private static final int GRIP_W = 9;
    private static final int RAIL_ROW = 11;
    private static final int HEAD_W = 11;
    private static final long FADE_MS = 800L;
    private static final int DARK_TEXT = 0xFF08131D;
    private static final int SELECTED_ROW = 0x59FFD23F;

    private static final DateTimeFormatter FMT_24 = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter FMT_12 = DateTimeFormatter.ofPattern("h:mm a").withZone(ZoneId.systemDefault());

    private record Line(ChatMessage message, FormattedCharSequence text, boolean first, int indent) {}
    private record Hit(int x0, int y0, int x1, int y1, boolean rightClick, Runnable action) {}

    private static int x0, x1;
    private static int top;
    private static int msgX0, msgTop, bottom;
    private static float textScale = 1f;
    private static int vX1, vTop;
    private static int panelBottom;
    private static int tabTop, tabBottom;
    private static int inputX0, inputX1, inputTop;
    private static int screenW, screenH;

    private static final List<Line> lines = new ArrayList<>();
    private static String layoutKey = "";
    private static Tab layoutTab;

    private static float scroll, scrollTarget;
    private static long lastFrame = System.currentTimeMillis();
    private static long lastActivity = System.currentTimeMillis();
    private static boolean wasFocused;

    private static int tabScroll;
    private static int railScroll;
    private static int railContentH;
    private static final List<Hit> hits = new ArrayList<>();
    private static float fade = 1f;

    private static int dragMode;
    private static double dragStartX, dragStartY;
    private static int dragX, dragBottom, dragWidth, dragLines;
    private static double mouseX, mouseY;

    public static void render(GuiGraphicsExtractor g, int mx, int my, boolean focused) {
        mouseX = mx;
        mouseY = my;
        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;

        if (focused != wasFocused) {
            wasFocused = focused;
            scrollTarget = 0;
            lastActivity = now;
            if (!focused) {
                endDrag();
                menuMessage = null;
            }
        }
        boolean capture = ChatCapture.hidingOverlays();
        if (focused) updateDrag();

        Theme t = Theme.current();
        computeGeometry(t, g.guiWidth(), g.guiHeight(), focused);
        rebuildLayout();
        scroll += (scrollTarget - scroll) * Math.min(1f, dt * 16f);
        if (Math.abs(scrollTarget - scroll) < 0.3f) scroll = scrollTarget;

        fade = 1f;
        if (!focused && !WindChatClient.config.chatAlwaysVisible) {
            long stay = WindChatClient.config.chatFadeSeconds * 1000L;
            if (stay <= 0) return;
            long idle = now - lastActivity;
            if (idle > stay + FADE_MS) return;
            if (idle > stay) fade = 1f - (idle - stay) / (float) FADE_MS;
        }

        hits.clear();
        messageAreas.clear();
        drawPanel(g, t);
        if (t.layout == Theme.Layout.SIDE_RAIL) {
            drawRail(g, t);
        } else {
            drawTabs(g, t, focused);
        }
        drawMessages(g, t, focused && !capture);
        if (focused) {
            drawInputRow(g, t);
            if (!capture) drawGrips(g, t);
            if (menuMessage != null && !capture) drawMessageMenu(g, t);
        }
        if (capture) ChatCapture.frameDrawn();
    }

    private record Area(int y0, int y1) {}

    private static final java.util.Map<ChatMessage, Area> messageAreas = new java.util.HashMap<>();
    private static ChatMessage menuMessage;
    private static int menuX, menuY;
    private static final String[] MENU = {"Copy message", "Copy with time", "Screenshot message", "Screenshot chat", "Copy debug info"};

    private static void openMenu(ChatMessage m) {
        menuMessage = m;
        menuX = (int) mouseX;
        menuY = (int) mouseY;
    }

    private static void drawMessageMenu(GuiGraphicsExtractor g, Theme t) {
        Font font = Game.font();
        int w = 0;
        for (String item : MENU) w = Math.max(w, Draw.width(font, item));
        w += 14;
        int rowH = 12;
        int h = MENU.length * rowH + 4;
        int x = Math.min(menuX, screenW - w - 2);
        int y = menuY + h > screenH - 2 ? menuY - h : menuY;
        g.nextStratum();

        hits.add(new Hit(0, 0, screenW, screenH, false, () -> menuMessage = null));
        hits.add(new Hit(0, 0, screenW, screenH, true, () -> menuMessage = null));

        Draw.roundRect(g, x - 1, y - 1, x + w + 1, y + h + 1, t.menuRadius + 1, t.border);
        Draw.roundRect(g, x, y, x + w, y + h, t.menuRadius, t.menuSidebar);
        ChatMessage m = menuMessage;
        for (int i = 0; i < MENU.length; i++) {
            int ry = y + 2 + i * rowH;
            boolean hover = mouseX >= x && mouseX < x + w && mouseY >= ry && mouseY < ry + rowH;
            if (hover) Draw.roundRect(g, x + 2, ry, x + w - 2, ry + rowH, t.menuRadius, t.tabActiveBg);
            Draw.text(g, font, MENU[i], x + 7, ry + 2, hover ? t.menuText : t.menuTextDim);
            int item = i;
            hits.add(new Hit(x, ry, x + w, ry + rowH, false, () -> menuAction(item, m)));
        }
    }

    private static void menuAction(int item, ChatMessage m) {
        menuMessage = null;
        Game.click();
        switch (item) {
            case 0 -> Game.copy(TextTools.plain(m.text));
            case 1 -> Game.copy(TextTools.plain(withTimestamp(m)));
            case 2 -> {
                Area a = messageAreas.get(m);
                if (a == null) return;
                ChatCapture.request(msgX0, Math.max(msgTop, a.y0 - 1), x1, Math.min(bottom, a.y1 + 1), "the message");
            }
            case 3 -> ChatCapture.request(x0, top, x1, bottom + footerH(Theme.current()), "the chat");
            default -> {
                Game.copy(debugInfo(m));
                Game.tell("[WindChat] Copied debug info for that message. Paste it where you report the problem.");
            }
        }
    }

    private static String debugInfo(ChatMessage m) {
        String version = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("windchat")
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
        StringBuilder sb = new StringBuilder();
        sb.append("WindChat ").append(version).append(" debug info\n");
        sb.append("Channel: ").append(m.channel);
        if (m.dmPartner != null) sb.append(" (DM with ").append(m.dmPartner).append(")");
        if (m.addonTabId != null) sb.append(" (addon tab ").append(m.addonTabId).append(")");
        sb.append("\nMention: ").append(m.mention);
        sb.append("\nSender: ").append(m.sender != null ? m.sender.getProfile().name() : "none")
                .append(" (guess ").append(m.senderGuess).append(")");
        sb.append("\nPlain: ").append(m.plain);
        Component raw = m.original != null ? m.original : m.text;
        sb.append("\nRaw: ");
        try {
            var level = Game.mc().level;
            com.mojang.serialization.DynamicOps<com.google.gson.JsonElement> ops = level != null
                    ? level.registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE)
                    : com.mojang.serialization.JsonOps.INSTANCE;
            sb.append(net.minecraft.network.chat.ComponentSerialization.CODEC.encodeStart(ops, raw)
                    .result().map(Object::toString).orElse(raw.getString()));
        } catch (Exception e) {
            sb.append(raw.getString());
        }
        return sb.toString();
    }

    public static void collectClickableText(ActiveTextCollector collector) {
        ActiveTextCollector.Parameters old = collector.defaultParameters();
        org.joml.Matrix3x2f pose = new org.joml.Matrix3x2f(old.pose());
        applyTextScale(pose);
        collector.defaultParameters(old.withScissor(msgX0, x1, msgTop, bottom).withPose(pose));
        emitLines(null, collector, null);
        collector.defaultParameters(old);
    }

    public static boolean mouseClicked(double mx, double my, boolean left, boolean right) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (mx < h.x0 || mx >= h.x1 || my < h.y0 || my >= h.y1) continue;
            if (h.rightClick ? right : left) {
                mouseX = mx;
                mouseY = my;
                h.action.run();
                return true;
            }
        }
        return false;
    }

    public static void scrollLines(int amount) {
        Theme t = Theme.current();
        if (t.layout == Theme.Layout.SIDE_RAIL) {
            if (mouseX >= x0 && mouseX < msgX0 && mouseY >= top && mouseY < panelBottom) {
                int maxScroll = Math.max(0, railContentH - (panelBottom - top));
                railScroll = Math.max(0, Math.min(maxScroll, railScroll - amount * RAIL_ROW));
                return;
            }
        } else if (mouseY >= tabTop && mouseY < tabBottom && mouseX >= x0 && mouseX < x1) {
            List<Tab> tabs = Tabs.visible();
            int index = tabs.indexOf(Tabs.active()) + (amount > 0 ? -1 : 1);
            if (index >= 0 && index < tabs.size()) switchTab(tabs.get(index));
            return;
        }
        scrollTarget = clampScroll(scrollTarget + amount * LINE_H);
    }

    public static void placeInput(EditBox input) {
        input.setX(inputLabelEnd() + 5);
        input.setY(inputTop + 3);
        input.setWidth(Math.max(40, inputX1 - PAD - input.getX()));
    }

    public static int fakeScreenHeight() {
        return inputTop + 3 + 12;
    }

    private static int headerH(Theme t) {
        return t.layout == Theme.Layout.TOP_TABS ? t.tabBarH : 0;
    }

    private static int footerH(Theme t) {
        return t.layout == Theme.Layout.BOTTOM_TABS ? t.tabBarH : 0;
    }

    private static int inputGap(Theme t) {
        if (t.layout == Theme.Layout.SIDE_RAIL) return 0;
        return t.floatingInput ? 3 : 2;
    }

    private static void computeGeometry(Theme t, int w, int h, boolean focused) {
        WindChatConfig cfg = WindChatClient.config;
        screenW = w;
        screenH = h;
        int width = Math.max(160, Math.min(cfg.boxWidth, w - 4));
        x0 = Math.max(0, Math.min(cfg.boxX, w - width));
        x1 = x0 + width;
        textScale = Math.max(0.4f, Math.min(1.5f, cfg.chatTextSize / 100f));
        int bodyH = Math.round((cfg.boxLines * LINE_H + 4) * textScale);
        int header = headerH(t);
        int footer = footerH(t);
        bottom = Math.max(header + bodyH, Math.min(h - cfg.boxBottom, h - INPUT_H - inputGap(t)) - footer);
        msgTop = bottom - bodyH;
        top = msgTop - header;
        tabTop = footer > 0 ? bottom : top;
        tabBottom = tabTop + t.tabBarH;

        if (t.layout == Theme.Layout.SIDE_RAIL) {
            msgX0 = x0 + t.railW;
            inputX0 = msgX0;
            inputTop = bottom;
            panelBottom = focused ? bottom + INPUT_H : bottom;
        } else {
            msgX0 = x0;
            inputX0 = x0;
            panelBottom = bottom + footer;
            inputTop = panelBottom + inputGap(t);
        }
        inputX1 = x1;
        vX1 = msgX0 + Math.round((x1 - msgX0) / textScale);
        vTop = bottom - Math.round((bottom - msgTop) / textScale);
    }

    private static int textWidth() {
        return vX1 - msgX0 - PAD * 2 - 4;
    }

    private static int sx(float vx) {
        return Math.round(msgX0 + (vx - msgX0) * textScale);
    }

    private static int sy(float vy) {
        return Math.round(bottom + (vy - bottom) * textScale);
    }

    private static double vMouseX() {
        return msgX0 + (mouseX - msgX0) / textScale;
    }

    private static double vMouseY() {
        return bottom + (mouseY - bottom) / textScale;
    }

    private static void applyTextScale(org.joml.Matrix3x2f pose) {
        pose.translate(msgX0, bottom);
        pose.scale(textScale, textScale);
        pose.translate(-msgX0, -bottom);
    }

    private static void rebuildLayout() {
        Tab tab = Tabs.active();
        int width = textWidth();
        String tsMode = WindChatClient.config.timestampMode;
        boolean heads = WindChatClient.config.chatHeads;
        String key = Tabs.version + "|" + tab.id + "|" + width + "|" + tsMode + "|" + heads + "|" + System.currentTimeMillis() / 1000;
        if (key.equals(layoutKey)) return;
        layoutKey = key;

        int before = lines.size();
        boolean sameTab = tab == layoutTab;
        layoutTab = tab;
        tab.unread = 0;

        Font font = Game.font();
        int buttonsW = tpButtonsWidth(font);
        lines.clear();
        for (ChatMessage m : Tabs.messages) {
            if (!tab.accepts(m)) continue;
            boolean teleport = m.tpCommand != null;
            int indent = heads && m.sender != null ? HEAD_W : 0;
            int wrapW = (teleport ? width - buttonsW : width) - indent;
            int wrapKey = wrapW * 31 + tsMode.hashCode();
            if (m.lines == null || m.linesKey != wrapKey) {
                m.lines = ComponentRenderUtils.wrapComponents(withTimestamp(m), wrapW, font);
                m.linesKey = wrapKey;
            }
            for (int i = 0; i < m.lines.size(); i++) lines.add(new Line(m, m.lines.get(i), i == 0, indent));
        }

        if (!sameTab) {
            scroll = scrollTarget = 0;
        } else if (lines.size() > before) {
            int added = (lines.size() - before) * LINE_H;
            lastActivity = System.currentTimeMillis();
            if (scrollTarget > 0) {
                scrollTarget += added;
                scroll += added;
            } else {
                scroll = Math.min(scroll + added, LINE_H * 3);
            }
        }
        scrollTarget = clampScroll(scrollTarget);
    }

    private static Component withTimestamp(ChatMessage m) {
        String mode = WindChatClient.config.timestampMode;
        if (mode == null || mode.equalsIgnoreCase("OFF")) return m.text;
        DateTimeFormatter fmt = mode.equalsIgnoreCase("12H") ? FMT_12 : FMT_24;
        String stamp = "[" + fmt.format(Instant.ofEpochMilli(m.time)) + "] ";
        MutableComponent out = Component.empty();
        out.append(Component.literal(stamp).setStyle(Style.EMPTY.withColor(Theme.current().timestamp)));
        out.append(m.text);
        return out;
    }

    private static float clampScroll(float value) {
        int bodyH = bottom - vTop - 4;
        int max = Math.max(0, lines.size() * LINE_H - bodyH);
        return Math.max(0, Math.min(max, value));
    }

    private static void drawPanel(GuiGraphicsExtractor g, Theme t) {
        if (t.panelBorder) {
            rrect(g, x0 - 1, top - 1, x1 + 1, panelBottom + 1, t.panelRadius + 1, bg(t.border));
        }
        rrect(g, x0, top, x1, panelBottom, t.panelRadius, bg(t.panel));
    }

    private static boolean pills(Theme t) {
        return t.tabStyle == Theme.TabStyle.PILL;
    }

    private static int tabWidth(Theme t, Font font, Tab tab) {
        int w = Draw.width(font, tab.label) + (pills(t) ? 12 : 10);
        if (tab.unread > 0 && tab != Tabs.active()) w += 3 + badgeWidth(font, tab.unread);
        return w + (pills(t) ? 3 : 0);
    }

    private static void drawTabs(GuiGraphicsExtractor g, Theme t, boolean focused) {
        Font font = Game.font();
        boolean below = t.layout == Theme.Layout.BOTTOM_TABS;
        int edge = below ? tabTop : tabBottom - 1;
        if (pills(t)) {
            fill(g, x0 + t.panelRadius, edge, x1 - t.panelRadius, edge + 1, t.separator);
        } else {
            fill(g, x0, tabTop, x1, tabBottom, bg(t.tabBar));
            fill(g, x0, edge, x1, edge + 1, bg(t.border));
        }

        List<Tab> tabs = Tabs.visible();
        Tab active = Tabs.active();
        int left = x0 + (pills(t) ? 4 : 0);
        int right = focused && !below ? x1 - GRIP_W * 2 - (pills(t) ? 3 : 0) : x1 - (pills(t) ? 4 : 0);

        int total = 0;
        int[] widths = new int[tabs.size()];
        for (int i = 0; i < tabs.size(); i++) {
            widths[i] = tabWidth(t, font, tabs.get(i));
            total += widths[i];
        }

        int start = 0;
        int end = tabs.size();
        if (total > right - left) {
            int moreW = Draw.width(font, "+99") + 14;
            tabScroll = Math.max(0, Math.min(tabScroll, tabs.size() - 1));
            int activeIndex = tabs.indexOf(active);
            if (activeIndex < tabScroll) tabScroll = activeIndex;
            while (true) {
                start = tabScroll;
                end = start;
                int used = 0;
                while (end < tabs.size() && used + widths[end] <= right - left - moreW) used += widths[end++];
                if (end == start) end = start + 1;
                if (activeIndex < end || tabScroll >= tabs.size() - 1) break;
                tabScroll++;
            }
            right -= moreW;
            drawMoreButton(g, t, font, tabs, start, end, right, moreW);
        } else {
            tabScroll = 0;
        }

        int x = left;
        for (int i = start; i < end; i++) {
            Tab tab = tabs.get(i);
            int w = widths[i];
            if (pills(t)) {
                drawPillTab(g, t, font, tab, x, w - 3);
            } else {
                drawUnderlineTab(g, t, font, tab, x, w);
            }
            hits.add(new Hit(x, tabTop, x + w, tabBottom, false, () -> switchTab(tab)));
            if (tab.kind == Tab.Kind.DM) {
                hits.add(new Hit(x, tabTop, x + w, tabBottom, true, () -> Tabs.closeDm(tab)));
            }
            x += w;
        }
    }

    private static void drawUnderlineTab(GuiGraphicsExtractor g, Theme t, Font font, Tab tab, int x, int w) {
        boolean isActive = tab == Tabs.active();
        if (isActive) {
            boolean below = t.layout == Theme.Layout.BOTTOM_TABS;
            int lineY = below ? tabTop : tabBottom - 2;
            fill(g, x, tabTop, x + w, below ? tabBottom : tabBottom - 1, t.tabActiveBg);
            fill(g, x, lineY, x + w, lineY + 2, t.accent);
        }
        int color = isActive || tab.unread > 0 ? t.tabTextActive : t.tabLabelColor(tab);
        text(g, font, tab.label, x + 5, tabTop + 3, color);
        if (tab.unread > 0 && !isActive) {
            drawBadge(g, t, font, x + 5 + Draw.width(font, tab.label) + 3, tabTop + 2, tab.unread, t.badge);
        }
    }

    private static void drawPillTab(GuiGraphicsExtractor g, Theme t, Font font, Tab tab, int x, int w) {
        boolean isActive = tab == Tabs.active();
        int y0 = tabTop + 3;
        int y1 = tabBottom - 3;
        int own = t.tabLabelColor(tab);
        boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y0 && mouseY < y1;
        rrect(g, x, y0, x + w, y1, 999, isActive ? t.accent : hover ? 0x24FFFFFF : bg(t.tabPill));
        int textY = y0 + (y1 - y0 - 8) / 2;
        text(g, font, tab.label, x + 6, textY, isActive ? t.onAccent : own);
        if (tab.unread > 0 && !isActive) {
            int badgeColor = t.coloredTabs && own != t.tabText ? own : t.badge;
            drawBadge(g, t, font, x + 6 + Draw.width(font, tab.label) + 3, textY - 1, tab.unread, badgeColor);
        }
    }

    private static void drawMoreButton(GuiGraphicsExtractor g, Theme t, Font font, List<Tab> tabs,
                                       int start, int end, int x, int w) {
        int hidden = tabs.size() - (end - start);
        int unread = 0;
        for (int i = 0; i < tabs.size(); i++) {
            if (i < start || i >= end) unread += tabs.get(i).unread;
        }
        String label = "+" + hidden;
        if (pills(t)) {
            rrect(g, x, tabTop + 3, x + w - 3, tabBottom - 3, 999, bg(t.tabPill));
        } else {
            fill(g, x, tabTop, x + 1, tabBottom - 1, bg(t.border));
        }
        int textY = pills(t) ? tabTop + 3 + (tabBottom - tabTop - 6 - 8) / 2 : tabTop + 3;
        text(g, font, label, x + 5, textY, unread > 0 ? t.badge : t.tabText);
        text(g, font, ">", x + 6 + Draw.width(font, label) + 1, textY, t.tabText);
        int next = end >= tabs.size() ? 0 : end;
        hits.add(new Hit(x, tabTop, x + w, tabBottom, false, () -> {
            tabScroll = next;
            switchTab(Tabs.visible().get(Math.min(next, Tabs.visible().size() - 1)));
        }));
    }

    private static void drawRail(GuiGraphicsExtractor g, Theme t) {
        Font font = Game.font();
        int railX1 = msgX0;

        g.enableScissor(x0, top, railX1, panelBottom);
        rrect(g, x0, top, railX1 + t.panelRadius + 1, panelBottom, t.panelRadius, bg(t.tabBar & 0x99FFFFFF));
        g.disableScissor();
        fill(g, railX1 - 1, top, railX1, panelBottom, bg(t.border));

        List<Tab> mainTabs = new ArrayList<>();
        List<Tab> addonTabs = new ArrayList<>();
        List<Tab> dmTabs = new ArrayList<>();
        for (Tab tab : Tabs.visible()) {
            if (tab.kind == Tab.Kind.ADDON) addonTabs.add(tab);
            else if (tab.kind == Tab.Kind.DM) dmTabs.add(tab);
            else mainTabs.add(tab);
        }

        int maxScroll = Math.max(0, railContentH - (panelBottom - top));
        railScroll = Math.max(0, Math.min(maxScroll, railScroll));

        g.enableScissor(x0, top, railX1 - 1, panelBottom);
        int y = top + 3 - railScroll;
        for (Tab tab : mainTabs) y = drawRailTab(g, t, font, tab, y);
        if (!addonTabs.isEmpty()) {
            y = drawRailHeading(g, t, font, "ADDONS", y);
            for (Tab tab : addonTabs) y = drawRailTab(g, t, font, tab, y);
        }
        if (!dmTabs.isEmpty()) {
            y = drawRailHeading(g, t, font, "DMS", y);
            for (Tab tab : dmTabs) y = drawRailTab(g, t, font, tab, y);
        }
        g.disableScissor();
        railContentH = y + railScroll - top + 3;

        int fadeColor = t.panel & 0xFFFFFF;
        if (railContentH - railScroll > panelBottom - top) {
            for (int i = 0; i < 6; i++) {
                fill(g, x0 + 2, panelBottom - 6 + i, railX1 - 1, panelBottom - 5 + i, ((i + 1) * 36 << 24) | fadeColor);
            }
        }
        if (railScroll > 0) {
            for (int i = 0; i < 6; i++) {
                fill(g, x0 + 2, top + 5 - i, railX1 - 1, top + 6 - i, ((i + 1) * 36 << 24) | fadeColor);
            }
        }
    }

    private static int drawRailHeading(GuiGraphicsExtractor g, Theme t, Font font, String label, int y) {
        y += 2;
        text(g, font, label, x0 + 7, y, t.menuTextDim & 0xB0FFFFFF);
        return y + 9;
    }

    private static int drawRailTab(GuiGraphicsExtractor g, Theme t, Font font, Tab tab, int y) {
        boolean isActive = tab == Tabs.active();
        int rx0 = x0 + 3;
        int rx1 = msgX0 - 4;
        int y1 = y + RAIL_ROW - 1;
        boolean hover = mouseX >= rx0 && mouseX < rx1 && mouseY >= y && mouseY < y1;
        if (isActive) {
            rrect(g, rx0, y, rx1, y1, t.badgeRadius, t.accent);
        } else if (hover) {
            rrect(g, rx0, y, rx1, y1, t.badgeRadius, 0x1AFFFFFF);
        }
        int own = t.tabLabelColor(tab);
        int color = isActive ? t.onAccent : tab.unread > 0 && own == t.tabText ? t.tabTextActive : own;
        int badgeW = tab.unread > 0 && !isActive ? badgeWidth(font, tab.unread) + 3 : 0;
        text(g, font, Draw.fit(font, tab.label, rx1 - rx0 - 8 - badgeW), rx0 + 4, y + 1, color);
        if (badgeW > 0) {
            drawBadge(g, t, font, rx1 - 2 - badgeWidth(font, tab.unread), y + 1, tab.unread, t.badge);
        }
        if (y1 > top && y < panelBottom) {
            int cy0 = Math.max(y, top);
            int cy1 = Math.min(y1, panelBottom);
            hits.add(new Hit(rx0, cy0, rx1, cy1, false, () -> switchTab(tab)));
            if (tab.kind == Tab.Kind.DM) hits.add(new Hit(rx0, cy0, rx1, cy1, true, () -> Tabs.closeDm(tab)));
        }
        return y + RAIL_ROW;
    }

    private static String badgeLabel(int count) {
        return count > 99 ? "99+" : String.valueOf(count);
    }

    private static int badgeWidth(Font font, int count) {
        return Math.max(9, Draw.width(font, badgeLabel(count)) + 4);
    }

    private static void drawBadge(GuiGraphicsExtractor g, Theme t, Font font, int x, int y, int count, int color) {
        String label = badgeLabel(count);
        int w = badgeWidth(font, count);
        rrect(g, x, y, x + w, y + 9, t.badgeRadius, color);
        int textColor = faded(t.badgeText);
        if ((textColor >>> 24) >= 8) Draw.textCentered(g, font, label, x + w / 2f, y + 4.5f, textColor);
    }

    private static void drawGrips(GuiGraphicsExtractor g, Theme t) {
        int gy;
        if (t.layout != Theme.Layout.TOP_TABS) {
            gy = msgTop + 2;
            rrect(g, x1 - GRIP_W * 2 - 2, msgTop + 1, x1 - 1, msgTop + 12, 2, bg(t.tabBar));
        } else {
            gy = top + (msgTop - top - 7) / 2;
        }
        int gx = x1 - GRIP_W * 2 - (pills(t) ? 3 : 0);

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 2; col++) {
                fill(g, gx + 2 + col * 3, gy + row * 3, gx + 3 + col * 3, gy + 1 + row * 3, t.grip);
            }
        }
        hits.add(new Hit(gx, gy - 3, gx + GRIP_W, gy + 10, false, () -> startDrag(1)));

        int rx = gx + GRIP_W;
        fill(g, rx + 2, gy, rx + 7, gy + 1, t.grip);
        fill(g, rx + 6, gy, rx + 7, gy + 5, t.grip);
        hits.add(new Hit(rx, gy - 3, rx + GRIP_W, gy + 10, false, () -> startDrag(2)));
    }

    private static void switchTab(Tab tab) {
        Tabs.switchTo(tab);
        Game.click();
    }

    private static void drawMessages(GuiGraphicsExtractor g, Theme t, boolean focused) {
        g.enableScissor(msgX0, msgTop, x1, bottom);
        g.pose().pushMatrix();
        applyTextScale(g.pose());
        GuiGraphicsExtractor.HoveredTextEffects effects = focused
                ? GuiGraphicsExtractor.HoveredTextEffects.TOOLTIP_AND_CURSOR
                : GuiGraphicsExtractor.HoveredTextEffects.NONE;
        ActiveTextCollector collector = g.textRenderer(effects);
        collector.defaultParameters(collector.defaultParameters().withOpacity(fade));
        emitLines(g, collector, t);
        g.pose().popMatrix();
        g.disableScissor();

        int bodyH = bottom - vTop - 4;
        int contentH = lines.size() * LINE_H;
        if (contentH > bodyH && (focused || scroll > 0)) {
            int inset = t.panelRadius > 3 ? 3 : 0;
            int trackTop = msgTop + 1 + inset;
            int trackH = bottom - trackTop - 1 - inset;
            int thumbH = Math.max(8, trackH * bodyH / contentH);
            float progress = scroll / (float) (contentH - bodyH);
            int thumbY = trackTop + Math.round((trackH - thumbH) * (1f - progress));
            int bx = x1 - 2 - inset;
            int radius = t.panelRadius > 0 ? 999 : 0;
            rrect(g, bx, trackTop, bx + 2, trackTop + trackH, radius, t.scrollTrack);
            rrect(g, bx, thumbY, bx + 2, thumbY + thumbH, radius, t.accent);
        }
    }

    private static void emitLines(GuiGraphicsExtractor g, ActiveTextCollector collector, Theme t) {
        Font font = Game.font();
        int textX = msgX0 + PAD + 1;
        int baseY = bottom - 2 + Math.round(scroll);
        for (int i = lines.size() - 1; i >= 0; i--) {
            int y = baseY - (lines.size() - i) * LINE_H;
            if (y >= bottom) continue;
            if (y + LINE_H <= vTop) break;
            Line line = lines.get(i);
            if (g != null) {
                ChatMessage msg = line.message;
                int sy0 = sy(y), sy1 = sy(y + LINE_H);
                Area a = messageAreas.get(msg);
                messageAreas.put(msg, a == null ? new Area(sy0, sy1) : new Area(Math.min(a.y0, sy0), Math.max(a.y1, sy1)));
                if (wasFocused) {
                    hits.add(new Hit(msgX0, Math.max(sy0, msgTop), x1, Math.min(sy1, bottom), true, () -> openMenu(msg)));
                }
            }
            int rowColor = line.message == menuMessage ? SELECTED_ROW : line.message.mention ? t.mentionRow : 0;
            if (g != null && rowColor != 0) {
                if (t.panelRadius > 3) {
                    rrect(g, msgX0 + 2, y, vX1 - 5, y + LINE_H, 2, rowColor);
                } else {
                    fill(g, msgX0, y, vX1 - 2, y + LINE_H, rowColor);
                }
            }
            if (g != null && line.first && line.indent > 0) {
                int alpha = Math.round(255 * fade);
                PlayerFaceExtractor.extractRenderState(g, line.message.sender.getSkin(), textX, y + 1, 8,
                        (alpha << 24) | 0xFFFFFF);
            }
            collector.accept(textX + line.indent, y + 1, line.text);
            if (g != null && line.first && line.message.tpCommand != null) {
                drawTpButtons(g, t, font, line.message, y);
            }
        }
    }

    private static int tpButtonsWidth(Font font) {
        return Draw.width(font, "Accept") + 8 + 3 + Draw.width(font, "Ignore") + 8 + 4;
    }

    private static void drawTpButtons(GuiGraphicsExtractor g, Theme t, Font font, ChatMessage m, int y) {
        int ignoreW = Draw.width(font, "Ignore") + 8;
        int acceptW = Draw.width(font, "Accept") + 8;
        int ix = vX1 - 4 - PAD - ignoreW;
        int ax = ix - 3 - acceptW;
        boolean live = m.tpPending();
        int acceptColor = live ? t.accept : 0xFF000000 | Theme.mix(t.accept, 0x4A4F57, 0.6f);
        int ignoreColor = live ? t.ignore : 0xFF000000 | Theme.mix(t.ignore, 0x4A4F57, 0.6f);
        drawButton(g, t, font, "Accept", ax, y, acceptW, acceptColor, live);
        drawButton(g, t, font, "Ignore", ix, y, ignoreW, ignoreColor, false);
        if (y < vTop || y + LINE_H > bottom) return;
        hits.add(new Hit(sx(ax), sy(y), sx(ax + acceptW), sy(y + LINE_H), false, () -> {
            Game.send(m.tpCommand);
            m.tpAnswered = true;
            Tabs.version++;
            Game.click();
        }));
        hits.add(new Hit(sx(ix), sy(y), sx(ix + ignoreW), sy(y + LINE_H), false, () -> {
            if (m.tpDenyCommand != null) Game.send(m.tpDenyCommand);
            m.tpAnswered = true;
            Tabs.version++;
            Game.click();
        }));
    }

    private static void drawButton(GuiGraphicsExtractor g, Theme t, Font font, String label, int x, int y, int w,
                                   int color, boolean primary) {
        double mx = vMouseX(), my = vMouseY();
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + LINE_H;
        if (t.filledButtons) {
            int bg = primary ? color : hover ? 0x33FFFFFF : 0x24FFFFFF;
            if (primary && hover) bg = 0xFF000000 | brighten(color);
            rrect(g, x, y, x + w, y + LINE_H, t.buttonRadius, bg);
            text(g, font, label, x + 4, y + 1, primary ? DARK_TEXT : t.inputText);
        } else {
            fill(g, x, y, x + w, y + LINE_H, (color & 0xFFFFFF) | (hover ? 0x66000000 : 0x38000000));
            fill(g, x, y + LINE_H - 1, x + w, y + LINE_H, color);
            text(g, font, label, x + 4, y + 1, hover ? 0xFFFFFFFF : color);
        }
    }

    private static int brighten(int rgb) {
        int r = Math.min(255, ((rgb >> 16) & 0xFF) + 25);
        int gr = Math.min(255, ((rgb >> 8) & 0xFF) + 25);
        int b = Math.min(255, (rgb & 0xFF) + 25);
        return (r << 16) | (gr << 8) | b;
    }

    private static int inputLabelEnd() {
        Theme t = Theme.current();
        int labelW = Draw.width(Game.font(), Tabs.active().label);
        if (t.floatingInput) return inputX0 + 3 + labelW + 10;
        return inputX0 + PAD + labelW;
    }

    private static void drawInputRow(GuiGraphicsExtractor g, Theme t) {
        Font font = Game.font();
        String label = Tabs.active().label;
        if (t.floatingInput) {
            rrect(g, inputX0 - 1, inputTop - 1, inputX1 + 1, inputTop + INPUT_H + 1, 999, bg(t.border));
            rrect(g, inputX0, inputTop, inputX1, inputTop + INPUT_H, 999, bg(t.inputBg));
            int lw = Draw.width(font, label) + 10;
            rrect(g, inputX0 + 3, inputTop + 2, inputX0 + 3 + lw, inputTop + INPUT_H - 2, 999, t.accent);
            text(g, font, label, inputX0 + 8, inputTop + 3, t.onAccent);
        } else if (t.layout == Theme.Layout.SIDE_RAIL) {
            fill(g, inputX0, inputTop, inputX1, inputTop + 1, bg(t.border));
            g.enableScissor(inputX0, inputTop + 1, inputX1, inputTop + INPUT_H);
            rrect(g, inputX0 - t.panelRadius - 1, inputTop - t.panelRadius, inputX1, inputTop + INPUT_H, t.panelRadius, bg(t.tabBar & 0x99FFFFFF));
            g.disableScissor();
            text(g, font, label, inputX0 + PAD, inputTop + 3, t.accent);
        } else {
            fill(g, inputX0, inputTop, inputX1, inputTop + INPUT_H, bg(t.inputBg));
            text(g, font, label, inputX0 + PAD, inputTop + 3, t.accent);
        }
    }

    private static void startDrag(int mode) {
        WindChatConfig cfg = WindChatClient.config;
        dragMode = mode;
        dragStartX = mouseX;
        dragStartY = mouseY;
        dragX = x0;
        dragBottom = screenH - bottom;
        dragWidth = x1 - x0;
        dragLines = cfg.boxLines;
    }

    private static void updateDrag() {
        if (dragMode == 0) return;
        Theme t = Theme.current();
        WindChatConfig cfg = WindChatClient.config;
        int dx = (int) Math.round(mouseX - dragStartX);
        int dy = (int) Math.round(mouseY - dragStartY);
        int header = headerH(t);
        if (dragMode == 1) {
            cfg.boxX = Math.max(0, Math.min(screenW - dragWidth, dragX + dx));
            cfg.boxBottom = Math.max(INPUT_H + inputGap(t), Math.min(screenH - header - footerH(t) - 34, dragBottom - dy));
        } else {
            cfg.boxWidth = Math.max(160, Math.min(screenW - dragX, dragWidth + dx));
            float lineH = LINE_H * textScale;
            int maxLines = Math.max(3, (int) ((screenH - dragBottom - header - footerH(t) - 8) / lineH));
            cfg.boxLines = Math.max(3, Math.min(maxLines, dragLines - Math.round(dy / lineH)));
        }
    }

    public static void mouseReleased() {
        endDrag();
    }

    private static void endDrag() {
        if (dragMode == 0) return;
        dragMode = 0;
        WindChatClient.config.save();
    }

    private static int bg(int argb) {
        int pct = WindChatClient.config.chatOpacity;
        if (pct >= 100) return argb;
        int a = Math.round((argb >>> 24) * Math.max(0, pct) / 100f);
        return (a << 24) | (argb & 0xFFFFFF);
    }

    private static int faded(int argb) {
        if (fade >= 1f) return argb;
        int a = Math.round((argb >>> 24) * fade);
        return (a << 24) | (argb & 0xFFFFFF);
    }

    private static void fill(GuiGraphicsExtractor g, int ax, int ay, int bx, int by, int argb) {
        g.fill(ax, ay, bx, by, faded(argb));
    }

    private static void rrect(GuiGraphicsExtractor g, int ax, int ay, int bx, int by, int radius, int argb) {
        Draw.roundRect(g, ax, ay, bx, by, radius, faded(argb));
    }

    private static void text(GuiGraphicsExtractor g, Font font, String s, int x, int y, int argb) {
        int color = faded(argb);
        if ((color >>> 24) < 8) return;
        Draw.text(g, font, s, x, y, color);
    }
}
