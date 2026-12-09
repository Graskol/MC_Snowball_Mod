# Snowball Sky Arena (`snowballarena`) — Workspace Agent Rules

本文件为仓库根目录自动加载的永久规则，适用于在此工作区中开启的所有新对话。详细架构、现役平衡数值、故障复盘与“多小游戏集合”改造方案见根目录 [`PROJECT_GUIDE.md`](PROJECT_GUIDE.md)。

---

## 1. 项目与构建环境（Windows PowerShell 5.1）

- **基础版本**：Minecraft `1.20.2` · Forge `48.1.0` · Mojang `official` 映射 · `Java 17`。
- **Mod 元数据**：`mod_id=snowballarena`，主类 `com.snowballarena.SnowballArenaMod`，默认发布产物为经过混淆重映射的 `build\libs\snowballarena-<version>.jar`（当前 `1.0.0`）。
- **JDK 17 路径**：`C:\Users\17610\AppData\Local\Programs\jdk-17`（执行 Gradle 时必须显式注入 `JAVA_HOME`）。
- **PowerShell 5.1 语法约束**：禁止使用 `&&` 或 `||` 串联命令，改用 `;`；禁止使用 `Select-String -Path "src\**\*.java"`，递归搜索必须先 `Get-ChildItem -Path src -Recurse -Filter *.java | Select-String`。
- **标准构建与验证命令**（需在沙盒外运行以访问 Gradle 缓存与 JDK）：
  ```powershell
  $env:JAVA_HOME='C:\Users\17610\AppData\Local\Programs\jdk-17'; $env:PATH="$env:JAVA_HOME\bin;$env:PATH"; .\gradlew.bat test build --console=plain
  ```
- **验收标准**：每次代码修改后，必须确认：
  1. `.\gradlew.bat test build --console=plain` 返回 `BUILD SUCCESSFUL`（经过 `reobfJar`，切勿把未混淆的 JAR 发给玩家）。
  2. `build\test-results\test\TEST-com.snowballarena.MapAndMathVerificationTest.xml` 中 `failures="0" errors="0" skipped="0"`。

---

## 2. Forge 1.20.2-48.1.0 与局域网/NATGo 联机硬红线

1. **严禁使用 `PacketDistributor.DIMENSION` 或 `PacketDistributor.ALL`**：
   - 在 Forge `1.20.2-48.1.0` 整合服务端（局域网 / NATGo）中，这两个分发器只将消息编码一次并装入同一个 `ClientboundCustomPayloadPacket(new DiscardedPayload(id, sharedBuf))`。
   - 房主本机的 `LocalChannel` 会直接读取共享缓冲区并原地推进 `readerIndex`，导致远程 TCP 客户端拿到空字节流或截断字节流，引发 `DecoderException` / `IndexOutOfBoundsException` 并秒断。
   - **唯一合法做法**：所有服务端广播必须通过 `ModNetwork.sendToPlayer`、`ModNetwork.sendToDimension`、`ModNetwork.sendToAll` 逐个在线玩家独立编码发送。
2. **自定义数据包变更纪律（`com.snowballarena.network.*`）**：
   - 修改任意数据包字段结构或增删包 ID 时，**必须**同步递增 `ModNetwork.PROTOCOL_VERSION`（当前值为 `5`，注册包 ID `0..6`）。
   - 所有 `writeUtf(..., maxLen)` 必须像 `SyncPlayerStatePacket.clampUtf` 一样做 `null` 与长度截断保护。
   - 必须在 `MapAndMathVerificationTest` 中补充往返编解码测试，断言解码后 `buf.readableBytes() == 0`。
3. **区块、光照同步与区段并发锁**：
   - 严禁在房主与远程玩家之间共享同一个 `ClientboundLevelChunkWithLightPacket` 或 `ClientboundLightUpdatePacket` 实例，必须按玩家分别 `new`。
   - 手动发送区块、光照或 `ClientboundSectionBlocksUpdatePacket` 前，必须同时检查 `!player.hasDisconnected() && !player.connection.chunkSender.isPending(chunkLong)`，避免与 MC 1.20.2 原版 `PlayerChunkSender` 分批发包撞车。
   - 保持 `FastBlockPlacer` 逐 tick 同步限流（`MAX_CHUNKS_SYNC_PER_TICK = 4`、`MAX_LIGHT_SYNC_PER_TICK = 4`），禁止单 tick 爆发同步全图区块。
   - 批量直接写 `LevelChunkSection` 时，必须用 `section.acquire(); try { ... } finally { section.release(); }` 包裹；零星改动使用 `section.setBlockState(..., true)`。
4. **登录延迟、断连宽限与客户端状态重置**：
   - 保留 `ArenaGameManager.LOGIN_TELEPORT_DELAY_TICKS`（当前 `6`，即 300ms），延迟期间的 `broadcastSyncAll` 必须跳过尚未完成登录传送的玩家，避免跨维度传包与进服区块同步竞争。
   - 保留 `RECONNECT_GRACE_TICKS = 300`（15s 宽限期），防止远程同学短暂掉线直接触发 `shouldDeclareVictory` 秒判房主获胜。
   - 客户端必须在 `ClientPlayerNetworkEvent.LoggingOut` 时调用 `ClientArenaState.reset()`（并清理 `ClientVolleyPool` 与本地输入状态）；每次 `ModNetwork.sendToServer(...)` 前必须判断 `getConnection() != null`。
5. **双端隔离与零注入原则**：
   - 禁止在公共或服务端类（`ModNetwork`、`ArenaGameManager`、`world/*`、`item/*`、`entity/*`、`command/*`）中导入 `net.minecraft.client.*` 或使用 `@OnlyIn`。
   - 除非用户明确批准，保持 **零 Mixin**、**零 AccessTransformer**，不额外引入会破坏联机兼容性的侵入式修改。
6. **联机交付规范**：
   - 每次改动涉及网络、玩法或注册表时，必须明确提醒**房主与所有联机同学全部替换为同一份新构建的 `build\libs\snowballarena-<version>.jar`**。

---

## 3. 空间分区、交互与对局体验约定

- **维度与坐标红线**：
  - 大厅固定在 `snowballarena:arena` 的 `(0, 100, 250)`（安全区范围 `z = 171..384`）；竞技场中心在 `(0, 100, 0)`（范围 `[-62..62]`，动态方块放置禁止超过 `z <= 165`）；极地雪景地图使用 `snowballarena:arena_snow`。
  - 后续新增任何小游戏玩法，**严禁破坏或侵占大厅坐标区**；建议分配独立 X/Z 区域或新增专用维度。
- **开局倒计时视角自由**：
  - 倒计时期间只锁定位置移动（服务端使用 `RelativeMovement.ROTATION` 传玩家当前 `getYRot()/getXRot()` 避免视角鬼畜，客户端在 `MovementInputUpdateEvent` 清零移动与跳跃输入），必须允许玩家自由转动鼠标观察地形。
- **局内静默聊天**：
  - 对局与大厅日常反馈仅使用 **Title / Subtitle + 自定义 HUD + 音效/粒子**，不在游戏过程中向聊天框刷公告文本；仅 `/sb`（`/snowball`）指令保留 Brigadier 反馈。

---

## 4. 升级“自用小游戏集合”时的开发节奏

- 当前游戏逻辑集中在 `ArenaGameManager` 中，准备新增第二个小游戏前，应先新开一个对话把“公共大厅/阶段机/断连宽限/区块引擎/HUD 框架”与“空岛雪球具体规则”拆离（接入 `MinigameMode` 接口），确保现有雪球零退化。
- 之后每新增一个独立小游戏或大型玩法系统，建议单独开启一个新对话聚焦完成：设计隔离与包协议 -> 实现玩法 -> 补充 `MapAndMathVerificationTest` 单元测试 -> `test build` 验证 -> 同步 JAR 联机实测。

---

## 5. 版本号、更新日志与 GitHub Release 规范

- **版本格式**：`v1.N.X [alphabet]`（完整记录与代号表见根目录 [`CHANGELOG.md`](CHANGELOG.md)）。
  - **`1.N.X`（纯数字）**：`N` 为新增小游戏里程碑数（`0`=仅雪球，`1`=含第 2 个小游戏如躲猫猫，以此类推）；`X` 为**全局单调递增发布序号**（`0→1→2→3...`，永不回退）。`gradle.properties` 的 `mod_version`、构建产物 `snowballarena-1.N.X.jar` 与 Git Tag `v1.N.X` 均只用纯数字，确保 Forge / 启动器 / GitHub 排序一致。
  - **`[alphabet]`（模块代号）**：写在 GitHub Release 标题与 `CHANGELOG.md` 标题中，完整列出本次改动模块并用 `+` 连接（例如 `v1.1.4 [sb+hs]`）；当前代号：`sb`（雪球）、`hs`（躲猫猫）、`lb`（大厅）、`cnc`（联机网络）、`core`（公共玩法底座），新增小游戏时同步追加到 `CHANGELOG.md` 代号表。
- **发版联动步骤**：修改 `gradle.properties` 中 `mod_version` -> 更新 `CHANGELOG.md` -> 执行 `gradlew.bat test build --console=plain` -> 提交并推送 -> 通过 `gh release create v1.N.X build\libs\snowballarena-1.N.X.jar --title "v1.N.X [alphabet] ..."` 上传混淆 JAR 到 Release（使用 `--notes-file` 传入 UTF-8 说明，避免 PowerShell 5.1 编码乱码）。
