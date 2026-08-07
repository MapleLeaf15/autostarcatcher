package com.xianren.autostarcatcher;

import com.wdiscute.starcatcher.SCTags;
import com.wdiscute.starcatcher.bobberentity.FishingBobEntity;
import com.wdiscute.starcatcher.minigame.FishingMinigameScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Items;
import com.xianren.autostarcatcher.mixin.FishingHookAccessor;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Handles the full auto-fishing loop on every client tick:
 * <ol>
 *   <li>If the minigame screen is open, the Mixin handles auto-hitting.</li>
 *   <li>If the minigame just closed (fish caught), start a short cooldown.</li>
 *   <li>If there is no active bobber and cooldown is zero, cast the rod.</li>
 * </ol>
 */
@Mod.EventBusSubscriber(value = Dist.CLIENT)
public class AutoFishHandler {

    /** Cooldown ticks remaining. */
    private static int cooldown = 0;

    /** Whether we need to reel in before recasting. */
    private static boolean needsReel = false;

    /** Whether the minigame screen was open on the previous tick. */
    private static boolean wasMinigameOpen = false;

    /** Cooldown ticks remaining for vanilla fishing. Separate from Star Catcher cooldown. */
    private static int vanillaCooldown = 0;

    /**
     * Ticks the vanilla bobber has been waiting without a bite.
     * Used as a timeout to recast if the bobber is stuck on land.
     */
    private static int vanillaStuckTimer = 0;

    /** Max ticks to wait for a vanilla bite before forcing a recast (600 ticks = 30 seconds). */
    private static final int VANILLA_STUCK_TIMEOUT = 600;

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!AutoFishState.getInstance().isEnabled()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        InteractionHand rodHand = getRodHand(mc);
        if (rodHand == null) return;

        boolean isVanilla = mc.player.getItemInHand(rodHand).is(Items.FISHING_ROD);

        if (isVanilla) {
            onVanillaTick(mc, rodHand);
        } else {
            onStarCatcherTick(mc, rodHand);
        }
    }

    /** Star Catcher auto-fishing logic (minigame sweet spots, treasure priority). */
    private static void onStarCatcherTick(Minecraft mc, InteractionHand rodHand) {
        // Don't interfere when the player is in another GUI
        if (mc.screen != null && !(mc.screen instanceof FishingMinigameScreen)) return;

        boolean minigameOpen = mc.screen instanceof FishingMinigameScreen;

        // Detect when the minigame just closed (fish caught / cancelled)
        if (wasMinigameOpen && !minigameOpen) {
            needsReel = true;
            cooldown = 5;
        }
        wasMinigameOpen = minigameOpen;

        // While minigame is open, the Mixin handles hitting sweet spots
        if (minigameOpen) {
            needsReel = false;
            return;
        }

        // Tick down the cooldown
        if (cooldown > 0) {
            cooldown--;
            return;
        }

        // If we just finished a minigame, reel in the bobber first
        if (needsReel) {
            if (hasActiveBobber(mc)) {
                useRod(mc, rodHand);
            }
            needsReel = false;
            cooldown = randomRecastDelay();
            return;
        }

        // If a bobber has a fish biting, reel in to trigger the minigame
        if (isAnyBobberBiting(mc)) {
            useRod(mc, rodHand);
            cooldown = 10;
            return;
        }

        // Don't recast if the player already has a bobber in the water
        if (hasActiveBobber(mc)) return;

        // Cast the rod
        useRod(mc, rodHand);
        cooldown = 20;
    }

    /** Vanilla auto-fishing logic (bobber bite detection, no minigame). */
    private static void onVanillaTick(Minecraft mc, InteractionHand hand) {
        // Don't interfere when the player is in another GUI
        if (mc.screen != null) return;

        // Tick down the vanilla cooldown
        if (vanillaCooldown > 0) {
            vanillaCooldown--;
            vanillaStuckTimer = 0;
            return;
        }

        FishingHook bobber = getVanillaBobber(mc);

        if (bobber != null) {
            // Check if a fish is actively biting via Mixin accessor
            boolean isBiting = ((FishingHookAccessor) bobber).isBiting();
            if (isBiting) {
                useRod(mc, hand);
                vanillaCooldown = randomRecastDelay();
                vanillaStuckTimer = 0;
            } else if (vanillaStuckTimer++ >= VANILLA_STUCK_TIMEOUT) {
                // Bobber stuck on land or abnormally long wait — recast
                useRod(mc, hand);
                vanillaCooldown = randomRecastDelay();
                vanillaStuckTimer = 0;
            }
        } else {
            // No bobber — cast the rod
            useRod(mc, hand);
            vanillaCooldown = 20;
            vanillaStuckTimer = 0;
        }
    }

    /** Find the player's vanilla FishingHook entity, or null. */
    private static FishingHook getVanillaBobber(Minecraft mc) {
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof FishingHook hook && hook.getPlayerOwner() == mc.player) {
                return hook;
            }
        }
        return null;
    }

    /** Right-click with the rod in the given hand (unified for cast and reel). */
    private static void useRod(Minecraft mc, InteractionHand hand) {
        mc.gameMode.useItem(mc.player, hand);
    }

    /** Check whether any bobber belonging to the player is in BITING state. */
    private static boolean isAnyBobberBiting(Minecraft mc) {
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof FishingBobEntity bobber && bobber.player == mc.player) {
                int state = bobber.getEntityData().get(FishingBobEntity.STATE);
                if (state == 3) { // FishHookState.BITING
                    return true;
                }
            }
        }
        return false;
    }

    /** Check whether the current player already has an active FishingBobEntity. */
    private static boolean hasActiveBobber(Minecraft mc) {
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof FishingBobEntity bobber && bobber.player == mc.player) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns a random recast delay between the configured min and max (in ticks).
     */
    private static int randomRecastDelay() {
        AutoFishState state = AutoFishState.getInstance();
        int min = state.getMinRecastDelay();
        int max = state.getMaxRecastDelay();
        if (min >= max) return max;
        return min + (int) (Math.random() * (max - min + 1));
    }

    /** Find which hand holds a fishing rod (Star Catcher or vanilla), or null. */
    private static InteractionHand getRodHand(Minecraft mc) {
        // Star Catcher rods (check first — preserves existing priority)
        if (mc.player.getItemInHand(InteractionHand.MAIN_HAND).is(SCTags.RODS)) {
            return InteractionHand.MAIN_HAND;
        }
        if (mc.player.getItemInHand(InteractionHand.OFF_HAND).is(SCTags.RODS)) {
            return InteractionHand.OFF_HAND;
        }
        // Vanilla fishing rod
        if (mc.player.getItemInHand(InteractionHand.MAIN_HAND).is(Items.FISHING_ROD)) {
            return InteractionHand.MAIN_HAND;
        }
        if (mc.player.getItemInHand(InteractionHand.OFF_HAND).is(Items.FISHING_ROD)) {
            return InteractionHand.OFF_HAND;
        }
        return null;
    }
}
