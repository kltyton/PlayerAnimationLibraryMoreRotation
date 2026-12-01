package com.kltyton.playeranimationlibrarymorerotation.api.pose;

import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Global thread-safe registry for custom player bone and item sockets (P16 / C11).
 */
public final class PlayerBoneSocketRegistry {
    private static final Map<String, PlayerBoneSocket> CUSTOM_SOCKETS = new ConcurrentHashMap<>();

    private PlayerBoneSocketRegistry() {
    }

    public static PlayerBoneSocket register(PlayerBoneSocket socket) {
        Objects.requireNonNull(socket, "socket");
        CUSTOM_SOCKETS.put(socket.name(), socket);
        return socket;
    }

    public static @Nullable PlayerBoneSocket unregister(String socketName) {
        if (socketName == null) {
            return null;
        }
        return CUSTOM_SOCKETS.remove(socketName.trim());
    }

    public static @Nullable PlayerBoneSocket get(String socketName) {
        if (socketName == null || socketName.isBlank()) {
            return null;
        }
        PlayerBoneSocket exact = CUSTOM_SOCKETS.get(socketName.trim());
        if (exact != null) {
            return exact;
        }
        return CUSTOM_SOCKETS.get(PlayerBoneSocket.canonicalize(socketName));
    }

    public static Map<String, PlayerBoneSocket> all() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(CUSTOM_SOCKETS));
    }

    public static void clear() {
        CUSTOM_SOCKETS.clear();
    }
}
