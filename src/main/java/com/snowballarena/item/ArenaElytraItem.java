package com.snowballarena.item;

import com.snowballarena.game.ArenaGameManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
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
 * Arena Elytra Power-Up: temporarily equips an unbreakable Elytra on the chest slot for 20 seconds.
 */
public class ArenaElytraItem extends Item {
    public static final int DURATION_TICKS = 400; // 20 seconds

    public ArenaElytraItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            ArenaGameManager mgr = ArenaGameManager.get(serverPlayer.server);
            if (!mgr.canUseArenaPowerUp(serverPlayer)) {
                return InteractionResultHolder.fail(stack);
            }
            mgr.activateArenaElytra(serverPlayer, DURATION_TICKS);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
                player.getCooldowns().addCooldown(this, 10);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§d右键穿戴原版飞行鞘翼 20 秒（空中按空格展开滑翔，到期自动回收）"));
    }
}
