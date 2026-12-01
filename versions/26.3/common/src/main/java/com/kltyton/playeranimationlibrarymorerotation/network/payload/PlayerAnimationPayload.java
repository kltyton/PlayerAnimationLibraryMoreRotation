package com.kltyton.playeranimationlibrarymorerotation.network.payload;

import com.kltyton.playeranimationlibrarymorerotation.PalMoreAnimationController;
import com.kltyton.playeranimationlibrarymorerotation.PalMorePlayOptions;
import com.kltyton.playeranimationlibrarymorerotation.Playeranimationlibrarymorerotation;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Clientbound PAL playback instruction for one player entity in the current dimension,
 * carrying fade-in/fade-out transition lengths, left/right mirroring, first-person flags,
 * and quaternion blend mode.
 */
public record PlayerAnimationPayload(
        int avatarEntityId,
        Identifier animationId,
        boolean stop,
        Identifier controllerId,
        float fadeInTicks,
        float fadeOutTicks,
        boolean mirrored,
        byte firstPersonMask,
        boolean quaternionBlend
) implements CustomPacketPayload {
    public static final Type<PlayerAnimationPayload> ID =
            new Type<>(Playeranimationlibrarymorerotation.id("player_animation"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlayerAnimationPayload> CODEC = StreamCodec.of(
            PlayerAnimationPayload::encode,
            PlayerAnimationPayload::decode
    );

    public PlayerAnimationPayload(int avatarEntityId, Identifier animationId, boolean stop) {
        this(avatarEntityId, animationId, stop, PalMoreAnimationController.DEFAULT_ID, 0.0F, 0.0F, false, (byte) 0, true);
    }

    public PlayerAnimationPayload(int avatarEntityId, Identifier animationId, boolean stop, Identifier controllerId) {
        this(avatarEntityId, animationId, stop, controllerId, 0.0F, 0.0F, false, (byte) 0, true);
    }

    public PlayerAnimationPayload(
            int avatarEntityId,
            Identifier animationId,
            boolean stop,
            Identifier controllerId,
            float fadeInTicks,
            float fadeOutTicks,
            boolean mirrored,
            byte firstPersonMask
    ) {
        this(avatarEntityId, animationId, stop, controllerId, fadeInTicks, fadeOutTicks, mirrored, firstPersonMask, true);
    }

    public PalMorePlayOptions playOptions() {
        return new PalMorePlayOptions(
                this.fadeInTicks,
                this.fadeOutTicks,
                this.mirrored,
                PalMorePlayOptions.decodeFirstPersonMask(this.firstPersonMask),
                this.quaternionBlend
        );
    }

    private static void encode(RegistryFriendlyByteBuf buf, PlayerAnimationPayload payload) {
        ByteBufCodecs.VAR_INT.encode(buf, payload.avatarEntityId);
        Identifier.STREAM_CODEC.encode(buf, payload.animationId);
        ByteBufCodecs.BOOL.encode(buf, payload.stop);
        Identifier.STREAM_CODEC.encode(buf, payload.controllerId);
        ByteBufCodecs.FLOAT.encode(buf, payload.fadeInTicks);
        ByteBufCodecs.FLOAT.encode(buf, payload.fadeOutTicks);
        ByteBufCodecs.BOOL.encode(buf, payload.mirrored);
        ByteBufCodecs.BYTE.encode(buf, payload.firstPersonMask);
        ByteBufCodecs.BOOL.encode(buf, payload.quaternionBlend);
    }

    private static PlayerAnimationPayload decode(RegistryFriendlyByteBuf buf) {
        int avatarEntityId = ByteBufCodecs.VAR_INT.decode(buf);
        Identifier animationId = Identifier.STREAM_CODEC.decode(buf);
        boolean stop = ByteBufCodecs.BOOL.decode(buf);
        Identifier controllerId = Identifier.STREAM_CODEC.decode(buf);
        float fadeInTicks = ByteBufCodecs.FLOAT.decode(buf);
        float fadeOutTicks = ByteBufCodecs.FLOAT.decode(buf);
        boolean mirrored = ByteBufCodecs.BOOL.decode(buf);
        byte firstPersonMask = ByteBufCodecs.BYTE.decode(buf);
        boolean quaternionBlend = ByteBufCodecs.BOOL.decode(buf);
        return new PlayerAnimationPayload(
                avatarEntityId,
                animationId,
                stop,
                controllerId,
                fadeInTicks,
                fadeOutTicks,
                mirrored,
                firstPersonMask,
                quaternionBlend
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }
}
