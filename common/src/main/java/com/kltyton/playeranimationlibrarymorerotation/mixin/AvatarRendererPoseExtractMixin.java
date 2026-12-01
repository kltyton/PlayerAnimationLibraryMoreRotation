package com.kltyton.playeranimationlibrarymorerotation.mixin;

import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseSnapshot;
import com.kltyton.playeranimationlibrarymorerotation.client.pose.PlayerPoseExtractor;
import com.kltyton.playeranimationlibrarymorerotation.compat.PalMoreRenderStateAccess;
import com.zigythebird.playeranim.accessors.IAvatarAnimationState;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Extracts and caches an immutable {@link PlayerPoseSnapshot} during AvatarRenderer.extractRenderState
 * (after PAL attaches its AvatarAnimManager) and stores it on AvatarRenderState (P01 / P02 / P14 / P20 / C01 / C02).
 */
@Mixin(value = AvatarRenderer.class, priority = 1200)
public class AvatarRendererPoseExtractMixin {
    @Inject(
            method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("RETURN")
    )
    private void palMore$extractPoseSnapshot(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
        if (!(state instanceof PalMoreRenderStateAccess access)) {
            return;
        }
        boolean firstPerson = state instanceof IAvatarAnimationState palState && palState.playerAnimLib$isFirstPersonPass();
        PlayerPoseSnapshot snapshot = PlayerPoseExtractor.extract(entity, partialTick, firstPerson);
        access.palMore$setPoseSnapshot(snapshot);
    }
}
