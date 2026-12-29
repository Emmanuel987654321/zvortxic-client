package com.zvortxic.client.mixin;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.zvortxic.client.ZVortxicClientMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.OptionalDouble;
import java.util.OptionalInt;

@Mixin(SkyRenderer.class)
public abstract class SkyRendererMixin {
    @Unique
    private static final Identifier ZVORTXIC_GALAXY_SKY = Identifier.fromNamespaceAndPath(
            ZVortxicClientMod.MOD_ID, "textures/sky/galaxy_aurora.png");

    @Unique
    private static GpuBuffer zvortxic$galaxySkyBuffer;

    @Unique
    private static GpuBuffer zvortxic$getGalaxyBuffer() {
        if (zvortxic$galaxySkyBuffer != null) {
            return zvortxic$galaxySkyBuffer;
        }
        try (ByteBufferBuilder byteBufferBuilder = ByteBufferBuilder.exactlySized(
                24 * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize())) {
            BufferBuilder bufferBuilder = new BufferBuilder(
                    byteBufferBuilder, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

            for (int i = 0; i < 6; ++i) {
                Matrix4f pose = new Matrix4f();
                switch (i) {
                    case 1 -> pose.rotationX((float) (Math.PI / 2.0));
                    case 2 -> pose.rotationX((float) (-Math.PI / 2.0));
                    case 3 -> pose.rotationX((float) Math.PI);
                    case 4 -> pose.rotationZ((float) (Math.PI / 2.0));
                    case 5 -> pose.rotationZ((float) (-Math.PI / 2.0));
                }

                // UV 0..1 so each face of the 3D sky cube renders the full seamless galaxy aurora texture
                bufferBuilder.addVertex(pose, -100.0F, -100.0F, -100.0F).setUv(0.0F, 0.0F).setColor(0xFFFFFFFF);
                bufferBuilder.addVertex(pose, -100.0F, -100.0F, 100.0F).setUv(0.0F, 1.0F).setColor(0xFFFFFFFF);
                bufferBuilder.addVertex(pose, 100.0F, -100.0F, 100.0F).setUv(1.0F, 1.0F).setColor(0xFFFFFFFF);
                bufferBuilder.addVertex(pose, 100.0F, -100.0F, -100.0F).setUv(1.0F, 0.0F).setColor(0xFFFFFFFF);
            }

            try (MeshData meshData = bufferBuilder.buildOrThrow()) {
                zvortxic$galaxySkyBuffer = RenderSystem.getDevice()
                        .createBuffer(() -> "ZVortxic galaxy sky vertex buffer", 40, meshData.vertexBuffer());
            }
        }
        return zvortxic$galaxySkyBuffer;
    }

    @Unique
    private static void zvortxic$renderGalaxySkybox() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            return;
        }
        AbstractTexture skyTex = mc.getTextureManager().getTexture(ZVORTXIC_GALAXY_SKY);
        if (skyTex == null) {
            return;
        }

        // Slow, peaceful cosmic rotation of the 3D sky dome
        float angleRad = (float) ((System.currentTimeMillis() % 720000L) / 720000.0 * (Math.PI * 2.0));
        Matrix4f modelView = new Matrix4f(RenderSystem.getModelViewMatrix()).rotateY(angleRad);

        RenderSystem.AutoStorageIndexBuffer autoIndices = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
        GpuBuffer indexBuffer = autoIndices.getBuffer(36);
        GpuTextureView colorTexture = mc.getMainRenderTarget().getColorTextureView();
        GpuTextureView depthTexture = mc.getMainRenderTarget().getDepthTextureView();
        GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms().writeTransform(
                modelView, new Vector4f(1.0F, 1.0F, 1.0F, 1.0F), new Vector3f(), new Matrix4f());

        try (RenderPass renderPass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                () -> "ZVortxic 3D galaxy sky", colorTexture, OptionalInt.empty(), depthTexture, OptionalDouble.empty())) {
            renderPass.setPipeline(RenderPipelines.END_SKY);
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("DynamicTransforms", dynamicTransforms);
            renderPass.bindTexture("Sampler0", skyTex.getTextureView(), skyTex.getSampler());
            renderPass.setVertexBuffer(0, zvortxic$getGalaxyBuffer());
            renderPass.setIndexBuffer(indexBuffer, autoIndices.type());
            renderPass.drawIndexed(0, 0, 36, 1);
        }
    }

    @Inject(method = "renderSkyDisc", at = @At("HEAD"), cancellable = true)
    private void zvortxic$replaceSkyDisc(int skyColor, CallbackInfo ci) {
        if (ZVortxicClientMod.CONFIG.galaxySky || ZVortxicClientMod.CONFIG.auroraBorealis) {
            zvortxic$renderGalaxySkybox();
            ci.cancel();
        }
    }

    @Inject(method = "renderDarkDisc", at = @At("HEAD"), cancellable = true)
    private void zvortxic$skipDarkDisc(CallbackInfo ci) {
        if (ZVortxicClientMod.CONFIG.galaxySky || ZVortxicClientMod.CONFIG.auroraBorealis) {
            ci.cancel();
        }
    }

    @Inject(method = "renderSunriseAndSunset", at = @At("HEAD"), cancellable = true)
    private void zvortxic$skipSunrise(PoseStack poseStack, float sunAngle, int color, CallbackInfo ci) {
        if (ZVortxicClientMod.CONFIG.galaxySky || ZVortxicClientMod.CONFIG.auroraBorealis) {
            ci.cancel();
        }
    }

    @Inject(method = "renderStars", at = @At("HEAD"), cancellable = true)
    private void zvortxic$skipVanillaStars(float starBrightness, PoseStack poseStack, CallbackInfo ci) {
        if (ZVortxicClientMod.CONFIG.galaxySky || ZVortxicClientMod.CONFIG.auroraBorealis) {
            ci.cancel();
        }
    }

    @Inject(method = "renderSun", at = @At("HEAD"), cancellable = true)
    private void zvortxic$skipVanillaSun(float rainBrightness, PoseStack poseStack, CallbackInfo ci) {
        if (ZVortxicClientMod.CONFIG.galaxySky) {
            ci.cancel();
        }
    }
}
