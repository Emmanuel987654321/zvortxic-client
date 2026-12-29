package com.zvortxic.client.gui;

import com.zvortxic.client.ZVortxicClientMod;
import com.zvortxic.client.ZVortxicConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Pure client-side atmospheric visual renderer:
 * - Soft galaxy night sky wash & twinkling stars
 * - Animated flowing Aurora Borealis ribbons (emerald, cyan, violet, pink)
 * - Gentle layered relaxing snowfall with soft breeze
 */
public final class GalaxyAtmosphereRenderer {
    private static final List<Star> STARS = new ArrayList<>();
    private static final List<Snowflake> SNOW = new ArrayList<>();
    private static boolean initialized = false;
    private static long lastFrameNs = System.nanoTime();
    private static float time = 0.0f;

    private GalaxyAtmosphereRenderer() {
    }

    private static void ensureInit() {
        if (initialized) {
            return;
        }
        initialized = true;
        Random rng = new Random(1337L);

        // Twinkling galaxy stars concentrated across the upper sky
        for (int i = 0; i < 65; i++) {
            STARS.add(new Star(
                    rng.nextFloat(),
                    rng.nextFloat() * 0.42f,
                    0.5f + rng.nextFloat() * 2.2f,
                    rng.nextFloat() * Mth.TWO_PI,
                    rng.nextFloat()
            ));
        }

        // Layered relaxing snowfall (far, mid, near)
        for (int i = 0; i < 95; i++) {
            float depth = rng.nextFloat(); // 0 = far/small/slow, 1 = near/bigger/soft
            int size = depth > 0.85f ? 3 : (depth > 0.45f ? 2 : 1);
            float speedY = 0.032f + depth * 0.055f + rng.nextFloat() * 0.015f;
            float swayAmp = 0.008f + depth * 0.018f;
            float swayFreq = 0.5f + rng.nextFloat() * 0.9f;
            float alpha = 0.22f + depth * 0.42f;
            SNOW.add(new Snowflake(
                    rng.nextFloat(),
                    rng.nextFloat(),
                    size,
                    speedY,
                    swayAmp,
                    swayFreq,
                    rng.nextFloat() * Mth.TWO_PI,
                    alpha
            ));
        }
    }

    public static void renderInGame(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null || mc.options.hideGui) {
            return;
        }
        ZVortxicConfig cfg = ZVortxicClientMod.CONFIG;
        if (!cfg.galaxySky && !cfg.auroraBorealis && !cfg.relaxingSnow) {
            return;
        }
        int width = g.guiWidth();
        int height = g.guiHeight();
        render(g, width, height, cfg.galaxySky, cfg.auroraBorealis, cfg.relaxingSnow, true);
    }

    public static void render(GuiGraphics g, int width, int height, boolean galaxy, boolean aurora, boolean snow, boolean subtleInGame) {
        ensureInit();
        long nowNs = System.nanoTime();
        float dt = Math.min(0.05f, Math.max(0.001f, (nowNs - lastFrameNs) / 1_000_000_000.0f));
        lastFrameNs = nowNs;
        time += dt;

        // 1. Soft Galaxy Sky wash & twinkling cosmic stars
        if (galaxy) {
            int skyBandH = Math.max(80, Math.round(height * (subtleInGame ? 0.44f : 0.62f)));
            int topColor = subtleInGame ? 0x62140A2E : 0x7A160B33;
            int midColor = subtleInGame ? 0x2826114A : 0x3A2C1356;
            g.fillGradient(0, 0, width, skyBandH / 2, topColor, midColor);
            g.fillGradient(0, skyBandH / 2, width, skyBandH, midColor, 0x00140A2E);

            // Twinkling stars fading cleanly toward horizon
            for (Star s : STARS) {
                float horizonFade = 1.0f - Mth.clamp(s.y / 0.42f, 0.0f, 1.0f);
                float twinkle = 0.45f + 0.55f * Mth.sin(time * s.speed + s.phase);
                int alpha = Math.round(horizonFade * twinkle * (subtleInGame ? 155.0f : 210.0f));
                if (alpha <= 8) {
                    continue;
                }
                int colorBase;
                if (s.tint < 0.35f) {
                    colorBase = 0xE8D8FF; // Soft lavender white
                } else if (s.tint < 0.65f) {
                    colorBase = 0xC4F1FF; // Glacial star blue
                } else if (s.tint < 0.85f) {
                    colorBase = 0xFFD9F7; // Soft rose nebula
                } else {
                    colorBase = 0xFFFFFF; // Pure star white
                }
                int sx = Math.round(s.x * width);
                int sy = Math.round(s.y * height);
                int sz = s.tint > 0.82f ? 2 : 1;
                g.fill(sx, sy, sx + sz, sy + sz, (alpha << 24) | colorBase);
                if (sz == 2 && twinkle > 0.85f) {
                    int glowA = alpha / 3;
                    g.fill(sx - 1, sy, sx + sz + 1, sy + sz, (glowA << 24) | colorBase);
                    g.fill(sx, sy - 1, sx + sz, sy + sz + 1, (glowA << 24) | colorBase);
                }
            }
        }

        // 2. Flowing Aurora Borealis ribbons across the upper sky
        if (aurora) {
            int columns = Math.max(48, Math.min(96, width / 6));
            float colW = (float) width / columns;

            // Two slow-moving overlapping curtains for depth
            for (int layer = 0; layer < 2; layer++) {
                float speed = layer == 0 ? 0.36f : -0.24f;
                float phaseOff = layer == 0 ? 0.0f : 2.3f;
                float baseTopFrac = layer == 0 ? 0.04f : 0.08f;
                float maxRibbonH = height * (layer == 0 ? 0.24f : 0.20f);
                float baseAlpha = subtleInGame ? (layer == 0 ? 0.24f : 0.16f) : (layer == 0 ? 0.32f : 0.22f);

                for (int i = 0; i < columns; i++) {
                    float u = (float) i / columns;
                    float wave1 = Mth.sin(u * 7.2f + time * speed + phaseOff);
                    float wave2 = Mth.sin(u * 13.5f - time * speed * 0.7f + phaseOff * 1.4f);
                    float intensity = Mth.clamp(0.42f + 0.38f * wave1 + 0.20f * wave2, 0.0f, 1.0f);
                    if (intensity < 0.08f) {
                        continue;
                    }

                    // Edge fade so aurora sweeps smoothly without hard borders
                    float edgeFade = Mth.sin(u * Mth.PI);
                    float a = intensity * edgeFade * baseAlpha;
                    int peakAlpha = Mth.clamp(Math.round(a * 255.0f), 0, 95);
                    if (peakAlpha <= 2) {
                        continue;
                    }

                    // Palette shimmer: Emerald -> Cyan -> Violet -> Soft Pink
                    float hueWave = 0.5f + 0.5f * Mth.sin(u * 5.0f + time * 0.22f + phaseOff);
                    int topRgb;
                    int bottomRgb;
                    if (layer == 0) {
                        topRgb = RenderUtil.lerpColor(0x00A78BFA, 0x00E879F9, hueWave) & 0x00FFFFFF;
                        bottomRgb = RenderUtil.lerpColor(0x0034D399, 0x0038BDF8, hueWave) & 0x00FFFFFF;
                    } else {
                        topRgb = RenderUtil.lerpColor(0x0038BDF8, 0x00C084FC, hueWave) & 0x00FFFFFF;
                        bottomRgb = RenderUtil.lerpColor(0x002DD4BF, 0x00818CF8, hueWave) & 0x00FFFFFF;
                    }

                    int x0 = Math.round(i * colW);
                    int x1 = Math.max(x0 + 1, Math.round((i + 1) * colW));
                    int yTop = Math.round(height * baseTopFrac + (wave1 * 0.035f + wave2 * 0.015f) * height);
                    int ribbonH = Math.max(18, Math.round(maxRibbonH * (0.55f + 0.45f * intensity)));
                    int yMid = yTop + ribbonH / 2;
                    int yBot = yTop + ribbonH;

                    g.fillGradient(x0, yTop, x1, yMid, topRgb, (peakAlpha << 24) | bottomRgb);
                    g.fillGradient(x0, yMid, x1, yBot, (peakAlpha << 24) | bottomRgb, bottomRgb);
                }
            }
        }

        // 3. Peaceful slow-falling layered snow
        if (snow) {
            for (Snowflake f : SNOW) {
                f.y += f.speedY * dt;
                if (f.y > 1.03f) {
                    f.y = -0.03f;
                }
                float swayX = Mth.sin(time * f.swayFreq + f.phase) * f.swayAmp;
                float drawX = f.x + swayX;
                if (drawX < -0.02f) {
                    drawX += 1.04f;
                } else if (drawX > 1.02f) {
                    drawX -= 1.04f;
                }

                int px = Math.round(drawX * width);
                int py = Math.round(f.y * height);
                int alpha = Mth.clamp(Math.round(f.alpha * (subtleInGame ? 205.0f : 230.0f)), 24, 235);
                int flakeColor = (alpha << 24) | 0xF5F3FF;
                g.fill(px, py, px + f.size, py + f.size, flakeColor);

                // Tiny soft halo on largest foreground flakes
                if (f.size >= 3) {
                    int halo = (alpha / 3) << 24 | 0xE9D5FF;
                    g.fill(px - 1, py, px + f.size + 1, py + f.size, halo);
                    g.fill(px, py - 1, px + f.size, py + f.size + 1, halo);
                }
            }
        }
    }

    private static class Star {
        final float x, y, speed, phase, tint;

        Star(float x, float y, float speed, float phase, float tint) {
            this.x = x;
            this.y = y;
            this.speed = speed;
            this.phase = phase;
            this.tint = tint;
        }
    }

    private static class Snowflake {
        final float x, speedY, swayAmp, swayFreq, phase, alpha;
        float y;
        final int size;

        Snowflake(float x, float y, int size, float speedY, float swayAmp, float swayFreq, float phase, float alpha) {
            this.x = x;
            this.y = y;
            this.size = size;
            this.speedY = speedY;
            this.swayAmp = swayAmp;
            this.swayFreq = swayFreq;
            this.phase = phase;
            this.alpha = alpha;
        }
    }
}
