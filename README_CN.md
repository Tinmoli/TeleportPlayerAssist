# Teleport Player Assist (TPA) <img alt="TPA Logo" src="common/src/main/resources/assets/teleportplayerassist/icon.png" width="30"/>

> **[English Documentation](https://github.com/Tinmoli/TeleportPlayerAssist/blob/main/README.md)** | 点击这里查看英文文档

一个 Minecraft 服务端模组，添加了各种与传送相关的指令，包括 /home、/tpa、/back、/rtp 等

当前版本：**1.0.9**

项目地址：[https://github.com/Tinmoli/TeleportPlayerAssist](https://github.com/Tinmoli/TeleportPlayerAssist)

这里是[更新日志](https://github.com/Tinmoli/TeleportPlayerAssist/blob/main/CHANGELOG_CN.md)

## 支持的平台

| 平台 | 支持版本 |
|------|----------|
| Fabric | 1.20.1、1.21、1.21.1、1.21.11、26.1、26.1.1、26.1.2、26.2、26.3、26.4、26.4.1 |
| Quilt | 1.20.1、1.21、1.21.1、1.21.11、26.1、26.1.1、26.1.2、26.2、26.3、26.4、26.4.1 |
| NeoForge | 1.21、1.21.1、1.21.11、26.1、26.1.1、26.1.2、26.2、26.3 |
| Forge | 1.20.1、1.21、1.21.1、1.21.11、26.1、26.1.1、26.1.2、26.2、26.3、26.4、26.4.1 |


## 依赖

- Fabric Loader / Quilt Loader / NeoForge / Forge（使用各版本 JAR 所声明的最低版本）
- 对应上表中列出的一种 Minecraft 版本
- Java 17（1.20.1）、Java 21（1.21、1.21.1、1.21.11）或 Java 25（26.x 系列）

## 目前可用的指令

- `/tpals` - 获取可用命令（服务端控制台也可执行，会把仅玩家可用的命令标出来）
- `/spawn [<禁用安全检查>]` - 传送到主世界出生点，传入 `true` 跳过安全检查
- `/back [<禁用安全检查>]` - 传送到上次死亡地点，传入 `true` 跳过安全检查
- `/sethome <名称>` - 设置一个传送点
- `/home [<名称>]` - 回到传送点，不填名称则前往默认传送点
- `/delhome <名称>` - 删除一个传送点
- `/renamehome <名称> <新名称>` - 重命名一个传送点
- `/defaulthome <名称>` - 设置默认传送点
- `/homes` - 查看所有传送点；可在 GUI 的全部原版物品列表中选择 Home 图标
- `/warp <名称>` - 传送到地标
- `/warps` - 查看所有公共传送点；管理员可在 GUI 中自定义 Warp 图标
- `/setwarp <名称>` - 设置公共传送点（需要管理员权限）
- `/delwarp <名称>` - 删除公共传送点（需要管理员权限）
- `/renamewarp <名称> <新名称>` - 重命名公共传送点（需要管理员权限）
- `/tpa <玩家>` - 向玩家发送传送请求
- `/tpahere <玩家>` - 请求将玩家传送到你这里
- `/tpaaccept <玩家>` - 接受传送请求
- `/tpadeny <玩家>` - 拒绝传送请求
- `/rtp [<维度>]` - 随机传送到当前或指定世界的安全位置，仅 rtp.worlds 白名单内的世界可用
- `/tpastorage json-to-sqlite` - 将旧版 JSON 数据导入 SQLite，并在成功后自动重载（需要管理员权限；可在服务端控制台执行）
- `/tpareload` - 重新加载配置、SQLite 数据和内置语言文件（需要管理员权限；可在服务端控制台执行）
- `/tpaupdate` - 立即检查一次更新（需要管理员权限；仅在 `update.enabled: true` 时出现；手动检查没有冷却限制；被动检查只在服务器启动时执行一次（需启用更新检查）；服务端控制台也可执行；游戏内结果为带颜色的多行卡片，含可点击的 Modrinth 与 GitHub 链接，控制台中会把同样的卡片写入服务端日志）

<br>

## 配置文件

配置文件位于 `config/tpa/config.yml`，每项配置均附有中文注释，支持以下配置：

```yaml
# TPA 模组配置文件
# 修改后执行 /tpareload 生效，也可以重启服务器

config_version: 4
# 语言设置：内置中文 zh_cn、英文 en_us；其他值会读取 lang/<语言名>.json
language: zh_cn
# 全局传送配置：等待时间与移动取消对本模组所有传送方式生效，各命令段的 delay 填 -1 即跟随这里的值
teleport:
  # 传送等待时间（秒），0 表示立即传送；各命令段填 -1 表示跟随此全局值
  delay: 3
  # 传送等待期间移动是否取消传送
  cancelOnMove: true
  # 收到传送请求时是否给被请求的玩家播放提示音
  requestSound: true
# /back 命令配置
back:
  # 是否启用该命令
  enabled: true
  # 传送后是否删除死亡位置记录
  deleteAfterTeleport: false
  # 死亡位置记录保留秒数；0 表示永久保留
  deathExpireSeconds: 0
  # 传送等待时间（秒）；-1 表示跟随全局 teleport.delay
  delay: -1
# /home 命令配置
home:
  # 是否启用该命令
  enabled: true
  # 每位玩家最多可以设置的家的数量；0 表示禁止新增
  playerMaximum: 20
  # 是否自动删除世界不存在的无效位置
  deleteInvalid: false
  # 传送等待时间（秒）；-1 表示跟随全局 teleport.delay
  delay: -1
# /tpa 命令配置
tpa:
  # 是否启用该命令
  enabled: true
  # 传送等待时间（秒）；-1 表示跟随全局 teleport.delay
  delay: -1
  # 请求过期前多少秒提醒；请求固定 120 秒过期，0 表示不提醒
  requestExpireReminder: 30
# /warp 命令配置
warp:
  # 是否启用该命令
  enabled: true
  # 是否自动删除世界不存在的无效位置
  deleteInvalid: false
  # 传送等待时间（秒）；-1 表示跟随全局 teleport.delay
  delay: -1
# /spawn 命令配置
spawn:
  # 是否启用该命令
  enabled: true
  # 出生点所在世界的 ID，默认为主世界
  world_id: minecraft:overworld
  # 传送等待时间（秒）；-1 表示跟随全局 teleport.delay
  delay: -1
# /rtp 命令配置
rtp:
  # 是否启用该命令
  enabled: true
  # 随机传送最小范围（方块）
  minRange: 1000
  # 随机传送最大范围（方块）
  maxRange: 2000
  # 是否启用 RTP 请求冷却
  cooldownEnabled: true
  # RTP 成功后的冷却时间（秒），0 表示不冷却
  cooldownSeconds: 30
  # 全服同时进行的 RTP 请求数量上限（1-10），满额时拒绝新请求
  maxConcurrentLoads: 10
  # 单次随机传送最多搜索多少秒（5-120），到点仍无安全位置就提示失败
  searchDeadlineSeconds: 15
  # 同时生成中的候选位置数量（1-16），调大能更快找到落脚点，但更吃 CPU
  pipelineDepth: 6
  # 单个候选的区块加载等待上限（秒，1-30）；超时就换下一个候选
  chunkLoadTimeoutSeconds: 5
  # 每个服务器 tick 最多补充多少个候选（1-32）
  attemptsPerTick: 8
  # 候选位置距世界边界的最小距离（方块，0-10000），避免传送到边界外
  borderMargin: 16
  # 是否在加载区块前先用群系预筛掉黑名单群系（省 CPU）
  biomePrefilter: true
  # 是否在加载区块前预估地表高度，低于海平面的列直接跳过
  heightPrefilter: true
  # 允许随机传送的世界 ID 列表；留空表示所有世界都允许
  worlds:
  - minecraft:overworld
  # 禁用群系：支持完整 ID 和以 # 开头的标签（标签需加引号）
  biomeBlacklist: ['#minecraft:is_ocean', '#minecraft:is_river']
  # 危险方块：支持完整 ID 和标签；液体、基岩始终禁止
  floorBlacklist: [minecraft:lava, minecraft:water, minecraft:magma_block, minecraft:powder_snow, '#minecraft:leaves', minecraft:cactus, minecraft:fire, minecraft:soul_fire, minecraft:sweet_berry_bush, minecraft:cobweb, minecraft:campfire, minecraft:soul_campfire, minecraft:pointed_dripstone, minecraft:wither_rose]
# 更新检查配置：仅联网读取 Modrinth 公开版本列表，不上传任何数据
update:
  # 是否启用更新检查
  enabled: true
  # 普通玩家进服时是否提示有新版本
  notifyOnJoin: false
  # 只向管理员提示新版本
  notifyOperatorsOnly: true
  # 是否把预发布版本也视为可更新版本
  includePrerelease: false
# 皮肤配置：玩家头颅显示的皮肤，结果会缓存到本地磁盘
skin:
  # 是否启用皮肤功能（关闭后所有头颅使用默认皮肤）
  enabled: true
  # 是否在 Mojang 查询离线玩家的皮肤（按名字查询，需要联网）
  lookupOfflinePlayers: true
  # 皮肤缓存保留时间（秒）；0 表示一直保留到缓存文件被删除
  cacheSeconds: 86400
```


### Home GUI 自定义图标

在 `/homes` GUI 中：

- 左键 Home：传送
- 点击底部指南针，再左键选择 Home：设置默认 Home，不传送、不改变名称和图标颜色；再次点击指南针取消选择。中键在客户端允许时仍可使用，原版生存模式请使用指南针。
- 右键 Home：进入删除确认页面，核对名称和坐标后左键确认；取消或关闭页面不会删除。
- `Shift + 左键` Home：打开全部原版物品图标选择器
- `Shift + 右键` Home：快速恢复默认床图标

设置默认 Home 后，直接执行 `/home`（不填写名称）即可传送到该位置。设置默认 Home 不改变名称颜色或图标颜色。原有
`/defaulthome <名称>` 命令仍可使用。

图标选择器每页显示 45 个原版物品，并提供上一页、下一页、返回和恢复默认按钮。
选择器只显示 `minecraft` 命名空间下的物品，不显示其他 Mod 的物品。图标只保存
物品注册 ID，并保存到 SQLite；旧数据会继续使用默认床图标。

### Warp GUI 自定义图标与管理员权限

所有玩家都可以通过 `/warps` 打开 GUI，并左键 Warp 进行传送。以下操作需要管理员权限：

- 右键 Warp：删除公共传送点
- `Shift + 左键` Warp：打开全部原版物品图标选择器
- `Shift + 右键` Warp：快速恢复默认末影之眼图标

`/setwarp`、`/delwarp`、`/renamewarp`、`/tpastorage`、`/tpareload` 和
`/tpaupdate`（另需 `update.enabled: true`）均需要管理员权限。`/tpals` 只会向管理员
显示这些管理员命令；命令树与补全也按玩家权限和配置开关过滤：普通玩家只看到自己
能用的命令，管理员看到所有已启用的命令，不会出现「看得到但执行无效」的命令。

### 服务端控制台

专用服务端控制台视为管理员，可以直接使用部分命令：

- `/help` 会列出全部已启用的 Teleport Player Assist 命令，包括需要玩家在游戏内执行的命令。
- `/tpals` 会输出完整指令列表，并把不能在终端执行的命令标注为「（仅玩家可用）」。
- `/tpaupdate` 可在控制台直接检查更新，并将完整结果卡片（版本、加载器与两个链接）写入服务端日志。`/tpareload` 与 `/tpastorage json-to-sqlite` 同样可在控制台使用。
- 在控制台执行需要玩家的命令（如 `/home`、`/tpa`、`/warp`、`/setwarp`）时，会提示「该命令不能在终端使用，只能由玩家在游戏内执行。」而不再抛出原始错误；游戏内玩家看到的命令可见性保持不变。

`/tpareload` 会从磁盘重新读取 `config.yml` 和 `storage.db`，同步内置中英文
语言文件并清空语言缓存。为避免旧回调在重载后执行，进行中的延迟传送和 TPA
请求会被取消；玩家当前的 `/back` 死亡位置不会被清除。

## SQLite 存储与旧数据导入

玩家、Home 和 Warp 存储在 SQLite 中。升级旧数据库时，首次启动会自动迁移，无需执行命令；迁移前生成 storage.db.pre-v2-*.bak 备份（结构版本升到 3 时另生成 storage.db.pre-v3-*.bak），失败时回滚并保留旧库。

若不存在 storage.db 而存在 storage.json，首次启动会自动导入，源 JSON 保留；若已有数据库，则优先使用数据库，手动导入命令用于明确覆盖。回退旧版模组时，应停服并恢复迁移前备份，旧模组不能读取新表结构。


运行时数据库位于 `config/tpa/storage.db`。

如果需要用旧 JSON 替换现有数据库中的数据，请将 `storage.json` 放在
`config/tpa/` 中，由 OP 手动执行以下命令。普通 SQLite 升级无需执行：

```text
/tpastorage json-to-sqlite
```

导入成功后会自动执行与 `/tpareload` 相同的完整重载，新数据会立即载入，
无需重启。命令不会删除源 JSON 文件；
已有 `storage.db` 会先保存为带时间戳的备份。导入数据会先写入临时数据库并
回读校验，校验成功后才通过事务更新正式数据库。确认数据无误后可自行归档或删除
JSON 文件。为防止误覆盖，当 JSON 文件不存在或为空时，导入命令会拒绝执行。

## 语言文件

语言文件位于 `config/tpa/lang/`。模组每次启动时会同步内置的 `zh_cn.json`
和 `en_us.json`：

- 外部文件缺少的翻译键会使用新版内置翻译自动补充
- 新版内置文件已经移除的键会从外部文件同步移除
- 内外都存在的键会保留服务器已有值，不覆盖自定义翻译
- 配置里改成自定义语言名、且 `config/tpa/lang/<语言名>.json` 已存在时，同样参与同步（缺失键补成内置默认值）；文件不存在时不会替你创建，避免掩盖配置里的拼写错误
- 如果内置语言文件损坏，会先生成 `.bak` 备份，再恢复并同步

因此更新模组后，新功能所需的语言键会自动加入，不再需要手动删除旧语言文件。
也可以新建其他语言文件，并在配置中指定语言名称。

<br>

## 数据存储

- 配置文件：`config/tpa/config.yml`
- 语言文件：`config/tpa/lang/`
- SQLite 玩家数据：`config/tpa/storage.db`
- 旧版 JSON 导入源（可选）：`config/tpa/storage.json`

<br>

## 如何构建

使用仓库自带的 Gradle Wrapper，不需要单独安装 Gradle。不传 `-Pmc` 时默认构建 Minecraft 26.3：

```bat
:: Windows
.\gradlew.bat clean build
```

```sh
# Linux / macOS
./gradlew clean build
```

构建指定版本的全部加载器产物：

```sh
./gradlew buildAll -Pmc=<版本>
```

版本可选 `1.20.1`、`1.21`、`1.21.1`、`1.21.11`、`26.1`、`26.1.1`、`26.1.2`、`26.2`、`26.3`、`26.4` 或 `26.4.1`。

产物位置：Fabric 与 Quilt 分别在 `platform-fabric/build/libs` 与 `platform-quilt/build/libs`，Forge 在 `platform-forge/build/libs`，NeoForge 在 `platform-neoforge/build/libs`；仓库根的 `dist/` 按加载器分目录汇总全部版本。

运行 Gradle 需要 JDK 25；编译目标由 `versions/mc-<版本>/gradle.properties` 的 `java_version` 决定：1.20.1 为 Java 17，1.21、1.21.1 与 1.21.11 为 Java 21，26.x 为 Java 25。

如有问题欢迎提交 [Issue](https://github.com/Tinmoli/TeleportPlayerAssist/issues)

<br>

## 致谢与来源

- 本项目是 [Mr. Snowy（MrSn0wy）](https://github.com/MrSn0wy) 创作的 [Teleport Commands](https://github.com/MrSn0wy/TeleportCommands) 的衍生项目，由 Tinmoli 维护和扩展。
- [Dalict](https://github.com/Dalict) — 感谢贡献与支持
