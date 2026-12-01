package com.kltyton.playeranimationlibrarymorerotation.client.compat;

import com.kltyton.playeranimationlibrarymorerotation.api.compat.PalMoreArmorCompat;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerBonePose;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseSnapshot;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import org.jetbrains.annotations.Nullable;

/**
 * Synchronizes vanilla armor, cape, elytra, and custom armor models with PALMore's
 * immutable {@link PlayerPoseSnapshot}, preserving EMF custom model safety (P07 / P09 / P18 / P19).
 */
public final class PalMoreEquipmentSync implements PalMoreArmorCompat.ClientApplier {
    private static final float EPSILON = 1.0E-5F;
    private static final float TORSO_HINGE_Y = 6.0F / 16.0F;
    private static final PalMoreEquipmentSync INSTANCE = new PalMoreEquipmentSync();

    private PalMoreEquipmentSync() {
    }

    public static void installArmorCompat() {
        PalMoreArmorCompat.setClientApplier(INSTANCE);
    }

    public static void syncArmorModel(HumanoidModel<?> armorModel, PlayerPoseSnapshot snapshot) {
        if (armorModel == null || snapshot == null || !snapshot.animationActive()) {
            return;
        }
        syncArmorPartInternal(armorModel.head, snapshot.bonePose("head"));
        syncArmorPartInternal(armorModel.body, snapshot.bonePose("torso"));
        syncArmorPartInternal(armorModel.rightArm, snapshot.bonePose("right_arm"));
        syncArmorPartInternal(armorModel.leftArm, snapshot.bonePose("left_arm"));
        syncArmorPartInternal(armorModel.rightLeg, snapshot.bonePose("right_leg"));
        syncArmorPartInternal(armorModel.leftLeg, snapshot.bonePose("left_leg"));
        PalMoreArmorCompat.dispatchHooks(armorModel, snapshot);
    }

    private static void syncArmorPartInternal(@Nullable ModelPart part, @Nullable PlayerBonePose bone) {
        if (part == null || bone == null) {
            return;
        }
        part.xScale = bone.scaleX();
        part.yScale = bone.scaleY();
        part.zScale = bone.scaleZ();
        if (bone.hasExtendedBend()) {
            PalMoreBendableCuboids.applyVectorBend(part, bone);
        }
    }

    /**
     * Applies torso scale and upper-torso bend (Direction.DOWN around hinge Y=+6px) to back attachments
     * (cape and elytra) so they stay flush against the player's upper back during torso bend (P18).
     */
    public static void applyTorsoBendToBackAttachment(PoseStack poseStack, @Nullable PlayerPoseSnapshot snapshot) {
        if (poseStack == null || snapshot == null || !snapshot.animationActive()) {
            return;
        }
        PlayerBonePose torso = snapshot.bonePose("torso");
        if (torso == null) {
            return;
        }

        if (Math.abs(torso.scaleX() - 1.0F) > EPSILON
                || Math.abs(torso.scaleY() - 1.0F) > EPSILON
                || Math.abs(torso.scaleZ() - 1.0F) > EPSILON) {
            poseStack.scale(torso.scaleX(), torso.scaleY(), torso.scaleZ());
        }

        if (!torso.hasExtendedBend()) {
            return;
        }

        float pivotX = torso.hasNonTrivialBendPivot() ? torso.bendPivotX() / 16.0F : 0.0F;
        float pivotY = TORSO_HINGE_Y + (torso.hasNonTrivialBendPivot() ? -torso.bendPivotY() / 16.0F : 0.0F);
        float pivotZ = torso.hasNonTrivialBendPivot() ? torso.bendPivotZ() / 16.0F : 0.0F;

        if (torso.hasNonTrivialBendTransform()) {
            poseStack.translate(
                    torso.bendPosX() / 16.0F,
                    -torso.bendPosY() / 16.0F,
                    torso.bendPosZ() / 16.0F
            );
        }

        poseStack.translate(pivotX, pivotY, pivotZ);
        if (torso.hasNonTrivialBendTransform()) {
            poseStack.scale(torso.bendScaleX(), torso.bendScaleY(), torso.bendScaleZ());
        }
        if (Math.abs(torso.bendZ()) > EPSILON) {
            poseStack.mulPose(Axis.ZP.rotation(torso.bendZ()));
        }
        if (Math.abs(torso.bendY()) > EPSILON) {
            poseStack.mulPose(Axis.YP.rotation(torso.bendY()));
        }
        poseStack.translate(-pivotX, -pivotY, -pivotZ);
    }

    @Override
    public boolean syncArmorPart(Object modelPart, PlayerPoseSnapshot snapshot, String boneName) {
        if (!(modelPart instanceof ModelPart part)) {
            return false;
        }
        PlayerBonePose bone = snapshot.bonePose(boneName);
        if (bone == null) {
            return false;
        }
        syncArmorPartInternal(part, bone);
        return true;
    }

    @Override
    public boolean syncHumanoidArmorModel(Object humanoidModel, PlayerPoseSnapshot snapshot) {
        if (!(humanoidModel instanceof HumanoidModel<?> model)) {
            return false;
        }
        syncArmorModel(model, snapshot);
        return true;
    }
}
