package com.kltyton.playeranimationlibrarymorerotation.mixin;

import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerBonePose;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseAccess;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseSnapshot;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zigythebird.playeranim.accessors.IAnimatedPlayer;
import com.zigythebird.playeranim.animation.PlayerAnimManager;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Reapplies left_item/right_item Y/Z rotations at PAL's original item render injection point,
 * consuming the cached immutable {@link PlayerPoseSnapshot} when available (P01 / P08).
 */
@Mixin(value = ItemInHandLayer.class, priority = 500)
public class PlayerItemRotationFixMixin {
    private static final float MIN_INVERTIBLE_SCALE = 1.0e-6F;

    @Unique
    private final PlayerAnimBone palMore$rightItem = new PlayerAnimBone("right_item");
    @Unique
    private final PlayerAnimBone palMore$leftItem = new PlayerAnimBone("left_item");

    @Inject(
            method = "renderArmWithItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"
            )
    )
    private void palMore$fixItemRotation(
            LivingEntity entity,
            ItemStack itemStack,
            ItemDisplayContext displayContext,
            HumanoidArm arm,
            PoseStack poseStack,
            MultiBufferSource submitNodeCollector,
            int packedLight,
            CallbackInfo ci
    ) {
        PlayerPoseSnapshot snapshot = PlayerPoseAccess.getSnapshot(entity).orElse(null);
        if (snapshot != null && snapshot.animationActive()) {
            PlayerBonePose itemPose = snapshot.bonePose(arm == HumanoidArm.LEFT ? "left_item" : "right_item");
            if (itemPose != null && palMore$hasInvertibleScale(itemPose.scaleX(), itemPose.scaleY(), itemPose.scaleZ())) {
                poseStack.scale(1.0F / itemPose.scaleX(), 1.0F / itemPose.scaleY(), 1.0F / itemPose.scaleZ());
                palMore$undoPalSwappedRotations(poseStack, itemPose.rotX(), itemPose.rotY(), itemPose.rotZ());
                palMore$applyCorrectRotations(poseStack, itemPose.rotX(), itemPose.rotY(), itemPose.rotZ());
                poseStack.scale(itemPose.scaleX(), itemPose.scaleY(), itemPose.scaleZ());
            }
            return;
        }

        if (!(entity instanceof IAnimatedPlayer state)) {
            return;
        }
        PlayerAnimManager manager = state.playerAnimLib$getAnimManager();
        if (manager == null || !manager.isActive()) {
            return;
        }

        PlayerAnimBone bone = arm == HumanoidArm.LEFT ? palMore$leftItem : palMore$rightItem;
        bone.setToInitialPose();
        manager.get3DTransform(bone);
        if (!palMore$hasInvertibleScale(bone.getScaleX(), bone.getScaleY(), bone.getScaleZ())) {
            return;
        }

        poseStack.scale(1.0F / bone.getScaleX(), 1.0F / bone.getScaleY(), 1.0F / bone.getScaleZ());
        palMore$undoPalSwappedRotations(poseStack, bone.getRotX(), bone.getRotY(), bone.getRotZ());
        palMore$applyCorrectRotations(poseStack, bone.getRotX(), bone.getRotY(), bone.getRotZ());
        poseStack.scale(bone.getScaleX(), bone.getScaleY(), bone.getScaleZ());
    }

    @Unique
    private static boolean palMore$hasInvertibleScale(float sx, float sy, float sz) {
        return Math.abs(sx) > MIN_INVERTIBLE_SCALE
                && Math.abs(sy) > MIN_INVERTIBLE_SCALE
                && Math.abs(sz) > MIN_INVERTIBLE_SCALE;
    }

    @Unique
    private static void palMore$undoPalSwappedRotations(PoseStack poseStack, float rx, float ry, float rz) {
        if (rx != 0.0F) {
            poseStack.mulPose(Axis.XP.rotation(rx));
        }
        if (ry != 0.0F) {
            poseStack.mulPose(Axis.YP.rotation(rz));
        }
        if (rz != 0.0F) {
            poseStack.mulPose(Axis.ZP.rotation(ry));
        }
    }

    @Unique
    private static void palMore$applyCorrectRotations(PoseStack poseStack, float rx, float ry, float rz) {
        if (rz != 0.0F) {
            poseStack.mulPose(Axis.ZP.rotation(-rz));
        }
        if (ry != 0.0F) {
            poseStack.mulPose(Axis.YP.rotation(-ry));
        }
        if (rx != 0.0F) {
            poseStack.mulPose(Axis.XP.rotation(-rx));
        }
    }
}
