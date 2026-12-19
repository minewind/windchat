package com.windfire.windchat.ui;

import com.windfire.windchat.WindChatClient;
import com.windfire.windchat.mc.Game;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

import java.util.List;

public class Draw {
    public static final List<String> FONTS = List.of("Figtree", "Figtree Medium", "Minecraft");

    private static final int MAX_SCALE = 8;
    private static final Style[] FIGTREE = fontStyles("figtree_");
    private static final Style[] FIGTREE_MEDIUM = fontStyles("figtree_medium_");
    private static final Style[] FIGTREE_BOLD = fontStyles("figtree_bold_");

    private static Style[] fontStyles(String prefix) {
        Style[] styles = new Style[MAX_SCALE + 1];
        for (int s = 1; s <= MAX_SCALE; s++) {
            styles[s] = Style.EMPTY.withFont(new FontDescription.Resource(
                    Identifier.fromNamespaceAndPath("windchat", prefix + s)));
        }
        return styles;
    }

    private static int scale() {
        return Math.max(1, Math.min(MAX_SCALE, Game.mc().getWindow().getGuiScale()));
    }

    private static String fontName() {
        String f = WindChatClient.config.interfaceFont;
        return f == null ? "figtree" : f.toLowerCase();
    }

    public static boolean smooth() {
        return !fontName().equals("minecraft");
    }

    private static Style smoothStyle() {
        return (fontName().equals("figtree medium") ? FIGTREE_MEDIUM : FIGTREE)[scale()];
    }

    private static Style boldStyle() {
        return FIGTREE_BOLD[scale()];
    }

    public static Component ui(String s) {
        return smooth() ? Component.literal(s).setStyle(smoothStyle()) : Component.literal(s);
    }

    public static int width(Font font, String s) {
        return smooth() ? font.width(ui(s)) : font.width(s);
    }

    public static void text(GuiGraphicsExtractor g, Font font, String s, int x, int y, int argb) {
        if (smooth()) {
            g.text(font, ui(s), x, y, argb, false);
        } else {
            g.text(font, s, x, y, argb, false);
        }
    }

    public static void bold(GuiGraphicsExtractor g, Font font, String s, int x, int y, int argb) {
        Style style = smooth() ? boldStyle() : Style.EMPTY.withBold(true);
        g.text(font, Component.literal(s).setStyle(style), x, y, argb, false);
    }

    public static void textCentered(GuiGraphicsExtractor g, Font font, String s, float cx, float cy, int argb) {
        float w;
        float inkMidY;
        if (smooth()) {
            w = font.getSplitter().stringWidth(ui(s));
            inkMidY = 4.0f;
        } else {
            w = font.width(s) - 1;
            inkMidY = 3.5f;
        }
        int scale = scale();
        float tx = Math.round((cx - w / 2f) * scale) / (float) scale;
        float ty = Math.round((cy - inkMidY) * scale) / (float) scale;
        g.pose().pushMatrix();
        g.pose().translate(tx, ty);
        text(g, font, s, 0, 0, argb);
        g.pose().popMatrix();
    }

    public static String fit(Font font, String s, int width) {
        if (width(font, s) <= width) return s;
        String cut = s;
        while (cut.length() > 1 && width(font, cut + "..") > width) cut = cut.substring(0, cut.length() - 1);
        return cut + "..";
    }

    public static void round(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int argb) {
        roundRect(g, x0, y0, x1, y1, Theme.current().menuRadius, argb);
    }

    public static void pill(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int argb) {
        roundRect(g, x0, y0, x1, y1, 999, argb);
    }

    public static void roundRect(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int radius, int argb) {
        if (x1 <= x0 || y1 <= y0) return;
        if (radius <= 0) {
            g.fill(x0, y0, x1, y1, argb);
            return;
        }
        int s = Game.mc().getWindow().getGuiScale();
        int X0 = x0 * s, Y0 = y0 * s, X1 = x1 * s, Y1 = y1 * s;
        int r = Math.min(radius * s, Math.min(X1 - X0, Y1 - Y0) / 2);
        if (r < 2) {
            g.fill(x0, y0, x1, y1, argb);
            return;
        }

        g.pose().pushMatrix();
        g.pose().scale(1f / s, 1f / s);

        g.fill(X0, Y0 + r, X1, Y1 - r, argb);

        int alpha = argb >>> 24;
        int rgb = argb & 0xFFFFFF;
        for (int row = 0; row < r; row++) {
            float minEdge = r, maxEdge = 0;
            float[] edges = new float[4];
            for (int k = 0; k < 4; k++) {
                float dy = r - (row + (k + 0.5f) / 4f);
                float dx = (float) Math.sqrt(Math.max(0, (float) r * r - dy * dy));
                edges[k] = r - dx;
                minEdge = Math.min(minEdge, edges[k]);
                maxEdge = Math.max(maxEdge, edges[k]);
            }
            int solidFrom = (int) Math.ceil(maxEdge);
            int partFrom = (int) Math.floor(minEdge);
            int topY = Y0 + row;
            int bottomY = Y1 - 1 - row;

            g.fill(X0 + solidFrom, topY, X1 - solidFrom, topY + 1, argb);
            g.fill(X0 + solidFrom, bottomY, X1 - solidFrom, bottomY + 1, argb);

            for (int px = partFrom; px < solidFrom; px++) {
                float cover = 0;
                for (float e : edges) cover += Math.max(0, Math.min(1, px + 1 - e));
                cover /= 4f;
                int a = Math.round(alpha * cover);
                if (a <= 0) continue;
                int c = (a << 24) | rgb;
                g.fill(X0 + px, topY, X0 + px + 1, topY + 1, c);
                g.fill(X1 - px - 1, topY, X1 - px, topY + 1, c);
                g.fill(X0 + px, bottomY, X0 + px + 1, bottomY + 1, c);
                g.fill(X1 - px - 1, bottomY, X1 - px, bottomY + 1, c);
            }
        }
        g.pose().popMatrix();
    }
}
