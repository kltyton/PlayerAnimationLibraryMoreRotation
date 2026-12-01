package com.kltyton.playeranimationlibrarymorerotation.api.compat;

import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseSnapshot;

/**
 * Callback hook for custom armor renderers to synchronize their model parts or matrices
 * with PALMore's active player pose and 3-axis bend state (P19).
 */
@FunctionalInterface
public interface ArmorSyncHook {
    /**
     * Invoked after PALMore syncs a vanilla armor HumanoidModel, or explicitly by custom armor renderers.
     *
     * @param armorModel the target armor model instance (typed as {@link Object} for dedicated-server class safety)
     * @param snapshot   the immutable pose snapshot for the rendered player
     */
    void onSyncArmor(Object armorModel, PlayerPoseSnapshot snapshot);
}
