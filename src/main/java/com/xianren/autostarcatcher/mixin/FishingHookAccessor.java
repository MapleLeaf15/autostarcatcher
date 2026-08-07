package com.xianren.autostarcatcher.mixin;

import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Exposes {@link FishingHook#biting} so AutoFishHandler can detect
 * when a fish is actively biting the vanilla bobber.
 */
@Mixin(FishingHook.class)
public interface FishingHookAccessor {

    @Accessor("biting")
    boolean getBiting();
}
