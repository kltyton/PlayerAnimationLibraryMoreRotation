package com.kltyton.playeranimationlibrarymorerotation.mixin;

import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseAccess;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseSnapshot;
import com.kltyton.playeranimationlibrarymorerotation.client.compat.PalMoreEquipmentSync;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies torso scale and upper-torso extended bend transform to CapeLayer before submission
 * so capes remain aligned with bent and scaled player torsos (P18).
 */
@Mixin(value = CapeLayer.class, priority = 2500)
public class CapeLayerBendMixin {
    @Inject(
            method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V"
            )
    )
    private void palMore$applyTorsoBendToCape(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int packedLight,
            AvatarRenderState renderState,
            float yRot,
            float xRot,
            CallbackInfo ci
    ) {
        PlayerPoseSnapshot snapshot = PlayerPoseAccess.getRenderStateSnapshot(renderState).orElse(null);
        if (snapshot != null && snapshot.animationActive()) {
            PalMoreEquipmentSync.applyTorsoBendToBackAttachment(poseStack, snapshot);
        }
    }
}
