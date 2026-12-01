package com.kltyton.playeranimationlibrarymorerotation.client.blend;

import com.kltyton.playeranimationlibrarymorerotation.PalMorePlayOptions;
import com.kltyton.playeranimationlibrarymorerotation.api.diagnostics.PalMoreDiagnostics;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranimcore.animation.Animation;
import net.minecraft.world.entity.Avatar;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Manages the lifecycle of PALMore's built-in blend and mirror modifiers per Avatar,
 * cleaning them up cleanly on interruption, clip completion, explicit stop, or GC.
 */
public final class PalMorePlaybackTracker {
    private static final Map<Avatar, ActiveModifiers> ACTIVE = Collections.synchronizedMap(new WeakHashMap<>());

    private PalMorePlaybackTracker() {
    }

    public static void attach(
            Avatar avatar,
            PlayerAnimationController controller,
            @Nullable Animation clip,
            PalMorePlayOptions options
    ) {
        ActiveModifiers previous = ACTIVE.remove(avatar);
        PalMorePoseBlendModifier previousBlend = null;
        if (previous != null) {
            previous.detach();
            previousBlend = previous.blend();
        }

        PalMoreMirrorModifier mirror = null;
        if (options.mirrored()) {
            mirror = new PalMoreMirrorModifier(true);
            controller.addModifierLast(mirror);
        }

        PalMorePoseBlendModifier blend = null;
        if (options.hasFade() || previousBlend != null) {
            blend = new PalMorePoseBlendModifier(
                    clip,
                    options.fadeInTicks(),
                    options.fadeOutTicks(),
                    options.quaternionBlend(),
                    previousBlend
            );
            controller.addModifierBefore(blend);
        }

        if (mirror != null || blend != null) {
            ACTIVE.put(avatar, new ActiveModifiers(controller, blend, mirror));
        }
        PalMoreDiagnostics.updateActivePlaybackTrackers(ACTIVE.size());
    }

    public static void stop(Avatar avatar, PlayerAnimationController controller, float fadeOutTicks) {
        ActiveModifiers previous = ACTIVE.remove(avatar);
        PalMorePoseBlendModifier previousBlend = null;
        if (previous != null) {
            previous.detach();
            previousBlend = previous.blend();
        }

        if (fadeOutTicks > 0.0F && previousBlend != null) {
            PalMorePoseBlendModifier fadeOut = PalMorePoseBlendModifier.forStopFadeOut(fadeOutTicks, true, previousBlend);
            controller.addModifierBefore(fadeOut);
            ACTIVE.put(avatar, new ActiveModifiers(controller, fadeOut, null));
        }
        PalMoreDiagnostics.updateActivePlaybackTrackers(ACTIVE.size());
    }

    public static boolean isMirrored(@Nullable Avatar avatar) {
        if (avatar == null) {
            return false;
        }
        ActiveModifiers state = ACTIVE.get(avatar);
        if (state == null) {
            return false;
        }
        if (state.isExpired()) {
            cleanup(avatar, state);
            return false;
        }
        return state.mirror() != null && state.mirror().enabled;
    }

    public static void pruneIfFinished(@Nullable Avatar avatar) {
        if (avatar == null) {
            return;
        }
        ActiveModifiers state = ACTIVE.get(avatar);
        if (state != null && state.isExpired()) {
            cleanup(avatar, state);
        }
    }

    private static void cleanup(Avatar avatar, ActiveModifiers state) {
        if (ACTIVE.remove(avatar, state)) {
            state.detach();
            PalMoreDiagnostics.updateActivePlaybackTrackers(ACTIVE.size());
        }
    }

    private record ActiveModifiers(
            PlayerAnimationController controller,
            @Nullable PalMorePoseBlendModifier blend,
            @Nullable PalMoreMirrorModifier mirror
    ) {
        boolean isExpired() {
            if (this.blend != null && this.blend.isFinished()) {
                return true;
            }
            return !this.controller.isActive();
        }

        void detach() {
            this.controller.removeModifierIf(modifier -> modifier == this.blend || modifier == this.mirror);
        }
    }
}
