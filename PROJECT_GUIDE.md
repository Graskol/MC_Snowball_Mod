# Snowball Sky Arena (`snowballarena`) 开发手册与防踩坑备忘录

> 本手册基于当前稳定联机版仓库状态整理，既用于日常查阅参数与架构，也可在扩展为“自用小游戏集合”时作为新对话与重设计的权威参考。
> 核心永久规范见同级目录 [`AGENTS.md`](AGENTS.md)。

---

## 1. 项目概况与构建命令

| 项目属性 | 当前值 |
| --- | --- |
| Mod ID / 名称 | `snowballarena` / `Snowball Sky Arena` |
| 游戏与加载器版本 | Minecraft `1.20.2` · Forge `48.1.0` · Mojang `official` mappings |
| Java / 测试框架 | JDK `17`（`C:\Users\17610\AppData\Local\Programs\jdk-17`）· JUnit Jupiter `5.10.1` |
| Gradle Daemon | 关闭（`org.gradle.daemon=false`，JVM `-Xmx3G`） |
| 协议版本 | `ModNetwork.PROTOCOL_VERSION = 5`（严格匹配：`Channel.VersionTest.exact(5)`） |
| 发布构建产物 | `build/libs/snowballarena-1.0.0.jar`（已通过 `reobfJar` SRG 重混淆） |

### 常用 PowerShell 5.1 命令

1. **全量单元测试 + 编译 + 重混淆打包**：
   ```powershell
   $env:JAVA_HOME='C:\Users\17610\AppData\Local\Programs\jdk-17'; $env:PATH="$env:JAVA_HOME\bin;$env:PATH"; .\gradlew.bat test build --console=plain
   ```
2. **查看单元测试报告**（确认 `failures="0" errors="0" skipped="0"`）：
   ```powershell
   Get-Content build\test-results\test\TEST-com.snowballarena.MapAndMathVerificationTest.xml
   ```
3. **核查最终 JAR 的混淆字节码**（例如确认发包器或 SRG 映射正常）：
   ```powershell
   $javap = 'C:\Users\17610\AppData\Local\Programs\jdk-17\bin\javap.exe'
   & $javap -c -p -cp 'build\libs\snowballarena-1.0.0.jar' com.snowballarena.network.ModNetwork
   ```

> 注意：Windows PowerShell 5.1 不支持 `&&` / `||`，多命令请使用 `;`；递归搜索源码请用 `Get-ChildItem -Path src -Recurse -Filter *.java | Select-String ...`。

---

## 2. 当前代码结构与核心系统地图

### 2.1 包结构总览（63 个 Java 类 + 1 个 JUnit 测试类）

| 包路径 | 核心类 | 职责说明 |
| --- | --- | --- |
| `com.snowballarena` | `SnowballArenaMod` | 模组入口：注册物品、实体、监听 `FMLCommonSetupEvent` 并通过 `enqueueWork(ModNetwork::register)` 注册网络包 |
| `...registry` | `ModItems`, `ModEntities`, `ModDimensions` | 注册 13 个物品 + 1 个创造标签页、4 个实体、2 个维度键（`arena` / `arena_snow`） |
| `...network` | `ModNetwork` + 7 个数据包类 | `SimpleChannel`（`snowballarena:main` v5）及全量 S2C/C2S 封包定义 |
| `...game` | `ArenaGameManager`, `ArenaEvents`, `ArenaConfig`, `ArenaPlayerState`, `PowerUpType`, `ServerVolleyPool`, `SnowballBallistics`, `CoyoteJumpLogic` | 核心状态机（大厅/倒计时/对局/结算）、事件拦截、可调参数、玩家状态、道具池、虚拟雪球弹道池、土狼跳状态机 |
| `...world` | `FastBlockPlacer`, `BatchBlockBreaker`, `PackedBlockPool` | 高吞吐直接写区块区段建图/清场引擎、合并爆炸破坏与壳层分帧队列、O(1) 存活方块坐标池 |
| `...map` | `ArenaMapType`, `MapBlueprint`, `LobbyBuilder`, `MapDetailHelper`, `RafeldSculptureBuilder` + 9 张地图生成器 | 预编译缓存 `MapBlueprint`、天空观测站大厅、9 张特色空岛地图 |
| `...item` | `InfiniteSnowballItem`, `MysteryFireworkItem`, `GiantTntItem`, `ArenaEnderPearlItem`, `SkyTotemItem`, `ExplosiveSnowballBuffItem`, `SkyLadderItem`, `ChargeSnowballItem`, `ArenaElytraItem`, `HostControlItem`, `ArenaHandbookItem` | 雪球铲、6 种可消耗/定时道具、苍穹不死图腾、房主控制道具、玩法手册 |
| `...entity` | `AirDropEntity`, `GiantTntEntity`, `ArenaSnowballEntity`, `ArenaEnderPearlEntity` | 补给空投、巨型 TNT、备用雪球实体、空间末影珍珠 |
| `...client` | `ClientEvents`, `ClientForgeEvents`, `ClientArenaState`, `ClientVolleyPool`, `ClientEffectHandler`, `ArenaHudOverlay`, `ArenaHandbookScreen`, `ClientScreenHooks`, `AirDropEntityRenderer`, `GiantTntEntityRenderer` | 按键（默认 `R` 回检查点）、HUD 覆盖层、虚拟雪球客户端粒子渲染、手册 GUI、断连重置 |
| `...command` | `SnowballCommands` | `/sb`（别名 `/snowball`）全部运维与调参指令 |
| `resources/data/snowballarena` | `dimension/arena.json`, `dimension/arena_snow.json`, `dimension_type/arena_type.json` | 虚空平坦世界维度与天气/天空光配置（`min_y = -64, height = 384`） |
| `src/test/...` | `MapAndMathVerificationTest` | 6 组核心测试：9 张地图规模与安全、弹道/叠加/补给、性能优化结构、7 个网络包往返与缓冲区隔离、大厅检查点/铁轨、色彩沙漏奇观校验 |

### 2.2 网络协议清单（`ModNetwork`，`PROTOCOL_VERSION = 5`）

| ID | 方向 | 数据包类名 | 职责说明 |
| --- | --- | --- | --- |
| `0` | S2C (`PLAY_TO_CLIENT`) | `SyncPlayerStatePacket` | 同步阶段、地图名、存活/总人数、时长、地图剩余百分比、倒计时、各 Buff 剩余与最大 ticks、图腾、胜者名、飞行 TNT 状态 |
| `1` | S2C (`PLAY_TO_CLIENT`) | `ArenaEffectPacket` | 紧凑特效包：雪球碎块 `0`、TNT 爆炸 `1`、烟花喷射 `2`、图腾救主 `3`、空投落地 `4`、土狼跳 `5` |
| `2` | C2S (`PLAY_TO_SERVER`) | `LobbyCheckpointPacket` | 大厅按下检查点键（默认 `R`）传回最近检查点 |
| `3` | C2S (`PLAY_TO_SERVER`) | `FireSnowballPacket` | 客户端按住右键连射或释放蓄力雪暴（`chargeTicks`） |
| `4` | C2S (`PLAY_TO_SERVER`) | `DetonateTntPacket` | 右键凌空引爆玩家当前飞行中的巨型 TNT |
| `5` | S2C (`PLAY_TO_CLIENT`) | `SnowballVolleyPacket` | 单包广播整轮散射（`origin/yaw/pitch/speed/pelletCount/seed/flags`），双端按确定性随机种子各自模拟弹道，替代数百实体包 |
| `6` | C2S (`PLAY_TO_SERVER`) | `CoyoteJumpPacket` | 客户端触发土狼跳后通知服务端记录冷却与广播特效/音效 |

### 2.3 维度与坐标分区规则

1. **大厅区（`snowballarena:arena`）**：
   - 出生点 `LobbyBuilder.SPAWN_POS = (0, 101, 250)`，建造/清理范围 `(-82, 82, 171) .. (96, 156, 384)`。
   - 包含四向天门：北门双路线 10 检查点跑酷（含第 8 关矿车 `MINECART_STATION = (24, 116, 274)`）、南门蓝冰划船赛道、西门鞘翅滑翔与烟花补给箱、东门“Rafeld”云端观景台。
2. **竞技场区（`snowballarena:arena` 与 `snowballarena:arena_snow`）**：
   - 中心 `(0, 100, 0)`，冷清理范围为 `[-62..62, y=92..180, -62..62]`。
   - **安全防侵占边界**：任何动态方块生成（末影珍珠落脚平台、通天木阶）均限制在 `wz <= 165`，确保绝不会侵入大厅 `z >= 171` 区域。
   - `snowballarena:arena_snow` 使用 `minecraft:snowy_plains` 生物群系，供 `GLACIER` 地图表现降雪天气。

### 2.4 当前“空岛雪球”玩法与平衡基线

- **9 张内置地图**（`ArenaMapType`）：
  - 普通尺度：`snowball`（巨型雪球空岛）、`glacier`（极寒浮冰群岛 · 雪地雨雪天）、`neon`（霓虹云端群塔 · 午夜）、`maya`（空中玛雅遗迹）、`steampunk`（蒸汽齿轮浮城）
  - 垂直高差/特殊尺度：`hourglass`（色彩沙漏奇观）、`babel`（通天螺旋巴别塔）、`pagoda`（云海九重琉璃塔）、`helix`（逆界晶穹双螺旋）
- **现役 8 个道具与权重**（`PowerUpType`，`NIGHTMARE` / `HYPER_BOOST` / `SELF_RESTRAINT` 已在早期版本下架）：
  - `FIREWORK`（权重 `34`，隐藏 3~6 次使用）
  - `GIANT_TNT`（权重 `18`，可在空中按右键提前引爆，自爆倍率混沌弹射 + 壳层分帧爆破）
  - `ENDER_PEARL`（权重 `16`，一次给 2~5 颗，落地自动铺出端石安全平台）
  - `EXPLOSIVE_SNOWBALL`（权重 `16`，3×3×3 爆破雪球状态）
  - `CHARGE_VOLLEY`（权重 `14`，蓄力释放最多 125 发雪暴）
  - `SKY_LADDER`（权重 `14`，从脚下支持方块起建 36 阶 7×7 螺旋木梯，开局同步造前 3 阶）
  - `ARENA_ELYTRA`（权重 `12`，临时鞘翅自动穿戴与限时卸下）
  - `SKY_TOTEM`（权重 `10`，唯一锁定在第 9 格/槽位 `8`，虚空坠落自动回高空救主）
- **核心默认参数**（`ArenaConfig` 与 `CoyoteJumpLogic`）：
  - 主武器：`§b§l雪球铲`（`InfiniteSnowballItem`），默认 `fireRatePerSecond = 10`（2 ticks 冷却）、每次 `snowballPelletCount = 3` 发散弹；
  - 土狼跳（`CoyoteJumpLogic`）：离开支撑方块后 `5` ticks 宽限窗口、触发后 `10` ticks 冷却、仅当 `vy <= 0.08`（`MAX_ARM_VY`）且 `vy >= -0.50` 时激活，彻底杜绝平地二段跳作弊；
  - 定时补给：每 `600 ticks`（30s）静默发放 1 件随机道具，当地图存活方块百分比降到 `<= 60%` 时，每次发放后间隔 `+200 ticks`（+10s）；
  - 开局地图完整度：`initialMapIntegrityPercent = 100`（完整地图，可用 `/sb config integrity <35..100>` 开启遗迹残破模式）；
  - 联机容错：`LOGIN_TELEPORT_DELAY_TICKS = 6`、`RECONNECT_GRACE_TICKS = 300`（15s 重连宽限）。
- **`/sb`（别名 `/snowball`）指令汇总**（`SnowballCommands`）：
  - 基础：`/sb`、`/sb start [map]`、`/sb stop`、`/sb lobby`、`/sb maps`、`/sb give <powerup>`
  - 调参（`/sb config ...`）：`fireRate <1..20>`、`pellets <1..12>`、`snowballSpeed <1.0..5.0>`、`fireworkSpeed <0.6..2.2>`、`soloPractice <0|1>`、`dropRate <0.5..12.0>`、`dropPreset <low|normal|high|chaos>`、`minDrops <1..20>`、`overtimeDropSec <8..60>`、`integrity <35..100>`。

---

## 3. 踩坑记录与防复发规范

### 坑 1（最严重）：Forge 1.20.2-48.1.0 整合服下共用 `FriendlyByteBuf` 导致断连与“解码器比编码器长/短”
- **当时现象**：房主（PCL 开局域网 + NATGo）正常，远程同学一进入或开局发射雪球/同步状态时秒退，部分同学客户端报 `DecoderException`（“解码器/编码器长度不匹配”或字符串缓冲区长度异常），直接触发 1 人留场误判胜利。
- **根本原因（字节码实证）**：
  - Forge `1.20.2-48.1.0` 中，`PacketDistributor.DIMENSION` 与 `PacketDistributor.ALL` 只会调一次 `toBuffer(msg)`，创建**同一个** `ClientboundCustomPayloadPacket(new DiscardedPayload(id, sharedBuf))` 广播给所有人。
  - 房主本机走内存 `LocalChannel`，绕过网络序列化，由 `ForgeHooks.onCustomPayload -> getInternalData()` 直接拿着 `sharedBuf` 解码，把 `sharedBuf.readerIndex` 原地推进到末尾（或中间）。
  - 远程同学的 Netty IO 线程随后执行 `DiscardedPayload.write()` -> `out.writeBytes(this.data.slice())`，于是发出 **0 字节空包** 或 **半截错位字节流**，远程端解码瞬间崩溃断开。
- **永久规范**：
  - 绝对禁止再用 `PacketDistributor.DIMENSION` / `PacketDistributor.ALL`；
  - 全部 S2C 广播通过 `ModNetwork.sendToPlayer` / `sendToDimension` / `sendToAll` **按玩家循环逐一发送**，让每位玩家拥有独立的 `Packet` 与 `FriendlyByteBuf`；
  - 任何包字段改动必须同步提升 `ModNetwork.PROTOCOL_VERSION` 并在 `MapAndMathVerificationTest` 补充 `readableBytes() == 0` 测试。

### 坑 2：区块/光照数据包共用 + 与 MC 1.20.2 `PlayerChunkSender` 撞车 + 调色板未加锁
- **原因与症状**：
  - 早期 `FastBlockPlacer.tickDelayedLightSync` 在房主（`ClientPacketListener.readSectionList` 直接包进 `DataLayer`）和远程玩家之间共享区块/光照包对象；
  - 建图/清场后即使原版 MC 1.20.2 的 `PlayerChunkSender` 还没把区块发出去，仍额外塞大量手动全区块包；
  - 批量写 `LevelChunkSection.setBlockState(..., false)` 时未调用 `section.acquire()` / `release()`。
- **永久规范**：
  - `FastBlockPlacer` 与 `BatchBlockBreaker` 必须跳过 `player.hasDisconnected()` 以及 `player.connection.chunkSender.isPending(chunkLong)`；
  - 区块包和光照包按玩家分别 `new`，并维持 `MAX_CHUNKS_SYNC_PER_TICK = 4`、`MAX_LIGHT_SYNC_PER_TICK = 4` 限流；
  - 批量区块写入必须加 `section.acquire(); try { ... } finally { section.release(); }`。

### 坑 3：PCL + NATGo “无效会话”与跨端瞬断秒判胜利
- **关于“无效会话（Invalid Session）”**：已逐类审计全套 JAR，`snowballarena` 不含任何 Mixin 或登录拦截逻辑。PCL + NATGo 内网穿透在 MC 1.20.2 下，如果房主以正版在线模式开局域网（`IntegratedServer.setUsesAuthentication(true)`）而同学端侧未走一致账号会话，或启动器侧隧道标识为公网服务器（`isLan() == false`），就会触发原版/PCL 会话校验提示。此问题通过联机账号设置或 PCL/正版认证排查，切勿尝试篡改玩家认证流程。
- **关于刚进游戏瞬间断线导致“房主直接获胜”**：
  - 保留 `LOGIN_TELEPORT_DELAY_TICKS = 6`（进服 300ms 后再执行大厅/观战/重连传送），延迟期内不对其推 `broadcastSyncAll()`；
  - 保留 `RECONNECT_GRACE_TICKS = 300`（15s 重连宽限期）与 `shouldDeclareVictory` 中的宽限名额计算，断线重连时通过 `disconnectedGrace` 恢复存活状态与位置；
  - 退房时由 `ClientForgeEvents.onClientLoggingOut` 调用 `ClientArenaState.reset()` 清理残余 `phaseOrdinal`，防止二次进服误判仍在上一局阶段。

### 坑 4：开局 3 秒锁定鼠标鬼畜
- **原因**：如果在倒计时每 tick 直接 `teleportTo` 或发全量绝对朝向包，会把客户端刚转动的鼠标俯仰/偏航角拉回，造成视角高频鬼畜。
- **永久规范**：倒计时锁定位置时，服务端通过 `player.connection.teleport(x, y, z, player.getYRot(), player.getXRot(), RelativeMovement.ROTATION)`，配合 `MovementInputUpdateEvent` 仅归零 WASD/跳跃，保证玩家可以丝滑转头观察四周。

### 坑 5：通天木阶脚下悬空生成
- **原因**：原实现从玩家上方起阶，且异步分批生成，空中触发容易踩空。
- **永久规范**：使用 `SkyLadderItem.resolveFootBlockY(...)` 在玩家脚下支撑方块对齐起点 `2×2` 落脚平台，并在使用当 tick 同步造完前 3 阶，同时将垂直速度钳零且防穿模抬升到 `footBlockY + 1.02`。

### 坑 6：双端类加载污染、混淆失效与版本混用
- **类污染**：服务端或公共类绝对不能导入 `net.minecraft.client.*`，否则部署到独立服务端（Dedicated Server）或跨端调用时会 `NoClassDefFoundError`。
- **混淆失效**：必须分发经过 Gradle `build`（自动触发 `reobfJar`）后的 `build/libs/snowballarena-1.0.0.jar`，不要拿未混淆的临时 JAR 测试。
- **版本混用**：`ModNetwork` 采用严格协议版本校验，且若多人目录存在旧版 JAR，必定产生编解码字段错位。**联机前务必确认房主与所有同学 `mods/` 下 JAR 完全一致**。

### 坑 7：对局体验偏好
- 用户明确要求删除局内多余聊天框刷屏文字：战斗中不要往 Chat 发送公告/提示，统一走 Title / Subtitle / HUD / 音效 / 粒子。

---

## 4. 升级为「自用小游戏集合」的架构演进蓝图

目前大部分对局控制都集中在 `ArenaGameManager`（约 2300 行），后续如果要扩展第 2、第 3 个小游戏，强烈建议分**两步走**，避免代码耦合失控：

### 阶段 A：在下一个新对话先“搭公共底座”（不急着加第 2 个玩法）

目标：把 `ArenaGameManager` 拆成「**公共大厅与主机引擎** + **可插拔玩法接口**」，先让**空岛雪球**以第 1 个玩法平滑迁入且手感、数值、单测零退化。

1. **抽象公共基础能力（所有小游戏复用）**：
   - 统一主状态机：`LOBBY -> COUNTDOWN -> RUNNING -> CELEBRATING`；
   - 统一 `PLAYER` 级联机基础设施：`pendingLoginTeleports`（进服延迟传送）、`disconnectedGrace`（15s 重连宽限）、胜负/平局通用结束流程；
   - 统一世界引擎：`FastBlockPlacer`、`BatchBlockBreaker`、`PackedBlockPool`、`MapBlueprint`；
   - 统一客户端外壳：`ClientArenaState`、`ArenaHudOverlay`（通用头部信息条：当前玩法名、地图、人数、倒计时/计时 + 玩法自定义副条）。
2. **定义 `MinigameMode` 接口（核心扩展点）**：
   - 基本信息：`getModeId()`、`getDisplayName()`、`getDefaultCooldownSeconds()`、可选地图池；
   - 生命周期钩子：`onMatchPrepare()`、`onMatchStart()`、`onCountdownTick()`、`onRunningTick()`、`onPlayerReconnect()`、`onPlayerEliminated()`、`checkWinCondition()`、`onMatchCleanup()`；
   - 交互扩展：物品使用/数据包回调分发（例如雪球的 `FireSnowballPacket`、`CoyoteJumpPacket` 仅路由到雪球模式）。
3. **改造大厅控制与包协议**：
   - 房主热键栏增加**切换小游戏玩法**（或复用/扩展控制道具与 `/sb mode <id>` 指令）；
   - `SyncPlayerStatePacket` 补充 `modeId`（或复用规范化字段）并递增 `PROTOCOL_VERSION`，同步更新客户端 HUD 与图鉴手册页签。

### 阶段 B：每开发一个新小游戏，单开一个新对话按清单接入

1. **策划玩法规则**：用 `/grill-me` 或 `/plan` 先敲定目标、胜负条件、地图大小、核心交互与道具。
2. **确认空间分区**：
   - 严格避开大厅坐标 `snowballarena:arena` 的 `(0, 100, 250)`（`z: 171..384`）；
   - 若新玩法需要不同物理特性（比如夜视、封闭房间、无天光、下雪、自定义生物群系），在 `resources/data/snowballarena/dimension/` 新增独立维度 JSON 并在 `ModDimensions` 注册。
3. **注册资源与双端隔离**：
   - 新增物品/实体/创意标签与 `zh_cn.json` / `en_us.json`、item model json；
   - 客户端渲染器和按键只放在 `com.snowballarena.client.*`（并标注 `Dist.CLIENT`）。
4. **网络协议升级**：
   - 如新增或调整包字段，必须在 `ModNetwork` 追加独立 ID 并递增 `PROTOCOL_VERSION`；
   - 继续严守逐玩家发包、`writeUtf` 限长、登录态/断连判断、`ClientPlayerNetworkEvent.LoggingOut` 状态清理。
5. **补齐测试并全量验收**：
   - 在 `MapAndMathVerificationTest` 添加新地图坐标/安全校验、核心数值逻辑测试及新网络包往返断言（`buf.readableBytes() == 0`）；
   - 跑通 `gradlew.bat test build --console=plain`，并将新 `build/libs/snowballarena-<version>.jar`（`gradle.properties` 中 `mod_version` 按 `1.N.X` 同步递增）分发给所有联机同学验证。

---

## 5. 发布与测试前自检清单

- [ ] 本次修改涉及的所有测试在 `TEST-com.snowballarena.MapAndMathVerificationTest.xml` 中全部通过（`failures="0" errors="0" skipped="0"`）。
- [ ] 全仓搜索 `PacketDistributor.DIMENSION` 与 `PacketDistributor.ALL`，确认返回结果为空。
- [ ] 确认未在公共/服务端包引入 `net.minecraft.client.*`。
- [ ] 确认 `ModNetwork.PROTOCOL_VERSION` 在线协议有变更时已递增且新旧 JAR 不会混用。
- [ ] 确认分发给房主和所有同学的是本次最新构建并经 `reobfJar` 处理的 `build/libs/snowballarena-<version>.jar`（`gradle.properties` 中 `mod_version` 按 `1.N.X` 同步递增）。
- [ ] 按 `v1.N.X [alphabet]` 规范更新 [`CHANGELOG.md`](CHANGELOG.md) 与 `gradle.properties` 的 `mod_version`，并将混淆 JAR 上传至对应 GitHub Release。
- [ ] 在重大版本节点保留干净的 Git 提交或 JAR 备份，方便回退比对。
