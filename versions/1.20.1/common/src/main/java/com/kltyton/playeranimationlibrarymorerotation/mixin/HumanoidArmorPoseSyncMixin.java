package com.kltyton.playeranimationlibrarymorerotation.mixin;

import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseAccess;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseSnapshot;
import com.kltyton.playeranimationlibrarymorerotation.client.compat.PalMoreEquipmentSync;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Synchronizes vanilla armor model scale and extended 3-axis bend state with the cached
 * {@link PlayerPoseSnapshot} immediately after {@code HumanoidModel#copyPropertiesTo} (P07 / P09 / P19).
 */
@Mixin(HumanoidArmorLayer.class)
public class HumanoidArmorPoseSyncMixin {
    @Inject(
            method = "renderArmorPiece",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/model/HumanoidModel;copyPropertiesTo(Lnet/minecraft/client/model/HumanoidModel;)V",
                    shift = At.Shift.AFTER
            )
    )
    private void palMore$syncArmorWithPlayerPose(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            LivingEntity entity,
            EquipmentSlot slot,
            int packedLight,
            HumanoidModel<?> armorModel,
            CallbackInfo ci
    ) {
        if (!(entity instanceof AbstractClientPlayer)) {
            return;
        }
        PlayerPoseSnapshot snapshot = PlayerPoseAccess.getSnapshot(entity).orElse(null);
        if (snapshot != null && snapshot.animationActive()) {
            PalMoreEquipmentSync.syncArmorModel(armorModel, snapshot);
        }
    }
}
