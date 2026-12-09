package com.snowballarena.map;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Color Hourglass (色彩沙漏 — 1:1 陡峭阶梯版):
 * - Upper Inverted Pyramid (Y=134..164): 31 strict 1:1 gradient tiers (ONE single square ring cheb == 3 + t
 *   at each Y-level), expanding from radius 3 up to radius 33. Each level pairs matching concrete/terracotta/wool
 *   with diverse overworld/nether/mineral/copper/wood/prismarine/ice/froglight blocks sharing that level's color theme,
 *   sealed overhead by a translucent rainbow skylight dome (Y=165..167).
 * - Center Pinch Waist (Y=131..133): 2x2 decorative Command Block core at (-1..0, 131..132, -1..0) framed by
 *   open drop chutes into the lower chaotic half.
 * - Lower Upright Chaotic Pyramid (Y=100..130): 31 strict 1:1 gradient chaotic tiers (cheb == 134 - y),
 *   anchored over a thick 4-layer multi-material chaotic foundation (Y=97..100) and filled inside with
 *   suspended fighting terraces, spiral staircases, and floating chaos cubes.
 */
public final class ColorHourglassMap {
    public static final int UPPER_START_Y = 134;
    public static final int UPPER_TIER_COUNT = 31;
    public static final int WAIST_Y = 131;

    /**
     * Kept as an ordered 16-dye reference Concrete array alongside the expanded 31-tier palettes.
     */
    public static final BlockState[] TIER_CONCRETES = {
            Blocks.BLACK_CONCRETE.defaultBlockState(),
            Blocks.GRAY_CONCRETE.defaultBlockState(),
            Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(),
            Blocks.WHITE_CONCRETE.defaultBlockState(),
            Blocks.BROWN_CONCRETE.defaultBlockState(),
            Blocks.RED_CONCRETE.defaultBlockState(),
            Blocks.ORANGE_CONCRETE.defaultBlockState(),
            Blocks.YELLOW_CONCRETE.defaultBlockState(),
            Blocks.LIME_CONCRETE.defaultBlockState(),
            Blocks.GREEN_CONCRETE.defaultBlockState(),
            Blocks.CYAN_CONCRETE.defaultBlockState(),
            Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState(),
            Blocks.BLUE_CONCRETE.defaultBlockState(),
            Blocks.PURPLE_CONCRETE.defaultBlockState(),
            Blocks.MAGENTA_CONCRETE.defaultBlockState(),
            Blocks.PINK_CONCRETE.defaultBlockState()
    };

    /**
     * 31 harmonious color-themed palettes for every 1:1 tier of the upper inverted pyramid (Y=134..164).
     * Combines stained concrete/terracotta/wool with harmonizing stone, wood, mineral, copper, prismarine,
     * frozen ice, nether, and glowing froglight blocks — all non-falling and non-liquid.
     */
    public static final BlockState[][] UPPER_TIER_PALETTES = {
            // t=0..4: Abyssal obsidian -> basalt -> charcoal slate -> andesite mist -> pearl calcite
            { Blocks.BLACK_CONCRETE.defaultBlockState(), Blocks.OBSIDIAN.defaultBlockState(), Blocks.CRYING_OBSIDIAN.defaultBlockState(), Blocks.DEEPSLATE_TILES.defaultBlockState() },
            { Blocks.POLISHED_BASALT.defaultBlockState(), Blocks.BLACK_TERRACOTTA.defaultBlockState(), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), Blocks.DEEPSLATE_BRICKS.defaultBlockState() },
            { Blocks.GRAY_CONCRETE.defaultBlockState(), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), Blocks.TUFF.defaultBlockState(), Blocks.GRAY_TERRACOTTA.defaultBlockState() },
            { Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), Blocks.SMOOTH_STONE.defaultBlockState(), Blocks.POLISHED_ANDESITE.defaultBlockState(), Blocks.LIGHT_GRAY_WOOL.defaultBlockState() },
            { Blocks.CALCITE.defaultBlockState(), Blocks.POLISHED_DIORITE.defaultBlockState(), Blocks.WHITE_TERRACOTTA.defaultBlockState(), Blocks.BONE_BLOCK.defaultBlockState() },
            // t=5..9: Snow quartz -> dark oak umber -> brown terracotta -> crimson nether -> ruby red
            { Blocks.QUARTZ_BLOCK.defaultBlockState(), Blocks.WHITE_CONCRETE.defaultBlockState(), Blocks.SNOW_BLOCK.defaultBlockState(), Blocks.SMOOTH_QUARTZ.defaultBlockState() },
            { Blocks.DARK_OAK_PLANKS.defaultBlockState(), Blocks.BROWN_CONCRETE.defaultBlockState(), Blocks.MUD_BRICKS.defaultBlockState(), Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState() },
            { Blocks.BROWN_TERRACOTTA.defaultBlockState(), Blocks.SPRUCE_PLANKS.defaultBlockState(), Blocks.DRIPSTONE_BLOCK.defaultBlockState(), Blocks.BROWN_WOOL.defaultBlockState() },
            { Blocks.NETHER_BRICKS.defaultBlockState(), Blocks.RED_NETHER_BRICKS.defaultBlockState(), Blocks.CRIMSON_PLANKS.defaultBlockState(), Blocks.NETHER_WART_BLOCK.defaultBlockState() },
            { Blocks.RED_CONCRETE.defaultBlockState(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Blocks.RED_WOOL.defaultBlockState(), MapDetailHelper.glazedTerracotta(Blocks.RED_GLAZED_TERRACOTTA, Direction.NORTH) },
            // t=10..14: Brick clay -> burnished copper -> orange glaze -> aged amber -> honeycomb gold
            { Blocks.RED_TERRACOTTA.defaultBlockState(), Blocks.TERRACOTTA.defaultBlockState(), Blocks.BRICKS.defaultBlockState(), Blocks.MANGROVE_PLANKS.defaultBlockState() },
            { Blocks.COPPER_BLOCK.defaultBlockState(), Blocks.CUT_COPPER.defaultBlockState(), Blocks.ORANGE_TERRACOTTA.defaultBlockState(), Blocks.JUNGLE_PLANKS.defaultBlockState() },
            { Blocks.ORANGE_CONCRETE.defaultBlockState(), Blocks.SHROOMLIGHT.defaultBlockState(), Blocks.ORANGE_WOOL.defaultBlockState(), MapDetailHelper.glazedTerracotta(Blocks.ORANGE_GLAZED_TERRACOTTA, Direction.EAST) },
            { Blocks.EXPOSED_COPPER.defaultBlockState(), Blocks.EXPOSED_CUT_COPPER.defaultBlockState(), Blocks.ACACIA_PLANKS.defaultBlockState(), Blocks.STRIPPED_ACACIA_WOOD.defaultBlockState() },
            { Blocks.HONEYCOMB_BLOCK.defaultBlockState(), Blocks.RAW_GOLD_BLOCK.defaultBlockState(), Blocks.OCHRE_FROGLIGHT.defaultBlockState(), Blocks.OAK_PLANKS.defaultBlockState() },
            // t=15..19: Sunburst yellow -> bamboo meadow -> spring lime -> mossy forest -> emerald canopy
            { Blocks.YELLOW_CONCRETE.defaultBlockState(), Blocks.GOLD_BLOCK.defaultBlockState(), Blocks.YELLOW_TERRACOTTA.defaultBlockState(), Blocks.YELLOW_WOOL.defaultBlockState() },
            { Blocks.BAMBOO_MOSAIC.defaultBlockState(), Blocks.BAMBOO_PLANKS.defaultBlockState(), Blocks.BIRCH_PLANKS.defaultBlockState(), MapDetailHelper.glazedTerracotta(Blocks.YELLOW_GLAZED_TERRACOTTA, Direction.SOUTH) },
            { Blocks.LIME_CONCRETE.defaultBlockState(), Blocks.MELON.defaultBlockState(), Blocks.LIME_WOOL.defaultBlockState(), Blocks.VERDANT_FROGLIGHT.defaultBlockState() },
            { Blocks.MOSS_BLOCK.defaultBlockState(), Blocks.GREEN_WOOL.defaultBlockState(), Blocks.LIME_TERRACOTTA.defaultBlockState(), Blocks.GREEN_TERRACOTTA.defaultBlockState() },
            { Blocks.EMERALD_BLOCK.defaultBlockState(), Blocks.GREEN_CONCRETE.defaultBlockState(), Blocks.DARK_PRISMARINE.defaultBlockState(), Blocks.WARPED_WART_BLOCK.defaultBlockState() },
            // t=20..24: Weathered patina -> verdigris -> ocean teal -> glacier aqua -> sapphire frost
            { Blocks.WEATHERED_COPPER.defaultBlockState(), Blocks.WEATHERED_CUT_COPPER.defaultBlockState(), Blocks.PRISMARINE_BRICKS.defaultBlockState(), Blocks.WARPED_PLANKS.defaultBlockState() },
            { Blocks.OXIDIZED_COPPER.defaultBlockState(), Blocks.OXIDIZED_CUT_COPPER.defaultBlockState(), Blocks.CYAN_TERRACOTTA.defaultBlockState(), Blocks.PRISMARINE.defaultBlockState() },
            { Blocks.CYAN_CONCRETE.defaultBlockState(), Blocks.CYAN_WOOL.defaultBlockState(), Blocks.SCULK.defaultBlockState(), MapDetailHelper.glazedTerracotta(Blocks.CYAN_GLAZED_TERRACOTTA, Direction.WEST) },
            { Blocks.PACKED_ICE.defaultBlockState(), Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState(), Blocks.SEA_LANTERN.defaultBlockState(), Blocks.LIGHT_BLUE_WOOL.defaultBlockState() },
            { Blocks.BLUE_ICE.defaultBlockState(), Blocks.DIAMOND_BLOCK.defaultBlockState(), Blocks.LIGHT_BLUE_TERRACOTTA.defaultBlockState(), MapDetailHelper.glazedTerracotta(Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA, Direction.NORTH) },
            // t=25..30: Lapis cobalt -> indigo dusk -> royal amethyst -> endstone purpur -> orchid magenta -> cherry pearl
            { Blocks.LAPIS_BLOCK.defaultBlockState(), Blocks.BLUE_CONCRETE.defaultBlockState(), Blocks.BLUE_WOOL.defaultBlockState(), MapDetailHelper.glazedTerracotta(Blocks.BLUE_GLAZED_TERRACOTTA, Direction.EAST) },
            { Blocks.BLUE_TERRACOTTA.defaultBlockState(), Blocks.BUDDING_AMETHYST.defaultBlockState(), Blocks.PURPLE_TERRACOTTA.defaultBlockState(), Blocks.COBBLESTONE.defaultBlockState() },
            { Blocks.AMETHYST_BLOCK.defaultBlockState(), Blocks.PURPLE_CONCRETE.defaultBlockState(), Blocks.PURPLE_WOOL.defaultBlockState(), MapDetailHelper.glazedTerracotta(Blocks.PURPLE_GLAZED_TERRACOTTA, Direction.SOUTH) },
            { Blocks.PURPUR_BLOCK.defaultBlockState(), Blocks.PURPUR_PILLAR.defaultBlockState(), Blocks.END_STONE_BRICKS.defaultBlockState(), Blocks.MAGENTA_TERRACOTTA.defaultBlockState() },
            { Blocks.MAGENTA_CONCRETE.defaultBlockState(), Blocks.MAGENTA_WOOL.defaultBlockState(), Blocks.PINK_TERRACOTTA.defaultBlockState(), MapDetailHelper.glazedTerracotta(Blocks.MAGENTA_GLAZED_TERRACOTTA, Direction.WEST) },
            { Blocks.CHERRY_PLANKS.defaultBlockState(), Blocks.PINK_CONCRETE.defaultBlockState(), Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState(), Blocks.PINK_WOOL.defaultBlockState() }
    };

    private static final BlockState[] SKYLIGHT_GLASS_SPECTRUM = {
            Blocks.PURPLE_STAINED_GLASS.defaultBlockState(),
            Blocks.MAGENTA_STAINED_GLASS.defaultBlockState(),
            Blocks.PINK_STAINED_GLASS.defaultBlockState(),
            Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState(),
            Blocks.CYAN_STAINED_GLASS.defaultBlockState(),
            Blocks.LIME_STAINED_GLASS.defaultBlockState(),
            Blocks.YELLOW_STAINED_GLASS.defaultBlockState(),
            Blocks.ORANGE_STAINED_GLASS.defaultBlockState(),
            Blocks.RED_STAINED_GLASS.defaultBlockState()
    };

    private static final BlockState[] CHAOS_POOL = {
            Blocks.RED_CONCRETE.defaultBlockState(),
            Blocks.ORANGE_CONCRETE.defaultBlockState(),
            Blocks.YELLOW_CONCRETE.defaultBlockState(),
            Blocks.LIME_CONCRETE.defaultBlockState(),
            Blocks.CYAN_CONCRETE.defaultBlockState(),
            Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState(),
            Blocks.BLUE_CONCRETE.defaultBlockState(),
            Blocks.PURPLE_CONCRETE.defaultBlockState(),
            Blocks.MAGENTA_CONCRETE.defaultBlockState(),
            Blocks.PINK_CONCRETE.defaultBlockState(),
            Blocks.BLACK_CONCRETE.defaultBlockState(),
            Blocks.WHITE_CONCRETE.defaultBlockState(),
            MapDetailHelper.glazedTerracotta(Blocks.MAGENTA_GLAZED_TERRACOTTA, Direction.NORTH),
            MapDetailHelper.glazedTerracotta(Blocks.CYAN_GLAZED_TERRACOTTA, Direction.EAST),
            MapDetailHelper.glazedTerracotta(Blocks.YELLOW_GLAZED_TERRACOTTA, Direction.SOUTH),
            MapDetailHelper.glazedTerracotta(Blocks.LIME_GLAZED_TERRACOTTA, Direction.WEST),
            MapDetailHelper.glazedTerracotta(Blocks.ORANGE_GLAZED_TERRACOTTA, Direction.NORTH),
            MapDetailHelper.glazedTerracotta(Blocks.PURPLE_GLAZED_TERRACOTTA, Direction.EAST),
            Blocks.PURPUR_BLOCK.defaultBlockState(),
            Blocks.PRISMARINE_BRICKS.defaultBlockState(),
            Blocks.DARK_PRISMARINE.defaultBlockState(),
            Blocks.RED_NETHER_BRICKS.defaultBlockState(),
            Blocks.WARPED_PLANKS.defaultBlockState(),
            Blocks.CRIMSON_PLANKS.defaultBlockState(),
            Blocks.HONEYCOMB_BLOCK.defaultBlockState(),
            Blocks.AMETHYST_BLOCK.defaultBlockState(),
            Blocks.OXIDIZED_COPPER.defaultBlockState(),
            Blocks.COPPER_BLOCK.defaultBlockState(),
            Blocks.RAW_GOLD_BLOCK.defaultBlockState(),
            Blocks.EMERALD_BLOCK.defaultBlockState(),
            Blocks.LAPIS_BLOCK.defaultBlockState(),
            Blocks.DIAMOND_BLOCK.defaultBlockState(),
            Blocks.MOSS_BLOCK.defaultBlockState(),
            Blocks.BOOKSHELF.defaultBlockState(),
            Blocks.SPONGE.defaultBlockState(),
            Blocks.END_STONE_BRICKS.defaultBlockState(),
            Blocks.GILDED_BLACKSTONE.defaultBlockState(),
            Blocks.BAMBOO_MOSAIC.defaultBlockState(),
            Blocks.MELON.defaultBlockState(),
            Blocks.PUMPKIN.defaultBlockState(),
            Blocks.TARGET.defaultBlockState(),
            Blocks.SHROOMLIGHT.defaultBlockState(),
            Blocks.OCHRE_FROGLIGHT.defaultBlockState(),
            Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState(),
            Blocks.VERDANT_FROGLIGHT.defaultBlockState(),
            Blocks.RED_STAINED_GLASS.defaultBlockState(),
            Blocks.CYAN_STAINED_GLASS.defaultBlockState(),
            Blocks.MAGENTA_STAINED_GLASS.defaultBlockState(),
            Blocks.YELLOW_TERRACOTTA.defaultBlockState(),
            Blocks.BLUE_TERRACOTTA.defaultBlockState()
    };

    private ColorHourglassMap() {
    }

    public static MapBlueprint build() {
        MapBlueprint bp = new MapBlueprint(ArenaMapType.HOURGLASS.getId(), ArenaMapType.HOURGLASS.getDisplayName());

        BlockState seaLantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState quartz = Blocks.QUARTZ_BLOCK.defaultBlockState();
        BlockState commandBlock = Blocks.COMMAND_BLOCK.defaultBlockState();
        BlockState blackstone = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState whiteGlass = Blocks.WHITE_STAINED_GLASS.defaultBlockState();

        // =========================================================================
        // 1. LOWER CHAOTIC FOUNDATION (Y=97..100) + STRICT 1:1 UPRIGHT PYRAMID (Y=101..130)
        // =========================================================================
        for (int y = 96; y <= 100; y++) {
            int radius = (y == 100) ? 34 : (y >= 98 ? 36 : 34);
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    bp.set(x, y, z, pickChaos(x, y, z));
                }
            }
        }
        MapDetailHelper.addHangingUndersideSpires(bp, 32, 96, 95,
                Blocks.AMETHYST_BLOCK.defaultBlockState(),
                Blocks.GILDED_BLACKSTONE.defaultBlockState(),
                Blocks.SHROOMLIGHT.defaultBlockState());

        // Strict 1:1 single square ring per Y-level on the lower upright pyramid:
        // y=101 (r=33) ascending 1 block inward per Y-level -> y=130 (r=4)
        for (int y = 101; y <= 130; y++) {
            int r = 134 - y; // 33 down to 4
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) == r) {
                        bp.set(x, y, z, pickChaos(x, y, z));
                    }
                }
            }
        }

        // Internal chaotic perforated fighting platforms & connecting chaos cross-bridges
        buildChaosInteriorPlatform(bp, 106, 26, 2);
        buildChaosInteriorPlatform(bp, 112, 20, 1);
        buildChaosInteriorPlatform(bp, 118, 14, 2);
        buildChaosInteriorPlatform(bp, 124, 8, 1);

        // Internal chaotic support columns, asymmetric cuboids & spiral climbable stairs inside lower chamber
        for (int dy = 101; dy <= 129; dy++) {
            for (int[] col : new int[][]{{10, 10}, {-10, 10}, {10, -10}, {-10, -10}}) {
                int r = 134 - dy;
                if (r > 12) {
                    bp.set(col[0], dy, col[1], pickChaos(col[0], dy, col[1]));
                    bp.set(col[0] + 1, dy, col[1], pickChaos(col[0] + 1, dy, col[1]));
                }
            }
            // Internal chaotic spiral staircase leading from Y=101 up to Waist Y=130
            double angle = dy * 0.36;
            int sx = (int) Math.round((5.0 + ((130 - dy) * 0.45)) * Math.cos(angle));
            int sz = (int) Math.round((5.0 + ((130 - dy) * 0.45)) * Math.sin(angle));
            bp.fillBox(sx - 1, dy, sz - 1, sx + 1, dy, sz + 1, pickChaos(sx, dy, sz));
        }

        // Scattered 3x3x3 floating chaos cubes inside the lower chaotic chamber
        int[][] chaosCubes = {
                {14, 102, 14}, {-14, 103, 12}, {15, 104, -15}, {-13, 102, -13},
                {8, 108, -8}, {-8, 108, 9}, {9, 114, 8}, {-7, 114, -9},
                {18, 103, 0}, {-18, 103, 0}, {0, 103, 18}, {0, 103, -18},
                {6, 120, -5}, {-5, 120, 6}
        };
        for (int[] c : chaosCubes) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = 0; dy <= 2; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        bp.set(c[0] + dx, c[1] + dy, c[2] + dz, pickChaos(c[0] + dx, c[1] + dy, c[2] + dz));
                    }
                }
            }
        }

        // =========================================================================
        // 2. PINCH WAIST WITH 2x2 DECORATIVE COMMAND BLOCK CORE (Y=131..133)
        // =========================================================================
        for (int y = WAIST_Y; y <= WAIST_Y + 2; y++) {
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) {
                    int cheb = Math.max(Math.abs(x), Math.abs(z));
                    if (cheb == 4) {
                        boolean corner = (Math.abs(x) >= 3 && Math.abs(z) >= 3);
                        bp.set(x, y, z, corner ? blackstone : (y == WAIST_Y + 1 ? seaLantern : whiteGlass));
                    } else if (cheb == 3 && (Math.abs(x) == 3 && Math.abs(z) == 3)) {
                        bp.set(x, y, z, blackstone);
                    }
                }
            }
        }
        // Requested 2x2 non-functional Command Block decoration at waist center (-1..0, 131..132, -1..0)
        bp.fillBox(-1, WAIST_Y, -1, 0, WAIST_Y + 1, 0, commandBlock);
        bp.fillBox(-1, WAIST_Y + 2, -1, 0, WAIST_Y + 2, 0, seaLantern);
        bp.fillBox(-1, WAIST_Y - 1, -1, 0, WAIST_Y - 1, 0, blackstone);

        // =========================================================================
        // 3. UPPER INVERTED PYRAMID — STRICT 1:1 GRADIENT & MULTI-CATEGORY PALETTE (Y=134..164)
        //    Only ONE square ring (cheb == 3 + t) exists at each Y-level!
        // =========================================================================
        for (int t = 0; t < UPPER_TIER_COUNT; t++) {
            int y = UPPER_START_Y + t;
            int r = 3 + t; // 3 up to 33 -> exact 1:1 gradient!
            BlockState[] palette = UPPER_TIER_PALETTES[t];

            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) == r) {
                        bp.set(x, y, z, MapDetailHelper.pickNoise(x, y, z, palette));
                    }
                }
            }
        }

        // Interior floating fighting terraces & axial cross-bridges inside upper bowl
        // Built at specific Y levels well inside the slope wall (keeping off-axis bowl slopes clean 1:1!)
        buildUpperCrossDeck(bp, 143, 11, UPPER_TIER_PALETTES[143 - UPPER_START_Y], seaLantern);
        buildUpperCrossDeck(bp, 151, 19, UPPER_TIER_PALETTES[151 - UPPER_START_Y], seaLantern);
        buildUpperCrossDeck(bp, 159, 27, UPPER_TIER_PALETTES[159 - UPPER_START_Y], seaLantern);

        // =========================================================================
        // 4. SEALED RAINBOW SKYLIGHT DOME AT TOP OF INVERTED PYRAMID (Y=165..167)
        // =========================================================================
        for (int x = -35; x <= 35; x++) {
            for (int z = -35; z <= 35; z++) {
                int cheb = Math.max(Math.abs(x), Math.abs(z));
                if (cheb >= 33) {
                    bp.set(x, 165, z, MapDetailHelper.pickNoise(x, 165, z, UPPER_TIER_PALETTES[UPPER_TIER_COUNT - 1]));
                }
                // 100% SEALED Y=166 stained-glass skylight roof across [-34..34] so upward escape needs breaking!
                if (cheb <= 34) {
                    boolean frameRib = (Math.abs(x) == 0 || Math.abs(z) == 0 || Math.abs(x) == Math.abs(z));
                    int glassIdx = Math.floorMod(cheb / 3, SKYLIGHT_GLASS_SPECTRUM.length);
                    bp.set(x, 166, z, frameRib && cheb % 4 == 0
                            ? seaLantern
                            : (frameRib ? quartz : SKYLIGHT_GLASS_SPECTRUM[glassIdx]));
                }
            }
        }
        // Decorative upper structural crown ribs on Y=167
        for (int t = -34; t <= 34; t++) {
            bp.set(t, 167, 0, (Math.abs(t) % 6 == 0) ? seaLantern : quartz);
            bp.set(0, 167, t, (Math.abs(t) % 6 == 0) ? seaLantern : quartz);
        }

        // =========================================================================
        // 5. 4 EXTERNAL DIAGONAL BUTTRESS STAIR-RIBS (Lower Base Y=101 <-> Upper Rim Y=165)
        // =========================================================================
        for (int[] s : new int[][]{{1, 1}, {-1, 1}, {1, -1}, {-1, -1}}) {
            for (int y = 101; y <= 165; y++) {
                int dist = (y <= WAIST_Y)
                        ? (136 - y)
                        : (y - WAIST_Y + 4);
                int cx = s[0] * dist;
                int cz = s[1] * dist;
                BlockState ribMat = y >= UPPER_START_Y
                        ? UPPER_TIER_PALETTES[Math.min(UPPER_TIER_COUNT - 1, y - UPPER_START_Y)][0]
                        : seaLantern;
                bp.fillBox(cx - 1, y, cz - 1, cx + 1, y, cz + 1, ribMat);
                bp.set(cx, y - 1, cz, quartz);
            }
        }

        // =========================================================================
        // 6. SAFE SPAWNS STRICTLY ON TOPMOST INTERIOR BRIDGE & HUB DECK (16 spawns @ Y=160)
        // =========================================================================
        int[][] spawns = {
                {24, 160, 0}, {-24, 160, 0}, {0, 160, 24}, {0, 160, -24},
                {17, 160, 0}, {-17, 160, 0}, {0, 160, 17}, {0, 160, -17},
                {11, 160, 0}, {-11, 160, 0}, {0, 160, 11}, {0, 160, -11},
                {6, 160, 6}, {-6, 160, 6}, {6, 160, -6}, {-6, 160, -6}
        };
        for (int[] sp : spawns) {
            bp.clearBox(sp[0] - 1, sp[1], sp[2] - 1, sp[0] + 1, sp[1] + 2, sp[2] + 1);
            bp.addSafeSpawn(sp[0], sp[1], sp[2], seaLantern);
        }

        return bp;
    }

    private static void buildChaosInteriorPlatform(MapBlueprint bp, int y, int maxR, int holeMod) {
        for (int x = -maxR; x <= maxR; x++) {
            for (int z = -maxR; z <= maxR; z++) {
                int cheb = Math.max(Math.abs(x), Math.abs(z));
                // Keep outer gap clear so 1:1 pyramid wall stays crisp, plus axial walkways + central arena
                boolean axial = (Math.abs(x) <= 2 || Math.abs(z) <= 2);
                boolean coreRing = (cheb >= 4 && cheb <= Math.max(6, maxR / 2));
                if ((axial || coreRing) && cheb <= maxR) {
                    if (cheb > 4 && Math.floorMod(x * 7 + z * 13, 11) < holeMod) {
                        continue;
                    }
                    bp.set(x, y, z, pickChaos(x, y, z));
                }
            }
        }
    }

    private static void buildUpperCrossDeck(MapBlueprint bp, int y, int span, BlockState[] tierPalette, BlockState glow) {
        // Axial 5-wide cross bridges + central floating fighting square at y
        bp.fillBox(-span, y, -2, span, y, 2, tierPalette[0]);
        bp.fillBox(-2, y, -span, 2, y, span, tierPalette[0]);
        int hub = Math.max(4, span / 3);
        for (int x = -hub; x <= hub; x++) {
            for (int z = -hub; z <= hub; z++) {
                boolean rim = (Math.abs(x) == hub || Math.abs(z) == hub);
                bp.set(x, y, z, rim ? glow : MapDetailHelper.pickNoise(x, y, z, tierPalette));
            }
        }
        // Subtle glow beacons along bridge midpoints
        int mid = Math.max(4, (span * 2) / 3);
        bp.set(mid, y, 0, glow);
        bp.set(-mid, y, 0, glow);
        bp.set(0, y, mid, glow);
        bp.set(0, y, -mid, glow);
    }

    private static BlockState pickChaos(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        h = h ^ (h >>> 16);
        int idx = Math.floorMod(h, CHAOS_POOL.length);
        return CHAOS_POOL[idx];
    }
}
