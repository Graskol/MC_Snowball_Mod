package com.snowballarena.registry;

import com.snowballarena.SnowballArenaMod;
import com.snowballarena.item.ArenaElytraItem;
import com.snowballarena.item.ArenaEnderPearlItem;
import com.snowballarena.item.ArenaHandbookItem;
import com.snowballarena.item.ExplosiveSnowballBuffItem;
import com.snowballarena.item.GiantTntItem;
import com.snowballarena.item.HostControlItem;
import com.snowballarena.item.InfiniteSnowballItem;
import com.snowballarena.item.MysteryFireworkItem;
import com.snowballarena.item.ChargeSnowballItem;
import com.snowballarena.item.SkyLadderItem;
import com.snowballarena.item.SkyTotemItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, SnowballArenaMod.MODID);

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SnowballArenaMod.MODID);

    public static final RegistryObject<Item> INFINITE_SNOWBALL = ITEMS.register("infinite_snowball",
            () -> new InfiniteSnowballItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> MYSTERY_FIREWORK = ITEMS.register("mystery_firework",
            () -> new MysteryFireworkItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> GIANT_TNT = ITEMS.register("giant_tnt",
            () -> new GiantTntItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> ARENA_ENDER_PEARL = ITEMS.register("arena_ender_pearl",
            () -> new ArenaEnderPearlItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> SKY_TOTEM = ITEMS.register("sky_totem",
            () -> new SkyTotemItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> EXPLOSIVE_SNOWBALL_BUFF = ITEMS.register("explosive_snowball_buff",
            () -> new ExplosiveSnowballBuffItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> SKY_LADDER = ITEMS.register("sky_ladder",
            () -> new SkyLadderItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> CHARGE_SNOWBALL = ITEMS.register("charge_snowball",
            () -> new ChargeSnowballItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> ARENA_ELYTRA = ITEMS.register("arena_elytra",
            () -> new ArenaElytraItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> HOST_START_ITEM = ITEMS.register("host_start_item",
            () -> new HostControlItem(HostControlItem.Action.START_MATCH, new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> HOST_MAP_SELECTOR = ITEMS.register("host_map_selector",
            () -> new HostControlItem(HostControlItem.Action.CYCLE_MAP, new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> ARENA_HANDBOOK = ITEMS.register("arena_handbook",
            () -> new ArenaHandbookItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> MYSTERY_DROP_ICON = ITEMS.register("mystery_drop_icon",
            () -> new Item(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<CreativeModeTab> ARENA_TAB = CREATIVE_TABS.register("arena_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.snowballarena"))
                    .icon(() -> new ItemStack(INFINITE_SNOWBALL.get()))
                    .displayItems((params, output) -> {
                        output.accept(INFINITE_SNOWBALL.get());
                        output.accept(MYSTERY_FIREWORK.get());
                        output.accept(GIANT_TNT.get());
                        output.accept(ARENA_ENDER_PEARL.get());
                        output.accept(SKY_TOTEM.get());
                        output.accept(EXPLOSIVE_SNOWBALL_BUFF.get());
                        output.accept(SKY_LADDER.get());
                        output.accept(CHARGE_SNOWBALL.get());
                        output.accept(ARENA_ELYTRA.get());
                        output.accept(HOST_START_ITEM.get());
                        output.accept(HOST_MAP_SELECTOR.get());
                        output.accept(ARENA_HANDBOOK.get());
                    })
                    .build());

    private ModItems() {
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        CREATIVE_TABS.register(bus);
    }
}
