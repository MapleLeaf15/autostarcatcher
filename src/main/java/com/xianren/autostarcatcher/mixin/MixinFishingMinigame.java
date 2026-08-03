package com.xianren.autostarcatcher.mixin;

import com.wdiscute.starcatcher.minigame.ActiveSweetSpot;
import com.wdiscute.starcatcher.minigame.FishingMinigameScreen;
import com.wdiscute.starcatcher.registry.sweetspotbehaviour.TreasureSweetSpotBehaviour;
import com.xianren.autostarcatcher.AutoFishState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Mixin that auto-hits sweet spots in the Star Catcher fishing minigame.
 * <p>
 * Inject at the HEAD of {@code m_86600_()} (the SRG name for Screen.tick()).
 * If auto-fishing is enabled, directly call {@code inputPressed()} to simulate
 * a player key press. The pre-check uses the exact same logic as Star Catcher's
 * own hit detection ({@code doDegreesOverlapWithLeeway} + {@code getPointerPosPrecise})
 * to avoid registering misses.
 * <p>
 * Priority: treasure sweet spots are hit first. When treasure priority is on
 * and at least one treasure spot exists, the threshold mechanic kicks in:
 * <ul>
 *   <li>Progress below threshold — hit everything (treasure + fish) to build progress</li>
 *   <li>Progress at/above threshold — only hit treasure spots; stall on regular
 *       fish spots to wait for the pointer to rotate to the treasure</li>
 * </ul>
 */
@Mixin(value = FishingMinigameScreen.class, remap = false)
public abstract class MixinFishingMinigame {

    @Shadow(remap = false)
    private List<ActiveSweetSpot> activeSweetSpots;

    @Shadow(remap = false)
    public abstract void inputPressed();

    @Shadow(remap = false)
    public abstract float getPointerPosPrecise();

    @Shadow(remap = false)
    public float progress;

    /**
     * Inject at the start of every tick.
     * Treasure sweet spots take priority over regular fish spots.
     * When treasure priority is on and progress is above the threshold,
     * only hit treasure spots — stall on regular fish spots until treasure is collected.
     */
    @Inject(method = "m_86600_", at = @At("HEAD"), remap = false)
    private void autoHit(CallbackInfo ci) {
        AutoFishState state = AutoFishState.getInstance();
        if (!state.isEnabled()) {
            return;
        }

        float precisePos = this.getPointerPosPrecise();

        if (state.isTreasurePriority()) {
            // Check if there are any active treasure spots
            boolean hasTreasureSpot = false;
            ActiveSweetSpot overlappingTreasure = null;

            for (ActiveSweetSpot spot : this.activeSweetSpots) {
                if (spot.removed) {
                    continue;
                }
                if (spot.behaviour instanceof TreasureSweetSpotBehaviour) {
                    hasTreasureSpot = true;
                    if (FishingMinigameScreen.doDegreesOverlapWithLeeway(precisePos, spot.pos, spot.thickness / 2)) {
                        overlappingTreasure = spot;
                    }
                }
            }

            // Always hit treasure if pointer overlaps it (regardless of progress)
            if (overlappingTreasure != null) {
                this.inputPressed();
                return;
            }

            // If treasure is active but pointer isn't on it, check threshold
            if (hasTreasureSpot) {
                float threshold = state.getTreasureThreshold() / 100.0f;
                if (this.progress >= threshold) {
                    // Above threshold: stall, only wait for treasure
                    return;
                }
                // Below threshold: fall through to hit regular spots to build progress
            }
        }

        // Hit any overlapping sweet spot (treasure or fish)
        for (ActiveSweetSpot spot : this.activeSweetSpots) {
            if (spot.removed) {
                continue;
            }
            if (FishingMinigameScreen.doDegreesOverlapWithLeeway(precisePos, spot.pos, spot.thickness / 2)) {
                this.inputPressed();
                return;
            }
        }
    }
}
