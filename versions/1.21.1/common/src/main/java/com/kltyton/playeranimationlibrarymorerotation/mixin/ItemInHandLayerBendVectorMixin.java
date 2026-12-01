package com.kltyton.playeranimationlibrarymorerotation.mixin;

import com.bawnorton.mixinsquared.TargetHandler;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerBonePose;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseAccess;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseSnapshot;
import com.kltyton.playeranimationlibrarymorerotation.client.compat.PalMoreBendableCuboids;
import com.kltyton.playeranimationlibrarymorerotation.compat.PalMoreBendHolder;
import com.mojang.blaze3d.vertex.PoseStack;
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
 * Extends bendable-cuboids' held-item X-bend compatibility so arm-held items also inherit
 * parent arm scale, dynamic pivot (P11), bend Y/Z rotation, and bend-only position/scale
 * from the cached immutable {@link PlayerPoseSnapshot} (P01 / P08).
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
            LivingEntity entity,
            ItemStack itemStack,
            ItemDisplayContext displayContext,
            HumanoidArm arm,
            PoseStack poseStack,
            MultiBufferSource submitNodeCollector,
            int packedLight,
            CallbackInfo originalCi,
            CallbackInfo ci
    ) {
        PlayerBonePose snapshotArm = palMore$getSnapshotArm(entity, arm);
        if (snapshotArm != null) {
            if (snapshotArm.scaleX() != 1.0F || snapshotArm.scaleY() != 1.0F || snapshotArm.scaleZ() != 1.0F) {
                poseStack.scale(snapshotArm.scaleX(), snapshotArm.scaleY(), snapshotArm.scaleZ());
            }
            return;
        }

        PlayerAnimBone armBone = palMore$getActiveArmBone(entity, arm);
        if (armBone != null && (armBone.getScaleX() != 1.0F || armBone.getScaleY() != 1.0F || armBone.getScaleZ() != 1.0F)) {
            poseStack.scale(armBone.getScaleX(), armBone.getScaleY(), armBone.getScaleZ());
        }
    }

    @TargetHandler(
            mixin = "com.zigythebird.bendable_cuboids.mixin.playeranim.ItemInHandLayerMixin_playerAnim",
            name = "renderMixin",
            prefix = "handler"
    )
    @Inject(method = "@MixinSquared:Handler", at = @At("RETURN"), remap = false)
    private void palMore$applyItemBendVector(
            LivingEntity entity,
            ItemStack itemStack,
            ItemDisplayContext displayContext,
            HumanoidArm arm,
            PoseStack poseStack,
            MultiBufferSource submitNodeCollector,
            int packedLight,
            CallbackInfo originalCi,
            CallbackInfo ci
    ) {
        PlayerBonePose snapshotArm = palMore$getSnapshotArm(entity, arm);
        if (snapshotArm != null) {
            PalMoreBendableCuboids.applyArmItemBend(poseStack, snapshotArm);
            return;
        }

        PlayerAnimBone armBone = palMore$getActiveArmBone(entity, arm);
        if (armBone instanceof PalMoreBendHolder holder) {
            PalMoreBendableCuboids.applyArmItemBend(poseStack, holder);
        }
    }

    @Unique
    private static PlayerBonePose palMore$getSnapshotArm(LivingEntity entity, HumanoidArm arm) {
        PlayerPoseSnapshot snapshot = PlayerPoseAccess.getSnapshot(entity).orElse(null);
        if (snapshot == null || !snapshot.animationActive()) {
            return null;
        }
        return snapshot.bonePose(arm == HumanoidArm.LEFT ? "left_arm" : "right_arm");
    }

    @Unique
    private PlayerAnimBone palMore$getActiveArmBone(LivingEntity entity, HumanoidArm arm) {
        if (!(entity instanceof IAnimatedPlayer state)) {
            return null;
        }
        PlayerAnimManager manager = state.playerAnimLib$getAnimManager();
        if (manager == null || !manager.isActive()) {
            return null;
        }
        PlayerAnimBone armBone = arm == HumanoidArm.LEFT ? palMore$leftArm : palMore$rightArm;
        armBone.setToInitialPose();
        manager.get3DTransform(armBone);
        return armBone;
    }
}
