package com.xianren.autostarcatcher.config;

import com.xianren.autostarcatcher.AutoFishState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Config panel for AutoStarCatcher. Press V to open.
 * <p>
 * Controls:
 * <ul>
 *   <li>Auto-Fish toggle</li>
 *   <li>Treasure Priority toggle</li>
 *   <li>Treasure Threshold (with +/- buttons, step 5%)</li>
 *   <li>Min Recast Delay (with +/- buttons, step 5 ticks)</li>
 *   <li>Max Recast Delay (with +/- buttons, step 5 ticks)</li>
 * </ul>
 */
public class ConfigScreen extends Screen {

    private static final int PANEL_WIDTH = 220;
    private static final int PANEL_HEIGHT = 200;
    private static final int BUTTON_WIDTH = 160;
    private static final int BUTTON_HEIGHT = 20;
    private static final int SMALL_BUTTON_SIZE = 18;

    private final AutoFishState state;

    public ConfigScreen() {
        super(Component.translatable("autostarcatcher.config.title"));
        this.state = AutoFishState.getInstance();
    }

    @Override
    protected void init() {
        super.init();
        int cx = this.width / 2;
        int top = this.height / 2 - PANEL_HEIGHT / 2;

        // Row 1: Auto-fish toggle
        this.addRenderableWidget(Button.builder(getAutoFishLabel(), btn -> {
            state.toggle();
            btn.setMessage(getAutoFishLabel());
        }).pos(cx - BUTTON_WIDTH / 2, top + 30)
          .size(BUTTON_WIDTH, BUTTON_HEIGHT)
          .build());

        // Row 2: Treasure priority toggle
        this.addRenderableWidget(Button.builder(getTreasureLabel(), btn -> {
            state.toggleTreasurePriority();
            btn.setMessage(getTreasureLabel());
        }).pos(cx - BUTTON_WIDTH / 2, top + 55)
          .size(BUTTON_WIDTH, BUTTON_HEIGHT)
          .build());

        // Row 3: Treasure threshold with +/- buttons
        int row3y = top + 82;
        this.addRenderableWidget(Button.builder(Component.literal("-"), btn -> {
            state.setTreasureThreshold(state.getTreasureThreshold() - 5);
        }).pos(cx - 80, row3y)
          .size(SMALL_BUTTON_SIZE, SMALL_BUTTON_SIZE)
          .build());
        this.addRenderableWidget(Button.builder(Component.literal("+"), btn -> {
            state.setTreasureThreshold(state.getTreasureThreshold() + 5);
        }).pos(cx + 62, row3y)
          .size(SMALL_BUTTON_SIZE, SMALL_BUTTON_SIZE)
          .build());

        // Row 4: Min recast delay with +/- buttons
        int row4y = top + 112;
        this.addRenderableWidget(Button.builder(Component.literal("-"), btn -> {
            state.setMinRecastDelay(state.getMinRecastDelay() - 5);
        }).pos(cx - 80, row4y)
          .size(SMALL_BUTTON_SIZE, SMALL_BUTTON_SIZE)
          .build());
        this.addRenderableWidget(Button.builder(Component.literal("+"), btn -> {
            state.setMinRecastDelay(state.getMinRecastDelay() + 5);
        }).pos(cx + 62, row4y)
          .size(SMALL_BUTTON_SIZE, SMALL_BUTTON_SIZE)
          .build());

        // Row 5: Max recast delay with +/- buttons
        int row5y = top + 142;
        this.addRenderableWidget(Button.builder(Component.literal("-"), btn -> {
            state.setMaxRecastDelay(state.getMaxRecastDelay() - 5);
        }).pos(cx - 80, row5y)
          .size(SMALL_BUTTON_SIZE, SMALL_BUTTON_SIZE)
          .build());
        this.addRenderableWidget(Button.builder(Component.literal("+"), btn -> {
            state.setMaxRecastDelay(state.getMaxRecastDelay() + 5);
        }).pos(cx + 62, row5y)
          .size(SMALL_BUTTON_SIZE, SMALL_BUTTON_SIZE)
          .build());

        // Row 6: Done button
        this.addRenderableWidget(Button.builder(
                Component.translatable("gui.done"),
                btn -> this.onClose())
                .pos(cx - 40, top + 172)
                .size(80, BUTTON_HEIGHT)
                .build());
    }

    private Component getAutoFishLabel() {
        String key = state.isEnabled()
                ? "autostarcatcher.config.autofish.on"
                : "autostarcatcher.config.autofish.off";
        return Component.translatable(key);
    }

    private Component getTreasureLabel() {
        String key = state.isTreasurePriority()
                ? "autostarcatcher.config.treasure.on"
                : "autostarcatcher.config.treasure.off";
        return Component.translatable(key);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);

        int cx = this.width / 2;
        int top = this.height / 2 - PANEL_HEIGHT / 2;

        // Panel background
        graphics.fill(cx - PANEL_WIDTH / 2, top,
                cx + PANEL_WIDTH / 2, top + PANEL_HEIGHT, 0xCC000000);

        // Title
        Component title = Component.translatable("autostarcatcher.config.title");
        int titleWidth = this.font.width(title);
        graphics.drawString(this.font, title, cx - titleWidth / 2, top + 10, 0xFFFFFFFF);

        // Draw labels and values for numeric settings
        // Treasure threshold
        drawConfigRow(graphics, cx, top + 80,
                Component.translatable("autostarcatcher.config.treasure_threshold",
                        state.getTreasureThreshold()));

        // Min recast delay
        drawConfigRow(graphics, cx, top + 110,
                Component.translatable("autostarcatcher.config.min_recast_delay",
                        state.getMinRecastDelay()));

        // Max recast delay
        drawConfigRow(graphics, cx, top + 140,
                Component.translatable("autostarcatcher.config.max_recast_delay",
                        state.getMaxRecastDelay()));

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    /** Draw a centered label for a numeric config row. */
    private void drawConfigRow(GuiGraphics graphics, int cx, int y, Component label) {
        int labelWidth = this.font.width(label);
        graphics.drawString(this.font, label, cx - labelWidth / 2, y + 4, 0xFFFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
