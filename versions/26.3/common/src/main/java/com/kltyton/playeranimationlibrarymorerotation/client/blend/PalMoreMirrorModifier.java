package com.kltyton.playeranimationlibrarymorerotation.client.blend;

import com.kltyton.playeranimationlibrarymorerotation.compat.PalMoreBendHolder;
import com.zigythebird.playeranimcore.animation.layered.modifier.MirrorModifier;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;

/**
 * Mirrors both native PAL bone poses and PALMore's extended 3-axis bend,
 * bend-local position/scale, and dynamic bend pivot channels.
 */
public final class PalMoreMirrorModifier extends MirrorModifier {
    public PalMoreMirrorModifier(boolean enabled) {
        this.enabled = enabled;
    }

    @Override
    protected void transformBone(PlayerAnimBone bone) {
        super.transformBone(bone);
        if (bone instanceof PalMoreBendHolder bend) {
            if (bend.palMore$hasBendVectorOverride()) {
                bend.palMore$setBend(
                        bend.palMore$getBendX(),
                        -bend.palMore$getBendY(),
                        -bend.palMore$getBendZ()
                );
            }
            if (bend.palMore$hasBendTransformOverride()) {
                bend.palMore$setBendTransform(
                        -bend.palMore$getBendPositionX(),
                        bend.palMore$getBendPositionY(),
                        bend.palMore$getBendPositionZ(),
                        bend.palMore$getBendScaleX(),
                        bend.palMore$getBendScaleY(),
                        bend.palMore$getBendScaleZ()
                );
            }
            if (bend.palMore$hasBendPivotOverride()) {
                bend.palMore$setBendPivot(
                        -bend.palMore$getBendPivotX(),
                        bend.palMore$getBendPivotY(),
                        bend.palMore$getBendPivotZ()
                );
            }
        }
    }
}
