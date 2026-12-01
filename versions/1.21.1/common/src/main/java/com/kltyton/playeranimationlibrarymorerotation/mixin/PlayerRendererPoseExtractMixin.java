package com.kltyton.playeranimationlibrarymorerotation.mixin;

import com.kltyton.playeranimationlibrarymorerotation.client.compat.PalMoreBendableCuboids;
import com.kltyton.playeranimationlibrarymorerotation.client.pose.PlayerPoseExtractor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.zigythebird.playeranim.accessors.IAnimatedPlayer;
import com.zigythebird.playeranim.animation.PlayerAnimManager;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Extracts and caches the immutable {@link com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseSnapshot}
 * at the start of third-person {@code PlayerRenderer#render} and first-person {@code PlayerRenderer#renderHand},
 * and clears stale hand/sleeve bend cache entries when first-person rendering is inactive (P01 / P02 / P14 / P17 / P20).
 */
@Mixin(value = PlayerRenderer.class, priority = 2500)
public class PlayerRendererPoseExtractMixin {
    @Inject(
            method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD")
    )
    private void palMore$extractThirdPersonPose(
            AbstractClientPlayer player,
            float entityYaw,
            float partialTicks,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            CallbackInfo ci
    ) {
        PlayerPoseExtractor.extract(player, partialTicks, false);
    }

    @Inject(
            method = "renderHand(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;Lnet/minecraft/client/model/geom/ModelPart;Lnet/minecraft/client/model/geom/ModelPart;)V",
            at = @At("HEAD")
    )
    private void palMore$extractFirstPersonPose(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            AbstractClientPlayer player,
            ModelPart arm,
            ModelPart sleeve,
            CallbackInfo ci
    ) {
        PlayerPoseExtractor.extract(player, 1.0F, true);
    }

    @Inject(
            method = "renderHand(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;Lnet/minecraft/client/model/geom/ModelPart;Lnet/minecraft/client/model/geom/ModelPart;)V",
            at = @At("RETURN")
    )
    private void palMore$clearStaleFirstPersonHandBend(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            AbstractClientPlayer player,
            ModelPart arm,
            ModelPart sleeve,
            CallbackInfo ci
    ) {
        PlayerAnimManager manager = player instanceof IAnimatedPlayer animated ? animated.playerAnimLib$getAnimManager() : null;
        if (manager == null || !manager.getFirstPersonMode().isEnabled()) {
            PalMoreBendableCuboids.clearPartState(arm);
            PalMoreBendableCuboids.clearPartState(sleeve);
        }
    }
}
