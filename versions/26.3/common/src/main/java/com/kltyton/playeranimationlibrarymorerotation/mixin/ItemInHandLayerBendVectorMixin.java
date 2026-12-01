package com.kltyton.playeranimationlibrarymorerotation.mixin;

import com.bawnorton.mixinsquared.TargetHandler;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerBonePose;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseAccess;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseSnapshot;
import com.kltyton.playeranimationlibrarymorerotation.client.compat.PalMoreBendableCuboids;
import com.kltyton.playeranimationlibrarymorerotation.compat.PalMoreBendHolder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.zigythebird.playeranim.accessors.IAvatarAnimationState;
import com.zigythebird.playeranim.animation.AvatarAnimManager;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Extends bendable-cuboids' held-item X-bend compatibility so arm-held items inherit
 * parent arm scale, PALMore 3-axis bend, bend-local position/scale, and dynamic bend pivot
 * from the immutable RenderState pose snapshot when available (P01 / P02 / P08 / P11).
 */
@Mixin(value = ItemInHandLayer.class, priority = 2500)
public class ItemInHandLayerBendVectorMixin {
    @Unique
    private final PlayerAnimBone palMore$rightArm = new PlayerAnimBone("right_arm");
    @Unique
    private final PlayerAnimBone palMore$leftArm = new PlayerAnimBone("left_arm");

    @TargetHandler(
            mixin = "com.zigythebird.bendable_cuboids.mixin.playeranim.ItemInHandLayerMixin_playerAnim",
            name = "renderMixin",
            prefix = "handler"
    )
    @Inject(method = "@MixinSquared:Handler", at = @At("HEAD"), remap = false)
    private void palMore$applyParentArmScale(
            ArmedEntityRenderState renderState,
            ItemStackRenderState itemStackRenderState,
            ItemStack itemStack,
            HumanoidArm arm,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int packedLight,
            CallbackInfo originalCi,
            CallbackInfo ci
    ) {
        PlayerBonePose snapshotArm = palMore$getSnapshotArmBone(renderState, arm);
        if (snapshotArm != null) {
            if (snapshotArm.scaleX() != 1.0F || snapshotArm.scaleY() != 1.0F || snapshotArm.scaleZ() != 1.0F) {
                poseStack.scale(snapshotArm.scaleX(), snapshotArm.scaleY(), snapshotArm.scaleZ());
            }
            return;
        }

        PlayerAnimBone armBone = palMore$getActiveArmBone(renderState, arm);
        if (armBone == null) {
            return;
        }

        if (armBone.scale.x != 1.0F || armBone.scale.y != 1.0F || armBone.scale.z != 1.0F) {
            poseStack.scale(armBone.scale.x, armBone.scale.y, armBone.scale.z);
        }
    }

    @TargetHandler(
            mixin = "com.zigythebird.bendable_cuboids.mixin.playeranim.ItemInHandLayerMixin_playerAnim",
            name = "renderMixin",
            prefix = "handler"
    )
    @Inject(method = "@MixinSquared:Handler", at = @At("RETURN"), remap = false)
    private void palMore$applyItemBendVector(
            ArmedEntityRenderState renderState,
            ItemStackRenderState itemStackRenderState,
            ItemStack itemStack,
            HumanoidArm arm,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int packedLight,
            CallbackInfo originalCi,
            CallbackInfo ci
    ) {
        PlayerBonePose snapshotArm = palMore$getSnapshotArmBone(renderState, arm);
        if (snapshotArm != null) {
            PalMoreBendableCuboids.applyArmItemBend(poseStack, snapshotArm);
            return;
        }

        PlayerAnimBone armBone = palMore$getActiveArmBone(renderState, arm);
        if (armBone instanceof PalMoreBendHolder holder) {
            PalMoreBendableCuboids.applyArmItemBend(poseStack, holder);
        }
    }

    @Unique
    private static @Nullable PlayerBonePose palMore$getSnapshotArmBone(ArmedEntityRenderState renderState, HumanoidArm arm) {
        PlayerPoseSnapshot snapshot = PlayerPoseAccess.getRenderStateSnapshot(renderState).orElse(null);
        if (snapshot == null || !snapshot.animationActive()) {
            return null;
        }
        return snapshot.bonePose(arm == HumanoidArm.LEFT ? "left_arm" : "right_arm");
    }

    @Unique
    private @Nullable PlayerAnimBone palMore$getActiveArmBone(ArmedEntityRenderState renderState, HumanoidArm arm) {
        if (!(renderState instanceof IAvatarAnimationState state)) {
            return null;
        }

        AvatarAnimManager manager = state.playerAnimLib$getAnimManager();
        if (manager == null || !manager.isActive()) {
            return null;
        }

        PlayerAnimBone armBone = arm == HumanoidArm.LEFT ? palMore$leftArm : palMore$rightArm;
        armBone.setToInitialPose();
        manager.get3DTransform(armBone);
        return armBone;
    }
}
