package com.snowballarena.item;

import com.snowballarena.entity.GiantTntEntity;
import com.snowballarena.game.ArenaGameManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

public class GiantTntItem extends Item {
    public GiantTntItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            ArenaGameManager mgr = ArenaGameManager.get(serverPlayer.server);
            if (!mgr.canUseArenaPowerUp(serverPlayer)) {
                return InteractionResultHolder.fail(stack);
            }
            if (mgr.tryRemoteDetonateTnt(serverPlayer)) {
                return InteractionResultHolder.sidedSuccess(stack, false);
            }

            float scale = 1.0F + level.random.nextFloat() * 2.0F;
            GiantTntEntity tnt = new GiantTntEntity(level, player, scale);
            tnt.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.55F, 0.5F);
            level.addFreshEntity(tnt);
            mgr.registerFlyingTnt(serverPlayer, tnt);

            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.TNT_PRIMED, SoundSource.PLAYERS, 1.0F, 0.85F);

            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
                player.getCooldowns().addCooldown(this, 8);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§4朝准星方向投掷一颗 TNT"));
        tooltip.add(Component.literal("§e落地前再次右键可随时在空中提前引爆！"));
        tooltip.add(Component.literal("§7爆破半径为原版 1~3 倍随机，炸己身触发混沌高飞增益"));
    }
}
