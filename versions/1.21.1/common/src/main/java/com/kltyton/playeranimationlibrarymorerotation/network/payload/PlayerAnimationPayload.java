package com.kltyton.playeranimationlibrarymorerotation.network.payload;

import com.kltyton.playeranimationlibrarymorerotation.PalMoreAnimationController;
import com.kltyton.playeranimationlibrarymorerotation.PalMorePlayOptions;
import com.kltyton.playeranimationlibrarymorerotation.Playeranimationlibrarymorerotation;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Clientbound PAL playback instruction for one player entity in the current dimension.
 */
public record PlayerAnimationPayload(
        int avatarEntityId,
        ResourceLocation animationId,
        boolean stop,
        ResourceLocation controllerId,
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

    public PlayerAnimationPayload(int avatarEntityId, ResourceLocation animationId, boolean stop) {
        this(avatarEntityId, animationId, stop, PalMoreAnimationController.DEFAULT_ID, 0.0F, 0.0F, false, (byte) 0, true);
    }

    public PlayerAnimationPayload(int avatarEntityId, ResourceLocation animationId, boolean stop, ResourceLocation controllerId) {
        this(avatarEntityId, animationId, stop, controllerId, 0.0F, 0.0F, false, (byte) 0, true);
    }

    public PlayerAnimationPayload(
            int avatarEntityId,
            ResourceLocation animationId,
            boolean stop,
            ResourceLocation controllerId,
            float fadeInTicks,
            float fadeOutTicks,
            boolean mirrored,
            byte firstPersonMask
    ) {
        this(avatarEntityId, animationId, stop, controllerId, fadeInTicks, fadeOutTicks, mirrored, firstPersonMask, true);
    }

    public PalMorePlayOptions toPlayOptions() {
        return new PalMorePlayOptions(
                this.fadeInTicks,
                this.fadeOutTicks,
                this.mirrored,
                PalMorePlayOptions.decodeFirstPersonMask(this.firstPersonMask),
                this.quaternionBlend
        );
    }

    private static void encode(RegistryFriendlyByteBuf buf, PlayerAnimationPayload payload) {
        buf.writeVarInt(payload.avatarEntityId);
        buf.writeResourceLocation(payload.animationId);
        buf.writeBoolean(payload.stop);
        buf.writeResourceLocation(payload.controllerId);
        buf.writeFloat(payload.fadeInTicks);
        buf.writeFloat(payload.fadeOutTicks);
        buf.writeBoolean(payload.mirrored);
        buf.writeByte(payload.firstPersonMask);
        buf.writeBoolean(payload.quaternionBlend);
    }

    private static PlayerAnimationPayload decode(RegistryFriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        ResourceLocation animationId = buf.readResourceLocation();
        boolean stop = buf.readBoolean();
        ResourceLocation controllerId = buf.readResourceLocation();
        float fadeInTicks = buf.readFloat();
        float fadeOutTicks = buf.readFloat();
        boolean mirrored = buf.readBoolean();
        byte firstPersonMask = buf.readByte();
        boolean quaternionBlend = buf.readBoolean();
        return new PlayerAnimationPayload(
                entityId,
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
