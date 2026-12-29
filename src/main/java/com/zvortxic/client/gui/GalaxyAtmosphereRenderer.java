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
 * - Rich deep galaxy sky wash, soft drifting nebula clouds & twinkling stars
 * - Vivid flowing Aurora Borealis curtains (emerald, cyan, violet, pink)
 * - Gentle layered relaxing snowfall with soft breeze sway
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

        // Bright twinkling galaxy stars spread across the upper sky
        for (int i = 0; i < 95; i++) {
            STARS.add(new Star(
                    rng.nextFloat(),
                    rng.nextFloat() * 0.48f,
                    0.8f + rng.nextFloat() * 2.6f,
                    rng.nextFloat() * Mth.TWO_PI,
                    rng.nextFloat()
            ));
        }

        // Relaxing layered snowfall (far, mid, near)
        for (int i = 0; i < 110; i++) {
            float depth = rng.nextFloat();
            int size = depth > 0.84f ? 3 : (depth > 0.42f ? 2 : 1);
            float speedY = 0.030f + depth * 0.052f + rng.nextFloat() * 0.015f;
            float swayAmp = 0.008f + depth * 0.018f;
            float swayFreq = 0.45f + rng.nextFloat() * 0.85f;
            float alpha = 0.30f + depth * 0.50f;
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
        // Galaxy sky & aurora borealis are now rendered directly in the real 3D world sky via SkyRendererMixin!
        // Here we only render the gentle relaxing snowfall in-game.
        if (!cfg.relaxingSnow) {
            return;
        }
        int width = g.guiWidth();
        int height = g.guiHeight();
        render(g, width, height, false, false, true, true);
    }

    public static void render(GuiGraphics g, int width, int height, boolean galaxy, boolean aurora, boolean snow, boolean inGame) {
        ensureInit();
        long nowNs = System.nanoTime();
        float dt = Math.min(0.05f, Math.max(0.001f, (nowNs - lastFrameNs) / 1_000_000_000.0f));
        lastFrameNs = nowNs;
        time += dt;

        // 1. Rich Galaxy Sky wash + glowing nebula clouds + twinkling stars
        if (galaxy) {
            int skyBandH = Math.max(100, Math.round(height * (inGame ? 0.54f : 0.68f)));
            int topColor = inGame ? 0xC20C0524 : 0xCC0D0526;   // Deep midnight galaxy indigo
            int midColor = inGame ? 0x7A271052 : 0x8A2A1258;   // Rich nebula violet
            g.fillGradient(0, 0, width, skyBandH / 2, topColor, midColor);
            g.fillGradient(0, skyBandH / 2, width, skyBandH, midColor, 0x00140A2E);

            // Soft drifting nebula glow clouds (purple, magenta, cosmic blue)
            drawNebulaPatch(g,
                    Math.round(width * (0.28f + 0.05f * Mth.sin(time * 0.14f))),
                    Math.round(height * 0.16f),
                    Math.round(width * 0.28f),
                    Math.round(height * 0.14f),
                    0x44A855F7);
            drawNebulaPatch(g,
                    Math.round(width * (0.72f + 0.05f * Mth.cos(time * 0.12f))),
                    Math.round(height * 0.19f),
                    Math.round(width * 0.30f),
                    Math.round(height * 0.15f),
                    0x3DEC4899);
            drawNebulaPatch(g,
                    Math.round(width * (0.50f + 0.04f * Mth.sin(time * 0.10f + 1.5f))),
                    Math.round(height * 0.11f),
                    Math.round(width * 0.34f),
                    Math.round(height * 0.12f),
                    0x3838BDF8);

            // Bright twinkling galaxy stars with cross-flare halos
            for (Star s : STARS) {
                float horizonFade = 1.0f - Mth.clamp(s.y / 0.48f, 0.0f, 1.0f);
                float twinkle = 0.50f + 0.50f * Mth.sin(time * s.speed + s.phase);
                int alpha = Mth.clamp(Math.round(horizonFade * twinkle * 245.0f), 0, 245);
                if (alpha <= 10) {
                    continue;
                }
                int colorBase;
                if (s.tint < 0.30f) {
                    colorBase = 0xE9D5FF; // Lavender star
                } else if (s.tint < 0.58f) {
                    colorBase = 0xBAE6FD; // Glacial cyan star
                } else if (s.tint < 0.78f) {
                    colorBase = 0xFBCFE8; // Soft pink star
                } else {
                    colorBase = 0xFFFFFF; // Bright white star
                }
                int sx = Math.round(s.x * width);
                int sy = Math.round(s.y * height);
                int sz = s.tint > 0.75f ? 2 : 1;
                g.fill(sx, sy, sx + sz, sy + sz, (alpha << 24) | colorBase);
                if (sz == 2 && twinkle > 0.72f) {
                    int glowA = Math.round(alpha * 0.48f);
                    g.fill(sx - 2, sy, sx + sz + 2, sy + sz, (glowA << 24) | colorBase);
                    g.fill(sx, sy - 2, sx + sz, sy + sz + 2, (glowA << 24) | colorBase);
                }
            }
        }

        // 2. Vivid Flowing Aurora Borealis Curtains (3 layered shimmering waves)
        if (aurora) {
            int columns = Math.max(56, Math.min(110, width / 5));
            float colW = (float) width / columns;

            for (int layer = 0; layer < 3; layer++) {
                float speed = (layer == 0) ? 0.38f : ((layer == 1) ? -0.27f : 0.21f);
                float phaseOff = layer * 2.1f;
                float baseTopFrac = (layer == 0) ? 0.03f : ((layer == 1) ? 0.07f : 0.11f);
                float maxRibbonH = height * ((layer == 0) ? 0.28f : ((layer == 1) ? 0.24f : 0.20f));
                float baseAlpha = (layer == 0) ? 0.62f : ((layer == 1) ? 0.48f : 0.38f);

                for (int i = 0; i < columns; i++) {
                    float u = (float) i / columns;
                    float wave1 = Mth.sin(u * 6.8f + time * speed + phaseOff);
                    float wave2 = Mth.sin(u * 13.0f - time * speed * 0.75f + phaseOff * 1.3f);
                    float intensity = Mth.clamp(0.45f + 0.35f * wave1 + 0.20f * wave2, 0.0f, 1.0f);
                    if (intensity < 0.08f) {
                        continue;
                    }

                    // Smooth edge fade
                    float edgeFade = (float) Math.pow(Math.max(0.0f, Mth.sin(u * Mth.PI)), 0.75);
                    float a = intensity * edgeFade * baseAlpha;
                    int peakAlpha = Mth.clamp(Math.round(a * 255.0f), 0, 175);
                    if (peakAlpha <= 4) {
                        continue;
                    }

                    // Shimmering palette: Emerald -> Cyan -> Violet -> Pink
                    float hueWave = 0.5f + 0.5f * Mth.sin(u * 4.5f + time * 0.26f + phaseOff);
                    int topRgb;
                    int midRgb;
                    int botRgb;
                    if (layer == 0) {
                        topRgb = RenderUtil.lerpColor(0x00A855F7, 0x00EC4899, hueWave) & 0x00FFFFFF;
                        midRgb = RenderUtil.lerpColor(0x0034D399, 0x0022D3EE, hueWave) & 0x00FFFFFF;
                        botRgb = RenderUtil.lerpColor(0x0010B981, 0x006366F1, hueWave) & 0x00FFFFFF;
                    } else if (layer == 1) {
                        topRgb = RenderUtil.lerpColor(0x0038BDF8, 0x00C084FC, hueWave) & 0x00FFFFFF;
                        midRgb = RenderUtil.lerpColor(0x002DD4BF, 0x00A855F7, hueWave) & 0x00FFFFFF;
                        botRgb = RenderUtil.lerpColor(0x0022D3EE, 0x00F472B6, hueWave) & 0x00FFFFFF;
                    } else {
                        topRgb = RenderUtil.lerpColor(0x00F472B6, 0x00818CF8, hueWave) & 0x00FFFFFF;
                        midRgb = RenderUtil.lerpColor(0x00C084FC, 0x0034D399, hueWave) & 0x00FFFFFF;
                        botRgb = RenderUtil.lerpColor(0x0038BDF8, 0x00A855F7, hueWave) & 0x00FFFFFF;
                    }

                    int x0 = Math.round(i * colW);
                    int x1 = Math.max(x0 + 1, Math.round((i + 1) * colW));
                    int yTop = Math.round(height * baseTopFrac + (wave1 * 0.040f + wave2 * 0.018f) * height);
                    int ribbonH = Math.max(24, Math.round(maxRibbonH * (0.55f + 0.45f * intensity)));
                    int yMid = yTop + Math.round(ribbonH * 0.58f);
                    int yBot = yTop + ribbonH;

                    int coreAlpha = Mth.clamp(Math.round(peakAlpha * 0.90f), 0, 190);
                    g.fillGradient(x0, yTop, x1, yMid, topRgb, (peakAlpha << 24) | midRgb);
                    g.fillGradient(x0, yMid, x1, yBot, (coreAlpha << 24) | midRgb, botRgb);

                    // Luminous shimmer edge at the lower belly of the aurora curtain
                    int rimAlpha = Math.min(220, Math.round(peakAlpha * 0.72f));
                    g.fill(x0, yMid - 1, x1, yMid + 1, (rimAlpha << 24) | 0xE0F2FE);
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
                int alpha = Mth.clamp(Math.round(f.alpha * 235.0f), 40, 240);
                int flakeColor = (alpha << 24) | 0xF8FAFC;
                g.fill(px, py, px + f.size, py + f.size, flakeColor);

                if (f.size >= 3) {
                    int halo = (alpha / 3) << 24 | 0xE9D5FF;
                    g.fill(px - 1, py, px + f.size + 1, py + f.size, halo);
                    g.fill(px, py - 1, px + f.size, py + f.size + 1, halo);
                }
            }
        }
    }

    private static void drawNebulaPatch(GuiGraphics g, int cx, int cy, int halfW, int halfH, int color) {
        int baseA = (color >>> 24) & 0xFF;
        int rgb = color & 0x00FFFFFF;
        int bands = 4;
        for (int b = bands; b >= 1; b--) {
            float scale = (float) b / bands;
            int w = Math.max(8, Math.round(halfW * scale));
            int h = Math.max(6, Math.round(halfH * scale));
            int a = Math.round(baseA * (0.28f + 0.18f * (1.0f - scale)));
            g.fillGradient(cx - w, cy - h, cx + w, cy, rgb, (a << 24) | rgb);
            g.fillGradient(cx - w, cy, cx + w, cy + h, (a << 24) | rgb, rgb);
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
