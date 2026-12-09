package com.snowballarena.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.snowballarena.SnowballArenaMod;
import com.snowballarena.registry.ModEntities;
import com.snowballarena.registry.ModItems;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = SnowballArenaMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientEvents {
    public static final KeyMapping KEY_LOBBY_CHECKPOINT = new KeyMapping(
            "key.snowballarena.parkour_checkpoint",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "key.categories.snowballarena"
    );

    private ClientEvents() {
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.ARENA_SNOWBALL.get(),
                ctx -> new ThrownItemRenderer<>(ctx, 1.15F, true));
        event.registerEntityRenderer(ModEntities.ARENA_ENDER_PEARL.get(),
                ctx -> new ThrownItemRenderer<>(ctx, 1.0F, true));
        event.registerEntityRenderer(ModEntities.GIANT_TNT.get(), GiantTntEntityRenderer::new);
        event.registerEntityRenderer(ModEntities.AIR_DROP.get(), AirDropEntityRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("arena_hud", ArenaHudOverlay.INSTANCE);
    }

    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> tintIndex == 0 ? 0x45D9FF : 0xFFFFFF, ModItems.CHARGE_SNOWBALL.get());
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(KEY_LOBBY_CHECKPOINT);
    }
}
