package com.windfire.windchat.mc;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

import java.awt.Image;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.image.BufferedImage;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;

public class ChatCapture {
    private static int x0, y0, x1, y1;
    private static String what;
    private static int framesToWait;
    private static boolean pending;

    public static void request(int ax, int ay, int bx, int by, String label) {
        x0 = ax;
        y0 = ay;
        x1 = bx;
        y1 = by;
        what = label;
        framesToWait = 2;
        pending = true;
    }

    public static boolean hidingOverlays() {
        return pending;
    }

    public static void frameDrawn() {
        if (pending && framesToWait > 0) framesToWait--;
    }

    public static void tick(Minecraft mc) {
        if (!pending || framesToWait > 0) return;
        pending = false;
        int scale = mc.getWindow().getGuiScale();
        int px = Math.max(0, x0 * scale);
        int py = Math.max(0, y0 * scale);
        int pw = (x1 - x0) * scale;
        int ph = (y1 - y0) * scale;
        String label = what;
        Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), full -> {
            try (full) {
                int w = Math.min(pw, full.getWidth() - px);
                int h = Math.min(ph, full.getHeight() - py);
                if (w <= 0 || h <= 0) return;
                BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        image.setRGB(x, y, full.getPixel(px + x, py + y) & 0xFFFFFF);
                    }
                }
                deliver(mc, image, label);
            }
        });
    }

    private static void deliver(Minecraft mc, BufferedImage image, String label) {
        Thread worker = new Thread(() -> {
            String result;
            try {
                if (System.getProperty("os.name", "").toLowerCase().contains("mac")) {
                    throw new IllegalStateException("no image clipboard on macOS");
                }
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new ImageSelection(image), null);
                result = "[WindChat] Copied " + label + " to the clipboard (" + image.getWidth() + "x" + image.getHeight() + ").";
            } catch (Throwable clipboardFailed) {
                result = saveToFile(mc, image, label);
            }
            String message = result;
            mc.execute(() -> Game.tell(message));
        }, "WindChat screenshot");
        worker.setDaemon(true);
        worker.start();
    }

    private static String saveToFile(Minecraft mc, BufferedImage image, String label) {
        try {
            File dir = new File(mc.gameDirectory, Screenshot.SCREENSHOT_DIR);
            dir.mkdirs();
            String name = "windchat_" + new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(new Date()) + ".png";
            File file = new File(dir, name);
            javax.imageio.ImageIO.write(image, "png", file);
            return "[WindChat] Couldn't use the clipboard, saved " + label + " as screenshots/" + name;
        } catch (Exception e) {
            return "[WindChat] Couldn't copy or save the screenshot: " + e.getMessage();
        }
    }

    private record ImageSelection(Image image) implements Transferable {
        @Override
        public DataFlavor[] getTransferDataFlavors() {
            return new DataFlavor[]{DataFlavor.imageFlavor};
        }

        @Override
        public boolean isDataFlavorSupported(DataFlavor flavor) {
            return DataFlavor.imageFlavor.equals(flavor);
        }

        @Override
        public Object getTransferData(DataFlavor flavor) throws UnsupportedFlavorException {
            if (!isDataFlavorSupported(flavor)) throw new UnsupportedFlavorException(flavor);
            return image;
        }
    }
}
