package com.kltyton.playeranimationlibrarymorerotation.api.capability;

import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Runtime capability query entry point for downstream mods (LumenFX, KBR Lite, AnimCue, KUI, etc.)
 * to inspect PALMore features without brittle Minecraft version sniffing (C16).
 */
public final class PalMoreCapabilities {
    public static final String API_VERSION = "1.3.0";

    private static final Set<PalMoreCapability> SUPPORTED = Collections.unmodifiableSet(
            EnumSet.allOf(PalMoreCapability.class)
    );
    private static final Set<String> SUPPORTED_IDS;

    static {
        Set<String> ids = new HashSet<>();
        for (PalMoreCapability cap : SUPPORTED) {
            ids.add(cap.id());
            ids.add(cap.name().toLowerCase(Locale.ROOT));
        }
        SUPPORTED_IDS = Collections.unmodifiableSet(ids);
    }

    private PalMoreCapabilities() {
    }

    public static String apiVersion() {
        return API_VERSION;
    }

    public static boolean supports(PalMoreCapability capability) {
        return SUPPORTED.contains(Objects.requireNonNull(capability, "capability"));
    }

    /** String-based capability check for zero-hard-dep reflection callers (accepts {@code palmore:<id>} or enum name). */
    public static boolean hasCapability(String capabilityId) {
        if (capabilityId == null || capabilityId.isBlank()) {
            return false;
        }
        return SUPPORTED_IDS.contains(capabilityId.trim().toLowerCase(Locale.ROOT));
    }

    public static Set<PalMoreCapability> supported() {
        return SUPPORTED;
    }

    public static Set<String> supportedIds() {
        Set<String> ids = new HashSet<>(SUPPORTED.size());
        for (PalMoreCapability cap : SUPPORTED) {
            ids.add(cap.id());
        }
        return Collections.unmodifiableSet(ids);
    }
}
