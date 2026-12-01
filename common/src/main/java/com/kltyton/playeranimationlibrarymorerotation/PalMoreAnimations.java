package com.kltyton.playeranimationlibrarymorerotation;

import com.kltyton.playeranimationlibrarymorerotation.network.payload.PlayerAnimationPayload;
import com.kltyton.playeranimationlibrarymorerotation.platform.Services;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Objects;

/**
 * Common-side API for broadcasting PlayerAnimationLibrary animations for a player,
 * including built-in fade-in/fade-out transitions, left/right mirroring, and first-person flags.
 */
public final class PalMoreAnimations {
    private static final Identifier EMPTY_ANIMATION = Playeranimationlibrarymorerotation.id("empty");

    private PalMoreAnimations() {
    }

    /**
     * Plays an already loaded PAL animation on the given player for all same-dimension viewers
     * that understand this library's payload.
     */
    public static void play(ServerPlayer animatedPlayer, Identifier animationId) {
        send(animatedPlayer, animationId, false, PalMoreAnimationController.DEFAULT, PalMorePlayOptions.DEFAULT);
    }

    public static void play(ServerPlayer animatedPlayer, Identifier animationId, PalMorePlayOptions options) {
        send(animatedPlayer, animationId, false, PalMoreAnimationController.DEFAULT, options);
    }

    public static void play(
            ServerPlayer animatedPlayer,
            Identifier animationId,
            float fadeInTicks,
            float fadeOutTicks,
            boolean mirrored
    ) {
        send(
                animatedPlayer,
                animationId,
                false,
                PalMoreAnimationController.DEFAULT,
                PalMorePlayOptions.of(fadeInTicks, fadeOutTicks, mirrored)
        );
    }

    /**
     * Plays an animation with a named client-side PalMore playback controller.
     */
    public static PalMoreAnimationController play(
            ServerPlayer animatedPlayer,
            Identifier animationId,
            PalMoreAnimationController controller
    ) {
        send(animatedPlayer, animationId, false, controller, PalMorePlayOptions.DEFAULT);
        return controller;
    }

    public static PalMoreAnimationController play(
            ServerPlayer animatedPlayer,
            Identifier animationId,
            PalMoreAnimationController controller,
            PalMorePlayOptions options
    ) {
        send(animatedPlayer, animationId, false, controller, options);
        return controller;
    }

    public static PalMoreAnimationController play(
            ServerPlayer animatedPlayer,
            Identifier animationId,
            PalMoreAnimationController controller,
            float fadeInTicks,
            float fadeOutTicks,
            boolean mirrored
    ) {
        return play(animatedPlayer, animationId, controller, PalMorePlayOptions.of(fadeInTicks, fadeOutTicks, mirrored));
    }

    public static PalMoreAnimationController play(
            ServerPlayer animatedPlayer,
            Identifier animationId,
            Identifier controllerId
    ) {
        return play(animatedPlayer, animationId, PalMoreAnimationController.create(controllerId), PalMorePlayOptions.DEFAULT);
    }

    public static PalMoreAnimationController play(
            ServerPlayer animatedPlayer,
            Identifier animationId,
            Identifier controllerId,
            PalMorePlayOptions options
    ) {
        return play(animatedPlayer, animationId, PalMoreAnimationController.create(controllerId), options);
    }

    public static PalMoreAnimationController play(
            ServerPlayer animatedPlayer,
            Identifier animationId,
            Identifier controllerId,
            float fadeInTicks,
            float fadeOutTicks,
            boolean mirrored
    ) {
        return play(
                animatedPlayer,
                animationId,
                PalMoreAnimationController.create(controllerId),
                PalMorePlayOptions.of(fadeInTicks, fadeOutTicks, mirrored)
        );
    }

    /**
     * Stops the currently triggered PAL animation on the given player immediately.
     */
    public static void stop(ServerPlayer animatedPlayer) {
        send(animatedPlayer, EMPTY_ANIMATION, true, PalMoreAnimationController.DEFAULT, PalMorePlayOptions.DEFAULT);
    }

    /**
     * Stops the currently triggered PAL animation on the given player with a smooth fade-out.
     */
    public static void stop(ServerPlayer animatedPlayer, float fadeOutTicks) {
        send(
                animatedPlayer,
                EMPTY_ANIMATION,
                true,
                PalMoreAnimationController.DEFAULT,
                PalMorePlayOptions.of(0.0F, fadeOutTicks, false)
        );
    }

    public static void send(ServerPlayer animatedPlayer, Identifier animationId, boolean stop) {
        send(animatedPlayer, animationId, stop, PalMoreAnimationController.DEFAULT, PalMorePlayOptions.DEFAULT);
    }

    public static void send(
            ServerPlayer animatedPlayer,
            Identifier animationId,
            boolean stop,
            PalMoreAnimationController controller
    ) {
        send(animatedPlayer, animationId, stop, controller, PalMorePlayOptions.DEFAULT);
    }

    public static void send(
            ServerPlayer animatedPlayer,
            Identifier animationId,
            boolean stop,
            PalMoreAnimationController controller,
            PalMorePlayOptions options
    ) {
        Objects.requireNonNull(animatedPlayer, "animatedPlayer");
        Objects.requireNonNull(animationId, "animationId");
        Objects.requireNonNull(controller, "controller");
        PalMorePlayOptions resolved = options == null ? PalMorePlayOptions.DEFAULT : options;

        MinecraftServer server = animatedPlayer.level().getServer();
        if (server == null) {
            return;
        }

        PlayerAnimationPayload payload = new PlayerAnimationPayload(
                animatedPlayer.getId(),
                animationId,
                stop,
                controller.id(),
                resolved.fadeInTicks(),
                resolved.fadeOutTicks(),
                resolved.mirrored(),
                resolved.encodeFirstPersonMask(),
                resolved.quaternionBlend()
        );
        for (ServerPlayer viewer : server.getPlayerList().getPlayers()) {
            if (viewer.level() == animatedPlayer.level()) {
                Services.PLATFORM.sendPlayerAnimation(viewer, payload);
            }
        }
    }
}
