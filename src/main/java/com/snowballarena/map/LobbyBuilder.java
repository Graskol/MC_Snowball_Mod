package com.snowballarena.map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Celestial sky observatory lobby anchored around (0, 100, 250) in snowballarena:arena.
 * Features four distinct sky gates around the central observatory:
 * - North Gate (-Z): Dual-route 10-checkpoint parkour gauntlet (original Hard route + parallel Easy LIME_CONCRETE route).
 * - South Gate (+Z): 5-wide guardrailed BLUE_ICE boat speedway with Boat Chest and 9 distance-milestone pressure plates.
 * - West Gate (-X): Free-Flight Launch Pier with Elytra + Firework Rocket chests and 3 aerial stunt rings.
 * - East Gate (+X): Panoramic Cloud Viewing Terrace facing the huge purple calligraphic 3D "Rafeld" monument.
 */
public final class LobbyBuilder {
    public static final int CENTER_X = 0;
    public static final int FLOOR_Y = 100;
    public static final int CENTER_Z = 250;
    public static final BlockPos SPAWN_POS = new BlockPos(CENTER_X, FLOOR_Y + 1, CENTER_Z);
    public static final BlockPos MINECART_STATION = new BlockPos(24, 116, 274);
    public static final Vec3 MINECART_LAUNCH_DIR = new Vec3(0.48, 0.0, 0.0);

    // Interactive Lobby Chest Positions (kept >= 2 blocks apart so all remain single chests with AIR above)
    public static final BlockPos BOAT_CHEST_POS = new BlockPos(-3, 101, 267);
    public static final BlockPos ELYTRA_CHEST_POS = new BlockPos(-19, 101, 247);
    public static final BlockPos FIREWORK_CHEST_POS = new BlockPos(-19, 101, 253);

    public record Checkpoint(int index, BlockPos pos, float yaw, String label, boolean isFinish) {
    }

    public record BoatMilestone(int index, int meters, int y, int minX, int maxX, int minZ, int maxZ,
                                String label, boolean isFinish) {
        public boolean contains(double px, double py, double pz) {
            return py >= y - 1.5 && py <= y + 4.5
                    && px >= minX - 1.0 && px <= maxX + 2.0
                    && pz >= minZ - 1.0 && pz <= maxZ + 2.0;
        }
    }

    public static final List<Checkpoint> CHECKPOINTS = List.of(
            new Checkpoint(0, new BlockPos(3, 101, 237), 180.0F, "起点 · 经典与斜向跳", false),
            new Checkpoint(1, new BlockPos(-9, 105, 218), 90.0F, "第二关 · 碰头低顶加速", false),
            new Checkpoint(2, new BlockPos(-29, 106, 218), 0.0F, "第三关 · 极细梅花桩", false),
            new Checkpoint(3, new BlockPos(-29, 109, 237), 0.0F, "第四关 · 悬空绕柱云梯", false),
            new Checkpoint(4, new BlockPos(-29, 117, 255), 0.0F, "第五关 · 蜂蜜滑壁与绕柱", false),
            new Checkpoint(5, new BlockPos(-23, 115, 274), -90.0F, "第六关 · 史莱姆高空弹射", false),
            new Checkpoint(6, new BlockPos(-3, 116, 274), -90.0F, "第七关 · 蓝冰碰头极速跳", false),
            new Checkpoint(7, new BlockPos(22, 116, 274), -90.0F, "第八关 · 云端矿车过山车", false),
            new Checkpoint(8, new BlockPos(20, 124, 234), 90.0F, "终章 · 大师冲刺登顶", false),
            new Checkpoint(9, new BlockPos(0, 131, 250), 180.0F, "观星穹顶 · 传奇通关", true)
    );

    public static final List<BoatMilestone> BOAT_MILESTONES = List.of(
            new BoatMilestone(1, 40, 99, 12, 16, 301, 303, "40m · 蛇形大回环急弯", false),
            new BoatMilestone(2, 80, 96, 35, 37, 331, 335, "80m · 东翼俯冲漂移弯", false),
            new BoatMilestone(3, 120, 96, 43, 45, 363, 367, "120m · 天际飞跃跳台前哨", false),
            new BoatMilestone(4, 160, 94, -20, -16, 343, 347, "160m · 虚空凌空飞越着陆", false),
            new BoatMilestone(5, 200, 92, -48, -44, 367, 371, "200m · 西南疾风发卡弯", false),
            new BoatMilestone(6, 240, 92, -67, -63, 355, 357, "240m · 悬崖北向连续切弯", false),
            new BoatMilestone(7, 280, 90, -58, -54, 315, 317, "280m · 之字山地俯冲段", false),
            new BoatMilestone(8, 320, 90, -64, -60, 297, 299, "320m · 绝壁极限甩尾弯", false),
            new BoatMilestone(9, 360, 90, -48, -44, 284, 288, "360m · 传奇终极冲线台", true)
    );

    private static volatile MapBlueprint cachedLobby;

    private LobbyBuilder() {
    }

    public static MapBlueprint build() {
        MapBlueprint cached = cachedLobby;
        if (cached != null) {
            return cached;
        }
        MapBlueprint bp = new MapBlueprint("lobby", "天空玻璃观星大厅");

        BlockState smoothQuartz = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState quartzBlock = Blocks.QUARTZ_BLOCK.defaultBlockState();
        BlockState quartzPillar = Blocks.QUARTZ_PILLAR.defaultBlockState();
        BlockState deepslateTile = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState seaLantern = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState cyanGlass = Blocks.CYAN_STAINED_GLASS.defaultBlockState();
        BlockState lightBlueGlass = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
        BlockState cyanConcrete = Blocks.CYAN_CONCRETE.defaultBlockState();
        BlockState limeConcrete = Blocks.LIME_CONCRETE.defaultBlockState();
        BlockState emeraldBlock = Blocks.EMERALD_BLOCK.defaultBlockState();
        BlockState clearGlass = Blocks.GLASS.defaultBlockState();
        BlockState goldBlock = Blocks.GOLD_BLOCK.defaultBlockState();
        BlockState oakFence = Blocks.OAK_FENCE.defaultBlockState();
        BlockState ironBars = Blocks.IRON_BARS.defaultBlockState();
        BlockState cyanPane = Blocks.CYAN_STAINED_GLASS_PANE.defaultBlockState();
        BlockState endRod = Blocks.END_ROD.defaultBlockState();
        BlockState slimeBlock = Blocks.SLIME_BLOCK.defaultBlockState();
        BlockState honeyBlock = Blocks.HONEY_BLOCK.defaultBlockState();
        BlockState blueIce = Blocks.BLUE_ICE.defaultBlockState();
        BlockState redstoneBlock = Blocks.REDSTONE_BLOCK.defaultBlockState();
        BlockState lightPlate = Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE.defaultBlockState();
        BlockState heavyPlate = Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE.defaultBlockState();
        BlockState lanternStand = MapDetailHelper.standingLantern(false);
        BlockState lanternHang = MapDetailHelper.hangingLantern(false);

        // 1. Celestial Observatory Deck & Underside
        for (int dx = -15; dx <= 15; dx++) {
            for (int dz = -15; dz <= 15; dz++) {
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist <= 15.2) {
                    int x = CENTER_X + dx;
                    int z = CENTER_Z + dz;
                    BlockState floorBlock;
                    if (dist <= 2.3) {
                        floorBlock = dist <= 1.2 ? seaLantern : goldBlock;
                    } else if (Math.abs(dx) == 0 || Math.abs(dz) == 0 || Math.abs(dx) == Math.abs(dz)) {
                        floorBlock = ((int) dist % 3 == 0) ? seaLantern : cyanGlass;
                    } else if (dist >= 13.8) {
                        floorBlock = deepslateTile;
                    } else if ((dx + dz) % 4 == 0) {
                        floorBlock = smoothQuartz;
                    } else {
                        floorBlock = clearGlass;
                    }
                    bp.set(x, FLOOR_Y, z, floorBlock);

                    if (dist <= 12.0 && (Math.abs(dx) <= 1 || Math.abs(dz) <= 1 || dist <= 5.5)) {
                        bp.set(x, FLOOR_Y - 1, z, deepslateTile);
                    }
                    if (dist <= 5.5) {
                        bp.set(x, FLOOR_Y - 2, z, deepslateTile);
                    }
                    if (dist <= 2.5) {
                        bp.set(x, FLOOR_Y - 3, z, seaLantern);
                    }
                }
            }
        }

        // Translucent perimeter balustrade (open cleanly at ALL 4 Gates: North Parkour, South Boat, West Flight, East Viewing)
        for (int deg = 0; deg < 360; deg += 3) {
            double rad = Math.toRadians(deg);
            int x = CENTER_X + (int) Math.round(14.5 * Math.cos(rad));
            int z = CENTER_Z + (int) Math.round(14.5 * Math.sin(rad));
            boolean northGate = (x >= 1 && x <= 5 && z <= 238);
            boolean southGate = (x >= -3 && x <= 3 && z >= 262);
            boolean eastGate = (x >= 12 && z >= 247 && z <= 253);
            boolean westGate = (x <= -12 && z >= 247 && z <= 253);
            if (northGate || southGate || eastGate || westGate) {
                continue;
            }
            bp.set(x, FLOOR_Y + 1, z, lightBlueGlass);
            if (deg % 30 == 0) {
                bp.set(x, FLOOR_Y + 2, z, seaLantern);
                bp.set(x, FLOOR_Y + 3, z, lanternStand);
            }
        }

        // Start Gate Arch over North Parkour Entry (3, 101, 237)
        bp.fillBox(1, 101, 236, 1, 103, 236, quartzPillar);
        bp.fillBox(5, 101, 236, 5, 103, 236, quartzPillar);
        bp.fillBox(1, 104, 236, 5, 104, 236, smoothQuartz);
        bp.set(3, 104, 236, seaLantern);
        bp.set(3, 103, 236, lanternHang);

        // 4 Arched Glass Sky-Ribs & Floating Crystal Core (Y=113..115)
        // S/E/W portals keep Y=101..104 open at center; flanking pillars hold each gate lintel
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : dirs) {
            boolean isNorth = (d[1] == -1);
            for (int r = 14; r >= 2; r--) {
                double t = (14.0 - r) / 12.0;
                int y = FLOOR_Y + 1 + (int) Math.round(12.0 * Math.sin(t * Math.PI * 0.5));
                int x = CENTER_X + d[0] * r;
                int z = CENTER_Z + d[1] * r;
                bp.set(x, y, z, r == 14 ? quartzPillar : cyanGlass);
                if (r == 14) {
                    int startPy = isNorth ? (FLOOR_Y + 1) : (FLOOR_Y + 5);
                    for (int py = startPy; py <= y; py++) {
                        bp.set(x, py, z, quartzPillar);
                    }
                }
            }
        }
        bp.set(CENTER_X, FLOOR_Y + 13, CENTER_Z, seaLantern);
        bp.set(CENTER_X, FLOOR_Y + 14, CENTER_Z, goldBlock);
        bp.set(CENTER_X, FLOOR_Y + 15, CENTER_Z, seaLantern);
        bp.set(CENTER_X + 1, FLOOR_Y + 13, CENTER_Z, cyanGlass);
        bp.set(CENTER_X - 1, FLOOR_Y + 13, CENTER_Z, cyanGlass);
        bp.set(CENTER_X, FLOOR_Y + 13, CENTER_Z + 1, cyanGlass);
        bp.set(CENTER_X, FLOOR_Y + 13, CENTER_Z - 1, cyanGlass);

        // =========================================================================
        // 2. 10-STAGE HIGH-DIFFICULTY VANILLA-SPEED PARKOUR GAUNTLET (#0 .. #9)
        // =========================================================================

        // --- Stage 1: Classic & Diagonal Sprint Jumps (#0 (3,101,237) -> #1 (-9,105,218)) ---
        bp.fillBox(2, 100, 236, 4, 100, 238, smoothQuartz);
        bp.set(3, 100, 237, goldBlock);
        bp.set(3, 101, 237, lightPlate); // CP #0

        bp.set(3, 101, 233, quartzBlock);
        bp.set(1, 102, 229, cyanConcrete);
        bp.set(-1, 103, 226, quartzBlock);
        bp.set(-3, 103, 222, seaLantern);
        bp.set(-5, 104, 219, quartzBlock);

        bp.fillBox(-11, 104, 217, -9, 104, 219, smoothQuartz);
        bp.set(-9, 104, 218, goldBlock);
        bp.set(-9, 105, 218, heavyPlate); // CP #1

        // --- Stage 2: Verified Vanilla-Beatable Headhitter Momentum Tunnel (#1 (-9,105,218) -> #2 (-29,106,218)) ---
        // Takeoff #1 from CP #1 deck: ceiling only above deck -> 2-block open-sky gap (-12,-13) -> 2-long pad (-15..-14)
        bp.fillBox(-11, 107, 218, -10, 107, 218, cyanGlass);
        bp.fillBox(-15, 104, 218, -14, 104, 218, quartzBlock);
        // Headhitter #2: ceiling strictly above runway (-15..-14) -> 3-block open-sky launch (-16..-18) -> 2-long pad (-20..-19)
        bp.fillBox(-15, 107, 218, -14, 107, 218, cyanGlass);
        bp.fillBox(-20, 104, 218, -19, 104, 218, cyanConcrete);
        // Low-ceiling 1-block hop (-21 air) -> 2-long pad (-23..-22), then 2-block open launch (-24,-25) -> (-26) -> CP #2!
        bp.fillBox(-23, 104, 218, -22, 104, 218, quartzBlock);
        bp.fillBox(-23, 107, 218, -19, 107, 218, lightBlueGlass);
        bp.set(-26, 104, 218, deepslateTile);

        bp.fillBox(-30, 105, 217, -28, 105, 219, smoothQuartz);
        bp.set(-29, 105, 218, goldBlock);
        bp.set(-29, 106, 218, heavyPlate); // CP #2

        // --- Stage 3: Precision Thin-Hitbox Plum-Blossom Posts (#2 -> #3 (-29,109,237)) ---
        bp.set(-29, 104, 222, deepslateTile);
        bp.set(-29, 105, 222, oakFence);
        bp.set(-29, 106, 225, ironBars);
        bp.set(-28, 106, 228, cyanPane);
        bp.set(-30, 106, 231, quartzPillar);
        bp.set(-30, 107, 231, endRod);
        bp.set(-29, 106, 234, deepslateTile);
        bp.set(-29, 107, 234, oakFence);

        bp.fillBox(-30, 108, 236, -28, 108, 238, deepslateTile);
        bp.set(-29, 108, 237, goldBlock);
        bp.set(-29, 109, 237, heavyPlate); // CP #3

        // --- Stage 4: Overhang Ladder-Neo Gauntlet (#3 -> #4 (-29,117,255)) ---
        bp.fillBox(-29, 109, 243, -29, 113, 243, quartzPillar);
        bp.set(-29, 113, 242, smoothQuartz);
        for (int y = 109; y <= 112; y++) {
            bp.set(-29, y, 242, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        }
        bp.set(-28, 112, 243, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST));

        bp.fillBox(-29, 111, 247, -29, 115, 247, deepslateTile);
        bp.set(-29, 115, 247, seaLantern);
        for (int y = 111; y <= 115; y++) {
            bp.set(-29, y, 246, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        }
        for (int y = 112; y <= 115; y++) {
            bp.set(-28, y, 247, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST));
        }

        bp.fillBox(-30, 113, 251, -30, 116, 251, quartzPillar);
        bp.set(-30, 116, 251, seaLantern);
        for (int y = 113; y <= 116; y++) {
            bp.set(-30, y, 250, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        }

        bp.fillBox(-30, 116, 254, -28, 116, 256, smoothQuartz);
        bp.set(-29, 116, 255, goldBlock);
        bp.set(-29, 117, 255, heavyPlate); // CP #4

        // --- Stage 5: Honey Wall-Slide & 1-Block Neo Pillar Wraps (#4 -> #5 (-23,115,274)) ---
        bp.set(-29, 116, 258, quartzBlock);
        bp.fillBox(-28, 112, 260, -28, 117, 265, honeyBlock);
        bp.fillBox(-27, 112, 260, -27, 117, 265, goldBlock);
        bp.fillBox(-30, 111, 266, -28, 111, 268, smoothQuartz);

        bp.set(-29, 112, 271, cyanConcrete);
        bp.fillBox(-30, 113, 274, -29, 113, 274, smoothQuartz);

        bp.fillBox(-28, 113, 274, -28, 116, 274, quartzPillar);
        bp.fillBox(-27, 113, 274, -26, 113, 274, smoothQuartz);

        bp.fillBox(-25, 114, 274, -25, 117, 274, quartzPillar);
        bp.fillBox(-24, 114, 273, -22, 114, 275, smoothQuartz);
        bp.set(-23, 114, 274, goldBlock);
        bp.set(-23, 115, 274, heavyPlate); // CP #5

        // --- Stage 6: Precision Slime Rebound & Ladder Catch (#5 -> #6 (-3,116,274)) ---
        bp.fillBox(-20, 108, 273, -18, 108, 275, slimeBlock);
        bp.fillBox(-20, 107, 273, -18, 107, 275, limeConcrete);
        bp.fillBox(-16, 111, 274, -15, 111, 274, smoothQuartz);
        bp.set(-13, 112, 274, quartzBlock);
        bp.set(-11, 113, 274, cyanConcrete);

        bp.fillBox(-9, 105, 273, -7, 105, 275, slimeBlock);
        bp.fillBox(-9, 104, 273, -7, 104, 275, limeConcrete);
        bp.fillBox(-5, 109, 274, -5, 115, 274, deepslateTile);
        bp.set(-5, 115, 274, seaLantern);
        for (int y = 109; y <= 115; y++) {
            bp.set(-6, y, 274, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
        }

        bp.fillBox(-4, 115, 273, -2, 115, 275, smoothQuartz);
        bp.set(-3, 115, 274, goldBlock);
        bp.set(-3, 116, 274, heavyPlate); // CP #6

        // --- Stage 7: Blue-Ice Headhitter 5-Block Speed Leap (#6 -> #7 (22,116,274)) ---
        bp.fillBox(0, 115, 274, 5, 115, 274, blueIce);
        bp.fillBox(1, 118, 274, 4, 118, 274, lightBlueGlass);
        bp.fillBox(11, 115, 274, 15, 115, 274, blueIce);
        bp.set(18, 115, 272, seaLantern);

        bp.fillBox(21, 115, 272, 25, 115, 275, smoothQuartz);
        bp.set(22, 115, 274, goldBlock);
        bp.set(22, 116, 274, heavyPlate); // CP #7

        // --- Stage 8: 58-Block 100% Connected Elevated Minecart Roller Coaster (#7 -> #8 (20,124,234)) ---
        bp.set(23, 116, 274, quartzPillar);
        bp.fillBox(24, 116, 272, 24, 117, 272, quartzPillar);
        bp.set(24, 116, 273, Blocks.STONE_BUTTON.defaultBlockState()
                .setValue(ButtonBlock.FACE, AttachFace.WALL)
                .setValue(ButtonBlock.FACING, Direction.SOUTH));
        bp.set(24, 118, 272, lanternStand);

        bp.set(24, 116, 274, Blocks.POWERED_RAIL.defaultBlockState()
                .setValue(PoweredRailBlock.SHAPE, RailShape.EAST_WEST)
                .setValue(PoweredRailBlock.POWERED, Boolean.FALSE));
        bp.set(25, 116, 274, Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.EAST_WEST));

        for (int x = 26; x <= 31; x++) {
            placePoweredTrackSegment(bp, x, 116, 274, RailShape.EAST_WEST, true, cyanGlass, redstoneBlock);
        }

        bp.set(32, 115, 274, deepslateTile);
        for (int cx = 31; cx <= 33; cx++) {
            for (int cz = 273; cz <= 275; cz++) {
                bp.setIfEmpty(cx, 115, cz, deepslateTile);
            }
        }
        bp.clearBox(32, 117, 274, 32, 119, 274);
        bp.set(32, 116, 274, Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_WEST));

        for (int z = 273; z >= 268; z--) {
            placePoweredTrackSegment(bp, 32, 116, z, RailShape.NORTH_SOUTH, false, cyanGlass, redstoneBlock);
        }

        for (int i = 0; i < 6; i++) {
            int rz = 267 - i;
            int ry = 116 + i;
            placePoweredTrackSegment(bp, 32, ry, rz, RailShape.ASCENDING_NORTH, false, lightBlueGlass, redstoneBlock);
        }

        for (int z = 261; z >= 259; z--) {
            placePoweredTrackSegment(bp, 32, 122, z, RailShape.NORTH_SOUTH, false, seaLantern, redstoneBlock);
        }

        for (int i = 0; i < 4; i++) {
            int rz = 258 - i;
            int ry = 121 - i;
            placePoweredTrackSegment(bp, 32, ry, rz, RailShape.ASCENDING_SOUTH, false, lightBlueGlass, redstoneBlock);
        }

        for (int z = 254; z >= 250; z--) {
            placePoweredTrackSegment(bp, 32, 118, z, RailShape.NORTH_SOUTH, false, cyanGlass, redstoneBlock);
        }

        for (int i = 0; i < 6; i++) {
            int rz = 249 - i;
            int ry = 118 + i;
            placePoweredTrackSegment(bp, 32, ry, rz, RailShape.ASCENDING_NORTH, false, lightBlueGlass, redstoneBlock);
        }

        for (int z = 243; z >= 235; z--) {
            placePoweredTrackSegment(bp, 32, 124, z, RailShape.NORTH_SOUTH, false, cyanGlass, redstoneBlock);
        }

        bp.set(32, 123, 234, deepslateTile);
        for (int cx = 31; cx <= 33; cx++) {
            for (int cz = 233; cz <= 235; cz++) {
                bp.setIfEmpty(cx, 123, cz, deepslateTile);
            }
        }
        bp.clearBox(32, 125, 234, 32, 127, 234);
        bp.set(32, 124, 234, Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.SOUTH_WEST));

        for (int x = 31; x >= 24; x--) {
            placePoweredTrackSegment(bp, x, 124, 234, RailShape.EAST_WEST, true, cyanGlass, redstoneBlock);
        }

        bp.fillBox(19, 123, 232, 23, 123, 236, smoothQuartz);
        bp.set(23, 123, 234, redstoneBlock);
        bp.set(23, 124, 234, Blocks.ACTIVATOR_RAIL.defaultBlockState()
                .setValue(PoweredRailBlock.SHAPE, RailShape.EAST_WEST)
                .setValue(PoweredRailBlock.POWERED, Boolean.TRUE));
        bp.set(22, 124, 234, quartzPillar);
        bp.set(22, 125, 234, lanternStand);
        bp.set(20, 123, 234, goldBlock);
        bp.set(20, 124, 234, heavyPlate); // CP #8

        // --- Stage 9: Master Final Gauntlet (#8 (20,124,234) -> Finish #9 (0,131,250)) ---
        bp.fillBox(14, 124, 234, 15, 124, 234, smoothQuartz);
        bp.set(12, 125, 237, cyanPane);
        bp.fillBox(10, 125, 239, 11, 125, 239, deepslateTile);
        bp.fillBox(9, 125, 239, 9, 129, 239, quartzPillar);
        bp.fillBox(7, 126, 239, 8, 126, 239, smoothQuartz);
        bp.set(6, 127, 242, ironBars);
        bp.set(6, 128, 245, goldBlock);
        bp.set(7, 129, 248, seaLantern);
        bp.set(7, 128, 250, deepslateTile);
        bp.set(7, 129, 250, endRod);

        // Grand Golden Observatory Finish Crown at (0, 130, 250)
        bp.fillBox(-3, 130, 247, 3, 130, 253, smoothQuartz);
        bp.fillBox(-1, 130, 249, 1, 130, 251, goldBlock);
        bp.set(0, 130, 250, seaLantern);
        bp.set(0, 131, 250, lightPlate); // CP #9 Finish Summit
        for (int dx : new int[]{-3, 3}) {
            for (int dz : new int[]{-3, 3}) {
                bp.fillBox(dx, 131, 250 + dz, dx, 132, 250 + dz, quartzPillar);
                bp.set(dx, 133, 250 + dz, seaLantern);
                bp.set(dx, 134, 250 + dz, lanternStand);
            }
        }
        bp.set(3, 130, 250, MapDetailHelper.stair(Blocks.QUARTZ_STAIRS, Direction.WEST, Half.BOTTOM));

        // =========================================================================
        // 3. PARALLEL EASY PARKOUR ROUTE (LIME_CONCRETE / EMERALD_BLOCK BETWEEN EVERY CHECKPOINT)
        // =========================================================================
        buildParallelEasyParkourRoute(bp, limeConcrete, emeraldBlock, smoothQuartz, seaLantern);

        // =========================================================================
        // 4. SOUTH GATE: 5-WIDE GUARDRAILED BLUE_ICE BOAT SPEEDWAY + BOAT CHEST + MILESTONES
        // =========================================================================
        buildSouthBoatSpeedway(bp, blueIce, smoothQuartz, quartzPillar, deepslateTile,
                seaLantern, lightBlueGlass, goldBlock, emeraldBlock, lightPlate, lanternStand, slimeBlock);

        // =========================================================================
        // 5. WEST GATE: FREE-FLIGHT ELYTRA & FIREWORK LAUNCH PIER + AERIAL RINGS
        // =========================================================================
        buildWestFlightPier(bp, smoothQuartz, quartzPillar, cyanConcrete, seaLantern,
                lightBlueGlass, goldBlock, endRod, lanternStand);

        // =========================================================================
        // 6. EAST GATE: CLOUD OBSERVATION TERRACE & PURPLE CALLIGRAPHIC "Rafeld" MONUMENT
        // =========================================================================
        buildEastObservationTerrace(bp, smoothQuartz, quartzPillar, seaLantern, cyanPane, lanternStand);
        RafeldSculptureBuilder.build(bp, 88, 144, CENTER_Z);

        bp.addSafeSpawn(CENTER_X, FLOOR_Y + 1, CENTER_Z, seaLantern);
        bp.compile();
        cachedLobby = bp;
        return bp;
    }

    /**
     * Forgiving 2x2 lime-concrete parkour path linking every checkpoint pair #0..#9 without
     * overlapping any Hard Route obstacle or the 58-rail Minecart Coaster.
     */
    private static void buildParallelEasyParkourRoute(MapBlueprint bp, BlockState lime, BlockState emerald,
                                                      BlockState quartz, BlockState lantern) {
        // Easy 0 -> 1 (East/North gentle 2-gap +1 path onto CP #1)
        easyPad(bp, 6, 101, 234, lime, lantern);
        easyPad(bp, 6, 102, 230, lime, quartz);
        easyPad(bp, 5, 103, 226, lime, lantern);
        easyPad(bp, 3, 104, 222, lime, quartz);
        easyPad(bp, 0, 104, 218, emerald, lantern);
        easyPad(bp, -4, 104, 215, lime, quartz);
        easyPad(bp, -8, 104, 215, lime, emerald);
        bp.set(-9, 104, 216, lime); // joins CP #1 North edge

        // Easy 1 -> 2 (North bypass lane z=213..214, bypassing all headhitters)
        bp.set(-9, 104, 216, lime);
        easyPad(bp, -11, 104, 213, lime, lantern);
        easyPad(bp, -15, 104, 213, lime, quartz);
        easyPad(bp, -19, 104, 213, emerald, lantern);
        easyPad(bp, -23, 105, 213, lime, quartz);
        easyPad(bp, -27, 105, 213, lime, lantern);
        bp.set(-29, 105, 216, lime); // joins CP #2 North edge

        // Easy 2 -> 3 (West bypass x=-34..-33, skipping fences/iron bars/end rods)
        bp.set(-31, 105, 218, lime);
        easyPad(bp, -34, 106, 220, lime, lantern);
        easyPad(bp, -34, 106, 224, lime, quartz);
        easyPad(bp, -34, 107, 228, emerald, lantern);
        easyPad(bp, -34, 108, 232, lime, quartz);
        easyPad(bp, -32, 108, 235, lime, emerald);

        // Easy 3 -> 4 (Outer West gentle steps + 2-wide front-facing ladder wall)
        bp.set(-31, 108, 237, lime);
        easyPad(bp, -35, 109, 239, lime, lantern);
        easyPad(bp, -35, 110, 243, lime, quartz);
        easyPad(bp, -35, 111, 247, emerald, lantern);
        bp.fillBox(-35, 112, 252, -34, 116, 252, lime);
        for (int y = 112; y <= 116; y++) {
            bp.set(-35, y, 251, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
            bp.set(-34, y, 251, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        }
        bp.fillBox(-35, 116, 253, -34, 116, 254, emerald);
        easyPad(bp, -32, 116, 254, lime, quartz); // steps directly onto CP #4 West edge (-30, 116, 255)

        // Easy 4 -> 5 (Outer West bridge descent avoiding honey slide & neo pillars)
        bp.set(-31, 116, 255, lime);
        easyPad(bp, -35, 115, 258, lime, lantern);
        easyPad(bp, -35, 114, 263, lime, quartz);
        easyPad(bp, -35, 113, 268, emerald, lantern);
        easyPad(bp, -35, 113, 274, lime, quartz);
        easyPad(bp, -31, 114, 278, lime, lantern);
        easyPad(bp, -27, 114, 278, lime, quartz);
        easyPad(bp, -24, 114, 277, emerald, lantern);
        bp.set(-23, 114, 276, lime); // joins CP #5 South edge

        // Easy 5 -> 6 (South bypass lane z=278..279 at Y=114..115, high above boat speedway)
        easyPad(bp, -21, 114, 278, lime, quartz);
        easyPad(bp, -17, 114, 278, lime, lantern);
        easyPad(bp, -13, 114, 278, emerald, quartz);
        easyPad(bp, -9, 114, 278, lime, lantern);
        easyPad(bp, -5, 115, 278, lime, quartz);
        bp.set(-3, 115, 276, lime); // joins CP #6 South edge

        // Easy 6 -> 7 (Continued South bypass z=278..279 onto CP #7)
        bp.set(-3, 115, 276, lime);
        easyPad(bp, -1, 115, 278, emerald, lantern);
        easyPad(bp, 3, 115, 278, lime, quartz);
        easyPad(bp, 7, 115, 278, lime, lantern);
        easyPad(bp, 11, 115, 278, emerald, quartz);
        easyPad(bp, 15, 115, 278, lime, lantern);
        easyPad(bp, 19, 115, 277, lime, quartz);
        bp.set(22, 115, 276, lime); // joins CP #7 South edge

        // Easy 7 -> 8 (Wide Eastern Scenic Sky-Staircase well clear East of Coaster x=32, then North bypass z=229)
        easyPad(bp, 24, 115, 277, lime, lantern);
        easyPad(bp, 28, 116, 278, lime, quartz);
        easyPad(bp, 32, 117, 278, emerald, lantern);
        easyPad(bp, 36, 118, 274, lime, quartz);
        easyPad(bp, 36, 119, 269, lime, lantern);
        easyPad(bp, 36, 120, 263, emerald, quartz);
        easyPad(bp, 36, 121, 257, lime, lantern);
        easyPad(bp, 36, 122, 251, lime, quartz);
        easyPad(bp, 36, 123, 245, emerald, lantern);
        easyPad(bp, 36, 124, 239, lime, quartz);
        easyPad(bp, 36, 124, 234, lime, lantern);
        easyPad(bp, 35, 124, 229, emerald, quartz);
        easyPad(bp, 30, 124, 229, lime, lantern);
        easyPad(bp, 25, 124, 229, lime, quartz);
        easyPad(bp, 20, 124, 229, emerald, lantern);
        bp.set(20, 123, 231, lime); // joins CP #8 North edge

        // Easy 8 -> 9 (North scenic sky steps onto Finish Crown (0,131,250))
        bp.set(19, 123, 231, lime);
        easyPad(bp, 16, 125, 229, lime, quartz);
        easyPad(bp, 12, 126, 229, emerald, lantern);
        easyPad(bp, 8, 127, 229, lime, quartz);
        easyPad(bp, 4, 128, 229, lime, lantern);
        easyPad(bp, 0, 129, 231, emerald, quartz);
        easyPad(bp, -1, 129, 235, lime, lantern);
        easyPad(bp, -1, 130, 240, lime, quartz);
        easyPad(bp, -1, 130, 245, emerald, lantern);
        bp.set(0, 130, 246, lime); // steps cleanly onto Finish Crown North center
    }

    private static void easyPad(MapBlueprint bp, int minX, int y, int minZ, BlockState topBlock, BlockState trimUnder) {
        bp.fillBox(minX, y, minZ, minX + 1, y, minZ + 1, topBlock);
        bp.setIfEmpty(minX, y - 1, minZ, trimUnder);
        bp.setIfEmpty(minX + 1, y - 1, minZ + 1, trimUnder);
    }

    private record TrackNode(double x, int y, double z, double laneRadius, boolean gapAfter) {
    }

    /**
     * Builds the twisty multi-elevation serpentine BLUE_ICE Boat Speedway out the South Gate,
     * including a thrilling airborne void jump ramp, continuous outer guardrails, Boat Chest,
     * 9 glowing distance-milestone pressure plates (Y=99 down to Y=90), and return quartz stairway.
     */
    private static void buildSouthBoatSpeedway(MapBlueprint bp, BlockState blueIce, BlockState smoothQuartz,
                                               BlockState quartzPillar, BlockState deepslateTile,
                                               BlockState seaLantern, BlockState lightBlueGlass,
                                               BlockState goldBlock, BlockState emeraldBlock,
                                               BlockState lightPlate, BlockState lanternStand,
                                               BlockState slimeBlock) {
        BlockState packedIce = Blocks.PACKED_ICE.defaultBlockState();
        BlockState railWall = Blocks.POLISHED_DEEPSLATE.defaultBlockState();

        // South Gate Portal Pillars
        bp.fillBox(-3, 101, 264, -3, 104, 264, quartzPillar);
        bp.fillBox(3, 101, 264, 3, 104, 264, quartzPillar);
        bp.fillBox(-3, 105, 264, 3, 105, 264, smoothQuartz);
        bp.set(0, 105, 264, seaLantern);

        // Boat Embarkation Apron (z=264..269, x=-4..4) & Boat Supply Chest
        bp.fillBox(-4, 100, 264, 4, 100, 269, smoothQuartz);
        bp.fillBox(-2, 100, 264, 2, 100, 269, blueIce);
        bp.fillBox(-4, 101, 264, -4, 101, 269, railWall);
        bp.fillBox(4, 101, 264, 4, 101, 269, railWall);
        bp.set(-4, 101, 267, seaLantern);
        bp.set(-4, 102, 267, lanternStand);
        bp.set(4, 101, 267, seaLantern);
        bp.set(4, 102, 267, lanternStand);

        bp.set(-3, 100, 267, goldBlock);
        bp.set(-3, 101, 267, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST));
        bp.clear(BOAT_CHEST_POS.getX(), BOAT_CHEST_POS.getY() + 1, BOAT_CHEST_POS.getZ());

        // Dense spline waypoints: S-slalom descent -> East Drift Hairpin -> 3-Block Airborne Jump Chasm ->
        // West Switchbacks -> Mountain Serpentine Finale (360m FINISH at Y=90)
        List<TrackNode> nodes = List.of(
                new TrackNode(0.0, 100, 269.0, 2.7, false),
                new TrackNode(0.0, 100, 276.0, 2.7, false),
                new TrackNode(6.0, 100, 285.0, 2.8, false),
                new TrackNode(14.0, 99, 294.0, 2.8, false),
                new TrackNode(14.0, 99, 302.0, 2.8, false), // #1 40m
                new TrackNode(14.0, 99, 305.0, 2.8, false),
                new TrackNode(4.0, 98, 311.0, 2.9, false),
                new TrackNode(-8.0, 98, 317.0, 2.9, false),
                new TrackNode(-12.0, 98, 325.0, 2.9, false),
                new TrackNode(-6.0, 98, 333.0, 2.9, false),
                new TrackNode(8.0, 97, 336.0, 2.9, false),
                new TrackNode(22.0, 97, 332.0, 2.8, false),
                new TrackNode(36.0, 96, 333.0, 2.8, false), // #2 80m
                new TrackNode(50.0, 96, 339.0, 2.9, false),
                new TrackNode(58.0, 96, 349.0, 2.9, false),
                new TrackNode(56.0, 96, 358.0, 2.9, false),
                new TrackNode(44.0, 96, 365.0, 2.8, false), // #3 120m
                new TrackNode(31.0, 96, 366.0, 2.9, true),  // Ramp Launch Lip! (void gap follows -> landing at x=21)
                new TrackNode(21.0, 94, 366.0, 3.8, false), // Wide Catch Apron (Y=94, 2 blocks down!)
                new TrackNode(12.0, 94, 365.0, 2.9, false),
                new TrackNode(0.0, 94, 358.0, 2.9, false),
                new TrackNode(-8.0, 94, 349.0, 2.9, false),
                new TrackNode(-18.0, 94, 345.0, 2.8, false), // #4 160m
                new TrackNode(-28.0, 93, 352.0, 2.9, false),
                new TrackNode(-34.0, 93, 363.0, 2.9, false),
                new TrackNode(-46.0, 92, 369.0, 2.8, false), // #5 200m
                new TrackNode(-58.0, 92, 366.0, 2.9, false),
                new TrackNode(-65.0, 92, 356.0, 2.8, false), // #6 240m
                new TrackNode(-64.0, 92, 344.0, 2.9, false),
                new TrackNode(-54.0, 91, 336.0, 2.9, false),
                new TrackNode(-46.0, 91, 326.0, 2.9, false),
                new TrackNode(-56.0, 90, 316.0, 2.8, false), // #7 280m
                new TrackNode(-66.0, 90, 308.0, 2.9, false),
                new TrackNode(-62.0, 90, 298.0, 2.8, false), // #8 320m
                new TrackNode(-54.0, 90, 290.0, 2.9, false),
                new TrackNode(-46.0, 90, 286.0, 3.0, false)  // #9 360m FINISH
        );

        java.util.Map<Long, Integer> laneYMap = new java.util.HashMap<>();
        java.util.Map<Long, Integer> wallYMap = new java.util.HashMap<>();

        // Pass A: Rasterize dense smooth spline into BLUE_ICE road cells and candidate outer guardrail margin
        for (int i = 0; i < nodes.size() - 1; i++) {
            TrackNode a = nodes.get(i);
            TrackNode b = nodes.get(i + 1);
            if (a.gapAfter()) {
                // Keep takeoff beacon rim at x=30..31 and wide catch rim at x=21..22
                for (int dz = -2; dz <= 2; dz++) {
                    bp.set(30, 96, 366 + dz, goldBlock);
                    bp.set(22, 94, 366 + dz, emeraldBlock);
                }
                continue;
            }
            double dist = Math.hypot(b.x() - a.x(), b.z() - a.z());
            int steps = Math.max(10, (int) Math.ceil(dist * 3.5));
            for (int s = 0; s <= steps; s++) {
                double t = s / (double) steps;
                double cx = a.x() + (b.x() - a.x()) * t;
                double cz = a.z() + (b.z() - a.z()) * t;
                double rad = a.laneRadius() + (b.laneRadius() - a.laneRadius()) * t;
                int ry = (int) Math.round(a.y() + (b.y() - a.y()) * t);

                int outerCeil = (int) Math.ceil(rad + 1.45);
                for (int ix = (int) Math.floor(cx - outerCeil); ix <= (int) Math.ceil(cx + outerCeil); ix++) {
                    for (int iz = (int) Math.floor(cz - outerCeil); iz <= (int) Math.ceil(cz + outerCeil); iz++) {
                        double d = Math.hypot(ix - cx, iz - cz);
                        long key = BlockPos.asLong(ix, 0, iz);
                        if (d <= rad) {
                            Integer prev = laneYMap.get(key);
                            if (prev == null || ry < prev) {
                                laneYMap.put(key, ry);
                            }
                        } else if (d <= rad + 1.25) {
                            Integer prev = wallYMap.get(key);
                            if (prev == null || ry < prev) {
                                wallYMap.put(key, ry);
                            }
                        }
                    }
                }
            }
        }

        // Paint Blue-Ice road surface + Packed-Ice support deck
        for (var entry : laneYMap.entrySet()) {
            long key = entry.getKey();
            int x = BlockPos.getX(key);
            int z = BlockPos.getZ(key);
            int y = entry.getValue();
            bp.set(x, y - 1, z, packedIce);
            bp.set(x, y, z, blueIce);
        }

        // Pass B: Guardrails ONLY outside laneYMap (never obstructing curves or S-bends!)
        for (var entry : wallYMap.entrySet()) {
            long key = entry.getKey();
            if (laneYMap.containsKey(key)) {
                continue;
            }
            int x = BlockPos.getX(key);
            int z = BlockPos.getZ(key);
            if (z <= 269 && Math.abs(x) <= 4) {
                continue; // keep Embarkation Apron open
            }
            int y = entry.getValue();
            bp.set(x, y - 1, z, packedIce);
            bp.set(x, y, z, packedIce);
            bp.set(x, y + 1, z, railWall);
            if (Math.floorMod(x * 3 + z * 5, 7) == 0) {
                bp.set(x, y + 2, z, seaLantern);
            } else if (Math.floorMod(x + z, 4) == 0) {
                bp.set(x, y + 2, z, lightBlueGlass);
            }
        }

        // Pass C: Guarantee headroom >= 4 blocks clear AIR above every ice surface
        for (var entry : laneYMap.entrySet()) {
            long key = entry.getKey();
            int x = BlockPos.getX(key);
            int z = BlockPos.getZ(key);
            int y = entry.getValue();
            bp.clearBox(x, y + 1, z, x, y + 4, z);
        }

        // Finish Pavilion & Slime Cushion Bumper around (-46, 90, 286) + Ascent Return Bridge back to Boat Chest
        bp.fillBox(-48, 89, 281, -40, 89, 290, deepslateTile);
        bp.fillBox(-47, 90, 282, -41, 90, 289, smoothQuartz);
        bp.fillBox(-47, 91, 282, -41, 91, 282, slimeBlock); // Soft Finish Cushion!
        bp.fillBox(-40, 91, 283, -40, 92, 288, slimeBlock);
        bp.clearBox(-47, 91, 284, -44, 94, 288);

        // Return Stairway ascending cleanly from (-42, 90, 282) -> (-12, 99, 282) -> (-12, 100, 267) -> (-4, 100, 267)
        for (int i = 0; i <= 9; i++) {
            int sx = -42 + i * 3;
            int sy = 90 + i;
            bp.fillBox(sx, sy, 281, sx + 2, sy, 283, smoothQuartz);
            bp.set(sx + 1, sy, 282, seaLantern);
        }
        bp.fillBox(-12, 100, 267, -10, 100, 283, smoothQuartz);
        bp.fillBox(-10, 100, 266, -4, 100, 268, smoothQuartz);
        bp.set(-12, 101, 275, seaLantern);
        bp.set(-12, 102, 275, lanternStand);

        // 9 Glowing Pressure-Plate Milestone Strips at each plateau y (never blocking driving lane!)
        for (BoatMilestone m : BOAT_MILESTONES) {
            int midX = (m.minX() + m.maxX()) / 2;
            int midZ = (m.minZ() + m.maxZ()) / 2;
            int my = m.y();
            BlockState base = m.isFinish() ? goldBlock : emeraldBlock;
            boolean spanAlongZ = !laneYMap.containsKey(BlockPos.asLong(midX, 0, midZ - 4))
                    && !laneYMap.containsKey(BlockPos.asLong(midX, 0, midZ + 4));

            if (spanAlongZ) {
                for (int dz = -2; dz <= 2; dz++) {
                    int pz = midZ + dz;
                    if (laneYMap.containsKey(BlockPos.asLong(midX, 0, pz))) {
                        bp.set(midX, my, pz, dz == 0 ? seaLantern : base);
                        bp.set(midX, my + 1, pz, lightPlate);
                    }
                }
                int pz1 = midZ - 4;
                int pz2 = midZ + 4;
                bp.fillBox(midX, my + 1, pz1, midX, my + 5, pz1, quartzPillar);
                bp.fillBox(midX, my + 1, pz2, midX, my + 5, pz2, quartzPillar);
                bp.fillBox(midX, my + 6, pz1, midX, my + 6, pz2, base);
                bp.set(midX, my + 6, midZ, seaLantern);
            } else {
                for (int dx = -2; dx <= 2; dx++) {
                    int px = midX + dx;
                    if (laneYMap.containsKey(BlockPos.asLong(px, 0, midZ))) {
                        bp.set(px, my, midZ, dx == 0 ? seaLantern : base);
                        bp.set(px, my + 1, midZ, lightPlate);
                    }
                }
                int px1 = midX - 4;
                int px2 = midX + 4;
                bp.fillBox(px1, my + 1, midZ, px1, my + 5, midZ, quartzPillar);
                bp.fillBox(px2, my + 1, midZ, px2, my + 5, midZ, quartzPillar);
                bp.fillBox(px1, my + 6, midZ, px2, my + 6, midZ, base);
                bp.set(midX, my + 6, midZ, seaLantern);
            }
        }
    }

    /**
     * Builds the West Gate Free-Flight Launch Pier with separate Elytra and Firework Rocket Chests
     * plus three floating glowing stunt rings in the western sky.
     */
    private static void buildWestFlightPier(MapBlueprint bp, BlockState smoothQuartz, BlockState quartzPillar,
                                            BlockState cyanConcrete, BlockState seaLantern,
                                            BlockState lightBlueGlass, BlockState goldBlock,
                                            BlockState endRod, BlockState lanternStand) {
        BlockState amethyst = Blocks.AMETHYST_BLOCK.defaultBlockState();
        BlockState purpur = Blocks.PURPUR_BLOCK.defaultBlockState();

        // West Gate Portal Pillars (open center at z=247..253, y=101..104)
        bp.fillBox(-14, 101, 246, -14, 104, 246, quartzPillar);
        bp.fillBox(-14, 101, 254, -14, 104, 254, quartzPillar);
        bp.fillBox(-14, 105, 246, -14, 105, 254, smoothQuartz);
        bp.set(-14, 105, CENTER_Z, seaLantern);

        // Cantilevered Launch Runway Deck (x=-24..-14, z=245..255)
        bp.fillBox(-24, 100, 245, -14, 100, 255, smoothQuartz);
        bp.fillBox(-22, 99, 247, -15, 99, 253, cyanConcrete);
        bp.fillBox(-24, 100, 249, -15, 100, 251, lightBlueGlass);
        for (int x = -24; x <= -15; x += 2) {
            bp.set(x, 100, CENTER_Z, seaLantern);
        }
        // Tapered runway guardrails stopping before dive tip (x=-24 is completely open!)
        bp.fillBox(-21, 101, 245, -15, 101, 245, lightBlueGlass);
        bp.fillBox(-21, 101, 255, -15, 101, 255, lightBlueGlass);
        bp.set(-24, 101, 245, seaLantern);
        bp.set(-24, 102, 245, endRod);
        bp.set(-24, 101, 255, seaLantern);
        bp.set(-24, 102, 255, endRod);

        // Elytra Chest (-19, 101, 247)
        bp.fillBox(-20, 100, 246, -18, 100, 248, amethyst);
        bp.set(ELYTRA_CHEST_POS.getX(), 101, ELYTRA_CHEST_POS.getZ(),
                Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST));
        bp.clear(ELYTRA_CHEST_POS.getX(), ELYTRA_CHEST_POS.getY() + 1, ELYTRA_CHEST_POS.getZ());
        bp.set(-19, 101, 246, amethyst);
        bp.set(-19, 102, 246, lanternStand);

        // Firework Rocket Chest (-19, 101, 253)
        bp.fillBox(-20, 100, 252, -18, 100, 254, goldBlock);
        bp.set(FIREWORK_CHEST_POS.getX(), 101, FIREWORK_CHEST_POS.getZ(),
                Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.EAST));
        bp.clear(FIREWORK_CHEST_POS.getX(), FIREWORK_CHEST_POS.getY() + 1, FIREWORK_CHEST_POS.getZ());
        bp.set(-19, 101, 254, goldBlock);
        bp.set(-19, 102, 254, lanternStand);

        // 3 Floating Stunt Rings out West in the sky
        placeSkyRingX(bp, -46, 105, CENTER_Z, 6, amethyst, seaLantern, purpur);
        placeSkyRingX(bp, -68, 114, CENTER_Z - 14, 6, cyanConcrete, seaLantern, lightBlueGlass);
        placeSkyRingX(bp, -68, 122, CENTER_Z + 16, 6, amethyst, goldBlock, Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState());
    }

    private static void placeSkyRingX(MapBlueprint bp, int x, int cy, int cz, int radius,
                                      BlockState primary, BlockState glow, BlockState accent) {
        for (int dy = -radius - 1; dy <= radius + 1; dy++) {
            for (int dz = -radius - 1; dz <= radius + 1; dz++) {
                double d = Math.sqrt(dy * dy + dz * dz);
                if (d >= radius - 0.8 && d <= radius + 0.7) {
                    BlockState b = (Math.abs(dy) <= 1 || Math.abs(dz) <= 1) ? glow
                            : (((dy + dz) & 1) == 0 ? primary : accent);
                    bp.set(x, cy + dy, cz + dz, b);
                }
            }
        }
    }

    /**
     * Builds the East Gate Cloud Observation Terrace overlooking the giant "Rafeld" monument at x=88.
     */
    private static void buildEastObservationTerrace(MapBlueprint bp, BlockState smoothQuartz, BlockState quartzPillar,
                                                    BlockState seaLantern, BlockState cyanPane, BlockState lanternStand) {
        BlockState amethyst = Blocks.AMETHYST_BLOCK.defaultBlockState();
        BlockState purpur = Blocks.PURPUR_BLOCK.defaultBlockState();
        BlockState froglight = Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
        BlockState purpleGlass = Blocks.PURPLE_STAINED_GLASS.defaultBlockState();

        // East Gate Portal Pillars
        bp.fillBox(14, 101, 246, 14, 104, 246, quartzPillar);
        bp.fillBox(14, 101, 254, 14, 104, 254, quartzPillar);
        bp.fillBox(14, 105, 246, 14, 105, 254, smoothQuartz);
        bp.set(14, 105, CENTER_Z, seaLantern);

        // Panoramic Viewing Deck (x=15..26, z=240..260, Y=100; low unobstructed vista looking East)
        bp.fillBox(15, 100, 240, 26, 100, 260, smoothQuartz);
        bp.fillBox(17, 99, 242, 24, 99, 258, Blocks.DEEPSLATE_TILES.defaultBlockState());
        // Amethyst & Starlight Mandala Carpet on Viewing Terrace
        bp.fillBox(18, 100, 243, 25, 100, 257, purpleGlass);
        bp.fillBox(19, 100, 245, 24, 100, 255, amethyst);
        bp.fillBox(20, 100, 247, 23, 100, 253, purpur);
        bp.set(22, 100, CENTER_Z, froglight);
        bp.set(22, 100, CENTER_Z - 4, froglight);
        bp.set(22, 100, CENTER_Z + 4, froglight);

        // Crystal-clear low East Panoramic Glass Railing (only 1 block high at y=101 so Rafeld horizon is unobstructed)
        for (int z = 240; z <= 260; z++) {
            bp.set(26, 101, z, cyanPane);
        }
        for (int x = 15; x <= 26; x++) {
            bp.set(x, 101, 240, cyanPane);
            bp.set(x, 101, 260, cyanPane);
        }

        // Corner Starlight Plinths + East-Facing Purpur Benches
        for (int cornerZ : new int[]{240, 260}) {
            bp.set(26, 101, cornerZ, amethyst);
            bp.set(26, 102, cornerZ, froglight);
            bp.set(26, 103, cornerZ, lanternStand);
        }
        bp.fillBox(21, 101, 243, 21, 101, 245, MapDetailHelper.stair(Blocks.PURPUR_STAIRS, Direction.WEST, Half.BOTTOM));
        bp.fillBox(21, 101, 255, 21, 101, 257, MapDetailHelper.stair(Blocks.PURPUR_STAIRS, Direction.WEST, Half.BOTTOM));
        bp.set(18, 101, 241, seaLantern);
        bp.set(18, 102, 241, lanternStand);
        bp.set(18, 101, 259, seaLantern);
        bp.set(18, 102, 259, lanternStand);
    }

    private static void placePoweredTrackSegment(MapBlueprint bp, int x, int y, int z,
                                                 RailShape shape, boolean alongX,
                                                 BlockState trimGlass, BlockState redstoneBlock) {
        bp.set(x, y - 1, z, redstoneBlock);
        if (alongX) {
            bp.set(x, y - 1, z - 1, trimGlass);
            bp.set(x, y - 1, z + 1, trimGlass);
        } else {
            bp.set(x - 1, y - 1, z, trimGlass);
            bp.set(x + 1, y - 1, z, trimGlass);
        }
        bp.clearBox(x, y + 1, z, x, y + 3, z);
        bp.set(x, y, z, Blocks.POWERED_RAIL.defaultBlockState()
                .setValue(PoweredRailBlock.SHAPE, shape)
                .setValue(PoweredRailBlock.POWERED, Boolean.TRUE));
    }
}
