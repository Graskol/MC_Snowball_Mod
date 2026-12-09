package com.snowballarena.map;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 逆界晶穹双螺旋 (Inverse Crystal Double-Helix):
 * Twin colossal 6-wide 3D interwoven DNA helix ribbons ascending 75 blocks (Y=96..170),
 * bridged across every half-turn by floating base-pair bridges, glowing crystal geodes,
 * and five celestial amethyst/blue-ice halo rings.
 */
public final class CrystalHelixSpireMap {
    private CrystalHelixSpireMap() {
    }

    public static MapBlueprint build() {
        MapBlueprint bp = new MapBlueprint(ArenaMapType.HELIX.getId(), ArenaMapType.HELIX.getDisplayName());

        BlockState obsidian = Blocks.OBSIDIAN.defaultBlockState();
        BlockState cryingObsidian = Blocks.CRYING_OBSIDIAN.defaultBlockState();
        BlockState deepslateTiles = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState calcite = Blocks.CALCITE.defaultBlockState();
        BlockState amethyst = Blocks.AMETHYST_BLOCK.defaultBlockState();
        BlockState purpur = Blocks.PURPUR_BLOCK.defaultBlockState();
        BlockState magentaConcrete = Blocks.MAGENTA_CONCRETE.defaultBlockState();
        BlockState cherryPlanks = Blocks.CHERRY_PLANKS.defaultBlockState();
        BlockState pearlGlow = Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
        BlockState cyanConcrete = Blocks.CYAN_CONCRETE.defaultBlockState();
        BlockState lightBlueConcrete = Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState();
        BlockState purpleConcrete = Blocks.PURPLE_CONCRETE.defaultBlockState();
        BlockState pinkConcrete = Blocks.PINK_CONCRETE.defaultBlockState();
        BlockState prismarine = Blocks.PRISMARINE.defaultBlockState();
        BlockState darkPrismarine = Blocks.DARK_PRISMARINE.defaultBlockState();
        BlockState prismarineBricks = Blocks.PRISMARINE_BRICKS.defaultBlockState();
        BlockState purpurPillar = Blocks.PURPUR_PILLAR.defaultBlockState();
        BlockState endStoneBricks = Blocks.END_STONE_BRICKS.defaultBlockState();
        BlockState diamond = Blocks.DIAMOND_BLOCK.defaultBlockState();
        BlockState lapis = Blocks.LAPIS_BLOCK.defaultBlockState();
        BlockState emerald = Blocks.EMERALD_BLOCK.defaultBlockState();
        BlockState blueIce = Blocks.BLUE_ICE.defaultBlockState();
        BlockState packedIce = Blocks.PACKED_ICE.defaultBlockState();
        BlockState seaLantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState purpleGlass = Blocks.PURPLE_STAINED_GLASS.defaultBlockState();
        BlockState cyanGlass = Blocks.CYAN_STAINED_GLASS.defaultBlockState();

        BlockState[] starlightFloor = {obsidian, cryingObsidian, deepslateTiles, amethyst, calcite, endStoneBricks};
        BlockState[] strandAPalette = {amethyst, purpur, purpurPillar, purpleConcrete, magentaConcrete, pinkConcrete, cherryPlanks, cryingObsidian};
        BlockState[] strandBPalette = {prismarineBricks, prismarine, darkPrismarine, cyanConcrete, lightBlueConcrete, packedIce, blueIce, lapis, diamond};

        // 1. Starlight Galaxy Foundation Disc (Y=96..100, R=39..41)
        for (int y = 96; y <= 100; y++) {
            int rad = (y <= 98) ? 41 : (y == 99 ? 40 : 38);
            for (int x = -rad; x <= rad; x++) {
                for (int z = -rad; z <= rad; z++) {
                    double d = Math.hypot(x, z);
                    if (d <= rad + 0.3) {
                        boolean spiralArm = Math.abs(Math.sin(Math.atan2(z, x) * 3.0 + d * 0.16)) < 0.22;
                        BlockState b = spiralArm
                                ? (((int) d % 4 == 0) ? pearlGlow : calcite)
                                : MapDetailHelper.pickNoise(x, y, z, starlightFloor);
                        bp.set(x, y, z, b);
                    }
                }
            }
        }
        MapDetailHelper.addHangingUndersideSpires(bp, 36, 96, 95, obsidian, cryingObsidian, amethyst);

        // Four Corner Celestial Obelisks rising Y=101..118 to anchor bottom arena cleanly
        for (int[] c : new int[][]{{31, 31}, {-31, 31}, {31, -31}, {-31, -31}}) {
            for (int y = 101; y <= 118; y++) {
                int rOb = y < 110 ? 2 : 1;
                BlockState obMat = (y % 4 == 0) ? seaLantern : ((y % 2 == 0) ? purpurPillar : cryingObsidian);
                bp.fillBox(c[0] - rOb, y, c[1] - rOb, c[0] + rOb, y, c[1] + rOb, obMat);
            }
            bp.set(c[0], 119, c[1], emerald);
        }

        // 2. Twin Interwoven 6-Wide 3D Helix Ribbons (2.25 turns, Y=101..168)
        int steps = 340;
        for (int s = 0; s <= steps; s++) {
            double t = s / (double) steps;
            int y = 101 + (int) Math.round(t * 67.0);
            double helixR = 20.0 + 4.5 * Math.cos(t * Math.PI * 2.0);
            double baseAng = t * Math.PI * 4.5;

            for (int strand = 0; strand < 2; strand++) {
                double ang = baseAng + strand * Math.PI;
                double cx = helixR * Math.cos(ang);
                double cz = helixR * Math.sin(ang);
                BlockState[] pal = (strand == 0) ? strandAPalette : strandBPalette;
                BlockState spineGlow = (strand == 0) ? pearlGlow : seaLantern;
                BlockState glass = (strand == 0) ? purpleGlass : cyanGlass;

                for (int dx = -3; dx <= 3; dx++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        double dist = Math.hypot(dx, dz);
                        if (dist <= 3.15) {
                            int wx = (int) Math.round(cx) + dx;
                            int wz = (int) Math.round(cz) + dz;
                            BlockState top = (dist < 1.1) ? spineGlow
                                    : (dist > 2.45 ? glass : MapDetailHelper.pickNoise(wx, y, wz, pal));
                            bp.set(wx, y, wz, top);
                            bp.set(wx, y - 1, wz, deepslateTiles);
                            bp.clearBox(wx, y + 1, wz, wx, y + 3, wz);
                        }
                    }
                }
            }
        }

        // 3. Nine Cross-Helix Base-Pair Bridges & Central Crystal Geodes (every 7 Y-levels: Y=108..164)
        for (int y = 108; y <= 164; y += 7) {
            double t = (y - 101) / 67.0;
            double helixR = 20.0 + 4.5 * Math.cos(t * Math.PI * 2.0);
            double ang = t * Math.PI * 4.5;
            double ax = helixR * Math.cos(ang);
            double az = helixR * Math.sin(ang);

            // Span smoothly from +A across origin (0, y, 0) to -A (= Strand B at this height!)
            int spanSteps = 44;
            for (int u = -spanSteps; u <= spanSteps; u++) {
                double f = u / (double) spanSteps;
                int bx = (int) Math.round(ax * f);
                int bz = (int) Math.round(az * f);
                for (int wx = -1; wx <= 1; wx++) {
                    for (int wz = -1; wz <= 1; wz++) {
                        BlockState bridge = (Math.abs(u) <= 3)
                                ? calcite
                                : (u < 0 ? MapDetailHelper.pickNoise(bx + wx, y, bz + wz, cyanConcrete, prismarineBricks, seaLantern)
                                         : MapDetailHelper.pickNoise(bx + wx, y, bz + wz, amethyst, purpur, pearlGlow));
                        bp.set(bx + wx, y, bz + wz, bridge);
                        bp.set(bx + wx, y - 1, bz + wz, obsidian);
                    }
                }
            }

            // Glowing central crystal diamond core around (0, y, 0)
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    if (Math.abs(dx) + Math.abs(dz) <= 4) {
                        bp.set(dx, y, dz, (Math.abs(dx) + Math.abs(dz) <= 1) ? diamond : amethyst);
                        bp.set(dx, y - 1, dz, ((y / 7) % 2 == 0) ? pearlGlow : seaLantern);
                    }
                }
            }
        }

        // 4. Five Thickened Outer Celestial Halo Rings + Summit Crystal Crown (Y=112..170)
        int[] haloYs = {112, 126, 140, 154, 168};
        int[] haloRadii = {31, 30, 29, 28, 25};
        for (int i = 0; i < haloYs.length; i++) {
            int hy = haloYs[i];
            int hr = haloRadii[i];
            for (int x = -hr - 3; x <= hr + 3; x++) {
                for (int z = -hr - 3; z <= hr + 3; z++) {
                    double d = Math.hypot(x, z);
                    if (d >= hr - 2.4 && d <= hr + 2.4) {
                        BlockState ringBlock = (i % 2 == 0)
                                ? ((Math.abs(x) <= 2 || Math.abs(z) <= 2) ? pearlGlow : MapDetailHelper.pickNoise(x, hy, z, purpur, purpurPillar, purpleConcrete))
                                : ((Math.abs(x) <= 2 || Math.abs(z) <= 2) ? seaLantern : MapDetailHelper.pickNoise(x, hy, z, prismarineBricks, darkPrismarine, lapis));
                        bp.set(x, hy, z, ringBlock);
                        bp.set(x, hy - 1, z, deepslateTiles);
                    }
                }
            }
        }

        // Summit Twin-Crystal Observatory Crown around (0, 169..170, 0)
        bp.fillBox(-6, 169, -6, 6, 169, 6, amethyst);
        bp.fillBox(-3, 170, -3, 3, 170, 3, diamond);
        bp.set(0, 170, 0, seaLantern);

        // 5. 16 Top-Tier Safe Spawns on Top Celestial Halo Ring #5 (Y=169) & Summit Crystal Crown (Y=170)
        int[][] spawns = {
                {25, 169, 0}, {-25, 169, 0}, {0, 169, 25}, {0, 169, -25},
                {22, 169, 12}, {-22, 169, 12}, {22, 169, -12}, {-22, 169, -12},
                {12, 169, 22}, {-12, 169, 22}, {12, 169, -22}, {-12, 169, -22},
                {5, 170, 5}, {-5, 170, 5}, {5, 170, -5}, {-5, 170, -5}
        };
        for (int[] sp : spawns) {
            bp.clearBox(sp[0] - 1, sp[1], sp[2] - 1, sp[0] + 1, sp[1] + 2, sp[2] + 1);
            bp.addSafeSpawn(sp[0], sp[1], sp[2], seaLantern);
        }

        return bp;
    }
}
