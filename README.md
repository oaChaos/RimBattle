# Rim Battle

Rim Battle 是我用 Java 和 Android Studio 制作的 Android 课程期末作品。这是一款竖屏、单机的自动对战小游戏，支持 2～6 名角色同场战斗，运行时无需联网。

最初我在 B 站看到两个小球在方框里碰撞对战的视频，觉得只要给它们换一套能力，战斗过程就会很不一样。于是我把小球换成了有不同武器和技能的角色。有的角色要靠近对手才能造成伤害，有的需要拉开距离瞄准，还有的得先找机会完成科研，才能召唤帮手。

## 先试一局

进入「自由对战」，选择**普通沃芬**和**重型沃芬**，地图选平原，先关闭公共道具。开局后可以观察普通沃芬什么时候举枪瞄准、什么时候切换近战，以及重型沃芬如何利用突进接近对手。再换到沼泽试一局，看看移动变慢后，双方交手的节奏有什么变化。

战斗全自动进行，没有时间上限。可以随时暂停，在 1×、2×、4× 之间切换，或点击「数据」查看战况。对局结束后，点击右下角的金色播报或结算按钮查看排名、伤害和击杀统计。召唤物的战绩计入所属角色。

## 玩法

| 模式 | 规则 |
| --- | --- |
| 自由对战 | 自选两名角色，双方可以使用同一角色 |
| 随机对战 | 系统随机抽取双方角色，开局前可以重新抽取 |
| 大乱斗 | 选择 3～6 名不同角色，选中已上场角色时互换位置 |

平原、沼泽和冰原的普通移动速度分别是基础速度的 100%、75% 和 125%。地图不会改变瞄准时间或子弹速度。公共道具可以关闭，智人的专属强化仍会刷新。

### 六名可选角色

| 角色 | 生命值 | 移速 | 战斗特点 |
| --- | ---: | ---: | --- |
| 智人 | 100 | 300 | 空手开局，拾取专属道具强化自己，装备动力甲和分子剑后外观会改变 |
| 鼠族狙击手 | 60 | 400 | 远程射击，有概率闪避，低生命值时可以发动一次冲锋 |
| 鼠族铳枪手 | 80 | 360 | 近战攻击，装填后能提高下一次命中的伤害，还能定时架盾 |
| 普通沃芬 | 100 | 300 | 远距离射击，距离不超过 100 时切换近战，碰撞后造成近战伤害 |
| 重型沃芬 | 120 | 200 | 移动较慢，近战伤害高，每 10 秒突进一次 |
| 米莉拉 | 110 | 450 | 脱离受伤状态后寻找设施进行科研和培育，最多同时拥有 3 名米莉安 |

## 在 Android Studio 中运行

以下步骤适用于完整工程。课程平台提交的源码压缩包只包含模块中的 `src/` 和 `build.gradle`，缺少项目根目录的构建文件。

1. 在 Android Studio 中选择 **Open**，打开包含 `settings.gradle` 的项目根目录。
2. 将 Gradle JDK 设为 17，在 SDK Manager 中安装 Android SDK Platform 35 和 Build Tools 35.0.0。
3. 等待 Gradle 同步完成。项目使用 Android Gradle Plugin 8.7.3 和 Gradle 8.9，首次同步需要联网下载依赖。
4. 选择 `app`，连接 Android 8.0（API 26）或更高版本的手机或模拟器，点击 **Run**。

也可以在工程根目录运行单元测试并构建调试版 APK。

**Windows PowerShell**

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

**macOS / Linux**

```sh
sh gradlew testDebugUnitTest assembleDebug
```

生成的 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。应用包名为 `com.example.ballbattle`。如果手机上已有签名不同的同包名应用，可以换一台空白模拟器测试。

## 代码怎么组织

游戏把战斗计算和画面绘制分开。以一次近战攻击为例，`Battle.java` 先根据两个角色的圆形碰撞范围和攻击冷却判断是否命中，再更新生命值。`ArenaView.java` 根据这些状态绘制挥动的武器、血条和伤害数字。这样即使不开模拟器，也能单独测试战斗规则。

Java 文件位于 `app/src/main/java/com/example/ballbattle/`，页面和列表项布局位于 `app/src/main/res/layout/`。

| 文件 | 主要作用 |
| --- | --- |
| `MainActivity.java`、`SelectActivity.java` | 主菜单、模式和阵容选择，通过 Intent 和 putExtra 传递对局参数 |
| `CharacterAdapter.java` | 将角色头像和属性绑定到 GridView 的选角卡片 |
| `BattleActivity.java` | 管理战斗页面、暂停、倍速和菜单弹窗 |
| `Battle.java` | 每秒按 60 步推进战斗，处理移动、碰撞、攻击、技能、道具和胜负判定 |
| `ArenaView.java` | 使用 SurfaceView 和 Canvas 绘制战场、角色、武器和战斗效果 |
| `ResultActivity.java` | 使用 ListView 和 SimpleAdapter 显示对局统计 |
| `GuideActivity.java`、`SettingsActivity.java` | 展示图鉴和游戏设置 |
| `GamePage.java` | 提供页面共用功能，使用 SharedPreferences 保存地图、公共道具和浮字偏好 |
| `Roster.java`、`Art.java` | 读取角色配置，加载贴图并裁去透明边缘 |

### 修改数值和技能

- 角色基础数据在 [characters.json](app/src/main/assets/characters.json)。例如把普通沃芬的 `aim` 从 `0.4` 改为 `0.6`，每次射击前就会多瞄准 0.2 秒。修改数值时保留原有角色顺序和 `id`。
- 特殊技能在 [Battle.java](app/src/main/java/com/example/ballbattle/Battle.java)。例如 `research()` 管理米莉拉的科研与培育，`CHANCE` 控制道具出现权重，`apply()` 处理拾取效果。修改技能后记得同步更新图鉴描述。
- 角色、武器和道具贴图位于 `app/src/main/assets/art/`。提交版使用 WebP 图片，主菜单背景为 `app/src/main/res/drawable-nodpi/rim_planet.webp`。

## 测试与当前限制

[BattleTest.java](app/src/test/java/com/example/ballbattle/BattleTest.java) 包含 7 项单元测试。其中一项使用固定随机种子模拟 189 局战斗，检查角色是否越界、生命值是否超出范围、召唤数量是否超限，以及对局是否产生结果。测试中的 600 秒上限只用于发现异常，实际游戏没有时间限制。

当前版本为 **1.1**。地图使用纯色背景，暂未加入随机事件、地图纹理和音效。切到后台会暂停战斗，系统结束应用进程后，未完成的对局无法恢复。

## 参考与致谢

- 玩法灵感来自 [B 站小球对战视频（BV13WhG6PE7E）](https://www.bilibili.com/video/BV13WhG6PE7E/)。
- 人物、装备和道具贴图取自《RimWorld》（环世界）及相关模组。主菜单背景参考《RimWorld》星球主题画面，由 AI 辅助重绘为竖屏版本。游戏内数值和技能按本项目的对战规则设定。
- 页面和战场使用 Android 原生组件。单元测试使用 [JUnit 4.13.2](https://github.com/junit-team/junit4) 和 [JSON-java 20240303](https://github.com/stleary/JSON-java)，两者均为测试依赖。
- 我负责玩法选择、角色数值设计、素材收集和实际试玩。开发过程中使用 ChatGPT 协助设计程序结构、生成和修改 Java 与 XML 代码、编写测试、压缩贴图及整理文档。

本项目为非官方课程作品。第三方图片的权利归各自的权利人所有，使用或转发相关素材前请确认相应授权。
