package com.zvortxic.client.gui;

import net.minecraft.client.gui.GuiGraphics;

public final class RenderUtil {
    private RenderUtil() {
    }

    public static void fillRoundedRect(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
        if (w <= 0 || h <= 0) {
            return;
        }
        int r = Math.max(0, Math.min(radius, Math.min(w / 2, h / 2)));
        if (r == 0) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }
        // Center body
        g.fill(x, y + r, x + w, y + h - r, color);
        // Rounded top and bottom strips
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(Math.max(0.0, r * r - dy * dy)));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            g.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
    }

    public static void drawRoundedBorder(GuiGraphics g, int x, int y, int w, int h, int radius, int color) {
        if (w <= 2 || h <= 2) {
            return;
        }
        int r = Math.max(0, Math.min(radius, Math.min(w / 2, h / 2)));
        // Horizontal straight segments
        g.fill(x + r, y, x + w - r, y + 1, color);
        g.fill(x + r, y + h - 1, x + w - r, y + h, color);
        // Vertical straight segments
        g.fill(x, y + r, x + 1, y + h - r, color);
        g.fill(x + w - 1, y + r, x + w, y + h - r, color);
        // Corner pixels
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(Math.max(0.0, r * r - dy * dy)));
            int prevInset = (i == 0) ? r : r - (int) Math.round(Math.sqrt(Math.max(0.0, r * r - (r - i + 0.5) * (r - i + 0.5))));
            int span = Math.max(1, prevInset - inset);
            // Top-left & top-right
            g.fill(x + inset, y + i, x + inset + span, y + i + 1, color);
            g.fill(x + w - inset - span, y + i, x + w - inset, y + i + 1, color);
            // Bottom-left & bottom-right
            g.fill(x + inset, y + h - 1 - i, x + inset + span, y + h - i, color);
            g.fill(x + w - inset - span, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
    }

    public static int withAlpha(int rgb, int alpha) {
        return ((alpha & 0xFF) << 24) | (rgb & 0x00FFFFFF);
    }

    public static int lerpColor(int a, int b, float t) {
        float clamped = Math.max(0.0f, Math.min(1.0f, t));
        int aa = (a >>> 24) & 0xFF;
        int ar = (a >>> 16) & 0xFF;
        int ag = (a >>> 8) & 0xFF;
        int ab = a & 0xFF;

        int ba = (b >>> 24) & 0xFF;
        int br = (b >>> 16) & 0xFF;
        int bg = (b >>> 8) & 0xFF;
        int bb = b & 0xFF;

        int oa = Math.round(aa + (ba - aa) * clamped);
        int or = Math.round(ar + (br - ar) * clamped);
        int og = Math.round(ag + (bg - ag) * clamped);
        int ob = Math.round(ab + (bb - ab) * clamped);
        return (oa << 24) | (or << 16) | (og << 8) | ob;
    }
}
