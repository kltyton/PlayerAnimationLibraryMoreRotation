package com.kltyton.playeranimationlibrarymorerotation.mixin;

import com.kltyton.playeranimationlibrarymorerotation.client.compat.PalMoreBendyCuboids;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.kosmx.bendylib.impl.BendableCuboid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tracks whether the currently rendering bendy-lib BendableCuboid has an inverted winding
 * (negative bend.scale determinant) so {@link BendyCuboidQuadNormalMixin} flips face normals
 * accurately during quad emission (P13).
 */
@Mixin(value = BendableCuboid.class, remap = false)
public class BendyCuboidRenderMixin {
    @Inject(method = "render", at = @At("HEAD"), remap = false)
    private void palMore$enterBendyRender(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float red,
            float green,
            float blue,
            float alpha,
            int packedLight,
            int packedOverlay,
            CallbackInfo ci
    ) {
        PalMoreBendyCuboids.enterCuboidRender((BendableCuboid) (Object) this);
    }

    @Inject(method = "render", at = @At("RETURN"), remap = false)
    private void palMore$exitBendyRender(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float red,
            float green,
            float blue,
            float alpha,
            int packedLight,
            int packedOverlay,
            CallbackInfo ci
    ) {
        PalMoreBendyCuboids.exitCuboidRender();
    }
}
