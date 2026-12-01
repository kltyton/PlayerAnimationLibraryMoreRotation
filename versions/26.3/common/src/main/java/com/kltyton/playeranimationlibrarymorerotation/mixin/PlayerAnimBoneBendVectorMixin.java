package com.kltyton.playeranimationlibrarymorerotation.mixin;

import com.kltyton.playeranimationlibrarymorerotation.compat.PalMoreBendHolder;
import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.bones.AdvancedPlayerAnimBone;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import com.zigythebird.playeranimcore.bones.ToggleablePlayerAnimBone;
import com.zigythebird.playeranimcore.enums.Axis;
import com.zigythebird.playeranimcore.enums.TransformType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adds PALMore's 3-axis bend, bend-local transform, dynamic pivot (P11), and channel mask (P05)
 * fields to PAL's PlayerAnimBone, and coordinates smooth multi-axis interpolation through PAL's
 * scale, add, copy, and beginOrEndTickLerp operations (P04 / P05).
 */
@Mixin(PlayerAnimBone.class)
public abstract class PlayerAnimBoneBendVectorMixin implements PalMoreBendHolder {
    @Shadow
    private float beginOrEndTickLerp(
            float prevValue,
            float targetValue,
            Float transitionLength,
            float animTime,
            Animation animation,
            TransformType type,
            Axis axis
    ) {
        throw new AssertionError();
    }
    @Unique
    private float palMore$bendX;
    @Unique
    private float palMore$bendY;
    @Unique
    private float palMore$bendZ;
    @Unique
    private boolean palMore$bendVectorOverride;
    @Unique
    private float palMore$bendPositionX;
    @Unique
    private float palMore$bendPositionY;
    @Unique
    private float palMore$bendPositionZ;
    @Unique
    private float palMore$bendScaleX = 1.0F;
    @Unique
    private float palMore$bendScaleY = 1.0F;
    @Unique
    private float palMore$bendScaleZ = 1.0F;
    @Unique
    private boolean palMore$bendTransformOverride;
    @Unique
    private float palMore$bendPivotX;
    @Unique
    private float palMore$bendPivotY;
    @Unique
    private float palMore$bendPivotZ;
    @Unique
    private boolean palMore$bendPivotOverride;
    @Unique
    private int palMore$channelMask;

    @Override
    public float palMore$getBendX() {
        return palMore$bendX;
    }

    @Override
    public float palMore$getBendY() {
        return palMore$bendY;
    }

    @Override
    public float palMore$getBendZ() {
        return palMore$bendZ;
    }

    @Override
    public void palMore$setBend(float bendX, float bendY, float bendZ) {
        palMore$bendX = bendX;
        palMore$bendY = bendY;
        palMore$bendZ = bendZ;
    }

    @Override
    public boolean palMore$hasBendVectorOverride() {
        return palMore$bendVectorOverride;
    }

    @Override
    public void palMore$setBendVectorOverride(boolean active) {
        palMore$bendVectorOverride = active;
        if (active) {
            palMore$channelMask |= CHANNEL_BEND_X | CHANNEL_BEND_YZ;
        } else {
            palMore$channelMask &= ~(CHANNEL_BEND_X | CHANNEL_BEND_YZ);
        }
    }

    @Override
    public void palMore$setBendTransform(float positionX, float positionY, float positionZ, float scaleX, float scaleY, float scaleZ) {
        palMore$bendPositionX = positionX;
        palMore$bendPositionY = positionY;
        palMore$bendPositionZ = positionZ;
        palMore$bendScaleX = scaleX;
        palMore$bendScaleY = scaleY;
        palMore$bendScaleZ = scaleZ;
    }

    @Override
    public float palMore$getBendPositionX() {
        return palMore$bendPositionX;
    }

    @Override
    public float palMore$getBendPositionY() {
        return palMore$bendPositionY;
    }

    @Override
    public float palMore$getBendPositionZ() {
        return palMore$bendPositionZ;
    }

    @Override
    public float palMore$getBendScaleX() {
        return palMore$bendScaleX;
    }

    @Override
    public float palMore$getBendScaleY() {
        return palMore$bendScaleY;
    }

    @Override
    public float palMore$getBendScaleZ() {
        return palMore$bendScaleZ;
    }

    @Override
    public boolean palMore$hasBendTransformOverride() {
        return palMore$bendTransformOverride;
    }

    @Override
    public void palMore$setBendTransformOverride(boolean active) {
        palMore$bendTransformOverride = active;
        if (active) {
            palMore$channelMask |= CHANNEL_BEND_POS | CHANNEL_BEND_SCALE;
        } else {
            palMore$channelMask &= ~(CHANNEL_BEND_POS | CHANNEL_BEND_SCALE);
        }
    }

    @Override
    public void palMore$setBendPivot(float pivotX, float pivotY, float pivotZ) {
        palMore$bendPivotX = pivotX;
        palMore$bendPivotY = pivotY;
        palMore$bendPivotZ = pivotZ;
    }

    @Override
    public float palMore$getBendPivotX() {
        return palMore$bendPivotX;
    }

    @Override
    public float palMore$getBendPivotY() {
        return palMore$bendPivotY;
    }

    @Override
    public float palMore$getBendPivotZ() {
        return palMore$bendPivotZ;
    }

    @Override
    public boolean palMore$hasBendPivotOverride() {
        return palMore$bendPivotOverride;
    }

    @Override
    public void palMore$setBendPivotOverride(boolean active) {
        palMore$bendPivotOverride = active;
        if (active) {
            palMore$channelMask |= CHANNEL_BEND_PIVOT;
        } else {
            palMore$channelMask &= ~CHANNEL_BEND_PIVOT;
        }
    }

    @Override
    public int palMore$getChannelMask() {
        return palMore$channelMask;
    }

    @Override
    public void palMore$setChannelMask(int mask) {
        palMore$channelMask = mask;
    }

    @Inject(method = "<init>(Lcom/zigythebird/playeranimcore/bones/PlayerAnimBone;)V", at = @At("RETURN"))
    private void palMore$copyVectorBendFromCtor(PlayerAnimBone bone, CallbackInfo ci) {
        palMore$copyAllExtended(bone);
    }

    @Inject(method = "setToInitialPose", at = @At("RETURN"))
    private void palMore$resetVectorBend(CallbackInfo ci) {
        palMore$setBend(0.0F, 0.0F, 0.0F);
        palMore$setBendVectorOverride(false);
        palMore$resetBendTransform();
        palMore$resetBendPivot();
        palMore$channelMask = 0;
    }

    @Inject(method = "scale", at = @At("RETURN"))
    private void palMore$scaleVectorBend(float value, CallbackInfoReturnable<PlayerAnimBone> cir) {
        palMore$bendX *= value;
        palMore$bendY *= value;
        palMore$bendZ *= value;
        palMore$bendPositionX *= value;
        palMore$bendPositionY *= value;
        palMore$bendPositionZ *= value;
        // Scale multipliers blend around neutral 1.0 instead of 0.0 (P04)
        palMore$bendScaleX = 1.0F + (palMore$bendScaleX - 1.0F) * value;
        palMore$bendScaleY = 1.0F + (palMore$bendScaleY - 1.0F) * value;
        palMore$bendScaleZ = 1.0F + (palMore$bendScaleZ - 1.0F) * value;
        palMore$bendPivotX *= value;
        palMore$bendPivotY *= value;
        palMore$bendPivotZ *= value;
    }

    @Inject(method = "add", at = @At("RETURN"))
    @SuppressWarnings("removal")
    private void palMore$addVectorBend(PlayerAnimBone bone, CallbackInfoReturnable<PlayerAnimBone> cir) {
        if (bone instanceof PalMoreBendHolder holder) {
            int otherMask = holder.palMore$getChannelMask();
            if (holder.palMore$hasBendVectorOverride()) {
                palMore$bendX += holder.palMore$getBendX();
                palMore$bendY += holder.palMore$getBendY();
                palMore$bendZ += holder.palMore$getBendZ();
                palMore$setBendVectorOverride(true);
            } else if (Math.abs(bone.bend) > 1.0E-5F) {
                palMore$bendX += bone.bend;
            }
            if (holder.palMore$hasBendTransformOverride()) {
                palMore$bendPositionX += holder.palMore$getBendPositionX();
                palMore$bendPositionY += holder.palMore$getBendPositionY();
                palMore$bendPositionZ += holder.palMore$getBendPositionZ();
                palMore$bendScaleX *= holder.palMore$getBendScaleX();
                palMore$bendScaleY *= holder.palMore$getBendScaleY();
                palMore$bendScaleZ *= holder.palMore$getBendScaleZ();
                palMore$setBendTransformOverride(true);
            }
            if (holder.palMore$hasBendPivotOverride()) {
                palMore$bendPivotX += holder.palMore$getBendPivotX();
                palMore$bendPivotY += holder.palMore$getBendPivotY();
                palMore$bendPivotZ += holder.palMore$getBendPivotZ();
                palMore$setBendPivotOverride(true);
            }
            palMore$channelMask |= otherMask;
        } else {
            palMore$bendX += bone.bend;
        }
    }

    @Inject(method = "applyOtherBone", at = @At("RETURN"))
    private void palMore$applyVectorBend(PlayerAnimBone bone, CallbackInfoReturnable<PlayerAnimBone> cir) {
        palMore$addVectorBend(bone, cir);
    }

    @Inject(method = "copyOtherBone", at = @At("RETURN"))
    private void palMore$copyVectorBend(PlayerAnimBone bone, CallbackInfoReturnable<PlayerAnimBone> cir) {
        palMore$copyAllExtended(bone);
    }

    @Inject(method = "copyOtherBoneIfNotDisabled", at = @At("RETURN"))
    private void palMore$copyVectorBendIfEnabled(PlayerAnimBone bone, CallbackInfoReturnable<PlayerAnimBone> cir) {
        boolean bendEnabled = !(bone instanceof ToggleablePlayerAnimBone toggleableBone) || toggleableBone.isBendEnabled();
        if (bendEnabled) {
            palMore$copyVectorBend(bone);
        }
        if (bone instanceof PalMoreBendHolder holder) {
            // Only overwrite transform/pivot channels if the incoming bone actually authored them (P05)
            if (holder.palMore$hasBendTransformOverride()) {
                palMore$copyBendTransform(bone);
            }
            if (holder.palMore$hasBendPivotOverride()) {
                palMore$copyBendPivot(bone);
            }
            palMore$channelMask |= holder.palMore$getChannelMask();
        }
    }

    @Inject(method = "beginOrEndTickLerp(Lcom/zigythebird/playeranimcore/bones/AdvancedPlayerAnimBone;FLcom/zigythebird/playeranimcore/animation/Animation;)V", at = @At("RETURN"))
    @SuppressWarnings("removal")
    private void palMore$copyVectorBendDuringTickLerp(AdvancedPlayerAnimBone bone, float animTime, Animation animation, CallbackInfo ci) {
        if (bone.isBendEnabled()) {
            float targetBendX = ((PlayerAnimBone) (Object) this).bend;
            if (bone instanceof PalMoreBendHolder holder && holder.palMore$hasBendVectorOverride()) {
                float lerpedY = beginOrEndTickLerp(palMore$bendY, holder.palMore$getBendY(), bone.bendTransitionLength, animTime, animation, TransformType.BEND, Axis.Y);
                float lerpedZ = beginOrEndTickLerp(palMore$bendZ, holder.palMore$getBendZ(), bone.bendTransitionLength, animTime, animation, TransformType.BEND, Axis.Z);
                palMore$setBend(targetBendX, lerpedY, lerpedZ);
                palMore$setBendVectorOverride(true);
            } else if (palMore$bendVectorOverride) {
                float lerpedY = beginOrEndTickLerp(palMore$bendY, 0.0F, bone.bendTransitionLength, animTime, animation, TransformType.BEND, Axis.Y);
                float lerpedZ = beginOrEndTickLerp(palMore$bendZ, 0.0F, bone.bendTransitionLength, animTime, animation, TransformType.BEND, Axis.Z);
                palMore$setBend(targetBendX, lerpedY, lerpedZ);
                if (Math.abs(lerpedY) <= 1.0E-5F && Math.abs(lerpedZ) <= 1.0E-5F) {
                    palMore$setBendVectorOverride(false);
                }
            } else {
                palMore$setBend(targetBendX, 0.0F, 0.0F);
                palMore$setBendVectorOverride(false);
            }
        }

        if (bone instanceof PalMoreBendHolder holder && holder.palMore$hasBendTransformOverride()) {
            palMore$setBendTransform(
                    beginOrEndTickLerp(palMore$bendPositionX, holder.palMore$getBendPositionX(), bone.bendTransitionLength, animTime, animation, TransformType.POSITION, Axis.X),
                    beginOrEndTickLerp(palMore$bendPositionY, holder.palMore$getBendPositionY(), bone.bendTransitionLength, animTime, animation, TransformType.POSITION, Axis.Y),
                    beginOrEndTickLerp(palMore$bendPositionZ, holder.palMore$getBendPositionZ(), bone.bendTransitionLength, animTime, animation, TransformType.POSITION, Axis.Z),
                    beginOrEndTickLerp(palMore$bendScaleX, holder.palMore$getBendScaleX(), bone.bendTransitionLength, animTime, animation, TransformType.SCALE, Axis.X),
                    beginOrEndTickLerp(palMore$bendScaleY, holder.palMore$getBendScaleY(), bone.bendTransitionLength, animTime, animation, TransformType.SCALE, Axis.Y),
                    beginOrEndTickLerp(palMore$bendScaleZ, holder.palMore$getBendScaleZ(), bone.bendTransitionLength, animTime, animation, TransformType.SCALE, Axis.Z)
            );
            palMore$setBendTransformOverride(true);
        } else if (palMore$bendTransformOverride) {
            float px = beginOrEndTickLerp(palMore$bendPositionX, 0.0F, bone.bendTransitionLength, animTime, animation, TransformType.POSITION, Axis.X);
            float py = beginOrEndTickLerp(palMore$bendPositionY, 0.0F, bone.bendTransitionLength, animTime, animation, TransformType.POSITION, Axis.Y);
            float pz = beginOrEndTickLerp(palMore$bendPositionZ, 0.0F, bone.bendTransitionLength, animTime, animation, TransformType.POSITION, Axis.Z);
            float sx = beginOrEndTickLerp(palMore$bendScaleX, 1.0F, bone.bendTransitionLength, animTime, animation, TransformType.SCALE, Axis.X);
            float sy = beginOrEndTickLerp(palMore$bendScaleY, 1.0F, bone.bendTransitionLength, animTime, animation, TransformType.SCALE, Axis.Y);
            float sz = beginOrEndTickLerp(palMore$bendScaleZ, 1.0F, bone.bendTransitionLength, animTime, animation, TransformType.SCALE, Axis.Z);
            palMore$setBendTransform(px, py, pz, sx, sy, sz);
            if (Math.abs(px) <= 1.0E-5F && Math.abs(py) <= 1.0E-5F && Math.abs(pz) <= 1.0E-5F
                    && Math.abs(sx - 1.0F) <= 1.0E-5F && Math.abs(sy - 1.0F) <= 1.0E-5F && Math.abs(sz - 1.0F) <= 1.0E-5F) {
                palMore$resetBendTransform();
            }
        }

        if (bone instanceof PalMoreBendHolder holder && holder.palMore$hasBendPivotOverride()) {
            palMore$setBendPivot(
                    beginOrEndTickLerp(palMore$bendPivotX, holder.palMore$getBendPivotX(), bone.bendTransitionLength, animTime, animation, TransformType.POSITION, Axis.X),
                    beginOrEndTickLerp(palMore$bendPivotY, holder.palMore$getBendPivotY(), bone.bendTransitionLength, animTime, animation, TransformType.POSITION, Axis.Y),
                    beginOrEndTickLerp(palMore$bendPivotZ, holder.palMore$getBendPivotZ(), bone.bendTransitionLength, animTime, animation, TransformType.POSITION, Axis.Z)
            );
            palMore$setBendPivotOverride(true);
        } else if (palMore$bendPivotOverride) {
            float pvx = beginOrEndTickLerp(palMore$bendPivotX, 0.0F, bone.bendTransitionLength, animTime, animation, TransformType.POSITION, Axis.X);
            float pvy = beginOrEndTickLerp(palMore$bendPivotY, 0.0F, bone.bendTransitionLength, animTime, animation, TransformType.POSITION, Axis.Y);
            float pvz = beginOrEndTickLerp(palMore$bendPivotZ, 0.0F, bone.bendTransitionLength, animTime, animation, TransformType.POSITION, Axis.Z);
            palMore$setBendPivot(pvx, pvy, pvz);
            if (Math.abs(pvx) <= 1.0E-5F && Math.abs(pvy) <= 1.0E-5F && Math.abs(pvz) <= 1.0E-5F) {
                palMore$resetBendPivot();
            }
        }
    }

    @Unique
    private void palMore$copyAllExtended(PlayerAnimBone bone) {
        palMore$copyVectorBend(bone);
        palMore$copyBendTransform(bone);
        palMore$copyBendPivot(bone);
        if (bone instanceof PalMoreBendHolder holder) {
            palMore$channelMask = holder.palMore$getChannelMask();
        }
    }

    @Unique
    @SuppressWarnings("removal")
    private void palMore$copyVectorBend(PlayerAnimBone bone) {
        palMore$copyVectorBend(bone, bone.bend);
    }

    @Unique
    private void palMore$copyVectorBend(PlayerAnimBone bone, float bendX) {
        if (bone instanceof PalMoreBendHolder holder && holder.palMore$hasBendVectorOverride()) {
            palMore$setBend(bendX, holder.palMore$getBendY(), holder.palMore$getBendZ());
            palMore$setBendVectorOverride(true);
        } else {
            palMore$setBend(bendX, 0.0F, 0.0F);
            palMore$setBendVectorOverride(false);
        }
    }

    @Unique
    private void palMore$copyBendTransform(PlayerAnimBone bone) {
        if (bone instanceof PalMoreBendHolder holder && holder.palMore$hasBendTransformOverride()) {
            palMore$setBendTransform(
                    holder.palMore$getBendPositionX(),
                    holder.palMore$getBendPositionY(),
                    holder.palMore$getBendPositionZ(),
                    holder.palMore$getBendScaleX(),
                    holder.palMore$getBendScaleY(),
                    holder.palMore$getBendScaleZ()
            );
            palMore$setBendTransformOverride(true);
        } else {
            palMore$resetBendTransform();
        }
    }

    @Unique
    private void palMore$copyBendPivot(PlayerAnimBone bone) {
        if (bone instanceof PalMoreBendHolder holder && holder.palMore$hasBendPivotOverride()) {
            palMore$setBendPivot(
                    holder.palMore$getBendPivotX(),
                    holder.palMore$getBendPivotY(),
                    holder.palMore$getBendPivotZ()
            );
            palMore$setBendPivotOverride(true);
        } else {
            palMore$resetBendPivot();
        }
    }

    @Unique
    private void palMore$resetBendTransform() {
        palMore$setBendTransform(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
        palMore$setBendTransformOverride(false);
    }

    @Unique
    private void palMore$resetBendPivot() {
        palMore$setBendPivot(0.0F, 0.0F, 0.0F);
        palMore$setBendPivotOverride(false);
    }
}
