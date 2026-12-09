package com.snowballarena.client;

import com.snowballarena.SnowballArenaMod;
import com.snowballarena.game.CoyoteJumpLogic;
import com.snowballarena.item.ChargeSnowballItem;
import com.snowballarena.network.CoyoteJumpPacket;
import com.snowballarena.network.DetonateTntPacket;
import com.snowballarena.network.FireSnowballPacket;
import com.snowballarena.network.LobbyCheckpointPacket;
import com.snowballarena.network.ModNetwork;
import com.snowballarena.registry.ModDimensions;
import com.snowballarena.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SnowballArenaMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientForgeEvents {
    private static final CoyoteJumpLogic COYOTE_JUMP = new CoyoteJumpLogic();
    private static boolean wasUseDown = false;
    private static boolean chargingSnowball = false;
    private static int snowballChargeTicks = 0;

    private ClientForgeEvents() {
    }

    public static boolean isChargingSnowball() {
        return chargingSnowball && snowballChargeTicks > 0;
    }

    public static int getSnowballChargeTicks() {
        return snowballChargeTicks;
    }

    private static void resetChargeState() {
        chargingSnowball = false;
        snowballChargeTicks = 0;
    }

    @SubscribeEvent
    public static void onClientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientArenaState.reset();
        ClientVolleyPool.clear();
        COYOTE_JUMP.reset();
        wasUseDown = false;
        resetChargeState();
    }

    @SubscribeEvent
    public static void onMovementInputUpdate(MovementInputUpdateEvent event) {
        Player player = event.getEntity();
        int phase = ClientArenaState.getPhaseOrdinal();
        if (phase == 1 && !player.isSpectator()) {
            Input input = event.getInput();
            input.forwardImpulse = 0.0F;
            input.leftImpulse = 0.0F;
            input.up = false;
            input.down = false;
            input.left = false;
            input.right = false;
            input.jumping = false;
            player.setSprinting(false);
            COYOTE_JUMP.reset();
            return;
        }

        boolean active = phase == 2 && !player.isSpectator();
        boolean ineligibleAir = player.isSpectator()
                || player.isFallFlying()
                || player.isInWater()
                || player.isInLava()
                || player.onClimbable()
                || player.isPassenger();
        boolean triggered = COYOTE_JUMP.tick(
                active,
                player.onGround(),
                player.getDeltaMovement().y,
                event.getInput().jumping,
                ineligibleAir
        );
        if (triggered) {
            Vec3 cur = player.getDeltaMovement();
            double vx = cur.x;
            double vz = cur.z;
            if (player.isSprinting()) {
                float yawRad = player.getYRot() * ((float) Math.PI / 180.0F);
                vx += -Mth.sin(yawRad) * 0.2;
                vz += Mth.cos(yawRad) * 0.2;
            }
            player.setDeltaMovement(vx, 0.42, vz);
            player.hasImpulse = true;
            player.resetFallDistance();
            player.playNotifySound(SoundEvents.SNOW_PLACE, SoundSource.PLAYERS, 0.65F, 1.45F);
            if (Minecraft.getInstance().getConnection() != null) {
                ModNetwork.sendToServer(new CoyoteJumpPacket());
            }
        }
    }

    @SubscribeEvent
    public static void onRenderGuiOverlayPre(RenderGuiOverlayEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        if ((mc.level.dimension().equals(ModDimensions.ARENA) || mc.level.dimension().equals(ModDimensions.ARENA_SNOW))
                && ArenaHudOverlay.hasAnyActiveDurationBar()
                && event.getOverlay() == VanillaGuiOverlay.EXPERIENCE_BAR.type()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            wasUseDown = false;
            resetChargeState();
            COYOTE_JUMP.reset();
            ClientVolleyPool.clear();
            return;
        }

        ClientArenaState.clientTick();
        ClientVolleyPool.tick(mc);

        if (mc.screen != null) {
            wasUseDown = false;
            resetChargeState();
            return;
        }

        while (ClientEvents.KEY_LOBBY_CHECKPOINT.consumeClick()) {
            if (mc.getConnection() != null
                    && mc.level.dimension().equals(ModDimensions.ARENA)
                    && ClientArenaState.getPhaseOrdinal() == 0) {
                ModNetwork.sendToServer(new LobbyCheckpointPacket());
            }
        }

        // Freeze horizontal & upward movement during 3-second countdown lock while leaving mouse look completely free
        if (ClientArenaState.getPhaseOrdinal() == 1 && !mc.player.isSpectator()) {
            Vec3 cur = mc.player.getDeltaMovement();
            mc.player.setDeltaMovement(0.0, Math.min(0.0, cur.y), 0.0);
        }

        boolean useDown = mc.options.keyUse.isDown();
        boolean justPressed = useDown && !wasUseDown;
        wasUseDown = useDown;

        if (ClientArenaState.getPhaseOrdinal() == 2 && !mc.player.isSpectator()) {
            if (justPressed && ClientArenaState.hasFlyingTnt() && mc.getConnection() != null) {
                ModNetwork.sendToServer(new DetonateTntPacket());
            }
            boolean holdingShovel = mc.player.getMainHandItem().is(ModItems.INFINITE_SNOWBALL.get())
                    || mc.player.getOffhandItem().is(ModItems.INFINITE_SNOWBALL.get());
            boolean chargeBuff = ClientArenaState.isChargeVolleyActive();

            if (!holdingShovel) {
                resetChargeState();
            } else if (chargeBuff) {
                if (useDown) {
                    chargingSnowball = true;
                    if (snowballChargeTicks < ChargeSnowballItem.MAX_CHARGE_TICKS) {
                        snowballChargeTicks++;
                        if (snowballChargeTicks % 5 == 0) {
                            float progress = ChargeSnowballItem.getChargeProgress(snowballChargeTicks);
                            mc.player.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS,
                                    0.25F, 0.85F + progress * 0.90F);
                        }
                        if (snowballChargeTicks == ChargeSnowballItem.MAX_CHARGE_TICKS) {
                            mc.player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS,
                                    0.35F, 1.55F);
                        }
                    }
                } else if (chargingSnowball) {
                    int toSend = snowballChargeTicks <= 2 ? 0 : snowballChargeTicks;
                    if (mc.getConnection() != null) {
                        ModNetwork.sendToServer(new FireSnowballPacket(toSend));
                    }
                    resetChargeState();
                }
            } else {
                resetChargeState();
                if (useDown && mc.getConnection() != null) {
                    ModNetwork.sendToServer(new FireSnowballPacket(0));
                }
            }

            // Support holding down Space to automatically deploy Elytra gliding mid-air
            if (ClientArenaState.getElytraRemainingTicks() > 0
                    && mc.options.keyJump.isDown()
                    && !mc.player.onGround()
                    && !mc.player.isFallFlying()
                    && !mc.player.isInWater()
                    && mc.player.getDeltaMovement().y < -0.04
                    && mc.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
                if (mc.player.tryToStartFallFlying() && mc.getConnection() != null) {
                    mc.getConnection().send(new ServerboundPlayerCommandPacket(
                            mc.player, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        ClientVolleyPool.render(event);
    }
}
