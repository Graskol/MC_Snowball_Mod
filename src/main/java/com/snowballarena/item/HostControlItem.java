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

public class HostControlItem extends Item {
    public enum Action {
        START_MATCH,
        CYCLE_MAP
    }

    private final Action action;

    public HostControlItem(Action action, Properties properties) {
        super(properties);
        this.action = action;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            ArenaGameManager manager = ArenaGameManager.get(serverPlayer.server);
            if (action == Action.START_MATCH) {
                manager.startMatchFromItem(serverPlayer);
            } else {
                manager.cycleSelectedMap(serverPlayer);
            }
            player.getCooldowns().addCooldown(this, 10);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (action == Action.START_MATCH) {
            tooltip.add(Component.literal("§a仅房主/管理员可用：右键立即开启对局"));
        } else {
            tooltip.add(Component.literal("§b仅房主/管理员可用：右键切换下一张地图（默认随机）"));
        }
    }
}
