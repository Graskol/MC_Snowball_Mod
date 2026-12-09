package com.snowballarena.map;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 云海九重琉璃塔 (Nine-Tier Glazed Sky Pagoda):
 * Iconic 75-block soaring nine-story Oriental tower with upturned cyan/prismarine flying eaves,
 * open vertical chandelier atrium connecting all 9 levels, and 4 flanking floating crane pavilions.
 */
public final class NineTierPagodaMap {
    private NineTierPagodaMap() {
    }

    public static MapBlueprint build() {
        MapBlueprint bp = new MapBlueprint(ArenaMapType.PAGODA.getId(), ArenaMapType.PAGODA.getDisplayName());

        BlockState smoothQuartz = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState quartzBricks = Blocks.QUARTZ_BRICKS.defaultBlockState();
        BlockState crimsonHyphae = Blocks.STRIPPED_CRIMSON_HYPHAE.defaultBlockState();
        BlockState crimsonPlanks = Blocks.CRIMSON_PLANKS.defaultBlockState();
        BlockState redNether = Blocks.RED_NETHER_BRICKS.defaultBlockState();
        BlockState darkPrismarine = Blocks.DARK_PRISMARINE.defaultBlockState();
        BlockState prismarineBricks = Blocks.PRISMARINE_BRICKS.defaultBlockState();
        BlockState warpedWart = Blocks.WARPED_WART_BLOCK.defaultBlockState();
        BlockState warpedPlanks = Blocks.WARPED_PLANKS.defaultBlockState();
        BlockState cyanConcrete = Blocks.CYAN_CONCRETE.defaultBlockState();
        BlockState deepslateTiles = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState polishedDeepslate = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState gold = Blocks.GOLD_BLOCK.defaultBlockState();
        BlockState shroomlight = Blocks.SHROOMLIGHT.defaultBlockState();
        BlockState seaLantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState lanternHang = MapDetailHelper.hangingLantern(false);
        BlockState soulLanternHang = MapDetailHelper.hangingLantern(true);
        BlockState blossomLeaves = MapDetailHelper.persistentLeaves(Blocks.CHERRY_LEAVES);

        // 1. Carved Temple Cloud Courtyard Plaza (Y=97..100, R=37..39)
        for (int y = 97; y <= 100; y++) {
            int rad = (y <= 98) ? 39 : (y == 99 ? 38 : 37);
            for (int x = -rad; x <= rad; x++) {
                for (int z = -rad; z <= rad; z++) {
                    int cheb = Math.max(Math.abs(x), Math.abs(z));
                    double euc = Math.hypot(x, z);
                    if (cheb <= rad && euc <= rad + 7.0) {
                        boolean crossPath = Math.abs(x) <= 2 || Math.abs(z) <= 2;
                        BlockState floor = crossPath
                                ? ((Math.abs(x + z) % 5 == 0) ? seaLantern : redNether)
                                : MapDetailHelper.pickNoise(x, y, z, smoothQuartz, quartzBricks, polishedDeepslate, cyanConcrete);
                        bp.set(x, y, z, floor);
                    }
                }
            }
        }
        MapDetailHelper.addHangingUndersideSpires(bp, 34, 97, 96, deepslateTiles, redNether, seaLantern);

        // 2. Nine Pagoda Stories (Y=101..163, 7 blocks per tier)
        for (int tier = 0; tier < 9; tier++) {
            int baseY = 101 + tier * 7;
            int radius = 24 - tier * 2; // 24 -> 8
            int shaftHole = Math.max(3, Math.min(7, radius - 5));

            // Carved story floor gallery with open central vertical skylight drop-shaft
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    int cheb = Math.max(Math.abs(x), Math.abs(z));
                    boolean isRim = cheb == radius;
                    boolean onBridge = (Math.abs(x) <= 1 || Math.abs(z) <= 1);
                    if (cheb <= radius && (cheb >= shaftHole || onBridge)) {
                        BlockState f = isRim ? crimsonPlanks
                                : ((cheb == shaftHole) ? gold
                                : MapDetailHelper.pickNoise(x, baseY, z, crimsonPlanks, warpedPlanks, smoothQuartz));
                        bp.set(x, baseY, z, f);
                    }
                }
            }

            // Crimson Lacquer Pillars at 8 points + Staggered Interior Staircase connecting to baseY+7
            for (int px : new int[]{-radius + 1, 0, radius - 1}) {
                for (int pz : new int[]{-radius + 1, 0, radius - 1}) {
                    if (px == 0 && pz == 0) {
                        continue;
                    }
                    bp.fillBox(px, baseY + 1, pz, px, baseY + 4, pz, crimsonHyphae);
                }
            }
            // Internal climbable stair flight climbing 7 blocks on alternating cardinal sides
            int sideDir = tier % 4;
            for (int step = 0; step < 7; step++) {
                int sy = baseY + 1 + step;
                int offset = radius - 3;
                if (sideDir == 0) {
                    bp.fillBox(-3 + step, sy, offset - 1, -3 + step, sy, offset, gold);
                } else if (sideDir == 1) {
                    bp.fillBox(offset - 1, sy, -3 + step, offset, sy, -3 + step, gold);
                } else if (sideDir == 2) {
                    bp.fillBox(3 - step, sy, -offset, 3 - step, sy, -offset + 1, gold);
                } else {
                    bp.fillBox(-offset, sy, 3 - step, -offset + 1, sy, 3 - step, gold);
                }
            }

            // Sweeping Glazed Flying-Eave Roof overhang at baseY + 5 .. baseY + 7
            int eaveR = radius + 4;
            for (int ey = 0; ey <= 1; ey++) {
                int rLayer = eaveR - ey * 2;
                int ry = baseY + 5 + ey;
                for (int x = -rLayer; x <= rLayer; x++) {
                    for (int z = -rLayer; z <= rLayer; z++) {
                        int cheb = Math.max(Math.abs(x), Math.abs(z));
                        if (cheb >= shaftHole - 1 && cheb >= radius - 2 && cheb <= rLayer) {
                            boolean tipCorner = (Math.abs(x) >= rLayer - 1 && Math.abs(z) >= rLayer - 1);
                            BlockState roofMat = MapDetailHelper.pickNoise(x, ry, z,
                                    darkPrismarine, prismarineBricks, warpedWart, cyanConcrete);
                            bp.set(x, ry, z, roofMat);
                            if (ey == 0 && tipCorner) {
                                // Iconic upturned flying corner curl with gold bell ornament
                                bp.set(x, ry + 1, z, prismarineBricks);
                                bp.set(x, ry + 2, z, gold);
                                bp.set(x, ry - 1, z, shroomlight);
                            }
                        }
                    }
                }
            }

            // Hanging lanterns beneath corner eaves
            for (int sx : new int[]{-eaveR + 1, eaveR - 1}) {
                for (int sz : new int[]{-eaveR + 1, eaveR - 1}) {
                    bp.set(sx, baseY + 4, sz, (tier % 2 == 0) ? lanternHang : soulLanternHang);
                }
            }
        }

        // 3. Summit Golden Lotus Spire (Y=164..170)
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                if (Math.max(Math.abs(x), Math.abs(z)) <= 6) {
                    bp.set(x, 164, z, MapDetailHelper.pickNoise(x, 164, z, gold, darkPrismarine, seaLantern));
                }
            }
        }
        bp.fillBox(-2, 165, -2, 2, 166, 2, Blocks.COPPER_BLOCK.defaultBlockState());
        bp.fillBox(-1, 167, -1, 1, 168, 1, gold);
        bp.fillBox(0, 169, 0, 0, 170, 0, seaLantern);

        // 4. Four Flanking Floating Crane Pavilions at Staggered Altitudes + Bridges to Pagoda
        int[][] pavilions = {
                {33, 115, 33}, {-33, 129, 33}, {33, 143, -33}, {-33, 155, -33}
        };
        for (int i = 0; i < pavilions.length; i++) {
            int px = pavilions[i][0], py = pavilions[i][1], pz = pavilions[i][2];
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -6; dz <= 6; dz++) {
                    if (Math.hypot(dx, dz) <= 6.2) {
                        bp.set(px + dx, py, pz + dz, MapDetailHelper.pickNoise(px + dx, py, pz + dz,
                                crimsonPlanks, smoothQuartz, gold));
                        bp.set(px + dx, py - 1, pz + dz, deepslateTiles);
                    }
                }
            }
            // Pavilion pillars & curved mini-roof
            for (int sx : new int[]{-4, 4}) {
                for (int sz : new int[]{-4, 4}) {
                    bp.fillBox(px + sx, py + 1, pz + sz, px + sx, py + 4, pz + sz, crimsonHyphae);
                }
            }
            bp.fillBox(px - 5, py + 5, pz - 5, px + 5, py + 5, pz + 5, prismarineBricks);
            bp.fillBox(px - 2, py + 6, pz - 2, px + 2, py + 6, pz + 2, warpedWart);
            bp.set(px, py + 7, pz, gold);
            bp.set(px + 5, py + 6, pz + 5, blossomLeaves);
            bp.set(px - 5, py + 6, pz - 5, blossomLeaves);

            // Connecting crimson cloud-bridge radially inward toward central Pagoda
            double dist = Math.hypot(px, pz);
            for (double u = 0.0; u <= 1.0; u += 0.05) {
                int bx = (int) Math.round(px * (1.0 - u * 0.55));
                int bz = (int) Math.round(pz * (1.0 - u * 0.55));
                bp.fillBox(bx - 1, py, bz - 1, bx + 1, py, bz + 1, crimsonPlanks);
                bp.set(bx, py - 1, bz, redNether);
            }
            // Corner beacon beneath pavilion
            bp.set(px, py - 2, pz, shroomlight);
        }

        // 5. 16 Summit Safe Spawns across Topmost Lotus Terrace (Y=165) & 9th-Tier Glazed Roof (Y=164)
        int[][] spawns = {
                {5, 165, 0}, {-5, 165, 0}, {0, 165, 5}, {0, 165, -5},
                {5, 165, 5}, {-5, 165, 5}, {5, 165, -5}, {-5, 165, -5},
                {9, 164, 0}, {-9, 164, 0}, {0, 164, 9}, {0, 164, -9},
                {9, 164, 5}, {-9, 164, 5}, {9, 164, -5}, {-9, 164, -5}
        };
        for (int[] sp : spawns) {
            bp.clearBox(sp[0] - 1, sp[1], sp[2] - 1, sp[0] + 1, sp[1] + 2, sp[2] + 1);
            bp.addSafeSpawn(sp[0], sp[1], sp[2], seaLantern);
        }

        return bp;
    }
}
