package com.snowballarena.map;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * Sky Maya Cloud-Forest Temple Citadel (Architectural Overhaul):
 * - Overgrown sandstone, weathered mud-brick, mossy stone brick, gilded blackstone & oxidized copper palette
 * - Monumental 4-sided Stepped Sun Pyramid (Y=107..136) with carved serpent balustrades,
 *   emerald eye sculptures, lit campfire braziers & dual-chamber crypt/treasury
 * - 4 Corner Maya Watchtowers with corbeled comb roofs & draping moss/azalea tendrils
 * - 4 Giant Buttressed Jungle Canopy Trees with glowing shroomlight fruit
 * - All perimeter & high canopy viaducts fortified to 5-wide, 3-4 layer thick arched stone bridges
 */
public final class SkyMayaTempleMap {
    private SkyMayaTempleMap() {
    }

    public static MapBlueprint build() {
        MapBlueprint bp = new MapBlueprint(ArenaMapType.MAYA.getId(), ArenaMapType.MAYA.getDisplayName());

        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState cobble = Blocks.COBBLESTONE.defaultBlockState();
        BlockState mossyCobble = Blocks.MOSSY_COBBLESTONE.defaultBlockState();
        BlockState stoneBricks = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState mossyBricks = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
        BlockState crackedBricks = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        BlockState mudBricks = Blocks.MUD_BRICKS.defaultBlockState();
        BlockState tuff = Blocks.TUFF.defaultBlockState();
        BlockState mossBlock = Blocks.MOSS_BLOCK.defaultBlockState();
        BlockState grassBlock = Blocks.GRASS_BLOCK.defaultBlockState();
        BlockState sandstone = Blocks.SANDSTONE.defaultBlockState();
        BlockState smoothSandstone = Blocks.SMOOTH_SANDSTONE.defaultBlockState();
        BlockState cutSandstone = Blocks.CUT_SANDSTONE.defaultBlockState();
        BlockState chiseledSandstone = Blocks.CHISELED_SANDSTONE.defaultBlockState();
        BlockState redSandstone = Blocks.RED_SANDSTONE.defaultBlockState();
        BlockState goldBlock = Blocks.GOLD_BLOCK.defaultBlockState();
        BlockState rawGoldBlock = Blocks.RAW_GOLD_BLOCK.defaultBlockState();
        BlockState emeraldBlock = Blocks.EMERALD_BLOCK.defaultBlockState();
        BlockState gildedBlackstone = Blocks.GILDED_BLACKSTONE.defaultBlockState();
        BlockState oxidizedCopper = Blocks.OXIDIZED_COPPER.defaultBlockState();
        BlockState shroomlight = Blocks.SHROOMLIGHT.defaultBlockState();
        BlockState ochreFroglight = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
        BlockState orangeGlass = Blocks.ORANGE_STAINED_GLASS.defaultBlockState();
        BlockState jungleLog = MapDetailHelper.axisPillar(Blocks.JUNGLE_LOG, Direction.Axis.Y);
        BlockState jungleWood = Blocks.JUNGLE_WOOD.defaultBlockState();
        BlockState jungleLeaves = MapDetailHelper.persistentLeaves(Blocks.JUNGLE_LEAVES);
        BlockState azaleaLeaves = MapDetailHelper.persistentLeaves(Blocks.AZALEA_LEAVES);
        BlockState azaleaFlower = MapDetailHelper.persistentLeaves(Blocks.FLOWERING_AZALEA_LEAVES);
        BlockState litCampfire = MapDetailHelper.litCampfire(Direction.NORTH);
        BlockState lanternHang = MapDetailHelper.hangingLantern(false);

        BlockState[] islandJungleTop = {mossBlock, grassBlock, mossyCobble, azaleaLeaves, mossBlock};
        BlockState[] stoneNoise = {stoneBricks, mossyBricks, crackedBricks, mudBricks, cobblestoneOrTuff(tuff, mossyCobble)};

        // 1. Lush Floating Island & Catacombs Base (r ~ 40, Y=100..106)
        for (int x = -42; x <= 42; x++) {
            for (int z = -42; z <= 42; z++) {
                double d = Math.sqrt(x * x + z * z);
                double angle = Math.atan2(z, x);
                double maxR = 40.2 + 1.5 * Math.sin(angle * 4.0);
                if (d <= maxR) {
                    boolean plazaPath = (Math.abs(x) <= 3 || Math.abs(z) <= 3) && d <= 38.0;
                    BlockState top;
                    if (plazaPath) {
                        top = MapDetailHelper.pickNoise(x, 106, z, smoothSandstone, mossyBricks, sandstone, cutSandstone);
                    } else if (d <= 21.0) {
                        top = MapDetailHelper.pickNoise(x, 106, z, cutSandstone, smoothSandstone, mudBricks);
                    } else if (d > maxR - 1.5) {
                        top = mossyBricks;
                    } else {
                        top = MapDetailHelper.pickNoise(x, 106, z, islandJungleTop);
                    }
                    bp.set(x, 106, z, top);
                    bp.set(x, 105, z, MapDetailHelper.pickNoise(x, 105, z, stoneNoise));
                    bp.set(x, 104, z, cobble);
                    if (d <= maxR - 1.2) bp.set(x, 103, z, stone);
                    if (d <= maxR - 3.2) bp.set(x, 102, z, mossyCobble);
                    if (d <= 28.0) bp.set(x, 101, z, tuff);
                    if (d <= 18.0) bp.set(x, 100, z, stone);
                }
            }
        }
        MapDetailHelper.addHangingUndersideSpires(bp, 34, 102, 97, stone, mossyCobble, shroomlight);

        // Subterranean Temple Catacomb Tunnels & 4 Underground Relic Vaults (Y=102..105)
        for (int r = -28; r <= 28; r++) {
            for (int w = -1; w <= 1; w++) {
                bp.set(r, 101, w, w == 0 ? gildedBlackstone : stoneBricks);
                bp.clearBox(r, 102, w, r, 105, w);
                bp.set(w, 101, r, w == 0 ? gildedBlackstone : stoneBricks);
                bp.clearBox(w, 102, r, w, 105, r);
            }
            if (Math.abs(r) % 7 == 0 && Math.abs(r) > 2) {
                bp.set(r, 105, 0, shroomlight);
                bp.set(0, 105, r, shroomlight);
                bp.set(r, 104, 0, lanternHang);
                bp.set(0, 104, r, lanternHang);
            }
        }
        int[][] relicVaults = {{19, 19}, {-19, 19}, {19, -19}, {-19, -19}};
        for (int[] rv : relicVaults) {
            bp.fillBox(rv[0] - 4, 101, rv[1] - 4, rv[0] + 4, 101, rv[1] + 4, mossyBricks);
            bp.clearBox(rv[0] - 3, 102, rv[1] - 3, rv[0] + 3, 105, rv[1] + 3);
            bp.set(rv[0], 101, rv[1], ochreFroglight);
            bp.set(rv[0] + 2, 102, rv[1] + 2, rawGoldBlock);
            bp.set(rv[0] - 2, 102, rv[1] - 2, oxidizedCopper);
            int sx = Integer.signum(rv[0]);
            for (int x = 0; x != rv[0]; x += sx) {
                bp.set(x, 101, rv[1], stoneBricks);
                bp.clearBox(x, 102, rv[1], x, 104, rv[1]);
            }
            for (int s = 0; s < 5; s++) {
                int stZ = rv[1] + Integer.signum(rv[1]) * s;
                bp.set(rv[0], 102 + s, stZ, cutSandstone);
                bp.clearBox(rv[0], 103 + s, stZ, rv[0], 108, stZ);
            }
        }

        // 2. Monumental 4-Sided Stepped Great Sun Pyramid (31x31 base, Y=107..136)
        BlockState[] pyramidNoise = {sandstone, cutSandstone, smoothSandstone, mossyBricks, mudBricks};
        for (int step = 0; step < 12; step++) {
            int half = 16 - step;
            int yBase = 107 + step * 2;
            for (int y = yBase; y <= yBase + 1; y++) {
                for (int x = -half; x <= half; x++) {
                    for (int z = -half; z <= half; z++) {
                        boolean lowerCrypt = (y >= 107 && y <= 112 && Math.abs(x) <= 7 && Math.abs(z) <= 7);
                        boolean upperTreasury = (y >= 115 && y <= 119 && Math.abs(x) <= 4 && Math.abs(z) <= 4);
                        if (!lowerCrypt && !upperTreasury) {
                            BlockState mat = (y == yBase + 1 && (Math.abs(x) == half || Math.abs(z) == half))
                                    ? (step % 3 == 0 ? oxidizedCopper : (step % 2 == 0 ? chiseledSandstone : redSandstone))
                                    : MapDetailHelper.pickNoise(x, y, z, pyramidNoise);
                            bp.set(x, y, z, mat);
                        }
                    }
                }
            }
        }
        // Ceremonial Stepped Stairways + Carved Serpent Balustrades & Campfire Braziers!
        for (int step = 0; step < 12; step++) {
            int r = 16 - step;
            int y = 107 + step * 2;
            for (int w = -2; w <= 2; w++) {
                bp.clear(w, y + 1, -r);
                bp.clear(w, y + 1, r);
                bp.clear(-r, y + 1, w);
                bp.clear(r, y + 1, w);
                bp.set(w, y, -r, w == 0 ? redSandstone : cutSandstone);
                bp.set(w, y, r, w == 0 ? redSandstone : cutSandstone);
                bp.set(-r, y, w, w == 0 ? redSandstone : cutSandstone);
                bp.set(r, y, w, w == 0 ? redSandstone : cutSandstone);
            }
            // Balustrade serpents at w = ±3
            for (int side : new int[]{-3, 3}) {
                bp.set(side, y + 1, -r, gildedBlackstone);
                bp.set(side, y + 1, r, gildedBlackstone);
                bp.set(-r, y + 1, side, gildedBlackstone);
                bp.set(r, y + 1, side, gildedBlackstone);
            }
        }
        // Serpent Heads with Emerald Eyes & Ceremonial Campfire Braziers at Stairway Bases
        for (int side : new int[]{-3, 3}) {
            bp.set(side, 108, 17, emeraldBlock);
            bp.set(side, 108, -17, emeraldBlock);
            bp.set(17, 108, side, emeraldBlock);
            bp.set(-17, 108, side, emeraldBlock);
            bp.set(side, 109, 17, litCampfire);
            bp.set(side, 109, -17, litCampfire);
            bp.set(17, 109, side, litCampfire);
            bp.set(-17, 109, side, litCampfire);
        }

        // Sanctuary Tunnels & Upper Treasury Windows
        for (int r = 7; r <= 16; r++) {
            for (int w = -1; w <= 1; w++) {
                bp.clearBox(w, 107, r, w, 109, r);
                bp.clearBox(w, 107, -r, w, 109, -r);
                bp.clearBox(r, 107, w, r, 109, w);
                bp.clearBox(-r, 107, w, -r, 109, w);
            }
        }
        for (int r = 4; r <= 12; r++) {
            bp.clearBox(0, 116, r, 0, 118, r);
            bp.clearBox(0, 116, -r, 0, 118, -r);
            bp.clearBox(r, 116, 0, r, 118, 0);
            bp.clearBox(-r, 116, 0, -r, 118, 0);
        }
        bp.set(0, 106, 0, shroomlight);
        bp.set(2, 107, 2, goldBlock);
        bp.set(-2, 107, -2, emeraldBlock);
        bp.set(0, 114, 0, goldBlock);
        bp.set(0, 115, 0, ochreFroglight);
        for (int s = 0; s < 8; s++) {
            bp.set(-3 + s, 107 + s, -3, goldBlock);
            bp.clearBox(-3 + s, 108 + s, -3, -3 + s, 111 + s, -3);
        }

        // Golden Sun Altar Temple Crown (Y=130..136)
        bp.fillBox(-5, 130, -5, 5, 130, 5, cutSandstone);
        bp.fillBox(-4, 129, -4, 4, 129, 4, gildedBlackstone);
        for (int dx : new int[]{-4, 4}) {
            for (int dz : new int[]{-4, 4}) {
                bp.fillBox(dx, 131, dz, dx, 133, dz, chiseledSandstone);
                bp.set(dx, 134, dz, oxidizedCopper);
                bp.set(dx, 135, dz, litCampfire);
            }
        }
        bp.fillBox(-1, 131, -1, 1, 131, 1, rawGoldBlock);
        bp.set(0, 132, 0, shroomlight);
        bp.set(0, 133, 0, emeraldBlock);
            bp.set(0, 134, 0, goldBlock);
            bp.set(0, 135, 0, ochreFroglight);
            for (int[] ps : new int[][]{{3, 0}, {-3, 0}, {0, 3}, {0, -3}}) {
                bp.clearBox(ps[0] - 1, 131, ps[1] - 1, ps[0] + 1, 133, ps[1] + 1);
                bp.addSafeSpawn(ps[0], 131, ps[1], cutSandstone);
            }

        // 3. 4 Hollow Maya Temple Watchtowers at (±25, ±25) (Y=107..125) with Corbeled Roof Combs & Vine Drapes
        int[][] towers = {{25, 25}, {-25, 25}, {25, -25}, {-25, -25}};
        for (int[] tw : towers) {
            int tx = tw[0];
            int tz = tw[1];
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    boolean border = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                    boolean corner = Math.abs(dx) == 4 && Math.abs(dz) == 4;
                    for (int y = 107; y <= 122; y++) {
                        if (y == 115 || y == 122) {
                            bp.set(tx + dx, y, tz + dz, border ? chiseledSandstone : cutSandstone);
                            if (y == 122) {
                                bp.set(tx + dx, y - 1, tz + dz, mudBricks);
                            }
                        } else if (border) {
                            boolean door = !corner && (Math.abs(dx) <= 1 || Math.abs(dz) <= 1) && (y <= 110 || (y >= 116 && y <= 118));
                            boolean win = !corner && !door && (y == 112 || y == 119);
                            if (!door) {
                                bp.set(tx + dx, y, tz + dz, corner ? chiseledSandstone : (win ? orangeGlass
                                        : MapDetailHelper.pickNoise(tx + dx, y, tz + dz, mossyBricks, crackedBricks, mudBricks)));
                            } else {
                                bp.clear(tx + dx, y, tz + dz);
                            }
                        } else {
                            bp.clear(tx + dx, y, tz + dz);
                        }
                    }
                }
            }
            // Mayan Corbeled Roof Comb + Draped Azalea Vines & Golden Finial
            for (int c = -4; c <= 4; c += 2) {
                bp.set(tx + c, 123, tz - 4, MapDetailHelper.stair(Blocks.SANDSTONE_STAIRS, Direction.NORTH, Half.BOTTOM));
                bp.set(tx + c, 123, tz + 4, MapDetailHelper.stair(Blocks.SANDSTONE_STAIRS, Direction.SOUTH, Half.BOTTOM));
                bp.set(tx + c, 121, tz + 5, azaleaLeaves);
                bp.set(tx + c, 120, tz + 5, mossBlock);
            }
            for (int s = 0; s < 8; s++) {
                bp.set(tx - 2 + (s % 4), 107 + s, tz - 2 + (s / 4), cutSandstone);
                bp.clearBox(tx - 2 + (s % 4), 108 + s, tz - 2 + (s / 4), tx - 2 + (s % 4), 111 + s, tz - 2 + (s / 4));
                bp.set(tx + 2, 115 + s, tz - 2 + (s % 4), cutSandstone);
                bp.clearBox(tx + 2, 116 + s, tz - 2 + (s % 4), tx + 2, 119 + s, tz - 2 + (s % 4));
            }
            bp.set(tx, 123, tz, goldBlock);
            bp.set(tx, 124, tz, ochreFroglight);
            bp.set(tx, 125, tz, emeraldBlock);
            bp.addSafeSpawn(tx, 123, tz + 2, cutSandstone);
        }

        // 4. 4 Towering Buttressed Jungle Canopy Trees ((±27, 0), (0, ±27))
        int[][] trees = {{27, 0}, {-27, 0}, {0, 27}, {0, -27}};
        for (int[] t : trees) {
            int tx = t[0];
            int tz = t[1];
            for (int y = 107; y <= 122; y++) {
                bp.fillBox(tx - 1, y, tz - 1, tx + 1, y, tz + 1, jungleLog);
            }
            // Flared gnarled buttress roots at ground base (Y=107..109)
            for (int[] br : new int[][]{{2, 0}, {-2, 0}, {0, 2}, {0, -2}}) {
                bp.set(tx + br[0], 107, tz + br[1], jungleWood);
                bp.set(tx + br[0], 108, tz + br[1], jungleWood);
                bp.set(tx + br[0] * 2 / 2, 107, tz + br[1], mossBlock);
            }
            bp.fillCylinder(tx, 122, 122, tz, 6.4, jungleLeaves);
            bp.fillCylinder(tx, 123, 123, tz, 4.8, mossBlock);
            bp.fillCylinder(tx, 124, 124, tz, 2.4, azaleaFlower);
            bp.set(tx, 123, tz, shroomlight);
            bp.set(tx + 3, 121, tz + 2, lanternHang);
            bp.set(tx - 3, 121, tz - 2, shroomlight);
            for (int y = 107; y <= 122; y++) {
                double a = Math.toRadians(y * 28.0);
                int lx = tx + (int) Math.round(2.5 * Math.cos(a));
                int lz = tz + (int) Math.round(2.5 * Math.sin(a));
                bp.set(lx, y, lz, mossBlock);
            }
            bp.clearBox(tx - 1, 124, tz + 2, tx + 1, 126, tz + 4);
            bp.addSafeSpawn(tx, 124, tz + 3, mossBlock);
            bp.clearBox(tx - 1, 124, tz - 4, tx + 1, 126, tz - 2);
            bp.addSafeSpawn(tx, 124, tz - 3, mossBlock);
        }

        // 5. ALL Temple Sky-Bridges Fortified to 5-Wide, 3-4 Layers Thick!
        MapDetailHelper.buildFortifiedBridgeX(bp, -21, -2, 25, 115, cutSandstone, mossyBricks, mudBricks, gildedBlackstone, chiseledSandstone, shroomlight, 0);
        MapDetailHelper.buildFortifiedBridgeX(bp, 2, 21, 25, 115, cutSandstone, mossyBricks, mudBricks, gildedBlackstone, chiseledSandstone, shroomlight, 0);
        MapDetailHelper.buildFortifiedBridgeX(bp, -21, -2, -25, 115, cutSandstone, mossyBricks, mudBricks, gildedBlackstone, chiseledSandstone, shroomlight, 0);
        MapDetailHelper.buildFortifiedBridgeX(bp, 2, 21, -25, 115, cutSandstone, mossyBricks, mudBricks, gildedBlackstone, chiseledSandstone, shroomlight, 0);
        MapDetailHelper.buildFortifiedBridgeZ(bp, -21, -2, 25, 115, cutSandstone, mossyBricks, mudBricks, gildedBlackstone, chiseledSandstone, shroomlight, 0);
        MapDetailHelper.buildFortifiedBridgeZ(bp, 2, 21, 25, 115, cutSandstone, mossyBricks, mudBricks, gildedBlackstone, chiseledSandstone, shroomlight, 0);
        MapDetailHelper.buildFortifiedBridgeZ(bp, -21, -2, -25, 115, cutSandstone, mossyBricks, mudBricks, gildedBlackstone, chiseledSandstone, shroomlight, 0);
        MapDetailHelper.buildFortifiedBridgeZ(bp, 2, 21, -25, 115, cutSandstone, mossyBricks, mudBricks, gildedBlackstone, chiseledSandstone, shroomlight, 0);

        // 4 Aerial Canopy Viaducts connecting Jungle Tree Tops directly to Upper Pyramid Terrace (3-layer armored)
        for (int r = 11; r <= 23; r++) {
            if (r == 17 || r == 18) continue;
            int y = (r <= 16) ? 120 : 122;
            bp.fillBox(r, y, -2, r, y, 2, r % 3 == 0 ? oxidizedCopper : mossyBricks);
            bp.fillBox(r, y - 1, -2, r, y - 1, 2, mudBricks);
            bp.fillBox(r, y - 2, -1, r, y - 2, 1, gildedBlackstone);

            bp.fillBox(-r, y, -2, -r, y, 2, r % 3 == 0 ? oxidizedCopper : mossyBricks);
            bp.fillBox(-r, y - 1, -2, -r, y - 1, 2, mudBricks);
            bp.fillBox(-r, y - 2, -1, -r, y - 2, 1, gildedBlackstone);

            bp.fillBox(-2, y, r, 2, y, r, r % 3 == 0 ? oxidizedCopper : mossyBricks);
            bp.fillBox(-2, y - 1, r, 2, y - 1, r, mudBricks);
            bp.fillBox(-1, y - 2, r, 1, y - 2, r, gildedBlackstone);

            bp.fillBox(-2, y, -r, 2, y, -r, r % 3 == 0 ? oxidizedCopper : mossyBricks);
            bp.fillBox(-2, y - 1, -r, 2, y - 1, -r, mudBricks);
            bp.fillBox(-1, y - 2, -r, 1, y - 2, -r, gildedBlackstone);
        }

        // Azalea garden shrines
        int[][] garden = {{30, 8}, {-30, 8}, {30, -8}, {-30, -8}, {8, 30}, {-8, 30}, {8, -30}, {-8, -30}};
        for (int[] g : garden) {
            bp.fillBox(g[0], 107, g[1], g[0], 110, g[1], mossyBricks);
            bp.set(g[0], 111, g[1], shroomlight);
            bp.set(g[0] + 1, 107, g[1], azaleaFlower);
        }

        // 6. Stained-Glass Mayan Cascade Waterfalls (non-liquid!) & High Circular Canopy Ring Bridges (Y=123)
        BlockState waterGlass = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
        BlockState foamGlass = Blocks.WHITE_STAINED_GLASS.defaultBlockState();
        BlockState deepWaterGlass = Blocks.CYAN_STAINED_GLASS.defaultBlockState();
        for (int step = 0; step < 12; step++) {
            int r = 17 - step;
            int y = 107 + step * 2;
            // Cascading along East-South diagonal terrace slots without touching stairs
            bp.fillBox(5, 107, r - 1, 6, y, r - 1, (step % 3 == 0) ? foamGlass : ((step % 2 == 0) ? waterGlass : deepWaterGlass));
            bp.fillBox(-6, 107, -r + 1, -5, y, -r + 1, (step % 3 == 0) ? foamGlass : ((step % 2 == 0) ? waterGlass : deepWaterGlass));
        }
        // High Suspended Jungle Canopy Circular Viaduct (r=28, Y=123) connecting all 4 Canopy Trees!
        MapDetailHelper.buildFortifiedRingArc(bp, 28.0, 12.0, 78.0, 123,
                jungleLog, mossBlock, mossyBricks, darkChiseledFallback(mudBricks), shroomlight, 42.0, 48.0);
        MapDetailHelper.buildFortifiedRingArc(bp, 28.0, 102.0, 168.0, 123,
                jungleLog, mossBlock, mossyBricks, darkChiseledFallback(mudBricks), shroomlight, 132.0, 138.0);
        MapDetailHelper.buildFortifiedRingArc(bp, 28.0, 192.0, 258.0, 123,
                jungleLog, mossBlock, mossyBricks, darkChiseledFallback(mudBricks), shroomlight, 222.0, 228.0);
        MapDetailHelper.buildFortifiedRingArc(bp, 28.0, 282.0, 348.0, 123,
                jungleLog, mossBlock, mossyBricks, darkChiseledFallback(mudBricks), shroomlight, 312.0, 318.0);

        return bp;
    }

    private static BlockState darkChiseledFallback(BlockState state) {
        return state;
    }

    private static BlockState cobblestoneOrTuff(BlockState a, BlockState b) {
        return a;
    }
}
