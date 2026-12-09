package com.snowballarena.game;

import com.snowballarena.SnowballArenaMod;
import com.snowballarena.command.SnowballCommands;
import com.snowballarena.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SnowballArenaMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ArenaEvents {
    private ArenaEvents() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        ArenaGameManager.get(event.getServer()).onServerStarted();
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ArenaGameManager.clearServer(event.getServer());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            ArenaGameManager.get(event.getServer()).tick();
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        SnowballCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            ArenaGameManager.get(sp.server).onPlayerLogin(sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            ArenaGameManager.get(sp.server).onPlayerLogout(sp);
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            ArenaGameManager mgr = ArenaGameManager.get(sp.server);
            if ((mgr.isManagedLevel(sp.level()) || mgr.getPhase() != ArenaGameManager.Phase.LOBBY)
                    && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            ArenaGameManager mgr = ArenaGameManager.get(sp.server);
            if ((mgr.isManagedLevel(sp.level()) || mgr.getPhase() != ArenaGameManager.Phase.LOBBY)
                    && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        Player player = event.getPlayer();
        if (!(player instanceof ServerPlayer sp) || sp.isCreative()) {
            return;
        }
        ArenaGameManager mgr = ArenaGameManager.get(sp.server);
        if (mgr.isManagedLevel(sp.level()) || mgr.getPhase() != ArenaGameManager.Phase.LOBBY) {
            ItemStack tossed = event.getEntity().getItem().copy();
            event.setCanceled(true);
            if (tossed.is(ModItems.SKY_TOTEM.get())) {
                sp.getInventory().setItem(8, tossed);
            } else if (tossed.is(ModItems.INFINITE_SNOWBALL.get())) {
                sp.getInventory().setItem(0, tossed);
            } else {
                sp.getInventory().add(tossed);
            }
            sp.inventoryMenu.broadcastChanges();
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer sp && !sp.isCreative()) {
            if (ArenaGameManager.get(sp.server).isManagedLevel(sp.level())) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp && !sp.isCreative()) {
            if (ArenaGameManager.get(sp.server).isManagedLevel(sp.level())) {
                event.setCanceled(true);
            }
        }
    }
}
