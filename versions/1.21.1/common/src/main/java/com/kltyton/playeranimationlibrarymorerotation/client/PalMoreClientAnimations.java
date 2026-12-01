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
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client-side API for directly operating PAL's default player animation controller
 * with built-in fade-in/fade-out transitions and left/right mirroring.
 */
public final class PalMoreClientAnimations {
    private static final Map<ResourceLocation, PalMoreAnimationController> CONTROLLERS = new ConcurrentHashMap<>();

    static {
        registerController(PalMoreAnimationController.DEFAULT);
    }

    private PalMoreClientAnimations() {
    }

    public static void initClientServices() {
        PlayerPoseCache.install();
        PalMoreEquipmentSync.installArmorCompat();
    }

    public static PalMoreAnimationController registerController(PalMoreAnimationController controller) {
        Objects.requireNonNull(controller, "controller");
        CONTROLLERS.put(controller.id(), controller);
        return controller;
    }

    public static PalMoreAnimationController getRegisteredController(ResourceLocation controllerId) {
        Objects.requireNonNull(controllerId, "controllerId");
        return CONTROLLERS.getOrDefault(controllerId, PalMoreAnimationController.DEFAULT);
    }

    public static boolean playLocal(AbstractClientPlayer avatar, ResourceLocation animationId) {
        return playLocal(avatar, animationId, PalMorePlayOptions.DEFAULT);
    }

    public static boolean playLocal(
            AbstractClientPlayer avatar,
            ResourceLocation animationId,
            float fadeInTicks,
            float fadeOutTicks,
            boolean mirrored
    ) {
        return playLocal(avatar, animationId, PalMorePlayOptions.of(fadeInTicks, fadeOutTicks, mirrored));
    }

    public static boolean playLocal(
            AbstractClientPlayer avatar,
            ResourceLocation animationId,
            PalMorePlayOptions options
    ) {
        return playLocalInternal(avatar, animationId, options, PalMoreAnimationController.DEFAULT);
    }

    public static boolean playLocal(AbstractClientPlayer avatar, ResourceLocation animationId, PalMoreFirstPersonOptions firstPersonOptions) {
        return playLocalInternal(
                avatar,
                animationId,
                PalMorePlayOptions.of(0.0F, 0.0F, false, firstPersonOptions),
                PalMoreAnimationController.DEFAULT
        );
    }

    public static PalMoreAnimationController playLocal(
            AbstractClientPlayer avatar,
            ResourceLocation animationId,
            PalMoreAnimationController controller
    ) {
        playLocalInternal(avatar, animationId, PalMorePlayOptions.DEFAULT, controller);
        return controller;
    }

    public static PalMoreAnimationController playLocal(
            AbstractClientPlayer avatar,
            ResourceLocation animationId,
            PalMoreAnimationController controller,
            PalMorePlayOptions options
    ) {
        playLocalInternal(avatar, animationId, options, controller);
        return controller;
    }

    public static PalMoreAnimationController playLocal(AbstractClientPlayer avatar, ResourceLocation animationId, ResourceLocation controllerId) {
        PalMoreAnimationController controller = getRegisteredController(controllerId);
        playLocalInternal(avatar, animationId, PalMorePlayOptions.DEFAULT, controller);
        return controller;
    }

    public static PalMoreAnimationController playLocal(
            AbstractClientPlayer avatar,
            ResourceLocation animationId,
            ResourceLocation controllerId,
            PalMorePlayOptions options
    ) {
        PalMoreAnimationController controller = getRegisteredController(controllerId);
        playLocalInternal(avatar, animationId, options, controller);
        return controller;
    }

    public static PalMoreAnimationController playLocal(
            AbstractClientPlayer avatar,
            ResourceLocation animationId,
            PalMoreFirstPersonOptions firstPersonOptions,
            PalMoreAnimationController controller
    ) {
        playLocalInternal(
                avatar,
                animationId,
                PalMorePlayOptions.of(0.0F, 0.0F, false, firstPersonOptions),
                controller
        );
        return controller;
    }

    private static boolean playLocalInternal(
            AbstractClientPlayer avatar,
            ResourceLocation animationId,
            @Nullable PalMorePlayOptions options,
            PalMoreAnimationController playbackController
    ) {
        Objects.requireNonNull(avatar, "avatar");
        Objects.requireNonNull(animationId, "animationId");
        Objects.requireNonNull(playbackController, "playbackController");
        PalMorePlayOptions resolved = options == null ? PalMorePlayOptions.DEFAULT : options;

        PlayerAnimationController controller = getController(avatar);
        if (controller == null) {
            return false;
        }

        Animation clip = PlayerAnimResources.getAnimation(animationId);
        applyPlaybackController(controller, playbackController);
        applyFirstPersonOptions(controller, resolved.firstPersonOptions());
        PalMorePlaybackTracker.attach(avatar, controller, clip, resolved);
        return controller.triggerAnimation(animationId);
    }

    public static boolean stopLocal(AbstractClientPlayer avatar) {
        return stopLocal(avatar, 0.0F);
    }

    public static boolean stopLocal(AbstractClientPlayer avatar, float fadeOutTicks) {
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

    public static boolean isMirrored(@Nullable AbstractClientPlayer avatar) {
        return PalMorePlaybackTracker.isMirrored(avatar);
    }

    public static @Nullable PlayerAnimationController getController(AbstractClientPlayer avatar) {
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
                    controller.getPlayer(),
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
                    controller.getPlayer(),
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
                    controller.getPlayer(),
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
