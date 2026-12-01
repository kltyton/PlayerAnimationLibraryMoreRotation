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
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Synchronizes vanilla armor model scale and extended 3-axis bend state with the cached
 * {@link PlayerPoseSnapshot} immediately after {@code setPartVisibility} (which directly follows
 * {@code HumanoidModel#copyPropertiesTo} on both Fabric and NeoForge 1.21.1) (P07 / P09 / P19).
 */
@Mixin(HumanoidArmorLayer.class)
public class HumanoidArmorPoseSyncMixin {
    @Unique
    private static final ThreadLocal<LivingEntity> PAL_MORE_ARMOR_ENTITY = new ThreadLocal<>();

    @Inject(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At("HEAD")
    )
    private void palMore$enterArmorRender(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            LivingEntity entity,
            float limbSwing,
            float limbSwingAmount,
            float partialTick,
            float ageInTicks,
            float netHeadYaw,
            float headPitch,
            CallbackInfo ci
    ) {
        PAL_MORE_ARMOR_ENTITY.set(entity);
    }

    @Inject(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At("RETURN")
    )
    private void palMore$exitArmorRender(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            LivingEntity entity,
            float limbSwing,
            float limbSwingAmount,
            float partialTick,
            float ageInTicks,
            float netHeadYaw,
            float headPitch,
            CallbackInfo ci
    ) {
        PAL_MORE_ARMOR_ENTITY.remove();
    }

    @Inject(
            method = "setPartVisibility(Lnet/minecraft/client/model/HumanoidModel;Lnet/minecraft/world/entity/EquipmentSlot;)V",
            at = @At("RETURN")
    )
    private void palMore$syncArmorWithPlayerPose(
            HumanoidModel<?> armorModel,
            EquipmentSlot slot,
            CallbackInfo ci
    ) {
        LivingEntity entity = PAL_MORE_ARMOR_ENTITY.get();
        if (!(entity instanceof AbstractClientPlayer)) {
            return;
        }
        PlayerPoseSnapshot snapshot = PlayerPoseAccess.getSnapshot(entity).orElse(null);
        if (snapshot != null && snapshot.animationActive()) {
            PalMoreEquipmentSync.syncArmorModel(armorModel, snapshot);
        }
    }
}
