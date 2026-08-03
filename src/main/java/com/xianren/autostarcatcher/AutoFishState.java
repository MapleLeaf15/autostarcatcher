package com.xianren.autostarcatcher;

/**
 * Singleton holding the auto-fishing enabled/disabled state.
 * Reset to false on game restart (not persisted).
 */
public class AutoFishState {

    private static final AutoFishState INSTANCE = new AutoFishState();
    private boolean enabled = false;
    private boolean treasurePriority = false;

    /**
     * Treasure hunting threshold as a percentage (0-100).
     * When treasure priority is on and a treasure spot is active:
     * - progress below threshold: hit everything to build progress
     * - progress at/above threshold: only hit treasure, stall on regular spots
     * Default 80 means "build to 80%, then wait exclusively for treasure."
     */
    private int treasureThreshold = 80;

    /** Minimum recast delay in ticks (default 30 = 1.5 seconds). */
    private int minRecastDelay = 30;

    /** Maximum recast delay in ticks (default 60 = 3 seconds). */
    private int maxRecastDelay = 60;

    private AutoFishState() {}

    public static AutoFishState getInstance() {
        return INSTANCE;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public void toggle() {
        this.enabled = !this.enabled;
    }

    public boolean isTreasurePriority() {
        return treasurePriority;
    }

    public void setTreasurePriority(boolean treasurePriority) {
        this.treasurePriority = treasurePriority;
    }

    public void toggleTreasurePriority() {
        this.treasurePriority = !this.treasurePriority;
    }

    public int getTreasureThreshold() {
        return treasureThreshold;
    }

    public void setTreasureThreshold(int treasureThreshold) {
        this.treasureThreshold = Math.max(0, Math.min(100, treasureThreshold));
    }

    public int getMinRecastDelay() {
        return minRecastDelay;
    }

    public void setMinRecastDelay(int minRecastDelay) {
        this.minRecastDelay = Math.max(5, Math.min(200, minRecastDelay));
    }

    public int getMaxRecastDelay() {
        return maxRecastDelay;
    }

    public void setMaxRecastDelay(int maxRecastDelay) {
        this.maxRecastDelay = Math.max(5, Math.min(200, maxRecastDelay));
    }
}
