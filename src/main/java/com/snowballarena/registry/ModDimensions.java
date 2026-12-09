package com.snowballarena.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public final class ModDimensions {
    public static final ResourceKey<Level> ARENA = ResourceKey.create(
            Registries.DIMENSION,
            new ResourceLocation("snowballarena", "arena")
    );

    public static final ResourceKey<Level> ARENA_SNOW = ResourceKey.create(
            Registries.DIMENSION,
            new ResourceLocation("snowballarena", "arena_snow")
    );

    private ModDimensions() {
    }
}
