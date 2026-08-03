package com.xianren.autostarcatcher;

import com.wdiscute.starcatcher.SCTags;
import com.wdiscute.starcatcher.bobberentity.FishingBobEntity;
import com.wdiscute.starcatcher.minigame.FishingMinigameScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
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

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!AutoFishState.getInstance().isEnabled()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        // Don't interfere when the player is in another GUI
        if (mc.screen != null && !(mc.screen instanceof FishingMinigameScreen)) return;

        boolean minigameOpen = mc.screen instanceof FishingMinigameScreen;

        // Detect when the minigame just closed (fish caught / cancelled)
        if (wasMinigameOpen && !minigameOpen) {
            // Minigame closed — fish caught! Need to reel in the bobber first.
            needsReel = true;
            cooldown = 5; // brief pause before reeling
        }
        wasMinigameOpen = minigameOpen;

        // While minigame is open, the Mixin handles hitting sweet spots
        if (minigameOpen) {
            needsReel = false; // in minigame, no reel needed yet
            return;
        }

        // Tick down the cooldown
        if (cooldown > 0) {
            cooldown--;
            return;
        }

        // If we just finished a minigame, reel in the bobber first (if it still exists)
        if (needsReel) {
            if (hasActiveBobber(mc)) {
                reelIn(mc);               // right-click to retrieve bobber
            }
            needsReel = false;
            cooldown = randomRecastDelay();       // wait before recasting
            return;
        }

        // If a bobber has a fish biting, reel in to trigger the minigame
        if (isAnyBobberBiting(mc)) {
            reelIn(mc);
            cooldown = 10;
            return;
        }

        // Don't recast if the player already has a bobber in the water
        if (hasActiveBobber(mc)) return;

        // Cast the rod
        castRod(mc);
        cooldown = 20; // 1 second cooldown after casting to avoid spam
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

    /** Simulate a right-click to reel in the bobber after a catch. */
    private static void reelIn(Minecraft mc) {
        InteractionHand hand = getRodHand(mc);
        if (hand == null) return;
        mc.gameMode.useItem(mc.player, hand);
    }

    /** Simulate a right-click to cast the fishing rod. */
    private static void castRod(Minecraft mc) {
        InteractionHand hand = getRodHand(mc);
        if (hand == null) return;
        mc.gameMode.useItem(mc.player, hand);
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

    /** Find which hand holds a Star Catcher rod, or null if neither. */
    private static InteractionHand getRodHand(Minecraft mc) {
        if (mc.player.getItemInHand(InteractionHand.MAIN_HAND).is(SCTags.RODS)) {
            return InteractionHand.MAIN_HAND;
        }
        if (mc.player.getItemInHand(InteractionHand.OFF_HAND).is(SCTags.RODS)) {
            return InteractionHand.OFF_HAND;
        }
        return null;
    }
}
