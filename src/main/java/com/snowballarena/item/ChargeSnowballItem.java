package com.snowballarena.item;

import com.snowballarena.game.ArenaGameManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 蓄力雪暴道具：使用后在 20 秒内激活“蓄力雪暴”增益。
 * 增益期间手持无限雪球发射器右键点按可正常连发（5 发），长按右键最多蓄力 2 秒（40 ticks），
 * 按指数公式 X = 5^(t + 1) 发射 5 至 125 发雪球，且散射角扩大 5 度。
 */
public class ChargeSnowballItem extends Item {
    public static final int DURATION_TICKS = 400;
    public static final int MAX_CHARGE_TICKS = 40;
    public static final float EXTRA_SPREAD_DEGREES = 5.0F;
    public static final int MIN_PELLETS = 5;
    public static final int MAX_PELLETS = 125;

    public ChargeSnowballItem(Properties properties) {
        super(properties);
    }

    /**
     * 按蓄力时间计算本次喷射雪球数量：X = round(5 * 5^t) = round(5^(t+1))，限制在 [5, 125]。
     */
    public static int calculateChargedPelletCount(int chargeTicks) {
        int clamped = Math.max(0, Math.min(MAX_CHARGE_TICKS, chargeTicks));
        return calculateChargedPelletCount(clamped / 20.0);
    }

    public static int calculateChargedPelletCount(double chargeSeconds) {
        double clampedT = Math.max(0.0, Math.min(2.0, chargeSeconds));
        long count = Math.round(5.0 * Math.pow(5.0, clampedT));
        return (int) Math.max(MIN_PELLETS, Math.min(MAX_PELLETS, count));
    }

    public static float getChargeProgress(int chargeTicks) {
        int clamped = Math.max(0, Math.min(MAX_CHARGE_TICKS, chargeTicks));
        return clamped / (float) MAX_CHARGE_TICKS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            ArenaGameManager.get(serverPlayer.server).activateChargeVolley(serverPlayer, DURATION_TICKS);
            if (!serverPlayer.getAbilities().instabuild) {
                stack.shrink(1);
            }
            return InteractionResultHolder.consume(stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
