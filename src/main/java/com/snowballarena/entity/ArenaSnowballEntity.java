package com.snowballarena.entity;

import com.snowballarena.game.ArenaGameManager;
import com.snowballarena.registry.ModEntities;
import com.snowballarena.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

public class ArenaSnowballEntity extends ThrowableItemProjectile {
    private static final EntityDataAccessor<Boolean> DATA_EXPLOSIVE =
            SynchedEntityData.defineId(ArenaSnowballEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_CHARGED =
            SynchedEntityData.defineId(ArenaSnowballEntity.class, EntityDataSerializers.BOOLEAN);

    private float gravity = 0.02F;

    public ArenaSnowballEntity(EntityType<? extends ArenaSnowballEntity> type, Level level) {
        super(type, level);
    }

    public ArenaSnowballEntity(Level level, LivingEntity owner, boolean explosive, boolean charged, float gravity) {
        super(ModEntities.ARENA_SNOWBALL.get(), owner, level);
        setExplosive(explosive);
        setCharged(charged);
        this.gravity = gravity;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_EXPLOSIVE, false);
        this.entityData.define(DATA_CHARGED, false);
    }

    public boolean isExplosive() {
        return this.entityData.get(DATA_EXPLOSIVE);
    }

    public void setExplosive(boolean explosive) {
        this.entityData.set(DATA_EXPLOSIVE, explosive);
    }

    public boolean isCharged() {
        return this.entityData.get(DATA_CHARGED);
    }

    public void setCharged(boolean charged) {
        this.entityData.set(DATA_CHARGED, charged);
    }

    @Override
    protected Item getDefaultItem() {
        if (isExplosive()) {
            return ModItems.EXPLOSIVE_SNOWBALL_BUFF.get();
        }
        return isCharged() ? ModItems.CHARGE_SNOWBALL.get() : Items.SNOWBALL;
    }

    @Override
    protected float getGravity() {
        return this.gravity;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (target instanceof Player || target instanceof AirDropEntity || target instanceof GiantTntEntity) {
            return false;
        }
        return super.canHitEntity(target);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            if (isCharged() && this.tickCount % 2 == 0) {
                this.level().addParticle(ParticleTypes.SNOWFLAKE, getX(), getY(), getZ(), 0, 0.01, 0);
            }
            if (isExplosive() && (!isCharged() || this.tickCount % 2 == 0)) {
                this.level().addParticle(ParticleTypes.FLAME, getX(), getY(), getZ(), 0, 0, 0);
                this.level().addParticle(ParticleTypes.SMOKE, getX(), getY(), getZ(), 0, 0.01, 0);
            }
            return;
        }

        if (!this.level().isClientSide() && (this.tickCount > 80 || getY() < -64.0 || getY() > 320.0)) {
            discard();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
            ArenaGameManager.get(serverLevel.getServer())
                    .handleSnowballHitBlock(serverLevel, getOwner(), result.getBlockPos(), result.getDirection(),
                            isExplosive());
            discard();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Explosive", isExplosive());
        tag.putBoolean("Charged", isCharged());
        tag.putFloat("CustomGravity", gravity);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Explosive")) {
            setExplosive(tag.getBoolean("Explosive"));
        }
        if (tag.contains("Charged")) {
            setCharged(tag.getBoolean("Charged"));
        }
        if (tag.contains("CustomGravity")) {
            this.gravity = tag.getFloat("CustomGravity");
        }
    }
}
