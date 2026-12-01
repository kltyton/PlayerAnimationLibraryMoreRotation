package com.kltyton.playeranimationlibrarymorerotation.mixin;

import com.bawnorton.mixinsquared.TargetHandler;
import com.kltyton.playeranimationlibrarymorerotation.client.compat.PalMoreBendableCuboids;
import com.mojang.blaze3d.vertex.PoseStack;
import com.zigythebird.bendable_cuboids.api.IMutableModel;
import com.zigythebird.playeranim.animation.AvatarAnimManager;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Clears PlayerAnimationLibraryMoreRotation's cached vector bend state whenever
 * bendable-cuboids resets first-person hand/sleeve cuboids in AvatarRenderer.renderHand,
 * preventing stale cache hits from skipping Y/Z bend re-application after camera mode switches.
 */
@Mixin(value = AvatarRenderer.class, priority = 2500)
public abstract class AvatarRendererBendClearMixin extends LivingEntityRenderer<AbstractClientPlayer, AvatarRenderState, PlayerModel> {
    public AvatarRendererBendClearMixin(EntityRendererProvider.Context context, PlayerModel model, float shadowRadius) {
        super(context, model, shadowRadius);
    }

    @TargetHandler(
            mixin = "com.zigythebird.bendable_cuboids.mixin.playeranim.AvatarRendererMixin_playerAnim",
            name = "renderHand",
            prefix = "handler"
    )
    @Inject(method = "@MixinSquared:Handler", at = @At("RETURN"), remap = false)
    private void palMore$clearHandVectorBendCache(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int packedLight,
            Identifier texture,
            ModelPart arm,
            boolean sleeve,
            CallbackInfo originalCi,
            CallbackInfo ci
    ) {
        PlayerModel model = this.getModel();
        AvatarAnimManager manager = ((IMutableModel) model).bc$getAnimation();
        if (manager == null || !manager.getFirstPersonMode().isEnabled()) {
            PalMoreBendableCuboids.clearPartState(arm);
            PalMoreBendableCuboids.clearPartState(model.rightSleeve);
            PalMoreBendableCuboids.clearPartState(model.leftSleeve);
        }
    }
}
