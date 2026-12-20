package com.windfire.windchat.ui;

import com.mojang.blaze3d.Blaze3D;
import com.mojang.blaze3d.platform.InputConstants;
import com.windfire.windchat.mc.Game;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

public class LinkScreen extends Screen {
    private record Button(String label, int x0, int y0, int x1, int y1, boolean primary, Runnable action) {}

    private final Screen parent;
    private final URI uri;
    private final List<Button> buttons = new ArrayList<>();
    private int mouseX, mouseY;

    public LinkScreen(Screen parent, URI uri) {
        super(Component.literal("Open link"));
        this.parent = parent;
        this.uri = uri;
    }

    public static void open(Screen parent, URI uri) {
        if (uri.getScheme() == null) {
            try {
                uri = new URI("https://" + uri);
            } catch (Exception e) {
                return;
            }
        }
        Game.mc().gui.setScreen(new LinkScreen(parent, uri));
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

    private void openLink() {
        Blaze3D.openUri(uri);
        onClose();
    }

    private void copyLink() {
        Game.copy(uri.toString());
        onClose();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
        mouseX = mx;
        mouseY = my;
        Theme t = Theme.current();
        Font font = this.font;
        buttons.clear();

        int w = Math.min(260, this.width - 32);
        int textW = w - 24;
        List<FormattedCharSequence> link = font.split(Component.literal(uri.toString()), textW);
        if (link.size() > 4) link = link.subList(0, 4);
        int h = 16 + 12 + 6 + link.size() * 10 + 6 + 10 + 12 + 16 + 12;
        int x0 = (this.width - w) / 2;
        int y0 = (this.height - h) / 2;
        int x1 = x0 + w;

        g.fill(0, 0, this.width, this.height, t.menuDim);
        Draw.roundRect(g, x0 - 1, y0 - 1, x1 + 1, y0 + h + 1, t.menuRadius + 1, t.border);
        Draw.round(g, x0, y0, x1, y0 + h, t.menuWindow);

        int y = y0 + 12;
        Draw.bold(g, font, "Open this link?", x0 + 12, y, t.menuText);
        y += 18;

        int fieldH = link.size() * 10 + 8;
        Draw.round(g, x0 + 8, y - 4, x1 - 8, y - 4 + fieldH, t.menuField);
        for (FormattedCharSequence line : link) {
            g.text(font, line, x0 + 12, y, t.accent, false);
            y += 10;
        }
        y += 8;

        Draw.text(g, font, Draw.fit(font, "Only open links from people you trust.", textW), x0 + 12, y, t.menuTextDim);
        y += 18;

        int by = y;
        int bx = x1 - 12;
        bx = addButton("Open", bx, by, true, this::openLink);
        bx = addButton("Copy", bx - 4, by, false, this::copyLink);
        addButton("Cancel", bx - 4, by, false, this::onClose);
        for (Button b : buttons) drawButton(g, t, font, b);
    }

    private int addButton(String label, int right, int y, boolean primary, Runnable action) {
        int w = Draw.width(this.font, label) + 16;
        buttons.add(new Button(label, right - w, y, right, y + 14, primary, action));
        return right - w;
    }

    private void drawButton(GuiGraphicsExtractor g, Theme t, Font font, Button b) {
        boolean hover = mouseX >= b.x0 && mouseX < b.x1 && mouseY >= b.y0 && mouseY < b.y1;
        int bg = b.primary ? (hover ? Theme.mix(t.accent, 0xFFFFFF, 0.15f) | 0xFF000000 : t.accent)
                : (hover ? t.menuCardHover : t.menuSwitchOff);
        int fg = b.primary ? t.onAccent : t.menuText;
        Draw.round(g, b.x0, b.y0, b.x1, b.y1, bg);
        Draw.text(g, font, b.label, b.x0 + 8, b.y0 + 3, fg);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        for (Button b : buttons) {
            if (event.x() >= b.x0 && event.x() < b.x1 && event.y() >= b.y0 && event.y() < b.y1) {
                Game.click();
                b.action.run();
                return true;
            }
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isConfirmation()) {
            openLink();
            return true;
        }
        return super.keyPressed(event);
    }
}
