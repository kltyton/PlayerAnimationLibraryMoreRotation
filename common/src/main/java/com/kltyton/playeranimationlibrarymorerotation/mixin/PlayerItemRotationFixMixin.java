package com.kltyton.playeranimationlibrarymorerotation.mixin;

import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerBonePose;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseAccess;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseSnapshot;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zigythebird.playeranim.accessors.IAvatarAnimationState;
import com.zigythebird.playeranim.animation.AvatarAnimManager;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Reapplies left_item/right_item Y/Z rotations at PAL's original item render injection point,
 * reading from the immutable RenderState pose snapshot when present (P01 / P02 / P08).
 */
@Mixin(value = ItemInHandLayer.class, priority = 500)
public class PlayerItemRotationFixMixin {
    private static final float MIN_INVERTIBLE_SCALE = 1.0e-6F;

    @Unique
    private final PlayerAnimBone palMore$rightItem = new PlayerAnimBone("right_item");
    @Unique
    private final PlayerAnimBone palMore$leftItem = new PlayerAnimBone("left_item");

    @Inject(
            method = "submitArmWithItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"
            )
    )
    private void palMore$fixItemRotation(
            ArmedEntityRenderState renderState,
            ItemStackRenderState itemStackRenderState,
            ItemStack itemStack,
            HumanoidArm arm,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int packedLight,
            CallbackInfo ci
    ) {
        PlayerPoseSnapshot snapshot = PlayerPoseAccess.getRenderStateSnapshot(renderState).orElse(null);
        if (snapshot != null) {
            if (!snapshot.animationActive()) {
                return;
            }
            PlayerBonePose item = snapshot.bonePose(arm == HumanoidArm.LEFT ? "left_item" : "right_item");
            if (item == null || !palMore$hasInvertibleScale(item.scaleX(), item.scaleY(), item.scaleZ())) {
                return;
            }
            palMore$replayRotations(poseStack, item.rotX(), item.rotY(), item.rotZ(), item.scaleX(), item.scaleY(), item.scaleZ());
            return;
        }

        if (!(renderState instanceof IAvatarAnimationState state)) {
            return;
        }

        AvatarAnimManager manager = state.playerAnimLib$getAnimManager();
        if (manager == null || !manager.isActive()) {
            return;
        }

        PlayerAnimBone bone = arm == HumanoidArm.LEFT ? palMore$leftItem : palMore$rightItem;
        bone.setToInitialPose();
        manager.get3DTransform(bone);

        if (!palMore$hasInvertibleScale(bone.scale.x, bone.scale.y, bone.scale.z)) {
            return;
        }

        palMore$replayRotations(poseStack, bone.rotation.x, bone.rotation.y, bone.rotation.z, bone.scale.x, bone.scale.y, bone.scale.z);
    }

    @Unique
    private static void palMore$replayRotations(
            PoseStack poseStack,
            float rotX, float rotY, float rotZ,
            float scaleX, float scaleY, float scaleZ
    ) {
        poseStack.scale(1.0F / scaleX, 1.0F / scaleY, 1.0F / scaleZ);
        if (rotX != 0.0F) {
            poseStack.mulPose(Axis.XP.rotation(rotX));
        }
        if (rotY != 0.0F) {
            poseStack.mulPose(Axis.YP.rotation(rotZ));
        }
        if (rotZ != 0.0F) {
            poseStack.mulPose(Axis.ZP.rotation(rotY));
        }
        if (rotZ != 0.0F) {
            poseStack.mulPose(Axis.ZP.rotation(-rotZ));
        }
        if (rotY != 0.0F) {
            poseStack.mulPose(Axis.YP.rotation(-rotY));
        }
        if (rotX != 0.0F) {
            poseStack.mulPose(Axis.XP.rotation(-rotX));
        }
        poseStack.scale(scaleX, scaleY, scaleZ);
    }

    @Unique
    private static boolean palMore$hasInvertibleScale(float sx, float sy, float sz) {
        return Math.abs(sx) > MIN_INVERTIBLE_SCALE
                && Math.abs(sy) > MIN_INVERTIBLE_SCALE
                && Math.abs(sz) > MIN_INVERTIBLE_SCALE;
    }
}
