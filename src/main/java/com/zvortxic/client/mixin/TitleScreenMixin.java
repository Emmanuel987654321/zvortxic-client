package com.zvortxic.client.mixin;

import com.zvortxic.client.ZVortxicClientMod;
import com.zvortxic.client.gui.ZVortxicTitleScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin {
    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    private void zvortxic$replaceTitleScreen(CallbackInfo ci) {
        if (!ZVortxicClientMod.CONFIG.classicMode && !ZVortxicClientMod.bypassRedirect) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null) {
                minecraft.setScreen(new ZVortxicTitleScreen());
                ci.cancel();
            }
        }
    }
}
