package com.snowballarena.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.snowballarena.game.ArenaConfig;
import com.snowballarena.game.ArenaGameManager;
import com.snowballarena.game.PowerUpType;
import com.snowballarena.map.ArenaMapType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;

public final class SnowballCommands {
    private SnowballCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        for (String root : new String[]{"sb", "snowball"}) {
            dispatcher.register(Commands.literal(root)
                    .executes(ctx -> {
                        ctx.getSource().sendSuccess(() -> Component.literal(
                                "§b[空岛雪球指令] §f/sb start [地图] §7| §f/sb stop §7| §f/sb lobby §7| §f/sb maps §7| §f/sb give <道具> §7| §f/sb config ..."), false);
                        return 1;
                    })
                    .then(Commands.literal("start")
                            .requires(SnowballCommands::isHostOrOp)
                            .executes(ctx -> {
                                ServerPlayer sender = ctx.getSource().getPlayer();
                                boolean ok = ArenaGameManager.get(ctx.getSource().getServer()).startMatch(sender, null);
                                return ok ? 1 : 0;
                            })
                            .then(Commands.argument("map", StringArgumentType.word())
                                    .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                            Arrays.stream(ArenaMapType.values()).map(ArenaMapType::getId), builder))
                                    .executes(ctx -> {
                                        String mapId = StringArgumentType.getString(ctx, "map");
                                        ArenaMapType type = ArenaMapType.byId(mapId).orElse(null);
                                        if (type == null) {
                                            ctx.getSource().sendFailure(Component.literal("§c未知地图ID：" + mapId + "，可用 /sb maps 查看"));
                                            return 0;
                                        }
                                        ServerPlayer sender = ctx.getSource().getPlayer();
                                        boolean ok = ArenaGameManager.get(ctx.getSource().getServer()).startMatch(sender, type);
                                        return ok ? 1 : 0;
                                    })))
                    .then(Commands.literal("stop")
                            .requires(SnowballCommands::isHostOrOp)
                            .executes(ctx -> {
                                ArenaGameManager.get(ctx.getSource().getServer())
                                        .stopMatchAndReturnToLobby(ctx.getSource().getPlayer());
                                return 1;
                            }))
                    .then(Commands.literal("lobby")
                            .executes(ctx -> {
                                ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                ArenaGameManager mgr = ArenaGameManager.get(ctx.getSource().getServer());
                                if (mgr.getPhase() == ArenaGameManager.Phase.LOBBY) {
                                    mgr.sendToLobby(sp);
                                    return 1;
                                }
                                if (isHostOrOp(ctx.getSource())) {
                                    mgr.stopMatchAndReturnToLobby(sp);
                                    return 1;
                                }
                                ctx.getSource().sendFailure(Component.literal("§c对局正在进行中，仅房主可强制返回大厅。"));
                                return 0;
                            }))
                    .then(Commands.literal("maps")
                            .executes(ctx -> {
                                ctx.getSource().sendSuccess(() -> Component.literal("§b=== 空岛雪球内置地图池 ==="), false);
                                for (ArenaMapType map : ArenaMapType.values()) {
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "§e" + map.getId() + " §7- §b" + map.getDisplayName() + " §8(" + map.getSubtitle() + ")"), false);
                                }
                                return 1;
                            }))
                    .then(Commands.literal("give")
                            .requires(SnowballCommands::isHostOrOp)
                            .then(Commands.argument("powerup", StringArgumentType.word())
                                    .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                            Arrays.stream(PowerUpType.values()).map(PowerUpType::getId), builder))
                                    .executes(ctx -> {
                                        ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                        String id = StringArgumentType.getString(ctx, "powerup");
                                        PowerUpType type = PowerUpType.byId(id);
                                        if (type == null) {
                                            ctx.getSource().sendFailure(Component.literal("§c未知道具ID：" + id));
                                            return 0;
                                        }
                                        ArenaGameManager.get(ctx.getSource().getServer()).givePowerUpToPlayer(sp, type);
                                        return 1;
                                    })))
                    .then(Commands.literal("config")
                            .requires(SnowballCommands::isHostOrOp)
                            .then(Commands.literal("fireRate")
                                    .then(Commands.argument("rate", IntegerArgumentType.integer(1, 20))
                                            .executes(ctx -> {
                                                int rate = IntegerArgumentType.getInteger(ctx, "rate");
                                                ArenaConfig cfg = ArenaGameManager.get(ctx.getSource().getServer()).getConfig();
                                                cfg.fireRatePerSecond = rate;
                                                ctx.getSource().sendSuccess(() -> Component.literal("§a已设置雪球射速为 §e" + rate + " 次/秒"), true);
                                                return 1;
                                            })))
                            .then(Commands.literal("pellets")
                                    .then(Commands.argument("count", IntegerArgumentType.integer(1, 12))
                                            .executes(ctx -> {
                                                int cnt = IntegerArgumentType.getInteger(ctx, "count");
                                                ArenaConfig cfg = ArenaGameManager.get(ctx.getSource().getServer()).getConfig();
                                                cfg.snowballPelletCount = cnt;
                                                ctx.getSource().sendSuccess(() -> Component.literal("§a已设置单次散射雪球数量为 §e" + cnt + " 发"), true);
                                                return 1;
                                            })))
                            .then(Commands.literal("snowballSpeed")
                                    .then(Commands.argument("speed", FloatArgumentType.floatArg(1.0F, 5.0F))
                                            .executes(ctx -> {
                                                float spd = FloatArgumentType.getFloat(ctx, "speed");
                                                ArenaConfig cfg = ArenaGameManager.get(ctx.getSource().getServer()).getConfig();
                                                cfg.snowballSpeed = spd;
                                                ctx.getSource().sendSuccess(() -> Component.literal("§a已设置雪球飞行速度为 §e" + spd), true);
                                                return 1;
                                            })))
                            .then(Commands.literal("fireworkSpeed")
                                    .then(Commands.argument("vy", DoubleArgumentType.doubleArg(0.6, 2.2))
                                            .executes(ctx -> {
                                                double vy = DoubleArgumentType.getDouble(ctx, "vy");
                                                ArenaConfig cfg = ArenaGameManager.get(ctx.getSource().getServer()).getConfig();
                                                cfg.fireworkThrustVy = vy;
                                                ctx.getSource().sendSuccess(() -> Component.literal("§a已设置烟花攀升速度为 §e" + vy), true);
                                                return 1;
                                            })))
                            .then(Commands.literal("soloPractice")
                                    .then(Commands.argument("enabled", IntegerArgumentType.integer(0, 1))
                                            .executes(ctx -> {
                                                boolean en = IntegerArgumentType.getInteger(ctx, "enabled") == 1;
                                                ArenaConfig cfg = ArenaGameManager.get(ctx.getSource().getServer()).getConfig();
                                                cfg.allowSoloPractice = en;
                                                ctx.getSource().sendSuccess(() -> Component.literal("§a单人练习模式已" + (en ? "开启" : "关闭")), true);
                                                return 1;
                                            })))
                            .then(Commands.literal("dropRate")
                                    .then(Commands.argument("multiplier", DoubleArgumentType.doubleArg(0.5, 12.0))
                                            .executes(ctx -> {
                                                double mult = DoubleArgumentType.getDouble(ctx, "multiplier");
                                                ArenaConfig cfg = ArenaGameManager.get(ctx.getSource().getServer()).getConfig();
                                                cfg.airDropMultiplier = mult;
                                                ctx.getSource().sendSuccess(() -> Component.literal("§a已设置空投倍率系数为 §e" + mult), true);
                                                return 1;
                                            })))
                            .then(Commands.literal("dropPreset")
                                    .then(Commands.argument("preset", StringArgumentType.word())
                                            .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                                    Arrays.asList("low", "normal", "high", "chaos"), builder))
                                            .executes(ctx -> {
                                                String preset = StringArgumentType.getString(ctx, "preset").toLowerCase();
                                                ArenaConfig cfg = ArenaGameManager.get(ctx.getSource().getServer()).getConfig();
                                                switch (preset) {
                                                    case "low" -> {
                                                        cfg.airDropMultiplier = 1.0;
                                                        cfg.minAirDropsFirstThreeMinutes = 3;
                                                        cfg.overtimeAirDropIntervalTicks = 600;
                                                    }
                                                    case "normal" -> {
                                                        cfg.airDropMultiplier = 1.8;
                                                        cfg.minAirDropsFirstThreeMinutes = 5;
                                                        cfg.overtimeAirDropIntervalTicks = 480;
                                                    }
                                                    case "high" -> {
                                                        cfg.airDropMultiplier = 3.0;
                                                        cfg.minAirDropsFirstThreeMinutes = 8;
                                                        cfg.overtimeAirDropIntervalTicks = 300;
                                                    }
                                                    case "chaos" -> {
                                                        cfg.airDropMultiplier = 4.5;
                                                        cfg.minAirDropsFirstThreeMinutes = 12;
                                                        cfg.overtimeAirDropIntervalTicks = 200;
                                                    }
                                                    default -> {
                                                        ctx.getSource().sendFailure(Component.literal("§c可选预设：low / normal / high / chaos"));
                                                        return 0;
                                                    }
                                                }
                                                ctx.getSource().sendSuccess(() -> Component.literal(
                                                        "§a已切换空投频率预设 §e[" + preset + "] §7(倍率=" + cfg.airDropMultiplier
                                                                + ", 前3分钟保底=" + cfg.minAirDropsFirstThreeMinutes
                                                                + ", 加时间隔=" + (cfg.overtimeAirDropIntervalTicks / 20) + "s)"), true);
                                                return 1;
                                            })))
                            .then(Commands.literal("minDrops")
                                    .then(Commands.argument("count", IntegerArgumentType.integer(1, 20))
                                            .executes(ctx -> {
                                                int cnt = IntegerArgumentType.getInteger(ctx, "count");
                                                ArenaGameManager.get(ctx.getSource().getServer()).getConfig().minAirDropsFirstThreeMinutes = cnt;
                                                ctx.getSource().sendSuccess(() -> Component.literal("§a已设置前 3 分钟保底空投数为 §e" + cnt), true);
                                                return 1;
                                            })))
                            .then(Commands.literal("overtimeDropSec")
                                    .then(Commands.argument("seconds", IntegerArgumentType.integer(8, 60))
                                            .executes(ctx -> {
                                                int sec = IntegerArgumentType.getInteger(ctx, "seconds");
                                                ArenaGameManager.get(ctx.getSource().getServer()).getConfig().overtimeAirDropIntervalTicks = sec * 20;
                                                ctx.getSource().sendSuccess(() -> Component.literal("§a已设置 3 分钟后空投间隔为 §e" + sec + " 秒"), true);
                                                return 1;
                                            })))
                            .then(Commands.literal("integrity")
                                    .then(Commands.argument("percent", IntegerArgumentType.integer(35, 100))
                                            .executes(ctx -> {
                                                int pct = IntegerArgumentType.getInteger(ctx, "percent");
                                                ArenaGameManager.get(ctx.getSource().getServer()).getConfig().initialMapIntegrityPercent = pct;
                                                ctx.getSource().sendSuccess(() -> Component.literal(
                                                        "§a已设置开局地图完整度为 §e" + pct + "% §7(100%=默认完整地图，65%=遗迹残破)"), true);
                                                return 1;
                                            }))))
            );
        }
    }

    private static boolean isHostOrOp(CommandSourceStack source) {
        if (source.hasPermission(2)) {
            return true;
        }
        MinecraftServer server = source.getServer();
        if (source.getEntity() instanceof ServerPlayer sp) {
            return server.isSingleplayerOwner(sp.getGameProfile());
        }
        return false;
    }
}
