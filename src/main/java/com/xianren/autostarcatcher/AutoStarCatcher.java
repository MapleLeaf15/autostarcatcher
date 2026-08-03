package com.xianren.autostarcatcher;

import com.xianren.autostarcatcher.config.KeyBindings;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(AutoStarCatcher.MOD_ID)
public class AutoStarCatcher {

    public static final String MOD_ID = "autostarcatcher";

    public AutoStarCatcher() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::onClientSetup);
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        KeyBindings.init();
        // AutoFishHudOverlay is registered automatically via @EventBusSubscriber
    }
}
