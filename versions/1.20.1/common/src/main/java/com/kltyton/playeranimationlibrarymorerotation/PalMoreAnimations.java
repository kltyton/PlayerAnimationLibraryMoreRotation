package com.kltyton.playeranimationlibrarymorerotation;

import com.kltyton.playeranimationlibrarymorerotation.network.payload.PlayerAnimationPayload;
import com.kltyton.playeranimationlibrarymorerotation.platform.Services;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Objects;

/**
 * Common-side API for broadcasting player animations for a player on Minecraft 1.20.1.
 */
public final class PalMoreAnimations {
    private static final ResourceLocation EMPTY_ANIMATION = Playeranimationlibrarymorerotation.id("empty");

    private PalMoreAnimations() {
    }

    public static void play(ServerPlayer animatedPlayer, ResourceLocation animationId) {
        send(animatedPlayer, animationId, false, PalMoreAnimationController.DEFAULT, PalMorePlayOptions.DEFAULT);
    }

    public static void play(
            ServerPlayer animatedPlayer,
            ResourceLocation animationId,
            float fadeInTicks,
            float fadeOutTicks,
            boolean mirrored
    ) {
        send(animatedPlayer, animationId, false, PalMoreAnimationController.DEFAULT,
                PalMorePlayOptions.of(fadeInTicks, fadeOutTicks, mirrored));
    }

    public static void play(
            ServerPlayer animatedPlayer,
            ResourceLocation animationId,
            PalMorePlayOptions options
    ) {
        send(animatedPlayer, animationId, false, PalMoreAnimationController.DEFAULT, options);
    }

    public static PalMoreAnimationController play(
            ServerPlayer animatedPlayer,
            ResourceLocation animationId,
            PalMoreAnimationController controller
    ) {
        send(animatedPlayer, animationId, false, controller, PalMorePlayOptions.DEFAULT);
        return controller;
    }

    public static PalMoreAnimationController play(
            ServerPlayer animatedPlayer,
            ResourceLocation animationId,
            PalMoreAnimationController controller,
            PalMorePlayOptions options
    ) {
        send(animatedPlayer, animationId, false, controller, options);
        return controller;
    }

    public static PalMoreAnimationController play(
            ServerPlayer animatedPlayer,
            ResourceLocation animationId,
            PalMoreAnimationController controller,
            float fadeInTicks,
            float fadeOutTicks,
            boolean mirrored
    ) {
        send(animatedPlayer, animationId, false, controller, PalMorePlayOptions.of(fadeInTicks, fadeOutTicks, mirrored));
        return controller;
    }

    public static PalMoreAnimationController play(
            ServerPlayer animatedPlayer,
            ResourceLocation animationId,
            ResourceLocation controllerId
    ) {
        return play(animatedPlayer, animationId, PalMoreAnimationController.create(controllerId), PalMorePlayOptions.DEFAULT);
    }

    public static PalMoreAnimationController play(
            ServerPlayer animatedPlayer,
            ResourceLocation animationId,
            ResourceLocation controllerId,
            PalMorePlayOptions options
    ) {
        return play(animatedPlayer, animationId, PalMoreAnimationController.create(controllerId), options);
    }

    public static void stop(ServerPlayer animatedPlayer) {
        send(animatedPlayer, EMPTY_ANIMATION, true, PalMoreAnimationController.DEFAULT, PalMorePlayOptions.DEFAULT);
    }

    public static void stop(ServerPlayer animatedPlayer, float fadeOutTicks) {
        send(animatedPlayer, EMPTY_ANIMATION, true, PalMoreAnimationController.DEFAULT,
                PalMorePlayOptions.of(0.0F, fadeOutTicks, false));
    }

    public static void send(ServerPlayer animatedPlayer, ResourceLocation animationId, boolean stop) {
        send(animatedPlayer, animationId, stop, PalMoreAnimationController.DEFAULT, PalMorePlayOptions.DEFAULT);
    }

    public static void send(
            ServerPlayer animatedPlayer,
            ResourceLocation animationId,
            boolean stop,
            PalMoreAnimationController controller
    ) {
        send(animatedPlayer, animationId, stop, controller, PalMorePlayOptions.DEFAULT);
    }

    public static void send(
            ServerPlayer animatedPlayer,
            ResourceLocation animationId,
            boolean stop,
            PalMoreAnimationController controller,
            PalMorePlayOptions options
    ) {
        Objects.requireNonNull(animatedPlayer, "animatedPlayer");
        Objects.requireNonNull(animationId, "animationId");
        Objects.requireNonNull(controller, "controller");
        PalMorePlayOptions resolvedOptions = options == null ? PalMorePlayOptions.DEFAULT : options;

        MinecraftServer server = animatedPlayer.level().getServer();
        if (server == null) {
            return;
        }

        PlayerAnimationPayload payload = new PlayerAnimationPayload(
                animatedPlayer.getId(),
                animationId,
                stop,
                controller.id(),
                resolvedOptions.fadeInTicks(),
                resolvedOptions.fadeOutTicks(),
                resolvedOptions.mirrored(),
                resolvedOptions.encodeFirstPersonMask(),
                resolvedOptions.quaternionBlend()
        );
        for (ServerPlayer viewer : server.getPlayerList().getPlayers()) {
            if (viewer.level() == animatedPlayer.level()) {
                Services.PLATFORM.sendPlayerAnimation(viewer, payload);
            }
        }
    }
}
