package com.snowballarena.map;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Cyberpunk Neon Floating Mega-City (Architectural Overhaul, Starry Night):
 * - Rich dark-tech palette: Deepslate Tiles, Black Concrete, Polished Blackstone, Basalt, Iron Block,
 *   Weathered Copper, Ochre/Verdant/Pearlescent Froglights, End Rods, Iron Bars, Chains, Lightning Rods
 * - Stepped setback skyscrapers with cantilevered neon balconies, glowing sky-billboards, rooftop antennas
 * - Central Broadcast Needle Spire encircled by hovering neon orbital cyber-rings (Y=125 & Y=131)
 * - Underground neon transit concourse & 4 glowing server core vaults
 * - Every elevated neon skybridge fortified to 5-wide, 3-4 layer armored truss spans!
 */
public final class NeonSkylineMap {
    private NeonSkylineMap() {
    }

    public static MapBlueprint build() {
        MapBlueprint bp = new MapBlueprint(ArenaMapType.NEON.getId(), ArenaMapType.NEON.getDisplayName());

        BlockState darkBase = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState blackConcrete = Blocks.BLACK_CONCRETE.defaultBlockState();
        BlockState grayConcrete = Blocks.GRAY_CONCRETE.defaultBlockState();
        BlockState blackstoneBrick = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState polishedBlackstone = Blocks.POLISHED_BLACKSTONE.defaultBlockState();
        BlockState basalt = MapDetailHelper.axisPillar(Blocks.POLISHED_BASALT, Direction.Axis.Y);
        BlockState weatheredCopper = Blocks.WEATHERED_COPPER.defaultBlockState();
        BlockState ironBlock = Blocks.IRON_BLOCK.defaultBlockState();
        BlockState seaLantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState ochreFroglight = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
        BlockState verdantFroglight = Blocks.VERDANT_FROGLIGHT.defaultBlockState();
        BlockState pearlescentFroglight = Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
        BlockState cyanNeon = Blocks.CYAN_CONCRETE.defaultBlockState();
        BlockState magentaNeon = Blocks.MAGENTA_CONCRETE.defaultBlockState();
        BlockState limeNeon = Blocks.LIME_CONCRETE.defaultBlockState();
        BlockState yellowNeon = Blocks.YELLOW_CONCRETE.defaultBlockState();
        BlockState purpleNeon = Blocks.PURPLE_CONCRETE.defaultBlockState();
        BlockState cyanGlass = Blocks.CYAN_STAINED_GLASS.defaultBlockState();
        BlockState magentaGlass = Blocks.MAGENTA_STAINED_GLASS.defaultBlockState();
        BlockState purpleGlass = Blocks.PURPLE_STAINED_GLASS.defaultBlockState();
        BlockState endRod = Blocks.END_ROD.defaultBlockState();
        BlockState ironBars = Blocks.IRON_BARS.defaultBlockState();
        BlockState lightningRod = Blocks.LIGHTNING_ROD.defaultBlockState();

        BlockState[] plazaTiles = {darkBase, blackConcrete, blackstoneBrick, grayConcrete};

        // 1. Two-Tier Central Cyber Plaza & Underground Transit Halls (53x53, Y=100..108)
        for (int x = -26; x <= 26; x++) {
            for (int z = -26; z <= 26; z++) {
                boolean rim = Math.abs(x) == 26 || Math.abs(z) == 26;
                boolean innerGrid = (Math.abs(x) == 12 || Math.abs(z) == 12);
                boolean axis = x == 0 || z == 0;
                BlockState deck = rim
                        ? cyanNeon
                        : (axis ? pearlescentFroglight
                        : (innerGrid ? magentaNeon : MapDetailHelper.pickNoise(x, 108, z, plazaTiles)));
                bp.set(x, 108, z, deck);
                bp.set(x, 107, z, blackConcrete);
                bp.fillBox(x, 103, z, x, 106, z, blackstoneBrick);
                bp.set(x, 102, z, blackConcrete);
                if (Math.abs(x) <= 21 && Math.abs(z) <= 21) {
                    bp.set(x, 101, z, darkBase);
                }
                if (Math.abs(x) <= 15 && Math.abs(z) <= 15) {
                    bp.set(x, 100, z, polishedBlackstone);
                }
            }
        }
        MapDetailHelper.addHangingUndersideSpires(bp, 22, 102, 97, basalt, weatheredCopper, pearlescentFroglight);

        // Underground Neon Transit Corridors & 4 Glowing Server Vaults (Y=103..106)
        for (int t = -26; t <= 26; t++) {
            for (int w = -2; w <= 2; w++) {
                bp.set(t, 102, w, (w == 0) ? seaLantern : cyanNeon);
                bp.clearBox(t, 103, w, t, 106, w);
                bp.set(w, 102, t, (w == 0) ? pearlescentFroglight : magentaNeon);
                bp.clearBox(w, 103, t, w, 106, t);
            }
        }
        int[][] serverRooms = {{14, 14}, {-14, 14}, {14, -14}, {-14, -14}};
        for (int[] sr : serverRooms) {
            bp.fillBox(sr[0] - 5, 102, sr[1] - 5, sr[0] + 5, 102, sr[1] + 5, blackConcrete);
            bp.clearBox(sr[0] - 4, 103, sr[1] - 4, sr[0] + 4, 106, sr[1] + 4);
            bp.set(sr[0], 102, sr[1], verdantFroglight);
            bp.set(sr[0] + 2, 103, sr[1] + 2, ironBlock);
            bp.set(sr[0] + 2, 104, sr[1] + 2, seaLantern);
            int sx = Integer.signum(sr[0]);
            for (int x = 0; x != sr[0]; x += sx) {
                bp.set(x, 102, sr[1], cyanNeon);
                bp.clearBox(x, 103, sr[1] - 1, x, 105, sr[1] + 1);
            }
            for (int s = 0; s < 6; s++) {
                int stZ = sr[1] + Integer.signum(sr[1]) * s;
                bp.set(sr[0], 103 + s, stZ, cyanNeon);
                bp.clearBox(sr[0], 104 + s, stZ, sr[0], 109, stZ);
            }
        }

        // 2. Central Cyber Broadcast Needle Spire (Y=109..138) + Hovering Orbital Data-Ring!
        buildHollowSkyscraper(bp, 0, 0, 5, 108, 130, blackConcrete, blackstoneBrick, cyanNeon, pearlescentFroglight, cyanGlass, ironBlock, true);
        bp.fillBox(-3, 131, -3, 3, 131, 3, weatheredCopper);
        bp.fillBox(-2, 132, -2, 2, 132, 2, cyanNeon);
        bp.fillBox(-1, 133, -1, 1, 133, 1, seaLantern);
        bp.set(0, 134, 0, ironBlock);
        bp.set(0, 135, 0, endRod);
        bp.set(0, 136, 0, seaLantern);
        bp.set(0, 137, 0, endRod);
        bp.set(0, 138, 0, lightningRod);
        // Hovering Cyber Orbital Ring around Spire at Y=126 & Y=132
        for (int deg = 0; deg < 360; deg += 15) {
            double rad = Math.toRadians(deg);
            int ox = (int) Math.round(7.5 * Math.cos(rad));
            int oz = (int) Math.round(7.5 * Math.sin(rad));
            bp.set(ox, 126, oz, (deg % 45 == 0) ? magentaNeon : cyanGlass);
            if (deg % 30 == 0) {
                bp.set((int) Math.round(5.0 * Math.cos(rad)), 132, (int) Math.round(5.0 * Math.sin(rad)), (deg % 60 == 0) ? ochreFroglight : purpleGlass);
            }
        }

        // 3. 4 Grand Inner Skyscrapers ((±21, ±21), Y=102..126) with Neon Holographic Billboards
        int[][] innerTowers = {{21, 21, 125}, {-21, 21, 125}, {21, -21, 125}, {-21, -21, 125}};
        BlockState[] innerAccents = {cyanNeon, magentaNeon, limeNeon, yellowNeon};
        BlockState[] innerLights = {seaLantern, pearlescentFroglight, verdantFroglight, ochreFroglight};
        for (int i = 0; i < innerTowers.length; i++) {
            int tx = innerTowers[i][0];
            int tz = innerTowers[i][1];
            int topY = innerTowers[i][2];
            buildHollowSkyscraper(bp, tx, tz, 6, 102, topY, blackConcrete, darkBase, innerAccents[i], innerLights[i], cyanGlass, ironBlock, true);
            // Rooftop billboard & twin HVAC units
            bp.fillBox(tx - 2, topY + 1, tz - 4, tx + 2, topY + 2, tz - 4, innerAccents[i]);
            bp.set(tx, topY + 1, tz - 4, innerLights[i]);
            bp.set(tx - 3, topY + 1, tz + 3, weatheredCopper);
            bp.addSafeSpawn(tx, topY + 1, tz, innerLights[i]);
        }

        // 4. 4 Cardinal Outer Relay Skyscrapers ((±38, 0), (0, ±38), Y=102..124)
        int[][] outerCardinals = {{38, 0, 122}, {-38, 0, 122}, {0, 38, 124}, {0, -38, 124}};
        BlockState[] outerAccents = {magentaNeon, cyanNeon, yellowNeon, purpleNeon};
        for (int i = 0; i < outerCardinals.length; i++) {
            int tx = outerCardinals[i][0];
            int tz = outerCardinals[i][1];
            int topY = outerCardinals[i][2];
            buildHollowSkyscraper(bp, tx, tz, 6, 102, topY, basalt, blackConcrete, outerAccents[i], innerLights[i], magentaGlass, weatheredCopper, true);
            bp.set(tx, topY + 1, tz, ochreFroglight);
            bp.addSafeSpawn(tx, topY + 1, tz + 2, innerLights[i]);
        }

        // 5. 4 Outer Corner Mega-Towers ((±38, ±38), Y=103..128) with helipads & spire antennas
        int[][] farCorners = {{38, 38, 128}, {-38, 38, 128}, {38, -38, 128}, {-38, -38, 128}};
        for (int i = 0; i < farCorners.length; i++) {
            int tx = farCorners[i][0];
            int tz = farCorners[i][1];
            int topY = farCorners[i][2];
            buildHollowSkyscraper(bp, tx, tz, 6, 103, topY, blackConcrete, blackstoneBrick, innerAccents[i], innerLights[i], purpleGlass, ironBlock, true);
            // Rooftop Antenna Spire
            bp.set(tx + 3, topY + 1, tz - 3, weatheredCopper);
            bp.set(tx + 3, topY + 2, tz - 3, ironBars);
            bp.set(tx + 3, topY + 3, tz - 3, endRod);
            bp.set(tx + 3, topY + 4, tz - 3, lightningRod);
            bp.addSafeSpawn(tx, topY + 1, tz, innerLights[i]);
            bp.addSafeSpawn(tx - 3, topY + 1, tz + 3, innerLights[i]);
        }

        // 6. ALL Cyber Skybridges Fortified to 5-Wide, 3-4 Layer Armored Deepslate/Glass Trusses!
        MapDetailHelper.buildFortifiedBridgeX(bp, 27, 32, 0, 108, cyanGlass, cyanNeon, darkBase, blackstoneBrick, ironBars, seaLantern, 0);
        MapDetailHelper.buildFortifiedBridgeX(bp, -32, -27, 0, 108, magentaGlass, magentaNeon, darkBase, blackstoneBrick, ironBars, pearlescentFroglight, 0);
        MapDetailHelper.buildFortifiedBridgeZ(bp, 27, 32, 0, 108, cyanGlass, limeNeon, darkBase, blackstoneBrick, ironBars, verdantFroglight, 0);
        MapDetailHelper.buildFortifiedBridgeZ(bp, -32, -27, 0, 108, magentaGlass, yellowNeon, darkBase, blackstoneBrick, ironBars, ochreFroglight, 0);

        MapDetailHelper.buildFortifiedBridgeX(bp, 6, 32, 0, 120, cyanGlass, cyanNeon, blackConcrete, weatheredCopper, endRod, seaLantern, 2);
        MapDetailHelper.buildFortifiedBridgeX(bp, -32, -6, 0, 120, magentaGlass, magentaNeon, blackConcrete, weatheredCopper, endRod, pearlescentFroglight, 2);
        MapDetailHelper.buildFortifiedBridgeZ(bp, 6, 32, 0, 120, cyanGlass, limeNeon, blackConcrete, weatheredCopper, endRod, verdantFroglight, 2);
        MapDetailHelper.buildFortifiedBridgeZ(bp, -32, -6, 0, 120, magentaGlass, yellowNeon, blackConcrete, weatheredCopper, endRod, ochreFroglight, 2);

        // Outer Perimeter Skybridges (Y=114 & Y=121)
        MapDetailHelper.buildFortifiedBridgeZ(bp, 7, 31, 38, 114, magentaGlass, magentaNeon, darkBase, blackstoneBrick, ironBars, pearlescentFroglight, 2);
        MapDetailHelper.buildFortifiedBridgeZ(bp, -31, -7, 38, 114, cyanGlass, cyanNeon, darkBase, blackstoneBrick, ironBars, seaLantern, 2);
        MapDetailHelper.buildFortifiedBridgeZ(bp, 7, 31, -38, 114, cyanGlass, limeNeon, darkBase, blackstoneBrick, ironBars, verdantFroglight, 2);
        MapDetailHelper.buildFortifiedBridgeZ(bp, -31, -7, -38, 114, purpleGlass, yellowNeon, darkBase, blackstoneBrick, ironBars, ochreFroglight, 2);

        MapDetailHelper.buildFortifiedBridgeX(bp, 7, 31, 38, 121, cyanGlass, yellowNeon, blackConcrete, darkBase, endRod, ochreFroglight, 2);
        MapDetailHelper.buildFortifiedBridgeX(bp, -31, -7, 38, 121, magentaGlass, limeNeon, blackConcrete, darkBase, endRod, verdantFroglight, 2);
        MapDetailHelper.buildFortifiedBridgeX(bp, 7, 31, -38, 121, purpleGlass, cyanNeon, blackConcrete, darkBase, endRod, seaLantern, 2);
        MapDetailHelper.buildFortifiedBridgeX(bp, -31, -7, -38, 121, cyanGlass, magentaNeon, blackConcrete, darkBase, endRod, pearlescentFroglight, 2);

        // Armored 3-layer Diagonal Sky-Spans at Y=124 (inner tower roof -> corner mega-tower)
        for (int[] fc : farCorners) {
            int sx = Integer.signum(fc[0]);
            int sz = Integer.signum(fc[1]);
            for (int t = 25; t <= 32; t++) {
                if (t == 28 || t == 29) continue;
                int bx = sx * t;
                int bz = sz * t;
                bp.fillBox(bx - 2, 124, bz - 2, bx + 2, 124, bz + 2, (t % 2 == 0) ? cyanNeon : cyanGlass);
                bp.fillBox(bx - 2, 123, bz - 2, bx + 2, 123, bz + 2, darkBase);
                bp.fillBox(bx - 1, 122, bz - 1, bx + 1, 122, bz + 1, weatheredCopper);
            }
        }

        // 7. Hovering Holographic Cyber Sky-Arches & Mid-Air Drone Landing Pads (Y=116, 125, 139)
        for (int t = -21; t <= 21; t++) {
            int archY = (int) Math.round(126.0 + 13.0 * Math.cos((t / 21.0) * (Math.PI * 0.5)));
            bp.set(t, archY, 0, Math.abs(t) % 4 == 0 ? pearlescentFroglight : cyanNeon);
            bp.set(t, archY - 1, 0, cyanGlass);
            bp.set(0, archY, t, Math.abs(t) % 4 == 0 ? ochreFroglight : magentaNeon);
            bp.set(0, archY - 1, t, magentaGlass);
        }
        int[][] drones = {{11, 115, 11}, {-11, 115, 11}, {11, 115, -11}, {-11, 115, -11},
                {29, 117, 19}, {-29, 117, 19}, {29, 117, -19}, {-29, 117, -19}};
        for (int[] dr : drones) {
            bp.fillBox(dr[0] - 2, dr[1], dr[2] - 2, dr[0] + 2, dr[1], dr[2] + 2, darkBase);
            bp.fillBox(dr[0] - 1, dr[1], dr[2] - 1, dr[0] + 1, dr[1], dr[2] + 1, verdantFroglight);
            bp.fillBox(dr[0] - 1, dr[1] - 1, dr[2] - 1, dr[0] + 1, dr[1] - 1, dr[2] + 1, blackConcrete);
            bp.set(dr[0] + 2, dr[1] + 1, dr[2] + 2, endRod);
            bp.set(dr[0] - 2, dr[1] + 1, dr[2] - 2, endRod);
        }

        // Central Broadcast Spire Summit Deck spawns (all 20 spawns on rooftops & summit @ Y=123..131)
        int[][] spireDeck = {{4, 131, 0}, {-4, 131, 0}, {0, 131, 4}, {0, 131, -4}};
        for (int[] sp : spireDeck) {
            bp.clearBox(sp[0] - 1, sp[1], sp[2] - 1, sp[0] + 1, sp[1] + 2, sp[2] + 1);
            bp.addSafeSpawn(sp[0], sp[1], sp[2], seaLantern);
        }

        return bp;
    }

    private static void buildHollowSkyscraper(MapBlueprint bp, int cx, int cz, int halfSize,
                                              int minY, int topY, BlockState wall, BlockState floor,
                                              BlockState neon, BlockState light, BlockState glass,
                                              BlockState trimMetal, boolean withStairs) {
        bp.fillBox(cx - halfSize, minY, cz - halfSize, cx + halfSize, minY + 1, cz + halfSize, floor);
        for (int x = cx - halfSize; x <= cx + halfSize; x++) {
            for (int z = cz - halfSize; z <= cz + halfSize; z++) {
                boolean edge = (x == cx - halfSize || x == cx + halfSize || z == cz - halfSize || z == cz + halfSize);
                boolean corner = ((x == cx - halfSize || x == cx + halfSize) && (z == cz - halfSize || z == cz + halfSize));
                for (int y = minY + 2; y <= topY; y++) {
                    if (y == topY || y == topY - 1) {
                        // Double-thick rooftop deck so snowballs cannot punch through roof instantly
                        bp.set(x, y, z, edge ? (y == topY ? neon : trimMetal) : ((x == cx || z == cz) ? light : floor));
                    } else if ((y - minY) % 6 == 0) {
                        bp.set(x, y, z, edge ? neon : glass);
                    } else if (edge) {
                        int floorLocal = (y - minY) % 6;
                        boolean door = !corner && (Math.abs(x - cx) <= 1 || Math.abs(z - cz) <= 1) && floorLocal >= 1 && floorLocal <= 3;
                        boolean win = !corner && !door && floorLocal >= 2 && floorLocal <= 4;
                        if (door) {
                            bp.clear(x, y, z);
                        } else if (win) {
                            bp.set(x, y, z, glass);
                        } else {
                            bp.set(x, y, z, corner ? trimMetal : wall);
                        }
                    } else {
                        bp.clear(x, y, z);
                    }
                }
            }
        }
        if (withStairs) {
            int innerR = Math.max(2, halfSize - 2);
            for (int y = minY + 2; y <= topY; y++) {
                int step = y - (minY + 2);
                int side = (step / (innerR * 2)) % 4;
                int pos = (step % (innerR * 2)) - innerR;
                int sx = switch (side) {
                    case 0 -> cx + pos;
                    case 1 -> cx + innerR;
                    case 2 -> cx - pos;
                    default -> cx - innerR;
                };
                int sz = switch (side) {
                    case 0 -> cz - innerR;
                    case 1 -> cz + pos;
                    case 2 -> cz + innerR;
                    default -> cz - pos;
                };
                bp.set(sx, y, sz, (y % 4 == 0) ? light : neon);
                bp.clearBox(sx, y + 1, sz, sx, y + 3, sz);
            }
        }
        bp.set(cx + halfSize - 1, topY + 1, cz + halfSize - 1, neon);
        bp.set(cx + halfSize - 1, topY + 2, cz + halfSize - 1, light);
    }
}
