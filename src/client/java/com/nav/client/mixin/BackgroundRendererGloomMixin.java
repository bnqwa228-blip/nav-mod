package com.nav.client.mixin;

import com.nav.client.NavGloomClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.CameraSubmersionType;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BackgroundRenderer.class)
public class BackgroundRendererGloomMixin {
    @Inject(method = "applyFog", at = @At("TAIL"))
    private static void nav$gloomFog(Camera camera, BackgroundRenderer.FogType fogType, float viewDistance,
                                     boolean thickFog, float tickDelta, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || !NavGloomClient.isActive(client.world)) {
            return;
        }
        if (camera.getSubmersionType() != CameraSubmersionType.NONE) {
            return;
        }
        int fogColor = client.world.getBiome(BlockPos.ofFloored(camera.getPos())).value().getFogColor();
        Vec3d rgb = Vec3d.unpackRgb(fogColor);
        RenderSystem.setShaderFogStart(6.0F);
        RenderSystem.setShaderFogEnd(48.0F);
        RenderSystem.setShaderFogColor((float) rgb.x, (float) rgb.y, (float) rgb.z);
    }
}
