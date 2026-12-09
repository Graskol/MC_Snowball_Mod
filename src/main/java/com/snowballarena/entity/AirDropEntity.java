package com.snowballarena.entity;

import com.snowballarena.game.ArenaGameManager;
import com.snowballarena.game.PowerUpType;
import com.snowballarena.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * Sky supply air-drop entity.
 * Falls dynamically onto solid blocks and resumes falling if the supporting blocks are destroyed.
 */
public class AirDropEntity extends Entity {
    public static final double FALL_SPEED = 0.28;

    private static final EntityDataAccessor<Boolean> DATA_LANDED =
            SynchedEntityData.defineId(AirDropEntity.class, EntityDataSerializers.BOOLEAN);

    private PowerUpType powerUpType = PowerUpType.FIREWORK;
    private double targetY = 105.0;
    private boolean beaconTriggered = false;
    private final BlockPos.MutableBlockPos scratchPos = new BlockPos.MutableBlockPos();

    public AirDropEntity(EntityType<? extends AirDropEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public AirDropEntity(Level level, double x, double startY, double z, double targetY, PowerUpType powerUpType) {
        this(ModEntities.AIR_DROP.get(), level);
        setPos(x, startY, z);
        this.targetY = targetY;
        setPowerUpType(powerUpType);
        setGlowingTag(true);
        setCustomName(Component.literal("§e§l✦ 神秘补给箱 ✦"));
        setCustomNameVisible(true);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_LANDED, false);
    }

    public PowerUpType getPowerUpType() {
        return this.powerUpType;
    }

    public void setPowerUpType(PowerUpType type) {
        this.powerUpType = type != null ? type : PowerUpType.FIREWORK;
    }

    public boolean isLanded() {
        return this.entityData.get(DATA_LANDED);
    }

    public void setLanded(boolean landed) {
        this.entityData.set(DATA_LANDED, landed);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            if (!isLanded() && this.tickCount % 2 == 0) {
                this.level().addParticle(ParticleTypes.END_ROD,
                        getX() + (random.nextDouble() - 0.5) * 0.4,
                        getY() + 0.9,
                        getZ() + (random.nextDouble() - 0.5) * 0.4,
                        0, 0.04, 0);
            } else if (isLanded() && this.tickCount % 6 == 0) {
                this.level().addParticle(ParticleTypes.END_ROD,
                        getX() + (random.nextDouble() - 0.5) * 0.7,
                        getY() + 0.5,
                        getZ() + (random.nextDouble() - 0.5) * 0.7,
                        0, 0.02, 0);
            }
            return;
        }

        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        if (isLanded()) {
            if (this.tickCount % 4 == 0) {
                scratchPos.set(Mth.floor(getX()), Mth.floor(getY() - 0.15), Mth.floor(getZ()));
                VoxelShape shape = serverLevel.getBlockState(scratchPos).getCollisionShape(serverLevel, scratchPos);
                if (shape.isEmpty() || getY() > scratchPos.getY() + shape.max(Direction.Axis.Y) + 0.18) {
                    setLanded(false);
                }
            }
        }

        if (!isLanded()) {
            double nextY = getY() - FALL_SPEED;
            int scanStart = Mth.floor(getY() - 0.02);
            int scanEnd = Mth.floor(nextY - 0.05);
            int curBx = Mth.floor(getX());
            int curBz = Mth.floor(getZ());
            boolean hitSurface = false;
            for (int y = scanStart; y >= scanEnd; y--) {
                scratchPos.set(curBx, y, curBz);
                VoxelShape shape = serverLevel.getBlockState(scratchPos).getCollisionShape(serverLevel, scratchPos);
                if (!shape.isEmpty()) {
                    double topY = y + shape.max(Direction.Axis.Y);
                    if (topY >= nextY - 0.05 && topY <= getY() + 0.05) {
                        setPos(getX(), topY + 0.05, getZ());
                        setDeltaMovement(Vec3.ZERO);
                        this.hasImpulse = true;
                        setLanded(true);
                        hitSurface = true;
                        if (!beaconTriggered) {
                            beaconTriggered = true;
                            ArenaGameManager.get(serverLevel.getServer()).onAirDropLanded(serverLevel, this);
                        }
                        break;
                    }
                }
            }
            if (!hitSurface) {
                setPos(getX(), nextY, getZ());
                setDeltaMovement(0.0, -FALL_SPEED, 0.0);
                this.hasImpulse = true;
            }
        }

        // Direct player list scan (zero AABB & zero entity-tree lookup allocation)
        List<ServerPlayer> players = serverLevel.players();
        double dropX = getX();
        double dropY = getY();
        double dropZ = getZ();
        ArenaGameManager manager = null;
        for (int i = 0; i < players.size(); i++) {
            ServerPlayer player = players.get(i);
            if (!player.isAlive() || player.isSpectator()) {
                continue;
            }
            if (Math.abs(player.getX() - dropX) <= 1.85
                    && Math.abs(player.getZ() - dropZ) <= 1.85
                    && player.getY() <= dropY + 2.3
                    && (player.getY() + player.getBbHeight()) >= dropY - 1.35) {
                if (manager == null) {
                    manager = ArenaGameManager.get(serverLevel.getServer());
                }
                if (manager.tryPickupAirDrop(serverLevel, player, this)) {
                    discard();
                    return;
                }
            }
        }

        if (this.tickCount > 20 * 240 || getY() < 75.0) {
            discard();
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("PowerUp")) {
            setPowerUpType(PowerUpType.byOrdinalSafe(tag.getInt("PowerUp")));
        }
        if (tag.contains("Landed")) {
            setLanded(tag.getBoolean("Landed"));
        }
        if (tag.contains("TargetY")) {
            this.targetY = tag.getDouble("TargetY");
        }
        if (tag.contains("BeaconTriggered")) {
            this.beaconTriggered = tag.getBoolean("BeaconTriggered");
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("PowerUp", getPowerUpType().ordinal());
        tag.putBoolean("Landed", isLanded());
        tag.putDouble("TargetY", targetY);
        tag.putBoolean("BeaconTriggered", beaconTriggered);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}
