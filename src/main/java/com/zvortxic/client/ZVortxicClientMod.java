package com.zvortxic.client;

import com.zvortxic.client.gui.GalaxyAtmosphereRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Random;

public class ZVortxicClientMod implements ClientModInitializer {
    public static final String MOD_ID = "zvortxic";
    public static final Logger LOGGER = LoggerFactory.getLogger("ZVortxicClient");

    public static ZVortxicConfig CONFIG = new ZVortxicConfig();
    public static boolean bypassRedirect = false;

    private static final Random SNOW_RNG = new Random();
    private static int snowTick = 0;

    @Override
    public void onInitializeClient() {
        CONFIG = ZVortxicConfig.load();
        HudRenderCallback.EVENT.register((guiGraphics, tickCounter) -> GalaxyAtmosphereRenderer.renderInGame(guiGraphics));

        // Real 3D relaxing world snowfall around the player (works in Singleplayer & Multiplayer)
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.level == null || mc.player == null || mc.isPaused() || !CONFIG.relaxingSnow) {
                return;
            }
            snowTick++;
            float breeze = Mth.sin(snowTick * 0.015f) * 0.025f;
            double px = mc.player.getX();
            double py = mc.player.getY();
            double pz = mc.player.getZ();

            for (int i = 0; i < 16; i++) {
                double angle = SNOW_RNG.nextDouble() * Math.PI * 2.0;
                double dist = Math.sqrt(SNOW_RNG.nextDouble()) * 22.0;
                double x = px + Math.cos(angle) * dist;
                double z = pz + Math.sin(angle) * dist;
                double y = py + 2.0 + SNOW_RNG.nextDouble() * 20.0;

                BlockPos bp = BlockPos.containing(x, y, z);
                if (!mc.level.canSeeSky(bp)) {
                    continue;
                }

                double vx = breeze + (SNOW_RNG.nextDouble() - 0.5) * 0.015;
                double vy = -0.028 - SNOW_RNG.nextDouble() * 0.022;
                double vz = breeze * 0.6 + (SNOW_RNG.nextDouble() - 0.5) * 0.015;
                mc.level.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, vx, vy, vz);
            }
        });

        LOGGER.info("ZVortxic Client loaded for Minecraft 1.21.11");
    }
}
