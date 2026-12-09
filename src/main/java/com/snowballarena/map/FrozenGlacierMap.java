package com.snowballarena.map;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Frozen Viking Glacier Archipelago (Architectural Overhaul, arena_snow weather):
 * - Fractured central glacier (r~31, Y=100..110) with textured ice strata, dark rock veins,
 *   spruce braking boardwalks, dock campfires, and craggy icicle keel hanging down to Y=97
 * - Sub-glacial cross-tunnels & 4 amethyst-lit crystal vaults (Y=103..107)
 * - Central Crystal-Buttress Glacial Cathedral Spire (Y=111..136) with amethyst ribs & soul lanterns
 * - 8 Satellite Icebergs (r=41) with Viking A-frame timber watchtowers, campfires, & thick icicle keels
 * - All 8 radial walkways, 4 arched high bridges, and the r=39 ring skyway fortified to 5-wide, 3-4 layers thick
 */
public final class FrozenGlacierMap {
    private FrozenGlacierMap() {
    }

    public static MapBlueprint build() {
        MapBlueprint bp = new MapBlueprint(ArenaMapType.GLACIER.getId(), ArenaMapType.GLACIER.getDisplayName());

        BlockState packedIce = Blocks.PACKED_ICE.defaultBlockState();
        BlockState blueIce = Blocks.BLUE_ICE.defaultBlockState();
        BlockState snow = Blocks.SNOW_BLOCK.defaultBlockState();
        BlockState calcite = Blocks.CALCITE.defaultBlockState();
        BlockState cobbledDeepslate = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        BlockState tuff = Blocks.TUFF.defaultBlockState();
        BlockState darkPrismarine = Blocks.DARK_PRISMARINE.defaultBlockState();
        BlockState prismarineBrick = Blocks.PRISMARINE_BRICKS.defaultBlockState();
        BlockState amethyst = Blocks.AMETHYST_BLOCK.defaultBlockState();
        BlockState sprucePlanks = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState spruceLog = MapDetailHelper.axisPillar(Blocks.SPRUCE_LOG, Direction.Axis.Y);
        BlockState strippedSpruce = MapDetailHelper.axisPillar(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Y);
        BlockState spruceFence = Blocks.SPRUCE_FENCE.defaultBlockState();
        BlockState spruceSlabTop = MapDetailHelper.slab(Blocks.SPRUCE_SLAB, SlabType.TOP);
        BlockState seaLantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState pearlescentFroglight = Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
        BlockState soulLanternHang = MapDetailHelper.hangingLantern(true);
        BlockState soulLanternStand = MapDetailHelper.standingLantern(true);
        BlockState lightBlueGlass = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
        BlockState cyanGlass = Blocks.CYAN_STAINED_GLASS.defaultBlockState();
        BlockState chainY = MapDetailHelper.chain(Direction.Axis.Y);
        BlockState litCampfire = MapDetailHelper.litCampfire(Direction.NORTH);

        BlockState[] topIcePalette = {packedIce, packedIce, blueIce, snow, calcite, packedIce};
        BlockState[] keelRockPalette = {packedIce, cobbledDeepslate, tuff, darkPrismarine, packedIce};

        // 1. Massive Central Fractured Glacier (r ~ 31.0, Y=100..110) with stratified ice & dark rock veins
        for (int x = -33; x <= 33; x++) {
            for (int z = -33; z <= 33; z++) {
                double angle = Math.atan2(z, x);
                double edgeMod = 2.2 * Math.sin(angle * 4.0) + 1.1 * Math.cos(angle * 7.0);
                double rMax = 30.8 + edgeMod;
                double d = Math.sqrt(x * x + z * z);
                if (d <= rMax) {
                    BlockState top;
                    if (d <= 22.0 && (Math.abs(x) <= 1 || Math.abs(z) <= 1)) {
                        top = (Math.abs(x) == 0 && Math.abs(z) % 4 == 0) ? strippedSpruce : sprucePlanks;
                    } else if (d > rMax - 1.5) {
                        top = darkPrismarine;
                    } else {
                        top = MapDetailHelper.pickNoise(x, 110, z, topIcePalette);
                    }
                    bp.set(x, 110, z, top);
                    bp.set(x, 109, z, MapDetailHelper.pickNoise(x, 109, z, packedIce, blueIce, snow));
                    bp.set(x, 108, z, packedIce);
                    bp.set(x, 107, z, MapDetailHelper.pickNoise(x, 107, z, prismarineBrick, packedIce, darkPrismarine));
                    if (d <= rMax - 1.0) bp.set(x, 106, z, blueIce);
                    if (d <= rMax - 2.0) bp.set(x, 105, z, MapDetailHelper.pickNoise(x, 105, z, keelRockPalette));
                    if (d <= rMax - 3.2) bp.set(x, 104, z, packedIce);
                    if (d <= rMax - 4.5) bp.set(x, 103, z, darkPrismarine);
                    if (d <= rMax - 6.5) bp.set(x, 102, z, cobbledDeepslate);
                    if (d <= rMax - 8.5) bp.set(x, 101, z, blueIce);
                    if (d <= 21.0) bp.set(x, 100, z, tuff);
                }
            }
        }
        MapDetailHelper.addHangingUndersideSpires(bp, 29, 103, 97, packedIce, darkPrismarine, seaLantern);

        // 2. Sub-Glacial Crystal Vaults & Tunnels (Y=103..107)
        for (int r = -22; r <= 22; r++) {
            for (int w = -1; w <= 1; w++) {
                bp.set(r, 103, w, w == 0 ? prismarineBrick : blueIce);
                bp.set(r, 102, w, darkPrismarine);
                bp.clearBox(r, 104, w, r, 107, w);
                bp.set(w, 103, r, w == 0 ? prismarineBrick : blueIce);
                bp.set(w, 102, r, darkPrismarine);
                bp.clearBox(w, 104, r, w, 107, r);
            }
            if (Math.abs(r) % 5 == 0 && Math.abs(r) > 2) {
                bp.set(r, 108, 0, pearlescentFroglight);
                bp.set(0, 108, r, pearlescentFroglight);
                bp.set(r, 107, 0, soulLanternHang);
                bp.set(0, 107, r, soulLanternHang);
            }
        }
        int[][] iceVaults = {{14, 14}, {-14, 14}, {14, -14}, {-14, -14}};
        for (int[] v : iceVaults) {
            bp.fillBox(v[0] - 4, 102, v[1] - 4, v[0] + 4, 103, v[1] + 4, darkPrismarine);
            bp.clearBox(v[0] - 3, 104, v[1] - 3, v[0] + 3, 107, v[1] + 3);
            bp.set(v[0], 103, v[1], amethyst);
            bp.set(v[0], 107, v[1], soulLanternHang);
            int sx = Integer.signum(v[0]);
            for (int x = 0; x != v[0]; x += sx) {
                bp.set(x, 103, v[1], blueIce);
                bp.clearBox(x, 104, v[1], x, 107, v[1]);
            }
            for (int step = 0; step < 7; step++) {
                int stZ = v[1] + Integer.signum(v[1]) * step;
                bp.set(v[0], 104 + step, stZ, sprucePlanks);
                bp.set(v[0], 103 + step, stZ, darkPrismarine);
                bp.clearBox(v[0], 105 + step, stZ, v[0], 112, stZ);
            }
        }

        // 3. Central Hollow Glacial Cathedral Spire (r=8 -> 3, Y=111..136) + Flying Buttresses
        for (int y = 111; y <= 130; y++) {
            double outerR = y <= 120 ? 8.4 : (y <= 127 ? 6.4 : 5.4);
            double innerR = outerR - 1.6;
            for (int dx = -9; dx <= 9; dx++) {
                for (int dz = -9; dz <= 9; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d <= outerR) {
                        if (y == 119 || y == 127) {
                            bp.set(dx, y, dz, d >= innerR ? darkPrismarine : (Math.abs(dx) <= 1 || Math.abs(dz) <= 1 ? pearlescentFroglight : sprucePlanks));
                        } else if (d >= innerR) {
                            boolean door = (Math.abs(dx) <= 1 || Math.abs(dz) <= 1) && (y <= 114 || (y >= 120 && y <= 123));
                            boolean win = !door && (y == 116 || y == 124) && (Math.abs(dx) <= 3 || Math.abs(dz) <= 3);
                            if (!door) {
                                bp.set(dx, y, dz, win ? (y == 116 ? cyanGlass : lightBlueGlass)
                                        : ((Math.abs(dx) <= 1 || Math.abs(dz) <= 1) ? spruceLog
                                        : MapDetailHelper.pickNoise(dx, y, dz, packedIce, blueIce, prismarineBrick)));
                            } else {
                                bp.clear(dx, y, dz);
                            }
                        } else {
                            bp.clear(dx, y, dz);
                        }
                    }
                }
            }
        }
        // Exterior Flying Buttress Ribs & Campfire Braziers around Cathedral Base
        for (int[] dir : new int[][]{{1, 1}, {-1, 1}, {1, -1}, {-1, -1}}) {
            for (int step = 0; step < 5; step++) {
                int bx = dir[0] * (9 - step);
                int bz = dir[1] * (9 - step);
                bp.fillBox(bx, 111, bz, bx, 113 + step * 2, bz, darkPrismarine);
                bp.set(bx, 114 + step * 2, bz, amethyst);
            }
            bp.set(dir[0] * 10, 111, dir[1] * 10, darkPrismarine);
            bp.set(dir[0] * 10, 112, dir[1] * 10, litCampfire);
        }

        // Central Crystal Column & Spiral Staircase inside Cathedral (Y=111..136)
        for (int y = 111; y <= 136; y++) {
            bp.set(0, y, 0, (y % 4 == 0) ? seaLantern : ((y % 2 == 0) ? amethyst : blueIce));
        }
        for (int y = 111; y <= 127; y++) {
            double ang = Math.toRadians(y * 22.0);
            for (double rad = 2.6; rad <= 4.6; rad += 0.9) {
                int sx = (int) Math.round(rad * Math.cos(ang));
                int sz = (int) Math.round(rad * Math.sin(ang));
                bp.set(sx, y, sz, (y % 3 == 0) ? sprucePlanks : snow);
                int nx = (int) Math.round(rad * Math.cos(ang + 0.18));
                int nz = (int) Math.round(rad * Math.sin(ang + 0.18));
                bp.set(nx, y, nz, (y % 3 == 0) ? sprucePlanks : snow);
            }
        }
        bp.fillCylinder(0, 128, 128, 0, 5.4, prismarineBrick);
            bp.fillRing(0, 129, 129, 0, 4.4, 5.4, cyanGlass);
            bp.set(0, 135, 0, amethyst);
            bp.set(0, 136, 0, seaLantern);
            for (int[] cs : new int[][]{{3, 0}, {-3, 0}, {0, 3}, {0, -3}}) {
                bp.clearBox(cs[0] - 1, 129, cs[1] - 1, cs[0] + 1, 131, cs[1] + 1);
                bp.addSafeSpawn(cs[0], 129, cs[1], prismarineBrick);
            }

        // 4. 8 Large Satellite Viking Icebergs with Peaked A-Frame Timber Towers (r=41)
        for (int i = 0; i < 8; i++) {
            double ang = Math.toRadians(i * 45.0);
            int fx = (int) Math.round(41.0 * Math.cos(ang));
            int fz = (int) Math.round(41.0 * Math.sin(ang));
            int fy = (i % 2 == 0) ? 110 : 112;

            // Thick Stratified Iceberg Keel (r=9.8, 9 layers + hanging icicles)
            for (int dx = -10; dx <= 10; dx++) {
                for (int dz = -10; dz <= 10; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d <= 9.8) {
                        BlockState top = (d <= 3.0) ? snow : MapDetailHelper.pickNoise(fx + dx, fy, fz + dz, blueIce, packedIce, calcite);
                        bp.set(fx + dx, fy, fz + dz, top);
                        if (d <= 9.6) bp.set(fx + dx, fy - 1, fz + dz, packedIce);
                        if (d <= 8.8) bp.set(fx + dx, fy - 2, fz + dz, darkPrismarine);
                        if (d <= 7.4) bp.set(fx + dx, fy - 3, fz + dz, packedIce);
                        if (d <= 6.2) bp.set(fx + dx, fy - 4, fz + dz, cobbledDeepslate);
                        if (d <= 4.9) bp.set(fx + dx, fy - 5, fz + dz, blueIce);
                        if (d <= 3.5) bp.set(fx + dx, fy - 6, fz + dz, tuff);
                        if (d <= 2.2) bp.set(fx + dx, fy - 7, fz + dz, amethyst);
                        if (d <= 1.2) bp.set(fx + dx, fy - 8, fz + dz, seaLantern);
                    }
                }
            }

            // Hollow Viking Timber-and-Prismarine Watchtower (Y = fy+1 .. fy+10) + Pitched Roof (fy+11..fy+13)
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    boolean border = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                    boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 3;
                    for (int y = fy + 1; y <= fy + 9; y++) {
                        if (y == fy + 5 || y == fy + 9) {
                            bp.set(fx + dx, y, fz + dz, border ? spruceLog : sprucePlanks);
                            if (y == fy + 9) {
                                bp.set(fx + dx, y - 1, fz + dz, spruceSlabTop);
                            }
                        } else if (border) {
                            boolean door = !corner && (dx == 0 || dz == 0) && y <= fy + 3;
                            boolean win = !corner && (dx == 0 || dz == 0) && (y == fy + 7);
                            if (!door) {
                                bp.set(fx + dx, y, fz + dz, corner ? spruceLog : (win ? cyanGlass : packedIce));
                            }
                        } else {
                            bp.clear(fx + dx, y, fz + dz);
                        }
                    }
                }
            }
            // Viking A-frame roof rim + hanging soul lantern chandelier & dock campfire
            for (int r = -4; r <= 4; r++) {
                bp.set(fx + r, fy + 10, fz - 4, MapDetailHelper.stair(Blocks.SPRUCE_STAIRS, Direction.SOUTH, Half.BOTTOM));
                bp.set(fx + r, fy + 10, fz + 4, MapDetailHelper.stair(Blocks.SPRUCE_STAIRS, Direction.NORTH, Half.BOTTOM));
                bp.set(fx - 4, fy + 10, fz + r, MapDetailHelper.stair(Blocks.SPRUCE_STAIRS, Direction.EAST, Half.BOTTOM));
                bp.set(fx + 4, fy + 10, fz + r, MapDetailHelper.stair(Blocks.SPRUCE_STAIRS, Direction.WEST, Half.BOTTOM));
            }
            bp.set(fx, fy + 10, fz, seaLantern);
            bp.set(fx, fy + 8, fz, soulLanternHang);
            bp.set(fx - 3, fy + 10, fz - 3, soulLanternStand);
            bp.set(fx + 3, fy + 10, fz + 3, soulLanternStand);
            bp.set(fx + 5, fy + 1, fz, litCampfire);
            bp.set(fx + 6, fy + 1, fz, spruceFence);

            // Exterior staircase climbing up the watchtower to roof deck
            for (int s = 0; s < 5; s++) {
                bp.set(fx + 4, fy + 1 + s, fz - 2 + s, sprucePlanks);
                bp.set(fx - 2 + s, fy + 5 + s, fz + 4, sprucePlanks);
            }
            bp.addSafeSpawn(fx, fy + 10, fz + 1, sprucePlanks);
            if (i % 2 == 1) {
                bp.addSafeSpawn(fx, fy + 10, fz - 1, sprucePlanks);
            }
        }

        // 5. ALL Bridges Fortified to 5-Wide, 3-4 Layers Thick Arched Spans!
        for (int i = 0; i < 8; i++) {
            double ang = Math.toRadians(i * 45.0);
            // Lower radial bridges (r=26..35, crisp 2-block gap at r=30..31)
            MapDetailHelper.buildFortifiedRadialSpan(bp, ang, 25.0, 36.0, 110, 0.5, 2,
                    sprucePlanks, strippedSpruce, darkPrismarine, packedIce, seaLantern,
                    30.0, 31.2);
            // High arched ice cathedral sky-bridges out to all 4 cardinal watchtowers!
            if (i % 2 == 0) {
                MapDetailHelper.buildFortifiedRadialSpan(bp, ang, 7.0, 37.0, 119, 4.0, 2,
                        blueIce, packedIce, prismarineBrick, darkPrismarine, pearlescentFroglight,
                        21.4, 22.8);
            }
        }

        // Fortified 5-wide, 3-layer thick Outer Circular Sky-Ring linking all 8 icebergs at r=39, Y=115
        for (int i = 0; i < 8; i++) {
            double startDeg = i * 45.0 + 7.0;
            double endDeg = (i + 1) * 45.0 - 7.0;
            double midDeg = (startDeg + endDeg) * 0.5;
            MapDetailHelper.buildFortifiedRingArc(bp, 39.0, startDeg, endDeg, 115,
                    packedIce, blueIce, darkPrismarine, cobbledDeepslate, seaLantern,
                    midDeg - 2.0, midDeg + 2.0);
        }

        // 6. Sculpted Glacial Ice Spikes, Viking Longship Harbors (Z=±29) & Cathedral Amethyst Chandelier
        for (int dirZ : new int[]{-1, 1}) {
            // Moored Viking Longship Dragon-Prow Hull at (0, 111, dirZ * 30)
            int sz = dirZ * 30;
            for (int dx = -6; dx <= 6; dx++) {
                int hw = Math.max(1, 3 - Math.abs(dx) / 2);
                for (int dz = -hw; dz <= hw; dz++) {
                    bp.set(dx, 111, sz + dz, darkPrismarine);
                    bp.set(dx, 112, sz + dz, (Math.abs(dz) == hw) ? spruceLog : sprucePlanks);
                }
            }
            // Mast & Striped Viking Sail (cyanGlass / snow) + Dragon Head Prow
            bp.fillBox(0, 113, sz, 0, 121, sz, spruceLog);
            bp.fillBox(-3, 116, sz, 3, 120, sz, snow);
            for (int sx = -3; sx <= 3; sx += 2) {
                bp.fillBox(sx, 116, sz, sx, 120, sz, lightBlueGlass);
            }
            bp.set(6, 113, sz, amethyst);
            bp.set(7, 114, sz, pearlescentFroglight);
        }
        // 4 Diagonal Leaning Glacial Crystal Spikes piercing out of Glacier (r=23..29)
        for (int[] sc : new int[][]{{1, 1}, {-1, 1}, {1, -1}, {-1, -1}}) {
            for (int t = 0; t <= 8; t++) {
                int sx = sc[0] * (20 + t);
                int sz = sc[1] * (20 + t);
                int sy = 111 + t;
                bp.fillBox(sx - 1, sy, sz - 1, sx + 1, sy, sz + 1, (t % 3 == 0) ? amethyst : ((t % 2 == 0) ? blueIce : packedIce));
                bp.set(sx, sy + 1, sz, t == 8 ? pearlescentFroglight : lightBlueGlass);
            }
        }
        // Central Cathedral Hanging Amethyst Chandelier
        for (int[] o : new int[][]{{3, 0}, {-3, 0}, {0, 3}, {0, -3}}) {
            bp.set(o[0], 118, o[1], chainY);
            bp.set(o[0], 117, o[1], amethyst);
            bp.set(o[0], 116, o[1], soulLanternHang);
        }

        return bp;
    }
}
