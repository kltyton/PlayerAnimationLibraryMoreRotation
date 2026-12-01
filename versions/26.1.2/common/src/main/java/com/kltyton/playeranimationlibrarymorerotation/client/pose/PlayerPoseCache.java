package com.kltyton.playeranimationlibrarymorerotation.client.pose;

import com.kltyton.playeranimationlibrarymorerotation.api.diagnostics.PalMoreDiagnostics;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseAccess;
import com.kltyton.playeranimationlibrarymorerotation.api.pose.PlayerPoseSnapshot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe per-entity, per-frame pose snapshot cache (P02 / P20 / C03).
 * Prevents redundant pose sampling across PALMore render layers, LumenFX, KBR Lite, and AnimCue.
 */
public final class PlayerPoseCache implements PlayerPoseAccess.Provider {
    private static final int MAX_ENTRIES = 256;
    private static final PlayerPoseCache INSTANCE = new PlayerPoseCache();

    private final Map<Integer, CacheEntry> byEntityId = new ConcurrentHashMap<>();
    private final Map<UUID, CacheEntry> byUuid = new ConcurrentHashMap<>();

    private PlayerPoseCache() {
    }

    public static PlayerPoseCache instance() {
        return INSTANCE;
    }

    public static void install() {
        PlayerPoseAccess.setProvider(INSTANCE);
    }

    public @Nullable PlayerPoseSnapshot getIfFresh(
            int entityId,
            long gameTime,
            float partialTick,
            float animationTick,
            boolean firstPersonPass
    ) {
        CacheEntry entry = this.byEntityId.get(entityId);
        if (entry != null && entry.matches(gameTime, partialTick, animationTick, firstPersonPass)) {
            PalMoreDiagnostics.recordCacheHit();
            return entry.snapshot();
        }
        PalMoreDiagnostics.recordCacheMiss();
        return null;
    }

    public @Nullable PlayerPoseSnapshot getPrevious(int entityId) {
        CacheEntry entry = this.byEntityId.get(entityId);
        return entry == null ? null : entry.snapshot();
    }

    public void put(PlayerPoseSnapshot snapshot) {
        if (this.byEntityId.size() >= MAX_ENTRIES) {
            pruneOldEntries(snapshot.gameTime());
        }
        CacheEntry entry = new CacheEntry(
                snapshot.gameTime(),
                Float.floatToRawIntBits(snapshot.partialTick()),
                Float.floatToRawIntBits(snapshot.animationTick()),
                snapshot.firstPersonPass(),
                snapshot
        );
        this.byEntityId.put(snapshot.entityId(), entry);
        this.byUuid.put(snapshot.entityUuid(), entry);
        PalMoreDiagnostics.updateCachedEntityCount(this.byEntityId.size());
    }

    public Map<String, Vec3> computeVelocities(
            @Nullable PlayerPoseSnapshot previous,
            long gameTime,
            float partialTick,
            Map<String, Matrix4f> currentWorldMatrices
    ) {
        if (previous == null || currentWorldMatrices.isEmpty()) {
            return Map.of();
        }
        double dtTicks = (gameTime - previous.gameTime()) + (partialTick - previous.partialTick());
        if (!Double.isFinite(dtTicks) || dtTicks <= 1.0E-4 || dtTicks > 10.0) {
            return Map.of();
        }
        Map<String, Vec3> velocities = new LinkedHashMap<>(currentWorldMatrices.size());
        Vector3f curPos = new Vector3f();
        for (Map.Entry<String, Matrix4f> entry : currentWorldMatrices.entrySet()) {
            String boneName = entry.getKey();
            var prevPosOpt = previous.boneWorldPosition(boneName);
            if (prevPosOpt.isEmpty()) {
                continue;
            }
            entry.getValue().getTranslation(curPos);
            Vec3 prev = prevPosOpt.get();
            velocities.put(boneName, new Vec3(
                    (curPos.x - prev.x) / dtTicks,
                    (curPos.y - prev.y) / dtTicks,
                    (curPos.z - prev.z) / dtTicks
            ));
        }
        return velocities.isEmpty() ? Map.of() : Collections.unmodifiableMap(velocities);
    }

    public void remove(int entityId, @Nullable UUID uuid) {
        CacheEntry removed = this.byEntityId.remove(entityId);
        if (uuid != null) {
            this.byUuid.remove(uuid);
        } else if (removed != null) {
            this.byUuid.remove(removed.snapshot().entityUuid());
        }
        PalMoreDiagnostics.updateCachedEntityCount(this.byEntityId.size());
    }

    public void clear() {
        this.byEntityId.clear();
        this.byUuid.clear();
        PalMoreDiagnostics.updateCachedEntityCount(0);
    }

    @Override
    public @Nullable PlayerPoseSnapshot getSnapshot(Entity entity) {
        CacheEntry entry = this.byEntityId.get(entity.getId());
        if (entry != null) {
            return entry.snapshot();
        }
        entry = this.byUuid.get(entity.getUUID());
        return entry == null ? null : entry.snapshot();
    }

    @Override
    public @Nullable PlayerPoseSnapshot getSnapshot(UUID entityUuid) {
        CacheEntry entry = this.byUuid.get(entityUuid);
        return entry == null ? null : entry.snapshot();
    }

    private void pruneOldEntries(long currentGameTime) {
        this.byEntityId.entrySet().removeIf(e -> Math.abs(currentGameTime - e.getValue().gameTime()) > 200L);
        this.byUuid.entrySet().removeIf(e -> Math.abs(currentGameTime - e.getValue().gameTime()) > 200L);
        if (this.byEntityId.size() >= MAX_ENTRIES) {
            this.byEntityId.clear();
            this.byUuid.clear();
        }
    }

    private record CacheEntry(
            long gameTime,
            int partialTickBits,
            int animationTickBits,
            boolean firstPersonPass,
            PlayerPoseSnapshot snapshot
    ) {
        boolean matches(long gameTime, float partialTick, float animationTick, boolean firstPersonPass) {
            return this.gameTime == gameTime
                    && this.partialTickBits == Float.floatToRawIntBits(partialTick)
                    && this.animationTickBits == Float.floatToRawIntBits(animationTick)
                    && this.firstPersonPass == firstPersonPass;
        }
    }
}
