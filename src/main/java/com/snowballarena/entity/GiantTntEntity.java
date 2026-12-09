package com.snowballarena.entity;

import com.snowballarena.game.ArenaGameManager;
import com.snowballarena.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

public class GiantTntEntity extends ThrowableProjectile {
    private static final EntityDataAccessor<Float> DATA_SCALE =
            SynchedEntityData.defineId(GiantTntEntity.class, EntityDataSerializers.FLOAT);

    public GiantTntEntity(EntityType<? extends GiantTntEntity> type, Level level) {
        super(type, level);
    }

    public GiantTntEntity(Level level, LivingEntity owner, float scale) {
        super(ModEntities.GIANT_TNT.get(), owner, level);
        setScale(scale);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_SCALE, 1.5F);
    }

    public float getScale() {
        return this.entityData.get(DATA_SCALE);
    }

    public void setScale(float scale) {
        this.entityData.set(DATA_SCALE, Math.max(1.0F, Math.min(3.5F, scale)));
    }

    @Override
    protected float getGravity() {
        return 0.04F;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (target instanceof AirDropEntity || target instanceof ArenaSnowballEntity) {
            return false;
        }
        if (this.tickCount < 6 && target == getOwner()) {
            return false;
        }
        return super.canHitEntity(target);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            this.level().addParticle(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.5, getZ(), 0, 0.03, 0);
            this.level().addParticle(ParticleTypes.FLAME, getX(), getY() + 0.5, getZ(), 0, 0.02, 0);
            return;
        }

        if (this.level() instanceof ServerLevel serverLevel) {
            if (this.tickCount >= 60 || getY() < 40.0) {
                detonate(serverLevel);
            }
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
            detonate(serverLevel);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
            detonate(serverLevel);
        }
    }

    public void detonateNow(ServerLevel serverLevel) {
        detonate(serverLevel);
    }

    private void detonate(ServerLevel serverLevel) {
        if (this.isRemoved()) {
            return;
        }
        Entity owner = getOwner();
        this.discard();
        ArenaGameManager mgr = ArenaGameManager.get(serverLevel.getServer());
        mgr.onTntDetonated(owner, getUUID());
        mgr.handleGiantTntExplosion(serverLevel, position(), owner, getScale());
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("BlastScale", getScale());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("BlastScale")) {
            setScale(tag.getFloat("BlastScale"));
        }
    }
}
