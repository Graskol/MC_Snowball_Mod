package com.snowballarena.map;

import com.snowballarena.registry.ModDimensions;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;

public enum ArenaMapType {
    SNOWBALL(
            "snowball",
            "巨型雪球空岛",
            "内部藏有圆环通道的巨大立体雪球",
            ModDimensions.ARENA,
            6000L,
            false,
            88,
            100,
            GiantSnowballMap::build
    ),
    GLACIER(
            "glacier",
            "极寒浮冰群岛",
            "漫天风雪与极速打滑冰面的裂隙跳跃战",
            ModDimensions.ARENA_SNOW,
            6000L,
            true,
            88,
            100,
            FrozenGlacierMap::build
    ),
    NEON(
            "neon",
            "霓虹云端群塔",
            "璀璨星空下的多层级高速极限跑酷",
            ModDimensions.ARENA,
            18000L,
            false,
            88,
            100,
            NeonSkylineMap::build
    ),
    MAYA(
            "maya",
            "空中玛雅遗迹",
            "四面登顶金字塔与空中雨林树冠穿行",
            ModDimensions.ARENA,
            3500L,
            false,
            88,
            100,
            SkyMayaTempleMap::build
    ),
    HOURGLASS(
            "hourglass",
            "色彩沙漏奇观",
            "31层1:1全谱倒金字塔封顶牢笼 × 2×2命令核心 × 下层混沌迷阵",
            ModDimensions.ARENA,
            6000L,
            false,
            88,
            100,
            ColorHourglassMap::build
    ),
    STEAMPUNK(
            "steampunk",
            "蒸汽齿轮浮城",
            "巨型黄铜咬合齿轮阵与双持停泊飞艇的空中船坞战",
            ModDimensions.ARENA,
            1000L,
            false,
            88,
            100,
            SteampunkAirshipMap::build
    ),
    BABEL(
            "babel",
            "通天螺旋巴别塔",
            "75格高空悬空花园 × 2.5圈螺旋大道 × 贯穿中空的黄金穹顶塔",
            ModDimensions.ARENA,
            3000L,
            false,
            88,
            100,
            BabelSpiralTowerMap::build
    ),
    PAGODA(
            "pagoda",
            "云海九重琉璃塔",
            "九层飞檐雕梁灯笼天井 × 四方仙鹤浮亭纵深高低差乱斗",
            ModDimensions.ARENA,
            13200L,
            false,
            88,
            100,
            NineTierPagodaMap::build
    ),
    HELIX(
            "helix",
            "逆界晶穹双螺旋",
            "75格紫晶与寒冰双螺旋天梯交织 × 五重星环悬空决战地",
            ModDimensions.ARENA,
            18000L,
            false,
            88,
            100,
            CrystalHelixSpireMap::build
    );

    private final String id;
    private final String displayName;
    private final String subtitle;
    private final ResourceKey<Level> dimension;
    private final long dayTime;
    private final boolean raining;
    private final int deathY;
    private final int baseY;
    private final Supplier<MapBlueprint> builder;
    private volatile MapBlueprint cachedBlueprint;

    ArenaMapType(
            String id,
            String displayName,
            String subtitle,
            ResourceKey<Level> dimension,
            long dayTime,
            boolean raining,
            int deathY,
            int baseY,
            Supplier<MapBlueprint> builder
    ) {
        this.id = id;
        this.displayName = displayName;
        this.subtitle = subtitle;
        this.dimension = dimension;
        this.dayTime = dayTime;
        this.raining = raining;
        this.deathY = deathY;
        this.baseY = baseY;
        this.builder = builder;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getSubtitle() {
        return subtitle;
    }

    public ResourceKey<Level> getDimension() {
        return dimension;
    }

    public long getDayTime() {
        return dayTime;
    }

    public boolean isRaining() {
        return raining;
    }

    public int getDeathY() {
        return deathY;
    }

    public int getBaseY() {
        return baseY;
    }

    public MapBlueprint buildBlueprint() {
        MapBlueprint bp = this.cachedBlueprint;
        if (bp == null) {
            bp = builder.get();
            bp.compile();
            this.cachedBlueprint = bp;
        }
        return bp;
    }

    public ArenaMapType next() {
        ArenaMapType[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    public static Optional<ArenaMapType> byId(String id) {
        if (id == null) {
            return Optional.empty();
        }
        String norm = id.trim().toLowerCase(Locale.ROOT);
        for (ArenaMapType type : values()) {
            if (type.id.equals(norm)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
