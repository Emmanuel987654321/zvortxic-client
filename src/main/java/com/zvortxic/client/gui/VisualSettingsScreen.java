package com.zvortxic.client.gui;

import com.zvortxic.client.ZVortxicClientMod;
import com.zvortxic.client.ZVortxicConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

public class VisualSettingsScreen extends Screen {
    private final ZVortxicTitleScreen parent;
    private final List<SettingBtn> buttons = new ArrayList<>();

    private int cardX, cardY, cardW, cardH;

    public VisualSettingsScreen(ZVortxicTitleScreen parent) {
        super(Component.literal("Visual Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        buttons.clear();

        cardW = Math.min(340, this.width - 40);
        cardH = Math.min(328, this.height - 20);
        cardX = (this.width - cardW) / 2;
        cardY = (this.height - cardH) / 2;

        int bx = cardX + 20;
        int bw = cardW - 40;
        int bh = 21;
        int gap = 5;
        int y = cardY + 42;

        ZVortxicConfig cfg = ZVortxicClientMod.CONFIG;

        buttons.add(new SettingBtn(bx, y, bw, bh, () -> "Particles: " + (cfg.showParticles ? "ON" : "OFF"), () -> {
            cfg.showParticles = !cfg.showParticles;
            cfg.save();
        }));
        y += bh + gap;

        buttons.add(new SettingBtn(bx, y, bw, bh, () -> "Player Skin Preview: " + (cfg.showPlayerSkin ? "ON" : "OFF"), () -> {
            cfg.showPlayerSkin = !cfg.showPlayerSkin;
            cfg.save();
        }));
        y += bh + gap;

        buttons.add(new SettingBtn(bx, y, bw, bh, () -> "Wings & Halo: " + (cfg.showWingsAndHalo ? "ON" : "OFF"), () -> {
            cfg.showWingsAndHalo = !cfg.showWingsAndHalo;
            cfg.save();
        }));
        y += bh + gap;

        buttons.add(new SettingBtn(bx, y, bw, bh, () -> "Grab & Throw Physics: " + (cfg.interactiveDrag ? "ON" : "OFF"), () -> {
            cfg.interactiveDrag = !cfg.interactiveDrag;
            cfg.save();
        }));
        y += bh + gap;

        buttons.add(new SettingBtn(bx, y, bw, bh, () -> "Accent Color: " + cfg.getAccentName(), () -> {
            cfg.cycleAccent();
            cfg.save();
        }));
        y += bh + gap;

        buttons.add(new SettingBtn(bx, y, bw, bh, () -> "Galaxy Sky (In-Game): " + (cfg.galaxySky ? "ON" : "OFF"), () -> {
            cfg.galaxySky = !cfg.galaxySky;
            cfg.save();
        }));
        y += bh + gap;

        buttons.add(new SettingBtn(bx, y, bw, bh, () -> "Aurora Borealis: " + (cfg.auroraBorealis ? "ON" : "OFF"), () -> {
            cfg.auroraBorealis = !cfg.auroraBorealis;
            cfg.save();
        }));
        y += bh + gap;

        buttons.add(new SettingBtn(bx, y, bw, bh, () -> "Relaxing Snow: " + (cfg.relaxingSnow ? "ON" : "OFF"), () -> {
            cfg.relaxingSnow = !cfg.relaxingSnow;
            cfg.save();
        }));
        y += bh + gap;

        buttons.add(new SettingBtn(bx, y, bw, bh, () -> "Reset Logo & Skin Position", () ->
                parent.resetHeroPositions()));
        y += bh + gap + 4;

        buttons.add(new SettingBtn(bx, y, bw, bh, () -> "Done", this::onClose));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderPanorama(g, partialTick);
        g.fill(0, 0, this.width, this.height, 0x88100B18);

        int accent = ZVortxicClientMod.CONFIG.getAccentColor();
        RenderUtil.fillRoundedRect(g, cardX, cardY, cardW, cardH, 12, 0xDC140F1C);
        RenderUtil.drawRoundedBorder(g, cardX, cardY, cardW, cardH, 12, RenderUtil.withAlpha(accent, 130));

        String title = "Visual Settings";
        g.drawString(this.font, title, cardX + (cardW - this.font.width(title)) / 2, cardY + 18, 0xFFFFFFFF, true);
        g.fill(cardX + 24, cardY + 34, cardX + cardW - 24, cardY + 35, RenderUtil.withAlpha(accent, 90));

        for (SettingBtn btn : buttons) {
            boolean hovered = btn.isHovered(mouseX, mouseY);
            int bg = hovered ? 0xD8291E3E : 0xB01B1428;
            int border = hovered ? RenderUtil.withAlpha(accent, 210) : 0x2CFFFFFF;
            RenderUtil.fillRoundedRect(g, btn.x, btn.y, btn.w, btn.h, 7, bg);
            RenderUtil.drawRoundedBorder(g, btn.x, btn.y, btn.w, btn.h, 7, border);

            String label = btn.labelSupplier.get();
            g.drawString(this.font, label, btn.x + (btn.w - this.font.width(label)) / 2, btn.y + (btn.h - 8) / 2, 0xFFFFFFFF, true);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (click.button() == 0) {
            for (SettingBtn btn : buttons) {
                if (btn.isHovered(click.x(), click.y())) {
                    this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                    btn.action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }

    private static class SettingBtn {
        final int x, y, w, h;
        final java.util.function.Supplier<String> labelSupplier;
        final Runnable action;

        SettingBtn(int x, int y, int w, int h, java.util.function.Supplier<String> labelSupplier, Runnable action) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.labelSupplier = labelSupplier;
            this.action = action;
        }

        boolean isHovered(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }
}
