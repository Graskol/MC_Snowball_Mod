package com.snowballarena.game;

import com.snowballarena.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.Item;

import java.util.Random;
import java.util.function.Supplier;

public enum PowerUpType {
    FIREWORK("firework", "§c神秘冲天烟花", ChatFormatting.RED, 34, ModItems.MYSTERY_FIREWORK),
    GIANT_TNT("tnt", "§4TNT", ChatFormatting.DARK_RED, 18, ModItems.GIANT_TNT),
    ENDER_PEARL("pearl", "§5空间末影珍珠", ChatFormatting.DARK_PURPLE, 16, ModItems.ARENA_ENDER_PEARL),
    EXPLOSIVE_SNOWBALL("explosive", "§e爆破雪球核心", ChatFormatting.YELLOW, 16, ModItems.EXPLOSIVE_SNOWBALL_BUFF),
    CHARGE_VOLLEY("charge_volley", "§b蓄力雪暴", ChatFormatting.AQUA, 14, ModItems.CHARGE_SNOWBALL),
    SKY_LADDER("ladder", "§6通天木阶", ChatFormatting.GOLD, 14, ModItems.SKY_LADDER),
    ARENA_ELYTRA("elytra", "§d苍穹鞘翼", ChatFormatting.LIGHT_PURPLE, 12, ModItems.ARENA_ELYTRA),
    SKY_TOTEM("totem", "§6苍穹不死图腾", ChatFormatting.GOLD, 10, ModItems.SKY_TOTEM);

    private final String id;
    private final String displayName;
    private final ChatFormatting color;
    private final int weight;
    private final Supplier<Item> itemSupplier;

    PowerUpType(String id, String displayName, ChatFormatting color, int weight, Supplier<Item> itemSupplier) {
        this.id = id;
        this.displayName = displayName;
        this.color = color;
        this.weight = weight;
        this.itemSupplier = itemSupplier;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public ChatFormatting getColor() {
        return color;
    }

    public int getWeight() {
        return weight;
    }

    public Item getItem() {
        return itemSupplier.get();
    }

    public static PowerUpType rollRandom(Random random) {
        int totalWeight = 0;
        for (PowerUpType type : values()) {
            totalWeight += type.weight;
        }
        int roll = random.nextInt(totalWeight);
        int acc = 0;
        for (PowerUpType type : values()) {
            acc += type.weight;
            if (roll < acc) {
                return type;
            }
        }
        return FIREWORK;
    }

    public static PowerUpType rollRandomExcluding(Random random, PowerUpType... excluded) {
        int totalWeight = 0;
        for (PowerUpType type : values()) {
            if (!isExcluded(type, excluded)) {
                totalWeight += type.weight;
            }
        }
        if (totalWeight <= 0) {
            return rollRandom(random);
        }
        int roll = random.nextInt(totalWeight);
        int acc = 0;
        for (PowerUpType type : values()) {
            if (isExcluded(type, excluded)) {
                continue;
            }
            acc += type.weight;
            if (roll < acc) {
                return type;
            }
        }
        return rollRandom(random);
    }

    private static boolean isExcluded(PowerUpType candidate, PowerUpType[] excluded) {
        if (excluded == null) {
            return false;
        }
        for (PowerUpType ex : excluded) {
            if (candidate == ex) {
                return true;
            }
        }
        return false;
    }

    public static PowerUpType byOrdinalSafe(int ord) {
        PowerUpType[] all = values();
        if (ord < 0 || ord >= all.length) {
            return FIREWORK;
        }
        return all[ord];
    }

    public static PowerUpType byId(String id) {
        if (id == null) {
            return null;
        }
        for (PowerUpType type : values()) {
            if (type.id.equalsIgnoreCase(id.trim())) {
                return type;
            }
        }
        return null;
    }
}
