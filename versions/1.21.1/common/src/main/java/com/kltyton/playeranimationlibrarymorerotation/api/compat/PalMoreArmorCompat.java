package com.kltyton.playeranimationlibrarymorerotation.api.compat;

import com.kltyton.playeranimationlibrarymorerotation.api.pose.BendSegmentPose;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerBonePose;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseAccess;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseSnapshot;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Public zero-hard-dependency compatibility contract for custom armor renderers (P19 / C09 / C10).
 */
public final class PalMoreArmorCompat {
    private static final List<ArmorSyncHook> HOOKS = new CopyOnWriteArrayList<>();
    private static volatile @Nullable ClientApplier clientApplier;

    private PalMoreArmorCompat() {
    }

    public static void setClientApplier(@Nullable ClientApplier applier) {
        clientApplier = applier;
    }

    public static void registerHook(ArmorSyncHook hook) {
        HOOKS.add(Objects.requireNonNull(hook, "hook"));
    }

    public static void unregisterHook(ArmorSyncHook hook) {
        if (hook != null) {
            HOOKS.remove(hook);
        }
    }

    public static void dispatchHooks(Object armorModel, PlayerPoseSnapshot snapshot) {
        if (armorModel == null || snapshot == null || HOOKS.isEmpty()) {
            return;
        }
        for (ArmorSyncHook hook : HOOKS) {
            hook.onSyncArmor(armorModel, snapshot);
        }
    }

    public static boolean syncArmorPart(@Nullable Object modelPart, @Nullable PlayerPoseSnapshot snapshot, String boneName) {
        ClientApplier applier = clientApplier;
        if (applier == null || modelPart == null || snapshot == null || boneName == null) {
            return false;
        }
        return applier.syncArmorPart(modelPart, snapshot, boneName);
    }

    public static boolean syncHumanoidArmorModel(@Nullable Object humanoidModel, @Nullable Object renderStateOrEntity) {
        Optional<PlayerPoseSnapshot> snapshot = resolveSnapshot(renderStateOrEntity);
        if (snapshot.isEmpty() || humanoidModel == null) {
            return false;
        }
        ClientApplier applier = clientApplier;
        if (applier == null) {
            return false;
        }
        return applier.syncHumanoidArmorModel(humanoidModel, snapshot.get());
    }

    public static Optional<PlayerBonePose> bonePose(@Nullable Object renderStateOrEntity, String boneName) {
        return resolveSnapshot(renderStateOrEntity).map(snapshot -> snapshot.bonePose(boneName));
    }

    public static Optional<BendSegmentPose> bendSegment(@Nullable Object renderStateOrEntity, String segmentName) {
        return resolveSnapshot(renderStateOrEntity).map(snapshot -> snapshot.bendSegmentPose(segmentName));
    }

    private static Optional<PlayerPoseSnapshot> resolveSnapshot(@Nullable Object target) {
        if (target instanceof PlayerPoseSnapshot snapshot) {
            return Optional.of(snapshot);
        }
        if (target instanceof Entity entity) {
            return PlayerPoseAccess.getSnapshot(entity);
        }
        return PlayerPoseAccess.getRenderStateSnapshot(target);
    }

    public interface ClientApplier {
        boolean syncArmorPart(Object modelPart, PlayerPoseSnapshot snapshot, String boneName);

        boolean syncHumanoidArmorModel(Object humanoidModel, PlayerPoseSnapshot snapshot);
    }
}
