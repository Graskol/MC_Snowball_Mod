package com.snowballarena.item;

import com.snowballarena.game.ArenaConfig;
import com.snowballarena.game.ArenaGameManager;
import com.snowballarena.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

public class InfiniteSnowballItem extends Item {
    public InfiniteSnowballItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            ArenaGameManager manager = ArenaGameManager.get(serverPlayer.server);
            if (manager.isChargeVolleyActive(serverPlayer)) {
                return InteractionResultHolder.pass(stack);
            }
            boolean fired = tryFireVolley(level, serverPlayer, 0);
            if (!fired) {
                return InteractionResultHolder.pass(stack);
            }
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /**
     * Fires a shotgun burst of snowballs if off cooldown.
     * Callable from both Interaction use() and continuous C2S right-click packet.
     */
    public static boolean tryFireVolley(Level level, ServerPlayer serverPlayer) {
        return tryFireVolley(level, serverPlayer, 0);
    }

    /**
     * Fires either the standard 3-pellet burst or an exponentially charged avalanche burst (5..125 pellets).
     */
    public static boolean tryFireVolley(Level level, ServerPlayer serverPlayer, int requestedChargeTicks) {
        ArenaGameManager manager = ArenaGameManager.get(serverPlayer.server);
        if (!manager.canThrowSnowball(serverPlayer)) {
            return false;
        }

        ArenaConfig cfg = manager.getConfig();
        boolean chargeBuff = manager.isChargeVolleyActive(serverPlayer);
        boolean explosive = manager.isExplosiveActive(serverPlayer);
        int clampedCharge = chargeBuff
                ? Math.max(0, Math.min(ChargeSnowballItem.MAX_CHARGE_TICKS, requestedChargeTicks))
                : 0;
        int pellets = chargeBuff
                ? ChargeSnowballItem.calculateChargedPelletCount(clampedCharge)
                : Math.max(1, cfg.snowballPelletCount);
        boolean chargedVisual = chargeBuff && clampedCharge > 0;
        float extraSpread = chargeBuff ? ChargeSnowballItem.EXTRA_SPREAD_DEGREES : 0.0F;

        if (level instanceof ServerLevel serverLevel) {
            manager.fireVirtualVolley(serverLevel, serverPlayer, pellets, explosive, chargedVisual, extraSpread);
        }

        if (chargedVisual && pellets > 6) {
            float progress = ChargeSnowballItem.getChargeProgress(clampedCharge);
            level.playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                    SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.NEUTRAL,
                    0.55F + progress * 0.45F, 0.85F + progress * 0.5F);
        }
        level.playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                explosive ? SoundEvents.BLAZE_SHOOT : SoundEvents.SNOWBALL_THROW,
                SoundSource.NEUTRAL, 0.48F, explosive ? 1.25F : 0.95F + level.random.nextFloat() * 0.25F);
        return true;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§b按住右键高速散射雪球（默认 10次/秒 × 3发散弹）"));
        tooltip.add(Component.literal("§7击碎对手脚下方块，命中玩家无伤害无击退"));
    }
}
