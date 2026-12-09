package com.snowballarena.map;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Steampunk Clockwork Airship Citadel (4x Monumental Scale, 蒸汽齿轮浮城):
 * - Massive Brass Foundry Citadel (r~32.5, Y=99..108) with sub-plaza boiler chambers, pipes & underside keel
 * - Central Grand Brass Clocktower (Y=109..140) with 4 clock faces & internal spiral staircase
 * - 4 Giant Interlocking Toothed Clockwork Gears (Y=114..122, 3-4 layers thick)
 * - 2 Moored Steampunk Dirigible Airships (X=±40) + 2 North/South Twin-Stack Steam Bastions (Z=±39)
 * - Armored 5-wide, 3-4 layer thick radial & ring copper-pipeline sky-bridges linking all docks
 */
public final class SteampunkAirshipMap {
    private SteampunkAirshipMap() {
    }

    public static MapBlueprint build() {
        MapBlueprint bp = new MapBlueprint(ArenaMapType.STEAMPUNK.getId(), ArenaMapType.STEAMPUNK.getDisplayName());

        BlockState cutCopper = Blocks.CUT_COPPER.defaultBlockState();
        BlockState exposedCopper = Blocks.EXPOSED_COPPER.defaultBlockState();
        BlockState weatheredCopper = Blocks.WEATHERED_COPPER.defaultBlockState();
        BlockState oxidizedCopper = Blocks.OXIDIZED_COPPER.defaultBlockState();
        BlockState copperBlock = Blocks.COPPER_BLOCK.defaultBlockState();
        BlockState goldBlock = Blocks.GOLD_BLOCK.defaultBlockState();
        BlockState rawGold = Blocks.RAW_GOLD_BLOCK.defaultBlockState();
        BlockState ironBlock = Blocks.IRON_BLOCK.defaultBlockState();
        BlockState blackstoneBrick = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState gildedBlackstone = Blocks.GILDED_BLACKSTONE.defaultBlockState();
        BlockState basalt = MapDetailHelper.axisPillar(Blocks.POLISHED_BASALT, Direction.Axis.Y);
        BlockState basaltX = MapDetailHelper.axisPillar(Blocks.POLISHED_BASALT, Direction.Axis.X);
        BlockState deepslateTile = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState sprucePlanks = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState darkOakPlanks = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        BlockState darkOakLog = MapDetailHelper.axisPillar(Blocks.DARK_OAK_LOG, Direction.Axis.Y);
        BlockState spruceFence = Blocks.SPRUCE_FENCE.defaultBlockState();
        BlockState furnace = Blocks.BLAST_FURNACE.defaultBlockState();
        BlockState shroomlight = Blocks.SHROOMLIGHT.defaultBlockState();
        BlockState ochreFroglight = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
        BlockState seaLantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState redWool = Blocks.RED_WOOL.defaultBlockState();
        BlockState whiteWool = Blocks.WHITE_WOOL.defaultBlockState();
        BlockState whiteConcrete = Blocks.WHITE_CONCRETE.defaultBlockState();
        BlockState blackConcrete = Blocks.BLACK_CONCRETE.defaultBlockState();
        BlockState chainY = MapDetailHelper.chain(Direction.Axis.Y);
        BlockState lanternHang = MapDetailHelper.hangingLantern(false);
        BlockState lanternStand = MapDetailHelper.standingLantern(false);
        BlockState litCampfire = MapDetailHelper.litCampfire(Direction.NORTH);
        BlockState ironBars = Blocks.IRON_BARS.defaultBlockState();
        BlockState copperSlabTop = MapDetailHelper.slab(Blocks.CUT_COPPER_SLAB, SlabType.TOP);

        BlockState[] copperDeckPalette = {cutCopper, exposedCopper, weatheredCopper, oxidizedCopper, blackstoneBrick};

        // 1. Massive Central Clockwork Foundry Island (r ~ 32.5, Y=99..108)
        for (int x = -33; x <= 33; x++) {
            for (int z = -33; z <= 33; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= 32.5) {
                    boolean axis = Math.abs(x) <= 1 || Math.abs(z) <= 1;
                    BlockState top = d >= 30.5 ? gildedBlackstone
                            : (axis ? rawGold : MapDetailHelper.pickNoise(x, 108, z, copperDeckPalette));
                    bp.set(x, 108, z, top);
                    bp.set(x, 107, z, blackstoneBrick);
                    bp.fillBox(x, 103, z, x, 106, z, basalt);
                    if (d <= 31.0) bp.set(x, 102, z, deepslateTile);
                    if (d <= 28.0) bp.set(x, 101, z, blackstoneBrick);
                    if (d <= 23.0) bp.set(x, 100, z, gildedBlackstone);
                    if (d <= 16.0) bp.set(x, 99, z, basalt);
                }
            }
        }
        MapDetailHelper.addHangingUndersideSpires(bp, 29, 101, 97, basalt, oxidizedCopper, ochreFroglight);

        // Carve Sub-Plaza Steam Boiler Vaults & Brass Pipe Corridors (Y=102..106)
        for (int t = -27; t <= 27; t++) {
            for (int w = -1; w <= 1; w++) {
                bp.set(t, 102, w, w == 0 ? ochreFroglight : cutCopper);
                bp.clearBox(t, 103, w, t, 106, w);
                bp.set(w, 102, t, w == 0 ? ochreFroglight : exposedCopper);
                bp.clearBox(w, 103, t, w, 106, t);
            }
        }
        int[][] boilerRooms = {{15, 15}, {-15, 15}, {15, -15}, {-15, -15}};
        for (int[] br : boilerRooms) {
            bp.fillBox(br[0] - 5, 102, br[1] - 5, br[0] + 5, 102, br[1] + 5, copperBlock);
            bp.clearBox(br[0] - 4, 103, br[1] - 4, br[0] + 4, 106, br[1] + 4);
            bp.set(br[0], 103, br[1], furnace);
            bp.set(br[0], 104, br[1], litCampfire);
            bp.set(br[0] + 2, 106, br[1] + 2, lanternHang);
            int sx = Integer.signum(br[0]);
            for (int x = 0; x != br[0]; x += sx) {
                bp.set(x, 102, br[1], cutCopper);
                bp.clearBox(x, 103, br[1] - 1, x, 105, br[1] + 1);
            }
            for (int s = 0; s < 6; s++) {
                int stZ = br[1] + Integer.signum(br[1]) * s;
                bp.set(br[0], 103 + s, stZ, cutCopper);
                bp.clearBox(br[0], 104 + s, stZ, br[0], 109, stZ);
            }
        }

        // 2. Central Grand Brass Clocktower (Y=109..140)
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                boolean border = Math.abs(x) == 5 || Math.abs(z) == 5;
                boolean corner = Math.abs(x) == 5 && Math.abs(z) == 5;
                for (int y = 109; y <= 130; y++) {
                    if (y == 116 || y == 123 || y == 130) {
                        bp.set(x, y, z, border ? gildedBlackstone : (Math.abs(x) <= 1 && Math.abs(z) <= 1 ? ochreFroglight : sprucePlanks));
                        if (y == 130) {
                            bp.set(x, y - 1, z, blackstoneBrick);
                        }
                    } else if (border) {
                        boolean door = !corner && (Math.abs(x) <= 1 || Math.abs(z) <= 1) && y <= 112;
                        boolean clockFace = !corner && y >= 124 && y <= 128 && Math.abs(x) <= 2 && Math.abs(z) <= 2;
                        if (door) {
                            bp.clear(x, y, z);
                        } else if (clockFace) {
                            boolean hands = ((x == 0 || z == 0) && y >= 126) || ((x == 1 || z == 1) && y == 126);
                            bp.set(x, y, z, hands ? blackConcrete : whiteConcrete);
                        } else {
                            bp.set(x, y, z, corner ? basalt : (y % 3 == 0 ? exposedCopper : blackstoneBrick));
                        }
                    } else {
                        bp.clear(x, y, z);
                    }
                }
            }
        }
        bp.fillBox(-4, 131, -4, 4, 132, 4, oxidizedCopper);
        bp.fillBox(-3, 133, -3, 3, 134, 3, weatheredCopper);
        bp.fillBox(-2, 135, -2, 2, 136, 2, cutCopper);
        bp.fillBox(-1, 137, -1, 1, 137, 1, goldBlock);
        bp.set(0, 138, 0, rawGold);
        bp.set(0, 139, 0, ochreFroglight);
        bp.set(0, 140, 0, Blocks.LIGHTNING_ROD.defaultBlockState());
        for (int y = 109; y <= 129; y++) {
            double ang = Math.toRadians(y * 28.0);
            int sx = (int) Math.round(2.5 * Math.cos(ang));
            int sz = (int) Math.round(2.5 * Math.sin(ang));
            bp.set(sx, y, sz, (y % 3 == 0) ? goldBlock : darkOakPlanks);
            bp.clearBox(sx, y + 1, sz, sx, y + 3, sz);
        }

        // 3. 4 Giant Interlocking 3-Layer Armored Toothed Clockwork Gears (Y=114..122)
        buildClockworkGear(bp, 18, 114, 18, 8, 12, copperBlock, goldBlock, ochreFroglight);
        buildClockworkGear(bp, -18, 118, -18, 8, 12, oxidizedCopper, cutCopper, seaLantern);
        buildClockworkGear(bp, 18, 122, -18, 7, 11, rawGold, gildedBlackstone, shroomlight);
        buildClockworkGear(bp, -18, 115, 18, 7, 11, exposedCopper, weatheredCopper, ochreFroglight);

        // 4. 2 Grand Moored Steampunk Dirigible Airships (East X=+41 & West X=-41, staying well inside [-50..50])
        buildSteampunkAirship(bp, 41, 0, cutCopper, oxidizedCopper, rawGold, darkOakPlanks, darkOakLog, sprucePlanks, redWool, whiteWool, ochreFroglight, chainY, lanternStand);
        buildSteampunkAirship(bp, -41, 0, cutCopper, oxidizedCopper, rawGold, darkOakPlanks, darkOakLog, sprucePlanks, redWool, whiteWool, ochreFroglight, chainY, lanternStand);

        // 5. 2 North & South Armored Steam Turbine Bastions at (0, ±40) with twin copper smokestacks
        for (int dirZ : new int[]{-1, 1}) {
            int tz = dirZ * 40;
            for (int dx = -8; dx <= 8; dx++) {
                for (int dz = -8; dz <= 8; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d <= 8.2) {
                        bp.fillBox(dx, 105, tz + dz, dx, 108, tz + dz, d > 6.8 ? gildedBlackstone : blackstoneBrick);
                        if (d <= 6.8) bp.fillBox(dx, 103, tz + dz, dx, 104, tz + dz, deepslateTile);
                        if (d <= 4.5) bp.set(dx, 102, tz + dz, basalt);
                    }
                }
            }
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    boolean edge = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                    boolean corner = Math.abs(dx) == 4 && Math.abs(dz) == 4;
                    for (int y = 109; y <= 122; y++) {
                        if (y == 115 || y == 122) {
                            bp.set(dx, y, tz + dz, edge ? oxidizedCopper : sprucePlanks);
                            if (y == 122) bp.set(dx, y - 1, tz + dz, copperBlock);
                        } else if (edge) {
                            boolean open = !corner && (Math.abs(dx) <= 1 || Math.abs(dz) <= 1) && (y <= 112 || (y >= 117 && y <= 119));
                            if (!open) {
                                bp.set(dx, y, tz + dz, corner ? basalt : exposedCopper);
                            }
                        } else {
                            bp.clear(dx, y, tz + dz);
                        }
                    }
                }
            }
            // Twin Copper Smokestacks & Hearth Campfires on rooftop (Y=123..126)
            for (int sx : new int[]{-2, 2}) {
                bp.fillBox(sx, 123, tz, sx, 125, tz, cutCopper);
                bp.set(sx, 126, tz, litCampfire);
            }
            for (int s = 0; s < 6; s++) {
                bp.set(-2 + s, 109 + s, tz - 2, copperSlabTop);
                bp.set(2, 115 + s, tz - 2 + s, copperSlabTop);
            }
        }

        // 6. ALL Boarding Ramps, Radial Viaducts & Outer Ring Sky-Bridges (5-wide, 3-4 layers thick!)
        MapDetailHelper.buildFortifiedBridgeX(bp, 29, 36, 0, 110, sprucePlanks, cutCopper, blackstoneBrick, oxidizedCopper, spruceFence, ochreFroglight, 0);
        MapDetailHelper.buildFortifiedBridgeX(bp, -36, -29, 0, 110, sprucePlanks, cutCopper, blackstoneBrick, oxidizedCopper, spruceFence, ochreFroglight, 0);
        MapDetailHelper.buildFortifiedBridgeZ(bp, 29, 33, 0, 109, darkOakPlanks, rawGold, blackstoneBrick, oxidizedCopper, ironBars, shroomlight, 0);
        MapDetailHelper.buildFortifiedBridgeZ(bp, -33, -29, 0, 109, darkOakPlanks, rawGold, blackstoneBrick, oxidizedCopper, ironBars, shroomlight, 0);

        MapDetailHelper.buildFortifiedBridgeX(bp, 6, 33, 0, 123, copperBlock, goldBlock, basaltX, weatheredCopper, ironBars, ochreFroglight, 2);
        MapDetailHelper.buildFortifiedBridgeX(bp, -33, -6, 0, 123, copperBlock, goldBlock, basaltX, weatheredCopper, ironBars, ochreFroglight, 2);

        // Outer Armored Copper Steam-Pipeline Ring linking Airships & Turbine Bastions around r=40!
        for (int i = 0; i < 4; i++) {
            double startDeg = i * 90.0 + 16.0;
            double endDeg = (i + 1) * 90.0 - 16.0;
            double midDeg = (startDeg + endDeg) * 0.5;
            MapDetailHelper.buildFortifiedRingArc(bp, 40.0, startDeg, endDeg, 113,
                    sprucePlanks, cutCopper, blackstoneBrick, oxidizedCopper, ochreFroglight,
                    midDeg - 2.5, midDeg + 2.5);
        }

        // 16 High-Altitude Safe Spawns (Airship Top Walkways Y=136 + High Viaducts Y=124 + Bastion Rooftops Y=123)
        int[][] spawns = {
                {41, 136, 6}, {41, 136, 2}, {41, 136, -2}, {41, 136, -6},
                {-41, 136, 6}, {-41, 136, 2}, {-41, 136, -2}, {-41, 136, -6},
                {13, 124, 0}, {26, 124, 0}, {-13, 124, 0}, {-26, 124, 0},
                {0, 123, 42}, {0, 123, 38}, {0, 123, -42}, {0, 123, -38}
        };
        for (int[] sp : spawns) {
            bp.clearBox(sp[0] - 1, sp[1], sp[2] - 1, sp[0] + 1, sp[1] + 2, sp[2] + 1);
            bp.addSafeSpawn(sp[0], sp[1], sp[2], seaLantern);
        }

        return bp;
    }

    private static void buildClockworkGear(MapBlueprint bp, int cx, int y, int cz,
                                           int innerR, int outerR,
                                           BlockState rim, BlockState spoke, BlockState hubGlow) {
        for (int dx = -outerR; dx <= outerR; dx++) {
            for (int dz = -outerR; dz <= outerR; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                double deg = Math.toDegrees(Math.atan2(dz, dx)) + 180.0;
                boolean tooth = (d > innerR + 1.4 && d <= outerR) && (((int) Math.round(deg / 18.0)) % 2 == 0);
                boolean ring = (d >= innerR - 1.4 && d <= innerR + 1.4);
                boolean isSpoke = (Math.abs(dx) <= 1 || Math.abs(dz) <= 1) && d <= innerR;
                if (ring || tooth || isSpoke) {
                    BlockState mat = (d <= 2.4) ? hubGlow : (ring ? rim : spoke);
                    bp.set(cx + dx, y, cz + dz, mat);
                    bp.set(cx + dx, y - 1, cz + dz, rim);
                    bp.set(cx + dx, y - 2, cz + dz, Blocks.DEEPSLATE_TILES.defaultBlockState());
                    bp.set(cx + dx, y - 3, cz + dz, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
                }
            }
        }
    }

    private static void buildSteampunkAirship(MapBlueprint bp, int cx, int cz,
                                              BlockState copper, BlockState oxCopper, BlockState gold,
                                              BlockState darkPlank, BlockState darkLog, BlockState sprucePlank,
                                              BlockState redWool, BlockState whiteWool, BlockState glow,
                                              BlockState chainY, BlockState lanternStand) {
        for (int dz = -12; dz <= 12; dz++) {
            double normZ = dz / 12.0;
            double halfW = Math.max(1.8, 5.2 * Math.sqrt(Math.max(0.0, 1.0 - normZ * normZ)));
            int hw = (int) Math.round(halfW);
            for (int dx = -hw; dx <= hw; dx++) {
                for (int y = 108; y <= 114; y++) {
                    boolean hullWall = (Math.abs(dx) >= hw - 1 || Math.abs(dz) >= 11) && y >= 111;
                    if (y <= 109 && Math.abs(dx) <= hw - 1) {
                        bp.set(cx + dx, y, cz + dz, y == 108 ? oxCopper : copper);
                    } else if (y == 110 || y == 113) {
                        bp.set(cx + dx, y, cz + dz, (Math.abs(dx) == hw) ? oxCopper : sprucePlank);
                    } else if (hullWall) {
                        bp.set(cx + dx, y, cz + dz, (y == 114) ? gold : darkPlank);
                    } else {
                        bp.clear(cx + dx, y, cz + dz);
                    }
                }
            }
        }
        bp.fillBox(cx - 2, 114, cz + 6, cx + 2, 116, cz + 10, darkPlank);
        bp.clearBox(cx - 1, 114, cz + 6, cx + 1, 115, cz + 9);
        bp.fillBox(cx - 2, 117, cz + 6, cx + 2, 117, cz + 10, copper);
        bp.set(cx, 118, cz + 8, lanternStand);
        for (int sx : new int[]{-5, 5}) {
            bp.fillBox(cx + sx, 111, cz - 2, cx + sx, 113, cz + 2, oxCopper);
            bp.set(cx + sx, 112, cz, glow);
        }

        for (int dx : new int[]{-3, 3}) {
            for (int dz : new int[]{-6, 6}) {
                bp.fillBox(cx + dx, 114, cz + dz, cx + dx, 124, cz + dz, chainY);
            }
        }

        for (int dx = -6; dx <= 6; dx++) {
            for (int dy = -6; dy <= 6; dy++) {
                for (int dz = -14; dz <= 14; dz++) {
                    double nx = dx / 6.4;
                    double ny = dy / 6.0;
                    double nz = dz / 14.0;
                    double d2 = nx * nx + ny * ny + nz * nz;
                    if (d2 <= 1.0 && d2 >= 0.40) {
                        BlockState stripe = (Math.abs(dz) % 4 < 2) ? redWool : whiteWool;
                        if (Math.abs(dy) <= 1 && Math.abs(dz) % 6 == 0) {
                            stripe = gold;
                        }
                        bp.set(cx + dx, 129 + dy, cz + dz, stripe);
                    }
                }
            }
        }
        bp.fillBox(cx - 2, 135, cz - 8, cx + 2, 135, cz + 8, sprucePlank);
        bp.fillBox(cx - 2, 134, cz - 8, cx + 2, 134, cz + 8, darkLog);
        bp.set(cx, 136, cz, gold);
        bp.set(cx, 137, cz, Blocks.LIGHTNING_ROD.defaultBlockState());
    }
}
