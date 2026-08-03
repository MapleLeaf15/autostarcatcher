package com.xianren.autostarcatcher.config;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class KeyBindings {

    public static final KeyMapping OPEN_CONFIG_KEY = new KeyMapping(
            "key.autostarcatcher.open_config",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            "category.autostarcatcher"
    );

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(OPEN_CONFIG_KEY);
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener(KeyBindings::onKeyInput);
    }

    private static void onKeyInput(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        if (OPEN_CONFIG_KEY.consumeClick()) {
            // Don't open panel if another screen is already open
            if (mc.screen != null) return;
            mc.setScreen(new ConfigScreen());
        }
    }
}
