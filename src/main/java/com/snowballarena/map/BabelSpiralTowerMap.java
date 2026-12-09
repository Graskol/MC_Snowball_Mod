package com.snowballarena.map;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 *通天螺旋巴别塔 (Tower of Babel):
 * Soaring 75-block vertical sandstone, copper, obsidian, and hanging-garden spire.
 * - Base Y=96..100 stepped sandstone ziggurat plaza.
 * - Hollow central drop-chasm (Y=101..168) pierced by 4 combat sky-rings and arched windows.
 * - Continuous 6-wide exterior spiral boulevard climbing 2.5 turns to the Golden Crown Altar (Y=170).
 * - Suspended green Hanging Gardens balconies projecting at staggered altitudes.
 */
public final class BabelSpiralTowerMap {
    private BabelSpiralTowerMap() {
    }

    public static MapBlueprint build() {
        MapBlueprint bp = new MapBlueprint(ArenaMapType.BABEL.getId(), ArenaMapType.BABEL.getDisplayName());

        BlockState smoothSandstone = Blocks.SMOOTH_SANDSTONE.defaultBlockState();
        BlockState cutSandstone = Blocks.CUT_SANDSTONE.defaultBlockState();
        BlockState chiseledSandstone = Blocks.CHISELED_SANDSTONE.defaultBlockState();
        BlockState terracotta = Blocks.TERRACOTTA.defaultBlockState();
        BlockState orangeTerracotta = Blocks.ORANGE_TERRACOTTA.defaultBlockState();
        BlockState gildedBlackstone = Blocks.GILDED_BLACKSTONE.defaultBlockState();
        BlockState blackstoneBricks = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState oxidizedCopper = Blocks.OXIDIZED_COPPER.defaultBlockState();
        BlockState copperBlock = Blocks.COPPER_BLOCK.defaultBlockState();
        BlockState prismarineBricks = Blocks.PRISMARINE_BRICKS.defaultBlockState();
        BlockState moss = Blocks.MOSS_BLOCK.defaultBlockState();
        BlockState leaves = MapDetailHelper.persistentLeaves(Blocks.AZALEA_LEAVES);
        BlockState blossomLeaves = MapDetailHelper.persistentLeaves(Blocks.FLOWERING_AZALEA_LEAVES);
        BlockState gold = Blocks.GOLD_BLOCK.defaultBlockState();
        BlockState rawGold = Blocks.RAW_GOLD_BLOCK.defaultBlockState();
        BlockState ochreGlow = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
        BlockState seaLantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState junglePlanks = Blocks.JUNGLE_PLANKS.defaultBlockState();

        BlockState[] sandstonePalette = {
                smoothSandstone, cutSandstone, chiseledSandstone, terracotta, orangeTerracotta
        };
        BlockState[] baseDarkPalette = {
                blackstoneBricks, gildedBlackstone, Blocks.DEEPSLATE_TILES.defaultBlockState(), terracotta
        };

        // 1. Stepped Ziggurat Foundation Disc (Y=97..100, R=37..39)
        for (int y = 97; y <= 100; y++) {
            int rad = (y <= 98) ? 39 : (y == 99 ? 38 : 37);
            for (int x = -rad; x <= rad; x++) {
                for (int z = -rad; z <= rad; z++) {
                    double d = Math.hypot(x, z);
                    if (d <= rad + 0.4) {
                        boolean ringBand = ((int) d % 6 == 0);
                        bp.set(x, y, z, ringBand
                                ? MapDetailHelper.pickNoise(x, y, z, gildedBlackstone, blackstoneBricks, gold)
                                : MapDetailHelper.pickNoise(x, y, z, sandstonePalette));
                    }
                }
            }
        }
        MapDetailHelper.addHangingUndersideSpires(bp, 33, 97, 96, blackstoneBricks, gildedBlackstone, ochreGlow);

        // Perimeter ziggurat buttresses around Y=101..104
        for (int a = 0; a < 12; a++) {
            double ang = a * Math.PI / 6.0;
            int px = (int) Math.round(35.0 * Math.cos(ang));
            int pz = (int) Math.round(35.0 * Math.sin(ang));
            bp.fillBox(px - 1, 101, pz - 1, px + 1, 104, pz + 1, cutSandstone);
            bp.set(px, 105, pz, ochreGlow);
        }

        // 2. Hollow Tapered Central Drop-Tower Shell (Y=101..167) with Arched Windows
        for (int y = 101; y <= 167; y++) {
            double frac = (y - 101) / 66.0;
            double outerR = 25.0 - frac * 11.0; // 25 -> 14
            double innerR = outerR - 3.0;
            boolean windowBand = (Math.floorMod(y - 103, 8) <= 3);
            boolean copperBelt = (Math.floorMod(y - 101, 11) == 0);

            int bound = (int) Math.ceil(outerR + 1);
            for (int x = -bound; x <= bound; x++) {
                for (int z = -bound; z <= bound; z++) {
                    double d = Math.hypot(x, z);
                    if (d >= innerR && d <= outerR) {
                        if (windowBand) {
                            double ang = Math.atan2(z, x);
                            double sector = Math.abs(Math.sin(ang * 4.0));
                            if (sector < 0.28) {
                                continue; // 8 towering arched portal openings per belt
                            }
                        }
                        BlockState b = copperBelt
                                ? ((Math.abs(x + z) % 3 == 0) ? ochreGlow : oxidizedCopper)
                                : ((y < 115) ? MapDetailHelper.pickNoise(x, y, z, baseDarkPalette)
                                : MapDetailHelper.pickNoise(x, y, z, sandstonePalette));
                        bp.set(x, y, z, b);
                    }
                }
            }
        }

        // 3. Sweeping 6-Wide Continuous Exterior Spiral Boulevard (2.5 full turns, Y=101..168)
        int totalSteps = 340;
        for (int s = 0; s <= totalSteps; s++) {
            double t = s / (double) totalSteps;
            double ang = t * Math.PI * 5.0; // 2.5 revolutions
            int y = 101 + (int) Math.round(t * 67.0);
            double frac = (y - 101) / 67.0;
            double towerOuter = 25.0 - frac * 11.0;
            double cx = (towerOuter + 3.2) * Math.cos(ang);
            double cz = (towerOuter + 3.2) * Math.sin(ang);

            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    double dist = Math.hypot(dx, dz);
                    if (dist <= 3.1) {
                        int wx = (int) Math.round(cx) + dx;
                        int wz = (int) Math.round(cz) + dz;
                        BlockState surface = dist > 2.35
                                ? ((s % 5 == 0) ? ochreGlow : copperBlock)
                                : MapDetailHelper.pickNoise(wx, y, wz, smoothSandstone, cutSandstone, junglePlanks);
                        bp.set(wx, y, wz, surface);
                        bp.set(wx, y - 1, wz, MapDetailHelper.pickNoise(wx, y - 1, wz, blackstoneBricks, oxidizedCopper));
                        bp.clearBox(wx, y + 1, wz, wx, y + 3, wz);
                    }
                }
            }
        }

        // 4. Four Interior Drop-Chasm Combat Rings & Cross-Walkways (Y=114, 128, 142, 156)
        int[] ringHeights = {114, 128, 142, 156};
        for (int idx = 0; idx < ringHeights.length; idx++) {
            int ry = ringHeights[idx];
            double outerR = 25.0 - ((ry - 101) / 66.0) * 11.0 - 2.5;
            int rInt = (int) Math.round(outerR);
            for (int x = -rInt; x <= rInt; x++) {
                for (int z = -rInt; z <= rInt; z++) {
                    double d = Math.hypot(x, z);
                    boolean onCross = (Math.abs(x) <= 2 || Math.abs(z) <= 2) && d <= outerR;
                    boolean onHub = (d >= 3.2 && d <= 6.2) || (d >= outerR - 3.5 && d <= outerR);
                    if (onCross || onHub) {
                        bp.set(x, ry, z, (d <= 6.4 && d >= 5.5) ? seaLantern
                                : MapDetailHelper.pickNoise(x, ry, z, prismarineBricks, smoothSandstone, gildedBlackstone));
                    }
                }
            }
        }

        // 5. Six Suspended Hanging Gardens Terraces projecting off outer spiral
        int[][] gardenTerraces = {
                {29, 108, 0}, {-29, 118, 0}, {0, 127, 27}, {0, 136, -25}, {22, 146, 0}, {-20, 156, 0}
        };
        for (int[] g : gardenTerraces) {
            int gx = g[0], gy = g[1], gz = g[2];
            for (int dx = -5; dx <= 5; dx++) {
                for (int dz = -5; dz <= 5; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d <= 5.2) {
                        bp.set(gx + dx, gy, gz + dz, d > 4.2 ? gold
                                : MapDetailHelper.pickNoise(gx + dx, gy, gz + dz, moss, grassPad(), prismarineBricks));
                        bp.set(gx + dx, gy - 1, gz + dz, smoothSandstone);
                    }
                }
            }
            // Lush tree canopy & lantern pavilion
            bp.fillBox(gx, gy + 1, gz, gx, gy + 4, gz, Blocks.OAK_LOG.defaultBlockState());
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) <= 3) {
                        bp.set(gx + dx, gy + 4, gz + dz, ((dx + dz) % 2 == 0) ? blossomLeaves : leaves);
                    }
                }
            }
            bp.set(gx, gy + 5, gz, blossomLeaves);
            bp.set(gx + 3, gy + 1, gz, ochreGlow);
            bp.set(gx - 3, gy + 1, gz, ochreGlow);
        }

        // 6. Golden Summit Observatory Crown (Y=168..171)
        for (int x = -15; x <= 15; x++) {
            for (int z = -15; z <= 15; z++) {
                double d = Math.hypot(x, z);
                if (d <= 15.2) {
                    bp.set(x, 168, z, MapDetailHelper.pickNoise(x, 168, z, gildedBlackstone, smoothSandstone, prismarineBricks));
                    if (d >= 5.0 || Math.abs(x) <= 2 || Math.abs(z) <= 2) {
                        bp.set(x, 169, z, (d >= 13.8) ? gold : MapDetailHelper.pickNoise(x, 169, z, gold, rawGold, cutSandstone));
                    }
                }
            }
        }
        for (int a = 0; a < 8; a++) {
            double ang = a * Math.PI / 4.0;
            int px = (int) Math.round(13.0 * Math.cos(ang));
            int pz = (int) Math.round(13.0 * Math.sin(ang));
            bp.fillBox(px, 170, pz, px, 171, pz, ochreGlow);
        }
        bp.fillBox(-1, 170, -1, 1, 170, 1, gold);
        bp.set(0, 171, 0, seaLantern);

        // 7. 16 Top-Summit Safe Spawns on Golden Summit Observatory Crown (Y=170)
        int[][] spawns = {
                {10, 170, 0}, {-10, 170, 0}, {0, 170, 10}, {0, 170, -10},
                {8, 170, 8}, {-8, 170, 8}, {8, 170, -8}, {-8, 170, -8},
                {6, 170, 0}, {-6, 170, 0}, {0, 170, 6}, {0, 170, -6},
                {11, 170, 4}, {-11, 170, 4}, {11, 170, -4}, {-11, 170, -4}
        };
        for (int[] sp : spawns) {
            bp.clearBox(sp[0] - 1, sp[1], sp[2] - 1, sp[0] + 1, sp[1] + 2, sp[2] + 1);
            bp.addSafeSpawn(sp[0], sp[1], sp[2], ochreGlow);
        }

        return bp;
    }

    private static BlockState grassPad() {
        return Blocks.EMERALD_BLOCK.defaultBlockState();
    }
}
