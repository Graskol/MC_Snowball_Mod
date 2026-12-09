package com.snowballarena.registry;

import com.snowballarena.SnowballArenaMod;
import com.snowballarena.entity.AirDropEntity;
import com.snowballarena.entity.ArenaEnderPearlEntity;
import com.snowballarena.entity.ArenaSnowballEntity;
import com.snowballarena.entity.GiantTntEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, SnowballArenaMod.MODID);

    public static final RegistryObject<EntityType<ArenaSnowballEntity>> ARENA_SNOWBALL =
            ENTITIES.register("arena_snowball", () -> EntityType.Builder.<ArenaSnowballEntity>of(
                            ArenaSnowballEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(6)
                    .updateInterval(10)
                    .build("arena_snowball"));

    public static final RegistryObject<EntityType<GiantTntEntity>> GIANT_TNT =
            ENTITIES.register("giant_tnt", () -> EntityType.Builder.<GiantTntEntity>of(
                            GiantTntEntity::new, MobCategory.MISC)
                    .sized(0.98F, 0.98F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .build("giant_tnt"));

    public static final RegistryObject<EntityType<ArenaEnderPearlEntity>> ARENA_ENDER_PEARL =
            ENTITIES.register("arena_ender_pearl", () -> EntityType.Builder.<ArenaEnderPearlEntity>of(
                            ArenaEnderPearlEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(6)
                    .updateInterval(5)
                    .build("arena_ender_pearl"));

    public static final RegistryObject<EntityType<AirDropEntity>> AIR_DROP =
            ENTITIES.register("air_drop", () -> EntityType.Builder.<AirDropEntity>of(
                            AirDropEntity::new, MobCategory.MISC)
                    .sized(0.95F, 0.95F)
                    .clientTrackingRange(12)
                    .updateInterval(2)
                    .build("air_drop"));

    private ModEntities() {
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
    }
}
