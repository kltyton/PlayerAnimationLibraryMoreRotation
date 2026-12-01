package com.kltyton.playeranimationlibrarymorerotation.network.payload;

import com.kltyton.playeranimationlibrarymorerotation.PalMoreAnimationController;
import com.kltyton.playeranimationlibrarymorerotation.PalMorePlayOptions;
import com.kltyton.playeranimationlibrarymorerotation.Playeranimationlibrarymorerotation;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/**
 * Clientbound player animation playback instruction for one player entity in the current dimension.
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
) {
    public static final ResourceLocation ID = Playeranimationlibrarymorerotation.id("player_animation");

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

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(this.avatarEntityId);
        buf.writeResourceLocation(this.animationId);
        buf.writeBoolean(this.stop);
        buf.writeResourceLocation(this.controllerId);
        buf.writeFloat(this.fadeInTicks);
        buf.writeFloat(this.fadeOutTicks);
        buf.writeBoolean(this.mirrored);
        buf.writeByte(this.firstPersonMask);
        buf.writeBoolean(this.quaternionBlend);
    }

    public static PlayerAnimationPayload decode(FriendlyByteBuf buf) {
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
}
