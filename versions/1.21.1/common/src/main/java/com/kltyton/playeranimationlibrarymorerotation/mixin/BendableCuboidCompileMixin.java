package com.kltyton.playeranimationlibrarymorerotation.mixin;

import com.kltyton.playeranimationlibrarymorerotation.client.compat.PalMoreBendableCuboids;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.zigythebird.bendable_cuboids.impl.BendableCuboid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tracks whether the currently compiling BendableCuboid has an inverted winding
 * (negative bend.scale determinant) via {@link PalMoreBendableCuboids} so
 * {@link BendableCuboidNormalMixin} flips face normals accurately during quad emission (P13).
 */
@Mixin(BendableCuboid.class)
public class BendableCuboidCompileMixin {
    @Inject(method = "compile", at = @At("HEAD"))
    private void palMore$enterCuboidCompile(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            int packedLight,
            int packedOverlay,
            int color,
            CallbackInfo ci
    ) {
        PalMoreBendableCuboids.enterCuboidCompile((BendableCuboid) (Object) this);
    }

    @Inject(method = "compile", at = @At("RETURN"))
    private void palMore$exitCuboidCompile(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            int packedLight,
            int packedOverlay,
            int color,
            CallbackInfo ci
    ) {
        PalMoreBendableCuboids.exitCuboidCompile();
    }
}
