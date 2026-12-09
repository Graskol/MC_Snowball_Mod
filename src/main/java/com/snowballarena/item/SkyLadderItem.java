package com.snowballarena.item;

import com.snowballarena.game.ArenaGameManager;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Sky Ladder Power-Up: builds a compact 7x7 36-step (3-turn) zero-jump spiral staircase
 * around a slim glowing core so climbing high maps never collides cleanly with nearby structures.
 */
public class SkyLadderItem extends Item {
    public static final int STEP_COUNT = 36;
    public static final int STEPS_PER_TURN = 12;
    public static final int FOOTPRINT_HALF = 3;
    public static final int SUPPORT_DEPTH = 2;

    /** Entry 2x2 platform directly under player feet in local (u, v) coordinates. */
    public static final int[][] ENTRY_LANDING_UV = {
            {-3, -3}, {-2, -3}, {-3, -2}, {-2, -2}
    };

    private static final int[][][] CORNER_LANDINGS_UV = {
            {{2, -3}, {3, -3}, {2, -2}, {3, -2}},
            {{2, 2}, {3, 2}, {2, 3}, {3, 3}},
            {{-3, 2}, {-2, 2}, {-3, 3}, {-2, 3}},
            {{-3, -3}, {-2, -3}, {-3, -2}, {-2, -2}}
    };

    private static final int[][] EMPTY_UV = new int[0][];

    public record SpiralStepLayout(int stepY, int legIndex, int[][] stairOffsetsUV, int[][] landingOffsetsUV) {
    }

    public SkyLadderItem(Properties properties) {
        super(properties);
    }

    /**
     * Pure spiral step layout in local (u=forward, v=clockwise-right) offsets within [-3..+3]^2.
     */
    public static SpiralStepLayout computeSpiralStepLayout(int baseY, int stepIndex) {
        int leg = (stepIndex / 3) % 4;
        int inLeg = stepIndex % 3;
        int[][] stairs = switch (leg) {
            case 0 -> new int[][]{{-1 + inLeg, -3}, {-1 + inLeg, -2}};
            case 1 -> new int[][]{{2, -1 + inLeg}, {3, -1 + inLeg}};
            case 2 -> new int[][]{{1 - inLeg, 2}, {1 - inLeg, 3}};
            default -> new int[][]{{-3, 1 - inLeg}, {-2, 1 - inLeg}};
        };
        int[][] landing = (inLeg == 2) ? CORNER_LANDINGS_UV[leg] : EMPTY_UV;
        return new SpiralStepLayout(baseY + stepIndex, leg, stairs, landing);
    }

    public static Direction rotateClockwise(Direction startDir, int quarterTurns) {
        Direction dir = startDir;
        int turns = Math.floorMod(quarterTurns, 4);
        for (int i = 0; i < turns; i++) {
            dir = dir.getClockWise();
        }
        return dir;
    }

    public static int worldX(int axisX, Direction startDir, int u, int v) {
        Direction right = startDir.getClockWise();
        return axisX + startDir.getStepX() * u + right.getStepX() * v;
    }

    public static int worldZ(int axisZ, Direction startDir, int u, int v) {
        Direction right = startDir.getClockWise();
        return axisZ + startDir.getStepZ() * u + right.getStepZ() * v;
    }

    /**
     * Resolves the Y-coordinate of the block directly supporting the player's feet.
     */
    public static int resolveFootBlockY(double playerY, boolean onGround, int minAllowedY) {
        int raw = onGround ? Mth.floor(playerY - 0.01) : (Mth.floor(playerY) - 1);
        return Math.max(minAllowedY, Math.min(284, raw));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            ArenaGameManager mgr = ArenaGameManager.get(serverPlayer.server);
            if (!mgr.canUseArenaPowerUp(serverPlayer)) {
                return InteractionResultHolder.fail(stack);
            }
            mgr.startSkyLadder(serverPlayer);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
                player.getCooldowns().addCooldown(this, 12);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§6右键从脚下方格盘旋架设 7×7 螺旋天梯（36 级 / 3 圈直上云霄）"));
        tooltip.add(Component.literal("§72 格宽免跳平缓楼梯 + 底部 2 层随机方块，不易撞墙！"));
    }
}
