package com.zvortxic.client.gui;

import com.mojang.realmsclient.RealmsMainScreen;
import com.zvortxic.client.ZVortxicClientMod;
import com.zvortxic.client.ZVortxicConfig;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

public class ZVortxicTitleScreen extends Screen {
    private static final Identifier LOGO_ZVORTXIC = Identifier.fromNamespaceAndPath(
            ZVortxicClientMod.MOD_ID, "textures/gui/logo_zvortxic.png");
    private static final Identifier LOGO_CLIENT = Identifier.fromNamespaceAndPath(
            ZVortxicClientMod.MOD_ID, "textures/gui/logo_client.png");
    private static final Identifier WINGS_HALO = Identifier.fromNamespaceAndPath(
            ZVortxicClientMod.MOD_ID, "textures/gui/wings_halo.png");

    private final List<MenuBtn> mainButtons = new ArrayList<>();
    private final List<MenuBtn> smallButtons = new ArrayList<>();
    private final List<DustParticle> particles = new ArrayList<>();

    private float animTime = 0.0f;
    private long lastFrameNs = System.nanoTime();

    // Sidebar layout cache
    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;

    // Draggable & throwable hero elements
    private final DragItem skinItem = new DragItem();
    private final DragItem zvortxicItem = new DragItem();
    private final DragItem clientItem = new DragItem();
    private DragItem activeDrag = null;
    private double dragOffsetX;
    private double dragOffsetY;
    private double lastMouseX;
    private double lastMouseY;
    private boolean positionsInitialized = false;

    public ZVortxicTitleScreen() {
        super(Component.literal("ZVortxic Client"));
    }

    @Override
    protected void init() {
        super.init();
        mainButtons.clear();
        smallButtons.clear();

        panelX = 14;
        panelY = 14;
        panelW = Mth.clamp((int) (this.width * 0.255f), 192, 248);
        panelH = Math.max(200, this.height - 28);

        int btnX = panelX + 14;
        int btnW = panelW - 28;
        int btnH = Mth.clamp(this.height / 15, 24, 30);
        int gap = Mth.clamp(this.height / 72, 5, 8);
        int totalMainH = btnH * 6 + gap * 5;
        int startY = Math.max(panelY + 56, panelY + (panelH - totalMainH) / 2 - 14);

        mainButtons.add(new MenuBtn(btnX, startY, btnW, btnH, "Singleplayer", () ->
                this.minecraft.setScreen(new SelectWorldScreen(this))));
        mainButtons.add(new MenuBtn(btnX, startY + (btnH + gap), btnW, btnH, "Multiplayer", () ->
                this.minecraft.setScreen(new JoinMultiplayerScreen(this))));
        mainButtons.add(new MenuBtn(btnX, startY + (btnH + gap) * 2, btnW, btnH, "Visual Settings", () ->
                this.minecraft.setScreen(new VisualSettingsScreen(this))));
        mainButtons.add(new MenuBtn(btnX, startY + (btnH + gap) * 3, btnW, btnH, "Options", () ->
                this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options))));
        mainButtons.add(new MenuBtn(btnX, startY + (btnH + gap) * 4, btnW, btnH, "Mods", this::openModsScreen));
        mainButtons.add(new MenuBtn(btnX, startY + (btnH + gap) * 5, btnW, btnH, "Quit Game", () ->
                this.minecraft.stop()));

        int smallY = startY + totalMainH + Math.max(8, gap + 4);
        int smallH = 20;
        int smallGap = 4;
        int smallW = (btnW - smallGap * 3) / 4;

        smallButtons.add(new MenuBtn(btnX, smallY, smallW, smallH, "Realms", () ->
                this.minecraft.setScreen(new RealmsMainScreen(this))));
        smallButtons.add(new MenuBtn(btnX + (smallW + smallGap), smallY, smallW, smallH, "Lang", () ->
                this.minecraft.setScreen(new LanguageSelectScreen(this, this.minecraft.options, this.minecraft.getLanguageManager()))));
        smallButtons.add(new MenuBtn(btnX + (smallW + smallGap) * 2, smallY, smallW, smallH, "Access.", () ->
                this.minecraft.setScreen(new AccessibilityOptionsScreen(this, this.minecraft.options))));
        smallButtons.add(new MenuBtn(btnX + (smallW + smallGap) * 3, smallY, smallW, smallH, "Classic", () -> {
            ZVortxicClientMod.CONFIG.classicMode = true;
            ZVortxicClientMod.CONFIG.save();
            this.minecraft.setScreen(new TitleScreen());
        }));

        if (particles.isEmpty()) {
            Random rng = new Random();
            for (int i = 0; i < 28; i++) {
                particles.add(new DustParticle(
                        rng.nextFloat(),
                        rng.nextFloat(),
                        (rng.nextFloat() - 0.5f) * 0.015f,
                        -0.01f - rng.nextFloat() * 0.018f,
                        1 + rng.nextInt(3),
                        0.15f + rng.nextFloat() * 0.45f
                ));
            }
        }

        if (!positionsInitialized) {
            resetHeroPositions();
            positionsInitialized = true;
        }
    }

    public void resetHeroPositions() {
        float heroCenterX = panelX + panelW + (this.width - (panelX + panelW)) * 0.5f;
        float heroCenterY = this.height * 0.5f;

        float zvW = Mth.clamp((this.width - panelW) * 0.62f, 210f, 390f);
        float zvH = zvW * (230.0f / 1024.0f);
        float clW = zvW * 0.72f;
        float clH = clW * (210.0f / 820.0f);

        zvortxicItem.setHome(heroCenterX - zvW * 0.5f, heroCenterY - 8.0f, zvW, zvH);
        clientItem.setHome(heroCenterX - clW * 0.5f, heroCenterY + zvH - 12.0f, clW, clH);

        float skinW = 64.0f;
        float skinH = 112.0f;
        skinItem.setHome(heroCenterX - skinW * 0.5f, zvortxicItem.y - skinH + 14.0f, skinW, skinH);
    }

    private void openModsScreen() {
        if (FabricLoader.getInstance().isModLoaded("modmenu")) {
            try {
                Class<?> modsScreenClass = Class.forName("com.terraformersmc.modmenu.gui.ModsScreen");
                Screen screen = (Screen) modsScreenClass.getConstructor(Screen.class).newInstance(this);
                this.minecraft.setScreen(screen);
                return;
            } catch (Throwable ignored) {
            }
        }
        this.minecraft.setScreen(new ModsFallbackScreen(this));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long nowNs = System.nanoTime();
        float dt = Math.min(0.05f, Math.max(0.001f, (nowNs - lastFrameNs) / 1_000_000_000.0f));
        lastFrameNs = nowNs;
        animTime += dt;

        ZVortxicConfig cfg = ZVortxicClientMod.CONFIG;
        int accent = cfg.getAccentColor();

        // 1. Vanilla rotating panorama backdrop
        this.renderPanorama(g, partialTick);

        // 2. Warm dark atmospheric gradient overlay + optional galaxy aurora & relaxing snow
        g.fillGradient(0, 0, this.width, this.height, 0x55201430, 0x99120D1B);
        if (cfg.galaxySky || cfg.auroraBorealis || cfg.relaxingSnow) {
            GalaxyAtmosphereRenderer.render(g, this.width, this.height, cfg.galaxySky, cfg.auroraBorealis, cfg.relaxingSnow, false);
        }

        // 3. Soft drifting dust particles
        if (cfg.showParticles) {
            updateAndRenderParticles(g, dt, accent);
        }

        // 4. Update drag/throw physics for hero elements
        updatePhysics(dt, skinItem);
        updatePhysics(dt, zvortxicItem);
        updatePhysics(dt, clientItem);

        // 5. Render Hero area (Skin + Wings/Halo + Nametag + ZVORTXIC CLIENT logo)
        float bob = Mth.sin(animTime * 2.1f) * 3.0f;

        if (cfg.showPlayerSkin) {
            renderHeroSkin(g, skinItem.x, skinItem.y + (activeDrag == skinItem ? 0.0f : bob), accent, cfg.showWingsAndHalo);
        }

        // Big 3D Logo: ZVORTXIC
        g.blit(
                RenderPipelines.GUI_TEXTURED,
                LOGO_ZVORTXIC,
                Math.round(zvortxicItem.x),
                Math.round(zvortxicItem.y),
                0.0f, 0.0f,
                Math.round(zvortxicItem.w),
                Math.round(zvortxicItem.h),
                Math.round(zvortxicItem.w),
                Math.round(zvortxicItem.h)
        );

        // Big 3D Logo: CLIENT
        g.blit(
                RenderPipelines.GUI_TEXTURED,
                LOGO_CLIENT,
                Math.round(clientItem.x),
                Math.round(clientItem.y),
                0.0f, 0.0f,
                Math.round(clientItem.w),
                Math.round(clientItem.h),
                Math.round(clientItem.w),
                Math.round(clientItem.h)
        );

        // 6. Left glassmorphism sidebar panel
        RenderUtil.fillRoundedRect(g, panelX, panelY, panelW, panelH, 12, 0xBE130E1C);
        RenderUtil.drawRoundedBorder(g, panelX, panelY, panelW, panelH, 12, 0x2AFFFFFF);

        // Header: "ZVortxic Client"
        int headerX = panelX + 18;
        int headerY = panelY + 20;
        String firstWord = "ZVortxic ";
        g.drawString(this.font, firstWord, headerX, headerY, 0xFFFFFFFF, true);
        int firstW = this.font.width(firstWord);
        g.drawString(this.font, "Client", headerX + firstW, headerY, accent, true);

        // Main buttons
        for (MenuBtn btn : mainButtons) {
            btn.renderMain(g, this.font, mouseX, mouseY, accent, dt);
        }

        // Compact bottom pill buttons
        for (MenuBtn btn : smallButtons) {
            btn.renderSmall(g, this.font, mouseX, mouseY, accent, dt);
        }

        // Bottom-left version text inside panel
        g.drawString(this.font, "Minecraft 1.21.11", panelX + 16, panelY + panelH - 18, 0xAAFFFFFF, false);

        // Bottom-center-right interactive hint
        if (cfg.interactiveDrag) {
            int heroCenterX = panelX + panelW + (this.width - (panelX + panelW)) / 2;
            String hint = "Grab the letters or your skin and throw them";
            g.drawString(this.font, hint, heroCenterX - this.font.width(hint) / 2, this.height - 20, 0x99FFFFFF, true);
        }

        // Bottom-right Mojang copyright
        String copy = "Copyright Mojang AB. Do not distribute!";
        g.drawString(this.font, copy, this.width - this.font.width(copy) - 8, this.height - 12, 0xCCFFFFFF, true);
    }

    private void renderHeroSkin(GuiGraphics g, float x, float y, int accent, boolean showWings) {
        int ix = Math.round(x);
        int iy = Math.round(y);
        int cx = ix + 32;

        // Optional wings, horns & sparkles overlay matching the screenshot
        if (showWings) {
            int wingW = 156;
            int wingH = 108;
            g.blit(
                    RenderPipelines.GUI_TEXTURED,
                    WINGS_HALO,
                    cx - wingW / 2,
                    iy - 36,
                    0.0f, 0.0f,
                    wingW, wingH,
                    wingW, wingH
            );
        }

        // Get player username & real Mojang skin texture (with default skin fallback)
        String username = getDisplayUsername();
        UUID uuid = this.minecraft.getUser() != null && this.minecraft.getUser().getProfileId() != null
                ? this.minecraft.getUser().getProfileId()
                : UUID.nameUUIDFromBytes(username.getBytes());

        SkinFetcher.SkinEntry skin = SkinFetcher.get(username, uuid);
        Identifier skinTex = skin.texture();
        int texW = skin.width();
        int texH = skin.height();
        boolean hasSecondLayer = texH >= 64;
        boolean slim = skin.slim();

        // Subtle purple glow halo behind character silhouette
        int glowOuter = RenderUtil.withAlpha(accent, 42);
        RenderUtil.fillRoundedRect(g, cx - 22, iy + 26, 44, 46, 8, glowOuter);
        RenderUtil.fillRoundedRect(g, cx - 18, iy - 2, 36, 36, 8, glowOuter);

        // Draw crisp front-facing Minecraft character from skin texture
        // Head (8x8 -> 28x28)
        int headSize = 28;
        int headX = cx - headSize / 2;
        int headY = iy + 2;
        g.blit(RenderPipelines.GUI_TEXTURED, skinTex, headX, headY, 8.0f, 8.0f, headSize, headSize, 8, 8, texW, texH);
        // Hat layer
        g.blit(RenderPipelines.GUI_TEXTURED, skinTex, headX - 1, headY - 1, 40.0f, 8.0f, headSize + 2, headSize + 2, 8, 8, texW, texH);

        // Torso (8x12 -> 28x38)
        int bodyW = 28;
        int bodyH = 38;
        int bodyX = cx - bodyW / 2;
        int bodyY = headY + headSize;
        g.blit(RenderPipelines.GUI_TEXTURED, skinTex, bodyX, bodyY, 20.0f, 20.0f, bodyW, bodyH, 8, 12, texW, texH);
        if (hasSecondLayer) {
            g.blit(RenderPipelines.GUI_TEXTURED, skinTex, bodyX, bodyY, 20.0f, 36.0f, bodyW, bodyH, 8, 12, texW, texH);
        }

        // Left & Right Arms (slim 3x12 or classic 4x12)
        int armTexW = slim ? 3 : 4;
        int armW = slim ? 10 : 12;
        int armH = 38;
        g.blit(RenderPipelines.GUI_TEXTURED, skinTex, bodyX - armW, bodyY, 44.0f, 20.0f, armW, armH, armTexW, 12, texW, texH);
        if (hasSecondLayer) {
            g.blit(RenderPipelines.GUI_TEXTURED, skinTex, bodyX - armW, bodyY, 44.0f, 36.0f, armW, armH, armTexW, 12, texW, texH);
            g.blit(RenderPipelines.GUI_TEXTURED, skinTex, bodyX + bodyW, bodyY, 36.0f, 52.0f, armW, armH, armTexW, 12, texW, texH);
            g.blit(RenderPipelines.GUI_TEXTURED, skinTex, bodyX + bodyW, bodyY, 52.0f, 52.0f, armW, armH, armTexW, 12, texW, texH);
        } else {
            g.blit(RenderPipelines.GUI_TEXTURED, skinTex, bodyX + bodyW, bodyY, 44.0f, 20.0f, armW, armH, armTexW, 12, texW, texH);
        }

        // Left & Right Legs (4x12 -> 14x38)
        int legW = 14;
        int legH = 38;
        int legY = bodyY + bodyH;
        g.blit(RenderPipelines.GUI_TEXTURED, skinTex, cx - legW, legY, 4.0f, 20.0f, legW, legH, 4, 12, texW, texH);
        if (hasSecondLayer) {
            g.blit(RenderPipelines.GUI_TEXTURED, skinTex, cx - legW, legY, 4.0f, 36.0f, legW, legH, 4, 12, texW, texH);
            g.blit(RenderPipelines.GUI_TEXTURED, skinTex, cx, legY, 20.0f, 52.0f, legW, legH, 4, 12, texW, texH);
            g.blit(RenderPipelines.GUI_TEXTURED, skinTex, cx, legY, 4.0f, 52.0f, legW, legH, 4, 12, texW, texH);
        } else {
            g.blit(RenderPipelines.GUI_TEXTURED, skinTex, cx, legY, 4.0f, 20.0f, legW, legH, 4, 12, texW, texH);
        }

        // Dark rounded nametag pill above head (positioned nicely above the horns)
        int tagTextW = this.font.width(username);
        int tagW = tagTextW + 16;
        int tagH = 16;
        int tagX = cx - tagW / 2;
        int tagY = headY - 26;
        RenderUtil.fillRoundedRect(g, tagX, tagY, tagW, tagH, 8, 0xD0140F1C);
        RenderUtil.drawRoundedBorder(g, tagX, tagY, tagW, tagH, 8, RenderUtil.withAlpha(accent, 150));
        g.drawString(this.font, username, tagX + 8, tagY + 4, 0xFFFFFFFF, true);
    }

    private String getDisplayUsername() {
        String custom = ZVortxicClientMod.CONFIG.customName;
        if (custom != null && !custom.isBlank()) {
            return custom.trim();
        }
        if (this.minecraft != null && this.minecraft.getUser() != null && !this.minecraft.getUser().getName().isBlank()) {
            return this.minecraft.getUser().getName();
        }
        return "ZVortxic_MC";
    }

    private void updateAndRenderParticles(GuiGraphics g, float dt, int accent) {
        for (DustParticle p : particles) {
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            if (p.y < -0.02f) {
                p.y = 1.02f;
            }
            if (p.x < -0.02f) {
                p.x = 1.02f;
            } else if (p.x > 1.02f) {
                p.x = -0.02f;
            }
            int px = Math.round(p.x * this.width);
            int py = Math.round(p.y * this.height);
            int alpha = Mth.clamp(Math.round(p.alpha * 255.0f), 20, 140);
            int col = RenderUtil.withAlpha(RenderUtil.lerpColor(0xFFFFFFFF, accent, 0.35f), alpha);
            g.fill(px, py, px + p.size, py + p.size, col);
        }
    }

    private void updatePhysics(float dt, DragItem item) {
        if (activeDrag == item) {
            return;
        }
        if (item.thrown) {
            item.vy += 420.0f * dt;
            item.x += item.vx * dt;
            item.y += item.vy * dt;

            float minX = panelX + panelW + 6.0f;
            float maxX = Math.max(minX + 10.0f, this.width - item.w - 6.0f);
            float maxY = Math.max(10.0f, this.height - item.h - 24.0f);

            if (item.x < minX) {
                item.x = minX;
                item.vx = Math.abs(item.vx) * 0.65f;
            } else if (item.x > maxX) {
                item.x = maxX;
                item.vx = -Math.abs(item.vx) * 0.65f;
            }
            if (item.y < 6.0f) {
                item.y = 6.0f;
                item.vy = Math.abs(item.vy) * 0.65f;
            } else if (item.y > maxY) {
                item.y = maxY;
                item.vy = -Math.abs(item.vy) * 0.52f;
                item.vx *= 0.85f;
                if (Math.abs(item.vy) < 18.0f && Math.abs(item.vx) < 18.0f) {
                    item.thrown = false;
                }
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        double mx = click.x();
        double my = click.y();
        int button = click.button();

        if (button == 0) {
            for (MenuBtn btn : mainButtons) {
                if (btn.isHovered(mx, my)) {
                    this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                    btn.action.run();
                    return true;
                }
            }
            for (MenuBtn btn : smallButtons) {
                if (btn.isHovered(mx, my)) {
                    this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                    btn.action.run();
                    return true;
                }
            }

            if (ZVortxicClientMod.CONFIG.interactiveDrag) {
                DragItem hit = null;
                if (ZVortxicClientMod.CONFIG.showPlayerSkin && skinItem.contains(mx, my)) {
                    hit = skinItem;
                } else if (zvortxicItem.contains(mx, my)) {
                    hit = zvortxicItem;
                } else if (clientItem.contains(mx, my)) {
                    hit = clientItem;
                }
                if (hit != null) {
                    activeDrag = hit;
                    activeDrag.thrown = false;
                    activeDrag.vx = 0.0f;
                    activeDrag.vy = 0.0f;
                    dragOffsetX = mx - hit.x;
                    dragOffsetY = my - hit.y;
                    lastMouseX = mx;
                    lastMouseY = my;
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double deltaX, double deltaY) {
        if (activeDrag != null && click.button() == 0) {
            double mx = click.x();
            double my = click.y();
            activeDrag.x = (float) (mx - dragOffsetX);
            activeDrag.y = (float) (my - dragOffsetY);
            activeDrag.vx = (float) ((mx - lastMouseX) * 48.0);
            activeDrag.vy = (float) ((my - lastMouseY) * 48.0);
            lastMouseX = mx;
            lastMouseY = my;
            return true;
        }
        return super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        if (activeDrag != null && click.button() == 0) {
            activeDrag.vx = Mth.clamp(activeDrag.vx, -900.0f, 900.0f);
            activeDrag.vy = Mth.clamp(activeDrag.vy, -900.0f, 900.0f);
            activeDrag.thrown = true;
            activeDrag = null;
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    private static class MenuBtn {
        final int x, y, w, h;
        final String label;
        final Runnable action;
        float hover = 0.0f;

        MenuBtn(int x, int y, int w, int h, String label, Runnable action) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.label = label;
            this.action = action;
        }

        boolean isHovered(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }

        void renderMain(GuiGraphics g, net.minecraft.client.gui.Font font, int mx, int my, int accent, float dt) {
            boolean hovered = isHovered(mx, my);
            hover = Mth.clamp(hover + (hovered ? 1.0f : -1.0f) * dt * 8.0f, 0.0f, 1.0f);

            int bg = RenderUtil.lerpColor(0xA8181224, 0xD8291E3E, hover);
            int border = RenderUtil.lerpColor(0x28FFFFFF, RenderUtil.withAlpha(accent, 190), hover);

            RenderUtil.fillRoundedRect(g, x, y, w, h, 7, bg);
            RenderUtil.drawRoundedBorder(g, x, y, w, h, 7, border);

            // Small vertical purple accent bar on left inside button
            int barH = Math.max(8, h - 14);
            int barY = y + (h - barH) / 2;
            g.fill(x + 8, barY, x + 10, barY + barH, RenderUtil.lerpColor(RenderUtil.withAlpha(accent, 190), accent, hover));

            g.drawString(font, label, x + 18, y + (h - 8) / 2, 0xFFFFFFFF, true);
        }

        void renderSmall(GuiGraphics g, net.minecraft.client.gui.Font font, int mx, int my, int accent, float dt) {
            boolean hovered = isHovered(mx, my);
            hover = Mth.clamp(hover + (hovered ? 1.0f : -1.0f) * dt * 8.0f, 0.0f, 1.0f);

            int bg = RenderUtil.lerpColor(0xA0181224, 0xD02A1F40, hover);
            int border = RenderUtil.lerpColor(0x2AFFFFFF, RenderUtil.withAlpha(accent, 180), hover);

            RenderUtil.fillRoundedRect(g, x, y, w, h, 9, bg);
            RenderUtil.drawRoundedBorder(g, x, y, w, h, 9, border);

            int tw = font.width(label);
            g.drawString(font, label, x + (w - tw) / 2, y + (h - 8) / 2, 0xEEFFFFFF, false);
        }
    }

    private static class DragItem {
        float x, y, w, h;
        float vx, vy;
        boolean thrown = false;

        void setHome(float x, float y, float w, float h) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.vx = 0.0f;
            this.vy = 0.0f;
            this.thrown = false;
        }

        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private static class DustParticle {
        float x, y, vx, vy, alpha;
        int size;

        DustParticle(float x, float y, float vx, float vy, int size, float alpha) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.size = size;
            this.alpha = alpha;
        }
    }
}
