package com.kltyton.playeranimationlibrarymorerotation.client;

import com.kltyton.playeranimationlibrarymorerotation.PalMoreAnimationController;
import com.kltyton.playeranimationlibrarymorerotation.PalMoreFirstPersonOptions;
import com.kltyton.playeranimationlibrarymorerotation.PalMorePlayOptions;
import com.kltyton.playeranimationlibrarymorerotation.Playeranimationlibrarymorerotation;
import com.kltyton.playeranimationlibrarymorerotation.client.compat.PalMoreEquipmentSync;
import com.kltyton.playeranimationlibrarymorerotation.client.pose.PlayerPoseCache;
import com.kltyton.playeranimationlibrarymorerotation.mixin.access.ModifierLayerAccessor;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonConfiguration;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractModifier;
import dev.kosmx.playerAnim.api.layered.modifier.MirrorModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Ease;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Client-side API for playing and stopping animations through a dedicated playerAnimator layer
 * with built-in fade-in/fade-out transitions and left/right hand mirroring.
 */
public final class PalMoreClientAnimations {
    public static final ResourceLocation ANIMATION_LAYER_ID = Playeranimationlibrarymorerotation.id("animation");
    private static final int ANIMATION_LAYER_PRIORITY = 1000;

    private static final AtomicBoolean LAYER_REGISTERED = new AtomicBoolean(false);
    private static final Map<ResourceLocation, PalMoreAnimationController> CONTROLLERS = new ConcurrentHashMap<>();

    static {
        registerController(PalMoreAnimationController.DEFAULT);
    }

    private PalMoreClientAnimations() {
    }

    /**
     * Registers this library's ModifierLayer factory and pose/armor services. Called during client init.
     */
    public static void init() {
        PlayerPoseCache.install();
        PalMoreEquipmentSync.installArmorCompat();
        if (LAYER_REGISTERED.compareAndSet(false, true)) {
            PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(
                    ANIMATION_LAYER_ID,
                    ANIMATION_LAYER_PRIORITY,
                    player -> {
                        ModifierLayer<IAnimation> layer = new ModifierLayer<>();
                        MirrorModifier mirror = new MirrorModifier();
                        mirror.setEnabled(false);
                        layer.addModifierLast(mirror);
                        return layer;
                    }
            );
        }
    }

    public static PalMoreAnimationController registerController(PalMoreAnimationController controller) {
        Objects.requireNonNull(controller, "controller");
        CONTROLLERS.put(controller.id(), controller);
        return controller;
    }

    public static PalMoreAnimationController getRegisteredController(ResourceLocation controllerId) {
        Objects.requireNonNull(controllerId, "controllerId");
        return CONTROLLERS.getOrDefault(controllerId, PalMoreAnimationController.DEFAULT);
    }

    public static boolean playLocal(AbstractClientPlayer avatar, ResourceLocation animationId) {
        return playLocal(avatar, animationId, PalMorePlayOptions.DEFAULT);
    }

    public static boolean playLocal(
            AbstractClientPlayer avatar,
            ResourceLocation animationId,
            float fadeInTicks,
            float fadeOutTicks,
            boolean mirrored
    ) {
        return playLocal(avatar, animationId, PalMorePlayOptions.of(fadeInTicks, fadeOutTicks, mirrored));
    }

    public static boolean playLocal(
            AbstractClientPlayer avatar,
            ResourceLocation animationId,
            PalMorePlayOptions options
    ) {
        return playLocalInternal(avatar, animationId, options, PalMoreAnimationController.DEFAULT);
    }

    public static boolean playLocal(
            AbstractClientPlayer avatar,
            ResourceLocation animationId,
            PalMoreFirstPersonOptions firstPersonOptions
    ) {
        return playLocalInternal(
                avatar,
                animationId,
                PalMorePlayOptions.of(0.0F, 0.0F, false, firstPersonOptions),
                PalMoreAnimationController.DEFAULT
        );
    }

    public static PalMoreAnimationController playLocal(
            AbstractClientPlayer avatar,
            ResourceLocation animationId,
            PalMoreAnimationController controller
    ) {
        playLocalInternal(avatar, animationId, PalMorePlayOptions.DEFAULT, controller);
        return controller;
    }

    public static PalMoreAnimationController playLocal(
            AbstractClientPlayer avatar,
            ResourceLocation animationId,
            PalMoreAnimationController controller,
            PalMorePlayOptions options
    ) {
        playLocalInternal(avatar, animationId, options, controller);
        return controller;
    }

    public static PalMoreAnimationController playLocal(
            AbstractClientPlayer avatar,
            ResourceLocation animationId,
            ResourceLocation controllerId
    ) {
        PalMoreAnimationController controller = getRegisteredController(controllerId);
        playLocalInternal(avatar, animationId, PalMorePlayOptions.DEFAULT, controller);
        return controller;
    }

    public static PalMoreAnimationController playLocal(
            AbstractClientPlayer avatar,
            ResourceLocation animationId,
            ResourceLocation controllerId,
            PalMorePlayOptions options
    ) {
        PalMoreAnimationController controller = getRegisteredController(controllerId);
        playLocalInternal(avatar, animationId, options, controller);
        return controller;
    }

    public static PalMoreAnimationController playLocal(
            AbstractClientPlayer avatar,
            ResourceLocation animationId,
            PalMoreFirstPersonOptions firstPersonOptions,
            PalMoreAnimationController controller
    ) {
        playLocalInternal(
                avatar,
                animationId,
                PalMorePlayOptions.of(0.0F, 0.0F, false, firstPersonOptions),
                controller
        );
        return controller;
    }

    private static boolean playLocalInternal(
            AbstractClientPlayer avatar,
            ResourceLocation animationId,
            @Nullable PalMorePlayOptions options,
            PalMoreAnimationController playbackController
    ) {
        Objects.requireNonNull(avatar, "avatar");
        Objects.requireNonNull(animationId, "animationId");
        Objects.requireNonNull(playbackController, "playbackController");
        PalMorePlayOptions resolved = options == null ? PalMorePlayOptions.DEFAULT : options;

        ModifierLayer<IAnimation> layer = getLayer(avatar);
        if (layer == null) {
            return false;
        }

        KeyframeAnimation animation = lookupAnimation(animationId);
        if (animation == null) {
            return false;
        }

        MirrorModifier mirror = getOrInstallMirrorModifier(layer);
        mirror.setEnabled(resolved.mirrored());

        PalMoreKeyframePlayer player = new PalMoreKeyframePlayer(
                avatar,
                animationId,
                animation,
                playbackController,
                resolved.fadeOutTicks(),
                layer
        );
        applyFirstPersonOptions(player, resolved.firstPersonOptions());
        if (resolved.fadeInTicks() > 0.0F) {
            int fadeTicks = Math.max(1, Math.round(resolved.fadeInTicks()));
            layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(fadeTicks, Ease.INOUTSINE), player);
        } else {
            layer.setAnimation(player);
        }
        return true;
    }

    public static boolean stopLocal(AbstractClientPlayer avatar) {
        return stopLocal(avatar, 0.0F);
    }

    public static boolean stopLocal(AbstractClientPlayer avatar, float fadeOutTicks) {
        Objects.requireNonNull(avatar, "avatar");

        ModifierLayer<IAnimation> layer = getLayer(avatar);
        if (layer == null) {
            return false;
        }

        boolean hadActive = layer.isActive();
        if (fadeOutTicks > 0.0F && hadActive) {
            int fadeTicks = Math.max(1, Math.round(fadeOutTicks));
            layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(fadeTicks, Ease.INOUTSINE), null);
        } else {
            MirrorModifier mirror = findMirrorModifier(layer);
            if (mirror != null) {
                mirror.setEnabled(false);
            }
            layer.setAnimation(null);
        }
        return hadActive;
    }

    public static boolean isMirrored(@Nullable AbstractClientPlayer avatar) {
        if (avatar == null) {
            return false;
        }
        ModifierLayer<IAnimation> layer = getLayer(avatar);
        if (layer == null || !layer.isActive()) {
            return false;
        }
        MirrorModifier mirror = findMirrorModifier(layer);
        return mirror != null && mirror.isEnabled();
    }

    @SuppressWarnings("unchecked")
    public static @Nullable ModifierLayer<IAnimation> getLayer(AbstractClientPlayer avatar) {
        IAnimation animationLayer = PlayerAnimationAccess.getPlayerAssociatedData(avatar).get(ANIMATION_LAYER_ID);
        if (animationLayer instanceof ModifierLayer<?> modifierLayer) {
            return (ModifierLayer<IAnimation>) modifierLayer;
        }
        return null;
    }

    private static MirrorModifier getOrInstallMirrorModifier(ModifierLayer<IAnimation> layer) {
        MirrorModifier existing = findMirrorModifier(layer);
        if (existing != null) {
            return existing;
        }
        MirrorModifier created = new MirrorModifier();
        created.setEnabled(false);
        layer.addModifierLast(created);
        return created;
    }

    private static @Nullable MirrorModifier findMirrorModifier(ModifierLayer<IAnimation> layer) {
        List<AbstractModifier> modifiers = ((ModifierLayerAccessor) layer).palMore$getModifiers();
        if (modifiers == null) {
            return null;
        }
        for (AbstractModifier modifier : modifiers) {
            if (modifier instanceof MirrorModifier mirror) {
                return mirror;
            }
        }
        return null;
    }

    private static @Nullable KeyframeAnimation lookupAnimation(ResourceLocation animationId) {
        KeyframeAnimation direct = PlayerAnimationRegistry.getAnimation(animationId);
        if (direct != null) {
            return direct;
        }
        String lowerPath = animationId.getPath().toLowerCase(Locale.ROOT);
        if (!lowerPath.equals(animationId.getPath())) {
            return PlayerAnimationRegistry.getAnimation(new ResourceLocation(animationId.getNamespace(), lowerPath));
        }
        return null;
    }

    private static void applyFirstPersonOptions(
            KeyframeAnimationPlayer player,
            @Nullable PalMoreFirstPersonOptions options
    ) {
        if (options == null || !options.enabled()) {
            player.setFirstPersonMode(FirstPersonMode.NONE);
            return;
        }

        player.setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL);
        player.setFirstPersonConfiguration(
                new FirstPersonConfiguration()
                        .setShowRightArm(options.showRightArm())
                        .setShowLeftArm(options.showLeftArm())
                        .setShowRightItem(options.showRightItem())
                        .setShowLeftItem(options.showLeftItem())
        );
    }
}
