package com.kltyton.playeranimationlibrarymorerotation.client;

import com.kltyton.playeranimationlibrarymorerotation.PalMoreAnimationController;
import com.kltyton.playeranimationlibrarymorerotation.PalMoreFirstPersonOptions;
import com.kltyton.playeranimationlibrarymorerotation.PalMorePlayOptions;
import com.kltyton.playeranimationlibrarymorerotation.client.blend.PalMorePlaybackTracker;
import com.kltyton.playeranimationlibrarymorerotation.client.compat.PalMoreEquipmentSync;
import com.kltyton.playeranimationlibrarymorerotation.client.pose.PlayerPoseCache;
import com.zigythebird.playeranim.PlayerAnimLibMod;
import com.zigythebird.playeranim.animation.PlayerAnimResources;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.layered.IAnimation;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonConfiguration;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import com.zigythebird.playeranimcore.event.EventResult;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client-side API for directly operating PAL's default player animation controller
 * with built-in fade-in/fade-out transitions, left/right mirroring, and first-person options.
 */
public final class PalMoreClientAnimations {
    private static final Map<Identifier, PalMoreAnimationController> CONTROLLERS = new ConcurrentHashMap<>();

    static {
        registerController(PalMoreAnimationController.DEFAULT);
        initClientServices();
    }

    private PalMoreClientAnimations() {
    }

    /** Registers client-side pose cache and armor compat delegates into common zero-dep APIs. */
    public static void initClientServices() {
        PlayerPoseCache.install();
        PalMoreEquipmentSync.installArmorCompat();
    }

    public static PalMoreAnimationController registerController(PalMoreAnimationController controller) {
        Objects.requireNonNull(controller, "controller");
        CONTROLLERS.put(controller.id(), controller);
        return controller;
    }

    public static PalMoreAnimationController getRegisteredController(Identifier controllerId) {
        Objects.requireNonNull(controllerId, "controllerId");
        return CONTROLLERS.getOrDefault(controllerId, PalMoreAnimationController.DEFAULT);
    }

    public static boolean playLocal(Avatar avatar, Identifier animationId) {
        return playLocal(avatar, animationId, PalMorePlayOptions.DEFAULT);
    }

    public static boolean playLocal(Avatar avatar, Identifier animationId, PalMoreFirstPersonOptions firstPersonOptions) {
        PalMorePlayOptions options = new PalMorePlayOptions(
                0.0F,
                0.0F,
                false,
                firstPersonOptions == null ? PalMoreFirstPersonOptions.DISABLED : firstPersonOptions,
                true
        );
        return playLocalInternal(avatar, animationId, options, PalMoreAnimationController.DEFAULT);
    }

    public static boolean playLocal(Avatar avatar, Identifier animationId, PalMorePlayOptions options) {
        return playLocalInternal(avatar, animationId, options, PalMoreAnimationController.DEFAULT);
    }

    public static boolean playLocal(
            Avatar avatar,
            Identifier animationId,
            float fadeInTicks,
            float fadeOutTicks,
            boolean mirrored
    ) {
        return playLocalInternal(
                avatar,
                animationId,
                PalMorePlayOptions.of(fadeInTicks, fadeOutTicks, mirrored),
                PalMoreAnimationController.DEFAULT
        );
    }

    public static PalMoreAnimationController playLocal(
            Avatar avatar,
            Identifier animationId,
            PalMoreAnimationController controller
    ) {
        playLocalInternal(avatar, animationId, PalMorePlayOptions.DEFAULT, controller);
        return controller;
    }

    public static PalMoreAnimationController playLocal(
            Avatar avatar,
            Identifier animationId,
            PalMoreAnimationController controller,
            PalMorePlayOptions options
    ) {
        playLocalInternal(avatar, animationId, options, controller);
        return controller;
    }

    public static PalMoreAnimationController playLocal(
            Avatar avatar,
            Identifier animationId,
            PalMoreAnimationController controller,
            float fadeInTicks,
            float fadeOutTicks,
            boolean mirrored
    ) {
        return playLocal(avatar, animationId, controller, PalMorePlayOptions.of(fadeInTicks, fadeOutTicks, mirrored));
    }

    public static PalMoreAnimationController playLocal(Avatar avatar, Identifier animationId, Identifier controllerId) {
        PalMoreAnimationController controller = getRegisteredController(controllerId);
        playLocalInternal(avatar, animationId, PalMorePlayOptions.DEFAULT, controller);
        return controller;
    }

    public static PalMoreAnimationController playLocal(
            Avatar avatar,
            Identifier animationId,
            Identifier controllerId,
            PalMorePlayOptions options
    ) {
        PalMoreAnimationController controller = getRegisteredController(controllerId);
        playLocalInternal(avatar, animationId, options, controller);
        return controller;
    }

    public static PalMoreAnimationController playLocal(
            Avatar avatar,
            Identifier animationId,
            PalMoreFirstPersonOptions firstPersonOptions,
            PalMoreAnimationController controller
    ) {
        PalMorePlayOptions options = new PalMorePlayOptions(
                0.0F,
                0.0F,
                false,
                firstPersonOptions == null ? PalMoreFirstPersonOptions.DISABLED : firstPersonOptions,
                true
        );
        playLocalInternal(avatar, animationId, options, controller);
        return controller;
    }

    public static boolean isMirrored(@Nullable Avatar avatar) {
        return PalMorePlaybackTracker.isMirrored(avatar);
    }

    private static boolean playLocalInternal(
            Avatar avatar,
            Identifier animationId,
            @Nullable PalMorePlayOptions options,
            PalMoreAnimationController playbackController
    ) {
        Objects.requireNonNull(avatar, "avatar");
        Objects.requireNonNull(animationId, "animationId");
        Objects.requireNonNull(playbackController, "playbackController");

        PlayerAnimationController controller = getController(avatar);
        if (controller == null) {
            return false;
        }

        PalMorePlayOptions resolved = options == null ? PalMorePlayOptions.DEFAULT : options;
        Animation clip = PlayerAnimResources.getAnimation(animationId);

        applyPlaybackController(controller, playbackController);
        applyFirstPersonOptions(controller, resolved.firstPersonOptions());
        boolean triggered = controller.triggerAnimation(animationId);
        if (triggered) {
            PalMorePlaybackTracker.attach(avatar, controller, clip, resolved);
        }
        return triggered;
    }

    public static boolean stopLocal(Avatar avatar) {
        return stopLocal(avatar, 0.0F);
    }

    public static boolean stopLocal(Avatar avatar, float fadeOutTicks) {
        Objects.requireNonNull(avatar, "avatar");

        PlayerAnimationController controller = getController(avatar);
        if (controller == null) {
            return false;
        }

        PalMorePlaybackTracker.stop(avatar, controller, fadeOutTicks);
        controller.setFirstPersonMode(FirstPersonMode.NONE);
        boolean stoppedTriggeredAnimation = controller.stopTriggeredAnimation();
        controller.stop();
        return stoppedTriggeredAnimation;
    }

    public static @Nullable PlayerAnimationController getController(Avatar avatar) {
        IAnimation animationLayer = PlayerAnimationAccess.getPlayerAnimationLayer(
                avatar,
                PlayerAnimLibMod.ANIMATION_LAYER_ID
        );
        return animationLayer instanceof PlayerAnimationController controller ? controller : null;
    }

    private static void applyPlaybackController(
            PlayerAnimationController controller,
            PalMoreAnimationController playbackController
    ) {
        controller.setCustomInstructionKeyframeHandler((animationTick, animationController, keyframeData, animationData) -> {
            PalMoreAnimationController.CustomInstructionKeyframeHandler handler =
                    playbackController.customInstructionKeyframeHandler();
            if (handler == null) {
                return EventResult.PASS;
            }

            return normalizeResult(handler.handle(new PalMoreAnimationController.CustomInstructionKeyframeContext(
                    animationTick,
                    controller.getAvatar(),
                    animationController,
                    keyframeData,
                    animationData
            )));
        });
        controller.setParticleKeyframeHandler((animationTick, animationController, keyframeData, animationData) -> {
            PalMoreAnimationController.ParticleKeyframeHandler handler = playbackController.particleKeyframeHandler();
            if (handler == null) {
                return EventResult.PASS;
            }

            return normalizeResult(handler.handle(new PalMoreAnimationController.ParticleKeyframeContext(
                    animationTick,
                    controller.getAvatar(),
                    animationController,
                    keyframeData,
                    animationData
            )));
        });
        controller.setSoundKeyframeHandler((animationTick, animationController, keyframeData, animationData) -> {
            PalMoreAnimationController.SoundKeyframeHandler handler = playbackController.soundKeyframeHandler();
            if (handler == null) {
                return EventResult.PASS;
            }

            return normalizeResult(handler.handle(new PalMoreAnimationController.SoundKeyframeContext(
                    animationTick,
                    controller.getAvatar(),
                    animationController,
                    keyframeData,
                    animationData
            )));
        });
    }

    private static EventResult normalizeResult(@Nullable EventResult result) {
        return result == null ? EventResult.PASS : result;
    }

    private static void applyFirstPersonOptions(
            PlayerAnimationController controller,
            @Nullable PalMoreFirstPersonOptions options
    ) {
        if (options == null || !options.enabled()) {
            controller.setFirstPersonMode(FirstPersonMode.NONE);
            return;
        }

        controller.setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL);
        controller.setFirstPersonConfiguration(
                new FirstPersonConfiguration()
                        .setShowArmor(options.showArmor())
                        .setShowRightArm(options.showRightArm())
                        .setShowLeftArm(options.showLeftArm())
                        .setShowRightItem(options.showRightItem())
                        .setShowLeftItem(options.showLeftItem())
        );
    }
}
