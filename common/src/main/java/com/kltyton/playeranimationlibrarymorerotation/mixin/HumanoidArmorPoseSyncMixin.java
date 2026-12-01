package com.kltyton.playeranimationlibrarymorerotation.mixin;

import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseSnapshot;
import com.kltyton.playeranimationlibrarymorerotation.client.compat.PalMoreEquipmentSync;
import com.kltyton.playeranimationlibrarymorerotation.compat.PalMoreRenderStateAccess;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Synchronizes vanilla and HumanoidModel-based armor models with PALMore's immutable
 * PlayerPoseSnapshot (scale + extended bend + custom armor hooks) while skipping PlayerModel
 * itself and safely guarding EMF-customized part structures (P07 / P09 / P19).
 */
@Mixin(value = HumanoidModel.class, priority = 2500)
public class HumanoidArmorPoseSyncMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("RETURN"))
    private void palMore$syncArmorFromPoseSnapshot(HumanoidRenderState renderState, CallbackInfo ci) {
        if ((Object) this instanceof PlayerModel) {
            return;
        }
        if (renderState instanceof PalMoreRenderStateAccess access) {
            PlayerPoseSnapshot snapshot = access.palMore$getPoseSnapshot();
            if (snapshot != null && snapshot.animationActive()) {
                PalMoreEquipmentSync.syncArmorModel((HumanoidModel<?>) (Object) this, snapshot);
            }
        }
    }
}
