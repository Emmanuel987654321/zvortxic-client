package com.zvortxic.client;

import com.zvortxic.client.gui.GalaxyAtmosphereRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ZVortxicClientMod implements ClientModInitializer {
    public static final String MOD_ID = "zvortxic";
    public static final Logger LOGGER = LoggerFactory.getLogger("ZVortxicClient");

    public static ZVortxicConfig CONFIG = new ZVortxicConfig();
    public static boolean bypassRedirect = false;

    @Override
    public void onInitializeClient() {
        CONFIG = ZVortxicConfig.load();
        HudRenderCallback.EVENT.register((guiGraphics, tickCounter) -> GalaxyAtmosphereRenderer.renderInGame(guiGraphics));
        LOGGER.info("ZVortxic Client loaded for Minecraft 1.21.11");
    }
}
