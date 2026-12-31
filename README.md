# Mekanism Recipe Tier (mekatier)

Mekanism Recipe Tier 是一款专为整合包作者制作的**Minecraft 1.21.1 / NeoForge **模组，它允许在写 Mekanism 配方时可选声明所需**最低工厂等级**。支持普通配方 JSON 和 **KubeJS** 脚本，兼容 **JEI** 显示所需等级。

## 开源与 AI 声明

- MIT License 开源。
- 代码完全由 AI 生成，未经系统性专业审计；贴图人工绘制 + AI 修改；仅人工初步测试，不保证无 bug。
- 欢迎提 Issue/PR，作者与代码生成工具不对使用后果负责，使用前请备份。

## 核心规则

- 不写 `requiredTier`：无需等级，所有机器都能做（同原版）。否则默认**自动向上兼容**：该等级及以上的工厂才能跑。
- 可关自动兼容，改用 `allowedTiers` 精确指定可执行等级。
- 等级需写成 **`命名空间:关键字`**（如 `"mekanism:basic"`）

## 等级表

| 写法 | 等级 | JEI 颜色 |
| --- | --- | --- |
| 不写 / `"mekanism:none"` | 无需 | 灰 |
| `"mekanism:basic"` | 基础 | 绿 |
| `"mekanism:advanced"` | 高级 | 橙红 |
| `"mekanism:elite"` | 精英 | 蓝 |
| `"mekanism:ultimate"` | 终极 | 紫 |
| `"mekanism_extras:absolute"` | 绝对 | 黄 |
| `"mekanism_extras:supreme"` | 至尊 | 暗红 |
| `"mekanism_extras:cosmic"` | 寰宇支配 | 淡紫 |
| `"mekanism_extras:infinite"` | 悖论无限 | 绿 |
| `"evolvedmekanism:overclocked"` | 超频 | 绿 |
| `"evolvedmekanism:quantum"` | 量子 | 粉 |
| `"evolvedmekanism:dense"` | 致密 | 黄 |
| `"evolvedmekanism:multiversal"` | 多元 | 黑 |
| `"evolvedmekanism:creative"` | 创造 | 黑 |

两大附加模组家族（Mekanism Extras / Evolved Mekanism）**等级完全独立，互不通用**；自动向上兼容也只在同家族内升级。也接受 `required_tier` 别名。值写错不会导致加载失败，日志会打印 warn 并按 `mekanism:basic` 处理。

## 自动升级与明确列表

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

- `autoUpgrade`：`true`（默认）＝该等级或更高；`false`＝只看 `allowedTiers`。
- `allowedTiers`：能跑该配方的等级数组，可含 `"mekanism:none"`（普通机器也能跑）。
- 写了 `allowedTiers` 而未写 `autoUpgrade` → 自动按 `false` 处理。
- 关了 `autoUpgrade` 但没写 `allowedTiers` → 精确只要 `requiredTier` 那一级。
- 数组含非法等级 → 报明确错误，该配方不生成。

## KubeJS 用法

KubeJS + KubeJS Mekanism 被加载时可用，所有 `mekanism` 配方构造器多出链式方法 `.requiredTier(...)`、`.autoUpgrade(...)`、`.allowedTiers(...)`：

```js
event.recipes.mekanism.smelting('minecraft:iron_ingot', 'minecraft:iron_ore')
    .requiredTier('mekanism:elite')                        // 精英及以上

event.recipes.mekanism.crushing('minecraft:gravel', 'minecraft:cobblestone')
    .requiredTier('mekanism:advanced').autoUpgrade(false)
    .allowedTiers(['mekanism:advanced', 'mekanism:ultimate'])  // 仅高级、终极

event.recipes.mekanism.crushing('minecraft:sand', 'minecraft:dirt')
    .allowedTiers(['mekanism:elite'])                      // 只写列表＝自动关闭向上兼容

event.recipes.mekanism.smelting('minecraft:diamond', 'minecraft:glowstone')
    .requiredTier('mekanism_extras:absolute')              // 附加模组等级
```

- 参数同 JSON，必须 `namespace:keyword` 字符串
- 值写错会在 KubeJS 日志报明确错误，该配方不生成（不会静默变 basic）。
- 覆盖 KubeJS Mekanism 全部配方类型，以及 `mekmm`、`evolvedmekanism` 命名空间（如 `event.recipes.evolvedmekanism.melting(...)`）。
- 底层会往配方 JSON 补 `requiredTier` 字段，同时按配方 ID 单独记录等级，防止字段被其他模组重写丢失。
- KubeJS 未加载时插件类不加载，模组照常工作。

## JEI 显示

- 每个 Mekanism 配方页左下角显示所需等级小字（含 KubeJS 配方、Evolved Mekanism 与 MekMM 页面）。
- 装了 **Mekanism Steam Era** 时：默认配方显示「蒸汽」（橙），原「无需」显示「普通」（灰）。
- 悬停 tooltip 显示「无需工厂等级」或「最低所需工厂等级」；指定明确列表的配方额外显示「可执行机器：基础、终极」等。
- 等级表由服务端同步，多人游戏也能正确显示。

## 行为说明

- 过滤在 Mekanism 配方缓存查找层：跳过等级不够的配方并**继续往后找**，所以同输入有基础+精英配方时基础工厂正常跑基础配方。
- 支持所有带配方缓存的 Mekanism 机器：单输入、双输入、三输入、任一侧输入、旋转冷凝机及全部工厂（含自动整理/分拣）。
- 等级按配方 ID 缓存于服务端与客户端，`RecipeManager.replaceRecipes` 时重新盖章，配方编辑类模组重建列表也不丢。
- 客户端/JEI/EMI 不经过机器上下文，永远看到全部配方（仅多显示一行等级）。
- `/reload` 后重新解析等级并同步客户端。

## 增压升级（Pressure Upgrade）

STARTUP 配置 `pressureUpgrade.fineGrained`（默认开）决定模式，修改需重启。

**精细模式（默认）**
- 每个工厂等级有专属增压升级，只能装在自身等级工厂，装上后可执行**下一等级**配方；等级不匹配/已装其他变体/达上限时拒绝安装。
- 注册清单按已装模组裁剪：`_basic`、`_advanced`、`_elite` 恒有；装 Evolved Mekanism 追加 `_ultimate_overclocked`→超频、`_overclocked`→量子、`_quantum`→致密、`_dense`→多元、`_multiversal`→创造；装 Mekanism Extras 追加 `_ultimate_absolute`→绝对、`_absolute`→至尊、`_supreme`→寰宇支配、`_cosmic`→悖论无限。两家都装共 12 种；悖论无限、创造为顶层无对应升级。
- `maxTierJump` 精细模式不生效。
- 蒸汽升级 `pressurize_upgrade_steam`（仅装 Steam Era 时注册）：只能装蒸汽机器，让裸蒸汽机器执行 `mekanism:none` 配方。
- 通用升级 `pressurize_upgrade`：精细模式默认不注册，`registerGeneric` 开启后才注册，沿用旧规则。
- 每台机器允许份数 = 数据包 `max_install`（默认 `maxPerMachine`）；同等级多份不叠加等级。
- 所有升级物品在独立创造标签页「增压升级」（`mekatier:pressure_upgrades`）。

**旧模式（`fineGrained = false`）**
- 两家附加都装时注册 `_ultimate_overclocked` 与 `_ultimate_absolute` 分别让终极机器跨入对应家族；否则只注册通用 `pressurize_upgrade`。任何有工厂等级的机器可装，每个越 1 级、最多越 `maxTierJump` 级，同机器只能装一种变体。

**数据包覆盖**：`data/<namespace>/mekatier/pressure_upgrades.json`（`/reload` 生效），键为变体键，字段 `speed`、`energy`、`tier_jump`、`max_install` 均可省略，非法值打 warn 回退默认。

**配置** `config/mekatier-startup.toml`（STARTUP）：
- `pressureUpgrade.register`（默认 true）
- `pressureUpgrade.fineGrained`（默认 true）
- `pressureUpgrade.registerGeneric`（默认 false）
- `pressureUpgrade.speedMultiplier` / `energyMultiplier`（默认 1.0，0.1~10.0）
- `pressureUpgrade.maxPerMachine`（默认 1，1~64）
- `pressureUpgrade.maxTierJump`（默认 1，1~12；仅旧模式/通用升级生效）

## 安装 / 构建

- 运行需要：NeoForge 21.1.x、Mekanism 10.7.x（必需依赖）。
- 可选：KubeJS 2101.7.x、KubeJS Mekanism 2101.1.x、JEI 19.64.x、MekaJadeUpgrades、Mekanism Extras、Evolved Mekanism、Evolved Mekanism Extras、MekMM、Mekanism Sun。
- 构建：把编译依赖 jar 放进 `libs/`（`Mekanism-1.21.1-10.7.19.85.jar`、`kubejs-neoforge-2101.7.2-build.381.jar`、`rhino-2101.2.7-build.85.jar`、`jei-1.21.1-neoforge-19.64.0.455.jar`、`Jade-1.21.1-NeoForge-15.11.0.jar`），运行 `./gradlew build`，产物 `build/libs/mekatier-1.6.15.jar`。
- 多人游戏客户端与服务端配置需一致，否则注册表不同步无法进服。

## 实现原理（简述）

- `MekanismRecipeMixin`：给 `MekanismRecipe` 基类加 `int` 字段（默认 -1＝无需）。
- `RecipeManagerMixin`：加载/替换配方时读 `requiredTier` 与 KubeJS 记录等级，存入按配方 ID 索引的 `RecipeTierCache` 并盖章到配方对象。
- `MekatierNetwork` + `TierSyncPayload`：把「配方 ID → 等级」表同步给客户端供 JEI 显示。
- `RecipeCacheLookupMonitorMixin` / `TileEntityFactoryMixin`：机器查配方时把当前等级压进线程本地栈（`TierContext`），`machineMaskOf` 换算各模组机器为能力掩码。
- 各 `*RecipeCacheMixin`：在配方缓存查找循环里加 `TierContext.allows(...)` 过滤；无机器上下文一律放行。
- `MekatierKubeJSPlugin`：可选 KubeJS 插件，给各命名空间配方 schema 挂链式方法，写 JSON + 记缓存。
- `MekatierJeiPlugin` + `RequiredTierDecorator`：JEI 装饰器在左下角画等级文字与 tooltip。
- 另有 `EvolvedAlloyingFactoryMixin`、7 个 `mekmm/Mekmm*FactoryMixin`（`@Pseudo` 容错）补齐分拣/直接查配方分支的过滤。
- 增压升级相关：`MekatierConfig`、`MekatierRegistry`、`ItemPressureUpgrade`、`PressureUpgrades`、`PressureUpgradeKind`、`PressureUpgradeTypes`、`UpgradeEnumMixin`、`TileEntityMekanismMixin`、`TileComponentUpgradeMixin`、`UpgradeUtilsMixin`、`PressureUpgradeSlot`、`UpgradeInventorySlotMixin`、`BasicInventorySlotMixin`、`MekanismUtilsMixin`、`MekaJadeUpgradesMixin`、`RecipeTiers.boostedMask` / `TierContext.machineMaskOf`。
