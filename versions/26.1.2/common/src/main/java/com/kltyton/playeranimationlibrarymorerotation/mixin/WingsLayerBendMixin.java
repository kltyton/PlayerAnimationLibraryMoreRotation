package com.kltyton.playeranimationlibrarymorerotation.mixin;

import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseAccess;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseSnapshot;
import com.kltyton.playeranimationlibrarymorerotation.client.compat.PalMoreEquipmentSync;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies torso scale and upper-torso extended bend transform to WingsLayer (elytra)
 * before equipment submission so elytra follow bent/twisted torsos cleanly (P18).
 */
@Mixin(value = WingsLayer.class, priority = 2500)
public class WingsLayerBendMixin {
    @Inject(
            method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/layers/EquipmentLayerRenderer;renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V"
            )
    )
    private void palMore$applyTorsoBendToWings(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int packedLight,
            HumanoidRenderState renderState,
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
