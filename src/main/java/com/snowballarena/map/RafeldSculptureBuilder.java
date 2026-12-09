package com.snowballarena.map;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Builds the romantic calligraphic 3D "Rafeld" sky monument floating east of the Lobby
 * Observatory. Faces West (-X) so players standing on the East Viewing Deck (facing +X)
 * read "Rafeld" cleanly left-to-right (-Z to +Z) across the sky horizon.
 */
public final class RafeldSculptureBuilder {

    /**
     * Monotype Corsiva (Italic, 54px) rasterized bitmap of "Rafeld" (138 x 51).
     * '#' represents calligraphic ink pixels; '.' is empty sky.
     */
    private static final String[] GLYPH_MASK = {
        "...........................................................................######..........................#######.................######.",
        "........................................................................##########.......................#########...............#########",
        ".......................................................................##########.......................##########..............#########.",
        "......................................................................###########......................##########..............##########.",
        ".....................................................................###..............................###.....................###.........",
        "....................................................................###..............................####....................###..........",
        ".............###########...........................................####..............................###....................####..........",
        "..........#################........................................###..............................####....................###...........",
        "........#####.........######......................................####..............................###.....................###...........",
        "......####..............#####.....................................###...............................###....................####...........",
        ".....###......###.......#####....................................####..............................####....................####...........",
        "....###....######........#####...................................####..............................####....................###............",
        "...###......#####........#####...................................####..............................###....................####............",
        "..###.......#####........#####..................................####..............................####....................####............",
        "..##........####.........####...................................####..............................####....................####............",
        ".##.........####........#####...............########............####...............######.........####...............########.............",
        ".##.........####........####..............##########...........#####.............#########........###..............##########.............",
        ".#..........####.......#####............############.....#################......###...####.......####............############.............",
        "##.........####.......#####............###.....####......#################.....###....####.......####...........###......####.............",
        "##.........####....######.............##.......####............####...........###.....####.......####..........###.......###..............",
        "##.........#############.............##........####............####..........####.....####.......####..........##.......####..............",
        "##.........##########...............###........###............####...........###......###.......####..........###.......####..............",
        "###.......####..####................##........####............####..........####.....###........####.........###........####..............",
        "###.......####..####...............###........####............####..........###.....###.........####.........###........###...............",
        ".###......####...####.............###.........###.............####.........####....##...........####........###........####...............",
        ".####.....####...####.............###........####............####..........####..###...........####.........###........####...............",
        "..####...####....####............####........####............####..........######..............####........###.........####...............",
        "...##....####.....####...........###.........####............####.........#####................####........###........####................",
        ".........####.....####...........###........####.............####.........####.................####.......####........####................",
        "........#####.....####..........####........####............####..........####................####........####.......#####................",
        "........####.......####.........####.......#####............####..........####........###.....####.....##.####......######................",
        "........####.......####.........#####.....######...###......####..........####.......###......####....##..####.....#######...##...........",
        ".......#####.......####.........######..###.####.####.......####..........#####...#####.......####...##...#####..####.####.###............",
        "......######........####........##########..########.......####...........############........####.###....##########..#######.............",
        "...########.........####.........########..#######.........####...........##########..........#######.....#########..#######..............",
        "..#########..........####........######....######..........####............#######............#####........######....#####................",
        "..##############.....####.........###.......##.............####.............####..............###...........###......###..................",
        "...........###........####................................####............................................................................",
        "......................####................................####............................................................................",
        ".......................####.........###...................###.............................................................................",
        "........................####........###...................###.............................................................................",
        ".........................####......####..................####.............................................................................",
        "..........................#####...####...................###..............................................................................",
        "............................#########....................##...............................................................................",
        "..............................#####.....................###...............................................................................",
        ".......................................................###................................................................................",
        ".....................................................####.................................................................................",
        "............................................############..................................................................................",
        "............................................###########...................................................................................",
        "............................................#########.....................................................................................",
        "..............................................####........................................................................................"
    };

    private static final int WIDTH = GLYPH_MASK[0].length();
    private static final int HEIGHT = GLYPH_MASK.length;

    // 7-stop romantic purple/lavender/plum gradient palettes (ordered deep royal indigo-violet -> pastel orchid lilac)
    private static final BlockState[][] GRADIENT_STOPS = {
        { Blocks.PURPLE_CONCRETE.defaultBlockState(), Blocks.CRYING_OBSIDIAN.defaultBlockState(), Blocks.PURPLE_TERRACOTTA.defaultBlockState() },
        { Blocks.PURPLE_CONCRETE.defaultBlockState(), Blocks.PURPLE_GLAZED_TERRACOTTA.defaultBlockState(), Blocks.AMETHYST_BLOCK.defaultBlockState() },
        { Blocks.AMETHYST_BLOCK.defaultBlockState(), Blocks.PURPLE_WOOL.defaultBlockState(), Blocks.PURPLE_CONCRETE.defaultBlockState() },
        { Blocks.AMETHYST_BLOCK.defaultBlockState(), Blocks.MAGENTA_TERRACOTTA.defaultBlockState(), Blocks.PURPUR_BLOCK.defaultBlockState() },
        { Blocks.PURPUR_BLOCK.defaultBlockState(), Blocks.MAGENTA_CONCRETE.defaultBlockState(), Blocks.MAGENTA_GLAZED_TERRACOTTA.defaultBlockState() },
        { Blocks.MAGENTA_WOOL.defaultBlockState(), Blocks.PURPUR_PILLAR.defaultBlockState(), Blocks.PINK_TERRACOTTA.defaultBlockState() },
        { Blocks.CHERRY_PLANKS.defaultBlockState(), Blocks.PINK_CONCRETE.defaultBlockState(), Blocks.PINK_WOOL.defaultBlockState() }
    };

    private static final BlockState[] HIGHLIGHT_STOPS = {
        Blocks.AMETHYST_BLOCK.defaultBlockState(),
        Blocks.PURPUR_BLOCK.defaultBlockState(),
        Blocks.MAGENTA_WOOL.defaultBlockState(),
        Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState(),
        Blocks.PINK_CONCRETE.defaultBlockState()
    };

    private RafeldSculptureBuilder() {
    }

    /**
     * Places the sculpted volumetric "Rafeld" monument centered along Z at {@code centerZ},
     * spanning upward to {@code topY}, at horizontal sky depth {@code frontX}.
     */
    public static void build(MapBlueprint bp, int frontX, int topY, int centerZ) {
        int startZ = centerZ - WIDTH / 2;

        // Pass 1: Recessed royal shadow relief shifted (+1 row down, +1 col right, deeper in +X)
        // Gives calligraphic strokes dramatic depth and crisp contrast against the bright sky.
        BlockState shadowDeep = Blocks.OBSIDIAN.defaultBlockState();
        BlockState shadowCrying = Blocks.CRYING_OBSIDIAN.defaultBlockState();
        BlockState shadowDarkPurple = Blocks.BLACK_GLAZED_TERRACOTTA.defaultBlockState();
        for (int row = 0; row < HEIGHT; row++) {
            for (int col = 0; col < WIDTH; col++) {
                if (!isInk(row, col)) {
                    continue;
                }
                int sy = topY - (row + 1);
                int sz = startZ + (col + 1);
                BlockState sBlock = ((row + col) % 4 == 0) ? shadowCrying : ((row + col) % 7 == 0 ? shadowDarkPurple : shadowDeep);
                bp.setIfEmpty(frontX + 2, sy, sz, sBlock);
                bp.setIfEmpty(frontX + 3, sy, sz, shadowDeep);
            }
        }

        // Pass 2: Main sculptural 3D calligraphic body with diagonal/vertical purple gradient + luminous front bevels
        for (int row = 0; row < HEIGHT; row++) {
            for (int col = 0; col < WIDTH; col++) {
                if (!isInk(row, col)) {
                    continue;
                }
                int y = topY - row;
                int z = startZ + col;

                // Smooth romantic purple gradient from deep royal violet (bottom-left) to glowing lilac-orchid (top-right)
                double hNorm = col / (double) (WIDTH - 1);
                double vNorm = 1.0 - (row / (double) (HEIGHT - 1));
                double t = Math.max(0.0, Math.min(1.0, 0.64 * hNorm + 0.36 * vNorm));

                int stopIdx = Math.min(GRADIENT_STOPS.length - 1, (int) Math.floor(t * GRADIENT_STOPS.length));
                BlockState bodyBlock = MapDetailHelper.pickNoise(frontX, y, z, GRADIENT_STOPS[stopIdx]);

                // 3-block deep main calligraphic body
                bp.set(frontX, y, z, bodyBlock);
                bp.set(frontX + 1, y, z, bodyBlock);
                bp.set(frontX + 2, y, z, (stopIdx <= 1) ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : Blocks.PURPLE_CONCRETE.defaultBlockState());

                // Sculpted calligraphic nib relief on viewer-facing plane (frontX - 1)
                boolean interior = isInk(row - 1, col) && isInk(row + 1, col) && isInk(row, col - 1) && isInk(row, col + 1);
                boolean upperCrest = !isInk(row - 1, col) && isInk(row + 1, col);
                if (interior) {
                    int hiIdx = Math.min(HIGHLIGHT_STOPS.length - 1, (int) Math.floor(t * HIGHLIGHT_STOPS.length));
                    BlockState crest = ((row + col * 3) % 9 == 0)
                            ? Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState()
                            : HIGHLIGHT_STOPS[hiIdx];
                    bp.set(frontX - 1, y, z, crest);
                } else if (upperCrest && ((col & 3) == 0)) {
                    // Subtle pearlescent rim sparkle along upper curves so edges shimmer at distance
                    bp.set(frontX - 1, y, z, Blocks.AMETHYST_BLOCK.defaultBlockState());
                }

                // Soft glowing amethyst aura Halo around outer strokes (behind the face so silhouette stays razor-sharp)
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dy == 0 && dz == 0) continue;
                        if (!isInk(row + dy, col + dz)) {
                            bp.setIfEmpty(frontX + 2, y + dy, z + dz, Blocks.PURPLE_STAINED_GLASS.defaultBlockState());
                        }
                    }
                }
            }
        }

        // Pass 3: Sweeping calligraphic underline flourish beneath "Rafeld"
        // Curves gracefully below the R swash and f descender, rising in a romantic crest toward the right
        int flourishStartZ = startZ + 8;
        int flourishEndZ = startZ + WIDTH - 2;
        for (int z = flourishStartZ; z <= flourishEndZ; z++) {
            double u = (z - flourishStartZ) / (double) Math.max(1, flourishEndZ - flourishStartZ);
            // Double-wave calligraphic swoosh
            double curveY = (topY - HEIGHT - 3) - 3.2 * Math.sin(u * Math.PI * 1.15) + 4.0 * Math.pow(u, 2.2);
            int fy = (int) Math.round(curveY);
            int halfThickness = (u > 0.15 && u < 0.72) ? 1 : 0;

            int hiIdx = Math.min(GRADIENT_STOPS.length - 1, (int) Math.floor(u * GRADIENT_STOPS.length));
            BlockState ribbonBlock = (u > 0.85 || Math.abs(u - 0.5) < 0.06)
                    ? Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState()
                    : GRADIENT_STOPS[hiIdx][0];

            for (int dy = -halfThickness; dy <= halfThickness; dy++) {
                bp.setIfEmpty(frontX - 1, fy + dy, z, Blocks.AMETHYST_BLOCK.defaultBlockState());
                bp.set(frontX, fy + dy, z, ribbonBlock);
                bp.set(frontX + 1, fy + dy, z, Blocks.PURPLE_CONCRETE.defaultBlockState());
                bp.setIfEmpty(frontX + 2, fy + dy - 1, z + 1, Blocks.OBSIDIAN.defaultBlockState());
            }
        }

        // Pass 4: Romantic floating constellation stars framing the calligraphy
        placeSparkleStar(bp, frontX, topY + 6, startZ + 6, 3);
        placeSparkleStar(bp, frontX - 2, topY + 7, centerZ + 12, 4);
        placeSparkleStar(bp, frontX, topY - 4, startZ + WIDTH + 5, 3);
        placeSparkleStar(bp, frontX - 1, topY - HEIGHT - 4, startZ + 12, 3);
        placeSparkleStar(bp, frontX - 2, topY - HEIGHT / 2, startZ - 6, 2);
        placeSparkleStar(bp, frontX + 1, topY - 10, startZ + 44, 2);
    }

    private static boolean isInk(int row, int col) {
        if (row < 0 || row >= HEIGHT || col < 0 || col >= WIDTH) {
            return false;
        }
        return GLYPH_MASK[row].charAt(col) == '#';
    }

    private static void placeSparkleStar(MapBlueprint bp, int x, int cy, int cz, int radius) {
        BlockState core = Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
        BlockState arm = Blocks.AMETHYST_BLOCK.defaultBlockState();
        BlockState mist = Blocks.MAGENTA_STAINED_GLASS.defaultBlockState();

        bp.set(x, cy, cz, core);
        bp.set(x - 1, cy, cz, core);
        for (int r = 1; r <= radius; r++) {
            BlockState b = (r == 1) ? arm : mist;
            bp.setIfEmpty(x, cy + r, cz, b);
            bp.setIfEmpty(x, cy - r, cz, b);
            bp.setIfEmpty(x, cy, cz + r, b);
            bp.setIfEmpty(x, cy, cz - r, b);
        }
        bp.setIfEmpty(x, cy + 1, cz + 1, arm);
        bp.setIfEmpty(x, cy + 1, cz - 1, arm);
        bp.setIfEmpty(x, cy - 1, cz + 1, arm);
        bp.setIfEmpty(x, cy - 1, cz - 1, arm);
    }
}
