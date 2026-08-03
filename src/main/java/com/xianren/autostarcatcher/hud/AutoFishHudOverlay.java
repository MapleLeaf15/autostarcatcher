package com.xianren.autostarcatcher.hud;

import com.xianren.autostarcatcher.AutoFishState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// HUD disabled - keeping only the action bar message
// @Mod.EventBusSubscriber(value = Dist.CLIENT)
public class AutoFishHudOverlay {

    private static final int BACKGROUND_COLOR = 0x88000000;  // semi-transparent black
    private static final int ON_COLOR  = 0xFF55FF55;         // green
    private static final int OFF_COLOR = 0xFFFF5555;         // red

    @SubscribeEvent
    public static void onRenderOverlay(RenderGuiOverlayEvent.Post event) {
        // Only render once per frame, not once per overlay element
        if (event.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.renderDebug) return;

        AutoFishState state = AutoFishState.getInstance();
        String translationKey = state.isEnabled()
                ? "autostarcatcher.hud.on"
                : "autostarcatcher.hud.off";
        Component text = Component.translatable(translationKey);

        GuiGraphics graphics = event.getGuiGraphics();
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int textWidth = mc.font.width(text);
        int x = screenWidth - textWidth - 16;
        int y = 10;
        int padding = 4;

        int color = state.isEnabled() ? ON_COLOR : OFF_COLOR;

        // Draw semi-transparent background behind text
        graphics.fill(x - padding, y - padding, x + textWidth + padding, y + 12 + padding, BACKGROUND_COLOR);
        // Draw status text
        graphics.drawString(mc.font, text, x, y, color);
    }
}
