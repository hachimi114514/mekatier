# Mekanism Recipe Tier (mekatier)

一个给 **Minecraft 1.21.1 / NeoForge / Mekanism 10.7.x** 用的小模组：写 Mekanism 配方时，可以**可选地**声明这条配方至少需要什么等级的机器才能执行。支持普通配方 JSON（数据包/模组），也支持 **KubeJS + KubeJS Mekanism** 脚本写法，并且兼容 **JEI**：在每个 Mekanism 配方页左下角显示所需工厂等级。

- 不写 `requiredTier` → 未装 Mekanism Steam Era 时等级为 **无需**（JEI 显示「无需」，悬停提示「无需工厂等级」）：普通机器和任意等级的工厂都能做，和原版 Mekanism 完全一样；装了 Steam Era 时默认变为 **蒸汽** 等级（详见下方说明）。
- 写了 `requiredTier` → 默认**自动向上兼容**：只有**该等级或更高等级**的工厂才能跑这条配方。
- 可以关闭自动向上兼容，改成一个**明确的等级列表**（`allowedTiers`），精确指定哪些等级的机器能跑这条配方。
- 普通机器（熔炼机、富集仓、粉碎机、化学灌注机……）**不是工厂**，只能做「无需」配方，做不了 `mekanism:basic` 及以上的配方；有等级的只有工厂（基础/高级/精英/终极工厂）。
- 所以在普通机器里丢进一个 `mekanism:basic` 配方、或者在基础/高级工厂里丢进一个 `mekanism:elite` 配方，机器就是不动；换对应等级或更高的工厂就能正常跑。
- 所有等级一律写成 **`命名空间:关键字`**（比如 `"mekanism:basic"`）；数字和裸关键字（如 `"basic"`、`3`）**都不再接受**，写了会按无效值处理并在日志里打 warn。
- **装了 Mekanism Steam Era 时**：不写 `requiredTier` 的默认配方改为 **蒸汽** 等级（`mekanism_steam_era:steam`，JEI 显示「蒸汽」，所有机器包括裸蒸汽机器都能跑）；原「无需」等级改显示为 **普通**（`mekanism:none`，悬停提示与其他等级一样是「最低所需工厂等级」），普通机器和工厂能跑，但裸蒸汽机器需要装**蒸汽增压升级**升到「普通」才能跑。

## 📖 Wiki

完整的使用文档（配方等级、KubeJS 用法、JEI 显示、增压升级、安装与构建、常见问题）见 GitHub Wiki：<https://github.com/hachimi114514/mekatier/wiki> 。Wiki 的 Markdown 源文件也存放在本仓库的 [`wiki/`](wiki) 目录中。

## ⚠️ 开源与 AI 生成声明

- **开源协议**：本项目以 [MIT License](LICENSE) 开源。
- **代码**：**代码完全由人工智能（AI）生成**，未经过系统性的专业代码审计。
- **贴图**：**贴图由人工绘制 + AI 修改**（包含物品贴图与预览图）。
- **测试**：**仅进行了人工初步测试**，不保证没有 bug、兼容性问题或数值失衡；在整合包/存档中使用前请自行备份，使用风险自负。
- 欢迎提 Issue / PR 帮忙改进，但请理解作者与代码生成工具均不对使用后果承担责任。

## 配方写法

在任意 Mekanism 配方的 JSON 里加一个字段就行（字段是 Mekanism 编解码器本来会忽略的额外键，所以不写也不影响）：

```json
{
  "type": "mekanism:smelting",
  "input": { "count": 1, "item": "minecraft:iron_ore" },
  "output": { "count": 1, "id": "minecraft:iron_ingot" },
  "requiredTier": "mekanism:advanced"
}
```

`requiredTier` 的取值（大小写不敏感，**必须**写成 `命名空间:关键字`）：

| 写法 | 等级 | 需要的机器 | JEI 显示（颜色） |
| --- | --- | --- | --- |
| 不写 / `"mekanism:none"` | 无需 | 所有机器（普通机器 + 任意工厂） | 无需（灰，悬停提示「无需工厂等级」） |
| `"mekanism:basic"` | 基础 | 基础工厂及以上（普通机器不行） | 基础（绿） |
| `"mekanism:advanced"` | 高级 | 高级工厂及以上 | 高级（橙红） |
| `"mekanism:elite"` | 精英 | 精英工厂及以上 | 精英（蓝） |
| `"mekanism:ultimate"` | 终极 | 终极工厂 | 终极（紫） |

在终极之上，还有两个相互**独立**的附加模组家族，各自提供自己的等级（命名空间不同，互不共用）：

| 写法（命名空间:等级） | 附加模组 | JEI 显示（颜色） |
| --- | --- | --- |
| `"mekanism_extras:absolute"` | Mekanism Extras | 绝对（黄） |
| `"mekanism_extras:supreme"` | Mekanism Extras | 至尊（暗红） |
| `"mekanism_extras:cosmic"` | Mekanism Extras | 寰宇支配（淡紫） |
| `"mekanism_extras:infinite"` | Mekanism Extras | 悖论无限（绿） |
| `"evolvedmekanism:overclocked"` | Evolved Mekanism | 超频（绿） |
| `"evolvedmekanism:quantum"` | Evolved Mekanism | 量子（粉） |
| `"evolvedmekanism:dense"` | Evolved Mekanism | 致密（黄） |
| `"evolvedmekanism:multiversal"` | Evolved Mekanism | 多元（黑） |
| `"evolvedmekanism:creative"` | Evolved Mekanism | 创造（黑） |

等级统一用 **`命名空间:关键字`** 的写法，数字（`0`~`8`）和裸关键字（`"basic"`、`"absolute"` 等）已全部废弃，不再解析；中文关键字可用，但同样要带命名空间（如 `"mekanism:基础"`、`"evolvedmekanism:超频"`、`"evolvedmekanism:多元"`）。

两大附加模组的等级**完全独立**：绝对系（Mekanism Extras）和超频系（Evolved Mekanism）互不通用。**绝对工厂跑不了超频配方，超频工厂也跑不了绝对配方**；自动向上兼容也只在同一家族内升级（比如至尊只兼容绝对及以上的 Mekanism Extras 配方，不会兼容超频/量子等 Evolved 配方）。

也接受 `required_tier` 这个别名。值写错了不会让世界/数据包加载失败：会在日志里打一条 warn，并按 `mekanism:basic` 处理。

### 自动向上兼容（`autoUpgrade`）与明确等级列表（`allowedTiers`）

默认情况下，写了 `requiredTier` 就**自动向上兼容**：`"mekanism:elite"` 表示精英工厂**和终极工厂**都能跑。如果想精确控制，可以关掉它，再给一个等级列表：

```json
{
  "type": "mekanism:smelting",
  "input": { "count": 1, "item": "minecraft:iron_ore" },
  "output": { "count": 1, "id": "minecraft:iron_ingot" },
  "requiredTier": "mekanism:advanced",
  "autoUpgrade": false,
  "allowedTiers": ["mekanism:advanced", "mekanism:ultimate"]
}
```

- `autoUpgrade`：`true`（默认）表示「该等级或更高」；`false` 表示「只看 `allowedTiers` 里列出的等级」。向上兼容**只在同一家族内**生效：`mekanism:elite` 兼容精英/终极以及终极之上的两个附加模组家族，`mekanism_extras:absolute` 只兼容绝对/至尊/寰宇支配/悖论无限，`evolvedmekanism:overclocked` 只兼容超频/量子/致密/多元/创造，两家互不跨家族兼容。
- `allowedTiers`：一个数组，列出**能跑这条配方**的等级（可含 `"mekanism:none"` 表示普通机器也能跑）。取值与 `requiredTier` 一致，必须写成 `命名空间:关键字`，如 `"mekanism:advanced"`、`"mekanism_extras:absolute"`、`"evolvedmekanism:overclocked"`。
- 写了 `allowedTiers` 而没写 `autoUpgrade`，会自动按 `autoUpgrade: false` 处理。
- 关了 `autoUpgrade` 但没写 `allowedTiers`，等价于「只要 `requiredTier` 那一个等级」（精确匹配，不再向上兼容）。
- 数组里出现非法等级，会报明确错误，该条配方不生成。

## KubeJS 用法（可选，装了 KubeJS 才生效）

如果整合包里装了 **KubeJS** 和 **KubeJS Mekanism**（2101.7.x / 2101.1.x），本模组会被 KubeJS 当作插件自动加载，所有 `mekanism` 配方构造器上会多出一个可链式调用的 `.requiredTier(...)`：

```js
// kubejs/server_scripts/xxx.js
ServerEvents.recipes(event => {
    // 只有精英/终极工厂能跑（默认自动向上兼容）
    event.recipes.mekanism.smelting('minecraft:iron_ingot', 'minecraft:iron_ore')
        .requiredTier('mekanism:elite')

    // 必须带命名空间，如 mekanism:basic / mekanism_extras:absolute / evolvedmekanism:quantum
    event.recipes.mekanism.enriching('mekanism:ingot_steel', 'minecraft:iron_ingot')
        .requiredTier('mekanism:advanced')

    // 关闭自动向上兼容，只让高级和终极工厂跑
    event.recipes.mekanism.crushing('minecraft:gravel', 'minecraft:cobblestone')
        .requiredTier('mekanism:advanced').autoUpgrade(false).allowedTiers(['mekanism:advanced', 'mekanism:ultimate'])

    // 关闭自动向上兼容、不写数组 → 精确只要「精英」这一个等级
    event.recipes.mekanism.crushing('minecraft:flint', 'minecraft:gravel')
        .requiredTier('mekanism:elite').autoUpgrade(false)

    // 列表里带 'mekanism:none' 表示普通机器也能跑
    event.recipes.mekanism.crushing('minecraft:sand', 'minecraft:dirt')
        .requiredTier('mekanism:elite').autoUpgrade(false).allowedTiers(['mekanism:none', 'mekanism:elite'])

    // 只写 allowedTiers，等于自动关闭向上兼容
    event.recipes.mekanism.crushing('minecraft:sand', 'minecraft:dirt')
        .allowedTiers(['mekanism:elite'])

    // 也可以直接用附加模组的等级
    event.recipes.mekanism.smelting('minecraft:diamond', 'minecraft:glowstone')
        .requiredTier('mekanism_extras:absolute')

    // 不写就是原版行为，什么机器都能跑
    event.recipes.mekanism.crushing('minecraft:gravel', 'minecraft:cobblestone')
})
```

- 链式方法新增 `.autoUpgrade(true/false)` 和 `.allowedTiers([...])`，均可选，顺序不限（`requiredTier` 之前/之后都行）。
- 参数和 JSON 写法一致，必须是 `namespace:keyword` 形式的字符串（如 `'mekanism:basic'`、`'evolvedmekanism:quantum'`）；数字和裸关键字（如 `1`、`'elite'`）不再接受。
- 值写错（比如 `'legendary'`、`1`）会在 KubeJS 日志里报一条明确的错误（`Invalid requiredTier ...` 或 `Invalid allowedTiers entry ...`），该条配方不会生成，不会静默变 basic。
- 这条链式方法覆盖 KubeJS Mekanism 提供的全部 Mekanism 配方类型（熔炼、富集、粉碎、锯木、灌注、化学反应、旋转冷凝……能写 `event.recipes.mekanism.xxx(...)` 的都能接 `.requiredTier(...)`）；同样覆盖 `mekmm`（更多机器）与 `evolvedmekanism`（进化通用机械：`alloying` / `melting` / `solidifying` / `chemixing` / `fluid_combining` / `fluid_alloying` / `apt`）命名空间，例如 `event.recipes.evolvedmekanism.melting(...).requiredTier('evolvedmekanism:overclocked')`。
- 底层会往 KubeJS 生成的配方 JSON 里补一个 `requiredTier` 字段，**同时**在脚本执行时按配方 ID 单独记一份等级；就算别的模组把配方 JSON 重写/重新序列化丢了字段，等级也不会丢。
- KubeJS 本身是可选的：没装 KubeJS 时这个插件类根本不会被加载，模组照常工作。
- 完整示例见 `examples/kubejs_example.js`。

## JEI 显示

- 每个 Mekanism 配方页（所有 `MekanismRecipe` 类型，包括 KubeJS 生成的配方）左下角会画一行小字，显示该配方的最低所需工厂等级（Evolved Mekanism 的熔融 / 凝固 / 合金 / 流体融合 / 流体合金 / 化学混合 / APT 页面与 MekMM 的页面同样显示）：
  - 无需 → 「无需」（灰色）
  - 基础 → 「基础」（绿色）
  - 高级 → 「高级」（橙红色）
  - 精英 → 「精英」（蓝色）
  - 终极 → 「终极」（紫色）
  - 扩展等级按对应附加模组显示：Mekanism Extras 为绝对（黄）/至尊（暗红）/寰宇支配（淡紫）/悖论无限（绿）；Evolved Mekanism 为超频（绿）/量子（粉）/致密（黄）/多元（黑）/创造（黑）
- 装了 **Mekanism Steam Era** 时：默认配方显示「蒸汽」（橙色，颜色取自蒸汽机器青铜贴图），原「无需」等级显示为「普通」（灰色）；鼠标悬停时蒸汽和普通都与其他等级一样显示「最低所需工厂等级」。
- 鼠标悬停在这行字上会提示 tooltip：未装 Steam Era 时**无需**显示「无需工厂等级」，有等级的显示「最低所需工厂等级」；关闭自动向上兼容（指定了明确等级列表）的配方会额外显示「可执行机器：基础、终极」这样的列表。
- 位置会自动避开左下角的物品/流体槽位（被挡住时往右挪或往上挪一行）。
- 客户端通过服务端同步的「配方 ID → 等级」表拿到等级，所以多人游戏里也能正确显示。

## 行为说明

- 过滤发生在 Mekanism 的配方缓存查找层：查找时会跳过等级不够的配方，**继续往后找**能用的配方。所以同一个输入同时存在“基础配方”和“精英配方”时，基础工厂会正常跑基础配方，不会因为先撞上精英配方而卡死。
- 支持所有带配方缓存的 Mekanism 机器：单输入（熔炼、富集、粉碎、锯木、化学氧化/结晶、电解分离、太阳能中子活化器……）、双输入（冶金灌注机、组合机、化学清洗机、颜料混合机、化学溶解室、反质子核子合成机）、三输入（加压反应室）、任一侧输入（化学灌注机）、旋转冷凝机，以及全部工厂（含工厂的自动整理/分拣逻辑）。
- 等级按「配方 ID」缓存在服务端和客户端各一份，并在 `RecipeManager.replaceRecipes` 时重新盖章到当前的配方对象上——所以即使有配方编辑类模组（如 ViScriptRecipe 等）在配方加载后重建/替换配方列表，或者客户端从网络包重建配方，等级都不会丢。
- 客户端 / JEI / EMI 之类的查看器不经过机器上下文，永远能看到全部配方（JEI 上只是多显示一行所需等级）。
- 用 `/reload` 重载数据包后，会重新解析配方上的等级并重新同步给客户端。

## 增压升级（Pressure Upgrade）

- STARTUP 配置 `pressureUpgrade.fineGrained`（默认开启）决定工作模式；物品与 `Upgrade` 枚举常量在启动时一次性决定，修改后需重启游戏。

### 精细化管理（`fineGrained = true`，默认）

- 每个工厂等级都有专属增压升级（以及 Steam Era 的蒸汽增压升级），**只能安装在自身等级的工厂**（Evolved Mekanism Extras 混合工厂同时接受两个家族对应档位的升级），装上后让机器可执行**下一等级**（可用数据包扩展）的配方；等级不匹配 / 已装另一种增压升级 / 达到数量上限时拒绝安装。
- 注册清单（按已装模组自动裁剪）：`pressurize_upgrade_basic`「基础增压升级」、`_advanced`「高级增压升级」、`_elite`「精英增压升级」恒有；装了 Evolved Mekanism 追加 `_ultimate_overclocked`「终极增压升级（超频）」→ 超频，以及 `_overclocked`「超频增压升级」→ 量子、`_quantum`「量子增压升级」→ 致密、`_dense`「致密增压升级」→ 多元、`_multiversal`「多元增压升级」→ 创造；装了 Mekanism Extras 追加 `_ultimate_absolute`「终极增压升级（绝对）」→ 绝对，以及 `_absolute`「绝对增压升级」→ 至尊、`_supreme`「至尊增压升级」→ 寰宇支配、`_cosmic`「寰宇支配增压升级」→ 悖论无限。两个附加模组都装时共 12 种；悖论无限、创造已是顶层没有对应升级。
- `maxTierJump` 在精细模式下不生效（配置界面与悬停说明均已注明「仅关闭精细化管理时生效」）。
- 蒸汽升级 `pressurize_upgrade_steam`「蒸汽增压升级」（仅装了 Mekanism Steam Era 时注册）：只能装在蒸汽机器上，目标等级为「无需」（Steam Era 下显示为「普通」），让裸蒸汽机器能执行显式声明 `mekanism:none` 的配方；数据包键为 `steam`。悬停文案会把「能量消耗」显示为「蒸汽消耗」。
- 通用升级 `pressurize_upgrade`：精细模式下默认不注册；配置 `pressureUpgrade.registerGeneric`（默认 `false`，仅精细模式开时生效）开启后额外注册，行为沿用旧规则（任意工厂可装、按 `maxTierJump` 越级；蒸汽机器也能安装）。
- 每个升级每台机器允许的安装份数 = 数据包 `max_install`（默认取 `maxPerMachine`）；同等级多份不会叠加额外等级（暂定规则，后续可按数据包扩展）。
- 升级窗口的「Supported」图例仍显示全部已注册的增压升级，但只有等级匹配的那一种能真正放入升级槽/潜行右键安装。
- 所有升级物品都放进独立创造模式标签页「增压升级」（`mekatier:pressure_upgrades`）；每个精细等级有独立贴图（见下），通用升级 `pressurize_upgrade` 用原贴图。

### 贴图配色（1.6.9 起）

- 12 种精细增压升级各有一张 `textures/item/pressurize_upgrade_<变体键>.png`，由同一张底图重着色而来，只改中间绿色闪电 + 左上角「+」共 27 个像素，其余金属外壳与顶部金色条纹不动。
- 配色取自各模组 `textures/block/factory/led.png` 的等级色带：**闪电（本体）= 安装它的工厂等级色，左上角「+」= 装上后可跨越到的目标等级色**（如基础→高级：薄荷绿闪电 + 珊瑚红加号）。
  - 原版 Mekanism：基础 `#27ffa1` / 高级 `#dd755d` / 精英 `#75e5e5` / 终极 `#c85acb`
  - Mekanism Extras：绝对 `#edee46` / 至尊 `#a60002` / 寰宇支配 `#e359cd`（粉）+ 目标「悖论无限」`#00d93a`
  - Evolved Mekanism：超频 `#00dd00` / 量子 `#fc9efa` / 致密 `#fdf55f` / 多元 `#8a888a`（原色带 `#5a575a` 略提亮以保证图标可读）/ 目标「创造」`#585858`
- 闪电/加号的暗部像素按原贴图的比例（饱和度 ×0.31/x0.34、明度 ×0.33/x0.30）由对应主色自动派生；未注册的等级（如某个附加没装）对应贴图闲置。
- 动画贴图（1.6.10 起）：涉及 Mekanism Extras 动态等级（寰宇支配、悖论无限）的升级使用 5 帧竖向动画贴图 + `.png.mcmeta`（`frametime: 6`、`interpolate: true`、帧序 `0,1,2,3,4,3,2,1` 乒乓）：
  - `pressurize_upgrade_cosmic`（寰宇支配）：闪电按 `cosmic_led.png` 的 5 帧粉色 `#e359cd → #ee7edc → #eea1e2 → #ee94e0 → #eed4ea` 脉冲变亮；加号（目标=悖论无限）按 `infinite_led.png` 的色相流循环橙 `#f27f0c` → 黄 `#f2e018` → 绿 `#23eb3e` → 青 `#17b9eb` → 紫 `#7a17eb`（原 led 色偏暗，统一提亮到 v≈0.92 保证小图标可读）。
  - `pressurize_upgrade_supreme`（至尊）：闪电保持静态至尊暗红；加号（目标=寰宇支配）跟随同一条 5 帧粉色脉冲。
  - 其余等级（原版、Evolved Mekanism、绝对/至尊本体）工厂贴图本身是静态的，保持静态贴图。

### 旧版模式（`fineGrained = false`）

- 同 1.6.6：同时装了 Evolved Mekanism 与 Mekanism Extras 时注册 `pressurize_upgrade_ultimate_overclocked`「终极增压升级（超频）」与 `pressurize_upgrade_ultimate_absolute`「终极增压升级（绝对）」两个物品，分别让终极机器跨入对应家族；否则只注册通用 `pressurize_upgrade`。任何有工厂等级的机器都能安装，每装 1 个越 1 级、最多越 `maxTierJump` 级，同一台机器只能装一种变体。

### 数据包覆盖（按等级 / 变体）

- 服务器数据包可放在 `data/<namespace>/mekatier/pressure_upgrades.json`（`/reload` 生效，重载后会重新同步给客户端用于悬停提示）：
```json
{
  "basic":                { "speed": 1.5, "energy": 2.0, "tier_jump": 1, "max_install": 4 },
  "ultimate_overclocked": { "speed": 2.0, "energy": 3.0 }
}
```
- 键为变体键：`basic`/`advanced`/`elite`/`ultimate_overclocked`/`ultimate_absolute`/`absolute`/`supreme`/`cosmic`/`overclocked`/`quantum`/`dense`/`multiversal`/`generic`，以及装了 Steam Era 时的 `steam`。字段均可省略：`speed`、`energy`（0.01~100，默认取配置的倍率）、`tier_jump`/`tierJump`（1~12，默认 1；每多 1 级在同一家族内额外多解锁一级，如 `basic` 设 2 → 解锁高级+精英）、`max_install`/`maxInstall`（1~64，默认取 `maxPerMachine`）。未知键/非法值会打 warn 并回退默认值。多个命名空间同时提供时，本模组命名空间先应用，其余按字典序后者覆盖前者。
- 通用升级（`generic`）仍按旧规则工作：`tier_jump` 不参与，越级数仍由 `maxTierJump` 与已装数量决定。

### 配置 / 显示 / 实现

- 配置：`config/mekatier-startup.toml`（STARTUP；`register` / `fineGrained` / `registerGeneric` 修改后需重启）。支持 Configured / Another Config Manager / NeoForge 内置配置屏；所有项带翻译键与悬停说明。
  - `pressureUpgrade.register`（默认 `true`）
  - `pressureUpgrade.fineGrained`（默认 `true`）
  - `pressureUpgrade.registerGeneric`（默认 `false`，仅 `fineGrained = true` 时生效）
  - `pressureUpgrade.speedMultiplier` / `energyMultiplier`（默认 1.0，0.1 ~ 10.0）
  - `pressureUpgrade.maxPerMachine`（默认 1，1 ~ 64）
  - `pressureUpgrade.maxTierJump`（默认 1，1 ~ 12；仅旧模式/通用升级生效）
- 安装：潜行右键或放入机器升级槽 20 tick；被拒绝时红色提示原因（无工厂等级 / 等级不匹配 / 已装其他变体 / 已装满 / 配置关闭）。
- 实现方式：每个变体都是 Mekanism `Upgrade` 枚举的真正扩展常量（`UpgradeEnumMixin`），因此安装动画、槽位校验、`EnumMap` 存储、NBT 持久化、同步、破坏掉落、GUI「Supported」图例与 MekaJadeUpgrades 图标全部复用原版逻辑。
- 等级判定：`TierContext.machineMaskOf` 在机器基础掩码上叠加已装升级授予的等级掩码（`PressureUpgradeKind.grantedMask(tier_jump)`），仅当机器基础掩码与升级来源等级匹配时生效；旧模式/通用升级仍走 `RecipeTiers.boostedMask(base, min(数量, maxTierJump), ...)`。速度/能耗倍率由 `MekanismUtilsMixin` 读取对应变体的生效参数（默认来自配置，可被数据包覆盖）。

## 已验证

在本地用 NeoForge 21.1.265 + Mekanism 10.7.19.85 的专用服务端实跑过（临时自测代码已从工程里删掉）：

- 1.0.0：7 条测试配方的 `requiredTier` 解析正确（含 `"elite"`、数字 `3`、缺失字段、非法值 `"legendary"` 按 basic 处理并打 warn）；单输入缓存按机器等级 0/1/2/3 过滤正确；真实工厂方块 360 tick 实测通过。
- 1.1.0：KubeJS 2101.7.2-build.381 + KubeJS Mekanism 2101.1.7-build.18 下，脚本 `.requiredTier('elite' / 1 / 不写 / 2)` 生成的配方等级分别为 2 / 1 / 无需 / 2；真实工厂 500 tick 实测通过；非法值 `'legendary'` 报明确错误且不生成配方。
- 1.3.0：
  - 脚本 `requiredTier('elite')` → 精英(2)，`requiredTier(1)` → 高级(1)，`requiredTier('basic')` → 基础(0)，`requiredTier('none')` 与不写 → 无需（不进入同步表）。
  - 模拟其他模组在配方加载后清空并 `replaceRecipes` 重建配方列表：`replaceRecipes` 钩子按配方 ID 重新盖章，2/2 条等级全部恢复；同步表同样来自按 ID 的缓存。
  - 临时禁用「把字段写进 KubeJS 配方 JSON」后重跑：等级依然通过脚本记录通道正确加载（`Loaded 2 recipe tier requirement(s) (2 from KubeJS scripts)`），说明 JSON 被改写/丢失字段时也不受影响。
- 1.3.1（本次）：
  - JEI 页面文本缩短为「无需」（悬停提示「无需工厂等级」），避免挡住槽位。
  - 普通机器（非工厂）上下文改为 `NON_FACTORY`：`无需` 配方照常可做，`basic` 及以上配方被过滤；基础工厂仍可做 `basic` 配方。已在服务端实测 `TierContext.allows` 各组合。
- 1.4.0：
  - 新增可选参数 `autoUpgrade`（默认 `true`，自动向上兼容）与 `allowedTiers`（明确等级列表），JSON 与 KubeJS 都支持。
  - 实测（服务端）7 种组合：默认 elite → `[精英,终极]`；`advanced + autoUpgrade(false) + ['advanced','ultimate']` → `[高级,终极]`；`elite + autoUpgrade(false)`（无数组）→ `[精英]`（修复了早期误含终极的 bug）；`['none','elite']` → `[普通机器,精英]`；无字段 → 全放行；`autoUpgrade(false) + requiredTier(1) + [0,3]` → `[基础,终极]`；`.allowedTiers(['elite'])` 单独 → `[精英]`；非法条目 `'legendary'` 报明确错误且不生成配方。
- 1.5.0：
  - 等级表示改为强制的 `命名空间:关键字`（如 `mekanism:basic`、`mekanism_extras:absolute`、`evolvedmekanism:quantum`）；数字与裸关键字全部废弃。
  - Mekanism Extras 与 Evolved Mekanism 分属独立命名空间（`mekanism_extras` / `evolvedmekanism`），不再共用一套等级命名；Evolved 的 `creative` 为最高等级。
- 1.5.1：
  - 修复两大附加模组等级共用序号导致的串门：Evolved 等级改为独立序号 8~12（超频/量子/致密/多元/创造），Mekanism Extras 保持 4~7；过滤改为机器能力掩码求交集，绝对机器不再能跑超频配方，反之亦然；自动向上兼容不再跨家族（至尊不会兼容超频配方）。
  - 修复 Evolved 工厂等级读取：改用 `FactoryTier` 序号而非 `BaseTier` 序号（Evolved 的 BaseTier 插在原版 CREATIVE 之后会导致错位）；Evolved Mekanism Extras 的混合工厂按同档位同时覆盖两个家族。
  - JEI 文案/配色修正：`evolvedmekanism:multiversal` 显示「多元」，超频=绿、量子=粉、致密=黄、多元与创造=黑。
  - `./gradlew build` 编译通过（Java 21）。以上 1.3/1.4 的历史用例使用了当时仍允许的裸关键字/数字写法。
- 1.5.2（本次，MekMM / 更多机器兼容）：
  - 识别 MekMM（More Machine，`com.jerry.mekmm` / `com.jerry.mekaf`）的工厂类：它们继承的是 `TileEntityConfigurableMachine` 而非 `TileEntityFactory`，以前会被当成「普通机器」导致等级判断失效；现在通过 `TierContext.machineMaskOf` 按 `tier` 字段的 `FactoryTier` 序号换算掩码（原版 0~3，Evolved 追加的 4~8 映射到超频~创造）。
  - 为 MekMM/mekaf 的 7 个工厂查找入口（`getRecipeForInput` 各重载）加上 `@Pseudo` Mixin，把机器等级压入上下文，修复其分拣/`inputProducesOutput` 直接查配方时绕过等级过滤、甚至把越级配方写进 monitor 缓存的问题；未安装 MekMM 时这些 Mixin 会被静默跳过。
  - JEI：反射扫描 `MoreMachineRecipeViewerRecipeType` 的配方类型并统一挂上等级标签装饰器；KubeJS：给 `mekmm` 命名空间的配方 schema 也挂上 `requiredTier` / `autoUpgrade` / `allowedTiers`。
  - 离线反射测试通过：原版 0~3 与 Evolved 4~8 的等级换算、MoreMachine / mekaf 工厂掩码、普通 MekMM 机器按「无需」处理、各等级过滤组合（advanced mekaf 可跑 basic 不可跑 ultimate/absolute；overclocked 可跑 overclocked 不可跑 absolute；creative 可跑 multiversal 不可跑 absolute 等）。
  - 后续复核（MekMM 1.4.3 + Mekanism 10.7.20.86）：7 个 MekMM/mekaf 工厂 Mixin 的目标类、`tier` 字段与 `getRecipeForInput` 描述符未变；Mekanism 的 `updateAndProcess` 新重载仍委托到被包住的 `updateAndProcess()Z`，各配方缓存签名与公开查找路径均仍经过已挂钩的循环方法；新增的 meklm 大型机器属于非工厂机器，按「无需」处理，`MoreMachineInputRecipeCache$TripleItem` 继承 `TripleInputRecipeCache` 由现有 Mixin 覆盖；JEI 与 KubeJS 接口未变。无需改代码，1.5.2 继续兼容。
- 1.6.0（本次，增压升级）：
  - 新增 STARTUP 配置 `config/mekatier-startup.toml`（5 项：注册开关、速度倍率、能量倍率、单机最大安装数、最大越级数；默认 1 倍 / 1 个 / 1 级）。
  - 新增 `ItemPressureUpgrade` 与三个物品 ID（`pressurize_upgrade` / `pressurize_upgrade_emek` / `pressurize_upgrade_meke`），按 Mekanism Extras 与 Evolved Mekanism 的安装情况条件注册；同一张贴图 `pressurize_upgrade.png` 用于三个模型；JEI/语言文件补齐中英文名称与 tooltip。
  - 等级判定：`TierContext.machineMaskOf` 在基础掩码上叠加增压升级带来的越级位（`RecipeTiers.boostedMask`），直系家族内向上越级，终极机器按升级变体跨越到 EMek 或 MekE 家族；普通机器仍然只有「无需」且无法安装。
  - 安装限制：`BasicInventorySlotMixin` 拦截升级槽的 `isItemValid` / `isItemValidForInsertion`，没有工厂等级的机器、达到安装上限或已装有另一种后缀的机器不能放入；`TileComponentUpgradeMixin` 负责 20 tick 安装、NBT 持久化（`MekatierPressureCount` / `MekatierPressureKind`）并在安装后重算速度/能量；`BlockDropsEvent` 在机器被破坏时返还增压升级物品。
  - 速度/能量：`MekanismUtilsMixin` 在 `getTicksD`（耗时除以速度倍率）与 `getEnergyPerTick`（乘以能量倍率）末尾挂钩，倍率为 1.0 时直接走原值。
  - 离线逻辑测试通过：`终极 + EMek → 超频（不含绝对）`、`终极 + MekE → 绝对（不含超频）`、配方 A（超频）只能被 EMek 机器执行、配方 B（绝对）只能被 MekE 机器执行；越 2 级分别到量子/至尊；普通等级直系升级（高级+1→精英，+2→精英+终极，+3 EMek→超频）；超频+1→量子、无限/创造封顶；EMExtras 混合工厂同时升两家族；无附加模组时终极+1不变。
  - 安装流程修复与 GUI 可见性：全部注入由 MixinExtras `@WrapMethod` 改为原生 `@Inject`（`tickServer` HEAD 安装、`serialize`/`deserialize` 读写 NBT、`getTicksD`/`getEnergyPerTick` 改返回值），Mixin 调试日志可直接看到每个注入是否生效；新增 `PressureUpgradeSyncData` 并挂到 `TileComponentUpgrade.getSpecificSyncableData`，把安装数量/种类同步到客户端；新增客户端 `GuiSupportedUpgradesMixin`，在升级窗口「Supported」图例里追加增压升级图标（未安装时按是否可安装决定是否变灰、已安装时显示数量与悬停提示）；`ItemPressureUpgrade.useOn` 补齐潜行右键直接安装。
  - `./gradlew build` 编译通过，产物 `build/libs/mekatier-1.6.0.jar`。
- 1.6.1（Mekanism Extras 1.4.3 兼容）：
  - 核对新版本：`ExtraFactoryTier` 仍为绝对/至尊/寰宇支配/悖论无限 4 档；`TileEntityExtraFactory` 仍走 `MekanismUtils.getTicks` / `getOperationsPerTick`（速度倍率生效），能量容器仍是 `MachineEnergyContainer` 子类（`MekanismUtils.getEnergyPerTick`，能量倍率生效）；新增内容为矩阵能量、`FactoryChemicalUpgrade` 配方与对应合成混入，均与等级过滤无关；其 `MixinRecipeCacheLookupMonitor` 注入 `loadSavedData`，与本模组包住 `updateAndProcess` 不冲突。
  - 补漏：Mekanism Extras 自己集成的 `mekaf` 进阶工厂（`TileEntityExtraAdvancedFactoryBase`：洗矿/溶解/结晶等）和 `mekmm` 工厂（`TileEntityExtraMoreMachineFactory`：冲压/种植/复制等）`tier` 字段同样是 `ExtraFactoryTier`，此前 `TierContext.addonFactoryMask` 没认出它们会被当成无工厂等级机器；现已纳入 Extras 家族（绝对~悖论无限）。
  - `./gradlew build` 编译通过，产物 `build/libs/mekatier-1.6.1.jar`。
- 1.6.2（增压升级改为原生 `Upgrade` 枚举扩展，修复 GUI / Jade 不显示）：
  - 根因：之前把增压升级存在自定义字段里，Mekanism 原版升级窗口与 MekaJadeUpgrades 都只遍历 `Upgrade` 枚举，所以始终看不到它；同时 1.6.1 之前安装链路并未真正成功（日志无 `Installed pressure upgrade`）。
  - 新增 `UpgradeEnumMixin`：在 `Upgrade.<clinit>` 末尾追加 `PRESSURIZE_UPGRADE`（或 EMek/MekE 两个），按当前已加载模组与配置决定，重建 `$VALUES` / `CODEC` / `BY_ID` / `STREAM_CODEC`（保留 Extras 的 `gas`→`CHEMICAL` 别名，追加顺序与 Extras 的 MixinUpgrade 兼容）；`getMax` 对增压升级返回配置的 `maxPerMachine`。
  - 新增 `TileEntityMekanismMixin`：仅对有工厂等级的机器把增压升级加入 `getSupportedUpgrade()`；`TierContext.isTieredMachine` 改为按类型/类名判定（构造期 `tier` 字段尚未赋值，旧的反射取值会误判）。
  - 新增 `UpgradeUtilsMixin`：`UpgradeUtils.getItem` 对增压升级返回对应物品（原版是 switch 原版常量的 ordinal，会越界）；未注册物品时兜底返回 AIR。
  - 新增 `MekaJadeUpgradesMixin`（`@Pseudo`）：为 MekaJadeUpgrades Fixed 的 `UpgradeProvider.item(Upgrade)` 补上增压升级的物品图标；数据本身已由该模组的 `Upgrade.values()` 遍历自动带上。
  - `TileComponentUpgradeMixin` 精简：只保留槽位绑定、按规则拦截安装 tick、安装/移除后重算速度能量与提示、旧版 `MekatierPressureCount/Kind` NBT 迁移；`PressureUpgradeSyncData` / `GuiSupportedUpgradesMixin` / `PressureUpgradeHolder` / `BlockDropsEvent` 掉落补丁全部删除。`ItemPressureUpgrade` 改为继承 `ItemUpgrade`。
  - `./gradlew build` 编译通过，产物 `build/libs/mekatier-1.6.2.jar`。
- 1.6.3（Evolved Mekanism 新机器 / 新配方类型兼容）：
  - 背景：Evolved Mekanism 1.3.0 新增了 7 种配方类型（`evolvedmekanism:melting` 熔融机、`solidifying` 凝固仓、`alloying` 合金炉/合金工厂、`fluid_combining` 流体融合机、`fluid_alloying` 流体合金炉、`chemixing` 化学混合机、`apt` 反物质原分子嬗变）以及对应的合金工厂（`basic..creative_alloying_factory`）。它们都是 `MekanismRecipe` 子类，配方缓存也继承原版 `SingleInputRecipeCache` / `DoubleInputRecipeCache` / `TripleInputRecipeCache`，所以等级盖章与查找过滤本身已经生效；缺的是外围三处：
  - JEI：`MekatierJeiPlugin` 的反射扫描列表加上 `fr.iglee42.evolvedmekanism.recipeviewers.EMRecipeViewersTypes`，7 个配方页面（熔融/凝固/合金/流体融合/流体合金/化学混合/APT）现在和原版 Mekanism 页面一样显示左下角等级文字与悬停提示。
  - KubeJS：`MekatierKubeJSPlugin` 给 `evolvedmekanism` 命名空间的配方 schema 也挂上 `.requiredTier(...)` / `.autoUpgrade(...)` / `.allowedTiers(...)`（`evolvedmekanism:melting` 等 schema 由数据包 `data/evolvedmekanism/kubejs/recipe_schema/*.json` 提供，例如整合包里的 KubeJS Mekanism Extends；没有 schema 的 `fluid_combining` / `fluid_alloying` 落在 KubeJS 的通用未知 schema 上，同样可调用）。
  - 合金工厂分拣漏洞：`TileEntityAlloyingFactory.findRecipe` 走 EMek 自己的 `IFindRecipes.findTypeBasedRecipe`，逐个原料缓存的分支已由 `BaseInputCacheMixin` 过滤，但它的「复杂原料」集合分支只跑原谓词；新增 `@Pseudo` 的 `EvolvedAlloyingFactoryMixin` 在方法 HEAD 用反射重实现 `findRecipe`（不引用 EMek 编译期类型，`require = 0` 容错），把 `TierContext.allowsObject` 套进查找谓词，合金工厂（基础~创造 5 个新档位，按 `FactoryTier` 序号 4~8 换算）自动整理/分拣时也不会挑中等级不够的合金配方。
  - 行为不变：熔融机、凝固仓、合金炉、流体融合机、流体合金炉、化学混合机都是没有工厂等级的普通机器，照旧只能做「无需」配方、升级槽也不能装增压升级；带 `requiredTier` 的融化/凝固配方只有（未来或附加的）对应工厂才能跑。
  - 顺带核对：EMek 的 `TileEntityChemixer` / `TileEntityFluidAlloyer` / `TileEntitySolidifier` 走原版 `ITripleRecipeLookupHandler` 默认方法 → `TripleInputRecipeCache.findFirstRecipe(Level, A, B, C)` 私有循环（`TripleInputRecipeCacheMixin` 已覆盖）；`TileEntityFluidCombiner` 走 `DoubleInputRecipeCache`（`DoubleInputRecipeCacheMixin` 已覆盖）；`TileEntityMelter` 用原版 `InputRecipeCache$SingleItem`（`SingleInputRecipeCacheMixin` 已覆盖）；APT 多方块用 `InputRecipeCache$ItemChemical`（`EitherSideInputRecipeCacheMixin` 已覆盖）；EMek 自己的 `combining_factory` 等仍是原版 `TileEntityCombiningFactory` + EMek 混入（按 `TileEntityFactory` 处理）。
  - `./gradlew build` 编译通过，产物 `build/libs/mekatier-1.6.3.jar`。
- 1.6.4（元数据补全）：
  - `META-INF/neoforge.mods.toml` 补上可选依赖声明：`evolvedmekanism`（Evolved Mekanism，`[1.3.0,)`）、`mekanism_extras`（Mekanism Extras，`[1.4.0,)`）、`emextras`（Evolved Mekanism Extras，`[1.2.0,)`）、`mekmm`（More Machine，`[1.4.0,)`），均为 `type="optional"`、`ordering="AFTER"`、`side="BOTH"`；不装不会报错，装了 NeoForge 能正确排序加载。
  - `./gradlew build` 编译通过，产物 `build/libs/mekatier-1.6.4.jar`。
- 1.6.5（兼容 KubeJS Mekanism Extends）：
  - 背景：KubeJS Mekanism Extends（`kubejs_mekanism_extends`）以数据包形式提供 `evolvedmekanism`（alloying/melting/solidifying/chemixing/apt）、`mekmm`（lathe/planting/recycler/rolling_mill/stamper）、`mekanismsun`（alloying/assemble/transmutation）三个命名空间的配方 schema。
  - KubeJS：`MekatierKubeJSPlugin` 给 `mekanismsun` 命名空间也挂上 `.requiredTier(...)` / `.autoUpgrade(...)` / `.allowedTiers(...)`；至此该扩展提供的三个命名空间全部可用（`mekmm`、`evolvedmekanism` 在 1.6.3 已加）。
  - JEI：`MekatierJeiPlugin` 的扫描列表加上 `com.hamburger0abcde.mekanismsun.client.recipe_viewer.type.MSRecipeViewerRecipeTypes`，Mekanism Sun 的合金/装配/嬗变/冷冻等配方页面也会显示所需等级。
  - `META-INF/neoforge.mods.toml` 增加可选依赖 `kubejs_mekanism_extends`（`[2101.0.0,)`）与 `mekanismsun`（`[1.1.1,)`）。
  - 核对：Mekanism Sun 的配方类（`BasicItemItemChemicalRecipe`、`FreezeRecipe`、`BasicTransmutationRecipe` 等）都继承 `MekanismRecipe`，缓存继承原版 `TripleInputRecipeCache` / `SingleItem` / `SingleFluid`，等级盖章与查找过滤自动生效；其机器（`TileEntityAlloyer/Assembler/Transmutator` 等）是普通机器，按既有规则只做「无需」配方。
  - `./gradlew build` 编译通过，产物 `build/libs/mekatier-1.6.5.jar`。
- 1.6.6（游戏内调配置）：
  - 调研结论：市面上的游戏内配置编辑模组里，**Configured**（MrCrayfish）与 **Another Config Manager** 都原生自动发现 NeoForge `ModConfigSpec` 配置（含 STARTUP）并生成界面，对模组作者零代码；Configured 还提供 `IModConfigProvider`/`IModConfig`/`ConfigScreenHelper` API 供非 `ModConfigSpec` 配置接入，兼容面最广，故以它为主要兼容目标，ACM 及 NeoForge 内置 `ConfigurationScreen` 顺带兼容。YACL / Cloth Config 是需要手写界面的 GUI 库，SuperMartijn642's Config Library / Mezz Config / (toma) Configuration 是各自的独立配置体系，对已有 `ModConfigSpec` 的模组都要重写配置定义，因此不选。
  - `MekatierConfig`：给分组与 5 个配置项都加了 `.translation("mekatier.configuration.*")` 翻译键；`register` 标 `.gameRestart()`，编辑器会提示需重启（其余倍率/上限项保持默认，保存并重载后立即生效）。
  - 语言文件 `zh_cn.json` / `en_us.json` 补全 `mekatier.configuration.*`（Configured / NeoForge 内置屏用，含 `.tooltip`）与 `config.mekatier.section.*` / `config.mekatier.option.*`（Another Config Manager 用）两套键；另补屏幕标题 `mekatier.configuration.title`、`...type.startup`、`...section.mekatier.startup.toml.title`。
  - 新增 `MekatierClientIntegration`（仅客户端调用）：当 Configured 与 Another Config Manager 都未安装时，通过 `modContainer.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new)` 注册 NeoForge 内置配置屏；装了任一编辑器则不注册，避免它们因为「已有工厂」而跳过本模组（它们生成的界面更丰富且支持搜索/默认值/重启提示）。
  - `neoforge.mods.toml` 增加可选客户端依赖 `configured`（`[2.6.0,)`）与 `another_config_manager`（`[1.1.0,)`）。
  - `./gradlew build` 编译通过，产物 `build/libs/mekatier-1.6.6.jar`。

- 1.6.7（增压升级精细化管理 + 数据包逐等级效果）：
  - 新增 STARTUP 配置 `pressureUpgrade.fineGrained`（默认 `true`）与 `pressureUpgrade.registerGeneric`（默认 `false`，仅精细模式开启时生效）。
  - 精细模式：每个工厂等级一个专属增压升级（基础/高级/精英恒有；EMek 与 MekE 家族按已装模组条件追加，双附加共 12 种），只能装在对应等级工厂上，授予下一等级能力；旧 EMek/MekE 双变体改名为「终极增压升级（超频）」「终极增压升级（绝对）」并连物品 ID 一起换为 `pressurize_upgrade_ultimate_overclocked` / `pressurize_upgrade_ultimate_absolute`；`maxTierJump` 在精细模式失效。
  - `PressureUpgradeKind` 重构为带来源/目标等级与家族信息的枚举；`PressureUpgradeTypes` 在一次性的 `Upgrade.<clinit>` 快照里记录实际追加的常量与模式，后续运行逻辑读取快照而非实时配置，保证物品注册与枚举/规则一致。
  - 新增 `PressureUpgradeEffects` + `PressureUpgradeDataLoader`（服务端数据包监听 `data/<ns>/mekatier/pressure_upgrades.json`）+ `PressureEffectSyncPayload` / `ClientPressureEffectSync`：按变体覆盖 `speed`/`energy`/`tier_jump`/`max_install`，默认取配置，重载后同步客户端用于 tooltip。
  - 安装校验新增 `WRONG_TIER`；精细模式下按 `TierContext.baseMachineMaskOf` 与 `PressureUpgradeKind.sourceMask()` 匹配（EMExtras 混合工厂接受两家族升级）；同台机器仍只允许一种变体。
  - `TierContext.machineMaskOf` 精细模式改用 `base | kind.grantedMask(tier_jump)`（来源等级匹配时）；速度/能耗按已装变体的生效参数计算。
  - 新增独立创造模式标签页 `mekatier:pressure_upgrades`（语言键 `itemGroup.mekatier.pressure_upgrades`），12 个新物品模型共用现有 `pressurize_upgrade.png`；删除 `pressurize_upgrade_emek/meke` 旧模型与旧 NBT 迁移代码；中英文语言文件、配置翻译键同步补齐。
  - `./gradlew build` 编译通过，产物 `build/libs/mekatier-1.6.7.jar`。

- 1.6.8（修复升级窗口名称重复）：
  - Mekanism 升级窗口用 `gui.mekanism.upgrade`（`%1$s升级` / `%1$s Upgrade`）拼接 `Upgrade.getTranslationKey()` 显示名称，而 1.6.7 把枚举语言键指到了物品名（`基础增压升级`），导致窗口里显示成「基础增压升级升级」。
  - `PressureUpgradeKind` 新增 `upgradeLangKey()`（`upgrade.mekatier.<dataKey>`），`UpgradeEnumMixin` 改用该键；中英文语言文件新增 13 个 `upgrade.mekatier.*` 不带「升级/Upgrade」后缀的短名（如 `基础增压` → 窗口显示 `基础增压升级`），物品名与配方/数据包键不变。
  - `./gradlew build` 编译通过，产物 `build/libs/mekatier-1.6.8.jar`。

- 1.6.9（逐等级增压升级贴图）：
  - 12 种精细增压升级各自使用独立贴图 `pressurize_upgrade_<变体键>.png`，模型 `layer0` 指向对应贴图；通用 `pressurize_upgrade.png` 不变。
  - 只给闪电（本体）与左上角「+」上色：闪电 = 本级工厂 led 色带颜色，加号 = 升级到的目标等级 led 色带颜色；加号与闪电的暗部阴影按原图比例自动从主色派生，其余像素原样保留。
  - 各级配色与推导见上文「贴图配色」小节；另存一张 8 倍放大总览 `pressure_upgrade_preview.png`。
  - `./gradlew build` 编译通过，产物 `build/libs/mekatier-1.6.9.jar`。

- 1.6.10（寰宇支配 / 悖论无限相关升级改为动画贴图）：
  - `pressurize_upgrade_cosmic.png` 与 `pressurize_upgrade_supreme.png` 改为 16×80 的 5 帧动画贴图，各配一个 `.png.mcmeta`（`frametime 6`、`interpolate true`、`frames [0,1,2,3,4,3,2,1]`）。
  - 寰宇支配升级：闪电按 `mekanism_extras` 的 `cosmic_led.png` 5 帧粉色脉冲；加号（目标悖论无限）按 `infinite_led.png` 色相流循环（橙→黄→绿→青→紫，提亮到 v≈0.92）。
  - 至尊升级：闪电静态，加号（目标寰宇支配）跟着粉色脉冲动画。
  - 静态总览 `pressure_upgrade_preview.png` 已按首帧刷新，新增动画逐帧总览 `pressure_upgrade_animated_preview.png`（上行寰宇支配、下行至尊，各 5 帧）。
  - `./gradlew build` 编译通过，产物 `build/libs/mekatier-1.6.10.jar`。

- 1.6.11（手改贴图版）：
  - 全部 13 张增压升级贴图由作者手工重绘（更精细的「+」与闪电像素造型；寰宇支配 5 帧动画改为加号变色+闪电粉色脉冲，至尊 5 帧动画改为闪电暗红高光+加号变亮），尺寸与 `.png.mcmeta`（16×80、5 帧、乒乓 8 步）保持不变，模型引用未动。
  - `pressure_upgrade_preview.png` 与 `pressure_upgrade_animated_preview.png` 按手改后的贴图重新生成。
  - `./gradlew build` 编译通过，产物 `build/libs/mekatier-1.6.11.jar`。

## 安装 / 构建

- 运行需要：NeoForge 21.1.x、Mekanism 10.7.x（`neoforge.mods.toml` 里把 mekanism 声明为必需依赖）。
- 可选：KubeJS 2101.7.x + KubeJS Mekanism 2101.1.x + KubeJS Mekanism Extends 2101.0.x（均声明为 optional 依赖，装了才启用脚本扩展）；JEI 19.64.x（声明为 optional 客户端依赖，装了才显示左下角等级文字）；Jade + MekaJadeUpgrades（Fixed 分支）装了才会在 Jade 提示里显示增压升级图标；Mekanism Extras / Evolved Mekanism / Evolved Mekanism Extras / More Machine (MekMM) / Mekanism Sun 均通过反射 + `@Pseudo` Mixin 按需兼容，并声明为 optional 依赖，不装也不影响。
- 构建：克隆仓库后，先把以下编译依赖 jar 放进 `libs/`（仓库不包含第三方 jar，避免再分发）：`Mekanism-1.21.1-10.7.19.85.jar`、`kubejs-neoforge-2101.7.2-build.381.jar`、`rhino-2101.2.7-build.85.jar`、`jei-1.21.1-neoforge-19.64.0.455.jar`、`Jade-1.21.1-NeoForge-15.11.0.jar`；然后运行 `./gradlew build`，产物在 `build/libs/mekatier-1.6.15.jar`。
- 配置文件：`config/mekatier-startup.toml`（STARTUP 类型，`register` 修改后需重启；多人游戏客户端与服务端需保持一致，否则会因注册表不同步而无法进服）。游戏内可直接用 Configured / Another Config Manager（或未装编辑器时 NeoForge 内置配置屏）编辑。
- `libs/` 放的是 Mekanism 1.21.1-10.7.19.85、KubeJS/Rhino/JEI 与 Jade 15.11.0 的 jar（仅作编译依赖，不随模组分发、运行时不强制需要；已通过 `.gitignore` 排除，克隆后需自行放入）。

## 实现（给想改的人看）

- `MekanismRecipeMixin`：给 `MekanismRecipe` 基类加一个 `int` 字段（实现 `RecipeTierAccess`，默认 `-1` 即「无需」），所以所有 Mekanism 配方类型都自动带上这个字段。
- `RecipeManagerMixin`：
  - `apply` 结束时读取每条配方原始 JSON 的 `requiredTier`，连同 KubeJS 脚本执行时记录的等级，一起放进按配方 ID 索引的 `RecipeTierCache`，然后给当前所有配方对象盖章。
  - `replaceRecipes` 结束时再按 ID 从缓存重新盖章（客户端收网络包重建配方、服务端其他模组替换配方列表都走这里）。
- `MekatierNetwork` + `TierSyncPayload` + `ClientTierSync`：数据包同步 / 登录时把「配方 ID → 等级」表发给玩家，客户端存进同一份缓存并给当前配方盖章，供 JEI 显示。
- `RecipeCacheLookupMonitorMixin` / `TileEntityFactoryMixin`：机器每次刷新配方/分拣背包时，把“当前机器的等级”压进线程本地栈（`TierContext`）。`TierContext.machineMaskOf` 负责把不同模组的机器换算成能力掩码：原版 `TileEntityFactory` 按 `FactoryTier` 序号、Mekanism Extras 的三种工厂（`TileEntityExtraFactory` 及其 `mekaf`/`mekmm` 集成工厂）按 `ExtraFactoryTier`、Evolved Mekanism 的工厂按 `FactoryTier`、Evolved Mekanism Extras 的混合工厂按 `EMExtraFactoryTier`、MekMM/mekaf 工厂按 `FactoryTier` 序号（含 Evolved 追加档位），其余普通机器一律无工厂等级（`PLAIN_MACHINE_MASK`）。
- `SingleInputRecipeCacheMixin`、`DoubleInputRecipeCacheMixin`、`TripleInputRecipeCacheMixin`、`EitherSideInputRecipeCacheMixin`、`RotaryInputRecipeCacheMixin`、`BaseInputCacheMixin`：在 Mekanism 配方缓存查找的循环里加上 `TierContext.allows(...)` 过滤；没有机器上下文时一律放行。
- `MekatierKubeJSPlugin` + `kubejs.plugins.txt`：可选的 KubeJS 插件，给 `mekanism`、`mekmm`、`evolvedmekanism`、`mekanismsun` 命名空间下所有配方 schema 挂上 `.requiredTier(...)`、`.autoUpgrade(...)`、`.allowedTiers(...)` 函数：写进配方 JSON，同时记进 `RecipeTierCache` 的脚本通道。
- `MekatierJeiPlugin` + `RequiredTierDecorator`：JEI 插件，遍历 `RecipeViewerRecipeType` 中配方类为 `MekanismRecipe` 的类型，并通过反射扫描 `MoreMachineRecipeViewerRecipeType`、`evolvedmekanism` 的 `EMRecipeViewersTypes` 与 Mekanism Sun 的 `MSRecipeViewerRecipeTypes` 的配方类型，统一注册 `IRecipeCategoryDecorator`，在左下角画等级文字并处理悬停 tooltip。
- `EvolvedAlloyingFactoryMixin`（`@Pseudo`，Evolved Mekanism）：在 `TileEntityAlloyingFactory.findRecipe` 的 HEAD 反射重实现（不引用 EMek 类型，`require = 0` 容错），调 `IFindRecipes.findTypeBasedRecipe` 时给谓词套上一层 `TierContext.allowsObject`，补齐 EMek 合金工厂「复杂原料」分支的分拣过滤；未安装 EMek 或 EMek 改签名时静默跳过/回退原方法。
- `mekmm/Mekmm*FactoryMixin`（7 个 `@Pseudo` Mixin）：给 MekMM / mekaf 各类工厂的 `getRecipeForInput` 重载压入机器等级上下文，防止分拣/`inputProducesOutput` 直接查配方时绕过等级过滤。
- 增压升级相关：`MekatierConfig`（STARTUP 配置）、`MekatierRegistry`（条件注册物品与创造模式标签页入口）、`ItemPressureUpgrade`（继承 `ItemUpgrade`，潜行右键校验 + 失败原因提示 + tooltip）、`PressureUpgrades`（安装资格/越级/速度能量倍率/失败提示/物品查询）、`PressureUpgradeKind`（通用 / EMek / MekE）、`PressureUpgradeTypes`（保存枚举扩展出来的常量并做种类互查）、`UpgradeEnumMixin`（向 `Upgrade` 枚举追加常量并重建 lookups、`getMax` 接配置）、`TileEntityMekanismMixin`（给有工厂等级的机器追加支持升级）、`TileComponentUpgradeMixin`（槽位绑定、安装 tick 拦截、安装/移除后重算速度能量、旧 NBT 迁移）、`UpgradeUtilsMixin`（增压升级 → 物品）、`PressureUpgradeSlot` + `UpgradeInventorySlotMixin`（升级槽绑定所属机器）、`BasicInventorySlotMixin`（升级输入槽按规则校验）、`MekanismUtilsMixin`（速度/能量倍率）、`MekaJadeUpgradesMixin`（`@Pseudo`，给 MekaJadeUpgrades Fixed 补图标），以及 `RecipeTiers.boostedMask` / `TierContext.machineMaskOf`（越级后的能力掩码）。
