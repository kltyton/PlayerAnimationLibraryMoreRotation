package com.kltyton.playeranimationlibrarymorerotation.mixin;

import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseSnapshot;
import com.kltyton.playeranimationlibrarymorerotation.compat.PalMoreRenderStateAccess;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Attaches an immutable {@link PlayerPoseSnapshot} directly onto Minecraft's AvatarRenderState
 * so rendering passes stay decoupled from live mutable entity/animation state (P01 / P02 / C01 / C02).
 */
@Mixin(AvatarRenderState.class)
public class AvatarRenderStatePoseMixin implements PalMoreRenderStateAccess {
    @Unique
    private @Nullable PlayerPoseSnapshot palMore$poseSnapshot;

    @Override
    public @Nullable PlayerPoseSnapshot palMore$getPoseSnapshot() {
        return this.palMore$poseSnapshot;
    }

    @Override
    public void palMore$setPoseSnapshot(@Nullable PlayerPoseSnapshot snapshot) {
        this.palMore$poseSnapshot = snapshot;
    }
}
