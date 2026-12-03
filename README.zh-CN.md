# Psio Reborn

[English](README.md) | 简体中文

phantamanta44 的 [Psio](https://www.curseforge.com/minecraft/mc-mods/psio) 在 Minecraft **1.21.1 NeoForge** 上的移植版。Psio 是 Vazkii 的 [Psi](https://github.com/VazkiiMods/Psi) 的附属模组。

**前置：** NeoForge 21.1.207+，以及 Psi **1.21.1-110** 或更新版本（Psi 1.21.1-110 修改了接口，不支持更旧的 Psi 版本）。

> “把 Vazkii 的 Psi 削到底。”

Psi 不再自行恢复。每一点 Psi 回复（包括 CAD 电池的充能）都要从你携带的 **Psi 电池**中扣除电量。电池可以放在背包里，也可以放在 Curios 的护符栏里。可充电电池会先于一次性的刺激剂被消耗。

## 内容

| 内容 | 说明 |
|---|---|
| Psi 电池（四级） | 可充电电池：80k / 240k / 720k / 2.56M Psi。升级电池时会保留其中已有的电量。 |
| Psi 刺激剂 | 一次性电池（25k Psi），用完即毁。 |
| Psi 之星 | 仅限创造模式的无限电池。 |
| Psi 玻璃 | 合成材料，带连接纹理。 |
| 通量共振器 | 把 FE 转化为 Psi（32 FE = 1 Psi），并给槽位里的电池充电。界面中有原版那样旋转的魔法阵。 |
| 启动式:汲取能量 | 术式。从储存 Psi 的方块中抽取 Psi，化作光球飞向施术者。 |
| 经验转化 | Psi 条未满时，拾取的经验球有 75% 会转化为 Psi（其他来源的经验不受影响）。 |
| 进服解锁 | 玩家进入服务器时解锁 Psi 的全部术式组（可配置）。 |

没有模组提供银锭时，使用银锭的配方会改用铁锭。安装了通用机械（Mekanism）时，通量共振器改用通用机械的配方。

### 联动

- **Curios**（可选）：电池可以放进护符栏，并且照样为回复供能。
- **Jade** / **The One Probe**（可选）：显示 Psio 机器中储存的 Psi。
- **Patchouli**：在 Psi 百科全书中加入「Psio Reborn」分类（英文与简体中文）。
- **JEI**：配方会自动显示。

### 魔法模组发电机

每台发电机只在安装对应模组时出现：

| 发电机 | 模组 | 能源 | 默认换算 | 供能方式 |
|---|---|---|---|---|
| 血源 Psi 发生器 | [Neo Vitae](https://www.curseforge.com/minecraft/mc-mods/neovitae) | 生命源质 | 1 EV = 10 Psi | 管道或桶，或在宝珠槽中放入已绑定的生命宝珠 |
| 冷光投射器 | [星辉魔法](https://www.curseforge.com/minecraft/mc-mods/astral-sorcery) | 星能液 | 1 mB = 5 Psi | 管道或桶，或 16 格内视线无遮挡的纳星圣杯（在共振工作台上合成） |
| Psi 感应笼 | [余烬：重燃](https://www.curseforge.com/minecraft/mc-mods/embers-re-ignited) | 余烬能量 | 16 余烬能量 = 25 Psi | 余烬能量发射器 |
| 能量源质逆变器 | [Thaumaturge](https://www.curseforge.com/minecraft/mc-mods/thaumaturge) | 能量源质 | 1 源质 = 200 Psi | 源质管道，或正下方的源质罐子（在奥术工作台上合成） |
| Psi 透镜基座 | [Botania Revived](https://www.curseforge.com/minecraft/mc-mods/botania-revived) | 魔力 | 3 魔力 = 5 Psi | 魔力发射器发出的魔力脉冲 |

管道和漏斗可以向任何发电机放入电池，但只会取出已充满的电池。冷光投射器、Psi 感应笼和 Psi 透镜基座把电池放在顶上，悬浮在旋转的魔法阵上方；另外两台使用界面。Psio 只在运行时通过这些模组的接口与之交互，不包含它们的任何代码。

原版的六台发电机已全部移植。Psi 透镜基座需要 Botania 的社区 1.21.1 移植版 Botania Revived，它本身要求 NeoForge 21.1.240+。官方 Botania 与它模组 ID 相同（`botania`）但代码不同，装的是官方 Botania 时基座会保持禁用。借助 `PsiChargerBlockEntity` 和 `GeneratorRegistrar`，新增一台发电机只需要写一个小类。

## 配置

- `saves/<存档>/serverconfig/psio-server.toml`（会同步到客户端，无需重启）：电池容量、刺激剂容量、经验转化、汲取能量的消耗与强度系数、各发电机的换算比例/缓存/速率、CAD 电池充能是否消耗电池、创造模式玩家是否免费回复，以及进服解锁。
- `config/psio-startup.toml`（需要重启，服务端与客户端必须一致）：完全关闭启动式:汲取能量或任意一台发电机。

## 构建

需要 JDK 21。

```
./gradlew build                          # jar输出到build/libs
./gradlew runClient                      # 加载全部联动模组的开发客户端
./gradlew runGameTestServer              # 无界面的自动测试（src/gametest）
./gradlew runGameTestServer -PnoCompat   # 同上，只加载Psi和Patchouli（不加载联动模组）
bash scripts/mp-test.sh                  # 联机测试：专用服务端，加上一个连进去的客户端
./gradlew runVisualTest                  # 把每台机器、界面和手册页截图到run/screenshots/psio_*.png
                                         # （没有run/saves/psio_visual_test时会自动新建一个平坦世界）
```

联机测试通过真实的网络连接，检查 Psi 回复、电池电量、服务端配置、放置型充电机和汲取能量光球能否正确同步到客户端，结果写入 `run-mp-client/psio_mp_results.txt`。它的脚本会为测试服务端写入 `eula.txt`，这表示同意 [Minecraft 最终用户许可协议](https://aka.ms/MinecraftEULA)。

测试代码放在单独的源码目录 `src/gametest`（GameTest、测试场地和截图脚本）。开发运行时会加载它，正式 jar 只包含 `src/main`。

## CI 与发布

- `.github/workflows/ci.yml` 在每次推送到 `main` 和每个 PR 时运行：构建模组，分别在加载与不加载联动模组时跑 GameTest，并检查 jar 中没有测试代码。另一个任务在虚拟显示器下跑联机测试和截图测试，并把结果与截图上传为产物。
- `.github/workflows/release.yml` 在推送 `vX.Y.Z` 标签时运行。标签必须与 `gradle.properties` 中的 `mod_version` 一致。它会构建、测试，然后发布带 jar 的 GitHub Release；若存在 `docs/release-notes/<标签>.md`，就以它作为更新说明。

发布步骤：修改 `mod_version`，写好 `docs/release-notes/vX.Y.Z.md`，提交，然后执行 `git tag -a vX.Y.Z -m "Psio Reborn X.Y.Z"` 和 `git push origin vX.Y.Z`。

## 许可证

原版 Psio © 2019 E. Geng，采用附带“The Software shall be used for Good, not Evil”条款的类 MIT 许可证（见 `LICENSE.md`）。贴图、音效和方块模型依该许可证取自原版。本移植版沿用相同条款。
