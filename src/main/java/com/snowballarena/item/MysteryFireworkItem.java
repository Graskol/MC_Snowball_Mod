package com.snowballarena.item;

import com.snowballarena.game.ArenaGameManager;
import net.minecraft.nbt.CompoundTag;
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
import java.util.UUID;

/**
 * Mystery Sky Firework:
 * Server secretly rolls 3-6 uses per stack and keeps remaining uses server-side only.
 * Thrusts vertically while propelling horizontally toward the player's facing direction.
 */
public class MysteryFireworkItem extends Item {
    private static final String TOKEN_TAG = "FireworkToken";

    public MysteryFireworkItem(Properties properties) {
        super(properties);
    }

    public static UUID getOrCreateToken(ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        if (!tag.hasUUID(TOKEN_TAG)) {
            tag.putUUID(TOKEN_TAG, UUID.randomUUID());
        }
        return tag.getUUID(TOKEN_TAG);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            ArenaGameManager mgr = ArenaGameManager.get(serverPlayer.server);
            if (!mgr.canUseArenaPowerUp(serverPlayer)) {
                return InteractionResultHolder.fail(stack);
            }
            boolean used = mgr.activateFirework(serverPlayer, stack);
            if (!used) {
                return InteractionResultHolder.fail(stack);
            }
            player.getCooldowns().addCooldown(this, 12);
        } else {
            player.getCooldowns().addCooldown(this, 12);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§c右键冲天飞起 §7(升空并朝面朝方向水平推进)"));
        tooltip.add(Component.literal("§8可用次数完全随机隐藏，用尽自动消散"));
    }
}
