package com.kltyton.playeranimationlibrarymorerotation.client.blend;

import com.kltyton.playeranimationlibrarymorerotation.api.pose.QuaternionTransform;
import com.kltyton.playeranimationlibrarymorerotation.compat.PalMoreBendHolder;
import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.AnimationController;
import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractModifier;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Built-in PALMore fade-in, fade-out, and interruption pose-blending modifier.
 * Uses shortest-path quaternion SLERP (P10) and coordinated 3-axis bend/transform/pivot blending (P04).
 */
public final class PalMorePoseBlendModifier extends AbstractModifier {
    private final @Nullable Animation clip;
    private final float fadeInTicks;
    private final float fadeOutTicks;
    private final boolean quaternionBlend;
    private final Map<String, PlayerAnimBone> outgoing;
    private final Map<String, PlayerAnimBone> shown = new ConcurrentHashMap<>();

    private float elapsedTicks;
    private boolean manualFadeOut;
    private float manualFadeOutDuration;
    private float manualFadeOutElapsed;
    private boolean clipEverMatched;
    private boolean finished;

    public PalMorePoseBlendModifier(
            @Nullable Animation clip,
            float fadeInTicks,
            float fadeOutTicks,
            boolean quaternionBlend,
            @Nullable PalMorePoseBlendModifier previous
    ) {
        this.clip = clip;
        this.fadeInTicks = Math.max(0.0F, fadeInTicks);
        this.fadeOutTicks = Math.max(0.0F, fadeOutTicks);
        this.quaternionBlend = quaternionBlend;
        this.outgoing = previous == null ? Map.of() : Map.copyOf(previous.snapshotShown());
    }

    public static PalMorePoseBlendModifier forStopFadeOut(
            float fadeOutTicks,
            boolean quaternionBlend,
            PalMorePoseBlendModifier previous
    ) {
        PalMorePoseBlendModifier modifier = new PalMorePoseBlendModifier(
                null,
                0.0F,
                fadeOutTicks,
                quaternionBlend,
                previous
        );
        modifier.manualFadeOut = true;
        modifier.manualFadeOutDuration = Math.max(0.001F, fadeOutTicks);
        modifier.manualFadeOutElapsed = 0.0F;
        return modifier;
    }

    public boolean isFinished() {
        return this.finished;
    }

    public @Nullable Animation clip() {
        return this.clip;
    }

    public Map<String, PlayerAnimBone> snapshotShown() {
        Map<String, PlayerAnimBone> copy = new ConcurrentHashMap<>(this.shown.size());
        for (Map.Entry<String, PlayerAnimBone> entry : this.shown.entrySet()) {
            copy.put(entry.getKey(), new PlayerAnimBone(entry.getValue()));
        }
        return copy;
    }

    @Override
    public void tick(AnimationData data) {
        super.tick(data);
        if (this.manualFadeOut) {
            this.manualFadeOutElapsed += 1.0F;
            if (this.manualFadeOutElapsed >= this.manualFadeOutDuration) {
                this.finished = true;
            }
        }
    }

    @Override
    public void setupAnim(AnimationData data) {
        super.setupAnim(data);
        if (this.manualFadeOut) {
            float partial = data == null ? 0.0F : QuaternionTransform.clamp01(data.getPartialTick());
            if (this.manualFadeOutElapsed + partial >= this.manualFadeOutDuration) {
                this.finished = true;
            }
            return;
        }

        AnimationController controller = getController();
        if (controller == null) {
            return;
        }
        if (this.clip != null && controller.getCurrentAnimationInstance() == this.clip) {
            this.clipEverMatched = true;
            this.elapsedTicks = controller.getAnimationTicks();
            if (controller.hasAnimationFinished()) {
                this.finished = true;
            }
        } else if (this.clipEverMatched) {
            this.finished = true;
        }
    }

    @Override
    public void get3DTransform(PlayerAnimBone bone) {
        if (this.finished) {
            super.get3DTransform(bone);
            return;
        }

        if (this.manualFadeOut) {
            float progress = this.manualFadeOutDuration <= 1.0E-4F
                    ? 1.0F
                    : QuaternionTransform.smoothstep01(this.manualFadeOutElapsed / this.manualFadeOutDuration);
            PlayerAnimBone from = this.outgoing.get(bone.getName());
            super.get3DTransform(bone);
            if (from != null && progress < 1.0F) {
                blendBone(from, bone, progress, this.quaternionBlend);
            }
            recordShown(bone);
            return;
        }

        float into = this.fadeInTicks <= 1.0E-4F
                ? 1.0F
                : QuaternionTransform.smoothstep01(this.elapsedTicks / this.fadeInTicks);
        float out = 1.0F;
        if (this.fadeOutTicks > 1.0E-4F && this.clip != null && this.clip.length() > 0.0F) {
            float remaining = this.clip.length() - this.elapsedTicks;
            out = QuaternionTransform.smoothstep01(remaining / this.fadeOutTicks);
        }

        if (into >= 1.0F && out >= 1.0F) {
            super.get3DTransform(bone);
        } else {
            PlayerAnimBone base = this.outgoing.get(bone.getName());
            if (base == null || into >= 1.0F) {
                base = new PlayerAnimBone(bone.getName()).copyOtherBone(bone);
            }
            super.get3DTransform(bone);
            blendBone(base, bone, Math.min(into, out), this.quaternionBlend);
        }
        recordShown(bone);
    }

    private void recordShown(PlayerAnimBone bone) {
        this.shown.computeIfAbsent(bone.getName(), PlayerAnimBone::new).copyOtherBone(bone);
    }

    @SuppressWarnings("removal")
    public static void blendBone(PlayerAnimBone from, PlayerAnimBone to, float weight, boolean useQuaternion) {
        float w = QuaternionTransform.clamp01(weight);
        to.position.lerp(from.position, 1.0F - w);
        to.scale.lerp(from.scale, 1.0F - w);
        if (useQuaternion) {
            QuaternionTransform.slerpEulerZYX(from.rotation, to.rotation, w, to.rotation);
        } else {
            to.rotation.lerp(from.rotation, 1.0F - w);
        }
        to.bend = Mth.lerp(w, from.bend, to.bend);

        if (from instanceof PalMoreBendHolder a && to instanceof PalMoreBendHolder b) {
            boolean hasVector = a.palMore$hasBendVectorOverride() || b.palMore$hasBendVectorOverride();
            float ax = a.palMore$hasBendVectorOverride() ? a.palMore$getBendX() : from.bend;
            float bx = b.palMore$hasBendVectorOverride() ? b.palMore$getBendX() : to.bend;
            b.palMore$setBend(
                    Mth.lerp(w, ax, bx),
                    Mth.lerp(w, a.palMore$getBendY(), b.palMore$getBendY()),
                    Mth.lerp(w, a.palMore$getBendZ(), b.palMore$getBendZ())
            );
            b.palMore$setBendVectorOverride(hasVector);

            boolean hasTransform = a.palMore$hasBendTransformOverride() || b.palMore$hasBendTransformOverride();
            b.palMore$setBendTransform(
                    Mth.lerp(w, a.palMore$getBendPositionX(), b.palMore$getBendPositionX()),
                    Mth.lerp(w, a.palMore$getBendPositionY(), b.palMore$getBendPositionY()),
                    Mth.lerp(w, a.palMore$getBendPositionZ(), b.palMore$getBendPositionZ()),
                    Mth.lerp(w, a.palMore$getBendScaleX(), b.palMore$getBendScaleX()),
                    Mth.lerp(w, a.palMore$getBendScaleY(), b.palMore$getBendScaleY()),
                    Mth.lerp(w, a.palMore$getBendScaleZ(), b.palMore$getBendScaleZ())
            );
            b.palMore$setBendTransformOverride(hasTransform);

            boolean hasPivot = a.palMore$hasBendPivotOverride() || b.palMore$hasBendPivotOverride();
            b.palMore$setBendPivot(
                    Mth.lerp(w, a.palMore$getBendPivotX(), b.palMore$getBendPivotX()),
                    Mth.lerp(w, a.palMore$getBendPivotY(), b.palMore$getBendPivotY()),
                    Mth.lerp(w, a.palMore$getBendPivotZ(), b.palMore$getBendPivotZ())
            );
            b.palMore$setBendPivotOverride(hasPivot);
            b.palMore$setChannelMask(a.palMore$getChannelMask() | b.palMore$getChannelMask());
        }
    }
}
