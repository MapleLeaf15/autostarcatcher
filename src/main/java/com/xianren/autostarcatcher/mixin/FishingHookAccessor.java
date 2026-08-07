package com.xianren.autostarcatcher.mixin;

import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Exposes the {@code biting} field of vanilla {@link FishingHook}
 * so AutoFishHandler can detect when a fish is actively biting.
 */
@Mixin(FishingHook.class)
public interface FishingHookAccessor {

    @Accessor("biting")
    boolean isBiting();
}
