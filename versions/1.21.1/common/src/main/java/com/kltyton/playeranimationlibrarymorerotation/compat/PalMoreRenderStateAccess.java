package com.kltyton.playeranimationlibrarymorerotation.compat;

import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseSnapshot;
import org.jetbrains.annotations.Nullable;

/**
 * Internal accessor mixed into Minecraft's AvatarRenderState so extracted immutable poses
 * travel cleanly from extraction to drawing passes (P01 / C01 / C02).
 */
public interface PalMoreRenderStateAccess {
    @Nullable PlayerPoseSnapshot palMore$getPoseSnapshot();

    void palMore$setPoseSnapshot(@Nullable PlayerPoseSnapshot snapshot);
}
