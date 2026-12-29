package com.zvortxic.client.gui;

import com.zvortxic.client.ZVortxicClientMod;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ModsFallbackScreen extends Screen {
    private final Screen parent;
    private final List<String> modNames = new ArrayList<>();
    private int cardX, cardY, cardW, cardH;
    private int backX, backY, backW, backH;

    public ModsFallbackScreen(Screen parent) {
        super(Component.literal("Installed Mods"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        modNames.clear();
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            modNames.add(mod.getMetadata().getName() + "  (" + mod.getMetadata().getVersion().getFriendlyString() + ")");
        }
        modNames.sort(Comparator.naturalOrder());

        cardW = Math.min(380, this.width - 40);
        cardH = Math.min(280, this.height - 40);
        cardX = (this.width - cardW) / 2;
        cardY = (this.height - cardH) / 2;

        backW = 120;
        backH = 22;
        backX = cardX + (cardW - backW) / 2;
        backY = cardY + cardH - 32;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderPanorama(g, partialTick);
        g.fill(0, 0, this.width, this.height, 0x88100B18);

        int accent = ZVortxicClientMod.CONFIG.getAccentColor();
        RenderUtil.fillRoundedRect(g, cardX, cardY, cardW, cardH, 12, 0xDC140F1C);
        RenderUtil.drawRoundedBorder(g, cardX, cardY, cardW, cardH, 12, RenderUtil.withAlpha(accent, 130));

        String title = "Installed Mods (" + modNames.size() + ")";
        g.drawString(this.font, title, cardX + (cardW - this.font.width(title)) / 2, cardY + 16, 0xFFFFFFFF, true);

        int y = cardY + 38;
        int maxY = backY - 12;
        for (String name : modNames) {
            if (y + 10 > maxY) {
                break;
            }
            g.drawString(this.font, "• " + name, cardX + 20, y, 0xDDFFFFFF, false);
            y += 12;
        }

        boolean hovered = mouseX >= backX && mouseX <= backX + backW && mouseY >= backY && mouseY <= backY + backH;
        RenderUtil.fillRoundedRect(g, backX, backY, backW, backH, 7, hovered ? 0xD8291E3E : 0xB01B1428);
        RenderUtil.drawRoundedBorder(g, backX, backY, backW, backH, 7, hovered ? accent : 0x2CFFFFFF);
        String backLabel = "Back";
        g.drawString(this.font, backLabel, backX + (backW - this.font.width(backLabel)) / 2, backY + 7, 0xFFFFFFFF, true);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (click.button() == 0
                && click.x() >= backX && click.x() <= backX + backW
                && click.y() >= backY && click.y() <= backY + backH) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
            this.onClose();
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }
}
