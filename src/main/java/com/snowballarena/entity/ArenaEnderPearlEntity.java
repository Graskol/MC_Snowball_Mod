package com.snowballarena.entity;

import com.snowballarena.game.ArenaGameManager;
import com.snowballarena.registry.ModEntities;
import com.snowballarena.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class ArenaEnderPearlEntity extends ThrowableItemProjectile {

    public ArenaEnderPearlEntity(EntityType<? extends ArenaEnderPearlEntity> type, Level level) {
        super(type, level);
    }

    public ArenaEnderPearlEntity(Level level, LivingEntity owner) {
        super(ModEntities.ARENA_ENDER_PEARL.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.ARENA_ENDER_PEARL.get();
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (target instanceof AirDropEntity || target instanceof ArenaSnowballEntity || target == getOwner()) {
            return false;
        }
        return super.canHitEntity(target);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            this.level().addParticle(ParticleTypes.PORTAL, getX(), getY(), getZ(),
                    (random.nextDouble() - 0.5) * 0.2, (random.nextDouble() - 0.5) * 0.2, (random.nextDouble() - 0.5) * 0.2);
            return;
        }

        if (!this.level().isClientSide() && (this.tickCount > 120 || getY() < -64.0)) {
            discard();
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide() && !this.isRemoved() && this.level() instanceof ServerLevel serverLevel) {
            Entity owner = getOwner();
            if (owner instanceof ServerPlayer player && !player.isSpectator()
                    && !player.hasDisconnected() && player.level() == serverLevel) {
                double lx = getX();
                double ly = getY();
                double lz = getZ();
                if (result instanceof BlockHitResult bhr) {
                    Vec3 loc = bhr.getLocation();
                    Vec3 n = Vec3.atLowerCornerOf(bhr.getDirection().getNormal());
                    lx = loc.x + n.x * 0.55;
                    ly = loc.y + n.y * 0.55;
                    lz = loc.z + n.z * 0.55;
                }
                ArenaGameManager.get(serverLevel.getServer()).handleEnderPearlLanding(serverLevel, player, lx, ly, lz);
            }
            discard();
        }
    }
}
