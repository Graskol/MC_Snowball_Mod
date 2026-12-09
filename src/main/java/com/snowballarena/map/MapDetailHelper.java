package com.snowballarena.map;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.GlazedTerracottaBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Shared architectural detailing helpers for textured palettes, oriented trim blocks,
 * sculpted floating-island undersides, and 3-4 layer thick fortified sky-bridges.
 * Never places FallingBlock or LiquidBlock instances.
 */
public final class MapDetailHelper {
    private MapDetailHelper() {
    }

    public static BlockState pickNoise(int x, int y, int z, BlockState... palette) {
        if (palette == null || palette.length == 0) {
            return Blocks.STONE.defaultBlockState();
        }
        int cx = Math.floorDiv(x, 2);
        int cz = Math.floorDiv(z, 2);
        int h = cx * 73856093 ^ y * 19349663 ^ cz * 83492791 ^ (x * 13 + z * 29);
        int idx = Math.floorMod(h, palette.length);
        return palette[idx];
    }

    public static BlockState stair(Block block, Direction facing, Half half) {
        return block.defaultBlockState()
                .setValue(StairBlock.FACING, facing)
                .setValue(StairBlock.HALF, half);
    }

    public static BlockState slab(Block block, SlabType type) {
        return block.defaultBlockState().setValue(SlabBlock.TYPE, type);
    }

    public static BlockState hangingLantern(boolean soul) {
        Block block = soul ? Blocks.SOUL_LANTERN : Blocks.LANTERN;
        return block.defaultBlockState().setValue(LanternBlock.HANGING, Boolean.TRUE);
    }

    public static BlockState standingLantern(boolean soul) {
        Block block = soul ? Blocks.SOUL_LANTERN : Blocks.LANTERN;
        return block.defaultBlockState().setValue(LanternBlock.HANGING, Boolean.FALSE);
    }

    public static BlockState litCampfire(Direction facing) {
        return Blocks.CAMPFIRE.defaultBlockState()
                .setValue(CampfireBlock.LIT, Boolean.TRUE)
                .setValue(CampfireBlock.FACING, facing);
    }

    public static BlockState persistentLeaves(Block block) {
        return block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, Boolean.TRUE);
    }

    public static BlockState axisPillar(Block block, Direction.Axis axis) {
        return block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    public static BlockState chain(Direction.Axis axis) {
        return Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, axis);
    }

    public static BlockState trapdoor(Block block, Direction facing, Half half, boolean open) {
        return block.defaultBlockState()
                .setValue(TrapDoorBlock.FACING, facing)
                .setValue(TrapDoorBlock.HALF, half)
                .setValue(TrapDoorBlock.OPEN, open);
    }

    public static BlockState fence(Block block, boolean north, boolean south, boolean east, boolean west) {
        return block.defaultBlockState()
                .setValue(FenceBlock.NORTH, north)
                .setValue(FenceBlock.SOUTH, south)
                .setValue(FenceBlock.EAST, east)
                .setValue(FenceBlock.WEST, west);
    }

    public static BlockState glazedTerracotta(Block block, Direction facing) {
        return block.defaultBlockState().setValue(GlazedTerracottaBlock.FACING, facing);
    }

    /**
     * Fortified 5-wide, 3-to-4-layer thick arched X-axis sky-bridge with textured deck,
     * stepped masonry arch underside, side parapets/balusters, and optional clear jump gap.
     */
    public static void buildFortifiedBridgeX(MapBlueprint bp, int x1, int x2, int z, int y,
                                             BlockState deck, BlockState trim, BlockState core,
                                             BlockState underArch, BlockState parapetPost, BlockState light,
                                             int gapHalfWidth) {
        int minX = Math.min(x1, x2);
        int maxX = Math.max(x1, x2);
        double mid = (minX + maxX) * 0.5;
        double halfSpan = Math.max(1.0, (maxX - minX) * 0.5);

        for (int x = minX; x <= maxX; x++) {
            double distMid = Math.abs(x - mid);
            if (gapHalfWidth > 0 && distMid < gapHalfWidth) {
                continue;
            }
            boolean pierHead = gapHalfWidth > 0 && Math.abs(distMid - gapHalfWidth) <= 1.2;
            double t = (x - mid) / halfSpan;
            int archExtra = pierHead ? 2 : (int) Math.round(2.0 * t * t);

            // Top walkable level & armored edges (z-2 .. z+2)
            bp.set(x, y, z, (Math.abs(x) % 4 == 0) ? light : deck);
            bp.set(x, y, z - 1, trim);
            bp.set(x, y, z + 1, trim);
            bp.set(x, y, z - 2, core);
            bp.set(x, y, z + 2, core);

            // Solid layer y-1 across full 5-block width + thick keel y-2 across inner 3 blocks
            bp.fillBox(x, y - 1, z - 2, x, y - 1, z + 2, core);
            bp.fillBox(x, y - 2, z - 1, x, y - 2, z + 1, underArch);

            // Deep arched under-ribs at ends / jump pier-heads
            for (int d = 1; d <= archExtra; d++) {
                bp.set(x, y - 2 - d, z, underArch);
                if (d == 1 || pierHead) {
                    bp.set(x, y - 2 - d, z - 1, core);
                    bp.set(x, y - 2 - d, z + 1, core);
                }
            }

            // Battlement curb & glowing post accents along z ± 2
            if (Math.abs(x) % 4 == 0 || x == minX || x == maxX) {
                bp.set(x, y + 1, z - 2, parapetPost);
                bp.set(x, y + 1, z + 2, parapetPost);
                if (Math.abs(x) % 8 == 0) {
                    bp.set(x, y + 2, z - 2, standingLantern(false));
                    bp.set(x, y + 2, z + 2, standingLantern(false));
                }
            } else if (Math.abs(x) % 2 == 0) {
                bp.set(x, y + 1, z - 2, core);
                bp.set(x, y + 1, z + 2, core);
            }
        }
    }

    /**
     * Fortified 5-wide, 3-to-4-layer thick arched Z-axis sky-bridge.
     */
    public static void buildFortifiedBridgeZ(MapBlueprint bp, int z1, int z2, int x, int y,
                                             BlockState deck, BlockState trim, BlockState core,
                                             BlockState underArch, BlockState parapetPost, BlockState light,
                                             int gapHalfWidth) {
        int minZ = Math.min(z1, z2);
        int maxZ = Math.max(z1, z2);
        double mid = (minZ + maxZ) * 0.5;
        double halfSpan = Math.max(1.0, (maxZ - minZ) * 0.5);

        for (int z = minZ; z <= maxZ; z++) {
            double distMid = Math.abs(z - mid);
            if (gapHalfWidth > 0 && distMid < gapHalfWidth) {
                continue;
            }
            boolean pierHead = gapHalfWidth > 0 && Math.abs(distMid - gapHalfWidth) <= 1.2;
            double t = (z - mid) / halfSpan;
            int archExtra = pierHead ? 2 : (int) Math.round(2.0 * t * t);

            bp.set(x, y, z, (Math.abs(z) % 4 == 0) ? light : deck);
            bp.set(x - 1, y, z, trim);
            bp.set(x + 1, y, z, trim);
            bp.set(x - 2, y, z, core);
            bp.set(x + 2, y, z, core);

            bp.fillBox(x - 2, y - 1, z, x + 2, y - 1, z, core);
            bp.fillBox(x - 1, y - 2, z, x + 1, y - 2, z, underArch);

            for (int d = 1; d <= archExtra; d++) {
                bp.set(x, y - 2 - d, z, underArch);
                if (d == 1 || pierHead) {
                    bp.set(x - 1, y - 2 - d, z, core);
                    bp.set(x + 1, y - 2 - d, z, core);
                }
            }

            if (Math.abs(z) % 4 == 0 || z == minZ || z == maxZ) {
                bp.set(x - 2, y + 1, z, parapetPost);
                bp.set(x + 2, y + 1, z, parapetPost);
                if (Math.abs(z) % 8 == 0) {
                    bp.set(x - 2, y + 2, z, standingLantern(false));
                    bp.set(x + 2, y + 2, z, standingLantern(false));
                }
            } else if (Math.abs(z) % 2 == 0) {
                bp.set(x - 2, y + 1, z, core);
                bp.set(x + 2, y + 1, z, core);
            }
        }
    }

    /**
     * Fortified arched radial sky-bridge between an inner radius and outer structure (3-4 layers thick).
     */
    public static void buildFortifiedRadialSpan(MapBlueprint bp, double angleRad, double rStart, double rEnd,
                                                int edgeY, double archRise, int halfWidth,
                                                BlockState deck, BlockState trim, BlockState core,
                                                BlockState underArch, BlockState light,
                                                double gapMinR, double gapMaxR) {
        double midR = (rStart + rEnd) * 0.5;
        double halfLen = Math.max(1.0, (rEnd - rStart) * 0.5);
        double cos = Math.cos(angleRad);
        double sin = Math.sin(angleRad);
        double px = -sin;
        double pz = cos;

        int steps = (int) Math.ceil((rEnd - rStart) * 2.0);
        for (int s = 0; s <= steps; s++) {
            double r = rStart + (rEnd - rStart) * (s / (double) Math.max(1, steps));
            if (gapMaxR > gapMinR && r >= gapMinR && r <= gapMaxR) {
                continue;
            }
            double norm = (r - midR) / halfLen;
            int y = edgeY + (int) Math.round(archRise * (1.0 - norm * norm));
            int keelExtra = Math.abs(norm) > 0.65 ? 1 : 0;

            for (int w = -halfWidth; w <= halfWidth; w++) {
                int bx = (int) Math.round(r * cos + w * px);
                int bz = (int) Math.round(r * sin + w * pz);
                boolean outer = Math.abs(w) == halfWidth;
                boolean innerTrim = Math.abs(w) == halfWidth - 1;
                BlockState topState = outer ? core : (innerTrim ? trim : (s % 6 == 0 ? light : deck));
                bp.set(bx, y, bz, topState);
                bp.set(bx, y - 1, bz, outer ? underArch : core);
                if (!outer) {
                    bp.set(bx, y - 2, bz, underArch);
                    if (keelExtra > 0 && w == 0) {
                        bp.set(bx, y - 3, bz, underArch);
                    }
                }
                if (outer && s % 6 == 0) {
                    bp.set(bx, y + 1, bz, trim);
                }
            }
        }
    }

    /**
     * Fortified 5-wide, 3-layer thick circular arc viaduct around the origin.
     */
    public static void buildFortifiedRingArc(MapBlueprint bp, double radius, double startDeg, double endDeg,
                                             int deckY, BlockState deck, BlockState trim, BlockState core,
                                             BlockState underArch, BlockState light,
                                             double gapStartDeg, double gapEndDeg) {
        double span = endDeg - startDeg;
        int steps = Math.max(8, (int) Math.ceil(span * 1.4));
        for (int s = 0; s <= steps; s++) {
            double deg = startDeg + span * (s / (double) steps);
            if (gapEndDeg > gapStartDeg && deg >= gapStartDeg && deg <= gapEndDeg) {
                continue;
            }
            double rad = Math.toRadians(deg);
            double cos = Math.cos(rad);
            double sin = Math.sin(rad);

            for (int w = -2; w <= 2; w++) {
                double rr = radius + w;
                int bx = (int) Math.round(rr * cos);
                int bz = (int) Math.round(rr * sin);
                boolean outer = Math.abs(w) == 2;
                boolean innerTrim = Math.abs(w) == 1;
                BlockState top = outer ? core : (innerTrim ? trim : (s % 8 == 0 ? light : deck));
                bp.set(bx, deckY, bz, top);
                bp.set(bx, deckY - 1, bz, outer ? underArch : core);
                if (!outer) {
                    bp.set(bx, deckY - 2, bz, underArch);
                }
                if (outer && s % 8 == 0) {
                    bp.set(bx, deckY + 1, bz, trim);
                }
            }
        }
    }

    /**
     * Adds organic hanging stalactite spires beneath a floating sky-island base so the underside
     * reads like a sculpted floating citadel rather than a flat slab.
     */
    public static void addHangingUndersideSpires(MapBlueprint bp, int maxRadius, int baseBottomY, int lowestTipY,
                                                 BlockState primary, BlockState secondary, BlockState tipGlow) {
        for (int x = -maxRadius; x <= maxRadius; x += 4) {
            for (int z = -maxRadius; z <= maxRadius; z += 4) {
                double d = Math.sqrt(x * x + z * z);
                if (d > maxRadius - 2) {
                    continue;
                }
                int hash = Math.abs(x * 37 ^ z * 53);
                if (hash % 3 != 0) {
                    continue;
                }
                int ox = x + (hash % 3) - 1;
                int oz = z + ((hash / 3) % 3) - 1;
                double falloff = Math.max(0.25, 1.0 - d / maxRadius);
                int spireLen = Math.max(2, (int) Math.round((baseBottomY - lowestTipY) * falloff * (0.65 + (hash % 4) * 0.1)));
                int startY = baseBottomY - 1;
                int endY = Math.max(lowestTipY, startY - spireLen);
                // Only anchor under existing base block
                if (!bp.hasBlock(ox, baseBottomY, oz) && !bp.hasBlock(ox, baseBottomY + 1, oz)) {
                    continue;
                }
                for (int y = startY; y >= endY; y--) {
                    bp.set(ox, y, oz, (y == endY && hash % 6 == 0) ? tipGlow : ((y % 2 == 0) ? primary : secondary));
                    if (y > endY + 1) {
                        bp.setIfEmpty(ox + 1, y, oz, secondary);
                        bp.setIfEmpty(ox, y, oz + 1, primary);
                    }
                }
            }
        }
    }
}
