package com.snowballarena.map;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Nordic Glacial Snowball Citadel (Polished Multi-Material Overhaul):
 * - Sculpted 53-wide crystal snowball (Y=101..135) with layered snow, calcite, diorite, prismarine & amethyst
 * - Equatorial carved dark-prismarine & crystal buttresses + hanging icicle keel underneath (Y=97..100)
 * - Sub-vault cross-tunnels + 4 crystal sanctuary rooms + r=16 vaulted circular ring tunnel
 * - Central Crystal Atrium & smooth 1-block spiral staircase + crown terrace with snowy spruce pines
 * - 4 Nordic Chalet Fortress Towers (r=38) with pitched spruce roofs, stone hearths & campfires
 * - All aerial & circular bridges fortified to 5-wide, 3-4 layers thick with masonry under-arches
 */
public final class GiantSnowballMap {
    private GiantSnowballMap() {
    }

    public static MapBlueprint build() {
        MapBlueprint bp = new MapBlueprint(ArenaMapType.SNOWBALL.getId(), ArenaMapType.SNOWBALL.getDisplayName());

        BlockState snow = Blocks.SNOW_BLOCK.defaultBlockState();
        BlockState calcite = Blocks.CALCITE.defaultBlockState();
        BlockState diorite = Blocks.DIORITE.defaultBlockState();
        BlockState polishedDiorite = Blocks.POLISHED_DIORITE.defaultBlockState();
        BlockState whiteConcrete = Blocks.WHITE_CONCRETE.defaultBlockState();
        BlockState packedIce = Blocks.PACKED_ICE.defaultBlockState();
        BlockState blueIce = Blocks.BLUE_ICE.defaultBlockState();
        BlockState prismarineBrick = Blocks.PRISMARINE_BRICKS.defaultBlockState();
        BlockState darkPrismarine = Blocks.DARK_PRISMARINE.defaultBlockState();
        BlockState amethyst = Blocks.AMETHYST_BLOCK.defaultBlockState();
        BlockState seaLantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState sprucePlanks = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState spruceLog = MapDetailHelper.axisPillar(Blocks.SPRUCE_LOG, Direction.Axis.Y);
        BlockState spruceSlabTop = MapDetailHelper.slab(Blocks.SPRUCE_SLAB, SlabType.TOP);
        BlockState spruceLeaves = MapDetailHelper.persistentLeaves(Blocks.SPRUCE_LEAVES);
        BlockState spruceFence = Blocks.SPRUCE_FENCE.defaultBlockState();
        BlockState cobble = Blocks.COBBLESTONE.defaultBlockState();
        BlockState lightBlueGlass = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
        BlockState cyanGlass = Blocks.CYAN_STAINED_GLASS.defaultBlockState();
        BlockState soulLanternHang = MapDetailHelper.hangingLantern(true);
        BlockState soulLanternStand = MapDetailHelper.standingLantern(true);
        BlockState chainY = MapDetailHelper.chain(Direction.Axis.Y);
        BlockState litCampfire = MapDetailHelper.litCampfire(Direction.NORTH);

        final double cy = 117.5;
        final double rx = 25.8;
        final double ry = 16.5;
        final double rz = 25.8;

        // 1. Sculpted Multi-Material Snowball Core (Y=101..134)
        BlockState[] shellPalette = {snow, snow, calcite, whiteConcrete, polishedDiorite, snow};
        BlockState[] lowerShellPalette = {packedIce, whiteConcrete, diorite, packedIce, blueIce};
        BlockState[] interiorPalette = {snow, snow, whiteConcrete, packedIce, calcite, packedIce};

        for (int x = -27; x <= 27; x++) {
            for (int y = 101; y <= 134; y++) {
                for (int z = -27; z <= 27; z++) {
                    double nx = x / rx;
                    double ny = (y - cy) / ry;
                    double nz = z / rz;
                    double d2 = nx * nx + ny * ny + nz * nz;
                    if (d2 <= 1.0) {
                        BlockState chosen;
                        if (y == 117 && d2 > 0.84) {
                            chosen = ((Math.abs(x) + Math.abs(z)) % 4 == 0) ? amethyst : darkPrismarine; // Equatorial trim band
                        } else if (d2 > 0.86) {
                            chosen = (y <= 108)
                                    ? MapDetailHelper.pickNoise(x, y, z, lowerShellPalette)
                                    : MapDetailHelper.pickNoise(x, y, z, shellPalette);
                        } else {
                            chosen = MapDetailHelper.pickNoise(x, y, z, interiorPalette);
                        }
                        bp.set(x, y, z, chosen);
                    }
                }
            }
        }

        // Hanging sculpted icicle keel underneath the snowball (Y=97..100)
        MapDetailHelper.addHangingUndersideSpires(bp, 22, 102, 97, packedIce, blueIce, seaLantern);

        // 2. Crown Chalet Terrace (Y=129..136) - thickened 2-layer snow deck + Nordic Gazebo & Snowy Pines
        bp.clearBox(-11, 130, -11, 11, 135, 11);
        bp.fillCylinder(0, 129, 129, 0, 10.5, calcite);
        bp.fillCylinder(0, 128, 128, 0, 9.8, packedIce);
        bp.fillRing(0, 129, 129, 0, 8.8, 10.5, darkPrismarine);
        bp.fillRing(0, 130, 130, 0, 9.4, 10.3, spruceFence);

        // 4 Snowy Mini-Spruce Pines on the crown terrace
        int[][] crownTrees = {{7, 7}, {-7, 7}, {7, -7}, {-7, -7}};
        for (int[] ct : crownTrees) {
            bp.fillBox(ct[0], 130, ct[1], ct[0], 133, ct[1], spruceLog);
            bp.fillBox(ct[0] - 1, 132, ct[1] - 1, ct[0] + 1, 132, ct[1] + 1, spruceLeaves);
            bp.set(ct[0], 132, ct[1], spruceLog);
            bp.set(ct[0] + 1, 133, ct[1], spruceLeaves);
            bp.set(ct[0] - 1, 133, ct[1], spruceLeaves);
            bp.set(ct[0], 133, ct[1] + 1, spruceLeaves);
            bp.set(ct[0], 133, ct[1] - 1, spruceLeaves);
            bp.set(ct[0], 134, ct[1], spruceLeaves);
            bp.set(ct[0], 135, ct[1], snow);
        }

        // Crown Obsidian/Prismarine Gazebo (Y=130..136)
        for (int[] d : new int[][]{{4, 0}, {-4, 0}, {0, 4}, {0, -4}}) {
            bp.fillBox(d[0], 130, d[1], d[0], 133, d[1], spruceLog);
            bp.set(d[0] - Integer.signum(d[0]), 132, d[1] - Integer.signum(d[1]), soulLanternHang);
        }
        bp.fillCylinder(0, 134, 134, 0, 5.2, prismarineBrick);
        bp.fillCylinder(0, 135, 135, 0, 3.4, darkPrismarine);
        bp.set(0, 136, 0, amethyst);
        bp.set(0, 137, 0, seaLantern);

        // 3. Lower Secret Cross-Vault & 4 Crystal Relic Chambers (Y=104..108)
        for (int r = -16; r <= 16; r++) {
            for (int w = -1; w <= 1; w++) {
                bp.set(r, 104, w, w == 0 ? prismarineBrick : blueIce);
                bp.set(r, 103, w, darkPrismarine);
                bp.clearBox(r, 105, w, r, 108, w);
                bp.set(w, 104, r, w == 0 ? prismarineBrick : blueIce);
                bp.set(w, 103, r, darkPrismarine);
                bp.clearBox(w, 105, r, w, 108, r);
            }
            if (Math.abs(r) % 5 == 0 && Math.abs(r) > 3) {
                bp.set(r, 108, 0, soulLanternHang);
                bp.set(0, 108, r, soulLanternHang);
            }
        }
        int[][] chambers = {{11, 11}, {-11, 11}, {11, -11}, {-11, -11}};
        for (int[] ch : chambers) {
            bp.fillBox(ch[0] - 4, 103, ch[1] - 4, ch[0] + 4, 104, ch[1] + 4, prismarineBrick);
            bp.clearBox(ch[0] - 3, 105, ch[1] - 3, ch[0] + 3, 108, ch[1] + 3);
            bp.set(ch[0], 104, ch[1], seaLantern);
            bp.set(ch[0], 108, ch[1], soulLanternHang);
            int sx = Integer.signum(ch[0]);
            int sz = Integer.signum(ch[1]);
            bp.set(ch[0] - sx * 2, 105, ch[1] - sz * 2, amethyst);
            for (int s = 1; s <= 9; s++) {
                bp.clearBox(s * sx, 105, s * sz, s * sx, 107, s * sz);
                bp.clearBox(s * sx + sx, 105, s * sz, s * sx + sx, 107, s * sz);
                bp.set(s * sx, 104, s * sz, packedIce);
                bp.set(s * sx, 103, s * sz, darkPrismarine);
            }
            for (int step = 0; step < 9; step++) {
                int stX = ch[0] + sx * (step / 2);
                int stZ = ch[1] + sz * ((step + 1) / 2);
                bp.set(stX, 105 + step, stZ, sprucePlanks);
                bp.set(stX, 104 + step, stZ, darkPrismarine);
                bp.clearBox(stX, 106 + step, stZ, stX, 109 + step, stZ);
            }
        }

        // 4. Grand Circular Vaulted Ring Tunnel (r=16, walkable Y=114, ceiling Y=119 with chandeliers)
        for (int x = -22; x <= 22; x++) {
            for (int z = -22; z <= 22; z++) {
                double r = Math.sqrt(x * x + z * z);
                double dr = r - 16.0;
                for (int y = 112; y <= 119; y++) {
                    double dy = (y - 115.5) / 2.8;
                    double tunnelDist = (dr / 3.2) * (dr / 3.2) + dy * dy;
                    if (tunnelDist <= 1.0) {
                        if (y == 113) {
                            bp.set(x, y, z, Math.abs(dr) <= 1.0 ? blueIce : prismarineBrick);
                        } else if (y == 112) {
                            bp.set(x, y, z, darkPrismarine);
                        } else {
                            bp.clear(x, y, z);
                        }
                    } else if (tunnelDist <= 1.38 && y >= 114) {
                        double angle = Math.toDegrees(Math.atan2(z, x));
                        if (Math.abs(((angle + 180.0) % 30.0) - 15.0) > 12.0) {
                            bp.set(x, y, z, y == 118 ? amethyst : (y == 114 ? darkPrismarine : spruceLog));
                        }
                    }
                }
            }
        }

        // 8 Framed Panoramic Windows around Ring Tunnel with glass & sill stairs
        for (int i = 0; i < 8; i++) {
            double ang = Math.toRadians(i * 45.0 + 22.5);
            for (int r = 18; r <= 27; r++) {
                int wx = (int) Math.round(r * Math.cos(ang));
                int wz = (int) Math.round(r * Math.sin(ang));
                for (int wy = 114; wy <= 117; wy++) {
                    bp.clear(wx, wy, wz);
                    if (r == 21 && (wy == 115 || wy == 116)) {
                        bp.set(wx, wy, wz, wy == 115 ? cyanGlass : lightBlueGlass);
                    }
                }
                if (r == 22) {
                    bp.set(wx, 114, wz, spruceSlabTop);
                    bp.set(wx, 117, wz, soulLanternHang);
                }
            }
        }

        // 5. Central Multi-Tier Crystal Atrium (r <= 6.2, Y=105..129) + Smooth Spiral Staircase
        bp.fillCylinder(0, 104, 104, 0, 7.0, darkPrismarine);
        bp.fillCylinder(0, 103, 103, 0, 6.2, packedIce);
        bp.fillCylinder(0, 104, 104, 0, 2.8, seaLantern);
        bp.fillRing(0, 104, 104, 0, 2.8, 4.2, amethyst);
        for (int y = 105; y <= 129; y++) {
            for (int x = -6; x <= 6; x++) {
                for (int z = -6; z <= 6; z++) {
                    if (x * x + z * z <= 38.0) {
                        bp.clear(x, y, z);
                    }
                }
            }
        }
        // Central faceted crystal pillar up to Y=135
        for (int y = 105; y <= 133; y++) {
            bp.set(0, y, 0, (y % 4 == 0) ? seaLantern : ((y % 2 == 0) ? amethyst : blueIce));
        }
        for (int y = 105; y <= 129; y++) {
            double ang = Math.toRadians(y * 20.0);
            for (double rad = 3.2; rad <= 5.2; rad += 0.9) {
                int sx = (int) Math.round(rad * Math.cos(ang));
                int sz = (int) Math.round(rad * Math.sin(ang));
                bp.set(sx, y, sz, (y % 4 == 0) ? sprucePlanks : packedIce);
                int nx = (int) Math.round(rad * Math.cos(ang + 0.16));
                int nz = (int) Math.round(rad * Math.sin(ang + 0.16));
                bp.set(nx, y, nz, (y % 4 == 0) ? sprucePlanks : packedIce);
            }
        }

        // 6. Upper Observation Chambers (Y=121..125)
        for (int[] dir : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            int cx = dir[0] * 14;
            int cz = dir[1] * 14;
            bp.fillBox(cx - 3, 120, cz - 3, cx + 3, 121, cz + 3, darkPrismarine);
            bp.clearBox(cx - 2, 122, cz - 2, cx + 2, 125, cz + 2);
            bp.set(cx, 121, cz, seaLantern);
            bp.set(cx, 125, cz, soulLanternHang);
            for (int r = 14; r <= 26; r++) {
                int bx = dir[0] * r;
                int bz = dir[1] * r;
                bp.clearBox(bx - 1, 122, bz - 1, bx + 1, 124, bz + 1);
                bp.set(bx, 121, bz, sprucePlanks);
                bp.set(bx, 120, bz, darkPrismarine);
            }
        }

        // 7. 4 Cardinal Tunnels + 4 Outer Nordic Chalet Watchtowers (r=38) + Thick 3-4 Layer Arched Bridges!
        int[][] cardinals = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : cardinals) {
            Direction outDir = d[0] != 0 ? (d[0] > 0 ? Direction.EAST : Direction.WEST) : (d[1] > 0 ? Direction.SOUTH : Direction.NORTH);
            for (int r = 6; r <= 25; r++) {
                for (int w = -1; w <= 1; w++) {
                    int bx = d[0] * r + d[1] * w;
                    int bz = d[1] * r - d[0] * w;
                    bp.set(bx, 113, bz, (w == 0) ? blueIce : prismarineBrick);
                    bp.set(bx, 112, bz, darkPrismarine);
                    bp.clearBox(bx, 114, bz, bx, 117, bz);
                }
            }

            // Outer Nordic Chalet Fortress Tower at r=38 (Y=109..133, 2-3 layer thick floor + pitched chalet roof!)
            int tx = d[0] * 38;
            int tz = d[1] * 38;
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -6; dz <= 6; dz++) {
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    if (dist <= 6.4) {
                        for (int y = 109; y <= 125; y++) {
                            boolean wall = dist >= 4.7;
                            if (y <= 112) {
                                if (dist <= 6.4 - (112 - y) * 1.1) {
                                    bp.set(tx + dx, y, tz + dz, (y == 112) ? prismarineBrick : darkPrismarine);
                                }
                            } else if (y == 113 || y == 119 || y == 125) {
                                bp.set(tx + dx, y, tz + dz, wall ? darkPrismarine : ((dx == 0 || dz == 0) ? amethyst : sprucePlanks));
                                if (y == 119) {
                                    bp.set(tx + dx, y - 1, tz + dz, spruceSlabTop);
                                }
                            } else if (wall) {
                                boolean doorOrWin = (Math.abs(dx) <= 1 || Math.abs(dz) <= 1) && (y % 6 >= 2 && y % 6 <= 4);
                                boolean beamCorner = (Math.abs(dx) >= 4 && Math.abs(dz) >= 4);
                                if (!doorOrWin) {
                                    bp.set(tx + dx, y, tz + dz, beamCorner ? spruceLog : ((y % 2 == 0) ? polishedDiorite : snow));
                                } else if (y % 6 == 3 && Math.abs(dx) != 0 && Math.abs(dz) != 0) {
                                    bp.set(tx + dx, y, tz + dz, cyanGlass);
                                } else {
                                    bp.clear(tx + dx, y, tz + dz);
                                }
                            } else {
                                bp.clear(tx + dx, y, tz + dz);
                            }
                        }
                    }
                }
            }
            // Pitched Nordic gable roof + glowing hearth chimney (Y=126..132)
            for (int step = 0; step < 5; step++) {
                int half = 5 - step;
                int roofY = 126 + step;
                for (int dx = -half; dx <= half; dx++) {
                    bp.set(tx + dx, roofY, tz - half, MapDetailHelper.stair(Blocks.SPRUCE_STAIRS, Direction.SOUTH, Half.BOTTOM));
                    bp.set(tx + dx, roofY, tz + half, MapDetailHelper.stair(Blocks.SPRUCE_STAIRS, Direction.NORTH, Half.BOTTOM));
                    if (step < 4) {
                        bp.set(tx + dx, roofY - 1, tz - half, darkPrismarine);
                        bp.set(tx + dx, roofY - 1, tz + half, darkPrismarine);
                    }
                }
                for (int dz = -half + 1; dz <= half - 1; dz++) {
                    bp.set(tx - half, roofY, tz + dz, MapDetailHelper.stair(Blocks.SPRUCE_STAIRS, Direction.EAST, Half.BOTTOM));
                    bp.set(tx + half, roofY, tz + dz, MapDetailHelper.stair(Blocks.SPRUCE_STAIRS, Direction.WEST, Half.BOTTOM));
                }
            }
            bp.fillBox(tx - 1, 130, tz - 1, tx + 1, 130, tz + 1, prismarineBrick);
            bp.set(tx, 131, tz, litCampfire); // Smoking Nordic hearth atop roof
            bp.set(tx, 128, tz, seaLantern);
            bp.set(tx, 127, tz, chainY);
            bp.set(tx, 126, tz, soulLanternHang);

            // Shutter accents & outdoor torches/lanterns on cardinal piers
            bp.set(tx + d[0] * 5, 116, tz + d[1] * 5, MapDetailHelper.trapdoor(Blocks.SPRUCE_TRAPDOOR, outDir, Half.TOP, true));

            // Internal stairs Y=114 -> 119 -> 125
            for (int step = 0; step < 6; step++) {
                bp.set(tx - 3 + step, 114 + step, tz - 3, sprucePlanks);
                bp.set(tx - 3 + step, 113 + step, tz - 3, packedIce);
                bp.clearBox(tx - 3 + step, 115 + step, tz - 3, tx - 3 + step, 117 + step, tz - 3);
                bp.set(tx + 3, 120 + step, tz - 3 + step, sprucePlanks);
                bp.clearBox(tx + 3, 121 + step, tz - 3 + step, tx + 3, 123 + step, tz - 3 + step);
            }

            // Fortified 5-wide, 3-4 layer thick Lower & Upper Cardinal Sky-Bridges!
            if (d[0] != 0) {
                int xA = d[0] > 0 ? 22 : -33;
                int xB = d[0] > 0 ? 33 : -22;
                MapDetailHelper.buildFortifiedBridgeX(bp, xA, xB, 0, 113, blueIce, packedIce, prismarineBrick, darkPrismarine, spruceFence, seaLantern, 0);
                MapDetailHelper.buildFortifiedBridgeX(bp, xA + 1, xB - 1, 0, 121, snow, sprucePlanks, darkPrismarine, packedIce, spruceLog, amethyst, 2);
            } else {
                int zA = d[1] > 0 ? 22 : -33;
                int zB = d[1] > 0 ? 33 : -22;
                MapDetailHelper.buildFortifiedBridgeZ(bp, zA, zB, 0, 113, blueIce, packedIce, prismarineBrick, darkPrismarine, spruceFence, seaLantern, 0);
                MapDetailHelper.buildFortifiedBridgeZ(bp, zA + 1, zB - 1, 0, 121, snow, sprucePlanks, darkPrismarine, packedIce, spruceLog, amethyst, 2);
            }
        }

        // 8. 4 Corner Sky Observatory Bastions (2-3 layers thick) & Fortified Circular Arc Sky-Bridges!
        int[][] diagLookouts = {{26, 26}, {-26, 26}, {26, -26}, {-26, -26}};
        for (int[] dl : diagLookouts) {
            bp.fillBox(dl[0] - 4, 117, dl[1] - 4, dl[0] + 4, 117, dl[1] + 4, darkPrismarine);
            bp.fillBox(dl[0] - 4, 118, dl[1] - 4, dl[0] + 4, 119, dl[1] + 4, prismarineBrick);
            bp.fillBox(dl[0] - 3, 120, dl[1] - 3, dl[0] + 3, 123, dl[1] + 3, sprucePlanks);
            bp.clearBox(dl[0] - 2, 120, dl[1] - 2, dl[0] + 2, 122, dl[1] + 2);
            bp.set(dl[0], 119, dl[1], amethyst);
            bp.fillBox(dl[0] - 3, 124, dl[1] - 3, dl[0] + 3, 124, dl[1] + 3, snow);
            bp.set(dl[0], 125, dl[1], soulLanternStand);
            bp.clearBox(dl[0] + 1, 125, dl[1] - 1, dl[0] + 3, 127, dl[1] + 1);
            bp.addSafeSpawn(dl[0] + 2, 125, dl[1], snow);
            bp.clearBox(dl[0] - 3, 125, dl[1] - 1, dl[0] - 1, 127, dl[1] + 1);
            bp.addSafeSpawn(dl[0] - 2, 125, dl[1], snow);
        }
        for (int i = 0; i < 4; i++) {
            double startDeg = i * 90.0 + 10.0;
            double endDeg = (i + 1) * 90.0 - 10.0;
            double midDeg = (startDeg + endDeg) * 0.5;
            MapDetailHelper.buildFortifiedRingArc(bp, 37.0, startDeg, endDeg, 119,
                    blueIce, packedIce, prismarineBrick, darkPrismarine, seaLantern,
                    midDeg - 3.0, midDeg + 3.0);
        }

        // 9. Soaring Arched Crystal Flying Ribs connecting Outer Chalet Roofs -> Crown Terrace + Atrium Chandelier
        for (int[] d : cardinals) {
            for (int t = 0; t <= 26; t++) {
                double frac = t / 26.0;
                double r = 34.0 - frac * 24.0;
                int y = (int) Math.round(126.0 + 11.0 * Math.sin(frac * Math.PI) + frac * 4.0);
                int arcX = (int) Math.round(d[0] * r);
                int arcZ = (int) Math.round(d[1] * r);
                bp.fillBox(arcX - 1, y, arcZ - 1, arcX + 1, y, arcZ + 1, (t % 4 == 0) ? seaLantern : packedIce);
                bp.set(arcX, y - 1, arcZ, darkPrismarine);
                if (t % 6 == 0) {
                    bp.set(arcX, y - 2, arcZ, chainY);
                    bp.set(arcX, y - 3, arcZ, soulLanternHang);
                }
            }
            // Frozen stained-glass arched portals at tunnel exits (r=24..25)
            int px = d[0] * 25;
            int pz = d[1] * 25;
            for (int w = -2; w <= 2; w++) {
                int ax = px + d[1] * w;
                int az = pz - d[0] * w;
                bp.set(ax, 118, az, Math.abs(w) == 2 ? darkPrismarine : lightBlueGlass);
            }
        }
        // Central Crystal Atrium Chandelier (hanging at Y=123..127 around center spire)
        for (int[] off : new int[][]{{2, 0}, {-2, 0}, {0, 2}, {0, -2}}) {
            bp.set(off[0], 126, off[1], darkPrismarine);
            bp.set(off[0], 125, off[1], chainY);
            bp.set(off[0], 124, off[1], soulLanternHang);
        }

        // Summit Crown Chalet Terrace safe spawns (all 16 spawns on upper bastions + crown @ Y=125..130)
        int[][] crownSpawns = {
                {6, 130, 0}, {-6, 130, 0}, {0, 130, 6}, {0, 130, -6},
                {4, 130, 4}, {-4, 130, 4}, {4, 130, -4}, {-4, 130, -4}
        };
        for (int[] s : crownSpawns) {
            bp.clearBox(s[0] - 1, s[1], s[2] - 1, s[0] + 1, s[1] + 2, s[2] + 1);
            bp.addSafeSpawn(s[0], s[1], s[2], packedIce);
        }

        return bp;
    }
}
