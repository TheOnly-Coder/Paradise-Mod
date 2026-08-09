package com.theonlycoder.paradisemod.client;

import com.theonlycoder.paradisemod.ParadiseMod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client-side event handlers for the Paradise dimension.
 * Overrides fog color to bright yellow and adjusts fog distance.
 */
@Mod.EventBusSubscriber(modid = ParadiseMod.MODID, value = Dist.CLIENT)
public class ClientEvents {

    private static final int YELLOW_FOG_COLOR = 0xFFFF55;
    private static final float FOG_START = 19.2f;  // slightly further than nether (~10.2)
    private static final float FOG_END = 128.0f;

    @SuppressWarnings("deprecation")
    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (event.getCamera().getEntity().level().dimension() == ParadiseMod.PARADISE_LEVEL_KEY) {
            event.setNearPlaneDistance(FOG_START);
            event.setFarPlaneDistance(FOG_END);
            event.setCanceled(true);
        }
    }

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void onComputeFogColor(ViewportEvent.ComputeFogColor event) {
        if (event.getCamera().getEntity().level().dimension() == ParadiseMod.PARADISE_LEVEL_KEY) {
            float r = ((YELLOW_FOG_COLOR >> 16) & 0xFF) / 255.0f;
            float g = ((YELLOW_FOG_COLOR >> 8) & 0xFF) / 255.0f;
            float b = (YELLOW_FOG_COLOR & 0xFF) / 255.0f;
            event.setRed(r);
            event.setGreen(g);
            event.setBlue(b);
        }
    }
}